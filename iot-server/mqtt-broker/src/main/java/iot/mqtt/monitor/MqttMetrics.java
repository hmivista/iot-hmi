package iot.mqtt.monitor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * MQTT Broker监控指标
 * 提供关键性能指标的统计和监控
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttMetrics {

    private static final Logger log = LoggerFactory.getLogger(MqttMetrics.class);

    // 连接相关指标
    private final AtomicInteger currentConnections = new AtomicInteger(0);
    private final AtomicLong totalConnections = new AtomicLong(0);
    private final AtomicLong totalDisconnections = new AtomicLong(0);
    private final AtomicLong failedConnections = new AtomicLong(0);

    // 消息相关指标
    private final AtomicLong totalMessagesReceived = new AtomicLong(0);
    private final AtomicLong totalMessagesSent = new AtomicLong(0);
    private final AtomicLong totalBytesReceived = new AtomicLong(0);
    private final AtomicLong totalBytesSent = new AtomicLong(0);
    
    // 按QoS分类的消息统计
    private final AtomicLong qos0Messages = new AtomicLong(0);
    private final AtomicLong qos1Messages = new AtomicLong(0);
    private final AtomicLong qos2Messages = new AtomicLong(0);

    // 订阅相关指标
    private final AtomicInteger totalSubscriptions = new AtomicInteger(0);
    private final AtomicLong totalSubscribeRequests = new AtomicLong(0);
    private final AtomicLong totalUnsubscribeRequests = new AtomicLong(0);

    // 错误相关指标
    private final AtomicLong totalErrors = new AtomicLong(0);
    private final AtomicLong authFailures = new AtomicLong(0);
    private final AtomicLong protocolErrors = new AtomicLong(0);

    // 性能指标
    private volatile long lastMetricsLogTime = System.currentTimeMillis();
    private volatile long lastMessagesReceived = 0;
    private volatile long lastMessagesSent = 0;

    /**
     * 连接成功
     */
    public void onConnect() {
        currentConnections.incrementAndGet();
        totalConnections.incrementAndGet();
    }

    /**
     * 连接失败
     */
    public void onConnectFailed() {
        failedConnections.incrementAndGet();
    }

    /**
     * 断开连接
     */
    public void onDisconnect() {
        int current = currentConnections.decrementAndGet();
        totalDisconnections.incrementAndGet();
        if (current < 0) {
            log.warn("连接数异常: {}", current);
            currentConnections.set(0);
        }
    }

    /**
     * 收到消息
     * 
     * @param qos QoS级别
     * @param bytes 消息字节数
     */
    public void onMessageReceived(int qos, long bytes) {
        totalMessagesReceived.incrementAndGet();
        totalBytesReceived.addAndGet(bytes);
        
        switch (qos) {
            case 0:
                qos0Messages.incrementAndGet();
                break;
            case 1:
                qos1Messages.incrementAndGet();
                break;
            case 2:
                qos2Messages.incrementAndGet();
                break;
        }
    }

    /**
     * 发送消息
     * 
     * @param bytes 消息字节数
     */
    public void onMessageSent(long bytes) {
        totalMessagesSent.incrementAndGet();
        totalBytesSent.addAndGet(bytes);
    }

    /**
     * 订阅
     */
    public void onSubscribe() {
        totalSubscriptions.incrementAndGet();
        totalSubscribeRequests.incrementAndGet();
    }

    /**
     * 取消订阅
     */
    public void onUnsubscribe() {
        totalSubscriptions.decrementAndGet();
        totalUnsubscribeRequests.incrementAndGet();
    }

    /**
     * 记录错误
     */
    public void onError() {
        totalErrors.incrementAndGet();
    }

    /**
     * 记录认证失败
     */
    public void onAuthFailure() {
        authFailures.incrementAndGet();
    }

    /**
     * 记录协议错误
     */
    public void onProtocolError() {
        protocolErrors.incrementAndGet();
    }

    /**
     * 获取当前连接数
     */
    public int getCurrentConnections() {
        return currentConnections.get();
    }

    /**
     * 获取总连接数
     */
    public long getTotalConnections() {
        return totalConnections.get();
    }

    /**
     * 获取收到的消息总数
     */
    public long getTotalMessagesReceived() {
        return totalMessagesReceived.get();
    }

    /**
     * 获取发送的消息总数
     */
    public long getTotalMessagesSent() {
        return totalMessagesSent.get();
    }

    /**
     * 获取总订阅数
     */
    public int getTotalSubscriptions() {
        return totalSubscriptions.get();
    }

    /**
     * 打印监控指标
     */
    public void printMetrics() {
        long now = System.currentTimeMillis();
        long interval = (now - lastMetricsLogTime) / 1000; // 秒
        if (interval == 0) interval = 1;

        long currentReceived = totalMessagesReceived.get();
        long currentSent = totalMessagesSent.get();
        
        long receivedPerSec = (currentReceived - lastMessagesReceived) / interval;
        long sentPerSec = (currentSent - lastMessagesSent) / interval;

        log.info("========== MQTT Broker 监控指标 ==========");
        log.info("当前连接数: {}", currentConnections.get());
        log.info("总连接数: {}", totalConnections.get());
        log.info("总断开连接数: {}", totalDisconnections.get());
        log.info("连接失败数: {}", failedConnections.get());
        log.info("收到消息总数: {} ({} msg/s)", currentReceived, receivedPerSec);
        log.info("发送消息总数: {} ({} msg/s)", currentSent, sentPerSec);
        log.info("接收字节数: {} MB", totalBytesReceived.get() / 1024 / 1024);
        log.info("发送字节数: {} MB", totalBytesSent.get() / 1024 / 1024);
        log.info("QoS 0消息: {}", qos0Messages.get());
        log.info("QoS 1消息: {}", qos1Messages.get());
        log.info("QoS 2消息: {}", qos2Messages.get());
        log.info("当前订阅数: {}", totalSubscriptions.get());
        log.info("订阅请求总数: {}", totalSubscribeRequests.get());
        log.info("取消订阅请求总数: {}", totalUnsubscribeRequests.get());
        log.info("错误总数: {}", totalErrors.get());
        log.info("认证失败数: {}", authFailures.get());
        log.info("协议错误数: {}", protocolErrors.get());
        log.info("==========================================");

        lastMetricsLogTime = now;
        lastMessagesReceived = currentReceived;
        lastMessagesSent = currentSent;
    }

    /**
     * 重置所有指标
     */
    public void reset() {
        currentConnections.set(0);
        totalConnections.set(0);
        totalDisconnections.set(0);
        failedConnections.set(0);
        totalMessagesReceived.set(0);
        totalMessagesSent.set(0);
        totalBytesReceived.set(0);
        totalBytesSent.set(0);
        qos0Messages.set(0);
        qos1Messages.set(0);
        qos2Messages.set(0);
        totalSubscriptions.set(0);
        totalSubscribeRequests.set(0);
        totalUnsubscribeRequests.set(0);
        totalErrors.set(0);
        authFailures.set(0);
        protocolErrors.set(0);
        lastMetricsLogTime = System.currentTimeMillis();
        lastMessagesReceived = 0;
        lastMessagesSent = 0;
        
        log.info("监控指标已重置");
    }

    /**
     * 获取指标摘要（用于API返回）
     */
    public String getMetricsSummary() {
        return String.format(
            "Connections: %d (current), %d (total) | " +
            "Messages: %d (received), %d (sent) | " +
            "Subscriptions: %d | " +
            "Errors: %d",
            currentConnections.get(),
            totalConnections.get(),
            totalMessagesReceived.get(),
            totalMessagesSent.get(),
            totalSubscriptions.get(),
            totalErrors.get()
        );
    }
}
