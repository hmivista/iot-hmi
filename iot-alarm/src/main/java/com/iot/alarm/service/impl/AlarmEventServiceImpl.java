package com.iot.alarm.service.impl;

import com.iot.alarm.domain.AlarmEvent;
import com.iot.alarm.mapper.AlarmEventMapper;
import com.iot.alarm.service.IAlarmEventService;
import com.iot.common.annotation.DataScope;
import com.iot.system.service.ISysDeptService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class AlarmEventServiceImpl implements IAlarmEventService
{
    @Resource
    private AlarmEventMapper alarmEventMapper;

    @Resource
    private ISysDeptService deptService;

    @Override
    @DataScope(deptAlias = "d")
    public List<AlarmEvent> selectAlarmEventList(AlarmEvent event)
    {
        return alarmEventMapper.selectAlarmEventList(event);
    }

    @Override
    public AlarmEvent selectAlarmEventById(Long id)
    {
        AlarmEvent event = alarmEventMapper.selectAlarmEventById(id);
        if (event != null && event.getDeptId() != null)
        {
            deptService.checkDeptDataScope(event.getDeptId());
        }
        return event;
    }
}
