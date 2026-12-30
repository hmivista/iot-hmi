package com.iot.tenant.service;

import com.iot.common.core.domain.entity.SysDept;
import com.iot.common.core.domain.entity.SysUser;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.StringUtils;
import com.iot.system.mapper.SysUserMapper;
import com.iot.tenant.mapper.TenantMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 租户库用户与主库认证镜像的同步。
 *
 * <p>登录由 {@code UserDetailsServiceImpl} 先查主库 sys_user 认证、再切到组织库加载权限，
 * 而租户系统的用户管理只写组织库。因此组织库里的用户必须在主库留一条认证镜像，
 * 否则该账号登录会直接提示“用户不存在”。</p>
 */
@Component
public class TenantUserMirrorService
{
    private static final Logger log = LoggerFactory.getLogger(TenantUserMirrorService.class);

    @Resource
    private SysUserMapper userMapper;

    @Resource
    private TenantMapper tenantMapper;

    /** 当前线程是否处在组织库上下文。 */
    public boolean inTenantScope()
    {
        return TenantContext.isTenant();
    }

    /** 组织库新增用户后写入主库镜像；账号/手机被占用时抛出可读提示。 */
    public void afterCreate(SysUser user)
    {
        if (!inTenantScope() || user == null || StringUtils.isEmpty(user.getUserName()))
        {
            return;
        }
        String deptNo = TenantContext.getDeptNo();
        String dbName = TenantContext.getDbName();
        runOnMaster(deptNo, dbName, () -> {
            SysUser exists = userMapper.selectMirrorByUserName(user.getUserName());
            if (exists != null && "2".equals(exists.getDelFlag()))
            {
                // 已删除的镜像仍占用 uk_user_name，先物理清除再重建。
                userMapper.deleteUserPhysically(new Long[] { exists.getUserId() });
                exists = null;
            }
            if (exists != null)
            {
                throw new ServiceException(occupiedMessage(user.getUserName(), exists));
            }
            SysDept organization = requireOrganization(deptNo);
            SysUser mirror = new SysUser();
            mirror.setDeptId(organization.getDeptId());
            mirror.setDeptNo(deptNo);
            mirror.setDbName(StringUtils.isNotEmpty(organization.getDbName()) ? organization.getDbName() : dbName);
            mirror.setDbNum(organization.getDbNum());
            mirror.setIsOwner("0");
            mirror.setUserName(user.getUserName());
            mirror.setNickName(StringUtils.isNotEmpty(user.getNickName()) ? user.getNickName() : user.getUserName());
            mirror.setPhonenumber(emptyToNull(user.getPhonenumber()));
            mirror.setEmail(emptyToNull(user.getEmail()));
            mirror.setSex(StringUtils.isNotEmpty(user.getSex()) ? user.getSex() : "0");
            mirror.setAvatar(user.getAvatar());
            mirror.setPassword(user.getPassword());
            mirror.setStatus(StringUtils.isNotEmpty(user.getStatus()) ? user.getStatus() : "0");
            mirror.setDelFlag("0");
            mirror.setCreateBy(StringUtils.isNotEmpty(user.getCreateBy()) ? user.getCreateBy() : user.getUserName());
            mirror.setRemark("组织内创建");
            try
            {
                userMapper.insertUser(mirror);
            }
            catch (DuplicateKeyException e)
            {
                throw new ServiceException("登录账号或手机号已被占用，请更换后重试");
            }
            tenantMapper.increaseMemberCount(organization.getDeptId());
        });
    }

    /** 组织库修改用户后同步主库镜像；originalUserName 为修改前的登录账号。 */
    public void afterUpdate(String originalUserName, SysUser user)
    {
        if (!inTenantScope() || user == null || StringUtils.isEmpty(originalUserName))
        {
            return;
        }
        String deptNo = TenantContext.getDeptNo();
        String dbName = TenantContext.getDbName();
        runOnMaster(deptNo, dbName, () -> {
            SysUser mirror = userMapper.selectMirrorByUserName(originalUserName);
            if (mirror == null || !deptNo.equals(mirror.getDeptNo()))
            {
                log.warn("主库缺少组织用户镜像，跳过更新：deptNo={}, userName={}", deptNo, originalUserName);
                return;
            }
            SysUser patch = new SysUser();
            patch.setUserName(StringUtils.isNotEmpty(user.getUserName()) ? user.getUserName() : originalUserName);
            patch.setNickName(StringUtils.isNotEmpty(user.getNickName()) ? user.getNickName() : mirror.getNickName());
            patch.setEmail(emptyToNull(user.getEmail()));
            patch.setPhonenumber(emptyToNull(user.getPhonenumber()));
            patch.setSex(StringUtils.isNotEmpty(user.getSex()) ? user.getSex() : mirror.getSex());
            patch.setStatus(StringUtils.isNotEmpty(user.getStatus()) ? user.getStatus() : mirror.getStatus());
            patch.setAvatar(user.getAvatar());
            patch.setPassword(user.getPassword());
            try
            {
                userMapper.updateTenantMirror(deptNo, originalUserName, patch);
            }
            catch (DuplicateKeyException e)
            {
                throw new ServiceException("登录账号或手机号已被占用，请更换后重试");
            }
        });
    }

