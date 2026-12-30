package com.iot.framework.security.filter;

import com.iot.common.core.domain.model.LoginUser;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.utils.StringUtils;
import com.iot.framework.datasource.DynamicDataSourceContextHolder;
import com.iot.tenant.datasource.TenantDeptResolver;
import com.iot.framework.web.service.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 在 Controller、Service 和 MyBatis 之前恢复租户上下文。 */
@Component
public class JwtAuthenticationTokenFilter extends OncePerRequestFilter
{
    @Autowired private TokenService tokenService;
    @Autowired private TenantDeptResolver tenantDeptResolver;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException
    {
        TenantContext.clear();
        try
        {
            LoginUser loginUser = tokenService.getLoginUser(request);
            if (StringUtils.isNotNull(loginUser) && StringUtils.isNull(SecurityUtils.getAuthentication()))
            {
                if (StringUtils.isNotEmpty(loginUser.getDeptNo()))
                {
                    // 短 TTL 缓存内完成组织状态校验，停用组织不能继续使用旧 token。
                    TenantDeptResolver.TenantRoute route;
                    try
                    {
                        route = tenantDeptResolver.resolve(loginUser.getDeptNo());
                    }
                    catch (ServiceException e)
                    {
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, e.getMessage());
                        return;
                    }
                    TenantContext.set(route.getDeptNo(), route.getDbName());
                    loginUser.setDbName(route.getDbName());
                }
                tokenService.verifyToken(loginUser);
                UsernamePasswordAuthenticationToken authenticationToken =
                        new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
            chain.doFilter(request, response);
        }
        finally
        {
            TenantContext.clear();
            DynamicDataSourceContextHolder.clearDataSourceType();
        }
    }
}