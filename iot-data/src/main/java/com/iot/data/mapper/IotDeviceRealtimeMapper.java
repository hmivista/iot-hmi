package com.iot.data.mapper;

import com.iot.data.domain.IotDeviceRealtime;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Mapper for the device realtime (latest value) table.
 *
 * @author iot
 */
public interface IotDeviceRealtimeMapper
{
    /** latest values of a device, ordered by identifier */
    List<IotDeviceRealtime> selectByDeviceId(Long deviceId);

    /**
     * 当前页变量的实时值：只查这一页用到的标识，走 uk_device_identifier 唯一索引。
     *
     * @param deviceId    设备 ID
     * @param identifiers 当前页变量标识，调用方保证非空
     */
    List<IotDeviceRealtime> selectByDeviceAndIdentifiers(@Param("deviceId") Long deviceId,
                                                         @Param("identifiers") List<String> identifiers);

    /** upsert a batch of latest values (INSERT ... ON DUPLICATE KEY UPDATE) */
    int upsertBatch(@Param("list") List<IotDeviceRealtime> list);

    /** remove all latest values of a device (used when a device is deleted) */
    int deleteByDeviceId(Long deviceId);
}
