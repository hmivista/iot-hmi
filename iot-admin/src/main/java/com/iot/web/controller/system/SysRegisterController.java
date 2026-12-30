package com.iot.web.controller.system;

import com.iot.common.core.domain.model.RegisterBody;
import com.iot.common.core.domain.AjaxResult;
import com.iot.framework.web.service.SysRegisterService;
import com.iot.system.service.ISysUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/** 组织注册及注册前唯一性检查。 */
@RestController
public class SysRegisterController
{
    @Resource private SysRegisterService registerService;
    @Resource private ISysUserService userService;

    @PostMapping("/register")
    public AjaxResult register(@RequestBody RegisterBody user)
    {
        return registerService.register(user);
    }

    @GetMapping("/register/checkUserName")
    public AjaxResult checkUserName(@RequestParam String userName)
    {
        // 保持原接口语义：true 表示已存在。
        com.iot.common.core.domain.entity.SysUser query = new com.iot.common.core.domain.entity.SysUser();
        query.setUserName(userName);
        return AjaxResult.success(!userService.checkUserNameUnique(query));
    }
}
