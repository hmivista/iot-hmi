package com.iot.web.controller.system;

import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.utils.StringUtils;
import com.iot.web.service.TenantMenuPoolService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/** 组织菜单池：平台默认菜单 ↔ 组织自定义菜单的对照与同步。 */
@RestController
@RequestMapping("/system/menu/pool")
public class TenantMenuPoolController extends BaseController
{
    @Resource
    private TenantMenuPoolService tenantMenuPoolService;

    /** 平台默认菜单池 + 该组织已启用的菜单 */
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    @GetMapping("/overview")
    public AjaxResult overview(@RequestParam String deptNo)
    {
        if (StringUtils.isEmpty(deptNo))
        {
            return AjaxResult.error("缺少组织编号");
        }
        return success(tenantMenuPoolService.overview(deptNo));
    }

    /** 平台「配置租户菜单」：全量平台菜单 + 租户通用默认菜单 */
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    @GetMapping("/tenant-default")
    public AjaxResult tenantDefault()
    {
        return success(tenantMenuPoolService.tenantDefaultOverview());
    }

    /** 保存租户通用默认菜单（整表替换） */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PostMapping("/tenant-default/sync")
    public AjaxResult syncTenantDefault(@RequestBody Map<String, Object> body)
    {
        return success(tenantMenuPoolService.syncTenantDefault(toMenuIds(body)));
    }

    /** 调整租户通用默认菜单的先后顺序（默认菜单顺序由平台菜单的 order_num 决定，这里直接写平台 sys_menu） */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PutMapping("/tenant-default/order")
    public AjaxResult reorderTenantDefault(@RequestBody Map<String, Object> body)
    {
        return success(tenantMenuPoolService.reorderDefaultMenus(toMenuIds(body)));
    }

    /** 保存组织菜单来源：系统默认菜单 / 自定义菜单 */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PostMapping("/mode")
    public AjaxResult saveMode(@RequestBody Map<String, Object> body)
    {
        String deptNo = body.get("deptNo") == null ? null : String.valueOf(body.get("deptNo"));
        String mode = body.get("mode") == null ? null : String.valueOf(body.get("mode"));
        if (StringUtils.isEmpty(deptNo))
        {
            return AjaxResult.error("缺少组织编号");
        }
        return success(tenantMenuPoolService.saveMode(deptNo, mode));
    }

    /** 提交组织最终启用的菜单集合：缺的补、多的删 */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PostMapping("/sync")
    public AjaxResult sync(@RequestBody Map<String, Object> body)
    {
        String deptNo = body.get("deptNo") == null ? null : String.valueOf(body.get("deptNo"));
        if (StringUtils.isEmpty(deptNo))
        {
            return AjaxResult.error("缺少组织编号");
        }
        // mode=default：用主系统配置的租户默认菜单全量覆盖并刷回平台名称/图标/状态
        // mode=custom ：按提交集合增删，名称等以自定义快照为准
        String mode = body.get("mode") == null ? "custom" : String.valueOf(body.get("mode"));
        return success(tenantMenuPoolService.sync(deptNo, toMenuIds(body), mode));
    }

    /** 保存单条菜单的自定义展示值（只写快照，保存时统一落库） */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PostMapping("/custom")
    public AjaxResult saveCustom(@RequestBody Map<String, Object> body)
    {
        String deptNo = body.get("deptNo") == null ? null : String.valueOf(body.get("deptNo"));
        Object menuId = body.get("menuId");
        if (menuId == null)
        {
            return AjaxResult.error("缺少菜单ID");
        }
        String menuName = body.get("menuName") == null ? "" : String.valueOf(body.get("menuName"));
        String menuNameEn = body.get("menuNameEn") == null ? "" : String.valueOf(body.get("menuNameEn"));
        String icon = body.get("icon") == null ? null : String.valueOf(body.get("icon"));
        // 外链菜单才传 path，没传表示不修改这条菜单的地址
        String path = body.get("path") == null ? null : String.valueOf(body.get("path"));
        // parentId 只有显式传了才改（0 = 挪到顶级），没传就沿用原来的上级
        Object parentId = body.get("parentId");
        // 没带组织编号 = 平台在「配置租户菜单」页直接改平台菜单，落 sys_menu，不写租户快照
        if (StringUtils.isEmpty(deptNo))
        {
            return success(tenantMenuPoolService.updatePlatformMenuName(Long.valueOf(String.valueOf(menuId)),
                    menuName, menuNameEn, icon, parentId));
        }
        return success(tenantMenuPoolService.saveCustomName(deptNo, Long.valueOf(String.valueOf(menuId)),
                menuName, menuNameEn, icon, parentId, path));
    }

    /** 组织在「自定义菜单」里新增一条自建菜单（外部链接 / 内嵌页面 / 菜单组） */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PostMapping("/own")
    public AjaxResult createOwn(@RequestBody Map<String, Object> body)
    {
        String deptNo = body.get("deptNo") == null ? null : String.valueOf(body.get("deptNo"));
        if (StringUtils.isEmpty(deptNo))
        {
            return AjaxResult.error("缺少组织编号");
        }
        return success(tenantMenuPoolService.createOwnMenu(deptNo, body));
    }

    /** 修改自建菜单 */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PutMapping("/own")
    public AjaxResult updateOwn(@RequestBody Map<String, Object> body)
    {
        String deptNo = body.get("deptNo") == null ? null : String.valueOf(body.get("deptNo"));
        if (StringUtils.isEmpty(deptNo))
        {
            return AjaxResult.error("缺少组织编号");
        }
        return success(tenantMenuPoolService.updateOwnMenu(deptNo, body));
    }

    /** 调整自定义菜单里的先后顺序（同一父级内部重排） */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @PutMapping("/order")
    public AjaxResult reorder(@RequestBody Map<String, Object> body)
    {
        String deptNo = body.get("deptNo") == null ? null : String.valueOf(body.get("deptNo"));
        if (StringUtils.isEmpty(deptNo))
        {
            return AjaxResult.error("缺少组织编号");
        }
        return success(tenantMenuPoolService.reorderMenus(deptNo, toMenuIds(body)));
    }

    /** 删除自建菜单（连同它下面的自建子级） */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @DeleteMapping("/own/{menuId}")
    public AjaxResult removeOwn(@PathVariable Long menuId, @RequestParam String deptNo)
    {
        return success(tenantMenuPoolService.deleteOwnMenu(deptNo, menuId));
    }

    private List<Long> toMenuIds(Map<String, Object> body)
    {
        List<Long> menuIds = new java.util.ArrayList<>();
        Object raw = body.get("menuIds");
        if (raw instanceof List)
        {
            for (Object item : (List<?>) raw)
            {
                if (item == null)
                {
                    continue;
                }
                menuIds.add(Long.valueOf(String.valueOf(item)));
            }
        }
        return menuIds;
    }
}
