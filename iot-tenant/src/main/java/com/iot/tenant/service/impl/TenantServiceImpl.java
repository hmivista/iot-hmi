package com.iot.tenant.service.impl;

import com.iot.common.annotation.DataSource;
import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.domain.model.RegisterBody;
import com.iot.common.enums.DataSourceType;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.SecurityUtils;
import com.iot.common.utils.StringUtils;
import com.iot.system.domain.SysRegion;
import com.iot.tenant.domain.TenantRegistration;
import com.iot.system.mapper.SysDeptMapper;
import com.iot.system.mapper.SysRegionMapper;
import com.iot.tenant.mapper.TenantMapper;
import com.iot.system.mapper.SysUserMapper;
import com.iot.tenant.service.ITenantService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class TenantServiceImpl implements ITenantService
{
    private static final Pattern DB_NAME_PATTERN = Pattern.compile("iot_system_db_[0-9]{6}_[0-9]{11}");
    private static final String STATUS_NORMAL = "1";

    @Resource
    private TenantMapper tenantMapper;
    @Resource
    private SysDeptMapper deptMapper;
    @Resource
    private SysUserMapper userMapper;
    @Resource
    private SysRegionMapper regionMapper;

    @Override
    @DataSource(DataSourceType.MASTER)
    @Transactional(rollbackFor = Exception.class)
    public TenantRegistration createTenant(RegisterBody body)
    {
        SysRegion region = regionMapper.selectByCode(body.getRegionCode());
        if (region == null || region.getRegionLevel() == null || region.getRegionLevel() != 1)
        {
            throw new ServiceException("省份无效或已停用");
        }
        String dbName = "iot_system_db_" + region.getRegionCode() + "_" + body.getPhone();
        if (!DB_NAME_PATTERN.matcher(dbName).matches())
        {
            throw new ServiceException("手机号或省份格式不正确");
        }

        // 主库事务内发号：LAST_INSERT_ID 连接级隔离，不使用 MAX+1。
        if (tenantMapper.nextTenantSequence() != 1)
        {
            throw new ServiceException("组织编号序列未初始化");
        }
        Long sequence = tenantMapper.selectLastTenantSequence();
        if (sequence == null || sequence > 999999L)
        {
            throw new ServiceException("组织编号已用尽，请扩展编号规则");
        }
        String deptNo = String.format("D%s%06d", region.getRegionCode(), sequence);

        SysDept organization = new SysDept();
        organization.setParentId(0L);
        organization.setAncestors("0");
        organization.setDeptName(body.getCompanyName().trim());
        organization.setOrderNum(100);
        organization.setTenantFlag("1");
        organization.setDeptNo(deptNo);
        organization.setRegionCode(region.getRegionCode());
        organization.setRegionName(region.getRegionName());
        organization.setLeader(body.getContactName());
        organization.setPhone(body.getPhone());
        organization.setContactPhone(body.getPhone());
        organization.setEmail(emptyToNull(body.getEmail()));
        organization.setDbName(dbName);
        organization.setDbNum(sequence.intValue());
        organization.setDbStatus("0");
        organization.setMemberCount(1);
        organization.setStatus("0");
        organization.setDelFlag("0");
        organization.setCreateBy(body.getUsername());
        organization.setCreateTime(new Date());
        deptMapper.insertDept(organization);

        SysUser owner = new SysUser();
        owner.setDeptId(organization.getDeptId());
        owner.setDeptNo(deptNo);
        owner.setDbName(dbName);
        owner.setDbNum(sequence.intValue());
        owner.setIsOwner("1");
        owner.setUserName(body.getUsername());
        owner.setNickName(body.getContactName());
        owner.setPhonenumber(body.getPhone());
        owner.setEmail(emptyToNull(body.getEmail()));
        owner.setPassword(SecurityUtils.encryptPassword(body.getPassword()));
        owner.setStatus("0");
        owner.setDelFlag("0");
        owner.setCreateBy(body.getUsername());
        owner.setCreateTime(new Date());
        userMapper.insertUser(owner);
        return new TenantRegistration(organization, owner);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public SysDept selectEnabledTenant(String deptNo)
    {
        SysDept organization = tenantMapper.selectTenantByDeptNo(deptNo);
        if (organization == null)
        {
            throw new ServiceException("组织不存在或已注销");
        }
        if (!"0".equals(organization.getStatus()) || !"0".equals(organization.getDelFlag()))
        {
            throw new ServiceException("组织已停用或已注销");
        }
        if (organization.getExpireTime() != null && organization.getExpireTime().before(new Date()))
        {
            throw new ServiceException("组织已过期");
        }
        if (!STATUS_NORMAL.equals(organization.getDbStatus()))
        {
            throw new ServiceException("组织数据库未就绪，请联系平台管理员");
        }
        if (StringUtils.isEmpty(organization.getDbName()))
        {
            throw new ServiceException("组织数据库未配置");
        }
        return organization;
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public SysDept selectTenant(String deptNo)
    {
        return tenantMapper.selectTenantByDeptNo(deptNo);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public void markStatus(Long deptId, String status, String error)
    {
        String safeError = StringUtils.isEmpty(error) ? null : error.substring(0, Math.min(error.length(), 500));
        tenantMapper.updateTenantStatus(deptId, status, safeError);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    @Transactional(rollbackFor = Exception.class)
    public void deleteTenantRegistration(Long deptId, Long userId)
    {
        if (deptId == null || userId == null)
        {
            return;
        }
        // 物理删除：逻辑删除仍占用 user_name / phone / dept_no 的唯一索引，用户无法用同一账号重试。
        tenantMapper.deletePendingOwnerPhysically(deptId, userId);
        tenantMapper.deletePendingDeptPhysically(deptId);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public SysUser selectOwner(Long deptId)
    {
        SysUser query = new SysUser();
        query.setDeptId(deptId);
        return userMapper.selectUserList(query).stream()
                .filter(user -> "1".equals(user.getIsOwner()))
                .findFirst().orElse(null);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysDept> selectTenantList(SysDept query)
    {
        return tenantMapper.selectTenantList(query);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<Map<String, Object>> selectRegionsWithCount()
    {
        return tenantMapper.selectRegionWithCount();
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public int updateTenantStatus(Long deptId, String dbStatus)
    {
        return tenantMapper.updateTenantStatus(deptId, dbStatus, null);
    }

    private String emptyToNull(String value)
    {
        return StringUtils.isEmpty(value) ? null : value.trim();
    }
}
