package com.iot.framework.mqtt;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 平台 MQTT 配置（库表 iot_mqtt_config 的映射）。
 *
 * 与 iot-mqtt-broker 里的 MqttBrokerConfig 分开：那个是 Netty Broker 的运行参数，
 * 这个是可以被页面编辑、落库持久化的平台配置。
 *
 * @author iot
 */
public class MqttConfigData {

    /** 全局开关：false 时不启动任何 MQTT 连接 */
    private Boolean enabled = true;

    /** 连接模式：internal（内置 Netty Broker） / emqx（外部 EMQX） */
    private String connectionMode = "internal";

    /** MQTT TCP 端口 */
    private Integer brokerPort = 18883;

    /** WebSocket 端口（浏览器实时订阅用） */
    private Integer webSocketPort = 8083;

    /** 是否启用 WebSocket */
    private Boolean webSocketEnabled = true;

    /** 是否启用账号认证 */
    private Boolean authEnabled = true;

    /** 心跳间隔（秒） */
    private Integer keepAlive = 60;

    /** 会话过期（秒） */
    private Integer sessionExpiry = 3600;

    /** 单条报文上限（字节） */
    private Integer maxMessageSize = 8388608;

    /** MQTT 用户列表：[{username, password, topics:[]}] */
    private List<Map<String, Object>> users = new ArrayList<>();

    /** EMQX 服务器地址 */
    private String emqxUrl;

    /** EMQX 客户端 ID 前缀 */
    private String emqxClientId;

    /** EMQX 账号 */
    private String emqxUsername;

    /** EMQX 密码 */
    private String emqxPassword;

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

    public String getConnectionMode() { return connectionMode; }
    public void setConnectionMode(String connectionMode) { this.connectionMode = connectionMode; }

    public Integer getBrokerPort() { return brokerPort; }
    public void setBrokerPort(Integer brokerPort) { this.brokerPort = brokerPort; }

    public Integer getWebSocketPort() { return webSocketPort; }
    public void setWebSocketPort(Integer webSocketPort) { this.webSocketPort = webSocketPort; }

    public Boolean getWebSocketEnabled() { return webSocketEnabled; }
    public void setWebSocketEnabled(Boolean webSocketEnabled) { this.webSocketEnabled = webSocketEnabled; }

    public Boolean getAuthEnabled() { return authEnabled; }
    public void setAuthEnabled(Boolean authEnabled) { this.authEnabled = authEnabled; }

    public Integer getKeepAlive() { return keepAlive; }
    public void setKeepAlive(Integer keepAlive) { this.keepAlive = keepAlive; }

    public Integer getSessionExpiry() { return sessionExpiry; }
    public void setSessionExpiry(Integer sessionExpiry) { this.sessionExpiry = sessionExpiry; }

    public Integer getMaxMessageSize() { return maxMessageSize; }
    public void setMaxMessageSize(Integer maxMessageSize) { this.maxMessageSize = maxMessageSize; }

    public List<Map<String, Object>> getUsers() { return users; }
    public void setUsers(List<Map<String, Object>> users) { this.users = users; }

    public String getEmqxUrl() { return emqxUrl; }
    public void setEmqxUrl(String emqxUrl) { this.emqxUrl = emqxUrl; }

    public String getEmqxClientId() { return emqxClientId; }
    public void setEmqxClientId(String emqxClientId) { this.emqxClientId = emqxClientId; }

    public String getEmqxUsername() { return emqxUsername; }
    public void setEmqxUsername(String emqxUsername) { this.emqxUsername = emqxUsername; }

    public String getEmqxPassword() { return emqxPassword; }
    public void setEmqxPassword(String emqxPassword) { this.emqxPassword = emqxPassword; }
}
