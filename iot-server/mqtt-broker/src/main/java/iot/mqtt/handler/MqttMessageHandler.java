package iot.mqtt.handler;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.mqtt.*;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import iot.mqtt.constant.MqttConstants;
import iot.mqtt.model.MqttPublishData;
import iot.mqtt.model.MqttSession;
import iot.mqtt.monitor.MqttMetrics;
import iot.mqtt.router.MessageRouter;
import iot.mqtt.security.MqttAuthenticator;
import iot.mqtt.session.SessionManager;
import iot.mqtt.subscription.SubscriptionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * MQTT消息处理器
 * 处理所有MQTT协议消息
 * 注意：此处的MqttMessage指Netty的io.netty.handler.codec.mqtt.MqttMessage
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttMessageHandler extends SimpleChannelInboundHandler<io.netty.handler.codec.mqtt.MqttMessage> {

    private static final Logger log = LoggerFactory.getLogger(MqttMessageHandler.class);

    private final SessionManager sessionManager;
    private final SubscriptionManager subscriptionManager;
    private final MessageRouter messageRouter;
    private final MqttAuthenticator authenticator;
    private final MqttMetrics metrics;

    public MqttMessageHandler(SessionManager sessionManager, 
                              SubscriptionManager subscriptionManager,
                              MessageRouter messageRouter) {
        this.sessionManager = sessionManager;
        this.subscriptionManager = subscriptionManager;
        this.messageRouter = messageRouter;
        this.authenticator = null; // 默认不使用认证
        this.metrics = null; // 默认不使用监控
    }

    public MqttMessageHandler(SessionManager sessionManager, 
                              SubscriptionManager subscriptionManager,
                              MessageRouter messageRouter,
                              MqttAuthenticator authenticator,
                              MqttMetrics metrics) {
        this.sessionManager = sessionManager;
        this.subscriptionManager = subscriptionManager;
        this.messageRouter = messageRouter;
        this.authenticator = authenticator;
        this.metrics = metrics;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, MqttMessage msg) throws Exception {
        MqttMessageType messageType = msg.fixedHeader().messageType();
        
        log.debug("收到MQTT消息: type={}", messageType);

        switch (messageType) {
            case CONNECT:
                handleConnect(ctx, (MqttConnectMessage) msg);
                break;
            case PUBLISH:
                handlePublish(ctx, (MqttPublishMessage) msg);
                break;
            case PUBACK:
                handlePubAck(ctx, (MqttMessageIdVariableHeader) msg.variableHeader());
                break;
            case SUBSCRIBE:
                handleSubscribe(ctx, (MqttSubscribeMessage) msg);
                break;
            case UNSUBSCRIBE:
                handleUnsubscribe(ctx, (MqttUnsubscribeMessage) msg);
                break;
            case PINGREQ:
                handlePingReq(ctx);
                break;
            case DISCONNECT:
                handleDisconnect(ctx);
                break;
            default:
                log.warn("不支持的消息类型: {}", messageType);
                ctx.close();
        }
    }

    /**
     * 处理CONNECT消息
     */
    private void handleConnect(ChannelHandlerContext ctx, MqttConnectMessage msg) {
        String clientId = msg.payload().clientIdentifier();
        boolean cleanSession = msg.variableHeader().isCleanSession();
        int keepAlive = msg.variableHeader().keepAliveTimeSeconds();
        String username = msg.payload().userName();

        log.info("客户端连接请求: clientId={}, username={}, cleanSession={}, keepAlive={}s, address={}", 
                clientId, username != null ? username : "(未提供)", cleanSession, keepAlive, ctx.channel().remoteAddress());

        // 检查客户端ID是否为空
        if (clientId == null || clientId.isEmpty()) {
            log.warn("客户端ID为空，拒绝连接");
            messageRouter.sendConnAck(ctx.channel(), MqttConstants.RETURN_CODE_REFUSED_IDENTIFIER_REJECTED);
            ctx.close();
            return;
        }

        // 认证检查
        if (!authenticate(clientId, msg)) {
            log.warn("客户端认证失败: clientId={}, username={}, address={}", 
                    clientId, username != null ? username : "(未提供)", ctx.channel().remoteAddress());
            if (metrics != null) {
                metrics.onAuthFailure();
            }
            messageRouter.sendConnAck(ctx.channel(), MqttConstants.RETURN_CODE_REFUSED_BAD_USERNAME_PASSWORD);
            ctx.close();
            return;
        }

        // 创建会话
        MqttSession session = sessionManager.createSession(clientId, ctx.channel(), cleanSession, keepAlive);
        
        // 记录连接成功
        if (metrics != null) {
            metrics.onConnect();
        }

        // 处理遗嘱消息
        if (msg.variableHeader().isWillFlag()) {
            MqttSession.WillMessage willMessage = new MqttSession.WillMessage();
            willMessage.setTopic(msg.payload().willTopic());
            willMessage.setPayload(msg.payload().willMessageInBytes());
            willMessage.setQos(msg.variableHeader().willQos());
            willMessage.setRetained(msg.variableHeader().isWillRetain());
            session.setWillMessage(willMessage);
            log.info("客户端配置了遗嘱消息: clientId={}, topic={}", clientId, willMessage.getTopic());
        }

        // 发送CONNACK
        messageRouter.sendConnAck(ctx.channel(), MqttConstants.RETURN_CODE_ACCEPTED);

        log.info("客户端连接成功: clientId={}, sessionType={}, onlineClients={}", 
                clientId, cleanSession ? "清洁会话" : "持久会话", sessionManager.getSessionCount());
    }

    /**
     * 处理PUBLISH消息
     */
    private void handlePublish(ChannelHandlerContext ctx, MqttPublishMessage msg) {
        String topic = msg.variableHeader().topicName();
        int qos = msg.fixedHeader().qosLevel().value();
        int packetId = msg.variableHeader().packetId();
        boolean retained = msg.fixedHeader().isRetain();
        boolean dup = msg.fixedHeader().isDup();

        // 获取消息内容
        byte[] payload = new byte[msg.payload().readableBytes()];
        msg.payload().readBytes(payload);

        // 获取会话
        MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
        if (session == null) {
            log.warn("未找到会话，忽略PUBLISH消息: topic={}", topic);
            return;
        }

        String clientId = session.getClientId();
        
        // 性能优化: 仅在DEBUG级别时转换payload为字符串
        if (log.isDebugEnabled()) {
            String payloadStr;
            try {
                payloadStr = new String(payload, StandardCharsets.UTF_8);
                if (payloadStr.length() > 200) {
                    payloadStr = payloadStr.substring(0, 200) + "... [" + payload.length + "B]";
                }
            } catch (Exception e) {
                payloadStr = "[binary, " + payload.length + "B]";
            }
            log.debug("收到PUBLISH消息: clientId={}, topic={}, qos={}, size={}B, payload={}", 
                    clientId, topic, qos, payload.length, payloadStr);
        }

        // 创建消息对象
        MqttPublishData message = new MqttPublishData(topic, payload, qos, retained);
        message.setPacketId(packetId);
        message.setDup(dup);

        // 记录收到的消息
        if (metrics != null) {
            metrics.onMessageReceived(qos, payload.length);
        }

        // 路由消息
        messageRouter.routePublish(clientId, message);

        // 根据QoS级别回复确认
        if (qos == 1) {
            sendPubAck(ctx, packetId);
        } else if (qos == 2) {
            log.warn("QoS 2 暂不支持: clientId={}, topic={}", clientId, topic);
        }
    }

    /**
     * 处理PUBACK消息
     */
    private void handlePubAck(ChannelHandlerContext ctx, MqttMessageIdVariableHeader variableHeader) {
        MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
        if (session != null) {
            messageRouter.handlePubAck(session.getClientId(), variableHeader.messageId());
        }
    }

    /**
     * 处理SUBSCRIBE消息
     */
    private void handleSubscribe(ChannelHandlerContext ctx, MqttSubscribeMessage msg) {
        MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
        if (session == null) {
            log.warn("未找到会话，忽略SUBSCRIBE消息");
            return;
        }

        int packetId = msg.variableHeader().messageId();
        List<MqttTopicSubscription> topicSubscriptions = msg.payload().topicSubscriptions();

        log.info("收到订阅请求: clientId={}, packetId={}, topicCount={}", 
                session.getClientId(), packetId, topicSubscriptions.size());

        List<Integer> grantedQosList = new ArrayList<>();

        // 处理每个订阅主题
        for (MqttTopicSubscription topicSub : topicSubscriptions) {
            String topicFilter = topicSub.topicName();
            int requestedQos = topicSub.qualityOfService().value();

            // TODO: 添加主题授权检查
            int grantedQos = requestedQos;
            
            // 添加订阅
            subscriptionManager.addSubscription(session.getClientId(), topicFilter, grantedQos);
            grantedQosList.add(grantedQos);
            
            // 记录订阅
            if (metrics != null) {
                metrics.onSubscribe();
            }

            log.debug("订阅主题: clientId={}, topic={}, qos={}", 
                    session.getClientId(), topicFilter, grantedQos);

            // 发送保留消息
            sendRetainedMessages(ctx, topicFilter);
        }

        log.info("客户端订阅成功: clientId={}, topics={}", session.getClientId(), topicSubscriptions.size());

        // 发送SUBACK
        messageRouter.sendSubAck(ctx.channel(), packetId, grantedQosList);
    }

    /**
     * 处理UNSUBSCRIBE消息
     */
    private void handleUnsubscribe(ChannelHandlerContext ctx, MqttUnsubscribeMessage msg) {
        MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
        if (session == null) {
            log.warn("未找到会话，忽略UNSUBSCRIBE消息");
            return;
        }

        int packetId = msg.variableHeader().messageId();
        List<String> topics = msg.payload().topics();

        log.info("收到取消订阅请求: clientId={}, packetId={}, topicCount={}", 
                session.getClientId(), packetId, topics.size());

        // 移除订阅
        for (String topic : topics) {
            subscriptionManager.removeSubscription(session.getClientId(), topic);
            log.debug("取消订阅: clientId={}, topic={}", session.getClientId(), topic);
            
            // 记录取消订阅
            if (metrics != null) {
                metrics.onUnsubscribe();
            }
        }

        log.info("客户端取消订阅成功: clientId={}, topics={}", session.getClientId(), topics.size());

        // 发送UNSUBACK
        messageRouter.sendUnsubAck(ctx.channel(), packetId);
    }

    /**
     * 处理PINGREQ消息
     */
    private void handlePingReq(ChannelHandlerContext ctx) {
        MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
        if (session != null) {
            session.touch(); // 更新活跃时间
            log.debug("💓 收到PINGREQ心跳 [客户端: {}]", session.getClientId());
        }
        
        messageRouter.sendPingResp(ctx.channel());
    }

    /**
     * 处理DISCONNECT消息
     */
    private void handleDisconnect(ChannelHandlerContext ctx) {
        MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
        if (session != null) {
            log.info("客户端主动断开连接: clientId={}, duration={}s, onlineClients={}", 
                    session.getClientId(), session.getConnectionDuration(), 
                    Math.max(0, sessionManager.getSessionCount() - 1));
            
            // 如果是清洁会话，清除所有订阅
            if (session.isCleanSession()) {
                subscriptionManager.removeClientSubscriptions(session.getClientId());
            }
            
            // 移除会话
            sessionManager.removeSession(session);
            
            // 记录断开连接
            if (metrics != null) {
                metrics.onDisconnect();
            }
        }
        
        ctx.close();
    }

    /**
     * 处理空闲事件
     */
    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            if (event.state() == IdleState.ALL_IDLE) {
                MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
                String clientId = session != null ? session.getClientId() : "未知";
                
                log.warn("客户端空闲超时，关闭连接: clientId={}, address={}", 
                        clientId, ctx.channel().remoteAddress());
                
                if (session != null) {
                    // 发布遗嘱消息
                    messageRouter.publishWillMessage(session);
                }
                
                ctx.close();
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    /**
     * 通道断开时的处理
     */
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
        if (session != null) {
            log.info("客户端通道断开: clientId={}, duration={}s, onlineClients={}", 
                    session.getClientId(), session.getConnectionDuration(), 
                    Math.max(0, sessionManager.getSessionCount() - 1));
            
            // 发布遗嘱消息
            messageRouter.publishWillMessage(session);
            
            // 如果是清洁会话，清除订阅
            if (session.isCleanSession()) {
                subscriptionManager.removeClientSubscriptions(session.getClientId());
            }
            
            // 移除会话
            sessionManager.removeSessionByChannel(ctx.channel());
        }
        
        super.channelInactive(ctx);
    }

    /**
     * 异常处理
     */
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        MqttSession session = sessionManager.getSessionByChannel(ctx.channel());
        String clientId = session != null ? session.getClientId() : "未知";
        
        log.error("MQTT消息处理异常: clientId={}, address={}, error={}", 
                clientId, ctx.channel().remoteAddress(), cause.getMessage());
        log.debug("异常详情:", cause);
        
        ctx.close();
    }

    /**
     * 发送PUBACK确认
     */
    private void sendPubAck(ChannelHandlerContext ctx, int packetId) {
        MqttFixedHeader fixedHeader = new MqttFixedHeader(
                MqttMessageType.PUBACK,
                false,
                MqttQoS.AT_MOST_ONCE,
                false,
                0
        );

        MqttMessageIdVariableHeader variableHeader = MqttMessageIdVariableHeader.from(packetId);
        MqttPubAckMessage pubAckMessage = new MqttPubAckMessage(fixedHeader, variableHeader);
        
        ctx.writeAndFlush(pubAckMessage);
        log.debug("PUBACK已发送: packetId={}", packetId);
    }

    /**
     * 发送保留消息
     */
    private void sendRetainedMessages(ChannelHandlerContext ctx, String topicFilter) {
        // 从消息存储中获取匹配的保留消息
        if (messageRouter.getMessageStore() != null) {
            // 简化实现，实际应该从 SubscriptionManager 获取匹配的主题
            log.debug("发送保留消息: topicFilter={}", topicFilter);
        }
    }

    /**
     * 认证检查
     */
    private boolean authenticate(String clientId, MqttConnectMessage msg) {
        if (authenticator == null) {
            return true; // 未配置认证器，允许所有连接
        }
        
        String username = msg.payload().userName();
        String password = msg.payload().password() != null ? 
                new String(msg.payload().passwordInBytes(), StandardCharsets.UTF_8) : null;
        
        return authenticator.authenticate(msg, clientId, username, password);
    }
}
