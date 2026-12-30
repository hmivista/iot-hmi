package com.iot.framework.web.service;

import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.domain.model.LoginUser;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.enums.UserStatus;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.StringUtils;
import com.iot.tenant.datasource.TenantDeptResolver;
import com.iot.system.service.ISysUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/** 主库认证账号，租户库加载权限。 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService
{
    private static final Logger log = LoggerFactory.getLogger(UserDetailsServiceImpl.class);

    @Resource private ISysUserService userService;
    @Resource private SysPermissionService permissionService;
    @Resource private TenantDeptResolver tenantDeptResolver;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException
    {
        TenantContext.clear();
        try
        {
            SysUser user = userService.selectUserByUserName(username);
            if (StringUtils.isNull(user))
            {
                log.info("登录用户：{} 不存在.", username);
                throw new ServiceException("登录用户：" + username + " 不存在");
            }
            if (UserStatus.DELETED.getCode().equals(user.getDelFlag()))
            {
                log.info("登录用户：{} 已被删除.", username);
                throw new ServiceException("对不起，您的账号：" + username + " 已被删除");
            }
            if (UserStatus.DISABLE.getCode().equals(user.getStatus()))
            {
                log.info("登录用户：{} 已被停用.", username);
                throw new ServiceException("对不起，您的账号：" + username + " 已停用");
            }

            Integer dbNum = user.getDbNum();
            LoginUser loginUser;
            if (dbNum != null && dbNum > 0)
            {
                if (StringUtils.isEmpty(user.getDeptNo()))
                {
                    throw new ServiceException("账号缺少组织编号，请先执行多租户数据迁移");
                }
                TenantDeptResolver.TenantRoute route = tenantDeptResolver.resolve(user.getDeptNo());
                TenantContext.set(route.getDeptNo(), route.getDbName());
                // 角色与权限存放在组织库，必须切库后重新加载，否则权限为空。
                SysUser tenantUser = userService.selectUserByUserName(username);
                if (StringUtils.isNull(tenantUser))
                {
                    log.error("组织库中缺少账号：{}，deptNo={}, dbName={}", username,
                            route.getDeptNo(), route.getDbName());
                    throw new ServiceException("组织数据尚未初始化，请联系平台管理员");
                }
                loginUser = new LoginUser(tenantUser.getUserId(), tenantUser.getDeptId(), tenantUser,
                        permissionService.getMenuPermission(tenantUser));
                loginUser.setDeptNo(route.getDeptNo());
                loginUser.setDbName(route.getDbName());
            }
            else
            {
                // 平台管理员不进入任何租户库。
                loginUser = new LoginUser(user.getUserId(), user.getDeptId(), user,
                        permissionService.getMenuPermission(user));
            }
            return loginUser;
        }
        finally
        {
            TenantContext.clear();
        }
    }
}
