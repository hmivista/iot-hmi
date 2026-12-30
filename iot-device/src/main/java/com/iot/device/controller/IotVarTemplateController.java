package com.iot.device.controller;

import com.iot.common.annotation.Log;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.enums.BusinessType;
import com.iot.device.domain.IotVarTemplate;
import com.iot.device.service.IIotVarTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/iot/varTemplate")
public class IotVarTemplateController extends BaseController
{
    @Autowired
    private IIotVarTemplateService iotVarTemplateService;

    @PreAuthorize("@ss.hasPermi('iot:vartpl:list')")
    @GetMapping("/list")
    public TableDataInfo list(IotVarTemplate iotVarTemplate)
    {
        startPage();
        List<IotVarTemplate> list = iotVarTemplateService.selectIotVarTemplateList(iotVarTemplate);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('iot:vartpl:query')")
    @GetMapping(value = "/{varTplId}")
    public AjaxResult getInfo(@PathVariable("varTplId") Long varTplId)
    {
        return success(iotVarTemplateService.selectIotVarTemplateByVarTplId(varTplId));
    }

    @PreAuthorize("@ss.hasPermi('iot:vartpl:add')")
    @Log(title = "变量模板", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody IotVarTemplate iotVarTemplate)
    {
        return toAjax(iotVarTemplateService.insertIotVarTemplate(iotVarTemplate));
    }

    @PreAuthorize("@ss.hasPermi('iot:vartpl:edit')")
    @Log(title = "变量模板", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody IotVarTemplate iotVarTemplate)
    {
        return toAjax(iotVarTemplateService.updateIotVarTemplate(iotVarTemplate));
    }

    @PreAuthorize("@ss.hasPermi('iot:vartpl:edit')")
    @Log(title = "保存变量模板排序", businessType = BusinessType.UPDATE)
    @PutMapping("/updateSort")
    public AjaxResult updateSort(@RequestBody Map<String, String> params)
    {
        String[] varTplIds = params.get("varTplIds").split(",");
        String[] sorts = params.get("sorts").split(",");
        iotVarTemplateService.updateIotVarTemplateSort(varTplIds, sorts);
        return success();
    }

    /**
     * 复制变量模板（连同它下面的分组和变量项一起复制）。
     * 权限单独用 iot:vartpl:copy，不和"新增"混在一起。
     */
    @PreAuthorize("@ss.hasPermi('iot:vartpl:copy')")
    @Log(title = "变量模板", businessType = BusinessType.INSERT)
    @PostMapping("/copy")
    public AjaxResult copy(@RequestBody Map<String, String> params)
    {
        String sourceId = params.get("sourceVarTplId");
        String newName = params.get("newName");
        if (sourceId == null || sourceId.trim().isEmpty()) {
            return error("缺少源模板 ID");
        }
        Long newId = iotVarTemplateService.copyIotVarTemplate(Long.valueOf(sourceId.trim()), newName);
        return success(newId);
    }

    @PreAuthorize("@ss.hasPermi('iot:vartpl:remove')")
    @Log(title = "变量模板", businessType = BusinessType.DELETE)
    @DeleteMapping("/{varTplIds}")
    public AjaxResult remove(@PathVariable Long[] varTplIds)
    {
        return toAjax(iotVarTemplateService.deleteIotVarTemplateByVarTplIds(varTplIds));
    }
}
