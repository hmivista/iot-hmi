package com.iot.device.constant;

/**
 * 设备启停状态定义。
 *
 * <p>设备禁用后仍允许读取已有数据，但禁止产生新的设备数据。</p>
 */
public final class IotDeviceStatus
{
    /** 启用 */
    public static final String ENABLED = "0";

    /** 禁用 */
    public static final String DISABLED = "1";

    private IotDeviceStatus()
    {
    }

    /**
     * 判断设备是否明确处于禁用状态。
     *
     * <p>仅值为 {@link #DISABLED} 时视为禁用，以兼容历史数据中可能存在的空状态。</p>
     *
     * @param status 设备启停状态
     * @return 是否禁用
     */
    public static boolean isDisabled(String status)
    {
        return DISABLED.equals(status);
    }
}
