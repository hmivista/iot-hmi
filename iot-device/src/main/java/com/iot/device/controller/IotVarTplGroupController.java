package com.iot.device.controller;

import com.iot.common.annotation.Log;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.enums.BusinessType;
import com.iot.device.domain.IotVarTplGroup;
import com.iot.device.service.IIotVarTplGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/vartpl/group")
public class IotVarTplGroupController extends BaseController
{
    @Autowired
    private IIotVarTplGroupService iotVarTplGroupService;

    @PreAuthorize("@ss.hasPermi('vartpl:variable:list')")
    @GetMapping("/list")
    public TableDataInfo list(IotVarTplGroup group)
    {
        // Groups per template are few; return full list for tab UI.
        List<IotVarTplGroup> list = iotVarTplGroupService.selectIotVarTplGroupList(group);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:query')")
    @GetMapping("/{varGroupId}")
    public AjaxResult getInfo(@PathVariable Long varGroupId)
    {
        return success(iotVarTplGroupService.selectIotVarTplGroupByVarGroupId(varGroupId));
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:edit')")
    @Log(title = "变量模板分组", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody IotVarTplGroup group)
    {
        iotVarTplGroupService.insertIotVarTplGroup(group);
        return success(group);
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:edit')")
    @Log(title = "变量模板分组", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody IotVarTplGroup group)
    {
        return toAjax(iotVarTplGroupService.updateIotVarTplGroup(group));
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:edit')")
    @Log(title = "变量模板分组", businessType = BusinessType.DELETE)
    @DeleteMapping("/{varGroupIds}")
    public AjaxResult remove(@PathVariable Long[] varGroupIds)
    {
        return toAjax(iotVarTplGroupService.deleteIotVarTplGroupByVarGroupIds(varGroupIds));
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:edit')")
    @Log(title = "开启变量分组", businessType = BusinessType.UPDATE)
    @PutMapping("/enable/{varTplId}")
    public AjaxResult enable(@PathVariable Long varTplId)
    {
        return toAjax(iotVarTplGroupService.enableGrouping(varTplId));
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:edit')")
    @Log(title = "关闭变量分组", businessType = BusinessType.UPDATE)
    @PutMapping("/disable/{varTplId}")
    public AjaxResult disable(@PathVariable Long varTplId)
    {
        return toAjax(iotVarTplGroupService.disableGrouping(varTplId));
    }
}
