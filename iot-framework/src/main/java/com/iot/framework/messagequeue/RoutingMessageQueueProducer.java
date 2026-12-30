package com.iot.framework.messagequeue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Routes messages to the queue backend selected by configuration.
 */
@Component
public class RoutingMessageQueueProducer implements MessageQueueProducer {

    private static final Logger log = LoggerFactory.getLogger(RoutingMessageQueueProducer.class);

    private final MessageQueueProperties properties;

    private final Map<MessageQueueType, MessageQueueBackend> backends = new EnumMap<>(MessageQueueType.class);

    public RoutingMessageQueueProducer(MessageQueueProperties properties, List<MessageQueueBackend> backendList) {
        this.properties = properties;
        for (MessageQueueBackend backend : backendList) {
            backends.put(backend.getType(), backend);
        }
    }

    @Override
    public void send(MessageQueueMessage message) {
        MessageQueueType type = properties.resolveType();
        MessageQueueBackend backend = backends.get(type);
        if (backend == null) {
            log.warn("Message queue type {} is configured but no backend is registered, fallback to none: destination={}, topic={}, routingKey={}",
                    type.getValue(), message.getDestination(), message.getTopic(), message.getRoutingKey());
            backend = backends.get(MessageQueueType.NONE);
        }

        if (backend != null) {
            backend.send(message);
        }
    }

    @Override
    public MessageQueueType getType() {
        return properties.resolveType();
    }
}
