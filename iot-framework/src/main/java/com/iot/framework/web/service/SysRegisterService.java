package com.iot.framework.web.service;

import com.iot.common.constant.Constants;
import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.domain.model.RegisterBody;
import com.iot.common.core.redis.RedisCache;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.exception.ServiceException;
import com.iot.common.exception.user.CaptchaException;
import com.iot.common.exception.user.CaptchaExpireException;
import com.iot.common.utils.StringUtils;
import com.iot.tenant.datasource.TenantDataSourceRegistry;
import com.iot.framework.manager.AsyncManager;
import com.iot.framework.manager.factory.AsyncFactory;
import com.iot.tenant.domain.TenantRegistration;
import com.iot.system.service.ISysConfigService;
import com.iot.tenant.service.ITenantService;
import com.iot.system.service.ISysUserService;
import com.iot.tenant.db.ITenantDbService;
import org.springframework.dao.DuplicateKeyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.regex.Pattern;

/** 组织注册：主库短事务与租户库初始化分离。 */
@Component
public class SysRegisterService
{
    private static final Logger log = LoggerFactory.getLogger(SysRegisterService.class);
    private static final Pattern PHONE = Pattern.compile("^1[0-9]{10}$");
    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9_]{4,20}$");

    @Resource private ISysConfigService configService;
    @Resource private RedisCache redisCache;
    @Resource private ISysUserService userService;
    @Resource private ITenantService tenantService;
    @Resource private ITenantDbService tenantDbService;
    @Resource private TenantDataSourceRegistry dataSourceRegistry;

    public AjaxResult register(RegisterBody body)
    {
        TenantContext.clear();
        try
        {
            validate(body);
            // 先证明租户库可达（含建库权限），否则主库会先落下组织和账号，失败后同一个手机号无法再次注册。
            try
            {
                tenantDbService.checkConnectivity();
            }
            catch (ServiceException e)
            {
                log.error("registration aborted before writing master data: phone={}, cause={}",
                        body.getPhone(), e.getMessage());
                throw new ServiceException("组织数据库初始化失败，请稍后重试或联系平台管理员");
            }
            TenantRegistration registration;
            try
            {
                registration = tenantService.createTenant(body);
            }
            catch (DuplicateKeyException e)
            {
                // 并发注册时唯一索引兜底，避免把数据库异常直接抛给前端。
                throw new ServiceException("账号或手机号已被占用，请更换后重试");
            }
            SysDept organization = registration.getOrganization();
            try
            {
                tenantDbService.provisionTenant(organization, registration.getOwner());
                dataSourceRegistry.register(organization.getDbName());
                tenantService.markStatus(organization.getDeptId(), "1", null);
            }
            catch (Exception e)
            {
                tenantService.markStatus(organization.getDeptId(), "2", e.getMessage());
                dataSourceRegistry.evict(organization.getDbName());
                log.error("tenant provisioning failed: deptNo={}", organization.getDeptNo(), e);
                // 补偿：主库这段写入是本次请求刚做的，物理删除后用户可立即用同一账号重试；
                // 残留的租户库不影响重试（建库与基础数据写入都是幂等的）。
                try
                {
                    tenantService.deleteTenantRegistration(organization.getDeptId(), registration.getOwner().getUserId());
                    log.warn("pending registration rolled back: deptNo={}", organization.getDeptNo());
                }
                catch (Exception cleanupError)
                {
                    log.error("pending registration rollback failed: deptNo={}", organization.getDeptNo(), cleanupError);
                }
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(body.getUsername(),
                        Constants.REGISTER, "组织数据库初始化失败"));
                throw new ServiceException("组织数据库初始化失败，请稍后重试或联系平台管理员");
            }
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(body.getUsername(),
                    Constants.REGISTER, "组织注册成功"));
            return AjaxResult.success("注册成功");
        }
        finally
        {
            TenantContext.clear();
        }
    }

    private void validate(RegisterBody body)
    {
        if (!"true".equals(configService.selectConfigByKey("sys.account.registerUser")))
        {
            throw new ServiceException("当前系统没有开启注册功能");
        }
        if (StringUtils.isEmpty(body.getUsername()) || !USERNAME.matcher(body.getUsername()).matches())
        {
            throw new ServiceException("登录账号须为4-20位字母、数字或下划线");
        }
        if (StringUtils.isEmpty(body.getPassword()))
        {
            throw new ServiceException("密码不能为空");
        }
        if (body.getConfirmPassword() != null && !body.getPassword().equals(body.getConfirmPassword()))
        {
            throw new ServiceException("两次输入的密码不一致");
        }
        if (StringUtils.isEmpty(body.getCompanyName()) || body.getCompanyName().trim().length() > 100)
        {
            throw new ServiceException("公司名称不能为空且不能超过100个字符");
        }
        if (StringUtils.isEmpty(body.getContactName()) || body.getContactName().trim().length() > 30)
        {
            throw new ServiceException("联系人不能为空且不能超过30个字符");
        }
        if (StringUtils.isEmpty(body.getPhone()) || !PHONE.matcher(body.getPhone()).matches())
        {
            throw new ServiceException("手机号格式不正确");
        }
        if (StringUtils.isEmpty(body.getRegionCode()) || !body.getRegionCode().matches("^[0-9]{6}$"))
        {
            throw new ServiceException("请选择正确的省份");
        }
        if (StringUtils.isNotEmpty(body.getEmail())
                && !body.getEmail().matches("^[a-zA-Z0-9_.-]+@[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+$"))
        {
            throw new ServiceException("邮箱格式不正确");
        }
        if (configService.selectCaptchaEnabled())
        {
            validateCaptcha(body.getUsername(), body.getCode(), body.getUuid());
        }
        SysUser userQuery = new SysUser();
        userQuery.setUserName(body.getUsername());
        if (!userService.checkUserNameUnique(userQuery))
        {
            throw new ServiceException("登录账号已被使用");
        }
        userQuery.setPhonenumber(body.getPhone());
        if (!userService.checkPhoneUnique(userQuery))
        {
            throw new ServiceException("手机号已注册组织");
        }
    }

    private void validateCaptcha(String username, String code, String uuid)
    {
        if (StringUtils.isEmpty(code) || StringUtils.isEmpty(uuid))
        {
            throw new ServiceException("验证码不能为空");
        }
        String verifyKey = com.iot.common.constant.CacheConstants.CAPTCHA_CODE_KEY + uuid;
        String captcha = redisCache.getCacheObject(verifyKey);
        redisCache.deleteObject(verifyKey);
        if (captcha == null)
        {
            throw new CaptchaExpireException();
        }
        if (!code.equalsIgnoreCase(captcha))
        {
            throw new CaptchaException();
        }
    }
}
