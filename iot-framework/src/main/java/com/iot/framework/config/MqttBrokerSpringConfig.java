package com.iot.framework.config;

import com.iot.framework.mqtt.MqttConfigData;
import com.iot.framework.mqtt.MqttMessageListenerRegistry;
import iot.mqtt.MqttBrokerConfig;
import iot.mqtt.MqttBrokerServer;
import iot.mqtt.security.SimpleMqttAuthenticator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Conditional;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MQTT Broker Spring配置类
 * 支持两种连接方式：
 * 1. 内置 Netty MQTT Broker
 * 2. 外部 EMQX 服务器
 * 
 * @author iot
 * @date 2026-05-18
 */
@Configuration
@Conditional(InternalBrokerEnabledCondition.class)
@ConfigurationProperties(prefix = "mqtt.broker")
public class MqttBrokerSpringConfig implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MqttBrokerSpringConfig.class);

    @Value("${mqtt.enabled:true}")
    private boolean mqttEnabled;

    @Value("${mqtt.connection-mode:internal}")
    private String connectionMode;

    @Value("${mqtt.broker.port:1883}")
    private int port;

    @Value("${mqtt.broker.web-socket-port:8083}")
    private int webSocketPort;

    @Value("${mqtt.broker.web-socket-enabled:false}")
    private boolean webSocketEnabled;

    @Value("${mqtt.broker.max-message-size:8388608}")
    private int maxMessageSize;

    @Value("${mqtt.broker.keep-alive:60}")
    private int keepAlive;

    @Value("${mqtt.broker.auth-enabled:false}")
    private boolean authEnabled;

    @Value("${mqtt.broker.session-expiry:3600}")
    private int sessionExpiry;

    @Value("${mqtt.broker.metrics-log-enabled:false}")
    private boolean metricsLogEnabled;

    @Value("${mqtt.broker.metrics-log-interval-seconds:60}")
    private int metricsLogIntervalSeconds;

    // MQTT用户列表
    private List<Map<String, Object>> users = new ArrayList<>();

    @Autowired
    private MqttMessageListenerRegistry messageListenerRegistry;

    /** 当前生效配置：启动时来自 application.yml（含 config/application-mqtt.yml 的覆盖），页面应用后更新 */
    private volatile MqttConfigData effectiveConfig;

    private MqttBrokerServer mqttBrokerServer;

    public void setUsers(List<Map<String, Object>> users) {
        this.users = users;
    }

    @Bean
    public MqttBrokerServer mqttBrokerServer() {
        // 如果init()中已创建，直接返回；否则创建新实例
        if (mqttBrokerServer == null) {
            mqttBrokerServer = new MqttBrokerServer();
        }
        mqttBrokerServer.setApplicationMessageConsumer(messageListenerRegistry::dispatchMessage);
        return mqttBrokerServer;
    }

    @Override
    public void run(ApplicationArguments args) {
        init();
    }

    /**
     * 初始化 MQTT 并启动内置 Broker。
     *
     * 放在 ApplicationRunner 里而不是 @PostConstruct：此时数据源与 JdbcTemplate 已就绪，
     * 才能读到库里页面维护的配置。
     */
    public void init() {
        try {
            MqttConnectionMode mode = MqttConnectionMode.fromValue(connectionMode);
            
            log.info("══════════════════════════════════════════════════════");
            log.info("  初始化 MQTT 配置");
            log.info("══════════════════════════════════════════════════════");
            log.info("  连接模式: {}", mode == MqttConnectionMode.INTERNAL_BROKER ? "内置Netty Broker" : "外部EMQX服务器");
            
            if (mode == MqttConnectionMode.INTERNAL_BROKER) {
                log.info("  端口: {}", port);
                log.info("  WebSocket端口: {}", webSocketPort);
                log.info("  WebSocket启用: {}", webSocketEnabled ? "是" : "否");
                log.info("  认证启用: {}", authEnabled ? "是" : "否");
                log.info("  心跳间隔: {}秒", keepAlive);
                log.info("  会话过期: {}秒", sessionExpiry);
                log.info("  监控指标日志: {}", metricsLogEnabled ? "启用" : "关闭");
                if (metricsLogEnabled) {
                    log.info("  监控指标日志间隔: {}秒", metricsLogIntervalSeconds);
                }
            } else {
                log.info("  EMQX服务器: 由EmqxMqttConfig管理");
            }
            log.info("══════════════════════════════════════════════════════");
            
            // 只在内置Broker模式下启动
            if (mode == MqttConnectionMode.INTERNAL_BROKER) {
                // 确保MqttBrokerServer实例已创建（@Bean方法可能尚未被调用）
                if (mqttBrokerServer == null) {
                    mqttBrokerServer = new MqttBrokerServer();
                }
                mqttBrokerServer.setApplicationMessageConsumer(messageListenerRegistry::dispatchMessage);
                MqttConfigData startupConfig = getEffectiveConfig();
                effectiveConfig = startupConfig;
                startInternalBroker(startupConfig);
            } else {
                log.info("使用外部EMQX服务器，内置Broker未启动");
            }
            
        } catch (Exception e) {
            log.error("MQTT初始化失败", e);
        }
    }

    /**
     * 当前生效配置：启动时来自 application.yml（外置 config/application-mqtt.yml 已由
     * spring.config.import 覆盖进来），页面“保存并应用”后这里同步更新。
     */
    public MqttConfigData getEffectiveConfig() {
        if (effectiveConfig == null) {
            synchronized (this) {
                if (effectiveConfig == null) {
                    effectiveConfig = buildYmlConfig();
                }
            }
        }
        return effectiveConfig;
    }

    private MqttConfigData buildYmlConfig() {
        MqttConfigData config = new MqttConfigData();
        config.setEnabled(mqttEnabled);
        config.setConnectionMode(connectionMode);
        config.setBrokerPort(port);
        config.setWebSocketPort(webSocketPort);
        config.setWebSocketEnabled(webSocketEnabled);
        config.setAuthEnabled(authEnabled);
        config.setKeepAlive(keepAlive);
        config.setSessionExpiry(sessionExpiry);
        config.setMaxMessageSize(maxMessageSize);
        config.setUsers(users == null ? new ArrayList<>() : new ArrayList<>(users));
        return config;
    }

    /**
     * 按给定配置启动内置 Netty MQTT Broker（异步，避免阻塞启动）。
     */
    private void startInternalBroker(MqttConfigData config) {
        try {
            MqttBrokerConfig mqttConfig = new MqttBrokerConfig();
            mqttConfig.setPort(config.getBrokerPort());
            mqttConfig.setWebSocketPort(config.getWebSocketPort());
            mqttConfig.setWebSocketEnabled(Boolean.TRUE.equals(config.getWebSocketEnabled()));
            mqttConfig.setMaxMessageSize(config.getMaxMessageSize());
            mqttConfig.setKeepAlive(config.getKeepAlive());
            mqttConfig.setSessionExpiry(config.getSessionExpiry());
            mqttConfig.setAuthEnabled(Boolean.TRUE.equals(config.getAuthEnabled()));
            mqttConfig.setMetricsLogEnabled(metricsLogEnabled);
            mqttConfig.setMetricsLogIntervalSeconds(metricsLogIntervalSeconds);

            // 在新线程中启动，避免阻塞Spring Boot启动
            Thread mqttThread = new Thread(() -> {
                try {
                    mqttBrokerServer.start(config.getBrokerPort(), mqttConfig);
                    applyUsers(config);
                } catch (Exception e) {
                    log.error("MQTT Broker启动失败", e);
                }
            }, "mqtt-broker-thread");

            // 设置为非守护线程，确保能正常关闭
            mqttThread.setDaemon(false);
            mqttThread.start();

            log.info("MQTT Broker 启动线程已创建，将在Spring Boot关闭时自动停止");
        } catch (Exception e) {
            log.error("MQTT Broker初始化失败", e);
        }
    }

    /**
     * 把配置里的用户装载到认证器。
     */
    private void applyUsers(MqttConfigData config) {
        if (!Boolean.TRUE.equals(config.getAuthEnabled())) {
            return;
        }
        SimpleMqttAuthenticator authenticator = (SimpleMqttAuthenticator) mqttBrokerServer.getAuthenticator();
        if (authenticator == null) {
            log.error("MQTT 认证器未初始化，无法装载用户");
            return;
        }
        List<Map<String, Object>> userList = config.getUsers();
        if (userList == null || userList.isEmpty()) {
            log.error("认证已启用但未配置任何用户，当前没有任何可用账号，所有客户端连接都会被拒绝");
            return;
        }
        int loadedCount = 0;
        for (Map<String, Object> userConfig : userList) {
            try {
                Object usernameObj = userConfig.get("username");
                Object passwordObj = userConfig.get("password");
                if (usernameObj == null || passwordObj == null) {
                    log.warn("MQTT用户配置不完整，跳过: {}", userConfig);
                    continue;
                }
                String username = String.valueOf(usernameObj);
                String password = String.valueOf(passwordObj);
                authenticator.addCredential(username, password);
                loadedCount++;

                String[] topics = resolveTopicPermissions(userConfig.get("topics"));
                if (topics.length > 0) {
                    authenticator.setClientTopicPermissions(username, topics);
                    log.info("  - MQTT用户 {} 主题权限: {}", username, String.join(", ", topics));
                }
            } catch (Exception e) {
                log.warn("加载MQTT用户配置失败: {}, 错误: {}", userConfig, e.getMessage());
            }
        }
        log.info("已加载 {} 个MQTT用户", loadedCount);
    }

    /**
     * 只停止内置 Broker（页面关掉 MQTT 或切到 EMQX 时用）。
     */
    public synchronized Map<String, Object> stopBroker() {
        if (mqttBrokerServer != null) {
            mqttBrokerServer.stop();
        }
        return getStatus();
    }

    /**
     * 保存后应用：停掉旧 Broker，按新配置重启。
     *
     * 会短暂断开所有已连接客户端（采集端与页面都会自动重连），
     * 主要影响端口、WebSocket 开关、认证开关这类只能重启生效的项。
     *
     * @return 重启后的运行状态
     */
    public synchronized Map<String, Object> restartBroker(MqttConfigData config) {
        if (mqttBrokerServer == null) {
            mqttBrokerServer = new MqttBrokerServer();
        }
        mqttBrokerServer.setApplicationMessageConsumer(messageListenerRegistry::dispatchMessage);
        mqttBrokerServer.stop();
        effectiveConfig = config;
        startInternalBroker(config);

        // 等端口真正绑定再返回，否则接口拿到的是重启前的旧状态
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline && !isBrokerRunning()) {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return getStatus();
    }

    /**
     * 运行状态：给配置页面顶部的状态条用。
     */
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("connectionMode", connectionMode);

        boolean tcpRunning = isBrokerRunning();
        status.put("tcpRunning", tcpRunning);
        status.put("tcpPort", tcpRunning ? mqttBrokerServer.getConnectionManager().getPort() : null);

        boolean webSocketRunning = tcpRunning && mqttBrokerServer.getConnectionManager().isWebSocketRunning();
        status.put("webSocketRunning", webSocketRunning);
        status.put("webSocketPort", webSocketRunning
                ? mqttBrokerServer.getConnectionManager().getWebSocketPort() : null);

        int onlineClients = 0;
        if (mqttBrokerServer != null && mqttBrokerServer.getSessionManager() != null) {
            onlineClients = mqttBrokerServer.getSessionManager().getSessionCount();
        }
        status.put("onlineClients", onlineClients);
        return status;
    }

    private boolean isBrokerRunning() {
        return mqttBrokerServer != null
                && mqttBrokerServer.getConnectionManager() != null
                && mqttBrokerServer.getConnectionManager().isRunning();
    }

    private String[] resolveTopicPermissions(Object rawTopics) {
        if (rawTopics == null) {
            return new String[0];
        }

        Collection<?> topicValues;
        if (rawTopics instanceof Collection) {
            topicValues = (Collection<?>) rawTopics;
        } else if (rawTopics instanceof Map) {
            topicValues = ((Map<?, ?>) rawTopics).values();
        } else {
            topicValues = java.util.Collections.singletonList(rawTopics);
        }

        return topicValues.stream()
                .filter(t -> t != null)
                .map(String::valueOf)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
    }

    @PreDestroy
    public void destroy() {
        if (mqttBrokerServer != null) {
            try {
                log.info("╔══════════════════════════════════════════════════════════╗");
                log.info("║          Spring Boot 正在关闭，准备停止 MQTT Broker     ║");
                log.info("╚══════════════════════════════════════════════════════════╝");
                
                mqttBrokerServer.stop();
                
                log.info("╔══════════════════════════════════════════════════════════╗");
                log.info("║          ✓ MQTT Broker 已成功关闭                       ║");
                log.info("╚══════════════════════════════════════════════════════════╝");
            } catch (Exception e) {
                log.error("╔══════════════════════════════════════════════════════════╗");
                log.error("║          ✗ MQTT Broker 关闭失败                         ║");
                log.error("╚══════════════════════════════════════════════════════════╝");
                log.error("错误信息: {}", e.getMessage(), e);
            }
        } else {
            log.warn("MQTT Broker 实例为空，无需关闭");
        }
    }
}
