package com.iot.common.filter;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import com.iot.common.utils.StringUtils;

/**
 * Repeatable 过滤器
 * 
 * @author ruoyi
 */
public class RepeatableFilter implements Filter
{
    private static final Logger log = LoggerFactory.getLogger(RepeatableFilter.class);

    @Override
    public void init(FilterConfig filterConfig) throws ServletException
    {

    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException
    {
        ServletRequest requestWrapper = null;
        if (request instanceof HttpServletRequest
                && StringUtils.startsWithIgnoreCase(request.getContentType(), MediaType.APPLICATION_JSON_VALUE))
        {
            requestWrapper = new RepeatedlyRequestWrapper((HttpServletRequest) request, response);
        }
        try
        {
            if (null == requestWrapper)
            {
                chain.doFilter(request, response);
            }
            else
            {
                chain.doFilter(requestWrapper, response);
            }
        }
        catch (IOException e)
        {
            // 忽略客户端断开连接的异常
            if (e.getMessage() != null && (e.getMessage().contains("Broken pipe") 
                    || e.getMessage().contains("Connection reset")
                    || e.getMessage().contains("SocketTimeoutException")
                    || e.getMessage().contains("AsyncRequestNotUsableException")))
            {
                log.warn("客户端连接已断开: {}", e.getMessage());
            }
            else
            {
                throw e;
            }
        }
    }

    @Override
    public void destroy()
    {

    }
}
