package com.iot.framework.mqtt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * MQTT 消息监听器注册表
 * 用于注册和管理消息回调处理函数
 * 
 * @author iot
 * @date 2026-05-18
 */
@Component
public class MqttMessageListenerRegistry {

    private static final Logger log = LoggerFactory.getLogger(MqttMessageListenerRegistry.class);

    private final MqttMessageProcessingProperties processingProperties;

    private ThreadPoolExecutor mqttMessageExecutor;

    private final AtomicInteger workerIndex = new AtomicInteger(0);

    private final AtomicLong receivedCount = new AtomicLong();

    private final AtomicLong processedCount = new AtomicLong();

    private final AtomicLong failedCount = new AtomicLong();

    public MqttMessageListenerRegistry(MqttMessageProcessingProperties processingProperties) {
        this.processingProperties = processingProperties;
    }

    /**
     * 主题 -> 消息处理器的映射
     */
    private final Map<String, Consumer<MqttMessageData>> listeners = new ConcurrentHashMap<>();

    /**
     * 通配符主题监听器（支持 # 和 +）
     */
    private final Map<String, Consumer<MqttMessageData>> wildcardListeners = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        mqttMessageExecutor = new ThreadPoolExecutor(
                processingProperties.getCorePoolSize(),
                processingProperties.getMaxPoolSize(),
                processingProperties.getKeepAliveSeconds(),
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(processingProperties.getQueueCapacity()),
                r -> {
                    Thread thread = new Thread(r);
                    thread.setName("mqtt-message-worker-" + workerIndex.incrementAndGet());
                    thread.setDaemon(false);
                    return thread;
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        mqttMessageExecutor.allowCoreThreadTimeOut(true);

        log.info("MQTT消息处理线程池初始化完成: async={}, corePoolSize={}, maxPoolSize={}, queueCapacity={}",
                processingProperties.isAsync(), processingProperties.getCorePoolSize(),
                processingProperties.getMaxPoolSize(), processingProperties.getQueueCapacity());
    }

    /**
     * 注册主题监听器
     * 
     * @param topic 主题（支持通配符 # 和 +）
     * @param listener 消息处理函数
     */
    public void registerListener(String topic, Consumer<MqttMessageData> listener) {
        if (topic.contains("#") || topic.contains("+")) {
            wildcardListeners.put(topic, listener);
            log.info("注册通配符主题监听器: topic={}", topic);
        } else {
            listeners.put(topic, listener);
            log.info("注册主题监听器: topic={}", topic);
        }
    }

    /**
     * 移除主题监听器
     * 
     * @param topic 主题
     */
    public void removeListener(String topic) {
        listeners.remove(topic);
        wildcardListeners.remove(topic);
        log.info("移除主题监听器: topic={}", topic);
    }

    /**
     * 分发消息到监听器
     * 
     * @param topic 主题
     * @param payload 消息内容
     */
    public void dispatchMessage(String topic, String payload) {
        MqttMessageData messageData = new MqttMessageData(topic, payload);

        receivedCount.incrementAndGet();

        if (processingProperties.isAsync()) {
            mqttMessageExecutor.execute(() -> doDispatchMessage(messageData));
        } else {
            doDispatchMessage(messageData);
        }
    }

    private void doDispatchMessage(MqttMessageData messageData) {
        String topic = messageData.getTopic();

        // 1. 尝试精确匹配
        Consumer<MqttMessageData> exactListener = listeners.get(topic);
        if (exactListener != null) {
            acceptListener(exactListener, messageData, null);
        }

        // 2. 尝试通配符匹配
        for (Map.Entry<String, Consumer<MqttMessageData>> entry : wildcardListeners.entrySet()) {
            String pattern = entry.getKey();
            Consumer<MqttMessageData> listener = entry.getValue();

            if (matchTopic(pattern, topic)) {
                acceptListener(listener, messageData, pattern);
            }
        }
    }

    private void acceptListener(Consumer<MqttMessageData> listener, MqttMessageData messageData, String pattern) {
        try {
            listener.accept(messageData);
            processedCount.incrementAndGet();
        } catch (Exception e) {
            failedCount.incrementAndGet();
            if (pattern == null) {
                log.error("处理MQTT消息异常: topic={}", messageData.getTopic(), e);
            } else {
                log.error("处理MQTT消息异常(通配符): pattern={}, topic={}",
                        pattern, messageData.getTopic(), e);
            }
        }
    }

    /**
     * 主题匹配（支持 MQTT 通配符）
     * 
     * @param pattern 主题模式（支持 # 和 +）
     * @param topic 实际主题
     * @return 是否匹配
     */
    private boolean matchTopic(String pattern, String topic) {
        String[] patternParts = pattern.split("/");
        String[] topicParts = topic.split("/");
        
        int i = 0;
        for (String part : patternParts) {
            if (part.equals("#")) {
                // # 匹配所有后续层级
                return true;
            }
            if (i >= topicParts.length) {
                return false;
            }
            if (!part.equals("+") && !part.equals(topicParts[i])) {
                return false;
            }
            i++;
        }
        
        return i == topicParts.length;
    }

    public long getReceivedCount() {
        return receivedCount.get();
    }

    public long getProcessedCount() {
        return processedCount.get();
    }

    public long getFailedCount() {
        return failedCount.get();
    }

    public int getProcessingQueueSize() {
        return mqttMessageExecutor == null ? 0 : mqttMessageExecutor.getQueue().size();
    }

    @PreDestroy
    public void destroy() {
        if (mqttMessageExecutor == null) {
            return;
        }

        mqttMessageExecutor.shutdown();
        try {
            if (!mqttMessageExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                log.warn("MQTT消息处理线程池未能在超时时间内停止，尝试强制关闭");
                mqttMessageExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            mqttMessageExecutor.shutdownNow();
        }
    }

    /**
     * MQTT 消息数据
     */
    public static class MqttMessageData {
        private final String topic;
        private final String payload;
        private final long timestamp;

        public MqttMessageData(String topic, String payload) {
            this.topic = topic;
            this.payload = payload;
            this.timestamp = System.currentTimeMillis();
        }

        public String getTopic() {
            return topic;
        }

        public String getPayload() {
            return payload;
        }

        public long getTimestamp() {
            return timestamp;
        }

        @Override
        public String toString() {
            return "MqttMessageData{" +
                    "topic='" + topic + '\'' +
                    ", payload='" + payload + '\'' +
                    ", timestamp=" + timestamp +
                    '}';
        }
    }
}
