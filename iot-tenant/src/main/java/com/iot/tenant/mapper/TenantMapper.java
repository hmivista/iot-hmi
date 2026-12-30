package com.iot.tenant.mapper;

import com.iot.common.core.domain.entity.SysDept;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 主库租户控制面查询与状态维护。 */
public interface TenantMapper
{
    SysDept selectTenantByDeptNo(String deptNo);

    SysDept selectTenantById(Long deptId);

    int nextTenantSequence();

    Long selectLastTenantSequence();

    int updateTenantStatus(@Param("deptId") Long deptId, @Param("dbStatus") String dbStatus,
            @Param("initError") String initError);

    List<SysDept> selectTenantList(SysDept query);

    List<Map<String, Object>> selectRegionWithCount();

    /** 主库组织成员数 +1 */
    int increaseMemberCount(@Param("deptId") Long deptId);

    /** 主库组织成员数 -1（最小 1，保留创建者） */
    int decreaseMemberCount(@Param("deptId") Long deptId);

    /** 注册失败补偿：物理删除未完成初始化的组织创建者，释放账号/手机号唯一约束。 */
    int deletePendingOwnerPhysically(@Param("deptId") Long deptId, @Param("userId") Long userId);

    /** 注册失败补偿：物理删除未完成初始化的组织。 */
    int deletePendingDeptPhysically(@Param("deptId") Long deptId);
}
