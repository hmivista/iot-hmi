package com.iot.alarm.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serializable;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Alarm trigger / recovery event log iot_alarm_event
 */
public class AlarmEvent implements Serializable
{
    private static final long serialVersionUID = 1L;

    public static final int TYPE_ALARM = 1;
    public static final int TYPE_RECOVERY = 2;

    /** Snowflake id; serialize as String so JS does not lose precision. */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** References iot_alarm_rule.id; serialize as String for JS precision. */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long ruleId;

    private String ruleName;
    private Long deptId;
    private Long deviceId;
    private String deviceNo;
    private String deviceName;
    private Integer eventType;
    private Integer alarmLevel;
    private String content;
    /** Snapshot of condition variable values at event time, e.g. 85.5 or 85.5, 80 */
    private String alarmValue;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date eventTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /** Request params for data scope and date-range filters. */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private Map<String, Object> params;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }

    public String getDeviceNo() { return deviceNo; }
    public void setDeviceNo(String deviceNo) { this.deviceNo = deviceNo; }

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }

    public Integer getEventType() { return eventType; }
    public void setEventType(Integer eventType) { this.eventType = eventType; }

    public Integer getAlarmLevel() { return alarmLevel; }
    public void setAlarmLevel(Integer alarmLevel) { this.alarmLevel = alarmLevel; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getAlarmValue() { return alarmValue; }
    public void setAlarmValue(String alarmValue) { this.alarmValue = alarmValue; }

    public Date getEventTime() { return eventTime; }
    public void setEventTime(Date eventTime) { this.eventTime = eventTime; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Map<String, Object> getParams()
    {
        if (params == null)
        {
            params = new HashMap<>();
        }
        return params;
    }

    public void setParams(Map<String, Object> params)
    {
        this.params = params;
    }
}
