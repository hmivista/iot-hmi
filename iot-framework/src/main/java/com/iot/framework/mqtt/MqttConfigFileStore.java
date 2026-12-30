package com.iot.framework.mqtt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MQTT 配置的外置文件读写（./config/application-mqtt.yml）。
 *
 * 和 S7 采集器配置页一样：页面改的值落到平台目录下的 yml，不动 jar 内的文件。
 * 启动时由 application-*.yml 里的 spring.config.import 加载，优先级高于 jar 内的 mqtt 配置。
 *
 * 只写需要覆盖的项，其余配置继续沿用 jar 内默认值。
 *
 * 注意：密码明文落盘（和 application.yml 里写明文是一个性质），目录权限请自行控制。
 *
 * @author iot
 */
@Component
public class MqttConfigFileStore {

    private static final Logger log = LoggerFactory.getLogger(MqttConfigFileStore.class);

    @Autowired
    private Environment environment;

    /**
     * 外置文件用 {@code config/application-{profile}.yml}：
     * Spring Boot 默认就会加载这个位置，且优先级高于 jar 内同名文件，
     * 只写 mqtt 段即可，其余配置仍沿用 jar 内的 application-{profile}.yml。
     */
    public Path getConfigFile() {
        String profile = "prod";
        String[] active = environment.getActiveProfiles();
        if (active != null && active.length > 0 && !active[0].trim().isEmpty()) {
            profile = active[0].trim();
        }
        return Paths.get(System.getProperty("user.dir"), "config", "application-" + profile + ".yml");
    }

    /**
     * 读取外置配置；文件不存在或解析失败返回 null（调用方回退到内存配置）。
     */
    @SuppressWarnings("unchecked")
    public MqttConfigData load() {
        if (!Files.exists(getConfigFile())) {
            return null;
        }
        try (InputStream in = Files.newInputStream(getConfigFile())) {
            Map<String, Object> root = new Yaml().load(in);
            if (root == null) {
                return null;
            }
            Object mqttNode = root.get("mqtt");
            if (!(mqttNode instanceof Map)) {
                return null;
            }
            Map<String, Object> mqtt = (Map<String, Object>) mqttNode;
            MqttConfigData data = new MqttConfigData();
            data.setEnabled(asBool(mqtt.get("enabled"), true));
            data.setConnectionMode(asString(mqtt.get("connection-mode"), "internal"));

            Map<String, Object> broker = asMap(mqtt.get("broker"));
            if (broker != null) {
                data.setBrokerPort(asInt(broker.get("port"), 18883));
                data.setWebSocketPort(asInt(broker.get("web-socket-port"), 8083));
                data.setWebSocketEnabled(asBool(broker.get("web-socket-enabled"), true));
                data.setAuthEnabled(asBool(broker.get("auth-enabled"), true));
                data.setKeepAlive(asInt(broker.get("keep-alive"), 60));
                data.setSessionExpiry(asInt(broker.get("session-expiry"), 3600));
                data.setMaxMessageSize(asInt(broker.get("max-message-size"), 8388608));
                data.setUsers(asUsers(broker.get("users")));
            }

            Map<String, Object> emqx = asMap(mqtt.get("emqx"));
            if (emqx != null) {
                data.setEmqxUrl(asString(emqx.get("broker-url"), null));
                data.setEmqxClientId(asString(emqx.get("client-id"), null));
                data.setEmqxUsername(asString(emqx.get("username"), null));
                data.setEmqxPassword(asString(emqx.get("password"), null));
            }
            return data;
        } catch (Exception e) {
            log.warn("读取 {} 失败: {}", getConfigFile(), e.getMessage());
            return null;
        }
    }

