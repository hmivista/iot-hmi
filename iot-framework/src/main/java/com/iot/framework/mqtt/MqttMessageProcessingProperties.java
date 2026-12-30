package com.iot.framework.mqtt;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MQTT message processing thread pool settings.
 */
@Component
@ConfigurationProperties(prefix = "mqtt.processing")
public class MqttMessageProcessingProperties {

    /**
     * Whether listener dispatch should run on the MQTT processing executor.
     */
    private boolean async = true;

    private int corePoolSize = 16;

    private int maxPoolSize = 64;

    private int queueCapacity = 10000;

    private int keepAliveSeconds = 60;

    /**
     * Whether to print full MQTT payload. Disable in production for throughput.
     */
    private boolean logPayload = false;

    /**
     * Whether to print one summary log for every received MQTT message.
     */
    private boolean logMessageSummary = true;

    public boolean isAsync() {
        return async;
    }

    public void setAsync(boolean async) {
        this.async = async;
    }

    public int getCorePoolSize() {
        return corePoolSize;
    }

    public void setCorePoolSize(int corePoolSize) {
        this.corePoolSize = corePoolSize;
    }

    public int getMaxPoolSize() {
        return maxPoolSize;
    }

    public void setMaxPoolSize(int maxPoolSize) {
        this.maxPoolSize = maxPoolSize;
    }

    public int getQueueCapacity() {
        return queueCapacity;
    }

    public void setQueueCapacity(int queueCapacity) {
        this.queueCapacity = queueCapacity;
    }

    public int getKeepAliveSeconds() {
        return keepAliveSeconds;
    }

    public void setKeepAliveSeconds(int keepAliveSeconds) {
        this.keepAliveSeconds = keepAliveSeconds;
    }

    public boolean isLogPayload() {
        return logPayload;
    }

    public void setLogPayload(boolean logPayload) {
        this.logPayload = logPayload;
    }

    public boolean isLogMessageSummary() {
        return logMessageSummary;
    }

    public void setLogMessageSummary(boolean logMessageSummary) {
        this.logMessageSummary = logMessageSummary;
    }
}
