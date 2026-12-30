package iot.mqtt;

import iot.mqtt.connection.MqttConnectionManager;
import iot.mqtt.constant.MqttConstants;
import iot.mqtt.monitor.MqttMetrics;
import iot.mqtt.model.MqttPublishData;
import iot.mqtt.router.MessageRouter;
import iot.mqtt.security.MqttAuthenticator;
import iot.mqtt.security.SimpleMqttAuthenticator;
import iot.mqtt.session.SessionManager;
import iot.mqtt.subscription.SubscriptionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/**
 * MQTT Broker服务器
 * 基于Netty实现的高性能MQTT消息代理
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttBrokerServer {

    private static final Logger log = LoggerFactory.getLogger(MqttBrokerServer.class);

    /**
     * 平台内部发布的发布者标识。
     * 真实客户端的 clientId 不会使用这个值，因此路由时「不投递给发布者自身」不会误跳过订阅者。
     */
    private static final String INTERNAL_PUBLISHER_ID = "__platform__";

    private MqttConnectionManager connectionManager;
    private SessionManager sessionManager;
    private SubscriptionManager subscriptionManager;
    private MessageRouter messageRouter;
    private MqttAuthenticator authenticator;
    private MqttMetrics metrics;
    private ScheduledExecutorService metricsScheduler;
    private MqttBrokerConfig config;
    private BiConsumer<String, String> applicationMessageConsumer;

    /**
     * 启动MQTT Broker
     */
    public void start() {
        start(MqttConstants.DEFAULT_MQTT_PORT);
    }

    /**
     * 启动MQTT Broker（指定端口）
     * 
     * @param port 端口号
     */
    public synchronized void start(int port) {
        start(port, null);
    }

    /**
     * 启动MQTT Broker（指定端口和配置）
     * 
     * @param port 端口号
     * @param config 配置对象
     */
    public synchronized void start(int port, MqttBrokerConfig config) {
        if (connectionManager != null && connectionManager.isRunning()) {
            log.warn("MQTT Broker已在运行中，端口: {}", connectionManager.getPort());
            return;
        }

        this.config = config != null ? config : new MqttBrokerConfig();
        this.config.setPort(port);

        log.info("正在启动 MQTT Broker Server - 端口: {}, 协议: MQTT v3.1.1", port);

        try {
            // 初始化核心组件
            sessionManager = new SessionManager();
            subscriptionManager = new SubscriptionManager();
            messageRouter = new MessageRouter(sessionManager, subscriptionManager);
            messageRouter.setApplicationMessageConsumer(applicationMessageConsumer);
            
            // 初始化认证器
            authenticator = new SimpleMqttAuthenticator(this.config.isAuthEnabled());
            authenticator.init();
            
            // 初始化监控指标
            metrics = new MqttMetrics();
            if (this.config.isMetricsLogEnabled()) {
                startMetricsReporter();
            } else {
                log.info("监控指标日志未启用");
            }

            // 创建连接管理器 - 传递认证器和监控指标，以及 WebSocket 监听参数
            connectionManager = new MqttConnectionManager(
                    port,
                    sessionManager,
                    subscriptionManager,
                    messageRouter,
                    authenticator,
                    metrics,
                    this.config.getWebSocketPort(),
                    this.config.isWebSocketEnabled(),
                    this.config.getMaxMessageSize(),
                    this.config.getKeepAlive()
            );

            // 启动服务器
            connectionManager.start();

            // 添加JVM关闭钩子
            addShutdownHook();

            log.info("MQTT Broker Server 启动成功 - TCP: 0.0.0.0:{}, WebSocket: {}, 状态: 运行中",
                    port,
                    connectionManager.isWebSocketRunning()
                            ? "0.0.0.0:" + connectionManager.getWebSocketPort()
                                    + MqttConstants.DEFAULT_WEBSOCKET_PATH
                            : "未启用");
            
        } catch (Exception e) {
            stopMetricsReporter();
            log.error("MQTT Broker Server 启动失败: {}", e.getMessage(), e);
            throw new RuntimeException("MQTT Broker启动失败", e);
        }
    }

    /**
     * 停止MQTT Broker
     */
    public synchronized void stop() {
        if (connectionManager != null) {
            int sessionCount = sessionManager != null ? sessionManager.getSessionCount() : 0;
            
            log.info("正在关闭 MQTT Broker Server - 当前在线客户端数: {}", sessionCount);
            
            // 停止指标报告
            stopMetricsReporter();
            
            // 打印最终指标
            if (metrics != null) {
                metrics.printMetrics();
            }
            
            // 销毁认证器
            if (authenticator != null) {
                authenticator.destroy();
            }
            
            connectionManager.stop();
            
            log.info("MQTT Broker Server 已停止");
        }
    }

    /**
     * 检查服务器是否运行中
     */
    public boolean isRunning() {
        return connectionManager != null && connectionManager.isRunning();
    }

    /**
     * 获取会话管理器
     */
    public SessionManager getSessionManager() {
        return sessionManager;
    }

    /**
     * 获取订阅管理器
     */
    public SubscriptionManager getSubscriptionManager() {
        return subscriptionManager;
    }

    /**
     * 获取消息路由器
     */
    public MessageRouter getMessageRouter() {
        return messageRouter;
    }

    /**
     * 平台主动发布消息（broker 内部发布，不经过网络客户端）。
     *
     * <p>使用场景：平台把处理后的业务数据（如归一化实时值）回推给前端订阅者。</p>
     *
     * <p>与客户端 publish 走同一条路由：主题匹配在线订阅者逐条投递，
     * retained 语义一致；不做鉴权，因为调用方是平台自身业务线程而非 MQTT 客户端。</p>
     *
     * @param topic    主题（非空）
     * @param payload  消息体（非空）
     * @param qos      投递 QoS，仅支持 0 / 1，其它值按 0 处理
     * @param retained 是否保存为保留消息
     */
    public void publishInternal(String topic, byte[] payload, int qos, boolean retained) {
        if (!isRunning()) {
            throw new IllegalStateException("内置Broker未运行，无法发布消息");
        }
        MqttPublishData data = new MqttPublishData();
        data.setTopic(topic);
        data.setPayload(payload);
        data.setQos(qos > 0 ? 1 : 0);
        data.setRetained(retained);
        data.setTimestamp(System.currentTimeMillis());
        messageRouter.routePublish(INTERNAL_PUBLISHER_ID, data);
    }

    /**
     * 设置应用层消息回调，用于把内置 Broker 收到的 PUBLISH 交给 Spring 业务监听器。
     */
    public void setApplicationMessageConsumer(BiConsumer<String, String> applicationMessageConsumer) {
        this.applicationMessageConsumer = applicationMessageConsumer;
        if (messageRouter != null) {
            messageRouter.setApplicationMessageConsumer(applicationMessageConsumer);
        }
    }

    /**
     * 获取连接管理器
     */
    public MqttConnectionManager getConnectionManager() {
        return connectionManager;
    }

    /**
     * 添加JVM关闭钩子
     */
    private void addShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("接收到JVM关闭信号，正在优雅关闭MQTT Broker...");
            stop();
        }, "mqtt-broker-shutdown-hook"));
    }

    /**
     * 启动指标定时报告
     */
    private void startMetricsReporter() {
        int intervalSeconds = config.getMetricsLogIntervalSeconds();
        if (intervalSeconds <= 0) {
            log.warn("监控指标日志间隔配置无效: {}秒，使用默认值: 60秒", intervalSeconds);
            intervalSeconds = 60;
        }

        metricsScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "mqtt-metrics-reporter");
            t.setDaemon(true);
            return t;
        });
        
        // 按配置间隔打印指标
        final int metricsLogIntervalSeconds = intervalSeconds;
        metricsScheduler.scheduleAtFixedRate(() -> {
            try {
                metrics.printMetrics();
            } catch (Exception e) {
                log.error("打印监控指标失败", e);
            }
        }, metricsLogIntervalSeconds, metricsLogIntervalSeconds, TimeUnit.SECONDS);
        
        log.info("监控指标报告器已启动，间隔: {}秒", metricsLogIntervalSeconds);
    }

    /**
     * 停止指标定时报告
     */
    private void stopMetricsReporter() {
        if (metricsScheduler != null) {
            metricsScheduler.shutdown();
            try {
                if (!metricsScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    metricsScheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                metricsScheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
            metricsScheduler = null;
            log.info("监控指标报告器已停止");
        }
    }

    /**
     * 获取监控指标
     */
    public MqttMetrics getMetrics() {
        return metrics;
    }

    /**
     * 获取认证器
     */
    public MqttAuthenticator getAuthenticator() {
        return authenticator;
    }

    /**
     * 主函数 - 启动MQTT Broker
     */
    public static void main(String[] args) {
        // 解析端口参数
        int port = MqttConstants.DEFAULT_MQTT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("无效的端口号: " + args[0] + "，使用默认端口: " + port);
            }
        }

        // 创建并启动服务器
        MqttBrokerServer server = new MqttBrokerServer();
        
        try {
            server.start(port);
            
            // 阻塞主线程
            Thread.currentThread().join();
            
        } catch (InterruptedException e) {
            log.error("服务器被中断", e);
            server.stop();
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("服务器运行异常", e);
            server.stop();
        }
    }
}