    /** 组织库删除用户后移除主库镜像（物理删除，避免账号名被唯一索引长期占用）。 */
    public void afterDelete(List<String> userNames)
    {
        if (!inTenantScope() || userNames == null || userNames.isEmpty())
        {
            return;
        }
        String deptNo = TenantContext.getDeptNo();
        String dbName = TenantContext.getDbName();
        runOnMaster(deptNo, dbName, () -> {
            SysDept organization = requireOrganization(deptNo);
            int removed = userMapper.deleteTenantMirror(deptNo, userNames.toArray(new String[0]));
            for (int i = 0; i < removed; i++)
            {
                tenantMapper.decreaseMemberCount(organization.getDeptId());
            }
        });
    }

    /** 组织库启用/停用用户后同步主库状态，避免停用账号仍能登录。 */
    public void afterStatusChange(String userName, String status)
    {
        if (!inTenantScope() || StringUtils.isEmpty(userName) || StringUtils.isEmpty(status))
        {
            return;
        }
        String deptNo = TenantContext.getDeptNo();
        String dbName = TenantContext.getDbName();
        runOnMaster(deptNo, dbName, () -> userMapper.updateTenantMirrorStatus(deptNo, userName, status));
    }

    /** 组织库重置/修改密码后同步主库密文，否则登录仍校验旧密码。 */
    public void afterPasswordChange(String userName, String password)
    {
        if (!inTenantScope() || StringUtils.isEmpty(userName) || StringUtils.isEmpty(password))
        {
            return;
        }
        String deptNo = TenantContext.getDeptNo();
        String dbName = TenantContext.getDbName();
        runOnMaster(deptNo, dbName, () -> userMapper.updateTenantMirrorPassword(deptNo, userName, password));
    }

    /**
     * 平台端修改租户用户的资料/密码后，把变更写回组织库。
     *
     * <p>登录校验读的是组织库里的账号记录（切库后重新加载的 tenantUser），
     * 只改主库镜像时租户用户仍能用旧密码登录，因此平台端所有修改都要回流一份。</p>
     *
     * @param deptNo 组织编号
     * @param patch  需包含 userName；其余字段为 null 表示不更新
     */
    public void syncToTenant(String deptNo, SysUser patch)
    {
        if (inTenantScope() || StringUtils.isEmpty(deptNo) || patch == null
                || StringUtils.isEmpty(patch.getUserName()))
        {
            return;
        }
        SysDept organization = tenantMapper.selectTenantByDeptNo(deptNo);
        if (organization == null || StringUtils.isEmpty(organization.getDbName()))
        {
            log.warn("组织未分配数据库，跳过用户同步：deptNo={}, userName={}", deptNo, patch.getUserName());
            return;
        }
        TenantContext.clear();
        TenantContext.set(deptNo, organization.getDbName());
        try
        {
            SysUser tenantUser = userMapper.selectUserByUserName(patch.getUserName());
            if (tenantUser == null)
            {
                log.warn("组织库缺少该账号，跳过同步：deptNo={}, userName={}", deptNo, patch.getUserName());
                return;
            }
            userMapper.updateTenantUserProfile(patch);
        }
        finally
        {
            TenantContext.clear();
        }
    }

    /**
     * 幂等补齐单个用户的镜像，用于批量导入与历史数据修复。
     *
     * @return 1 新增 2 更新 0 跳过
     */
    public int ensureMirror(SysUser tenantUser)
    {
        if (!inTenantScope() || tenantUser == null || StringUtils.isEmpty(tenantUser.getUserName()))
        {
            return 0;
        }
        String deptNo = TenantContext.getDeptNo();
        String dbName = TenantContext.getDbName();
        int[] result = new int[] { 0 };
        runOnMaster(deptNo, dbName, () -> result[0] = ensureMirrorOnMaster(tenantUser, deptNo, dbName));
        return result[0];
    }

    /**
     * 把当前组织库的全部账号补齐到主库，返回补建数量。
     * 用于修复历史版本中“只在组织库创建、主库没有认证记录”的账号。
     */
    public int repairCurrentTenant()
    {
        if (!inTenantScope())
        {
            throw new ServiceException("仅组织库上下文可执行账号镜像修复");
        }
        String deptNo = TenantContext.getDeptNo();
        String dbName = TenantContext.getDbName();
        // selectUserList 不返回密码列，必须逐个按账号加载完整记录，否则镜像密码为空无法登录。
        List<SysUser> users = userMapper.selectUserList(new SysUser());
        List<SysUser> snapshot = new ArrayList<>();
        for (SysUser user : users)
        {
            if (user == null || StringUtils.isEmpty(user.getUserName()))
            {
                continue;
            }
            SysUser full = userMapper.selectUserByUserName(user.getUserName());
            if (full != null)
            {
                snapshot.add(full);
            }
        }
        int[] repaired = new int[] { 0 };
        runOnMaster(deptNo, dbName, () -> {
            for (SysUser user : snapshot)
            {
                if (ensureMirrorOnMaster(user, deptNo, dbName) == 1)
                {
                    repaired[0]++;
                }
            }
        });
        return repaired[0];
    }

