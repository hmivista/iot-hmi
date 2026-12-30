package iot.mqtt.model;

import io.netty.channel.Channel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MQTT客户端会话
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttSession {

    /**
     * 客户端ID
     */
    private String clientId;

    /**
     * 客户端连接通道
     */
    private Channel channel;

    /**
     * 是否清洁会话
     */
    private boolean cleanSession;

    /**
     * 心跳间隔（秒）
     */
    private int keepAlive;

    /**
     * 用户名
     */
    private String username;

    /**
     * 遗嘱消息
     */
    private WillMessage willMessage;

    /**
     * 会话过期时间（时间戳）
     */
    private Long expiryTime;

    /**
     * 待发送的消息队列（QoS 1和2）
     */
    private Map<Integer, MqttPublishData> pendingMessages;

    /**
     * 已发送待确认的消息（QoS 1和2）
     */
    private Map<Integer, MqttPublishData> unAcknowledgedMessages;

    /**
     * 下一个报文标识符
     */
    private volatile int nextPacketId = 1;

    /**
     * 会话创建时间
     */
    private Long createTime;

    /**
     * 最后活跃时间
     */
    private Long lastActiveTime;

    // Getter 和 Setter 方法
    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public Channel getChannel() {
        return channel;
    }

    public void setChannel(Channel channel) {
        this.channel = channel;
    }

    public boolean isCleanSession() {
        return cleanSession;
    }

    public void setCleanSession(boolean cleanSession) {
        this.cleanSession = cleanSession;
    }

    public int getKeepAlive() {
        return keepAlive;
    }

    public void setKeepAlive(int keepAlive) {
        this.keepAlive = keepAlive;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public WillMessage getWillMessage() {
        return willMessage;
    }

    public void setWillMessage(WillMessage willMessage) {
        this.willMessage = willMessage;
    }

    public Long getExpiryTime() {
        return expiryTime;
    }

    public void setExpiryTime(Long expiryTime) {
        this.expiryTime = expiryTime;
    }

    public Map<Integer, MqttPublishData> getPendingMessages() {
        return pendingMessages;
    }

    public void setPendingMessages(Map<Integer, MqttPublishData> pendingMessages) {
        this.pendingMessages = pendingMessages;
    }

    public Map<Integer, MqttPublishData> getUnAcknowledgedMessages() {
        return unAcknowledgedMessages;
    }

    public void setUnAcknowledgedMessages(Map<Integer, MqttPublishData> unAcknowledgedMessages) {
        this.unAcknowledgedMessages = unAcknowledgedMessages;
    }

    public void setNextPacketId(int nextPacketId) {
        this.nextPacketId = nextPacketId;
    }

    public Long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Long createTime) {
        this.createTime = createTime;
    }

    public Long getLastActiveTime() {
        return lastActiveTime;
    }

    public void setLastActiveTime(Long lastActiveTime) {
        this.lastActiveTime = lastActiveTime;
    }

    public MqttSession() {
        this.pendingMessages = new ConcurrentHashMap<>();
        this.unAcknowledgedMessages = new ConcurrentHashMap<>();
        this.createTime = System.currentTimeMillis();
        this.lastActiveTime = System.currentTimeMillis();
    }

    public MqttSession(String clientId, Channel channel, boolean cleanSession, int keepAlive) {
        this();
        this.clientId = clientId;
        this.channel = channel;
        this.cleanSession = cleanSession;
        this.keepAlive = keepAlive;
    }

    /**
     * 获取下一个报文标识符
     */
    public synchronized int getNextPacketId() {
        if (nextPacketId > 65535) {
            nextPacketId = 1;
        }
        return nextPacketId++;
    }

    /**
     * 更新最后活跃时间
     */
    public void touch() {
        this.lastActiveTime = System.currentTimeMillis();
    }

    /**
     * 检查会话是否过期
     */
    public boolean isExpired() {
        if (expiryTime == null) {
            return false;
        }
        return System.currentTimeMillis() > expiryTime;
    }

    /**
     * 获取连接时长（秒）
     */
    public long getConnectionDuration() {
        if (createTime == null) {
            return 0;
        }
        return (System.currentTimeMillis() - createTime) / 1000;
    }

    /**
     * 遗嘱消息
     */
    public static class WillMessage {
        /**
         * 遗嘱主题
         */
        private String topic;

        /**
         * 遗嘱消息内容
         */
        private byte[] payload;

        /**
         * QoS级别
         */
        private int qos;

        /**
         * 是否保留
         */
        private boolean retained;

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
    }
}
