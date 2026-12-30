package com.iot.system.domain;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import com.iot.common.core.domain.BaseEntity;

/**
 * 问题反馈对象 sys_issue_report
 *
 * <p>来源：组态编辑器「帮助 → 报告问题」弹窗，随反馈自动附带页面与环境信息。</p>
 *
 * @author lilekang
 */
public class SysIssueReport extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 问题类型（bug功能异常 display界面显示 data数据不正确 perf性能卡顿 other其他） */
    @NotBlank(message = "问题类型不能为空")
    private String reportType;

    /** 问题描述（纯文本落库，展示端按文本渲染） */
    @NotBlank(message = "问题描述不能为空")
    @Size(min = 5, max = 2000, message = "问题描述长度需在 5 到 2000 个字符之间")
    private String description;

    /** 联系方式 */
    @Size(max = 100, message = "联系方式长度不能超过 100 个字符")
    private String contact;

    /** 附件地址，多个以英文逗号分隔 */
    private String attachments;

    /** 所在页面名称 */
    private String pageName;

    /** 所在页面ID */
    private Long pageId;

    /** 客户端版本号 */
    private String clientVersion;

    /** 浏览器标识 */
    private String userAgent;

    /** 屏幕分辨率 */
    private String screen;

    /** 界面语言 */
    private String lang;

    /** 处理状态（0待处理 1已处理） */
    private String status;

    /** 处理备注 */
    private String handleRemark;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getReportType()
    {
        return reportType;
    }

    public void setReportType(String reportType)
    {
        this.reportType = reportType;
    }

    public String getDescription()
    {
        return description;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }

    public String getContact()
    {
        return contact;
    }

    public void setContact(String contact)
    {
        this.contact = contact;
    }

    public String getAttachments()
    {
        return attachments;
    }

    public void setAttachments(String attachments)
    {
        this.attachments = attachments;
    }

    public String getPageName()
    {
        return pageName;
    }

    public void setPageName(String pageName)
    {
        this.pageName = pageName;
    }

    public Long getPageId()
    {
        return pageId;
    }

    public void setPageId(Long pageId)
    {
        this.pageId = pageId;
    }

    public String getClientVersion()
    {
        return clientVersion;
    }

    public void setClientVersion(String clientVersion)
    {
        this.clientVersion = clientVersion;
    }

    public String getUserAgent()
    {
        return userAgent;
    }

    public void setUserAgent(String userAgent)
    {
        this.userAgent = userAgent;
    }

    public String getScreen()
    {
        return screen;
    }

    public void setScreen(String screen)
    {
        this.screen = screen;
    }

    public String getLang()
    {
        return lang;
    }

    public void setLang(String lang)
    {
        this.lang = lang;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getHandleRemark()
    {
        return handleRemark;
    }

    public void setHandleRemark(String handleRemark)
    {
        this.handleRemark = handleRemark;
    }
}
