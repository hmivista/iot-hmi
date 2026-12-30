package com.iot.common.core.mqtt;

/**
 * Hook for persisting device uplink data.
 *
 * <p>Defined in iot-common so both the ingestion layer (iot-framework) and the
 * business/storage layer (iot-device) can share it without a direct module
 * dependency between them.</p>
 *
 * <p>The default wiring calls this handler synchronously right after an uplink
 * message is received. When a real message queue is enabled later, the queue
 * consumer can call the same handler, so the storage logic stays in one place.</p>
 *
 * @author iot
 */
public interface DeviceUplinkDataHandler
{
    /**
     * Handle one uplink data message.
     *
     * @param deviceNo  MQTT topic segment 2 (device no)
     * @param payload   raw JSON payload
     * @param timestamp receive time (epoch millis)
     */
    void handle(String deviceNo, String payload, long timestamp);
}
