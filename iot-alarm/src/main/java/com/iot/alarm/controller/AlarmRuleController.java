package com.iot.alarm.controller;

import com.iot.alarm.domain.AlarmRule;
import com.iot.alarm.service.IAlarmRuleService;
import com.iot.common.annotation.Log;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.enums.BusinessType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Alarm rule Controller
 */
@RestController
@RequestMapping("/alarm/rule")
public class AlarmRuleController extends BaseController
{
    @Autowired
    private IAlarmRuleService alarmRuleService;

    @PreAuthorize("@ss.hasPermi('alarm:rule:list')")
    @GetMapping("/list")
    public TableDataInfo list(AlarmRule alarmRule)
    {
        startPage();
        List<AlarmRule> list = alarmRuleService.selectAlarmRuleList(alarmRule);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('iot:device:query')")
    @GetMapping("/alarming-variables")
    public AjaxResult alarmingVariables(@RequestParam("deviceNo") String deviceNo)
    {
        return success(alarmRuleService.selectAlarmingVariableStatuses(deviceNo));
    }

    @PreAuthorize("@ss.hasPermi('alarm:rule:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(alarmRuleService.selectAlarmRuleById(id));
    }

    @PreAuthorize("@ss.hasPermi('alarm:rule:add')")
    @Log(title = "Alarm Rule", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AlarmRule alarmRule)
    {
        return toAjax(alarmRuleService.insertAlarmRule(alarmRule));
    }

    @PreAuthorize("@ss.hasPermi('alarm:rule:edit')")
    @Log(title = "Alarm Rule", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AlarmRule alarmRule)
    {
        return toAjax(alarmRuleService.updateAlarmRule(alarmRule));
    }

    @PreAuthorize("@ss.hasPermi('alarm:rule:remove')")
    @Log(title = "Alarm Rule", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(alarmRuleService.deleteAlarmRuleByIds(ids));
    }
}
