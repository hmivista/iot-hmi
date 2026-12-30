package com.iot.data.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.iot.device.domain.IotVarTplItem;

import java.util.Date;

/**
 * 设备变量概览行：变量模板定义 + 当前实时值。
 *
 * <p>实时时间字段单独命名为 realtimeUpdateTime，避免与模板本身的 updateTime
 * （变量定义最后修改时间）混淆。</p>
 *
 * @author iot
 */
public class DeviceVariableOverviewRow extends IotVarTplItem
{
    private static final long serialVersionUID = 1L;

    /** 最新值；null 表示设备尚未上报 */
    private String currentValue;

    /** 数据质量：0 正常，1 异常 */
    private String quality;

    /** 最新值写入时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date realtimeUpdateTime;

    public String getCurrentValue()
    {
        return currentValue;
    }

    public void setCurrentValue(String currentValue)
    {
        this.currentValue = currentValue;
    }

    public String getQuality()
    {
        return quality;
    }

    public void setQuality(String quality)
    {
        this.quality = quality;
    }

    public Date getRealtimeUpdateTime()
    {
        return realtimeUpdateTime;
    }

    public void setRealtimeUpdateTime(Date realtimeUpdateTime)
    {
        this.realtimeUpdateTime = realtimeUpdateTime;
    }
}
