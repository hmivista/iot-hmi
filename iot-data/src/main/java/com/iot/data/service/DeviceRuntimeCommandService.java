package com.iot.data.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.iot.common.core.mqtt.DeviceRealtimeUpdateListener;
import com.iot.common.core.mqtt.MqttPublisher;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.DateUtils;
import com.iot.common.utils.StringUtils;
import com.iot.data.config.RealtimePushProperties;
import com.iot.data.domain.IotDeviceRealtime;
import com.iot.data.util.PrecisionFormatter;
import com.iot.device.constant.IotDeviceOnlineStatus;
import com.iot.device.constant.IotDeviceStatus;
import com.iot.device.domain.IotDevice;
import com.iot.device.domain.IotVarTplItem;
import com.iot.device.mapper.IotVarTplItemMapper;
import com.iot.device.service.IIotDeviceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;

/** Runtime write, collect, and manual-input operations for device variables. */
@Service
public class DeviceRuntimeCommandService
{
    private static final Logger log = LoggerFactory.getLogger(DeviceRuntimeCommandService.class);

    @Resource
    private IIotDeviceService iotDeviceService;

    @Resource
    private IotVarTplItemMapper varTplItemMapper;

    @Resource
    private RealtimeStore realtimeStore;

    @Resource
    private HistoryStore historyStore;

    @Resource
    private CalculatedVariableEngine calculatedVariableEngine;

    @Resource
    private RealtimePushProperties realtimePushProperties;

    @Autowired(required = false)
    private MqttPublisher mqttPublisher;

    @Autowired(required = false)
    private List<DeviceRealtimeUpdateListener> realtimeUpdateListeners;

    /**
     * 查询设备的实时变量列表。
     *
     * 【历史与语义说明】
     *   这个方法原名 initializeInputDefaults，原本会在设备绑定变量模板后，
     *   把录入型（INPUT）变量的 default_value 预先写进 iot_device_realtime，
     *   顺带还写了一条历史（historyStore.save）。
     *
     *   这带来了两个不合理的结果：
     *     ① 当前值（current_value）被自动设成模板里的默认值（常见是 "0"），
     *        但设备从来没有上报过数据，这个 0 是假的；
     *     ② 更新时间（update_time）被设成"绑定的那一刻"，
     *        看起来像刚上报过数据，会误导判断设备是否在线/有数据。
     *
     *   现在的语义改成：只读。设备绑定模板只是"声明它有哪些变量"，
     *   不应该凭空产生实时数据。真正的 current_value / update_time
     *   只能由设备上报（DeviceDataDispatcher）或人工下发（write）产生。
     *
     *   方法名保留 initializeInputDefaults，是为了不改动现有调用方；
     *   它的行为已经变成"返回已有的实时数据，没有就是空列表"。
     */
    public List<IotDeviceRealtime> initializeInputDefaults(Long deviceId)
    {
        // 只读：不再根据模板默认值生成任何实时行，也不写历史。
        return realtimeStore.list(deviceId);
    }

    public void write(Long deviceId, Long varItemId, String rawValue)
    {
        Context context = context(deviceId, varItemId);
        IotVarTplItem item = context.item;
        if (!"DIRECT".equals(item.getVarType()))
        {
            throw new ServiceException("仅直采变量支持设备下发");
        }
        // 直采变量允许 RW（读写）和 WO（只写）：只写点位同样需要平台把值发到设备。
        if (!"RW".equals(item.getRwMode()) && !"WO".equals(item.getRwMode()))
        {
            throw new ServiceException("只读变量不允许下发数据");
        }
        ensureDeviceOnline(context.device);
        String value = validateWritableValue(item, rawValue);
        ensurePublisher();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(item.getDataIdentifier(), value);
        String topic = deviceTopic(context.device, "set");
        String payloadJson = JSON.toJSONString(payload);
        log.info("设备下发数据: deviceId={}, deviceNo={}, varItemId={}, dataIdentifier={}, topic={}, payload={}",
                deviceId, context.device.getDeviceNo(), varItemId, item.getDataIdentifier(), topic, payloadJson);
        mqttPublisher.publish(topic, payloadJson, 1, false);
    }

