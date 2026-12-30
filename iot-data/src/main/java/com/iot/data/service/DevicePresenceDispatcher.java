package com.iot.data.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.iot.common.core.mqtt.DeviceUplinkStatusHandler;
import com.iot.common.core.mqtt.MqttPublisher;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.utils.DateUtils;
import com.iot.data.config.RealtimePushProperties;
import com.iot.data.service.IIotDevicePresenceLogService;
import com.iot.device.constant.IotDeviceOnlineStatus;
import com.iot.device.domain.IotDevice;
import com.iot.device.mapper.IotDeviceMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 处理设备上线、离线状态上报。
 *
 * <p>状态来源只认 MQTT Topic 中的产品和设备编号，不信任报文中的设备身份字段。</p>
 * <p>设备禁用仅限制变量实时数据和历史数据写入，不影响设备上下线状态处理。</p>
 */
@Component
public class DevicePresenceDispatcher implements DeviceUplinkStatusHandler
{
    private static final Logger log = LoggerFactory.getLogger(DevicePresenceDispatcher.class);

    /** 允许设备时钟最多领先平台五分钟，避免异常未来时间冻结设备状态。 */
    private static final long MAX_CLOCK_AHEAD_MS = 5 * 60 * 1000L;

    @Resource
    private IotDeviceMapper deviceMapper;

    @Resource
    private IIotDevicePresenceLogService presenceLogService;

    @Resource
    private RealtimePushProperties realtimePushProperties;

    @Autowired(required = false)
    private MqttPublisher mqttPublisher;

    @Override
    public void handle(String deviceNo, String payload, long receivedAt)
    {
        JSONObject body = parsePayload(payload);
        String event = normalizeEvent(body.getString("event"));
        long eventTimestamp = resolveEventTimestamp(body.get("timestamp"), receivedAt);

        IotDevice device = deviceMapper.selectIotDeviceByDeviceNo(deviceNo);
        if (device == null)
        {
            log.warn("status uplink for unknown device: deviceNo={}", deviceNo);
            return;
        }
        String onlineStatus = "online".equals(event)
                ? IotDeviceOnlineStatus.ONLINE : IotDeviceOnlineStatus.OFFLINE;
        Date eventTime = new Date(eventTimestamp);

        // 心跳只推进「最后活跃时间」，不碰 online_status：
        // 采集器活着不代表 PLC 可用。若让心跳把状态置回在线，PLC 断线报的 offline
        // 会被自己的心跳顶掉，平台又变成「显示在线、数据不更新」。
        // 也正因为不碰 online_status，心跳不需要参与时间戳排序，不会破坏乱序保护。
        if (isHeartbeat(body, event))
        {
            deviceMapper.touchActiveTime(device.getDeviceId(), eventTime);
            log.debug("device heartbeat accepted: deviceId={}, deviceNo={}", device.getDeviceId(), deviceNo);
            return;
        }

        int updated = deviceMapper.updateOnlineStatusIfNewer(
                device.getDeviceId(), onlineStatus, eventTime);
        if (updated == 0)
        {
            log.debug("stale device status ignored: deviceId={}, event={}, eventTimestamp={}",
                    device.getDeviceId(), event, eventTimestamp);
            return;
        }
        presenceLogService.recordPresenceChange(device, event, onlineStatus, eventTime, body.getString("reason"));
        publishStatus(device, onlineStatus, event, eventTime);
        log.info("device status updated: deviceId={}, deviceNo={}, event={}, eventTimestamp={}, reason={}",
                device.getDeviceId(), deviceNo, event, eventTimestamp, body.getString("reason"));
    }

