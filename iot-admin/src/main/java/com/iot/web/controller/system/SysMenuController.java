package com.iot.web.controller.system;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.iot.common.annotation.Log;
import com.iot.common.constant.UserConstants;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.domain.entity.SysMenu;
import com.iot.common.core.tenant.MainTenant;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.enums.BusinessType;
import com.iot.common.utils.StringUtils;
import com.iot.system.service.ISysMenuService;
import com.iot.web.service.TenantMenuPoolService;

/**
 * 菜单信息
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/menu")
public class SysMenuController extends BaseController
{
    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private TenantMenuPoolService tenantMenuPoolService;

    /**
     * 获取菜单列表
     */
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    @GetMapping("/list")
    public AjaxResult list(SysMenu menu)
    {
        List<SysMenu> menus = menuService.selectMenuList(menu, getUserId());
        return success(menus);
    }

    /**
     * 根据菜单编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:menu:query')")
    @GetMapping(value = "/{menuId}")
    public AjaxResult getInfo(@PathVariable Long menuId)
    {
        return success(menuService.selectMenuById(menuId));
    }

    /**
     * 获取菜单下拉树列表
     */
    @GetMapping("/treeselect")
    public AjaxResult treeselect(SysMenu menu)
    {
        List<SysMenu> menus = menuService.selectMenuList(menu, getUserId());
        return success(menuService.buildMenuTreeSelect(menus));
    }

    /**
     * 加载对应角色菜单列表树
     */
    @GetMapping(value = "/roleMenuTreeselect/{roleId}")
    public AjaxResult roleMenuTreeselect(@PathVariable("roleId") Long roleId)
    {
        List<SysMenu> menus = menuService.selectMenuList(getUserId());
        AjaxResult ajax = AjaxResult.success();
        ajax.put("checkedKeys", menuService.selectMenuListByRoleId(roleId));
        ajax.put("menus", menuService.buildMenuTreeSelect(menus));
        return ajax;
    }

    /**
     * 新增菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:add')")
    @Log(title = "菜单管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody SysMenu menu)
    {
        if (!menuService.checkMenuNameUnique(menu))
        {
            return error("新增菜单'" + menu.getMenuName() + "'失败，菜单名称已存在");
        }
        // 目录 / 菜单必须有路由地址，否则前端 router 会拿到空 path；按钮不需要
        String path = menu.getPath() == null ? null : menu.getPath().trim();
        if (!"F".equals(menu.getMenuType()) && StringUtils.isEmpty(path))
        {
            return error("新增菜单'" + menu.getMenuName() + "'失败，路由地址不能为空");
        }
        menu.setPath(path);
        if (UserConstants.YES_FRAME.equals(menu.getIsFrame()) && !StringUtils.ishttp(menu.getPath()))
        {
            return error("新增菜单'" + menu.getMenuName() + "'失败，地址必须以http(s)://开头");
        }
        else if (!menuService.checkRouteConfigUnique(menu))
        {
            return error("新增菜单'" + menu.getMenuName() + "'失败，路由名称或地址已存在");
        }
        menu.setCreateBy(getUsername());
        int rows = menuService.insertMenu(menu);
        if (rows > 0 && MainTenant.isMain(TenantContext.getDeptNo()))
        {
            // 平台新增的菜单默认要下发给组织：同步登记「租户默认菜单集」，
            // 否则任何一次按默认集收敛都会把它当成多余项删掉
            tenantMenuPoolService.registerPlatformMenu(menu.getMenuId());
        }
        return toAjax(rows);
    }

    /**
     * 修改菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "菜单管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody SysMenu menu)
    {
        if (!menuService.checkMenuNameUnique(menu))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，菜单名称已存在");
        }
        // 目录 / 菜单必须有路由地址，否则前端 router 会拿到空 path；按钮不需要
        String path = menu.getPath() == null ? null : menu.getPath().trim();
        if (!"F".equals(menu.getMenuType()) && StringUtils.isEmpty(path))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，路由地址不能为空");
        }
        menu.setPath(path);
        if (UserConstants.YES_FRAME.equals(menu.getIsFrame()) && !StringUtils.ishttp(menu.getPath()))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，地址必须以http(s)://开头");
        }
        else if (menu.getMenuId().equals(menu.getParentId()))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，上级菜单不能选择自己");
        }
        else if (!menuService.checkRouteConfigUnique(menu))
        {
            return error("修改菜单'" + menu.getMenuName() + "'失败，路由名称或地址已存在");
        }
        menu.setUpdateBy(getUsername());
        int rows = menuService.updateMenu(menu);
        if (rows > 0)
        {
            // 只刷新默认模式租户的这条菜单；自定义方案组织的名称不覆盖
            tenantMenuPoolService.refreshDefaultMenuDisplay(menu.getMenuId(), menu.getMenuName(),
                    menu.getMenuNameEn(), menu.getIcon(), menu.getParentId(), menu.getOrderNum(), menu.getPath());
            // 路由地址是平台统一配置的：自定义模式租户也要跟随，租户自建菜单不受影响
            tenantMenuPoolService.refreshTenantMenuPath(menu.getMenuId(), menu.getPath());
        }
        return toAjax(rows);
    }

    /**
     * 保存菜单排序
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "保存菜单排序", businessType = BusinessType.UPDATE)
    @PutMapping("/updateSort")
    public AjaxResult updateSort(@RequestBody Map<String, String> params)
    {
        String[] menuIds = params.get("menuIds").split(",");
        String[] orderNums = params.get("orderNums").split(",");
        menuService.updateMenuSort(menuIds, orderNums);
        // 默认模式租户的侧栏顺序也跟随平台菜单
        tenantMenuPoolService.refreshDefaultTenantMenus();
        return success();
    }

    /**
     * 删除菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:remove')")
    @Log(title = "菜单管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{menuId}")
    public AjaxResult remove(@PathVariable("menuId") Long menuId)
    {
        if (menuService.hasChildByMenuId(menuId))
        {
            return warn("存在子菜单,不允许删除");
        }
        if (menuService.checkMenuExistRole(menuId))
        {
            return warn("菜单已分配,不允许删除");
        }
        int rows = menuService.deleteMenuById(menuId);
        if (rows > 0)
        {
            // 清掉租户默认菜单配置里对这条菜单的引用，避免租户切默认菜单时报"菜单不存在"
            tenantMenuPoolService.pruneDefaultMenu(menuId);
        }
        return toAjax(rows);
    }
}