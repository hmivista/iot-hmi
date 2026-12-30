package com.iot.alarm.service;

import com.iot.alarm.domain.AlarmRule;
import com.iot.alarm.domain.AlarmingVariableStatus;

import java.util.List;

/**
 * Alarm rule Service
 */
public interface IAlarmRuleService
{
    AlarmRule selectAlarmRuleById(Long id);

    List<AlarmRule> selectAlarmRuleList(AlarmRule alarmRule);

    int insertAlarmRule(AlarmRule alarmRule);

    int updateAlarmRule(AlarmRule alarmRule);

    int deleteAlarmRuleByIds(Long[] ids);

    int deleteAlarmRuleById(Long id);

    /**
     * Active alarm variables for a device, including display content for tooltips.
     */
    List<AlarmingVariableStatus> selectAlarmingVariableStatuses(String deviceNo);
}