    /**
     * 覆盖写外置配置（先写 .tmp 再原子替换，避免写一半把文件写坏）。
     */
    public Path save(MqttConfigData data) throws IOException {
        Files.createDirectories(getConfigFile().getParent());
        Path temp = getConfigFile().resolveSibling(getConfigFile().getFileName().toString() + ".tmp");
        Files.write(temp, build(data).getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(temp, getConfigFile(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, getConfigFile(), StandardCopyOption.REPLACE_EXISTING);
        }
        log.info("MQTT 配置已写入 {}", getConfigFile().toAbsolutePath());
        return getConfigFile().toAbsolutePath();
    }

    /**
     * 原始 YAML 文本，页面“查看文件”用。
     */
    public String readRaw() {
        if (!Files.exists(getConfigFile())) {
            return null;
        }
        try {
            return new String(Files.readAllBytes(getConfigFile()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private String build(MqttConfigData data) {
        StringBuilder sb = new StringBuilder(1024);
        sb.append("# 由平台 MQTT 配置页生成（页面地址 http://<平台IP>:9201/）。\n");
        sb.append("# 启动时由 application-*.yml 的 spring.config.import 读取，优先级高于 jar 内的 mqtt 配置。\n");
        sb.append("# 手改这个文件后要重启平台才生效；在页面上点“保存并应用”会同时刷新文件与运行中的 Broker。\n");
        sb.append('\n');
        sb.append("mqtt:\n");
        sb.append("  enabled: ").append(Boolean.TRUE.equals(data.getEnabled())).append('\n');
        sb.append("  connection-mode: ").append(quote(data.getConnectionMode())).append('\n');
        sb.append('\n');
        sb.append("  broker:\n");
        sb.append("    port: ").append(data.getBrokerPort()).append('\n');
        sb.append("    web-socket-port: ").append(data.getWebSocketPort()).append('\n');
        sb.append("    web-socket-enabled: ").append(Boolean.TRUE.equals(data.getWebSocketEnabled())).append('\n');
        sb.append("    auth-enabled: ").append(Boolean.TRUE.equals(data.getAuthEnabled())).append('\n');
        sb.append("    keep-alive: ").append(data.getKeepAlive()).append('\n');
        sb.append("    session-expiry: ").append(data.getSessionExpiry()).append('\n');
        sb.append("    max-message-size: ").append(data.getMaxMessageSize()).append('\n');
        sb.append("    users:\n");
        List<Map<String, Object>> users = data.getUsers() == null ? new ArrayList<>() : data.getUsers();
        if (users.isEmpty()) {
            sb.append("      []\n");
        }
        for (Map<String, Object> user : users) {
            sb.append("      - username: ").append(quote(asString(user.get("username"), ""))).append('\n');
            sb.append("        password: ").append(quote(asString(user.get("password"), ""))).append('\n');
            List<String> topics = asStringList(user.get("topics"));
            if (topics.isEmpty()) {
                sb.append("        topics: []\n");
            } else {
                sb.append("        topics:\n");
                for (String topic : topics) {
                    sb.append("          - ").append(quote(topic)).append('\n');
                }
            }
        }
        sb.append('\n');
        sb.append("  emqx:\n");
        sb.append("    broker-url: ").append(quote(data.getEmqxUrl())).append('\n');
        sb.append("    client-id: ").append(quote(data.getEmqxClientId())).append('\n');
        sb.append("    username: ").append(quote(data.getEmqxUsername())).append('\n');
        sb.append("    password: ").append(quote(data.getEmqxPassword())).append('\n');
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : null;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asUsers(Object value) {
        List<Map<String, Object>> users = new ArrayList<>();
        if (!(value instanceof Collection)) {
            return users;
        }
        for (Object item : (Collection<?>) value) {
            if (item instanceof Map) {
                Map<String, Object> user = new LinkedHashMap<>((Map<String, Object>) item);
                user.put("topics", asStringList(user.get("topics")));
                users.add(user);
            }
        }
        return users;
    }

    private List<String> asStringList(Object value) {
        List<String> list = new ArrayList<>();
        if (value == null) {
            return list;
        }
        if (value instanceof Map) {
            // Spring 绑定 yml 里的列表时，嵌套在 Map 中的 List 可能变成 {"0": "...", "1": "..."}
            for (Object item : ((Map<?, ?>) value).values()) {
                if (item != null && !String.valueOf(item).trim().isEmpty()) {
                    list.add(String.valueOf(item).trim());
                }
            }
            return list;
        }
        if (value instanceof Collection) {
            for (Object item : (Collection<?>) value) {
                if (item != null && !String.valueOf(item).trim().isEmpty()) {
                    list.add(String.valueOf(item).trim());
                }
            }
            return list;
        }
        for (String item : String.valueOf(value).split(",")) {
            if (!item.trim().isEmpty()) {
                list.add(item.trim());
            }
        }
        return list;
    }

    private Boolean asBool(Object value, boolean defaultValue) {
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value != null) {
            return "true".equalsIgnoreCase(String.valueOf(value)) || "1".equals(String.valueOf(value));
        }
        return defaultValue;
    }

    private Integer asInt(Object value, int defaultValue) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(String.valueOf(value).trim());
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private String asString(Object value, String defaultValue) {
        return value == null ? defaultValue : String.valueOf(value);
    }

    /**
     * YAML 单引号字符串：内部单引号写成两个，避免密码里的特殊字符把文件写坏。
     */
    private String quote(String value) {
        if (value == null || value.isEmpty()) {
            return "''";
        }
        return "'" + value.replace("'", "''") + "'";
    }
}
