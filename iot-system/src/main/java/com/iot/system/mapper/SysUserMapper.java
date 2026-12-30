package com.iot.system.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.iot.common.core.domain.entity.SysUser;

/**
 * 用户表 数据层
 * 
 * @author ruoyi
 */
public interface SysUserMapper
{
    /**
     * 根据条件分页查询用户列表
     * 
     * @param sysUser 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectUserList(SysUser sysUser);

    /**
     * 按组织统计直属用户数（用于组织树节点的人数）
     *
     * @return deptId + userCount
     */
    public List<Map<String, Object>> selectUserCountGroupByDept();

    /**
     * 根据条件分页查询已配用户角色列表
     * 
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectAllocatedList(SysUser user);

    /**
     * 根据条件分页查询未分配用户角色列表
     * 
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectUnallocatedList(SysUser user);

    /**
     * 通过用户名查询用户
     * 
     * @param userName 用户名
     * @return 用户对象信息
     */
    public SysUser selectUserByUserName(String userName);

    /**
     * 通过用户ID查询用户
     * 
     * @param userId 用户ID
     * @return 用户对象信息
     */
    public SysUser selectUserById(Long userId);

    /**
     * 新增用户信息
     * 
     * @param user 用户信息
     * @return 结果
     */
    public int insertUser(SysUser user);

    /**
     * 修改用户信息
     * 
     * @param user 用户信息
     * @return 结果
     */
    public int updateUser(SysUser user);

    /**
     * 修改用户头像
     * 
     * @param userId 用户ID
     * @param avatar 头像地址
     * @return 结果
     */
    public int updateUserAvatar(@Param("userId") Long userId, @Param("avatar") String avatar);

    /**
     * 修改用户状态
     * 
     * @param userId 用户ID
     * @param status 状态
     * @return 结果
     */
    public int updateUserStatus(@Param("userId") Long userId, @Param("status") String status);

    /**
     * 更新用户登录信息（IP和登录时间）
     * 
     * @param userId 用户ID
     * @param loginIp 登录IP地址
     * @param loginDate 登录时间
     * @return 结果
     */
    public int updateLoginInfo(@Param("userId") Long userId, @Param("loginIp") String loginIp, @Param("loginDate") Date loginDate);

    /**
     * 重置用户密码
     * 
     * @param userId 用户ID
     * @param password 密码
     * @return 结果
     */
    public int resetUserPwd(@Param("userId") Long userId, @Param("password") String password);

    /**
     * 通过用户ID删除用户
     * 
     * @param userId 用户ID
     * @return 结果
     */
    public int deleteUserById(Long userId);

    /**
     * 批量删除用户信息
     * 
     * @param userIds 需要删除的用户ID
     * @return 结果
     */
    public int deleteUserByIds(Long[] userIds);

    /**
     * 校验用户名称是否唯一
     * 
     * @param userName 用户名称
     * @return 结果
     */
    public SysUser checkUserNameUnique(String userName);

    /**
     * 校验手机号码是否唯一
     *
     * @param phonenumber 手机号码
     * @return 结果
     */
    public SysUser checkPhoneUnique(String phonenumber);

    /**
     * 校验email是否唯一
     *
     * @param email 用户邮箱
     * @return 结果
     */
    public SysUser checkEmailUnique(String email);

    /**
     * 查询最大的数据库编号
     *
     * @return 最大的数据库编号
     */
    public Integer selectMaxDbNum();

    /**
     * 按登录账号查询主库中的认证镜像记录（含已停用，不限组织）
     *
     * @param userName 登录账号
     * @return 用户信息
     */
    public SysUser selectMirrorByUserName(String userName);

    /**
     * 更新主库认证镜像的登录相关字段
     *
     * @param deptNo 组织编号
     * @param orgUserName 原登录账号
     * @param user 新用户信息
     * @return 结果
     */
    public int updateTenantMirror(@Param("deptNo") String deptNo, @Param("orgUserName") String orgUserName,
            @Param("user") SysUser user);

    /**
     * 同步主库认证镜像的启用状态
     *
     * @param deptNo 组织编号
     * @param userName 登录账号
     * @param status 状态
     * @return 结果
     */
    public int updateTenantMirrorStatus(@Param("deptNo") String deptNo, @Param("userName") String userName,
            @Param("status") String status);

    /**
     * 同步主库认证镜像的密码
     *
     * @param deptNo 组织编号
     * @param userName 登录账号
     * @param password 加密后的密码
     * @return 结果
     */
    public int updateTenantMirrorPassword(@Param("deptNo") String deptNo, @Param("userName") String userName,
            @Param("password") String password);

    /**
     * 平台端修改租户用户后，按登录账号把资料/密码写回组织库。
     * 登录校验用的是组织库里的账号记录，只改主库镜像不会生效。
     *
     * @param user 需包含 userName，其余字段为空则不更新
     * @return 结果
     */
    public int updateTenantUserProfile(SysUser user);

    /**
     * 物理删除主库认证镜像（避免唯一索引长期占用账号名）
     *
     * @param deptNo 组织编号
     * @param userNames 登录账号集合
     * @return 结果
     */
    public int deleteTenantMirror(@Param("deptNo") String deptNo, @Param("userNames") String[] userNames);

    /**
     * 查询被逻辑删除但占用登录账号的记录
     *
     * @param userName 登录账号
     * @return 用户编号集合
     */
    public List<Long> selectDeletedUserIdsByUserName(String userName);

    /**
     * 清空已删除用户的手机号，释放 uk_phone 唯一索引
     *
     * @param phonenumber 手机号码
     * @return 结果
     */
    public int clearDeletedPhone(String phonenumber);

    /**
     * 物理删除已逻辑删除的用户行
     *
     * @param userIds 用户编号集合
     * @return 结果
     */
    public int deleteUserPhysically(Long[] userIds);
}
