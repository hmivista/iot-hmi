package com.iot.data.service;

import com.iot.common.core.device.DeviceCommandGateway;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * Data-layer implementation of device runtime commands.
 */
@Component
public class DeviceCommandGatewayImpl implements DeviceCommandGateway
{
    @Resource
    private DeviceRuntimeCommandService runtimeCommandService;

    @Override
    public void collect(Long deviceId, Long varItemId)
    {
        runtimeCommandService.collect(deviceId, varItemId);
    }

    @Override
    public void write(Long deviceId, Long varItemId, String value)
    {
        runtimeCommandService.write(deviceId, varItemId, value);
    }

    @Override
    public void input(Long deviceId, Long varItemId, String value)
    {
        runtimeCommandService.input(deviceId, varItemId, value);
    }
}
