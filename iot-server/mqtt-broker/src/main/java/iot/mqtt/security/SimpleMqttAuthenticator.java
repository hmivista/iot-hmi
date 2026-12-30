package iot.mqtt.security;

import io.netty.handler.codec.mqtt.MqttConnectMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 简单认证器实现
 * 基于内存用户名密码配置
 * 
 * 生产环境建议使用数据库、LDAP或OAuth2等认证方式
 * 
 * @author iot
 * @date 2026-05-18
 */
public class SimpleMqttAuthenticator implements MqttAuthenticator {

    private static final Logger log = LoggerFactory.getLogger(SimpleMqttAuthenticator.class);

    /**
     * 存储用户名和密码的映射
     */
    private final Map<String, String> credentials = new ConcurrentHashMap<>();

    /**
     * 存储客户端ID和允许的主题前缀
     */
    private final Map<String, String[]> clientTopicPermissions = new ConcurrentHashMap<>();

    /**
     * 是否启用认证
     */
    private boolean authEnabled = false;

    public SimpleMqttAuthenticator() {
    }

    public SimpleMqttAuthenticator(boolean authEnabled) {
        this.authEnabled = authEnabled;
    }

    @Override
    public void init() {
        log.info("初始化简单认证器, authEnabled={}", authEnabled);

        // 此处不内置任何默认账号。
        // 账号统一由 MqttBrokerSpringConfig 从 mqtt.broker.users 加载
        // （在 MqttBrokerServer.start() 返回后调用 addCredential 写入）。
        // 硬编码默认账号等同于写死的后门：配置漏写时会静默生效，
        // 且会覆盖同名的配置项，生产环境必须禁止。
    }

    @Override
    public boolean authenticate(MqttConnectMessage connectMessage, String clientId, String username, String password) {
        if (!authEnabled) {
            log.debug("认证未启用，允许所有连接: clientId={}", clientId);
            return true;
        }

        if (username == null || username.isEmpty()) {
            log.warn("认证失败: 用户名为空, clientId={}", clientId);
            return false;
        }

        String storedPassword = credentials.get(username);
        if (storedPassword == null) {
            log.warn("认证失败: 用户不存在, clientId={}, username={}", clientId, username);
            return false;
        }

        if (password == null) {
            log.warn("认证失败: 密码为空, clientId={}, username={}", clientId, username);
            return false;
        }

        boolean match = storedPassword.equals(password);
        if (!match) {
            log.warn("认证失败: 密码错误, clientId={}, username={}", clientId, username);
        } else {
            log.info("认证成功: clientId={}, username={}", clientId, username);
        }
        
        return match;
    }

    @Override
    public boolean authorizePublish(String clientId, String topic) {
        if (!authEnabled) {
            return true;
        }

        // TODO: 实现主题权限检查
        // 示例: 检查客户端是否允许发布到该主题
        String[] allowedPrefixes = clientTopicPermissions.get(clientId);
        if (allowedPrefixes == null || allowedPrefixes.length == 0) {
            // 没有配置权限，默认允许
            return true;
        }

        for (String prefix : allowedPrefixes) {
            if (topic.startsWith(prefix)) {
                return true;
            }
        }

        log.warn("发布授权失败: clientId={}, topic={}", clientId, topic);
        return false;
    }

    @Override
    public boolean authorizeSubscribe(String clientId, String topicFilter) {
        if (!authEnabled) {
            return true;
        }

        // TODO: 实现主题订阅权限检查
        return true;
    }

    @Override
    public void destroy() {
        log.info("销毁简单认证器");
        credentials.clear();
        clientTopicPermissions.clear();
    }

    /**
     * 添加用户凭证
     * 
     * @param username 用户名
     * @param password 密码
     */
    public void addCredential(String username, String password) {
        credentials.put(username, password);
    }

    /**
     * 移除用户凭证
     * 
     * @param username 用户名
     */
    public void removeCredential(String username) {
        credentials.remove(username);
    }

    /**
     * 设置客户端主题权限
     * 
     * @param clientId 客户端ID
     * @param allowedPrefixes 允许的主题前缀列表
     */
    public void setClientTopicPermissions(String clientId, String[] allowedPrefixes) {
        clientTopicPermissions.put(clientId, allowedPrefixes);
    }

    /**
     * 设置是否启用认证
     * 
     * @param authEnabled true=启用认证
     */
    public void setAuthEnabled(boolean authEnabled) {
        this.authEnabled = authEnabled;
    }

    /**
     * 获取是否启用认证
     * 
     * @return true=启用认证
     */
    public boolean isAuthEnabled() {
        return authEnabled;
    }

    /**
     * 获取已配置的用户数量
     * 
     * @return 用户数量
     */
    public int getUserCount() {
        return credentials.size();
    }
}