    /**
     * 巡检判定设备离线（采集器卡死、网络黑洞等「连接还在但永远没消息」的场景）。
     *
     * <p>由 {@code DeviceOfflineWatchdog} 在设置好租户上下文后调用，状态变更逻辑仍然只有这一处，
     * 保证巡检触发的离线和设备自己上报的离线走完全相同的落库、流水与推送path。
     *
     * @param device    巡检查出来的设备
     * @param eventTime 判定点（{@code last_online_time + 超时阈值}），不是扫描时刻 ——
     *                  设备确实是「那一刻之后就没了」，用扫描时刻会让流水里的离线时间偏晚
     * @param reason    判定原因，写进流水供运维追溯
     * @return 是否真的更新了状态（并发下可能已被新消息救活，返回 false）
     */
    public boolean markOfflineByWatchdog(IotDevice device, Date eventTime, String reason)
    {
        if (device == null || device.getDeviceId() == null || eventTime == null)
        {
            return false;
        }
        int updated = deviceMapper.updateOnlineStatusIfNewer(
                device.getDeviceId(), IotDeviceOnlineStatus.OFFLINE, eventTime);
        if (updated == 0)
        {
            // 期间来了更新的报文，设备已经自己把状态顶回去了，巡检不该覆盖
            return false;
        }
        presenceLogService.recordPresenceChange(
                device, "offline", IotDeviceOnlineStatus.OFFLINE, eventTime, reason);
        publishStatus(device, IotDeviceOnlineStatus.OFFLINE, "offline", eventTime);
        log.warn("device marked offline by watchdog: deviceId={}, deviceNo={}, judgedAt={}, reason={}",
                device.getDeviceId(), device.getDeviceNo(), eventTime, reason);
        return true;
    }

    /**
     * 是否为心跳报文。
     *
     * <p>要求 {@code event=online} + {@code heartbeat=true} 同时成立：只认字段不认 reason，
     * reason 是给人看的字符串，不承担协议语义；event=offline 配 heartbeat 属于矛盾报文，
     * 按普通离线处理更安全。
     */
    private boolean isHeartbeat(JSONObject body, String event)
    {
        return "online".equals(event) && body.getBooleanValue("heartbeat");
    }

    private void publishStatus(IotDevice device, String onlineStatus, String event, Date eventTime)
    {
        if (!realtimePushProperties.isEnabled() || mqttPublisher == null)
        {
            return;
        }
        try
        {
            String timeText = DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, eventTime);
            Map<String, Object> message = new LinkedHashMap<>();
            message.put("deviceId", device.getDeviceId());
            message.put("onlineStatus", onlineStatus);
            message.put("event", event);
            message.put("eventTime", timeText);
            String topic = realtimePushProperties.buildStatusTopic(requireDeptNo(), device.getDeviceNo());
            mqttPublisher.publish(
                    topic,
                    JSON.toJSONString(message),
                    realtimePushProperties.getStatusQos(),
                    realtimePushProperties.isStatusRetained());
        }
        catch (Exception e)
        {
            // 状态已成功落库，推送失败不能反向影响设备上报确认。
            log.warn("publish device status failed: deviceId={}, reason={}",
                    device.getDeviceId(), e.getMessage());
        }
    }

    private String requireDeptNo()
    {
        String deptNo = TenantContext.getDeptNo();
        if (deptNo == null || deptNo.trim().isEmpty())
        {
            throw new IllegalStateException("设备状态处理缺少租户上下文");
        }
        return deptNo;
    }

    private JSONObject parsePayload(String payload)
    {
        if (payload == null || payload.trim().isEmpty())
        {
            throw new IllegalArgumentException("设备状态报文不能为空");
        }
        try
        {
            JSONObject body = JSON.parseObject(payload);
            if (body == null)
            {
                throw new IllegalArgumentException("设备状态报文必须是 JSON 对象");
            }
            return body;
        }
        catch (IllegalArgumentException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new IllegalArgumentException("设备状态报文不是有效 JSON", e);
        }
    }

    private String normalizeEvent(String event)
    {
        String normalized = event == null ? "" : event.trim().toLowerCase();
        if (!"online".equals(normalized) && !"offline".equals(normalized))
        {
            throw new IllegalArgumentException("event 仅支持 online 或 offline");
        }
        return normalized;
    }

    private long resolveEventTimestamp(Object rawTimestamp, long receivedAt)
    {
        if (rawTimestamp == null)
        {
            return receivedAt;
        }
        final long timestamp;
        try
        {
            timestamp = Long.parseLong(String.valueOf(rawTimestamp));
        }
        catch (NumberFormatException e)
        {
            throw new IllegalArgumentException("timestamp 必须是毫秒时间戳", e);
        }
        if (timestamp <= 0)
        {
            throw new IllegalArgumentException("timestamp 必须大于 0");
        }
        if (timestamp > receivedAt + MAX_CLOCK_AHEAD_MS)
        {
            throw new IllegalArgumentException("timestamp 超出允许的设备时钟偏差");
        }
        return timestamp;
    }
}
