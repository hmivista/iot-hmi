package com.iot.tenant.db;

import com.iot.common.core.tenant.TenantProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Locale;

/**
 * 租户库地址解析。
 *
 * <p>租户库正常应与主库同实例（只在库名上隔离），但配置里常见 docker 服务名（如 db2）。
 * 当配置的 host 在当前进程内不可达（DNS 解析失败、端口不通，比如后端没有加入 compose 网络、或本地直连本机 MySQL），
 * 这里会回退到「主数据源实际连接的主机」，并在日志中留下告警，避免注册链路直接整段失败。</p>
 */
@Component
public class TenantEndpointResolver
{
    private static final Logger log = LoggerFactory.getLogger(TenantEndpointResolver.class);
    private static final String MYSQL_PREFIX = "jdbc:mysql://";

    @Resource
    private TenantProperties tenantProperties;

    @Resource(name = "masterDataSource")
    private DataSource masterDataSource;

    private volatile Endpoint endpoint;

    public String host()
    {
        return endpoint().getHost();
    }

    public int port()
    {
        return endpoint().getPort();
    }

    public String describe()
    {
        try
        {
            Endpoint current = endpoint();
            return current.getHost() + ":" + current.getPort();
        }
        catch (Exception e)
        {
            TenantProperties.DataSource properties = tenantProperties.getDatasource();
            return properties.getHost() + ":" + properties.getPort();
        }
    }

    public boolean isFallback()
    {
        return endpoint().isFallback();
    }

    public String buildUrl(String dbName)
    {
        return MYSQL_PREFIX + describe() + "/" + dbName + "?" + params();
    }

    public String buildServerUrl()
    {
        return MYSQL_PREFIX + describe() + "/?" + params();
    }

    /**
     * 连接出现网络类故障时调用：若当前用的不是主库地址，则切换到主库地址，返回 true 表示可以重试一次。
     */
    public synchronized boolean fallbackToMaster(Throwable cause)
    {
        Endpoint current = endpoint();
        if (current.isFallback())
        {
            return false;
        }
        Endpoint master = masterEndpoint();
        if (master == null)
        {
            return false;
        }
        if (master.getHost().equalsIgnoreCase(current.getHost()) && master.getPort() == current.getPort())
        {
            // 配置地址就是主库地址，换地址重试没有意义。
            return false;
        }
        log.warn("租户库地址不可达，自动回退为主库地址: configured={}, fallback={}, cause={}",
                describe(), master.getHost() + ":" + master.getPort(), rootMessage(cause));
        endpoint = master;
        return true;
    }

    /** 配置变更或运维手工修复后，允许重新解析一次。 */
    public synchronized void invalidate()
    {
        endpoint = null;
    }

    private Endpoint endpoint()
    {
        Endpoint current = endpoint;
        if (current != null)
        {
            return current;
        }
        synchronized (this)
        {
            if (endpoint == null)
            {
                endpoint = resolveInitial();
            }
            return endpoint;
        }
    }

    private Endpoint resolveInitial()
    {
        TenantProperties.DataSource properties = tenantProperties.getDatasource();
        String configuredHost = trim(properties.getHost());
        int configuredPort = properties.getPort();
        if (configuredHost == null)
        {
            Endpoint master = masterEndpoint();
            if (master != null)
            {
                log.warn("tenant.datasource.host 未配置，使用主库地址: {}", describeOf(master));
                return master;
            }
            throw new IllegalStateException("tenant.datasource.host 未配置，且无法从主数据源解析地址");
        }
        if (resolvable(configuredHost))
        {
            log.info("租户库地址: {}:{}", configuredHost, configuredPort);
            return new Endpoint(configuredHost, configuredPort, false);
        }
        Endpoint master = masterEndpoint();
        if (master != null && !configuredHost.equalsIgnoreCase(master.getHost()))
        {
            log.warn("租户库主机名无法解析: {}:{}，自动改用主库地址 {}；"
                    + "如需使用独立实例，请配置 tenant.datasource.host 或环境变量 TENANT_DB_HOST",
                    configuredHost, configuredPort, describeOf(master));
            return master;
        }
        log.error("租户库主机名无法解析: {}:{}，且主库地址不可用作回退", configuredHost, configuredPort);
        return new Endpoint(configuredHost, configuredPort, false);
    }

    private Endpoint masterEndpoint()
    {
        try (Connection connection = masterDataSource.getConnection())
        {
            String url = connection.getMetaData().getURL();
            Endpoint endpoint = parse(url);
            if (endpoint == null)
            {
                log.warn("无法从主数据源 URL 解析主机地址: {}", url);
            }
            return endpoint;
        }
        catch (Exception e)
        {
            log.warn("读取主数据源地址失败: {}", rootMessage(e));
            return null;
        }
    }

    private Endpoint parse(String url)
    {
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith(MYSQL_PREFIX))
        {
            return null;
        }
        String rest = url.substring(MYSQL_PREFIX.length());
        int slash = rest.indexOf('/');
        String authority = slash > 0 ? rest.substring(0, slash) : rest;
        // 多主机（host1:3306,host2:3306）取第一个可用地址的形态。
        int comma = authority.indexOf(',');
        if (comma > 0)
        {
            authority = authority.substring(0, comma);
        }
        String host;
        int port = 3306;
        int colon = authority.lastIndexOf(':');
        if (colon > 0)
        {
            host = authority.substring(0, colon);
            try
            {
                port = Integer.parseInt(authority.substring(colon + 1));
            }
            catch (NumberFormatException ignored)
            {
                port = 3306;
            }
        }
        else
        {
            host = authority;
        }
        host = trim(host);
        if (host == null)
        {
            return null;
        }
        return new Endpoint(host, port, true);
    }

    /**
     * 只做 DNS 解析判断：主机名解析不了通常是配置/网络拓扑问题，可以安全回退；
     * 解析得到地址但端口不通，可能是独立实例临时故障，不能悄悄改写到主库，交给调用方报错。
     */
    private boolean resolvable(String host)
    {
        try
        {
            java.net.InetAddress.getByName(host);
            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    private String params()
    {
        return tenantProperties.getDatasource().buildParams();
    }

    private String describeOf(Endpoint endpoint)
    {
        return endpoint.getHost() + ":" + endpoint.getPort();
    }

    private String rootMessage(Throwable error)
    {
        Throwable current = error;
        while (current.getCause() != null && current.getCause() != current)
        {
            current = current.getCause();
        }
        return current.getClass().getSimpleName() + ": " + current.getMessage();
    }

    private String trim(String value)
    {
        if (value == null)
        {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static final class Endpoint
    {
        private final String host;
        private final int port;
        private final boolean fallback;

        Endpoint(String host, int port, boolean fallback)
        {
            this.host = host;
            this.port = port;
            this.fallback = fallback;
        }

        public String getHost() { return host; }
        public int getPort() { return port; }
        public boolean isFallback() { return fallback; }
    }
}
