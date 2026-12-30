package com.iot.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.iot.common.annotation.Log;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.core.page.TableDataInfo;
import com.iot.common.enums.BusinessType;
import com.iot.system.domain.SysIssueReport;
import com.iot.system.service.ISysIssueReportService;

/**
 * 问题反馈Controller
 *
 * <p>提交入口供组态编辑器「帮助 → 报告问题」调用，仅要求登录态，不额外校验权限；
 * 后台列表、处理、删除走 {@code system:issueReport:*} 权限。</p>
 *
 * @author lilekang
 */
@RestController
@RequestMapping("/iot/issue/report")
public class SysIssueReportController extends BaseController
{
    @Autowired
    private ISysIssueReportService issueReportService;

    /**
     * 提交问题反馈
     */
    @PostMapping
    public AjaxResult submit(@Validated @RequestBody SysIssueReport report)
    {
        // 提交信息只取自请求体中的业务字段，主键、状态与提交人由服务端决定
        report.setId(null);
        report.setCreateBy(getUsername());
        return toAjax(issueReportService.insertIssueReport(report));
    }

    /**
     * 查询问题反馈列表
     */
    @PreAuthorize("@ss.hasPermi('system:issueReport:list')")
    @GetMapping("/list")
    public TableDataInfo list(SysIssueReport report)
    {
        startPage();
        List<SysIssueReport> list = issueReportService.selectIssueReportList(report);
        return getDataTable(list);
    }

    /**
     * 获取问题反馈详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:issueReport:list')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(issueReportService.selectIssueReportById(id));
    }

    /**
     * 处理问题反馈（标记已处理、填写处理备注）
     */
    @PreAuthorize("@ss.hasPermi('system:issueReport:edit')")
    @Log(title = "问题反馈", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SysIssueReport report)
    {
        report.setUpdateBy(getUsername());
        return toAjax(issueReportService.updateIssueReport(report));
    }

    /**
     * 删除问题反馈
     */
    @PreAuthorize("@ss.hasPermi('system:issueReport:remove')")
    @Log(title = "问题反馈", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(issueReportService.deleteIssueReportByIds(ids));
    }
}
