package com.iot.common.core.tenant;

/**
 * 主租户（平台自营租户）约定。
 *
 * 平台管理员不隶属于任何真实组织，但设备、组态、报警等业务数据需要有归属，
 * 因此约定一个固定的主租户编号：其数据全部落在主库，不触发任何租户库路由。
 */
public final class MainTenant
{
    /** 主租户组织编号，与租户 D+省编码+序号 的规则不冲突（长度 7）。 */
    public static final String DEPT_NO = "D000000";

    private MainTenant()
    {
    }

    public static boolean isMain(String deptNo)
    {
        return DEPT_NO.equals(deptNo);
    }
}
