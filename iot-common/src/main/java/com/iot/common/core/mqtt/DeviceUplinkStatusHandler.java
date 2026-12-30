package com.iot.common.core.mqtt;

/**
 * 设备在线状态上行消息处理接口。
 *
 * <p>接口放在公共模块，MQTT 接入层只负责路由，设备业务模块负责状态校验和持久化。</p>
 */
public interface DeviceUplinkStatusHandler
{
    /**
     * 处理一条设备状态消息。
     *
     * @param deviceNo MQTT Topic 中的设备编号
     * @param payload 原始 JSON 报文
     * @param receivedAt 平台接收时间（毫秒时间戳）
     */
    void handle(String deviceNo, String payload, long receivedAt);
}
