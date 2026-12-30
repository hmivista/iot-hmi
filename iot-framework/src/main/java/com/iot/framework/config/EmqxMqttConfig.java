package com.iot.framework.config;

import com.iot.framework.mqtt.MqttMessageListenerRegistry;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Conditional;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;

/**
 * EMQX MQTT 客户端配置
 * 用于连接外部 EMQX 消息服务器
 * 
 * @author iot
 * @date 2026-05-18
 */
@Component
@Conditional(EmqxEnabledCondition.class)
@ConfigurationProperties(prefix = "mqtt.emqx")
public class EmqxMqttConfig {

    private static final Logger log = LoggerFactory.getLogger(EmqxMqttConfig.class);

    @Value("${mqtt.emqx.broker-url:tcp://127.0.0.1:1883}")
    private String brokerUrl;

    @Value("${mqtt.emqx.client-id:iot-system-client}")
    private String clientId;

    @Value("${mqtt.emqx.username:admin}")
    private String username;

    @Value("${mqtt.emqx.password:public}")
    private String password;

    @Value("${mqtt.emqx.keep-alive-interval:60}")
    private int keepAliveInterval;

    @Value("${mqtt.emqx.connection-timeout:30}")
    private int connectionTimeout;

    @Value("${mqtt.emqx.automatic-reconnect:true}")
    private boolean automaticReconnect;

    @Value("${mqtt.emqx.clean-session:true}")
    private boolean cleanSession;

    @Value("${mqtt.emqx.max-inflight:10000}")
    private int maxInflight;

    @Value("${mqtt.emqx.reconnect-initial-delay-seconds:1}")
    private int reconnectInitialDelaySeconds;

    @Value("${mqtt.emqx.reconnect-max-delay-seconds:30}")
    private int reconnectMaxDelaySeconds;

    @Value("${mqtt.emqx.subscribe-retry-count:5}")
    private int subscribeRetryCount;

    @Value("${mqtt.emqx.subscribe-retry-initial-delay-ms:1000}")
    private long subscribeRetryInitialDelayMs;

    // EMQX订阅主题列表
    private List<Map<String, Object>> subscribeTopics = new ArrayList<>();

    private MqttClient mqttClient;

    /** 实际使用的 clientId：配置项作为前缀，启动时追加随机后缀，避免公共broker上clientId顶号 */
    private volatile String resolvedClientId;

