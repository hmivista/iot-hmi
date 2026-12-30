package com.iot.framework.datasource;

import com.alibaba.druid.pool.DruidDataSource;
import com.iot.framework.config.properties.DruidProperties;
import com.iot.tenant.datasource.TenantDataSourceCustomizer;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 把全局 Druid 参数套用到租户库连接池，保证租户库与主库的池参数一致。
 */
@Component
public class DruidTenantDataSourceCustomizer implements TenantDataSourceCustomizer
{
    @Resource
    private DruidProperties druidProperties;

    @Override
    public void customize(DruidDataSource dataSource)
    {
        druidProperties.dataSource(dataSource);
    }
}
