package com.iot.web.controller.system;

import com.iot.common.core.domain.AjaxResult;
import com.iot.system.mapper.SysRegionMapper;
import com.iot.tenant.service.ITenantService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/** 注册与组织管理使用的省份接口。 */
@RestController
@RequestMapping("/system/region")
public class SysRegionController
{
    @Resource private SysRegionMapper regionMapper;
    @Resource private ITenantService tenantService;

    @GetMapping("/provinces")
    public AjaxResult provinces()
    {
        return AjaxResult.success(regionMapper.selectProvinces());
    }

    @PreAuthorize("@ss.hasPermi('platform:tenant:list')")
    @GetMapping("/with-count")
    public AjaxResult withCount()
    {
        return AjaxResult.success(tenantService.selectRegionsWithCount());
    }
}