    private int ensureMirrorOnMaster(SysUser tenantUser, String deptNo, String dbName)
    {
        SysUser exists = userMapper.selectMirrorByUserName(tenantUser.getUserName());
        if (exists != null && "2".equals(exists.getDelFlag()))
        {
            userMapper.deleteUserPhysically(new Long[] { exists.getUserId() });
            exists = null;
        }
        SysDept organization = requireOrganization(deptNo);
        if (exists == null)
        {
            SysUser mirror = new SysUser();
            mirror.setDeptId(organization.getDeptId());
            mirror.setDeptNo(deptNo);
            mirror.setDbName(StringUtils.isNotEmpty(organization.getDbName()) ? organization.getDbName() : dbName);
            mirror.setDbNum(organization.getDbNum());
            mirror.setIsOwner(StringUtils.isNotEmpty(tenantUser.getIsOwner()) ? tenantUser.getIsOwner() : "0");
            mirror.setUserName(tenantUser.getUserName());
            mirror.setNickName(StringUtils.isNotEmpty(tenantUser.getNickName())
                    ? tenantUser.getNickName() : tenantUser.getUserName());
            mirror.setPhonenumber(emptyToNull(tenantUser.getPhonenumber()));
            mirror.setEmail(emptyToNull(tenantUser.getEmail()));
            mirror.setSex(StringUtils.isNotEmpty(tenantUser.getSex()) ? tenantUser.getSex() : "0");
            mirror.setAvatar(tenantUser.getAvatar());
            mirror.setPassword(tenantUser.getPassword());
            mirror.setStatus(StringUtils.isNotEmpty(tenantUser.getStatus()) ? tenantUser.getStatus() : "0");
            mirror.setDelFlag("0");
            mirror.setCreateBy("mirror-repair");
            mirror.setCreateTime(new Date());
            mirror.setRemark("组织内创建");
            try
            {
                userMapper.insertUser(mirror);
            }
            catch (DuplicateKeyException e)
            {
                log.warn("修复镜像时账号冲突，已跳过：userName={}", tenantUser.getUserName());
                return 0;
            }
            tenantMapper.increaseMemberCount(organization.getDeptId());
            return 1;
        }
        if (!deptNo.equals(exists.getDeptNo()))
        {
            log.warn("登录账号已被其他组织占用，跳过修复：userName={}, owner={}", tenantUser.getUserName(),
                    exists.getDeptNo());
            return 0;
        }
        SysUser patch = new SysUser();
        patch.setUserName(tenantUser.getUserName());
        patch.setNickName(StringUtils.isNotEmpty(tenantUser.getNickName())
                ? tenantUser.getNickName() : tenantUser.getUserName());
        patch.setEmail(emptyToNull(tenantUser.getEmail()));
        patch.setPhonenumber(emptyToNull(tenantUser.getPhonenumber()));
        patch.setSex(StringUtils.isNotEmpty(tenantUser.getSex()) ? tenantUser.getSex() : "0");
        patch.setStatus(StringUtils.isNotEmpty(tenantUser.getStatus()) ? tenantUser.getStatus() : "0");
        // 历史修复时同步密码，避免旧镜像里的空密文导致账号登不进。
        patch.setPassword(StringUtils.isNotEmpty(tenantUser.getPassword()) ? tenantUser.getPassword() : null);
        userMapper.updateTenantMirror(deptNo, tenantUser.getUserName(), patch);
        return 2;
    }

    /** 账号被占用时给出可读原因：平台账号与其它组织账号要区分开。 */
    private String occupiedMessage(String userName, SysUser exists)
    {
        if (StringUtils.isEmpty(exists.getDeptNo()))
        {
            return "登录账号'" + userName + "'已被平台账号占用，请更换登录账号";
        }
        return "登录账号'" + userName + "'已被其他组织占用，请更换登录账号";
    }

    private SysDept requireOrganization(String deptNo)
    {
        SysDept organization = tenantMapper.selectTenantByDeptNo(deptNo);
        if (organization == null)
        {
            throw new ServiceException("组织不存在或已注销");
        }
        return organization;
    }

    /**
     * 临时切到主库执行动作，结束后恢复组织上下文。
     * 调用方不得处于事务中，否则连接已绑定到组织库，切库不生效。
     */
    private void runOnMaster(String deptNo, String dbName, Runnable action)
    {
        TenantContext.clear();
        try
        {
            action.run();
        }
        finally
        {
            if (StringUtils.isNotEmpty(deptNo) && StringUtils.isNotEmpty(dbName))
            {
                TenantContext.set(deptNo, dbName);
            }
        }
    }

    private String emptyToNull(String value)
    {
        return StringUtils.isEmpty(value) ? null : value.trim();
    }
}
