package iot.mqtt.persistence;

import iot.mqtt.model.MqttPublishData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 内存消息存储实现
 * 
 * @author iot
 * @date 2026-05-18
 */
public class InMemoryMessageStore implements MessageStore {

    private static final Logger log = LoggerFactory.getLogger(InMemoryMessageStore.class);

    /**
     * 保留消息存储
     */
    private final Map<String, MqttPublishData> retainedMessages = new ConcurrentHashMap<>();

    /**
     * 消息存储
     */
    private final Map<String, List<MqttPublishData>> messageStore = new ConcurrentHashMap<>();

    @Override
    public void save(MqttPublishData message) {
        if (message == null || !message.isValid()) {
            log.warn("尝试保存无效消息");
            return;
        }

        messageStore.computeIfAbsent(message.getTopic(), k -> new ArrayList<>())
                    .add(message);
        
        log.debug("消息已保存，主题: {}", message.getTopic());
    }

    @Override
    public List<MqttPublishData> getByTopic(String topic) {
        List<MqttPublishData> messages = messageStore.get(topic);
        return messages != null ? new ArrayList<>(messages) : new ArrayList<>();
    }

    @Override
    public MqttPublishData getRetainedMessage(String topic) {
        return retainedMessages.get(topic);
    }

    @Override
    public void saveRetainedMessage(MqttPublishData message) {
        if (message == null) {
            log.warn("尝试保存空的保留消息");
            return;
        }

        if (message.getPayload() == null || message.getPayload().length == 0) {
            // 空 payload 表示删除保留消息
            removeRetainedMessage(message.getTopic());
            return;
        }

        retainedMessages.put(message.getTopic(), message);
        log.debug("保留消息已保存，主题: {}", message.getTopic());
    }

    @Override
    public void removeRetainedMessage(String topic) {
        retainedMessages.remove(topic);
        log.debug("保留消息已删除，主题: {}", topic);
    }

    @Override
    public void remove(String messageId) {
        // 简化实现，实际应该根据 messageId 删除
        log.debug("删除消息: {}", messageId);
    }

    @Override
    public void clear() {
        retainedMessages.clear();
        messageStore.clear();
        log.info("所有消息已清空");
    }

    /**
     * 获取所有匹配主题的保留消息
     * 
     * @param topicFilter 主题过滤器
     * @return 匹配的消息列表
     */
    public List<MqttPublishData> getMatchingRetainedMessages(String topicFilter) {
        return retainedMessages.entrySet().stream()
                .filter(entry -> topicMatches(entry.getKey(), topicFilter))
                .map(Map.Entry::getValue)
                .collect(Collectors.toList());
    }

    /**
     * 简单的主题匹配
     */
    private boolean topicMatches(String topic, String filter) {
        if (topic.equals(filter)) {
            return true;
        }

        String[] topicParts = topic.split("/");
        String[] filterParts = filter.split("/");

        if (filterParts.length > topicParts.length) {
            return false;
        }

        for (int i = 0; i < filterParts.length; i++) {
            if ("#".equals(filterParts[i])) {
                return true;
            }
            if (!"+".equals(filterParts[i]) && !filterParts[i].equals(topicParts[i])) {
                return false;
            }
        }

        return filterParts.length == topicParts.length;
    }
}
