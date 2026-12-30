package com.iot.framework.mqtt;

import com.alibaba.fastjson2.JSON;
import com.iot.framework.config.MqttBrokerSpringConfig;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * MQTT 配置页的独立 HTTP 服务。
 *
 * 和 S7 采集器（9200 端口）一样，页面挂在自己的端口上，不走平台端口、不经过平台登录和菜单：
 * 浏览器直接打开 http://平台IP:9201/ 就是配置页。
 *
 * 端口由 mqtt.config-page.port 配置，默认 9201。
 *
 * @author iot
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class MqttConfigPageServer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MqttConfigPageServer.class);

    private static final String PAGE_RESOURCE = "/mqtt-config-page/index.html";

    @Value("${mqtt.config-page.port:9201}")
    private int port;

    @Value("${mqtt.config-page.enabled:true}")
    private boolean enabled;

    @Autowired
    private MqttConfigFileStore mqttConfigFileStore;

    /** 连接模式为 emqx 或 MQTT 关闭时该 Bean 不存在 */
    @Autowired(required = false)
    private MqttBrokerSpringConfig mqttBrokerSpringConfig;

    private HttpServer httpServer;
    private ExecutorService executor;
    private byte[] pageBytes;

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            log.info("MQTT 配置页未启用（mqtt.config-page.enabled=false）");
            return;
        }
        start();
    }

    private void start() {
        try {
            pageBytes = loadPage();
            httpServer = HttpServer.create(new InetSocketAddress(port), 0);
            httpServer.createContext("/", this::handle);
            executor = Executors.newFixedThreadPool(4, new ThreadFactory() {
                private final AtomicInteger index = new AtomicInteger(1);

                @Override
                public Thread newThread(Runnable runnable) {
                    Thread thread = new Thread(runnable, "mqtt-config-page-" + index.getAndIncrement());
                    thread.setDaemon(true);
                    return thread;
                }
            });
            httpServer.setExecutor(executor);
            httpServer.start();
            log.info("MQTT 配置页已启动: http://0.0.0.0:{}/", port);
        } catch (Exception e) {
            log.error("MQTT 配置页启动失败（端口 {} 可能被占用）: {}", port, e.getMessage());
            stopServer();
        }
    }

    private byte[] loadPage() throws IOException {
        try (InputStream in = MqttConfigPageServer.class.getResourceAsStream(PAGE_RESOURCE)) {
            if (in == null) {
                throw new IOException("找不到页面资源 " + PAGE_RESOURCE);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        try {
            if (path.startsWith("/api/config")) {
                handleApi(exchange, path);
            } else if ("/".equals(path) || "/index.html".equals(path)) {
                send(exchange, 200, "text/html; charset=UTF-8", pageBytes);
            } else {
                send(exchange, 404, "text/plain; charset=UTF-8",
                        "Not Found".getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            log.error("MQTT 配置页请求处理失败: {} {}", exchange.getRequestMethod(), path, e);
            try {
                writeJson(exchange, 500, error("服务异常: " + e.getMessage()));
            } catch (IOException ignored) {
                // 连接可能已关闭
            }
        } finally {
            exchange.close();
        }
    }

    private void handleApi(HttpExchange exchange, String path) throws IOException {
        String method = exchange.getRequestMethod();

        if ("/api/config".equals(path) && "GET".equals(method)) {
            MqttConfigData config = mqttConfigFileStore.load();
            if (config == null) {
                config = mqttBrokerSpringConfig != null
                        ? mqttBrokerSpringConfig.getEffectiveConfig()
                        : new MqttConfigData();
                // 第一次打开页面时把当前生效值生成成外置文件，之后就以文件为准
                try {
                    mqttConfigFileStore.save(config);
                } catch (IOException e) {
                    log.warn("生成 {} 失败: {}", mqttConfigFileStore.getConfigFile(), e.getMessage());
                }
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("config", config);
            data.put("runtime", runtimeStatus());
            data.put("configFilePath", mqttConfigFileStore.getConfigFile().toAbsolutePath().toString());
            writeJson(exchange, 200, success(data));
            return;
        }

        if ("/api/config/raw".equals(path) && "GET".equals(method)) {
            String raw = mqttConfigFileStore.readRaw();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("path", mqttConfigFileStore.getConfigFile().toAbsolutePath().toString());
            data.put("content", raw == null ? "" : raw);
            writeJson(exchange, 200, success(data));
            return;
        }

        if ("/api/config/status".equals(path) && "GET".equals(method)) {
            writeJson(exchange, 200, success(runtimeStatus()));
            return;
        }

        if ("/api/config".equals(path) && "PUT".equals(method)) {
            MqttConfigData config = readConfig(exchange);
            String message = validate(config);
            if (message != null) {
                writeJson(exchange, 200, error(message));
                return;
            }
            mqttConfigFileStore.save(config);
            writeJson(exchange, 200, success(null, "配置已保存到 config/application-mqtt.yml"));
            return;
        }

        if ("/api/config/apply".equals(path) && "POST".equals(method)) {
            MqttConfigData config = readConfig(exchange);
            String message = validate(config);
            if (message != null) {
                writeJson(exchange, 200, error(message));
                return;
            }
            mqttConfigFileStore.save(config);

            if (mqttBrokerSpringConfig == null) {
                writeJson(exchange, 200, success(null, "配置已保存，需重启平台后生效"));
                return;
            }
            if (!Boolean.TRUE.equals(config.getEnabled()) || !"internal".equals(config.getConnectionMode())) {
                Map<String, Object> status = mqttBrokerSpringConfig.stopBroker();
                writeJson(exchange, 200, success(status,
                        "配置已保存，内置 Broker 已停止；开关与连接模式需要重启平台才生效"));
                return;
            }
            Map<String, Object> status = mqttBrokerSpringConfig.restartBroker(config);
            if (Boolean.TRUE.equals(status.get("tcpRunning"))) {
                writeJson(exchange, 200, success(status, "已应用，Broker 已按新配置重启"));
            } else {
                writeJson(exchange, 200, error("配置已保存，但 Broker 未能启动，请查看后台日志（可能是端口被占用）"));
            }
            return;
        }

        writeJson(exchange, 404, error("接口不存在: " + method + " " + path));
    }

    private Map<String, Object> runtimeStatus() {
        if (mqttBrokerSpringConfig == null) {
            Map<String, Object> none = new LinkedHashMap<>();
            none.put("connectionMode", "emqx");
            none.put("tcpRunning", false);
            none.put("webSocketRunning", false);
            none.put("onlineClients", 0);
            return none;
        }
        return mqttBrokerSpringConfig.getStatus();
    }

    private MqttConfigData readConfig(HttpExchange exchange) throws IOException {
        String body = new String(readAll(exchange.getRequestBody()), StandardCharsets.UTF_8);
        MqttConfigData config = JSON.parseObject(body, MqttConfigData.class);
        if (config == null) {
            throw new IOException("请求内容为空");
        }
        return config;
    }

    private String validate(MqttConfigData config) {
        if (config.getBrokerPort() == null || config.getBrokerPort() < 1 || config.getBrokerPort() > 65535) {
            return "MQTT 端口必须在 1-65535 之间";
        }
        if (Boolean.TRUE.equals(config.getWebSocketEnabled())) {
            if (config.getWebSocketPort() == null || config.getWebSocketPort() < 1
                    || config.getWebSocketPort() > 65535) {
                return "WebSocket 端口必须在 1-65535 之间";
            }
            if (config.getWebSocketPort().equals(config.getBrokerPort())) {
                return "WebSocket 端口不能与 MQTT 端口相同";
            }
        }
        if (config.getKeepAlive() == null || config.getKeepAlive() < 5) {
            return "心跳间隔不能小于 5 秒";
        }
        if (config.getSessionExpiry() == null || config.getSessionExpiry() < 0) {
            return "会话过期时间不能为负数";
        }
        if (config.getMaxMessageSize() == null || config.getMaxMessageSize() < 1024) {
            return "最大报文不能小于 1024 字节";
        }
        String mode = config.getConnectionMode();
        if (mode != null && !"internal".equals(mode) && !"emqx".equals(mode)) {
            return "连接模式只能是 internal 或 emqx";
        }
        if (Boolean.TRUE.equals(config.getAuthEnabled())
                && (config.getUsers() == null || config.getUsers().isEmpty())) {
            return "启用认证时至少要配置一个用户";
        }
        if (config.getUsers() != null) {
            for (Map<String, Object> user : config.getUsers()) {
                Object username = user.get("username");
                Object password = user.get("password");
                if (username == null || String.valueOf(username).trim().isEmpty()) {
                    return "存在用户名为空的账号";
                }
                if (password == null || String.valueOf(password).trim().isEmpty()) {
                    return "用户 " + username + " 缺少密码";
                }
            }
        }
        return null;
    }

    private Map<String, Object> success(Object data) {
        return success(data, "操作成功");
    }

    private Map<String, Object> success(Object data, String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("msg", message);
        result.put("data", data);
        return result;
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 500);
        result.put("msg", message);
        return result;
    }

    private void writeJson(HttpExchange exchange, int status, Object body) throws IOException {
        send(exchange, status, "application/json; charset=UTF-8",
                JSON.toJSONString(body).getBytes(StandardCharsets.UTF_8));
    }

    private void send(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private byte[] readAll(InputStream inputStream) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    @PreDestroy
    public void stopServer() {
        if (httpServer != null) {
            httpServer.stop(0);
            httpServer = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }
}
