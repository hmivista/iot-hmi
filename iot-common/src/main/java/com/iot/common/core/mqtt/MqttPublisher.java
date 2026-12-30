package com.iot.common.core.mqtt;

/**
 * Abstraction for publishing MQTT messages.
 *
 * <p>Defined in iot-common so business modules (e.g. iot-device) can publish
 * without depending on iot-framework. The framework provides the concrete
 * implementation backed by the active MQTT client.</p>
 *
 * @author iot
 */
public interface MqttPublisher
{
    /**
     * Publish a message.
     *
     * @param topic    topic
     * @param payload  message body
     * @param qos      QoS level (0, 1, 2)
     * @param retained whether the broker retains the message for new subscribers
     */
    void publish(String topic, String payload, int qos, boolean retained);
}
