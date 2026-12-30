package com.iot.framework.config;

/**
 * MQTT 连接模式枚举
 * 
 * @author iot
 * @date 2026-05-18
 */
public enum MqttConnectionMode {
    
    /**
     * 内置 Netty MQTT Broker 模式
     * 使用项目自带的 Netty 实现的 MQTT Broker
     */
    INTERNAL_BROKER("internal"),
    
    /**
     * 外部 EMQX 服务器模式
     * 连接到外部的 EMQX MQTT 服务器
     */
    EMQX_SERVER("emqx");
    
    private final String value;
    
    MqttConnectionMode(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
    
    public static MqttConnectionMode fromValue(String value) {
        for (MqttConnectionMode mode : values()) {
            if (mode.value.equals(value)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("Unknown MQTT connection mode: " + value);
    }
}
