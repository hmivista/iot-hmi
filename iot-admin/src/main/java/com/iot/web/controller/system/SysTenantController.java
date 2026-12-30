package com.iot.web.controller.system;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.StringUtils;
import com.iot.tenant.datasource.TenantDataSourceRegistry;
import com.iot.tenant.datasource.TenantDeptResolver;
import com.iot.tenant.service.ITenantService;
import com.iot.tenant.db.ITenantDbService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 平台级组织管理，不对普通租户用户开放。 */
@RestController
@RequestMapping("/system/organization")
public class SysTenantController extends BaseController
{
    @Resource private ITenantService tenantService;
    @Resource private ITenantDbService tenantDbService;
    @Resource private TenantDeptResolver tenantDeptResolver;
    @Resource private TenantDataSourceRegistry dataSourceRegistry;

    @PreAuthorize("@ss.hasPermi('platform:tenant:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysDept query)
    {
        startPage();
        List<SysDept> list = tenantService.selectTenantList(query);
        return getDataTable(list);
    }

    /** 下拉用的组织清单：菜单配置里挑一个组织预览用 */
    @PreAuthorize("@ss.hasPermi('platform:tenant:list')")
    @GetMapping("/options")
    public AjaxResult options()
    {
        List<SysDept> list = tenantService.selectTenantList(new SysDept());
        List<Map<String, Object>> options = new java.util.ArrayList<>();
        for (SysDept dept : list)
        {
            if (StringUtils.isEmpty(dept.getDbName()))
            {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("deptNo", dept.getDeptNo());
            item.put("deptName", dept.getDeptName());
            item.put("dbName", dept.getDbName());
            options.add(item);
        }
        return AjaxResult.success(options);
    }

    @PreAuthorize("@ss.hasPermi('platform:tenant:retry')")
    @PostMapping("/retry/{deptNo}")
    public AjaxResult retry(@PathVariable String deptNo)
    {
        SysDept organization = tenantService.selectTenant(deptNo);
        if (organization == null || StringUtils.isEmpty(organization.getDbName()))
        {
            return AjaxResult.error("组织不存在");
        }
        SysUser owner = tenantService.selectOwner(organization.getDeptId());
        if (owner == null)
        {
            return AjaxResult.error("组织创建者不存在，不能自动重试");
        }
        try
        {
            tenantDbService.provisionTenant(organization, owner);
            dataSourceRegistry.register(organization.getDbName());
            tenantService.markStatus(organization.getDeptId(), "1", null);
            tenantDeptResolver.evict(deptNo);
            return AjaxResult.success("初始化成功");
        }
        catch (Exception e)
        {
            tenantService.markStatus(organization.getDeptId(), "2", e.getMessage());
            dataSourceRegistry.evict(organization.getDbName());
            throw new ServiceException("初始化重试失败，请查看组织失败原因");
        }
    }

    /** 按主库结构增量同步单个组织库：建表、补列、补索引、复制基础数据。 */
    @PreAuthorize("@ss.hasPermi('platform:tenant:edit')")
    @PostMapping("/sync-schema/{deptNo}")
    public AjaxResult syncSchema(@PathVariable String deptNo)
    {
        SysDept organization = tenantService.selectTenant(deptNo);
        if (organization == null || StringUtils.isEmpty(organization.getDbName()))
        {
            return AjaxResult.error("组织不存在或未分配数据库");
        }
        return AjaxResult.success("同步完成", tenantDbService.syncSchema(organization.getDbName()));
    }

    /** 主库改表后，一键把所有组织库补齐到同一结构。 */
    @PreAuthorize("@ss.hasPermi('platform:tenant:edit')")
    @PostMapping("/sync-schema-all")
    public AjaxResult syncSchemaAll()
    {
        List<SysDept> organizations = tenantService.selectTenantList(new SysDept());
        Map<String, String> results = new LinkedHashMap<>();
        int success = 0;
        int failed = 0;
        for (SysDept organization : organizations)
        {
            if (StringUtils.isEmpty(organization.getDbName()))
            {
                continue;
            }
            try
            {
                results.put(organization.getDeptNo(), tenantDbService.syncSchema(organization.getDbName()));
                success++;
            }
            catch (Exception e)
            {
                results.put(organization.getDeptNo(), "失败：" + e.getMessage());
                failed++;
            }
        }
        return AjaxResult.success("同步完成：成功 " + success + "，失败 " + failed).put("results", results);
    }

    @PreAuthorize("@ss.hasPermi('platform:tenant:edit')")
    @PostMapping("/change-status/{deptNo}")
    public AjaxResult changeStatus(@PathVariable String deptNo, @RequestBody Map<String, String> body)
    {
        String status = body.get("dbStatus");
        if (!"1".equals(status) && !"3".equals(status))
        {
            return AjaxResult.error("只支持正常(1)或停用(3)");
        }
        SysDept organization = tenantService.selectTenant(deptNo);
        if (organization == null)
        {
            return AjaxResult.error("组织不存在");
        }
        if ("1".equals(status) && !"1".equals(organization.getDbStatus())
                && !"3".equals(organization.getDbStatus()))
        {
            return AjaxResult.error("初始化未完成的组织不能直接启用，请先重试初始化");
        }
        tenantService.updateTenantStatus(organization.getDeptId(), status);
        tenantDeptResolver.evict(deptNo);
        if ("3".equals(status))
        {
            dataSourceRegistry.evict(organization.getDbName());
        }
        return AjaxResult.success();
    }
}