    private final ScheduledExecutorService reconnectExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r);
        thread.setName("emqx-mqtt-reconnect");
        thread.setDaemon(true);
        return thread;
    });

    private final AtomicBoolean stopped = new AtomicBoolean(false);

    private final AtomicBoolean reconnectScheduled = new AtomicBoolean(false);

    private final AtomicInteger reconnectAttempts = new AtomicInteger(0);

    private volatile boolean connected = false;

    private volatile long lastConnectedAt = 0L;

    private volatile long lastDisconnectedAt = 0L;

    private volatile String lastDisconnectReason = "";
    
    @Autowired
    private MqttMessageListenerRegistry messageListenerRegistry;
    
    public void setSubscribeTopics(List<Map<String, Object>> subscribeTopics) {
        this.subscribeTopics = subscribeTopics;
    }

    @PostConstruct
    public void init() {
        try {
            log.info("══════════════════════════════════════════════════════");
            log.info("  初始化 EMQX MQTT 客户端");
            log.info("══════════════════════════════════════════════════════");
            log.info("  服务器地址: {}", brokerUrl);
            log.info("  客户端ID: {}", clientId);
            log.info("  用户名: {}", username != null ? username : "(空)");
            log.info("  心跳间隔: {}秒", keepAliveInterval);
            log.info("  自动重连: {}", automaticReconnect ? "是" : "否");
            log.info("══════════════════════════════════════════════════════");

            connect();
            
        } catch (Exception e) {
            log.error("EMQX MQTT 客户端初始化失败", e);
            scheduleReconnect();
        }
    }

    /**
     * 连接到 EMQX 服务器
     */
    private synchronized void connect() throws MqttException {
        if (stopped.get()) {
            log.info("EMQX MQTT客户端正在关闭，跳过连接");
            return;
        }

        if (mqttClient == null) {
            resolvedClientId = buildResolvedClientId();
            mqttClient = new MqttClient(brokerUrl, resolvedClientId, null);
            mqttClient.setCallback(createCallback());
        }

        if (mqttClient.isConnected()) {
            connected = true;
            return;
        }

        mqttClient.connect(createConnectOptions());
    }

    private MqttConnectOptions createConnectOptions() {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setUserName(username);
        if (password != null) {
            options.setPassword(password.toCharArray());
        }
        options.setKeepAliveInterval(keepAliveInterval);
        options.setConnectionTimeout(connectionTimeout);
        options.setAutomaticReconnect(automaticReconnect);
        options.setCleanSession(cleanSession);
        options.setMaxInflight(maxInflight);
        return options;
    }

    private MqttCallbackExtended createCallback() {
        return new MqttCallbackExtended() {
            @Override
            public void connectComplete(boolean reconnect, String serverURI) {
                connected = true;
                lastConnectedAt = System.currentTimeMillis();
                reconnectAttempts.set(0);
                reconnectScheduled.set(false);

                log.info("EMQX MQTT连接成功: reconnect={}, serverURI={}, clientId={}",
                        reconnect, serverURI, resolvedClientId);
                autoSubscribeTopics();
            }

            @Override
            public void connectionLost(Throwable cause) {
                connected = false;
                lastDisconnectedAt = System.currentTimeMillis();
                lastDisconnectReason = cause == null ? "unknown" : cause.getMessage();
                log.warn("EMQX MQTT连接断开: clientId={}, reason={}", clientId, lastDisconnectReason);
                scheduleReconnect();
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) throws Exception {
                String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
                log.debug("收到MQTT消息: topic={}, qos={}, retained={}, payloadSize={}",
                        topic, message.getQos(), message.isRetained(), message.getPayload().length);
                messageListenerRegistry.dispatchMessage(topic, payload);
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                log.debug("消息投递完成: messageId={}", token.getMessageId());
            }
        };
    }
    
    /**
     * 自动订阅配置的主题
     */
    private void autoSubscribeTopics() {
        if (subscribeTopics == null || subscribeTopics.isEmpty()) {
            log.info("未配置EMQX订阅主题，跳过自动订阅");
            return;
        }
        
        log.info("开始自动订阅 {} 个主题", subscribeTopics.size());
        
        for (Map<String, Object> topicConfig : subscribeTopics) {
            String topic = (String) topicConfig.get("topic");
            Object qosObj = topicConfig.get("qos");
            int qos = qosObj != null ? ((Number) qosObj).intValue() : 1;

            if (topic == null || topic.trim().isEmpty()) {
                log.warn("跳过空主题配置: {}", topicConfig);
                continue;
            }

            subscribeWithRetry(topic, qos);
        }
        
        log.info("自动订阅完成，共配置 {} 个主题", subscribeTopics.size());
    }

    private void subscribeWithRetry(String topic, int qos) {
        long delayMs = Math.max(100L, subscribeRetryInitialDelayMs);

        for (int attempt = 1; attempt <= subscribeRetryCount; attempt++) {
            try {
                if (mqttClient == null || !mqttClient.isConnected()) {
                    throw new MqttException(MqttException.REASON_CODE_CLIENT_NOT_CONNECTED);
                }

                mqttClient.subscribe(topic, qos);
                log.info("自动订阅主题成功: topic={}, qos={}, attempt={}", topic, qos, attempt);
                return;
            } catch (Exception e) {
                log.warn("订阅主题失败: topic={}, attempt={}/{}, error={}",
                        topic, attempt, subscribeRetryCount, e.getMessage());

                if (attempt >= subscribeRetryCount) {
                    log.error("订阅主题最终失败: topic={}, qos={}", topic, qos, e);
                    if (mqttClient == null || !mqttClient.isConnected()) {
                        scheduleReconnect();
                    }
                    return;
                }

                sleepQuietly(delayMs);
                delayMs = Math.min(delayMs * 2, 10000L);
            }
        }
    }

    /**
     * 生成实际使用的 clientId：配置前缀 + 随机后缀。
     * 每次进程启动都不同，避免与旧连接或他人在公共broker上的同名连接互相顶号。
     */
    private String buildResolvedClientId() {
        String prefix = (clientId == null || clientId.trim().isEmpty()) ? "iot-system-client" : clientId.trim();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        return prefix + "-" + suffix;
    }

    /**
     * 发布消息
     * 
     * @param topic 主题
     * @param payload 消息内容
     * @param qos QoS级别 (0, 1, 2)
     * @param retained 是否保留消息
     */
    public void publish(String topic, String payload, int qos, boolean retained) throws MqttException {
        if (mqttClient == null || !mqttClient.isConnected()) {
            log.error("EMQX MQTT 客户端未连接");
            throw new MqttException(MqttException.REASON_CODE_CLIENT_NOT_CONNECTED);
        }
        
        MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
        message.setQos(qos);
        message.setRetained(retained);
        
        mqttClient.publish(topic, message);
        log.debug("发布消息成功: topic={}, qos={}", topic, qos);
    }

    /**
     * 发布消息（默认QoS 1，不保留）
     * 
     * @param topic 主题
     * @param payload 消息内容
     */
    public void publish(String topic, String payload) throws MqttException {
        publish(topic, payload, 1, false);
    }

    /**
     * 订阅主题
     * 
     * @param topic 主题
     * @param qos QoS级别
     */
    public void subscribe(String topic, int qos) throws MqttException {
        if (mqttClient == null || !mqttClient.isConnected()) {
            log.error("EMQX MQTT 客户端未连接");
            throw new MqttException(MqttException.REASON_CODE_CLIENT_NOT_CONNECTED);
        }
        
        mqttClient.subscribe(topic, qos);
        log.info("订阅主题成功: topic={}, qos={}", topic, qos);
    }

    /**
     * 取消订阅
     * 
     * @param topic 主题
     */
    public void unsubscribe(String topic) throws MqttException {
        if (mqttClient != null && mqttClient.isConnected()) {
            mqttClient.unsubscribe(topic);
            log.info("取消订阅成功: topic={}", topic);
        }
    }

    /**
     * 获取 MQTT 客户端实例
     */
    public MqttClient getMqttClient() {
        return mqttClient;
    }

    /**
     * 检查是否已连接
     */
    public boolean isConnected() {
        return connected && mqttClient != null && mqttClient.isConnected();
    }

    private void scheduleReconnect() {
        if (stopped.get()) {
            return;
        }

        if (!reconnectScheduled.compareAndSet(false, true)) {
            return;
        }

        int attempt = reconnectAttempts.incrementAndGet();
        long delay = calculateReconnectDelaySeconds(attempt);
        log.info("计划EMQX MQTT重连: attempt={}, delay={}s", attempt, delay);

        reconnectExecutor.schedule(() -> {
            reconnectScheduled.set(false);
            reconnect();
        }, delay, TimeUnit.SECONDS);
    }

    private long calculateReconnectDelaySeconds(int attempt) {
        long initialDelay = Math.max(1, reconnectInitialDelaySeconds);
        long maxDelay = Math.max(initialDelay, reconnectMaxDelaySeconds);
        long delay = initialDelay;

        for (int i = 1; i < attempt; i++) {
            delay = Math.min(delay * 2, maxDelay);
        }

        return delay;
    }

    private void reconnect() {
        if (stopped.get()) {
            return;
        }

        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                connected = true;
                reconnectAttempts.set(0);
                return;
            }

            log.info("开始执行EMQX MQTT补偿重连: attempt={}", reconnectAttempts.get());
            connect();
        } catch (Exception e) {
            connected = false;
            log.warn("EMQX MQTT补偿重连失败: attempt={}, error={}",
                    reconnectAttempts.get(), e.getMessage());
            scheduleReconnect();
        }
    }

    private void sleepQuietly(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @PreDestroy
    public void destroy() {
        stopped.set(true);
        reconnectExecutor.shutdownNow();

        if (mqttClient != null) {
            try {
                log.info("正在关闭EMQX MQTT客户端连接...");
                if (mqttClient.isConnected()) {
                    mqttClient.disconnect();
                }
                connected = false;
                mqttClient.close();
                log.info("EMQX MQTT客户端已关闭");
            } catch (MqttException e) {
                log.error("关闭EMQX MQTT客户端失败", e);
            }
        }
    }

    public long getLastConnectedAt() {
        return lastConnectedAt;
    }

    public long getLastDisconnectedAt() {
        return lastDisconnectedAt;
    }

    public String getLastDisconnectReason() {
        return lastDisconnectReason;
    }

    public int getReconnectAttempts() {
        return reconnectAttempts.get();
    }
}
