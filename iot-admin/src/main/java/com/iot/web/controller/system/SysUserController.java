package com.iot.web.controller.system;

import java.util.List;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.ArrayUtils;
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
import org.springframework.web.multipart.MultipartFile;
import com.iot.common.annotation.Log;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysRole;
import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.enums.BusinessType;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.utils.StringUtils;
import com.iot.common.utils.poi.ExcelUtil;
import com.iot.system.service.ISysDeptService;
import com.iot.system.service.ISysPostService;
import com.iot.system.service.ISysRoleService;
import com.iot.system.service.ISysUserService;
import com.iot.tenant.service.TenantUserMirrorService;

/**
 * 用户信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/user")
public class SysUserController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysDeptService deptService;

    @Autowired
    private ISysPostService postService;

    @Autowired
    private TenantUserMirrorService tenantUserMirrorService;

    /**
     * 获取用户列表
     */
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysUser user)
    {
        startPage();
        List<SysUser> list = userService.selectUserList(user);
        return getDataTable(list);
    }

    /**
     * 按组织统计直属用户数（组织树节点人数）
     */
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @GetMapping("/countByDept")
    public AjaxResult countByDept()
    {
        return AjaxResult.success(userService.selectUserCountGroupByDept());
    }

    /**
     * 补齐当前组织库账号在主库的认证镜像（历史数据修复）
     */
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @PostMapping("/mirrorRepair")
    public AjaxResult mirrorRepair()
    {
        int repaired = tenantUserMirrorService.repairCurrentTenant();
        return success("已补齐 " + repaired + " 个账号的登录镜像");
    }

    @Log(title = "用户管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:user:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysUser user)
    {
        List<SysUser> list = userService.selectUserList(user);
        ExcelUtil<SysUser> util = new ExcelUtil<SysUser>(SysUser.class);
        util.exportExcel(response, list, "用户数据");
    }

    @Log(title = "用户管理", businessType = BusinessType.IMPORT)
    @PreAuthorize("@ss.hasPermi('system:user:import')")
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file, boolean updateSupport) throws Exception
    {
        ExcelUtil<SysUser> util = new ExcelUtil<SysUser>(SysUser.class);
        List<SysUser> userList = util.importExcel(file.getInputStream());
        String operName = getUsername();
        String message = userService.importUser(userList, updateSupport, operName);
        if (tenantUserMirrorService.inTenantScope())
        {
            for (SysUser item : userList)
            {
                if (item == null || StringUtils.isEmpty(item.getUserName()))
                {
                    continue;
                }
                SysUser created = userService.selectUserByUserName(item.getUserName());
                if (created != null)
                {
                    tenantUserMirrorService.ensureMirror(created);
                }
            }
        }
        return success(message);
    }

    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<SysUser> util = new ExcelUtil<SysUser>(SysUser.class);
        util.importTemplateExcel(response, "用户数据");
    }

    /**
     * 根据用户编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:user:query')")
    @GetMapping(value = { "/", "/{userId}" })
    public AjaxResult getInfo(@PathVariable(value = "userId", required = false) Long userId)
    {
        AjaxResult ajax = AjaxResult.success();
        if (StringUtils.isNotNull(userId))
        {
            userService.checkUserDataScope(userId);
            SysUser sysUser = userService.selectUserById(userId);
            ajax.put(AjaxResult.DATA_TAG, sysUser);
            ajax.put("postIds", postService.selectPostListByUserId(userId));
            ajax.put("roleIds", sysUser.getRoles().stream().map(SysRole::getRoleId).collect(Collectors.toList()));
        }
        List<SysRole> roles = roleService.selectRoleAll();
        ajax.put("roles", SecurityUtils.isAdmin(userId) ? roles : roles.stream().filter(r -> !r.isAdmin()).collect(Collectors.toList()));
        ajax.put("posts", postService.selectPostAll());
        return ajax;
    }

    /**
     * 新增用户
     */
    @PreAuthorize("@ss.hasPermi('system:user:add')")
    @Log(title = "用户管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody SysUser user)
    {
        // 组织内新建用户如果没选角色，数据权限条件会退化成“无任何数据”，
        // 组织/用户/角色列表全空，这里默认绑定组织内置的普通角色。
        if (TenantContext.isTenant() && (user.getRoleIds() == null || user.getRoleIds().length == 0))
        {
            SysRole commonRole = roleService.selectRoleAll().stream()
                    .filter(role -> "common".equals(role.getRoleKey())).findFirst().orElse(null);
            if (commonRole != null)
            {
                user.setRoleIds(new Long[] { commonRole.getRoleId() });
            }
        }
        deptService.checkDeptDataScope(user.getDeptId());
        roleService.checkRoleDataScope(user.getRoleIds());
        if (!userService.checkUserNameUnique(user))
        {
            return error("新增用户'" + user.getUserName() + "'失败，登录账号已存在");
        }
        else if (StringUtils.isNotEmpty(user.getPhonenumber()) && !userService.checkPhoneUnique(user))
        {
            return error("新增用户'" + user.getUserName() + "'失败，手机号码已存在");
        }
        else if (StringUtils.isNotEmpty(user.getEmail()) && !userService.checkEmailUnique(user))
        {
            return error("新增用户'" + user.getUserName() + "'失败，邮箱账号已存在");
        }
        user.setCreateBy(getUsername());
        user.setPassword(SecurityUtils.encryptPassword(user.getPassword()));
        // 空字符串会与 uk_phone 唯一索引冲突，未填写时统一存 NULL。
        user.setPhonenumber(StringUtils.isEmpty(user.getPhonenumber()) ? null : user.getPhonenumber().trim());
        user.setEmail(StringUtils.isEmpty(user.getEmail()) ? null : user.getEmail().trim());
        int rows = userService.insertUser(user);
        if (rows > 0)
        {
            try
            {
                // 组织库建号后必须同步主库认证镜像，否则该账号无法登录。
                tenantUserMirrorService.afterCreate(user);
            }
            catch (RuntimeException e)
            {
                // 主库写入失败时回滚组织库用户，避免出现“能查到但登不进”的账号。
                userService.deleteUserByIds(new Long[] { user.getUserId() });
                throw e;
            }
        }
        return toAjax(rows);
    }

    /**
     * 平台端删除用户。组织内的账号是认证镜像，真正要删的是组织库那一行，
     * 再通过镜像同步清理主库镜像和成员数，避免组织里残留同名账号占位。
     */
    private AjaxResult removeOnPlatform(Long[] userIds)
    {
        int removed = 0;
        java.util.List<Long> platformIds = new java.util.ArrayList<>();
        for (Long userId : userIds)
        {
            SysUser target = userService.selectUserById(userId);
            if (target == null)
            {
                continue;
            }
            if (StringUtils.isEmpty(target.getDbName()) || StringUtils.isEmpty(target.getDeptNo()))
            {
                platformIds.add(userId);
                continue;
            }
            TenantContext.set(target.getDeptNo(), target.getDbName());
            try
            {
                SysUser inTenant = userService.selectUserByUserName(target.getUserName());
                if (inTenant != null)
                {
                    userService.deleteUserByIds(new Long[] { inTenant.getUserId() });
                    tenantUserMirrorService.afterDelete(java.util.Collections.singletonList(target.getUserName()));
                    removed++;
                }
            }
            finally
            {
                TenantContext.clear();
            }
        }
        if (!platformIds.isEmpty())
        {
            removed += userService.deleteUserByIds(platformIds.toArray(new Long[0]));
        }
        return toAjax(removed > 0 ? 1 : 0);
    }

    /**
     * 平台端改组织账号状态：登录鉴权查主库，组织库里也要同步，
     * 否则组织内会显示一个“启用中却登不进”的账号。
     */
    /**
     * 修改用户
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody SysUser user)
    {
        userService.checkUserAllowed(user);
        userService.checkUserDataScope(user.getUserId());
        deptService.checkDeptDataScope(user.getDeptId());
        roleService.checkRoleDataScope(user.getRoleIds());
        if (!userService.checkUserNameUnique(user))
        {
            return error("修改用户'" + user.getUserName() + "'失败，登录账号已存在");
        }
        else if (StringUtils.isNotEmpty(user.getPhonenumber()) && !userService.checkPhoneUnique(user))
        {
            return error("修改用户'" + user.getUserName() + "'失败，手机号码已存在");
        }
        else if (StringUtils.isNotEmpty(user.getEmail()) && !userService.checkEmailUnique(user))
        {
            return error("修改用户'" + user.getUserName() + "'失败，邮箱账号已存在");
        }
        user.setUpdateBy(getUsername());
        user.setPhonenumber(StringUtils.isEmpty(user.getPhonenumber()) ? null : user.getPhonenumber().trim());
        user.setEmail(StringUtils.isEmpty(user.getEmail()) ? null : user.getEmail().trim());
        SysUser origin = userService.selectUserById(user.getUserId());
        int rows = userService.updateUser(user);
        if (rows > 0 && origin != null)
        {
            if (TenantContext.isTenant())
            {
                tenantUserMirrorService.afterUpdate(origin.getUserName(), user);
            }
            else if (StringUtils.isNotEmpty(origin.getDeptNo()))
            {
                // 平台端改的是主库镜像，而登录校验读组织库账号，必须回流一份
                SysUser patch = new SysUser();
                patch.setUserName(origin.getUserName());
                patch.setNickName(user.getNickName());
                patch.setEmail(user.getEmail());
                patch.setPhonenumber(user.getPhonenumber());
                patch.setSex(user.getSex());
                patch.setAvatar(user.getAvatar());
                patch.setStatus(user.getStatus());
                patch.setUpdateBy(user.getUpdateBy());
                tenantUserMirrorService.syncToTenant(origin.getDeptNo(), patch);
            }
        }
        return toAjax(rows);
    }

    /**
     * 删除用户
     */
    @PreAuthorize("@ss.hasPermi('system:user:remove')")
    @Log(title = "用户管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{userIds}")
    public AjaxResult remove(@PathVariable Long[] userIds)
    {
        if (ArrayUtils.contains(userIds, getUserId()))
        {
            return error("当前用户不能删除");
        }
        if (!TenantContext.isTenant())
        {
            return removeOnPlatform(userIds);
        }
        List<String> userNames = new java.util.ArrayList<>();
        for (Long userId : userIds)
        {
            SysUser target = userService.selectUserById(userId);
            if (target != null)
            {
                userNames.add(target.getUserName());
            }
        }
        int rows = userService.deleteUserByIds(userIds);
        if (rows > 0)
        {
            tenantUserMirrorService.afterDelete(userNames);
        }
        return toAjax(rows);
    }

    /**
     * 重置密码
     */
    @PreAuthorize("@ss.hasPermi('system:user:resetPwd')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PutMapping("/resetPwd")
    public AjaxResult resetPwd(@RequestBody SysUser user)
    {
        // 超管（userId=1）只允许本人改自己的密码，其他角色对该账号仍不可操作
        boolean selfAdmin = user.getUserId() != null && user.getUserId() == 1L && SecurityUtils.isAdmin();
        if (!selfAdmin)
        {
            userService.checkUserAllowed(user);
        }
        userService.checkUserDataScope(user.getUserId());
        user.setPassword(SecurityUtils.encryptPassword(user.getPassword()));
        user.setUpdateBy(getUsername());
        SysUser origin = userService.selectUserById(user.getUserId());
        int rows = userService.resetPwd(user);
        if (rows > 0 && origin != null)
        {
            if (TenantContext.isTenant())
            {
                tenantUserMirrorService.afterPasswordChange(origin.getUserName(), user.getPassword());
            }
            else if (StringUtils.isNotEmpty(origin.getDeptNo()))
            {
                // 平台端重置密码只改主库时，租户用户仍能用旧密码登录，这里同步密文到组织库
                SysUser patch = new SysUser();
                patch.setUserName(origin.getUserName());
                patch.setPassword(user.getPassword());
                patch.setUpdateBy(user.getUpdateBy());
                tenantUserMirrorService.syncToTenant(origin.getDeptNo(), patch);
            }
        }
        return toAjax(rows);
    }

    /**
     * 获取用户项目关联
     */
    @PreAuthorize("@ss.hasPermi('system:user:query')")
    @GetMapping("/authProject/{userId}")
    public AjaxResult authProject(@PathVariable("userId") Long userId)
    {
        AjaxResult ajax = AjaxResult.success();
        SysUser user = userService.selectUserById(userId);
        ajax.put("user", user);
        ajax.put("projectIds", userService.selectUserProjectList(userId));
        return ajax;
    }

    /**
     * 保存用户项目关联
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PutMapping("/authProject")
    public AjaxResult insertAuthProject(@RequestBody SysUser user)
    {
        userService.checkUserDataScope(user.getUserId());
        userService.insertUserProjectAuth(user.getUserId(), user.getProjectIds());
        return success();
    }

    /**
     * 状态修改
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public AjaxResult changeStatus(@RequestBody SysUser user)
    {
        userService.checkUserAllowed(user);
        userService.checkUserDataScope(user.getUserId());
        user.setUpdateBy(getUsername());
        SysUser origin = userService.selectUserById(user.getUserId());
        int rows = userService.updateUserStatus(user);
        if (rows > 0 && origin != null)
        {
            if (TenantContext.isTenant())
            {
                tenantUserMirrorService.afterStatusChange(origin.getUserName(), user.getStatus());
            }
            else if (StringUtils.isNotEmpty(origin.getDeptNo()))
            {
                SysUser patch = new SysUser();
                patch.setUserName(origin.getUserName());
                patch.setStatus(user.getStatus());
                patch.setUpdateBy(user.getUpdateBy());
                tenantUserMirrorService.syncToTenant(origin.getDeptNo(), patch);
            }
        }
        return toAjax(rows);
    }

    /**
     * 根据用户编号获取授权角色
     */
    @PreAuthorize("@ss.hasPermi('system:user:query')")
    @GetMapping("/authRole/{userId}")
    public AjaxResult authRole(@PathVariable("userId") Long userId)
    {
        AjaxResult ajax = AjaxResult.success();
        SysUser user = userService.selectUserById(userId);
        List<SysRole> roles = roleService.selectRolesByUserId(userId);
        ajax.put("user", user);
        ajax.put("roles", SecurityUtils.isAdmin(userId) ? roles : roles.stream().filter(r -> !r.isAdmin()).collect(Collectors.toList()));
        return ajax;
    }

    /**
     * 用户授权角色
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.GRANT)
    @PutMapping("/authRole")
    public AjaxResult insertAuthRole(Long userId, Long[] roleIds)
    {
        userService.checkUserDataScope(userId);
        roleService.checkRoleDataScope(roleIds);
        userService.insertUserAuth(userId, roleIds);
        return success();
    }

    /**
     * 获取部门树列表
     */
//    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @GetMapping("/deptTree")
    public AjaxResult deptTree(SysDept dept)
    {
        return success(deptService.selectDeptTreeList(dept));
    }
}
