package iot.mqtt.model;

/**
 * MQTT业务消息模型
 * 用于业务层的消息传递，区别于Netty的MqttMessage
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttPublishData {

    /**
     * 报文标识符
     */
    private Integer packetId;

    /**
     * 主题
     */
    private String topic;

    /**
     * 消息内容
     */
    private byte[] payload;

    /**
     * QoS级别
     */
    private int qos;

    /**
     * 是否保留消息
     */
    private boolean retained;

    /**
     * 是否重复投递
     */
    private boolean dup;

    /**
     * 消息时间戳
     */
    private Long timestamp;

    // Getter 和 Setter 方法
    public Integer getPacketId() {
        return packetId;
    }

    public void setPacketId(Integer packetId) {
        this.packetId = packetId;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public byte[] getPayload() {
        return payload;
    }

    public void setPayload(byte[] payload) {
        this.payload = payload;
    }

    public int getQos() {
        return qos;
    }

    public void setQos(int qos) {
        this.qos = qos;
    }

    public boolean isRetained() {
        return retained;
    }

    public void setRetained(boolean retained) {
        this.retained = retained;
    }

    public boolean isDup() {
        return dup;
    }

    public void setDup(boolean dup) {
        this.dup = dup;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    public MqttPublishData() {
        this.timestamp = System.currentTimeMillis();
    }

    public MqttPublishData(String topic, byte[] payload, int qos, boolean retained) {
        this();
        this.topic = topic;
        this.payload = payload;
        this.qos = qos;
        this.retained = retained;
    }

    /**
     * 检查消息是否有效
     */
    public boolean isValid() {
        return topic != null && !topic.isEmpty() && payload != null;
    }
}
