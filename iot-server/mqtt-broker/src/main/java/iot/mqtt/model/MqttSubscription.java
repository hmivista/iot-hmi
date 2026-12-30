package iot.mqtt.model;

/**
 * MQTT订阅模型
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttSubscription {

    /**
     * 客户端ID
     */
    private String clientId;

    /**
     * 订阅主题（支持通配符）
     */
    private String topicFilter;

    /**
     * QoS级别
     */
    private int qos;

    /**
     * 订阅时间戳
     */
    private Long timestamp;

    public MqttSubscription() {
        this.timestamp = System.currentTimeMillis();
    }

    public MqttSubscription(String clientId, String topicFilter, int qos) {
        this();
        this.clientId = clientId;
        this.topicFilter = topicFilter;
        this.qos = qos;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getTopicFilter() {
        return topicFilter;
    }

    public void setTopicFilter(String topicFilter) {
        this.topicFilter = topicFilter;
    }

    public int getQos() {
        return qos;
    }

    public void setQos(int qos) {
        this.qos = qos;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * 检查订阅是否有效
     */
    public boolean isValid() {
        return clientId != null && topicFilter != null && !topicFilter.isEmpty();
    }
}
