package iot.mqtt.subscription;

import iot.mqtt.model.MqttSubscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 订阅管理器
 * 负责管理所有客户端的主题订阅关系
 * 
 * @author iot
 * @date 2026-05-18
 */
public class SubscriptionManager {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionManager.class);

    /**
     * 客户端订阅列表: clientId -> List<Subscription>
     */
    private final Map<String, List<MqttSubscription>> clientSubscriptions = new ConcurrentHashMap<>();

    /**
     * 主题订阅者列表: topicFilter -> List<clientId>
     */
    private final Map<String, List<String>> topicSubscribers = new ConcurrentHashMap<>();

    /**
     * 添加订阅
     * 
     * @param clientId 客户端ID
     * @param topicFilter 主题过滤器
     * @param qos QoS级别
     * @return 订阅对象
     */
    public MqttSubscription addSubscription(String clientId, String topicFilter, int qos) {
        if (clientId == null || topicFilter == null) {
            log.warn("订阅参数不能为空");
            return null;
        }

        // 创建订阅
        MqttSubscription subscription = new MqttSubscription(clientId, topicFilter, qos);

        // 添加到客户端订阅列表
        clientSubscriptions.computeIfAbsent(clientId, k -> new ArrayList<>())
                          .add(subscription);

        // 添加到主题订阅者列表
        topicSubscribers.computeIfAbsent(topicFilter, k -> new ArrayList<>())
                       .add(clientId);

        log.info("添加订阅: clientId={}, topic={}, qos={}", clientId, topicFilter, qos);
        return subscription;
    }

    /**
     * 移除订阅
     * 
     * @param clientId 客户端ID
     * @param topicFilter 主题过滤器
     */
    public void removeSubscription(String clientId, String topicFilter) {
        // 从客户端订阅列表移除
        List<MqttSubscription> subscriptions = clientSubscriptions.get(clientId);
        if (subscriptions != null) {
            subscriptions.removeIf(sub -> sub.getTopicFilter().equals(topicFilter));
        }

        // 从主题订阅者列表移除
        List<String> subscribers = topicSubscribers.get(topicFilter);
        if (subscribers != null) {
            subscribers.remove(clientId);
            
            // 如果没有订阅者了，移除该主题
            if (subscribers.isEmpty()) {
                topicSubscribers.remove(topicFilter);
            }
        }

        log.info("移除订阅: clientId={}, topic={}", clientId, topicFilter);
    }

    /**
     * 移除客户端的所有订阅
     * 
     * @param clientId 客户端ID
     */
    public void removeClientSubscriptions(String clientId) {
        List<MqttSubscription> subscriptions = clientSubscriptions.remove(clientId);
        
        if (subscriptions != null) {
            // 从主题订阅者列表中移除该客户端
            subscriptions.forEach(sub -> {
                List<String> subscribers = topicSubscribers.get(sub.getTopicFilter());
                if (subscribers != null) {
                    subscribers.remove(clientId);
                    if (subscribers.isEmpty()) {
                        topicSubscribers.remove(sub.getTopicFilter());
                    }
                }
            });
            
            log.info("移除客户端所有订阅: clientId={}, 数量={}", clientId, subscriptions.size());
        }
    }

    /**
     * 获取订阅了指定主题的客户端列表
     * 性能优化: 使用Trie树或缓存优化匹配算法
     * 
     * @param topic 主题
     * @return 客户端ID列表
     */
    public List<String> getSubscribers(String topic) {
        Set<String> result = new HashSet<>();

        // 遍历所有主题过滤器，找到匹配的订阅者
        for (Map.Entry<String, List<String>> entry : topicSubscribers.entrySet()) {
            String topicFilter = entry.getKey();
            if (topicMatches(topic, topicFilter)) {
                result.addAll(entry.getValue());
            }
        }

        return new ArrayList<>(result);
    }

    /**
     * 批量获取订阅者(性能优化版本)
     * TODO: 实现Trie树或前缀树优化主题匹配
     * 
     * @param topics 主题列表
     * @return 主题到订阅者列表的映射
     */
    public Map<String, List<String>> batchGetSubscribers(List<String> topics) {
        Map<String, List<String>> result = new HashMap<>();
        for (String topic : topics) {
            result.put(topic, getSubscribers(topic));
        }
        return result;
    }

    /**
     * 获取客户端的所有订阅
     * 
     * @param clientId 客户端ID
     * @return 订阅列表
     */
    public List<MqttSubscription> getClientSubscriptions(String clientId) {
        List<MqttSubscription> subscriptions = clientSubscriptions.get(clientId);
        return subscriptions != null ? new ArrayList<>(subscriptions) : new ArrayList<>();
    }

    /**
     * 获取客户端订阅的主题列表
     * 
     * @param clientId 客户端ID
     * @return 主题列表
     */
    public List<String> getClientTopics(String clientId) {
        return getClientSubscriptions(clientId).stream()
                .map(MqttSubscription::getTopicFilter)
                .collect(Collectors.toList());
    }

    /**
     * 检查客户端是否订阅了指定主题
     * 
     * @param clientId 客户端ID
     * @param topic 主题
     * @return true=已订阅
     */
    public boolean isSubscribed(String clientId, String topic) {
        List<MqttSubscription> subscriptions = getClientSubscriptions(clientId);
        return subscriptions.stream()
                .anyMatch(sub -> topicMatches(topic, sub.getTopicFilter()));
    }

    /**
     * 获取订阅数量
     * 
     * @return 订阅总数
     */
    public int getSubscriptionCount() {
        return clientSubscriptions.values().stream()
                .mapToInt(List::size)
                .sum();
    }

    /**
     * 获取订阅者数量
     * 
     * @return 订阅者数量
     */
    public int getSubscriberCount() {
        return clientSubscriptions.size();
    }

    /**
     * 主题匹配算法
     * 支持通配符 + 和 #
     * 
     * @param topic 主题
     * @param filter 主题过滤器
     * @return true=匹配
     */
    public boolean topicMatches(String topic, String filter) {
        if (topic.equals(filter)) {
            return true;
        }

        String[] topicParts = topic.split("/");
        String[] filterParts = filter.split("/");

        int i = 0;
        for (; i < filterParts.length; i++) {
            String filterPart = filterParts[i];

            // # 通配符匹配所有后续层级
            if ("#".equals(filterPart)) {
                return true;
            }

            // 如果过滤器层级多于主题，不匹配
            if (i >= topicParts.length) {
                return false;
            }

            // + 通配符匹配单层
            if ("+".equals(filterPart)) {
                continue;
            }

            // 精确匹配
            if (!filterPart.equals(topicParts[i])) {
                return false;
            }
        }

        // 主题和过滤器层级必须相同
        return i == topicParts.length;
    }

    /**
     * 清空所有订阅
     */
    public void clear() {
        clientSubscriptions.clear();
        topicSubscribers.clear();
        log.info("所有订阅已清空");
    }
}
