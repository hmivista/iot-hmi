package com.iot.alarm.mapper;

import com.iot.alarm.domain.AlarmRule;

import java.util.List;

/**
 * Alarm rule Mapper
 */
public interface AlarmRuleMapper
{
    AlarmRule selectAlarmRuleById(Long id);

    List<AlarmRule> selectAlarmRuleList(AlarmRule alarmRule);

    int insertAlarmRule(AlarmRule alarmRule);

    int updateAlarmRule(AlarmRule alarmRule);

    int deleteAlarmRuleById(Long id);

    int deleteAlarmRuleByIds(Long[] ids);

    /**
     * Enabled rules bound to a device (rule_status = 1).
     */
    List<AlarmRule> selectEnabledRulesByDeviceNo(String deviceNo);
}