    public void collect(Long deviceId, Long varItemId)
    {
        Context context = context(deviceId, varItemId);
        if (!"DIRECT".equals(context.item.getVarType()))
        {
            throw new ServiceException("仅直采变量支持主动采集");
        }
        ensureDeviceOnline(context.device);
        ensurePublisher();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", context.item.getDataIdentifier());
        String topic = deviceTopic(context.device, "get");
        String payloadJson = JSON.toJSONString(payload);
        log.info("主动采集: deviceId={}, deviceNo={}, varItemId={}, dataIdentifier={}, topic={}, payload={}",
                deviceId, context.device.getDeviceNo(), varItemId, context.item.getDataIdentifier(), topic, payloadJson);
        mqttPublisher.publish(topic, payloadJson, 1, false);
    }

    public List<IotDeviceRealtimeInput> input(Long deviceId, Long varItemId, String rawValue)
    {
        Context context = context(deviceId, varItemId);
        IotVarTplItem item = context.item;
        if (!"INPUT".equals(item.getVarType()))
        {
            throw new ServiceException("仅录入型变量支持手动录入");
        }
        String value = rawValue == null ? "" : rawValue.trim();
        if ("NUMBER".equals(item.getInputDataType()))
        {
            try
            {
                // 手工录入的数值同样按变量模板的精度落库。
                // 之前这里用 stripTrailingZeros()，完全无视 numberFormat，
                // 导致「变量模板里设了保留 2 位」在录入入口不生效。
                value = PrecisionFormatter.format(value, item.getNumberFormat());
            }
            catch (Exception e)
            {
                throw new ServiceException("请输入有效数值");
            }
        }

        Date now = new Date();
        DevicePointValue point = new DevicePointValue();
        point.setDataIdentifier(item.getDataIdentifier());
        point.setVarName(item.getVarName());
        point.setRawValue(value);
        point.setQuality("0");
        point.setTs(now);
        BigDecimal number = parseDecimal(value);
        if (number == null)
        {
            point.setValueText(value);
        }
        else
        {
            point.setValueDouble(number.doubleValue());
        }

        Map<String, String> oldValues = realtimeStore.getRawValues(deviceId);
        Map<String, String> currentValues = new LinkedHashMap<>(oldValues);
        currentValues.put(item.getDataIdentifier(), value);
        IotVarTplItem query = new IotVarTplItem();
        query.setVarTplId(item.getVarTplId());
        List<IotVarTplItem> templateItems = varTplItemMapper.selectIotVarTplItemList(query);

        List<DevicePointValue> values = new ArrayList<>();
        values.add(point);
        List<DevicePointValue> calculated = calculatedVariableEngine.calculate(templateItems, currentValues, now);
        values.addAll(calculated);
        for (DevicePointValue updated : values)
        {
            currentValues.put(updated.getDataIdentifier(), updated.getRawValue());
        }
        if (!realtimeStore.save(deviceId, values))
        {
            throw new ServiceException("实时数据保存失败，请稍后重试");
        }
        notifyRealtimeListeners(context.device, currentValues, now);

        List<DevicePointValue> history = new ArrayList<>();
        history.add(point);
        Map<String, IotVarTplItem> byIdentifier = new LinkedHashMap<>();
        for (IotVarTplItem templateItem : templateItems)
        {
            byIdentifier.put(templateItem.getDataIdentifier(), templateItem);
        }
        for (DevicePointValue calculatedValue : calculated)
        {
            IotVarTplItem calculatedItem = byIdentifier.get(calculatedValue.getDataIdentifier());
            String old = oldValues.get(calculatedValue.getDataIdentifier());
            if (calculatedItem != null && ("ALL".equals(calculatedItem.getCalcStorageMode())
                    || old == null || !old.equals(calculatedValue.getRawValue())))
            {
                history.add(calculatedValue);
            }
        }
        historyStore.save(context.device.getDeviceNo(), deviceId, history);
        // Manual input is platform-side data and must not publish a device MQTT message.

        List<IotDeviceRealtimeInput> result = new ArrayList<>();
        for (DevicePointValue updated : values)
        {
            IotDeviceRealtimeInput row = new IotDeviceRealtimeInput();
            row.setDataIdentifier(updated.getDataIdentifier());
            row.setCurrentValue(updated.getRawValue());
            row.setUpdateTime(DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, now));
            result.add(row);
        }
        return result;
    }

    /**
     * Manual input updates share the same alarm evaluation hook as MQTT uplinks.
     */
    private void notifyRealtimeListeners(IotDevice device, Map<String, String> values, Date timestamp)
    {
        if (realtimeUpdateListeners == null || realtimeUpdateListeners.isEmpty()
                || device == null || values == null || values.isEmpty())
        {
            return;
        }
        Map<String, String> snapshot = Collections.unmodifiableMap(new LinkedHashMap<>(values));
        for (DeviceRealtimeUpdateListener listener : realtimeUpdateListeners)
        {
            if (listener == null)
            {
                continue;
            }
            try
            {
                listener.onRealtimeUpdated(device.getDeviceNo(),
                        device.getDeviceId(), snapshot, timestamp);
            }
            catch (Exception e)
            {
                log.warn("manual input realtime listener failed: deviceId={}, listener={}, reason={}",
                        device.getDeviceId(), listener.getClass().getSimpleName(), e.getMessage());
            }
        }
    }

    private Context context(Long deviceId, Long varItemId)
    {
        if (deviceId == null || varItemId == null)
        {
            throw new ServiceException("设备和变量不能为空");
        }
        IotDevice device = iotDeviceService.selectIotDeviceByDeviceId(deviceId);
        if (device == null)
        {
            throw new ServiceException("设备不存在");
        }
        ensureDeviceDataWritable(device);
        IotVarTplItem item = varTplItemMapper.selectIotVarTplItemByVarItemId(varItemId);
        if (item == null || device.getVarTplId() == null || !device.getVarTplId().equals(item.getVarTplId()))
        {
            throw new ServiceException("变量不属于当前设备模板");
        }
        return new Context(device, item);
    }

    /**
     * 所有可能产生设备数据的运行时操作统一经过此校验。
     */
    private void ensureDeviceDataWritable(IotDevice device)
    {
        if (IotDeviceStatus.isDisabled(device.getDisable()))
        {
            throw new ServiceException("设备已禁用，不能更新设备数据");
        }
    }

    /**
     * MQTT 下发类操作要求设备在线。
     *
     * <p>采集端使用 cleanSession=true，平台下发又是不保留消息；设备离线时
     * Broker 不会为它排队，指令会静默丢失。因此直采写值和主动采集必须先校验在线，
     * 避免页面提示“已发送”但设备从未收到。</p>
     *
     * <p>录入型变量走平台数据库，不经过设备，不做这个校验。</p>
     */
    private void ensureDeviceOnline(IotDevice device)
    {
        if (!IotDeviceOnlineStatus.ONLINE.equals(device.getOnlineStatus()))
        {
            throw new ServiceException("设备当前离线，无法下发指令，请等待设备上线后重试");
        }
    }

    private String validateWritableValue(IotVarTplItem item, String rawValue)
    {
        String value = rawValue == null ? "" : rawValue.trim();
        String dataType = item.getDataType() == null ? inferDataType(item.getDataFormat()) : item.getDataType();
        if ("NUMBER".equals(dataType))
        {
            try
            {
                // 下发值只做规范化（去掉无意义尾零），不能按变量模板的展示精度截断，
                // 否则写入 PLC 的数值会与用户实际输入不一致。展示精度只在入库/显示时使用。
                return new BigDecimal(value).stripTrailingZeros().toPlainString();
            }
            catch (Exception e)
            {
                throw new ServiceException("下发值必须是有效数值");
            }
        }
        if ("SWITCH".equals(dataType) && !validSwitch(item, value))
        {
            throw new ServiceException("下发值不在开关预设范围内");
        }
        if ("ENUM".equals(dataType) && !validEnum(item, value))
        {
            throw new ServiceException("下发值不在枚举预设范围内");
        }
        if ("TEXT".equals(dataType))
        {
            // 采集端 DownlinkService 会拒绝空字符串；平台侧提前拦住，
            // 避免出现“接口成功、设备不执行”的假成功。
            if (value.isEmpty())
            {
                throw new ServiceException("下发文本值不能为空");
            }
            return value;
        }
        return value;
    }

    private boolean validSwitch(IotVarTplItem item, String value)
    {
        if ("NUMBER".equals(item.getSwitchValueMode())) return "1".equals(value) || "0".equals(value);
        if ("ON_OFF".equals(item.getSwitchValueMode())) return "ON".equals(value) || "OFF".equals(value);
        return "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value);
    }

    private boolean validEnum(IotVarTplItem item, String value)
    {
        if (StringUtils.isEmpty(item.getEnumOptions())) return false;
        try
        {
            JSONArray options = JSON.parseArray(item.getEnumOptions());
            for (int i = 0; i < options.size(); i++)
            {
                JSONObject option = options.getJSONObject(i);
                if (option != null && value.equals(option.getString("value"))) return true;
            }
        }
        catch (Exception ignored)
        {
            return false;
        }
        return false;
    }

    private void publishRealtime(IotDevice device, List<DevicePointValue> values)
    {
        if (!realtimePushProperties.isEnabled() || mqttPublisher == null) return;
        List<Map<String, Object>> body = new ArrayList<>();
        for (DevicePointValue point : values)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("dataIdentifier", point.getDataIdentifier());
            item.put("varName", point.getVarName());
            item.put("currentValue", point.getRawValue());
            item.put("quality", point.getQuality());
            item.put("updateTime", DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, point.getTs()));
            body.add(item);
        }
        mqttPublisher.publish(realtimePushProperties.buildTopic(requireDeptNo(device), device.getDeviceNo()),
                JSON.toJSONString(body), realtimePushProperties.getQos(), realtimePushProperties.isRetained());
    }

    /** 下行主题必须带组织，优先取请求上下文，任务线程回退到设备冗余组织。 */
    private String requireDeptNo(IotDevice device)
    {
        String deptNo = TenantContext.getDeptNo();
        if (!StringUtils.isEmpty(deptNo))
        {
            return deptNo;
        }
        if (device != null && !StringUtils.isEmpty(device.getDeptNo()))
        {
            return device.getDeptNo();
        }
        throw new ServiceException("设备缺少组织编号，无法下发指令");
    }

    private String deviceTopic(IotDevice device, String action)
    {
        String namespace = realtimePushProperties.getNamespace();
        String prefix = StringUtils.isEmpty(namespace) ? "" : namespace + "/";
        return prefix + requireDeptNo(device) + "/" + device.getDeviceNo() + "/down/" + action;
    }

    private void ensurePublisher()
    {
        if (mqttPublisher == null)
        {
            throw new ServiceException("MQTT服务不可用，请稍后重试");
        }
    }

    private String inferDataType(String dataFormat)
    {
        if ("STRING".equals(dataFormat)) return "TEXT";
        if ("BOOL".equals(dataFormat)) return "SWITCH";
        return "NUMBER";
    }

    private BigDecimal parseDecimal(String value)
    {
        try
        {
            return StringUtils.isEmpty(value) ? null : new BigDecimal(value);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private static final class Context
    {
        private final IotDevice device;
        private final IotVarTplItem item;

        private Context(IotDevice device, IotVarTplItem item)
        {
            this.device = device;
            this.item = item;
        }
    }

    public static class IotDeviceRealtimeInput
    {
        private String dataIdentifier;
        private String currentValue;
        private String updateTime;

        public String getDataIdentifier() { return dataIdentifier; }
        public void setDataIdentifier(String dataIdentifier) { this.dataIdentifier = dataIdentifier; }
        public String getCurrentValue() { return currentValue; }
        public void setCurrentValue(String currentValue) { this.currentValue = currentValue; }
        public String getUpdateTime() { return updateTime; }
        public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
    }
}
