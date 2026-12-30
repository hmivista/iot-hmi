package com.iot.common.core.device;

/**
 * Device runtime command port exposed to business modules.
 *
 * <p>The implementation belongs to the data/device runtime layer. Business
 * modules such as iot-alarm depend only on this port and never on concrete
 * storage or MQTT command services.</p>
 */
public interface DeviceCommandGateway
{
    void collect(Long deviceId, Long varItemId);

    void write(Long deviceId, Long varItemId, String value);

    void input(Long deviceId, Long varItemId, String value);
}
