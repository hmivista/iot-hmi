package com.iot.alarm.service;

import com.iot.alarm.domain.AlarmEvent;

import java.util.List;

public interface IAlarmEventService
{
    List<AlarmEvent> selectAlarmEventList(AlarmEvent event);

    AlarmEvent selectAlarmEventById(Long id);
}
