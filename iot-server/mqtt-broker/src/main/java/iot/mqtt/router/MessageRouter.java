package iot.mqtt.router;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.handler.codec.mqtt.*;
import iot.mqtt.model.MqttPublishData;
import iot.mqtt.model.MqttSession;
import iot.mqtt.model.MqttSubscription;
import com.iot.parser.DataParserManager;
import iot.mqtt.persistence.MessageStore;
import iot.mqtt.persistence.InMemoryMessageStore;
import iot.mqtt.session.SessionManager;
import iot.mqtt.subscription.SubscriptionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * 消息路由器
 * 负责消息的路由和分发
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MessageRouter {

    private static final Logger log = LoggerFactory.getLogger(MessageRouter.class);

    private final SessionManager sessionManager;
    private final SubscriptionManager subscriptionManager;
    private final MessageStore messageStore;
    private final DataParserManager dataParserManager;
    private BiConsumer<String, String> applicationMessageConsumer;

    public MessageRouter(SessionManager sessionManager, SubscriptionManager subscriptionManager) {
        this.sessionManager = sessionManager;
        this.subscriptionManager = subscriptionManager;
        this.messageStore = new InMemoryMessageStore();
        this.dataParserManager = new DataParserManager();
    }

    /**
     * 路由发布消息
     * 
     * @param clientId 发布者客户端ID
     * @param message MQTT消息
     */
    public void routePublish(String clientId, MqttPublishData message) {
        if (!message.isValid()) {
            log.warn("无效消息，跳过路由");
            return;
        }

        log.trace("路由消息: clientId={}, topic={}, qos={}", clientId, message.getTopic(), message.getQos());

        dispatchApplicationMessage(message);

        // 解析消息数据
        Object parsedData = parseMessageData(message);
        
        // 处理保留消息
        if (message.isRetained()) {
            if (message.getPayload() == null || message.getPayload().length == 0) {
                // 空 payload 表示删除保留消息
                messageStore.removeRetainedMessage(message.getTopic());
            } else {
                // 保存保留消息
                messageStore.saveRetainedMessage(message);
            }
        }

        // 获取所有订阅了该主题的客户端
        List<String> subscribers = subscriptionManager.getSubscribers(message.getTopic());

        // 分发消息给订阅者
        for (String subscriberId : subscribers) {
            // 不发送给发布者自己（除非设置了特殊标志）
            if (subscriberId.equals(clientId)) {
                continue;
            }

            deliverMessage(subscriberId, message);
        }

        log.trace("消息已路由: topic={}, 订阅者数量={}", message.getTopic(), subscribers.size());
    }

    /**
     * 投递消息给指定客户端
     * 
     * @param clientId 客户端ID
     * @param message 消息
     */
    private void deliverMessage(String clientId, MqttPublishData message) {
        MqttSession session = sessionManager.getSession(clientId);
        if (session == null || !session.getChannel().isActive()) {
            log.warn("客户端不在线，无法投递消息: clientId={}", clientId);
            return;
        }

        Channel channel = session.getChannel();

        // 根据QoS级别处理消息投递
        switch (message.getQos()) {
            case 0:
                // QoS 0: 最多一次，直接发送
                deliverQos0(channel, message);
                break;
            case 1:
                // QoS 1: 至少一次，需要确认
                deliverQos1(channel, session, message);
                break;
            case 2:
                // QoS 2: 恰好一次（暂不实现）
                log.warn("QoS 2 暂不支持");
                break;
            default:
                log.error("未知的QoS级别: {}", message.getQos());
        }
    }

    /**
     * QoS 0 消息投递
     */
    private void deliverQos0(Channel channel, MqttPublishData message) {
        MqttFixedHeader fixedHeader = new MqttFixedHeader(
                MqttMessageType.PUBLISH,
                false,
                MqttQoS.AT_MOST_ONCE,
                false,
                0
        );

        MqttPublishVariableHeader variableHeader = new MqttPublishVariableHeader(
                message.getTopic(),
                0
        );

        ByteBuf payload = Unpooled.buffer(message.getPayload().length);
        payload.writeBytes(message.getPayload());

        MqttPublishMessage publishMessage = new MqttPublishMessage(fixedHeader, variableHeader, payload);
        
        channel.writeAndFlush(publishMessage);
        log.debug("QoS 0 消息已发送: topic={}", message.getTopic());
    }

    /**
     * QoS 1 消息投递
     */
    private void deliverQos1(Channel channel, MqttSession session, MqttPublishData message) {
        int packetId = session.getNextPacketId();

        MqttFixedHeader fixedHeader = new MqttFixedHeader(
                MqttMessageType.PUBLISH,
                false,
                MqttQoS.AT_LEAST_ONCE,
                false,
                0
        );

        MqttPublishVariableHeader variableHeader = new MqttPublishVariableHeader(
                message.getTopic(),
                packetId
        );

        ByteBuf payload = Unpooled.buffer(message.getPayload().length);
        payload.writeBytes(message.getPayload());

        MqttPublishMessage publishMessage = new MqttPublishMessage(fixedHeader, variableHeader, payload);
        
        channel.writeAndFlush(publishMessage);
        
        // 保存未确认消息
        session.getUnAcknowledgedMessages().put(packetId, message);
        
        log.debug("QoS 1 消息已发送: topic={}, packetId={}", message.getTopic(), packetId);
    }

    /**
     * 处理PUBACK确认
     * 
     * @param clientId 客户端ID
     * @param packetId 报文标识符
     */
    public void handlePubAck(String clientId, int packetId) {
        MqttSession session = sessionManager.getSession(clientId);
        if (session != null) {
            session.getUnAcknowledgedMessages().remove(packetId);
            log.debug("收到PUBACK: clientId={}, packetId={}", clientId, packetId);
        }
    }

    /**
     * 发送CONNACK消息
     * 
     * @param channel 通道
     * @param returnCode 返回码
     */
    public void sendConnAck(Channel channel, int returnCode) {
        MqttFixedHeader fixedHeader = new MqttFixedHeader(
                MqttMessageType.CONNACK,
                false,
                MqttQoS.AT_MOST_ONCE,
                false,
                0
        );

        // 将int转换为MqttConnectReturnCode
        MqttConnectReturnCode mqttReturnCode;
        switch (returnCode) {
            case 0:
                mqttReturnCode = MqttConnectReturnCode.CONNECTION_ACCEPTED;
                break;
            case 1:
                mqttReturnCode = MqttConnectReturnCode.CONNECTION_REFUSED_UNACCEPTABLE_PROTOCOL_VERSION;
                break;
            case 2:
                mqttReturnCode = MqttConnectReturnCode.CONNECTION_REFUSED_IDENTIFIER_REJECTED;
                break;
            case 3:
                mqttReturnCode = MqttConnectReturnCode.CONNECTION_REFUSED_SERVER_UNAVAILABLE;
                break;
            case 4:
                mqttReturnCode = MqttConnectReturnCode.CONNECTION_REFUSED_BAD_USER_NAME_OR_PASSWORD;
                break;
            case 5:
                mqttReturnCode = MqttConnectReturnCode.CONNECTION_REFUSED_NOT_AUTHORIZED;
                break;
            default:
                mqttReturnCode = MqttConnectReturnCode.CONNECTION_REFUSED_NOT_AUTHORIZED;
        }

        MqttConnAckVariableHeader variableHeader = new MqttConnAckVariableHeader(
                mqttReturnCode,
                false
        );

        MqttConnAckMessage connAckMessage = new MqttConnAckMessage(fixedHeader, variableHeader);
        channel.writeAndFlush(connAckMessage);
        
        log.debug("CONNACK已发送: returnCode={}", returnCode);
    }

    /**
     * 发送SUBACK消息
     * 
     * @param channel 通道
     * @param packetId 报文标识符
     * @param grantedQos 授权的QoS列表
     */
    public void sendSubAck(Channel channel, int packetId, List<Integer> grantedQos) {
        MqttFixedHeader fixedHeader = new MqttFixedHeader(
                MqttMessageType.SUBACK,
                false,
                MqttQoS.AT_MOST_ONCE,
                false,
                0
        );

        MqttMessageIdVariableHeader variableHeader = MqttMessageIdVariableHeader.from(packetId);
        
        MqttSubAckPayload payload = new MqttSubAckPayload(grantedQos);
        
        MqttSubAckMessage subAckMessage = new MqttSubAckMessage(fixedHeader, variableHeader, payload);
        channel.writeAndFlush(subAckMessage);
        
        log.debug("SUBACK已发送: packetId={}", packetId);
    }

    /**
     * 发送UNSUBACK消息
     * 
     * @param channel 通道
     * @param packetId 报文标识符
     */
    public void sendUnsubAck(Channel channel, int packetId) {
        MqttFixedHeader fixedHeader = new MqttFixedHeader(
                MqttMessageType.UNSUBACK,
                false,
                MqttQoS.AT_MOST_ONCE,
                false,
                0
        );

        MqttMessageIdVariableHeader variableHeader = MqttMessageIdVariableHeader.from(packetId);
        
        MqttUnsubAckMessage unsubAckMessage = new MqttUnsubAckMessage(fixedHeader, variableHeader);
        channel.writeAndFlush(unsubAckMessage);
        
        log.debug("UNSUBACK已发送: packetId={}", packetId);
    }

    /**
     * 发送PINGRESP消息
     * 
     * @param channel 通道
     */
    public void sendPingResp(Channel channel) {
        MqttFixedHeader fixedHeader = new MqttFixedHeader(
                MqttMessageType.PINGRESP,
                false,
                MqttQoS.AT_MOST_ONCE,
                false,
                0
        );

        MqttMessage pingRespMessage = new MqttMessage(fixedHeader);
        channel.writeAndFlush(pingRespMessage);
        
        log.debug("PINGRESP已发送");
    }

    /**
     * 发送遗嘱消息
     * 
     * @param session 会话
     */
    public void publishWillMessage(MqttSession session) {
        if (session == null || session.getWillMessage() == null) {
            return;
        }

        MqttSession.WillMessage will = session.getWillMessage();
        
        MqttPublishData message = new MqttPublishData();
        message.setTopic(will.getTopic());
        message.setPayload(will.getPayload());
        message.setQos(will.getQos());
        message.setRetained(will.isRetained());

        log.info("发布遗嘱消息: clientId={}, topic={}", session.getClientId(), will.getTopic());
        routePublish(session.getClientId(), message);
    }

    /**
     * 获取消息存储
     */
    public MessageStore getMessageStore() {
        return messageStore;
    }
    
    /**
     * 解析消息数据
     * 
     * @param message MQTT消息
     * @return 解析后的数据
     */
    private Object parseMessageData(MqttPublishData message) {
        try {
            // 自动检测并解析数据
            Object parsedData = dataParserManager.parseAuto(message.getPayload());
            
            // 记录解析结果
            if (parsedData != null) {
                log.debug("消息数据解析成功: topic={}, dataType={}, parsedData={}", 
                    message.getTopic(), 
                    dataParserManager.detectDataType(message.getPayload()),
                    parsedData);
            }
            
            return parsedData;
        } catch (Exception e) {
            log.error("消息数据解析失败: topic={}", message.getTopic(), e);
            return null;
        }
    }
    
    /**
     * 获取数据解析器管理器
     */
    public DataParserManager getDataParserManager() {
        return dataParserManager;
    }

    /**
     * 设置应用层消息回调，用于将内置 Broker 收到的 PUBLISH 转交给 Spring 业务监听器。
     */
    public void setApplicationMessageConsumer(BiConsumer<String, String> applicationMessageConsumer) {
        this.applicationMessageConsumer = applicationMessageConsumer;
    }

    private void dispatchApplicationMessage(MqttPublishData message) {
        if (applicationMessageConsumer == null) {
            return;
        }

        try {
            String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
            applicationMessageConsumer.accept(message.getTopic(), payload);
        } catch (Exception e) {
            log.error("分发MQTT消息到应用层失败: topic={}", message.getTopic(), e);
        }
    }
}
