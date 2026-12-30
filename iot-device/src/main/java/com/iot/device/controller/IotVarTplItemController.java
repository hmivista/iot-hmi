package com.iot.device.controller;

import com.iot.common.annotation.Log;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.enums.BusinessType;
import com.iot.device.domain.IotVarTplItem;
import com.iot.device.service.IIotVarTplItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/vartpl/variable")
public class IotVarTplItemController extends BaseController
{
    @Autowired
    private IIotVarTplItemService iotVarTplItemService;

    @PreAuthorize("@ss.hasAnyPermi('vartpl:variable:list,iot:vartpl:list')")
    @GetMapping("/list")
    public TableDataInfo list(IotVarTplItem item)
    {
        startPage();
        List<IotVarTplItem> list = iotVarTplItemService.selectIotVarTplItemList(item);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:query')")
    @GetMapping(value = "/{varItemId}")
    public AjaxResult getInfo(@PathVariable("varItemId") Long varItemId)
    {
        return success(iotVarTplItemService.selectIotVarTplItemByVarItemId(varItemId));
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:add')")
    @Log(title = "模板变量", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody IotVarTplItem item)
    {
        return toAjax(iotVarTplItemService.insertIotVarTplItem(item));
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:edit')")
    @Log(title = "模板变量", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody IotVarTplItem item)
    {
        return toAjax(iotVarTplItemService.updateIotVarTplItem(item));
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:edit')")
    @Log(title = "保存模板变量排序", businessType = BusinessType.UPDATE)
    @PutMapping("/updateSort")
    public AjaxResult updateSort(@RequestBody Map<String, String> params)
    {
        String[] varItemIds = params.get("varItemIds").split(",");
        String[] sorts = params.get("sorts").split(",");
        iotVarTplItemService.updateIotVarTplItemSort(varItemIds, sorts);
        return success();
    }


    @PreAuthorize("@ss.hasPermi('vartpl:variable:edit')")
    @Log(title = "移动模板变量分组", businessType = BusinessType.UPDATE)
    @PutMapping("/moveGroup")
    public AjaxResult moveGroup(@RequestBody Map<String, Object> params)
    {
        Object idsObj = params.get("varItemIds");
        Object groupObj = params.get("varGroupId");
        if (idsObj == null || groupObj == null)
        {
            return error("参数不完整");
        }
        Long varGroupId = Long.valueOf(String.valueOf(groupObj));
        Long[] varItemIds;
        if (idsObj instanceof java.util.Collection)
        {
            java.util.Collection<?> col = (java.util.Collection<?>) idsObj;
            varItemIds = col.stream().map(v -> Long.valueOf(String.valueOf(v))).toArray(Long[]::new);
        }
        else
        {
            String[] parts = String.valueOf(idsObj).split(",");
            varItemIds = java.util.Arrays.stream(parts)
                    .filter(s -> s != null && !s.trim().isEmpty())
                    .map(s -> Long.valueOf(s.trim()))
                    .toArray(Long[]::new);
        }
        return toAjax(iotVarTplItemService.moveItemsToGroup(varItemIds, varGroupId));
    }

    @PreAuthorize("@ss.hasPermi('vartpl:variable:remove')")
    @Log(title = "模板变量", businessType = BusinessType.DELETE)
    @DeleteMapping("/{varItemIds}")
    public AjaxResult remove(@PathVariable Long[] varItemIds)
    {
        return toAjax(iotVarTplItemService.deleteIotVarTplItemByVarItemIds(varItemIds));
    }
}
