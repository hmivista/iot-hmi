package com.iot.system.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.StringUtils;
import com.iot.system.domain.SysIssueReport;
import com.iot.system.mapper.SysIssueReportMapper;
import com.iot.system.service.ISysIssueReportService;

/**
 * 问题反馈 业务层实现
 *
 * @author lilekang
 */
@Service
public class SysIssueReportServiceImpl implements ISysIssueReportService
{
    /** 待处理 */
    public static final String STATUS_PENDING = "0";

    /** 已处理 */
    public static final String STATUS_HANDLED = "1";

    /** 意见反馈附件数量上限 */
    private static final int MAX_ATTACHMENTS = 3;

    /** 附件地址字段长度上限，与库表 attachments varchar(2000) 对齐 */
    private static final int MAX_ATTACHMENTS_LENGTH = 2000;

    /** 问题描述长度下限 */
    private static final int MIN_DESCRIPTION_LENGTH = 5;

    /** 问题描述长度上限 */
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    @Autowired
    private SysIssueReportMapper issueReportMapper;

    @Override
    public List<SysIssueReport> selectIssueReportList(SysIssueReport report)
    {
        return issueReportMapper.selectIssueReportList(report);
    }

    @Override
    public SysIssueReport selectIssueReportById(Long id)
    {
        return issueReportMapper.selectIssueReportById(id);
    }

    @Override
    public int insertIssueReport(SysIssueReport report)
    {
        validateSubmit(report);
        report.setStatus(STATUS_PENDING);
        if (report.getCreateTime() == null)
        {
            report.setCreateTime(new Date());
        }
        return issueReportMapper.insertIssueReport(report);
    }

    @Override
    public int updateIssueReport(SysIssueReport report)
    {
        if (report.getId() == null)
        {
            throw new ServiceException("反馈编号不能为空");
        }
        if (StringUtils.isNotEmpty(report.getStatus())
                && !STATUS_PENDING.equals(report.getStatus())
                && !STATUS_HANDLED.equals(report.getStatus()))
        {
            throw new ServiceException("处理状态不合法");
        }
        report.setUpdateTime(new Date());
        return issueReportMapper.updateIssueReport(report);
    }

    @Override
    public int deleteIssueReportByIds(Long[] ids)
    {
        return issueReportMapper.deleteIssueReportByIds(ids);
    }

    /**
     * 提交前校验：描述长度、附件数量与总长度。
     * 描述为空与类型为空由实体上的校验注解先行拦截，这里兜底业务规则。
     */
    private void validateSubmit(SysIssueReport report)
    {
        String description = StringUtils.trim(report.getDescription());
        if (description == null || description.length() < MIN_DESCRIPTION_LENGTH)
        {
            throw new ServiceException("问题描述不能少于 " + MIN_DESCRIPTION_LENGTH + " 个字");
        }
        if (description.length() > MAX_DESCRIPTION_LENGTH)
        {
            throw new ServiceException("问题描述不能超过 " + MAX_DESCRIPTION_LENGTH + " 个字");
        }
        report.setDescription(description);

        String attachments = StringUtils.trim(report.getAttachments());
        if (StringUtils.isEmpty(attachments))
        {
            report.setAttachments(null);
            return;
        }
        if (attachments.length() > MAX_ATTACHMENTS_LENGTH)
        {
            throw new ServiceException("附件地址过长");
        }
        String[] items = attachments.split(",");
        int valid = 0;
        for (String item : items)
        {
            if (StringUtils.isNotEmpty(StringUtils.trim(item)))
            {
                valid++;
            }
        }
        if (valid > MAX_ATTACHMENTS)
        {
            throw new ServiceException("附件最多上传 " + MAX_ATTACHMENTS + " 个");
        }
        report.setAttachments(attachments);
    }
}
