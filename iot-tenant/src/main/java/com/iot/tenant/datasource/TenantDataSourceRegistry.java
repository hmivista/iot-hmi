package com.iot.tenant.datasource;

import com.alibaba.druid.pool.DruidDataSource;
import com.iot.common.core.tenant.TenantProperties;
import com.iot.tenant.db.TenantEndpointResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/** 租户连接池注册中心，支持运行时懒加载、空闲回收和显式失效。 */
@Component
public class TenantDataSourceRegistry
{
    private static final Logger log = LoggerFactory.getLogger(TenantDataSourceRegistry.class);
    private static final Pattern DB_NAME_PATTERN = Pattern.compile(
            "^(iot_system_db_[0-9]{6}_[0-9]{11}|iot_tenant_[0-9]{4,})$");
    private static final long IDLE_EVICT_NANOS = TimeUnit.MINUTES.toNanos(30);

    private final Map<String, PoolHolder> pools = new ConcurrentHashMap<>();

    @Resource private TenantProperties tenantProperties;
    @Resource private TenantEndpointResolver endpointResolver;

    /** 主库数据源由框架层注册，这里按名称注入，避免 iot-tenant 反向依赖 iot-framework。 */
    @Resource(name = "masterDataSource")
    private DataSource masterDataSource;

    /** 主库库名，启动时从主数据源 URL 解析，主租户统一路由到这里。 */
    private volatile String masterDbName;

    /** 可选扩展点：框架层用它把全局 Druid 参数套到租户池上。 */
    @Resource private ObjectProvider<TenantDataSourceCustomizer> customizers;

    @PostConstruct
    public void initMasterDbName()
    {
        this.masterDbName = resolveMasterDbName();
        if (masterDbName == null)
        {
            log.warn("主库名称解析失败，主租户将无法路由到主数据源");
        }
        else
        {
            log.info("main tenant database resolved: {}", masterDbName);
        }
    }

    public DataSource get(String dbName)
    {
        // 主租户复用主库，不能走租户库命名校验，也不能被当作租户池管理。
        if (isMasterDb(dbName))
        {
            return masterDataSource;
        }
        validateDbName(dbName);
        PoolHolder holder = pools.computeIfAbsent(dbName, key -> new PoolHolder(create(key)));
        holder.lastAccessNanos = System.nanoTime();
        return holder.dataSource;
    }

    /** 注册后立即验证连接，避免数据库未就绪却被标记为正常。 */
    public void register(String dbName)
    {
        DataSource dataSource = get(dbName);
        try (Connection connection = dataSource.getConnection())
        {
            if (!connection.isValid(3))
            {
                throw new IllegalStateException("租户数据库连接校验失败");
            }
        }
        catch (Exception e)
        {
            evict(dbName);
            throw new IllegalStateException("租户数据库不可用", e);
        }
    }

    public void evict(String dbName)
    {
        PoolHolder holder = pools.remove(dbName);
        if (holder != null)
        {
            holder.dataSource.close();
        }
    }

    @Scheduled(fixedDelayString = "${tenant.datasource.evict-delay-ms:300000}")
    public void evictIdlePools()
    {
        long now = System.nanoTime();
        pools.forEach((dbName, holder) -> {
            if (now - holder.lastAccessNanos > IDLE_EVICT_NANOS
                    && holder.dataSource.getActiveCount() == 0
                    && holder.dataSource.getPoolingCount() == 0
                    && pools.remove(dbName, holder))
            {
                holder.dataSource.close();
                log.info("idle tenant datasource closed: dbName={}", dbName);
            }
        });
    }

    @PreDestroy
    public void destroy()
    {
        pools.values().forEach(holder -> holder.dataSource.close());
        pools.clear();
    }

    private DruidDataSource create(String dbName)
    {
        TenantProperties.DataSource properties = tenantProperties.getDatasource();
        DruidDataSource dataSource = new DruidDataSource();
        dataSource.setDriverClassName(properties.getDriverClassName());
        dataSource.setUrl(endpointResolver.buildUrl(dbName));
        dataSource.setUsername(properties.getUsername());
        dataSource.setPassword(properties.getPassword());
        customizers.orderedStream().forEach(customizer -> customizer.customize(dataSource));
        dataSource.setInitialSize(0);
        dataSource.setMinIdle(0);
        dataSource.setMaxActive(properties.getMaxActive());
        dataSource.setMaxWait(properties.getMaxWait());
        dataSource.setBreakAfterAcquireFailure(true);
        dataSource.setTimeBetweenConnectErrorMillis(3000L);
        dataSource.setName("tenant-" + dbName);
        return dataSource;
    }

    /** 是否为平台主库，用于把主租户请求直接导回主数据源。 */
    public boolean isMasterDb(String dbName)
    {
        String main = masterDbName;
        return main != null && main.equals(dbName);
    }

    public String getMasterDbName()
    {
        return masterDbName;
    }

    private String resolveMasterDbName()
    {
        try
        {
            if (masterDataSource instanceof DruidDataSource)
            {
                String parsed = parseDbNameFromUrl(((DruidDataSource) masterDataSource).getUrl());
                if (parsed != null)
                {
                    return parsed;
                }
            }
            try (Connection connection = masterDataSource.getConnection())
            {
                return connection.getCatalog();
            }
        }
        catch (Exception e)
        {
            log.warn("主库名称解析异常: {}", e.getMessage());
            return null;
        }
    }

    private static String parseDbNameFromUrl(String url)
    {
        if (url == null)
        {
            return null;
        }
        int query = url.indexOf('?');
        String base = query > 0 ? url.substring(0, query) : url;
        int slash = base.lastIndexOf('/');
        if (slash > 0 && slash < base.length() - 1)
        {
            return base.substring(slash + 1);
        }
        return null;
    }

    private void validateDbName(String dbName)
    {
        if (dbName == null || !DB_NAME_PATTERN.matcher(dbName).matches())
        {
            throw new IllegalArgumentException("非法租户数据库名");
        }
    }

    private static class PoolHolder
    {
        private final DruidDataSource dataSource;
        private volatile long lastAccessNanos = System.nanoTime();

        private PoolHolder(DruidDataSource dataSource)
        {
            this.dataSource = dataSource;
        }
    }
}
