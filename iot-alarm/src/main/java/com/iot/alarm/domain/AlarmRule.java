package com.iot.alarm.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.iot.common.annotation.Excel;

import java.io.Serializable;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Alarm rule entity iot_alarm_rule
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AlarmRule implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long id;

    @Excel(name = "Rule Name")
    private String name;

    private Long deptId;

    @Excel(name = "Dept Name")
    private String deptName;

    private Integer type;

    @Excel(name = "Device No")
    private String deviceNo;

    private Integer combinationType;

    private String alarmRuleConditions;

    private Integer alarmStatus;

    private Integer alarmLevel;

    private Integer triggerActionStatus;

    private String triggerActions;

    private Integer recoveryActionStatus;

    private String recoveryActions;

    private Integer ruleStatus;

    private String alarmPushContent;

    private String recoveryPushContent;

    /** JSON array string, e.g. [1,2,3,4,5,6,7] */
    private String effectiveWeekdays;

    /** 0 = all day, 1 = specified ranges */
    private Integer timeMode;

    /** JSON array string of {startTime,endTime} */
    private String timeRanges;

    private Long createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    private Long updateBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    /** Parsed condition list for frontend forms */
    private List<Map<String, Object>> conditions;

    /** Parsed trigger action list for frontend forms */
    private List<Map<String, Object>> triggerActionsList;

    /** Parsed recovery action list for frontend forms */
    private List<Map<String, Object>> recoveryActionsList;

    @JsonIgnore
    private Map<String, Object> params;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    public String getDeptName()
    {
        return deptName;
    }

    public void setDeptName(String deptName)
    {
        this.deptName = deptName;
    }

    public Integer getType()
    {
        return type;
    }

    public void setType(Integer type)
    {
        this.type = type;
    }

    public String getDeviceNo()
    {
        return deviceNo;
    }

    public void setDeviceNo(String deviceNo)
    {
        this.deviceNo = deviceNo;
    }

    public Integer getCombinationType()
    {
        return combinationType;
    }

    public void setCombinationType(Integer combinationType)
    {
        this.combinationType = combinationType;
    }

    public String getAlarmRuleConditions()
    {
        return alarmRuleConditions;
    }

    public void setAlarmRuleConditions(String alarmRuleConditions)
    {
        this.alarmRuleConditions = alarmRuleConditions;
    }

    public Integer getAlarmStatus()
    {
        return alarmStatus;
    }

    public void setAlarmStatus(Integer alarmStatus)
    {
        this.alarmStatus = alarmStatus;
    }

    public Integer getAlarmLevel()
    {
        return alarmLevel;
    }

    public void setAlarmLevel(Integer alarmLevel)
    {
        this.alarmLevel = alarmLevel;
    }

    public Integer getTriggerActionStatus()
    {
        return triggerActionStatus;
    }

    public void setTriggerActionStatus(Integer triggerActionStatus)
    {
        this.triggerActionStatus = triggerActionStatus;
    }

    public String getTriggerActions()
    {
        return triggerActions;
    }

    public void setTriggerActions(String triggerActions)
    {
        this.triggerActions = triggerActions;
    }

    public Integer getRecoveryActionStatus()
    {
        return recoveryActionStatus;
    }

    public void setRecoveryActionStatus(Integer recoveryActionStatus)
    {
        this.recoveryActionStatus = recoveryActionStatus;
    }

    public String getRecoveryActions()
    {
        return recoveryActions;
    }

    public void setRecoveryActions(String recoveryActions)
    {
        this.recoveryActions = recoveryActions;
    }

    public Integer getRuleStatus()
    {
        return ruleStatus;
    }

    public void setRuleStatus(Integer ruleStatus)
    {
        this.ruleStatus = ruleStatus;
    }

    public String getAlarmPushContent()
    {
        return alarmPushContent;
    }

    public void setAlarmPushContent(String alarmPushContent)
    {
        this.alarmPushContent = alarmPushContent;
    }

    public String getRecoveryPushContent()
    {
        return recoveryPushContent;
    }

    public void setRecoveryPushContent(String recoveryPushContent)
    {
        this.recoveryPushContent = recoveryPushContent;
    }

    public String getEffectiveWeekdays()
    {
        return effectiveWeekdays;
    }

    /**
     * Accepts JSON string or list from frontend payload.
     */
    public void setEffectiveWeekdays(Object effectiveWeekdays)
    {
        if (effectiveWeekdays == null)
        {
            this.effectiveWeekdays = null;
        }
        else if (effectiveWeekdays instanceof String)
        {
            this.effectiveWeekdays = (String) effectiveWeekdays;
        }
        else
        {
            this.effectiveWeekdays = com.alibaba.fastjson2.JSON.toJSONString(effectiveWeekdays);
        }
    }

    public Integer getTimeMode()
    {
        return timeMode;
    }

    public void setTimeMode(Integer timeMode)
    {
        this.timeMode = timeMode;
    }

    public String getTimeRanges()
    {
        return timeRanges;
    }

    /**
     * Accepts JSON string or list from frontend payload.
     */
    public void setTimeRanges(Object timeRanges)
    {
        if (timeRanges == null)
        {
            this.timeRanges = null;
        }
        else if (timeRanges instanceof String)
        {
            this.timeRanges = (String) timeRanges;
        }
        else
        {
            this.timeRanges = com.alibaba.fastjson2.JSON.toJSONString(timeRanges);
        }
    }

    public Long getCreateBy()
    {
        return createBy;
    }

    public void setCreateBy(Long createBy)
    {
        this.createBy = createBy;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public Long getUpdateBy()
    {
        return updateBy;
    }

    public void setUpdateBy(Long updateBy)
    {
        this.updateBy = updateBy;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
    }

    public List<Map<String, Object>> getConditions()
    {
        return conditions;
    }

    public void setConditions(List<Map<String, Object>> conditions)
    {
        this.conditions = conditions;
    }

    public List<Map<String, Object>> getTriggerActionsList()
    {
        return triggerActionsList;
    }

    public void setTriggerActionsList(List<Map<String, Object>> triggerActionsList)
    {
        this.triggerActionsList = triggerActionsList;
    }

    public List<Map<String, Object>> getRecoveryActionsList()
    {
        return recoveryActionsList;
    }

    public void setRecoveryActionsList(List<Map<String, Object>> recoveryActionsList)
    {
        this.recoveryActionsList = recoveryActionsList;
    }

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
