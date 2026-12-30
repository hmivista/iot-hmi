package com.iot.data.service;

import com.iot.data.domain.IotDevicePresenceLog;
import com.iot.device.domain.IotDevice;

import java.util.Date;
import java.util.List;

/**
 * Device presence log service.
 */
public interface IIotDevicePresenceLogService
{
    List<IotDevicePresenceLog> selectPresenceLogList(IotDevicePresenceLog query);

    void recordPresenceChange(IotDevice device, String eventType, String onlineStatus, Date eventTime, String reason);
}
