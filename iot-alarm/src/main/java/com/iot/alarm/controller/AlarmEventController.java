package com.iot.alarm.controller;

import com.iot.alarm.domain.AlarmEvent;
import com.iot.alarm.service.IAlarmEventService;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.page.TableDataInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Alarm event log Controller
 */
@RestController
@RequestMapping("/alarm/event")
public class AlarmEventController extends BaseController
{
    @Autowired
    private IAlarmEventService alarmEventService;

    @PreAuthorize("@ss.hasPermi('alarm:event:list')")
    @GetMapping("/list")
    public TableDataInfo list(AlarmEvent event)
    {
        startPage();
        List<AlarmEvent> list = alarmEventService.selectAlarmEventList(event);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('alarm:event:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(alarmEventService.selectAlarmEventById(id));
    }
}
