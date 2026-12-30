package iot.mqtt.constant;

/**
 * MQTT协议常量定义
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttConstants {

    /**
     * 默认MQTT端口
     */
    public static final int DEFAULT_MQTT_PORT = 1883;

    /**
     * 默认WebSocket端口
     */
    public static final int DEFAULT_WEBSOCKET_PORT = 8083;

    /**
     * MQTT over WebSocket 的握手路径。
     *
     * 浏览器侧（mqtt.js）连接形如 ws://host:port/mqtt，路径必须与 Nginx 反代的
     * location 完全一致，WebSocketServerProtocolHandler 按前缀严格匹配。
     */
    public static final String DEFAULT_WEBSOCKET_PATH = "/mqtt";

    /**
     * 允许的 WebSocket 子协议。
     *
     * mqtt.js 默认用 "mqtt"，旧客户端可能用 "mqttv3.1" / "mqttv3.1.1"，
     * 三者都放行，避免浏览器握手被 400 拒绝。
     */
    public static final String WEBSOCKET_SUBPROTOCOLS = "mqtt,mqttv3.1,mqttv3.1.1";

    /**
     * 默认最大消息大小 (8MB)
     */
    public static final int DEFAULT_MAX_MESSAGE_SIZE = 8 * 1024 * 1024;

    /**
     * 默认心跳间隔（秒）
     */
    public static final int DEFAULT_KEEP_ALIVE = 60;

    /**
     * 默认会话过期时间（秒）
     */
    public static final int DEFAULT_SESSION_EXPIRY = 3600;

    /**
     * MQTT协议版本
     */
    public static final String MQTT_VERSION_3_1_1 = "3.1.1";
    public static final String MQTT_VERSION_5_0 = "5.0";

    /**
     * QoS级别
     */
    public static final int QOS_AT_MOST_ONCE = 0;    // 最多一次
    public static final int QOS_AT_LEAST_ONCE = 1;   // 至少一次
    public static final int QOS_EXACTLY_ONCE = 2;    // 恰好一次

    /**
     * 返回码
     */
    public static final int RETURN_CODE_ACCEPTED = 0;
    public static final int RETURN_CODE_REFUSED_UNACCEPTABLE_VERSION = 1;
    public static final int RETURN_CODE_REFUSED_IDENTIFIER_REJECTED = 2;
    public static final int RETURN_CODE_REFUSED_SERVER_UNAVAILABLE = 3;
    public static final int RETURN_CODE_REFUSED_BAD_USERNAME_PASSWORD = 4;
    public static final int RETURN_CODE_REFUSED_NOT_AUTHORIZED = 5;

    /**
     * 消息类型
     */
    public static final byte MESSAGE_TYPE_CONNECT = 1;
    public static final byte MESSAGE_TYPE_CONNACK = 2;
    public static final byte MESSAGE_TYPE_PUBLISH = 3;
    public static final byte MESSAGE_TYPE_PUBACK = 4;
    public static final byte MESSAGE_TYPE_PUBREC = 5;
    public static final byte MESSAGE_TYPE_PUBREL = 6;
    public static final byte MESSAGE_TYPE_PUBCOMP = 7;
    public static final byte MESSAGE_TYPE_SUBSCRIBE = 8;
    public static final byte MESSAGE_TYPE_SUBACK = 9;
    public static final byte MESSAGE_TYPE_UNSUBSCRIBE = 10;
    public static final byte MESSAGE_TYPE_UNSUBACK = 11;
    public static final byte MESSAGE_TYPE_PINGREQ = 12;
    public static final byte MESSAGE_TYPE_PINGRESP = 13;
    public static final byte MESSAGE_TYPE_DISCONNECT = 14;

    /**
     * 通配符
     */
    public static final char SINGLE_LEVEL_WILDCARD = '+';
    public static final char MULTI_LEVEL_WILDCARD = '#';
    public static final String TOPIC_SEPARATOR = "/";
}
