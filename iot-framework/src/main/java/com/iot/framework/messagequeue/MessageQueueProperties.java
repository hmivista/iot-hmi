package com.iot.framework.messagequeue;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Unified message queue configuration.
 */
@Component
@ConfigurationProperties(prefix = "message-queue")
public class MessageQueueProperties {

    /**
     * Whether message queue forwarding is enabled.
     */
    private boolean enabled = false;

    /**
     * Queue type: none, rabbitmq, kafka, rocketmq.
     */
    private String type = MessageQueueType.NONE.getValue();

    /**
     * Default destination name for MQTT uplink messages.
     */
    private String mqttUplinkDestination = "iot.mqtt.up";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getMqttUplinkDestination() {
        return mqttUplinkDestination;
    }

    public void setMqttUplinkDestination(String mqttUplinkDestination) {
        this.mqttUplinkDestination = mqttUplinkDestination;
    }

    public MessageQueueType resolveType() {
        if (!enabled) {
            return MessageQueueType.NONE;
        }
        return MessageQueueType.fromValue(type);
    }
}
