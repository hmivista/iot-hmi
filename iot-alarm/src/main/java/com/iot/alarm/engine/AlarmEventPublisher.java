package com.iot.alarm.engine;

import com.alibaba.fastjson2.JSON;
import com.iot.alarm.config.AlarmNotificationProperties;
import com.iot.alarm.domain.AlarmEvent;
import com.iot.alarm.domain.AlarmRule;
import com.iot.alarm.mapper.AlarmEventMapper;
import com.iot.alarm.util.SnowflakeIdWorker;
import com.iot.common.core.mqtt.MqttPublisher;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.utils.DateUtils;
import com.iot.common.utils.StringUtils;
import com.iot.device.domain.IotDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persists alarm events and publishes platform popup notifications over MQTT.
 */
@Component
public class AlarmEventPublisher
{
    private static final Logger log = LoggerFactory.getLogger(AlarmEventPublisher.class);

    public static final String TYPE_ALARM = "VARIABLE_ALARM";
    public static final String TYPE_RECOVERY = "VARIABLE_ALARM_RECOVERY";

    @Resource
    private AlarmEventMapper alarmEventMapper;

    @Resource
    private AlarmNotificationProperties notificationProperties;

    @Autowired(required = false)
    private MqttPublisher mqttPublisher;

    public void publishAlarm(AlarmRule rule, IotDevice device, Map<String, String> values, Date eventTime)
    {
        String content = resolveContent(rule.getAlarmPushContent(), rule.getName(), true);
        String alarmValue = AlarmValueFormatter.format(rule.getAlarmRuleConditions(), values);
        persistEvent(rule, device, AlarmEvent.TYPE_ALARM, content, alarmValue, eventTime);
        publishMqtt(rule, device, TYPE_ALARM, "alarm", "ALARMING", content, alarmValue, eventTime);
    }

    public void publishRecovery(AlarmRule rule, IotDevice device, Map<String, String> values, Date eventTime)
    {
        String content = resolveContent(rule.getRecoveryPushContent(), rule.getName(), false);
        String alarmValue = AlarmValueFormatter.format(rule.getAlarmRuleConditions(), values);
        persistEvent(rule, device, AlarmEvent.TYPE_RECOVERY, content, alarmValue, eventTime);
        publishMqtt(rule, device, TYPE_RECOVERY, "recovery", "RECOVERED", content, alarmValue, eventTime);
    }

    private void persistEvent(AlarmRule rule, IotDevice device, int eventType, String content,
            String alarmValue, Date eventTime)
    {
        try
        {
            AlarmEvent event = new AlarmEvent();
            event.setId(SnowflakeIdWorker.nextId());
            event.setRuleId(rule.getId());
            event.setRuleName(rule.getName());
            event.setDeptId(rule.getDeptId());
            event.setDeviceId(device == null ? null : device.getDeviceId());
            event.setDeviceNo(rule.getDeviceNo());
            event.setDeviceName(device == null ? null : device.getDeviceName());
            event.setEventType(eventType);
            event.setAlarmLevel(resolveAlarmLevel(rule));
            event.setContent(content);
            event.setAlarmValue(alarmValue);
            event.setEventTime(resolveEventTime(eventTime));
            event.setCreateTime(new Date());
            alarmEventMapper.insertAlarmEvent(event);
        }
        catch (Exception e)
        {
            log.warn("persist alarm event failed: ruleId={}, reason={}", rule.getId(), e.getMessage());
        }
    }

    private void publishMqtt(AlarmRule rule, IotDevice device, String type, String event,
            String alarmState, String content, String alarmValue, Date eventTime)
    {
        if (!notificationProperties.isEnabled() || mqttPublisher == null || device == null)
        {
            return;
        }
        try
        {
            Map<String, Object> message = new LinkedHashMap<>();
            message.put("type", type);
            message.put("event", event);
            message.put("alarmState", alarmState);
            message.put("ruleId", rule.getId());
            message.put("ruleName", rule.getName());
            message.put("deviceId", device.getDeviceId());
            message.put("deviceNo", device.getDeviceNo());
            message.put("deviceName", device.getDeviceName());
            message.put("deptId", rule.getDeptId());
            message.put("alarmLevel", resolveAlarmLevel(rule));
            message.put("message", content);
            java.util.Set<String> variables = AlarmValueFormatter.collectVariableIdentifiers(rule.getAlarmRuleConditions());
            if (!variables.isEmpty())
            {
                message.put("alarmVariables", new java.util.ArrayList<>(variables));
            }
            if (StringUtils.isNotEmpty(alarmValue))
            {
                message.put("alarmValue", alarmValue);
            }
            message.put("eventTime", DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS,
                    resolveEventTime(eventTime)));

            String topic = notificationProperties.buildTopic(resolveDeptNo(device), device.getDeviceNo());
            mqttPublisher.publish(
                    topic,
                    JSON.toJSONString(message),
                    notificationProperties.getQos(),
                    notificationProperties.isRetained());
            log.info("alarm notification published: ruleId={}, deviceNo={}, type={}, topic={}",
                    rule.getId(), device.getDeviceNo(), type, topic);
        }
        catch (Exception e)
        {
            log.warn("publish alarm mqtt failed: ruleId={}, reason={}", rule.getId(), e.getMessage());
        }
    }


    /** 报警主题必须带组织；报警线程无 HTTP 上下文时以设备冗余组织为准。 */
    private String resolveDeptNo(IotDevice device)
    {
        String deptNo = TenantContext.getDeptNo();
        if (deptNo != null && !deptNo.trim().isEmpty())
        {
            return deptNo;
        }
        if (device != null && StringUtils.isNotEmpty(device.getDeptNo()))
        {
            return device.getDeptNo();
        }
        throw new IllegalStateException("报警推送缺少组织编号");
    }

    private int resolveAlarmLevel(AlarmRule rule)
    {
        return rule.getAlarmLevel() == null ? 0 : rule.getAlarmLevel();
    }

    private Date resolveEventTime(Date eventTime)
    {
        return eventTime == null ? new Date() : eventTime;
    }

    private String resolveContent(String configured, String ruleName, boolean alarm)
    {
        if (StringUtils.isNotEmpty(configured))
        {
            return configured;
        }
        String name = ruleName == null ? "" : ruleName;
        if (alarm)
        {
            return "Alarm rule [" + name + "] triggered";
        }
        return "Alarm rule [" + name + "] recovered";
    }
}
