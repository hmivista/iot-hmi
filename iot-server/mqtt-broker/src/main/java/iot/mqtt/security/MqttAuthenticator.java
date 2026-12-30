package iot.mqtt.security;

import io.netty.handler.codec.mqtt.MqttConnectMessage;

/**
 * MQTT认证接口
 * 支持多种认证方式的扩展
 * 
 * @author iot
 * @date 2026-05-18
 */
public interface MqttAuthenticator {

    /**
     * 验证客户端连接
     * 
     * @param connectMessage CONNECT消息
     * @param clientId 客户端ID
     * @param username 用户名
     * @param password 密码
     * @return true=认证通过, false=认证失败
     */
    boolean authenticate(MqttConnectMessage connectMessage, String clientId, String username, String password);

    /**
     * 验证发布权限
     * 
     * @param clientId 客户端ID
     * @param topic 主题
     * @return true=允许发布, false=拒绝发布
     */
    boolean authorizePublish(String clientId, String topic);

    /**
     * 验证订阅权限
     * 
     * @param clientId 客户端ID
     * @param topicFilter 主题过滤器
     * @return true=允许订阅, false=拒绝订阅
     */
    boolean authorizeSubscribe(String clientId, String topicFilter);

    /**
     * 初始化认证器
     */
    void init();

    /**
     * 销毁认证器，释放资源
     */
    void destroy();
}
