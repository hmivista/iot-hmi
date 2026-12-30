package com.iot.device.service;

import com.iot.device.domain.IotDevice;

import java.util.List;

/**
 * 设备Service接口
 *
 * @author codex
 * @date 2026-05-22
 */
public interface IIotDeviceService
{
    public IotDevice selectIotDeviceByDeviceId(Long deviceId);

    public List<IotDevice> selectIotDeviceList(IotDevice iotDevice);

    public int insertIotDevice(IotDevice iotDevice);

    public int updateIotDevice(IotDevice iotDevice);

    public int deleteIotDeviceByDeviceIds(Long[] deviceIds);

    public int deleteIotDeviceByDeviceId(Long deviceId);

    public void updateIotDeviceSort(String[] deviceIds, String[] sorts);

}
