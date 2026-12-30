package com.iot.framework.messagequeue;

/**
 * Unified producer interface for pluggable message queues.
 */
public interface MessageQueueProducer {

    /**
     * Send a message to the configured queue backend.
     *
     * @param message unified message payload
     */
    void send(MessageQueueMessage message);

    /**
     * Current producer type.
     */
    MessageQueueType getType();
}
