package com.iot.common.core.mqtt;

import java.util.Date;
import java.util.Map;

/**
 * Hook invoked after device realtime values are successfully persisted.
 *
 * <p>Defined in iot-common so storage (iot-data) and alarm evaluation (iot-alarm)
 * can collaborate without a circular Maven dependency.</p>
 *
 * <p>Implementations must be fast and exception-safe: failures must not break
 * uplink ingestion.</p>
 */
public interface DeviceRealtimeUpdateListener
{
    /**
     * @param deviceNo  device number from MQTT topic
     * @param deviceId  persisted device primary key
     * @param values    latest raw values keyed by dataIdentifier (full snapshot merge)
     * @param timestamp event time used for the uplink batch
     */
    void onRealtimeUpdated(String deviceNo, Long deviceId,
            Map<String, String> values, Date timestamp);
}
