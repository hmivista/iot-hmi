package com.iot.framework.messagequeue;

/**
 * Backend adapter for a concrete queue implementation.
 */
public interface MessageQueueBackend {

    void send(MessageQueueMessage message);

    MessageQueueType getType();
}
