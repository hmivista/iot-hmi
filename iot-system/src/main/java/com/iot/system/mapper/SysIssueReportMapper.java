package com.iot.system.mapper;

import java.util.List;
import com.iot.system.domain.SysIssueReport;

/**
 * 问题反馈 数据层
 *
 * @author lilekang
 */
public interface SysIssueReportMapper
{
    /**
     * 查询问题反馈列表
     *
     * @param report 查询条件
     * @return 反馈集合
     */
    public List<SysIssueReport> selectIssueReportList(SysIssueReport report);

    /**
     * 按主键查询问题反馈
     *
     * @param id 主键
     * @return 反馈
     */
    public SysIssueReport selectIssueReportById(Long id);

    /**
     * 新增问题反馈
     *
     * @param report 反馈
     * @return 影响行数
     */
    public int insertIssueReport(SysIssueReport report);

    /**
     * 修改问题反馈（状态、处理备注）
     *
     * @param report 反馈
     * @return 影响行数
     */
    public int updateIssueReport(SysIssueReport report);

    /**
     * 批量删除问题反馈
     *
     * @param ids 主键数组
     * @return 影响行数
     */
    public int deleteIssueReportByIds(Long[] ids);
}
