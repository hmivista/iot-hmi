package com.iot.framework.datasource;

import com.iot.common.core.tenant.TenantContext;
import com.iot.tenant.datasource.TenantDataSourceRegistry;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;
import java.util.Map;

/**
 * 优先使用 TenantContext 的显式租户库，其次兼容原 @DataSource 主从路由。
 */
public class DynamicDataSource extends AbstractRoutingDataSource
{
    private final TenantDataSourceRegistry tenantRegistry;

    public DynamicDataSource(DataSource defaultTargetDataSource, Map<Object, Object> targetDataSources,
            TenantDataSourceRegistry tenantRegistry)
    {
        super.setDefaultTargetDataSource(defaultTargetDataSource);
        super.setTargetDataSources(targetDataSources);
        super.afterPropertiesSet();
        this.tenantRegistry = tenantRegistry;
    }

    @Override
    protected Object determineCurrentLookupKey()
    {
        String dbName = TenantContext.getDbName();
        return dbName == null ? DynamicDataSourceContextHolder.getDataSourceType() : dbName;
    }

    @Override
    protected DataSource determineTargetDataSource()
    {
        String dbName = TenantContext.getDbName();
        if (dbName != null)
        {
            return tenantRegistry.get(dbName);
        }
        return super.determineTargetDataSource();
    }
}
