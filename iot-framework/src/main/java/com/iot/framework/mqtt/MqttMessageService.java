package com.iot.framework.mqtt;

import com.iot.common.core.mqtt.MqttPublisher;
import com.iot.framework.config.EmqxMqttConfig;
import iot.mqtt.MqttBrokerServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * MQTT 消息服务
 * 支持两种连接方式：内置Broker 和 EMQX服务器
 * 
 * @author iot
 * @date 2026-05-18
 */
@Service
public class MqttMessageService implements MqttPublisher {

    private static final Logger log = LoggerFactory.getLogger(MqttMessageService.class);

    @Value("${mqtt.enabled:false}")
    private boolean mqttEnabled;

    @Value("${mqtt.connection-mode:internal}")
    private String connectionMode;

    @Autowired(required = false)
    private EmqxMqttConfig emqxMqttConfig;

    @Autowired(required = false)
    private MqttBrokerServer mqttBrokerServer;
    
    @Autowired
    private MqttMessageListenerRegistry messageListenerRegistry;

    /**
     * 发布消息
     * 
     * @param topic 主题
     * @param payload 消息内容
     * @param qos QoS级别 (0, 1, 2)
     * @param retained 是否保留消息
     */
    public void publish(String topic, String payload, int qos, boolean retained) {
        if (!mqttEnabled) {
            log.warn("MQTT功能未启用，无法发布消息: topic={}", topic);
            throw new IllegalStateException("MQTT功能未启用");
        }
        
        try {
            if ("emqx".equals(connectionMode)) {
                // 使用EMQX服务器
                if (emqxMqttConfig == null || !emqxMqttConfig.isConnected()) {
                    log.error("EMQX MQTT客户端未连接");
                    throw new RuntimeException("EMQX MQTT客户端未连接");
                }
                emqxMqttConfig.publish(topic, payload, qos, retained);
                log.debug("通过EMQX发布消息: topic={}, qos={}", topic, qos);
            } else {
                // 内置 Broker：走 broker 内部发布，把消息直接投递给在线订阅者。
                // 语义与客户端 publish 一致（保留消息同样生效），不需要平台自连 TCP。
                if (mqttBrokerServer == null || !mqttBrokerServer.isRunning()) {
                    throw new IllegalStateException("内置Broker未运行，无法发布消息");
                }
                mqttBrokerServer.publishInternal(topic, payload.getBytes(StandardCharsets.UTF_8), qos, retained);
                log.debug("通过内置Broker发布消息: topic={}, qos={}", topic, qos);
            }
        } catch (Exception e) {
            log.error("发布MQTT消息失败: topic={}", topic, e);
            throw new RuntimeException("发布MQTT消息失败", e);
        }
    }

    /**
     * 发布消息（默认QoS 1，不保留）
     * 
     * @param topic 主题
     * @param payload 消息内容
     */
    public void publish(String topic, String payload) {
        publish(topic, payload, 1, false);
    }

    /**
     * 订阅主题
     * 
     * @param topic 主题
     * @param qos QoS级别
     */
    public void subscribe(String topic, int qos) {
        if (!mqttEnabled) {
            log.warn("MQTT功能未启用，无法订阅主题: topic={}", topic);
            return;
        }
        
        try {
            if ("emqx".equals(connectionMode)) {
                // 使用EMQX服务器
                if (emqxMqttConfig == null || !emqxMqttConfig.isConnected()) {
                    log.error("EMQX MQTT客户端未连接");
                    throw new RuntimeException("EMQX MQTT客户端未连接");
                }
                emqxMqttConfig.subscribe(topic, qos);
                log.info("通过EMQX订阅主题: topic={}, qos={}", topic, qos);
            } else {
                // 使用内置Broker
                // TODO: 调用内置Broker的订阅方法
                log.info("通过内置Broker订阅主题: topic={}, qos={}", topic, qos);
            }
        } catch (Exception e) {
            log.error("订阅MQTT主题失败: topic={}", topic, e);
            throw new RuntimeException("订阅MQTT主题失败", e);
        }
    }
    
    /**
     * 订阅主题并注册消息监听器
     * 
     * @param topic 主题
     * @param qos QoS级别
     * @param listener 消息处理函数
     */
    public void subscribe(String topic, int qos, Consumer<MqttMessageListenerRegistry.MqttMessageData> listener) {
        if (!mqttEnabled) {
            log.warn("MQTT功能未启用，无法订阅主题和注册监听器: topic={}", topic);
            return;
        }
        
        // 注册监听器
        messageListenerRegistry.registerListener(topic, listener);
        
        // 订阅主题
        subscribe(topic, qos);
    }

    /**
     * 取消订阅
     * 
     * @param topic 主题
     */
    public void unsubscribe(String topic) {
        if (!mqttEnabled) {
            log.warn("MQTT功能未启用，无法取消订阅: topic={}", topic);
            return;
        }
        
        try {
            if ("emqx".equals(connectionMode)) {
                // 使用EMQX服务器
                if (emqxMqttConfig != null && emqxMqttConfig.isConnected()) {
                    emqxMqttConfig.unsubscribe(topic);
                    log.info("通过EMQX取消订阅: topic={}", topic);
                }
            } else {
                // 使用内置Broker
                // TODO: 调用内置Broker的取消订阅方法
                log.info("通过内置Broker取消订阅: topic={}", topic);
            }
        } catch (Exception e) {
            log.error("取消订阅MQTT主题失败: topic={}", topic, e);
            throw new RuntimeException("取消订阅MQTT主题失败", e);
        }
    }

    /**
     * 获取当前连接模式
     */
    public String getConnectionMode() {
        return connectionMode;
    }

    /**
     * 检查连接状态
     */
    public boolean isConnected() {
        if (!mqttEnabled) {
            return false;
        }
        
        if ("emqx".equals(connectionMode)) {
            return emqxMqttConfig != null && emqxMqttConfig.isConnected();
        } else {
            // 内置Broker：检查是否已启动
            return mqttBrokerServer != null && mqttBrokerServer.isRunning();
        }
    }
    
    /**
     * 获取消息监听器注册表
     */
    public MqttMessageListenerRegistry getMessageListenerRegistry() {
        return messageListenerRegistry;
    }
}
