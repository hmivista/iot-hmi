package com.iot.data.mapper;

import com.iot.data.domain.IotDevicePresenceLog;

import java.util.List;

/**
 * Mapper for device presence log table.
 */
public interface IotDevicePresenceLogMapper
{
    int insertPresenceLog(IotDevicePresenceLog log);

    List<IotDevicePresenceLog> selectPresenceLogList(IotDevicePresenceLog query);
}
