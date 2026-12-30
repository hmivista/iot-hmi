package com.iot.data.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * Device variable realtime (latest value) entity: iot_device_realtime.
 *
 * <p>Holds only the most recent value per (device_id, data_identifier). It is the
 * source of truth for the device detail "current value" and the SCADA runtime.
 * Historical samples live in the per-device history tables.</p>
 *
 * @author iot
 */
public class IotDeviceRealtime implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** PK */
    private Long realtimeId;

    /** device id */
    private Long deviceId;

    /** variable identifier */
    private String dataIdentifier;

    /** variable name snapshot */
    private String varName;

    /** current value (string form) */
    private String currentValue;

    /** data quality (0 normal 1 abnormal) */
    private String quality;

    /** value update time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    /** first write time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /** 变量单位（来自变量模板 iot_var_tpl_item.var_unit，便于前端直接显示） */
    private String varUnit;

    public Long getRealtimeId() { return realtimeId; }
    public void setRealtimeId(Long realtimeId) { this.realtimeId = realtimeId; }

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }

    public String getDataIdentifier() { return dataIdentifier; }
    public void setDataIdentifier(String dataIdentifier) { this.dataIdentifier = dataIdentifier; }

    public String getVarName() { return varName; }
    public void setVarName(String varName) { this.varName = varName; }

    public String getCurrentValue() { return currentValue; }
    public void setCurrentValue(String currentValue) { this.currentValue = currentValue; }

    public String getQuality() { return quality; }
    public void setQuality(String quality) { this.quality = quality; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public String getVarUnit() { return varUnit; }

    public void setVarUnit(String varUnit) { this.varUnit = varUnit; }
}
