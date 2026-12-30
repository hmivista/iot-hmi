package com.iot.device.domain;

import com.iot.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * Variable template group iot_var_tpl_group
 */
public class IotVarTplGroup extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long varGroupId;
    private Long varTplId;
    private String groupName;
    private Long sort;
    private String delFlag;
    /** item count under this group (query only) */
    private Integer varItemCount;

    public Long getVarGroupId() { return varGroupId; }
    public void setVarGroupId(Long varGroupId) { this.varGroupId = varGroupId; }
    public Long getVarTplId() { return varTplId; }
    public void setVarTplId(Long varTplId) { this.varTplId = varTplId; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public Long getSort() { return sort; }
    public void setSort(Long sort) { this.sort = sort; }
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
    public Integer getVarItemCount() { return varItemCount; }
    public void setVarItemCount(Integer varItemCount) { this.varItemCount = varItemCount; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("varGroupId", getVarGroupId())
            .append("varTplId", getVarTplId())
            .append("groupName", getGroupName())
            .append("sort", getSort())
            .append("delFlag", getDelFlag())
            .append("varItemCount", getVarItemCount())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
