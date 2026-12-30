package com.iot.tenant.domain;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysUser;

/** 主库事务产生的组织与所有者，用于事务外的数据库初始化。 */
public class TenantRegistration
{
    private final SysDept organization;
    private final SysUser owner;

    public TenantRegistration(SysDept organization, SysUser owner)
    {
        this.organization = organization;
        this.owner = owner;
    }

    public SysDept getOrganization() { return organization; }
    public SysUser getOwner() { return owner; }
}
