package com.iot.web.controller.monitor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.iot.common.annotation.Log;
import com.iot.common.constant.CacheConstants;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.domain.model.LoginUser;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.core.redis.RedisCache;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.exception.ServiceException;
import com.iot.common.enums.BusinessType;
import com.iot.common.utils.StringUtils;
import com.iot.system.domain.SysUserOnline;
import com.iot.system.service.ISysUserOnlineService;

/**
 * 在线用户监控
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/online")
public class SysUserOnlineController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(SysUserOnlineController.class);

    @Autowired
    private ISysUserOnlineService userOnlineService;

    @Autowired
    private RedisCache redisCache;

    @PreAuthorize("@ss.hasPermi('monitor:online:list')")
    @GetMapping("/list")
    public TableDataInfo list(String ipaddr, String userName)
    {
        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        List<SysUserOnline> userOnlineList = new ArrayList<SysUserOnline>();
        for (String key : keys)
        {
            LoginUser user;
            try
            {
                Object cached = redisCache.getCacheObject(key);
                if (!(cached instanceof LoginUser))
                {
                    // 历史版本或其他系统写入的 key 不参与在线列表。
                    continue;
                }
                user = (LoginUser) cached;
            }
            catch (Exception e)
            {
                // 单条脏数据不能让整页在线列表 500。
                log.warn("跳过无法解析的在线用户缓存: key={}, {}", key, e.getMessage());
                continue;
            }
            if (TenantContext.isTenant()
                    && !Objects.equals(TenantContext.getDeptNo(), user.getDeptNo()))
            {
                continue;
            }
            if (StringUtils.isNotEmpty(ipaddr) && StringUtils.isNotEmpty(userName))
            {
                userOnlineList.add(userOnlineService.selectOnlineByInfo(ipaddr, userName, user));
            }
            else if (StringUtils.isNotEmpty(ipaddr))
            {
                userOnlineList.add(userOnlineService.selectOnlineByIpaddr(ipaddr, user));
            }
            else if (StringUtils.isNotEmpty(userName) && StringUtils.isNotNull(user.getUser()))
            {
                userOnlineList.add(userOnlineService.selectOnlineByUserName(userName, user));
            }
            else
            {
                userOnlineList.add(userOnlineService.loginUserToUserOnline(user));
            }
        }
        userOnlineList.removeAll(Collections.singleton(null));
        // Redis 的 keys 顺序本身不保证，之前只做了一次 reverse，列表顺序等于随机；
        // 这里按登录时间倒序排列，最近登录的排在最前
        userOnlineList.sort(Comparator.comparing(SysUserOnline::getLoginTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return getDataTable(userOnlineList);
    }

    /**
     * 强退用户
     */
    @PreAuthorize("@ss.hasPermi('monitor:online:forceLogout')")
    @Log(title = "在线用户", businessType = BusinessType.FORCE)
    @DeleteMapping("/{tokenId}")
    public AjaxResult forceLogout(@PathVariable String tokenId)
    {
        String cacheKey = CacheConstants.LOGIN_TOKEN_KEY + tokenId;
        if (TenantContext.isTenant())
        {
            LoginUser user = redisCache.getCacheObject(cacheKey);
            if (user != null && !Objects.equals(TenantContext.getDeptNo(), user.getDeptNo()))
            {
                throw new ServiceException("不能强退其他租户的在线用户");
            }
        }
        redisCache.deleteObject(cacheKey);
        return success();
    }
}
