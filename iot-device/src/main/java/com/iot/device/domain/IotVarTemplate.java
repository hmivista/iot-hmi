package com.iot.device.domain;

import com.iot.common.annotation.Excel;
import com.iot.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 变量模板对象 iot_var_template
 */
public class IotVarTemplate extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long varTplId;

    @Excel(name = "模板编号")
    private String varTplNo;

    @Excel(name = "模板名称")
    private String varTplName;

    @Excel(name = "组织ID")
    private Long deptId;

    @Excel(name = "组织名称")
    private String deptName;

    @Excel(name = "排序")
    private Long sort;

    /** 是否开启变量分组（0否 1是） */
    private String groupEnabled;

    private String delFlag;

    /** 模板下变量数量（查询时统计，非表字段） */
    private Integer varItemCount;

    /** 已绑定设备数量（查询时统计，非表字段） */
    private Integer deviceBindCount;

    public Long getVarTplId() { return varTplId; }
    public void setVarTplId(Long varTplId) { this.varTplId = varTplId; }
    public String getVarTplNo() { return varTplNo; }
    public void setVarTplNo(String varTplNo) { this.varTplNo = varTplNo; }
    public String getVarTplName() { return varTplName; }
    public void setVarTplName(String varTplName) { this.varTplName = varTplName; }
    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public Long getSort() { return sort; }
    public void setSort(Long sort) { this.sort = sort; }
    public String getGroupEnabled() { return groupEnabled; }
    public void setGroupEnabled(String groupEnabled) { this.groupEnabled = groupEnabled; }
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public Integer getVarItemCount() { return varItemCount; }
    public void setVarItemCount(Integer varItemCount) { this.varItemCount = varItemCount; }
    public Integer getDeviceBindCount() { return deviceBindCount; }
    public void setDeviceBindCount(Integer deviceBindCount) { this.deviceBindCount = deviceBindCount; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("varTplId", getVarTplId())
            .append("varTplNo", getVarTplNo())
            .append("varTplName", getVarTplName())
            .append("deptId", getDeptId())
            .append("deptName", getDeptName())
            .append("sort", getSort())
            .append("groupEnabled", getGroupEnabled())
            .append("delFlag", getDelFlag())
            .append("varItemCount", getVarItemCount())
            .append("deviceBindCount", getDeviceBindCount())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
