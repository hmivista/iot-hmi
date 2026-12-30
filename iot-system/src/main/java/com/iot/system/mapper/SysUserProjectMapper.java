package com.iot.system.mapper;

import java.util.List;
import com.iot.system.domain.SysUserProject;

/**
 * 用户与项目关联表 数据层
 * 
 * @author ruoyi
 */
public interface SysUserProjectMapper
{
    /**
     * 查询用户项目关联
     * 
     * @param userId 用户ID
     * @return 项目ID集合
     */
    public List<Long> selectUserProjectList(Long userId);

    /**
     * 通过用户ID删除用户和项目关联
     * 
     * @param userId 用户ID
     * @return 结果
     */
    public int deleteUserProjectByUserId(Long userId);

    /**
     * 批量删除用户和项目关联
     * 
     * @param ids 需要删除的数据ID
     * @return 结果
     */
    public int deleteUserProject(Long[] ids);

    /**
     * 查询部门项目数量
     * 
     * @param projectId 项目ID
     * @return 结果
     */
    public int countUserProjectByProjectId(Long projectId);

    /**
     * 批量新增用户项目信息
     * 
     * @param userProjectList 用户项目列表
     * @return 结果
     */
    public int batchUserProject(List<SysUserProject> userProjectList);

    /**
     * 删除用户项目关联信息
     * 
     * @param userProject 用户项目关联信息
     * @return 结果
     */
    public int deleteUserProjectInfo(SysUserProject userProject);

    /**
     * 批量取消用户项目关联
     * 
     * @param userId 用户ID
     * @param projectIds 需要取消的项目ID
     * @return 结果
     */
    public int deleteUserProjectInfos(Long userId, Long[] projectIds);
}
