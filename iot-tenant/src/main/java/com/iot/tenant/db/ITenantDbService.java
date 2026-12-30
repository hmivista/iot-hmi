package com.iot.tenant.db;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysUser;

/**
 * 租户数据库服务。
 *
 * <p>保留旧 {@code iot_tenant_xxxx} 建库能力用于历史数据兼容，
 * 新组织统一走 {@link #provisionTenant(SysDept, SysUser)}。</p>
 */
public interface ITenantDbService
{
    /**
     * 根据数据库编号生成旧版数据库名，格式：iot_tenant_0001
     */
    String generateDbName(Integer dbNum);

    /**
     * 校验数据库名是否合法。
     */
    boolean isValidDbName(String dbName);

    /**
     * 旧版：按 dbNum 创建并初始化租户库。
     */
    boolean createAndInitTenantDb(Integer dbNum);

    /**
     * 注册前置校验：租户库是否可连接（含建库权限）。不可用时抛出可读原因。
     */
    void checkConnectivity();

    /**
     * 创建或补齐租户库、基础数据和组织所有者，可重复执行。
     */
    void provisionTenant(SysDept organization, SysUser owner);

    /**
     * 按主库结构增量同步指定租户库（建表/补列/补索引/复制基础数据），返回摘要。
     */
    String syncSchema(String dbName);

    /**
     * 向指定租户库下发 db/migration/tenant 下的脚本（改列类型、数据订正等结构同步覆盖不到的变更）。
     *
     * <p>只执行该库尚未登记的版本，每个库在自己的 sys_schema_version 中记账，返回执行摘要。</p>
     */
    String applyTenantScripts(String dbName);
}
