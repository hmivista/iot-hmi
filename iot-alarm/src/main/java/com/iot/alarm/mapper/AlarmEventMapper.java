package com.iot.alarm.mapper;

import com.iot.alarm.domain.AlarmEvent;

import java.util.List;

public interface AlarmEventMapper
{
    int insertAlarmEvent(AlarmEvent event);

    List<AlarmEvent> selectAlarmEventList(AlarmEvent event);

    AlarmEvent selectAlarmEventById(Long id);
}
