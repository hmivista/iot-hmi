package com.iot.web.controller.system;

import java.util.Date;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.iot.common.constant.Constants;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.domain.entity.SysMenu;
import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.domain.model.LoginBody;
import com.iot.common.core.domain.model.LoginUser;
import com.iot.common.core.text.Convert;
import com.iot.common.utils.DateUtils;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.core.redis.RedisCache;
import com.iot.common.utils.StringUtils;
import com.iot.framework.web.service.SysLoginService;
import com.iot.framework.web.service.SysPermissionService;
import com.iot.framework.web.service.TokenService;
import com.iot.system.service.ISysConfigService;
import com.iot.system.service.ISysMenuService;
import com.iot.web.service.TenantMenuPoolService;

import java.util.concurrent.TimeUnit;

/**
 * 登录验证
 * 
 * @author ruoyi
 */
@RestController
public class SysLoginController
{
    @Autowired
    private SysLoginService loginService;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private TenantMenuPoolService tenantMenuPoolService;

    @Autowired
    private RedisCache redisCache;

    /**
     * 登录方法
     * 
     * @param loginBody 登录信息
     * @return 结果
     */
    @PostMapping("/login")
    public AjaxResult login(@RequestBody LoginBody loginBody)
    {
        AjaxResult ajax = AjaxResult.success();
        // 生成令牌
        String token = loginService.login(loginBody.getUsername(), loginBody.getPassword(), loginBody.getCode(),
                loginBody.getUuid());
        ajax.put(Constants.TOKEN, token);
        return ajax;
    }

    /** 新 token 首次 getInfo 时按保存的模式恢复该组织的菜单 */
    private void applyTenantMenuMode(LoginUser loginUser)
    {
        if (loginUser == null)
        {
            return;
        }
        String deptNo = loginUser.getDeptNo();
        if (StringUtils.isEmpty(deptNo) || StringUtils.isEmpty(loginUser.getDbName()))
        {
            return;
        }
        String cacheKey = "tenant:menu:mode:applied:" + loginUser.getToken();
        try
        {
            if (redisCache.getCacheObject(cacheKey) != null)
            {
                return;
            }
            redisCache.setCacheObject(cacheKey, "1", 1, TimeUnit.DAYS);
            tenantMenuPoolService.applySavedMode(deptNo);
        }
        catch (Exception e)
        {
            // 恢复菜单失败不能影响登录
        }
    }

    /**
     * 获取用户信息
     * 
     * @return 用户信息
     */
    @GetMapping("getInfo")
    public AjaxResult getInfo()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        SysUser user = loginUser.getUser();
        // 角色集合
        Set<String> roles = permissionService.getRolePermission(user);
        // 权限集合
        Set<String> permissions = permissionService.getMenuPermission(user);
        if (!loginUser.getPermissions().equals(permissions))
        {
            loginUser.setPermissions(permissions);
            tokenService.refreshToken(loginUser);
        }
        // 新登录按保存过的菜单模式把组织库套回来（一个 token 只做一次），
        // 避免退出再登录后看到的是另一套菜单，像是"被初始化"
        applyTenantMenuMode(loginUser);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("user", user);
        ajax.put("roles", roles);
        ajax.put("permissions", permissions);
        ajax.put("isPasswordExpired", passwordIsExpiration(user.getPwdUpdateDate()));
        // 前端 MQTT 订阅需要组织编号；平台账号为空。
        ajax.put("deptNo", loginUser.getDeptNo());
        return ajax;
    }

    /**
     * 获取路由信息
     * 
     * @return 路由信息
     */
    @GetMapping("getRouters")
    public AjaxResult getRouters()
    {
        Long userId = SecurityUtils.getUserId();
        List<SysMenu> menus = menuService.selectMenuTreeByUserId(userId);
        return AjaxResult.success(menuService.buildMenus(menus));
    }
    
    // 检查密码是否过期
    public boolean passwordIsExpiration(Date pwdUpdateDate)
    {
        Integer passwordValidateDays = Convert.toInt(configService.selectConfigByKey("sys.account.passwordValidateDays"));
        if (passwordValidateDays != null && passwordValidateDays > 0)
        {
            if (StringUtils.isNull(pwdUpdateDate))
            {
                // 如果从未修改过初始密码，直接提醒过期
                return true;
            }
            Date nowDate = DateUtils.getNowDate();
            return DateUtils.differentDaysByMillisecond(nowDate, pwdUpdateDate) > passwordValidateDays;
        }
        return false;
    }
}
