package com.iot.device.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.iot.common.annotation.Excel;
import com.iot.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 设备对象 iot_device
 *
 * @author codex
 * @date 2026-05-22
 */
public class IotDevice extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long deviceId;
    /** 设备编号（MQTT Topic 第2段） */
    @Excel(name = "设备编号")
    private String deviceNo;

    /** 设备名称 */
    @Excel(name = "设备名称")
    private String deviceName;

    /** 变量模板ID */
    @Excel(name = "变量模板ID")
    private Long varTplId;

    /** 变量模板名称 */
    @Excel(name = "变量模板名称")
    private String varTplName;

    /** 变量模板是否开启分组（0否 1是） */
    private String groupEnabled;

    /** 组织编号（对外路由标识，组织内设备编号唯一） */
    private String deptNo;

    /** 组织ID */
    @Excel(name = "组织ID")
    private Long deptId;

    /** 组织名称 */
    @Excel(name = "组织名称")
    private String deptName;

    /** 经度 */
    @Excel(name = "经度")
    private BigDecimal longitude;

    /** 纬度 */
    @Excel(name = "纬度")
    private BigDecimal latitude;

    /** 地址详情 */
    @Excel(name = "地址详情")
    private String addressDetail;

    /** 设备图片路径 */
    @Excel(name = "设备图片")
    private String imagePath;

    /** 排序 */
    @Excel(name = "排序")
    private Long sort;

    /** 设备在线状态（0离线 1在线） */
    @Excel(name = "在线状态", readConverterExp = "0=离线,1=在线")
    private String onlineStatus;

    /** 最近上线时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "最近上线时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date lastOnlineTime;

    /** 最近离线时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "最近离线时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date lastOfflineTime;

    /**
     * 最后活跃时间：最近一次收到该设备任意上行报文（数据 / 状态 / 心跳）的时刻。
     *
     * <p>在线状态巡检用它判活。<b>不要用 lastOnlineTime</b> —— 那个字段参与
     * 状态报文的时间戳排序（乱序保护），被心跳刷新会让后续正常 offline 报文被误判为过期而丢弃。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "最后活跃时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date lastActiveTime;

    /** 是否启用（0启用 1禁用） */
    @Excel(name = "是否启用", readConverterExp = "0=启用,1=禁用")
    private String disable;

    /** 删除标志（0代表存在 2代表删除） */
    private String delFlag;

    public Long getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(Long deviceId)
    {
        this.deviceId = deviceId;
    }

    public String getDeviceNo()
    {
        return deviceNo;
    }

    public void setDeviceNo(String deviceNo)
    {
        this.deviceNo = deviceNo;
    }

    public String getDeviceName()
    {
        return deviceName;
    }

    public void setDeviceName(String deviceName)
    {
        this.deviceName = deviceName;
    }

    public Long getVarTplId()
    {
        return varTplId;
    }

    public void setVarTplId(Long varTplId)
    {
        this.varTplId = varTplId;
    }

    public String getVarTplName()
    {
        return varTplName;
    }

    public void setVarTplName(String varTplName)
    {
        this.varTplName = varTplName;
    }

    public String getGroupEnabled()
    {
        return groupEnabled;
    }

    public void setGroupEnabled(String groupEnabled)
    {
        this.groupEnabled = groupEnabled;
    }

    public String getDeptNo()
    {
        return deptNo;
    }

    public void setDeptNo(String deptNo)
    {
        this.deptNo = deptNo;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    public String getDeptName()
    {
        return deptName;
    }

    public void setDeptName(String deptName)
    {
        this.deptName = deptName;
    }

    public BigDecimal getLongitude()
    {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude)
    {
        this.longitude = longitude;
    }

    public BigDecimal getLatitude()
    {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude)
    {
        this.latitude = latitude;
    }

    public String getAddressDetail()
    {
        return addressDetail;
    }

    public void setAddressDetail(String addressDetail)
    {
        this.addressDetail = addressDetail;
    }

    public String getImagePath()
    {
        return imagePath;
    }

    public void setImagePath(String imagePath)
    {
        this.imagePath = imagePath;
    }

    public Long getSort()
    {
        return sort;
    }

    public void setSort(Long sort)
    {
        this.sort = sort;
    }

    public String getOnlineStatus()
    {
        return onlineStatus;
    }

    public void setOnlineStatus(String onlineStatus)
    {
        this.onlineStatus = onlineStatus;
    }

    public Date getLastOnlineTime()
    {
        return lastOnlineTime;
    }

    public void setLastOnlineTime(Date lastOnlineTime)
    {
        this.lastOnlineTime = lastOnlineTime;
    }

    public Date getLastOfflineTime()
    {
        return lastOfflineTime;
    }

    public void setLastOfflineTime(Date lastOfflineTime)
    {
        this.lastOfflineTime = lastOfflineTime;
    }

    public Date getLastActiveTime()
    {
        return lastActiveTime;
    }

    public void setLastActiveTime(Date lastActiveTime)
    {
        this.lastActiveTime = lastActiveTime;
    }

    public String getDisable()
    {
        return disable;
    }

    public void setDisable(String disable)
    {
        this.disable = disable;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("deviceId", getDeviceId())
                .append("deviceNo", getDeviceNo())
                .append("deviceName", getDeviceName())
                .append("varTplId", getVarTplId())
                .append("varTplName", getVarTplName())
            .append("groupEnabled", getGroupEnabled())
                .append("deptId", getDeptId())
                .append("deptName", getDeptName())
                .append("longitude", getLongitude())
                .append("latitude", getLatitude())
                .append("addressDetail", getAddressDetail())
                .append("imagePath", getImagePath())
                .append("sort", getSort())
                .append("onlineStatus", getOnlineStatus())
                .append("lastOnlineTime", getLastOnlineTime())
                .append("lastOfflineTime", getLastOfflineTime())
                .append("disable", getDisable())
                .append("delFlag", getDelFlag())
                .append("createBy", getCreateBy())
                .append("createTime", getCreateTime())
                .append("updateBy", getUpdateBy())
                .append("updateTime", getUpdateTime())
                .append("remark", getRemark())
                .toString();
    }
}
