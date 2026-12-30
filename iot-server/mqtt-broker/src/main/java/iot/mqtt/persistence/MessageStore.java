package iot.mqtt.persistence;

import iot.mqtt.model.MqttPublishData;

import java.util.List;

/**
 * 消息持久化接口
 * 
 * @author iot
 * @date 2026-05-18
 */
public interface MessageStore {

    /**
     * 保存消息
     * 
     * @param message 消息
     */
    void save(MqttPublishData message);

    /**
     * 获取消息
     * 
     * @param topic 主题
     * @return 消息列表
     */
    List<MqttPublishData> getByTopic(String topic);

    /**
     * 获取保留消息
     * 
     * @param topic 主题
     * @return 保留消息
     */
    MqttPublishData getRetainedMessage(String topic);

    /**
     * 保存保留消息
     * 
     * @param message 消息
     */
    void saveRetainedMessage(MqttPublishData message);

    /**
     * 删除保留消息
     * 
     * @param topic 主题
     */
    void removeRetainedMessage(String topic);

    /**
     * 删除消息
     * 
     * @param messageId 消息ID
     */
    void remove(String messageId);

    /**
     * 清空所有消息
     */
    void clear();
}
