package com.iot.alarm.domain;

import java.io.Serializable;

/**
 * Active alarm snapshot for a device variable (used by device detail UI).
 */
public class AlarmingVariableStatus implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** Variable / data identifier from the alarm rule condition. */
    private String variable;

    private String ruleName;

    /** Alarm push content or rule name fallback. */
    private String content;

    private Integer alarmLevel;

    public String getVariable()
    {
        return variable;
    }

    public void setVariable(String variable)
    {
        this.variable = variable;
    }

    public String getRuleName()
    {
        return ruleName;
    }

    public void setRuleName(String ruleName)
    {
        this.ruleName = ruleName;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public Integer getAlarmLevel()
    {
        return alarmLevel;
    }

    public void setAlarmLevel(Integer alarmLevel)
    {
        this.alarmLevel = alarmLevel;
    }
}
