package com.iot.framework.messagequeue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default backend used when message queue forwarding is disabled.
 */
@Component
public class NoOpMessageQueueBackend implements MessageQueueBackend {

    private static final Logger log = LoggerFactory.getLogger(NoOpMessageQueueBackend.class);

    @Override
    public void send(MessageQueueMessage message) {
        log.trace("Message queue is disabled, skip send: destination={}, topic={}, routingKey={}",
                message.getDestination(), message.getTopic(), message.getRoutingKey());
    }

    @Override
    public MessageQueueType getType() {
        return MessageQueueType.NONE;
    }
}
