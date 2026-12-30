package com.iot.framework.messagequeue;

/**
 * Switchable message queue type.
 */
public enum MessageQueueType {
    NONE("none"),
    RABBITMQ("rabbitmq"),
    KAFKA("kafka"),
    ROCKETMQ("rocketmq");

    private final String value;

    MessageQueueType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static MessageQueueType fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return NONE;
        }

        for (MessageQueueType type : values()) {
            if (type.value.equalsIgnoreCase(value.trim())) {
                return type;
            }
        }

        throw new IllegalArgumentException("Unsupported message queue type: " + value);
    }
}
