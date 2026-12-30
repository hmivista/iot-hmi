package com.iot.tenant.service;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.domain.model.RegisterBody;
import com.iot.tenant.domain.TenantRegistration;

import java.util.List;
import java.util.Map;

/** 主库组织控制面。 */
public interface ITenantService
{
    TenantRegistration createTenant(RegisterBody body);

    SysDept selectEnabledTenant(String deptNo);

    SysDept selectTenant(String deptNo);

    void markStatus(Long deptId, String status, String error);

    /** 注册在租户库初始化阶段失败时，补偿删除主库刚写入的组织与创建者，允许用户立即重试。 */
    void deleteTenantRegistration(Long deptId, Long userId);

    SysUser selectOwner(Long deptId);

    List<SysDept> selectTenantList(SysDept query);

    List<Map<String, Object>> selectRegionsWithCount();

    int updateTenantStatus(Long deptId, String dbStatus);
}
