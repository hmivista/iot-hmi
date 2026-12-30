package com.iot.tenant.datasource;

import com.alibaba.druid.pool.DruidDataSource;

/**
 * 租户连接池的扩展点。
 *
 * <p>租户库连接池由本模块创建，但全局 Druid 参数（校验语句、过滤器、慢 SQL 等）
 * 由框架层统一配置。为避免 iot-tenant 反向依赖 iot-framework，这里只留一个回调，
 * 由 {@code com.iot.framework.datasource.DruidTenantDataSourceCustomizer} 实现。</p>
 */
public interface TenantDataSourceCustomizer
{
    void customize(DruidDataSource dataSource);
}
