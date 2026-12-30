package com.iot.data.service.impl;

import com.iot.common.utils.StringUtils;
import com.iot.data.domain.IotDevicePresenceLog;
import com.iot.data.mapper.IotDevicePresenceLogMapper;
import com.iot.data.service.IIotDevicePresenceLogService;
import com.iot.device.domain.IotDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * Device presence log service implementation.
 */
@Service
public class IotDevicePresenceLogServiceImpl implements IIotDevicePresenceLogService
{
    private static final Logger log = LoggerFactory.getLogger(IotDevicePresenceLogServiceImpl.class);

    @Resource
    private IotDevicePresenceLogMapper presenceLogMapper;

    @Override
    public List<IotDevicePresenceLog> selectPresenceLogList(IotDevicePresenceLog query)
    {
        return presenceLogMapper.selectPresenceLogList(query);
    }

    @Override
    public void recordPresenceChange(IotDevice device, String eventType, String onlineStatus, Date eventTime, String reason)
    {
        if (device == null || device.getDeviceId() == null || eventTime == null)
        {
            return;
        }
        try
        {
            IotDevicePresenceLog entry = new IotDevicePresenceLog();
            entry.setDeviceId(device.getDeviceId());
            entry.setDeviceNo(device.getDeviceNo());
            entry.setDeviceName(device.getDeviceName());
            entry.setEventType(eventType);
            entry.setOnlineStatus(onlineStatus);
            entry.setEventTime(eventTime);
            entry.setReason(StringUtils.isEmpty(reason) ? null : reason.trim());
            presenceLogMapper.insertPresenceLog(entry);
        }
        catch (Exception e)
        {
            // Status update already succeeded; log persistence must not break uplink handling.
            log.warn("insert device presence log failed: deviceId={}, eventType={}, reason={}",
                    device.getDeviceId(), eventType, e.getMessage());
        }
    }
}
