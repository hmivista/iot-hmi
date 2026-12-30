package iot.mqtt;

import iot.mqtt.constant.MqttConstants;

/**
 * MQTT Broker配置类
 * 可以通过此类统一管理配置
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttBrokerConfig {

    /**
     * MQTT服务器端口
     */
    private int port = MqttConstants.DEFAULT_MQTT_PORT;

    /**
     * WebSocket端口
     */
    private int webSocketPort = MqttConstants.DEFAULT_WEBSOCKET_PORT;

    /**
     * 是否启用WebSocket
     */
    private boolean webSocketEnabled = false;

    /**
     * 最大消息大小（字节）
     */
    private int maxMessageSize = MqttConstants.DEFAULT_MAX_MESSAGE_SIZE;

    /**
     * 默认心跳间隔（秒）
     */
    private int keepAlive = MqttConstants.DEFAULT_KEEP_ALIVE;

    /**
     * 会话过期时间（秒）
     */
    private int sessionExpiry = MqttConstants.DEFAULT_SESSION_EXPIRY;

    /**
     * 是否启用认证
     */
    private boolean authEnabled = false;

    /**
     * 是否启用消息持久化
     */
    private boolean persistenceEnabled = true;

    /**
     * 是否定时打印监控指标日志
     */
    private boolean metricsLogEnabled = false;

    /**
     * 监控指标日志打印间隔（秒）
     */
    private int metricsLogIntervalSeconds = 60;

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public int getWebSocketPort() {
        return webSocketPort;
    }

    public void setWebSocketPort(int webSocketPort) {
        this.webSocketPort = webSocketPort;
    }

    public boolean isWebSocketEnabled() {
        return webSocketEnabled;
    }

    public void setWebSocketEnabled(boolean webSocketEnabled) {
        this.webSocketEnabled = webSocketEnabled;
    }

    public int getMaxMessageSize() {
        return maxMessageSize;
    }

    public void setMaxMessageSize(int maxMessageSize) {
        this.maxMessageSize = maxMessageSize;
    }

    public int getKeepAlive() {
        return keepAlive;
    }

    public void setKeepAlive(int keepAlive) {
        this.keepAlive = keepAlive;
    }

    public int getSessionExpiry() {
        return sessionExpiry;
    }

    public void setSessionExpiry(int sessionExpiry) {
        this.sessionExpiry = sessionExpiry;
    }

    public boolean isAuthEnabled() {
        return authEnabled;
    }

    public void setAuthEnabled(boolean authEnabled) {
        this.authEnabled = authEnabled;
    }

    public boolean isPersistenceEnabled() {
        return persistenceEnabled;
    }

    public void setPersistenceEnabled(boolean persistenceEnabled) {
        this.persistenceEnabled = persistenceEnabled;
    }

    public boolean isMetricsLogEnabled() {
        return metricsLogEnabled;
    }

    public void setMetricsLogEnabled(boolean metricsLogEnabled) {
        this.metricsLogEnabled = metricsLogEnabled;
    }

    public int getMetricsLogIntervalSeconds() {
        return metricsLogIntervalSeconds;
    }

    public void setMetricsLogIntervalSeconds(int metricsLogIntervalSeconds) {
        this.metricsLogIntervalSeconds = metricsLogIntervalSeconds;
    }

    @Override
    public String toString() {
        return "MqttBrokerConfig{" +
                "port=" + port +
                ", webSocketPort=" + webSocketPort +
                ", webSocketEnabled=" + webSocketEnabled +
                ", maxMessageSize=" + maxMessageSize +
                ", keepAlive=" + keepAlive +
                ", sessionExpiry=" + sessionExpiry +
                ", authEnabled=" + authEnabled +
                ", persistenceEnabled=" + persistenceEnabled +
                ", metricsLogEnabled=" + metricsLogEnabled +
                ", metricsLogIntervalSeconds=" + metricsLogIntervalSeconds +
                '}';
    }
}
