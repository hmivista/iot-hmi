package iot.mqtt.session;

import io.netty.channel.Channel;
import iot.mqtt.model.MqttSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端会话管理器
 * 负责管理所有MQTT客户端的会话状态
 * 
 * @author iot
 * @date 2026-05-18
 */
public class SessionManager {

    private static final Logger log = LoggerFactory.getLogger(SessionManager.class);

    /**
     * 会话存储
     */
    private final Map<String, MqttSession> sessions = new ConcurrentHashMap<>();

    /**
     * 通道与会话的映射
     */
    private final Map<Channel, MqttSession> channelSessions = new ConcurrentHashMap<>();

    /**
     * 创建新会话
     * 
     * @param clientId 客户端ID
     * @param channel 通道
     * @param cleanSession 是否清洁会话
     * @param keepAlive 心跳间隔
     * @return 会话对象
     */
    public MqttSession createSession(String clientId, Channel channel, boolean cleanSession, int keepAlive) {
        // 如果客户端已存在会话，先移除旧会话
        MqttSession oldSession = sessions.get(clientId);
        if (oldSession != null) {
            log.info("客户端 {} 已存在会话，将替换", clientId);
            removeSession(oldSession);
            // MQTT 规范：同一 clientId 有新连接登录时应断开旧连接。
            // 之前只换会话不关通道，旧连接仍能发布，报文全部被当成"未找到会话"丢弃。
            Channel oldChannel = oldSession.getChannel();
            if (oldChannel != null && oldChannel.isActive()) {
                log.info("同 clientId 被新连接接管，断开旧连接: clientId={}, address={}",
                        clientId, oldChannel.remoteAddress());
                oldChannel.close();
            }
        }

        // 创建新会话
        MqttSession session = new MqttSession(clientId, channel, cleanSession, keepAlive);
        sessions.put(clientId, session);
        channelSessions.put(channel, session);

        log.info("创建会话: clientId={}, cleanSession={}, keepAlive={}", clientId, cleanSession, keepAlive);
        return session;
    }

    /**
     * 根据客户端ID获取会话
     * 
     * @param clientId 客户端ID
     * @return 会话对象
     */
    public MqttSession getSession(String clientId) {
        return sessions.get(clientId);
    }

    /**
     * 根据通道获取会话
     * 
     * @param channel 通道
     * @return 会话对象
     */
    public MqttSession getSessionByChannel(Channel channel) {
        return channelSessions.get(channel);
    }

    /**
     * 移除会话
     * 
     * @param session 会话对象
     */
    public void removeSession(MqttSession session) {
        if (session == null) {
            return;
        }

        sessions.remove(session.getClientId());
        channelSessions.remove(session.getChannel());

        log.info("移除会话: clientId={}", session.getClientId());
    }

    /**
     * 移除会话（根据客户端ID）
     * 
     * @param clientId 客户端ID
     */
    public void removeSession(String clientId) {
        MqttSession session = sessions.remove(clientId);
        if (session != null) {
            channelSessions.remove(session.getChannel());
            log.info("移除会话: clientId={}", clientId);
        }
    }

    /**
     * 移除会话（根据通道）
     * 
     * @param channel 通道
     */
    public void removeSessionByChannel(Channel channel) {
        MqttSession session = channelSessions.remove(channel);
        if (session != null) {
            sessions.remove(session.getClientId());
            log.info("移除会话: clientId={}", session.getClientId());
        }
    }

    /**
     * 检查客户端是否已连接
     * 
     * @param clientId 客户端ID
     * @return true=已连接
     */
    public boolean isConnected(String clientId) {
        MqttSession session = sessions.get(clientId);
        return session != null && session.getChannel() != null && session.getChannel().isActive();
    }

    /**
     * 获取所有会话
     * 
     * @return 会话集合
     */
    public Collection<MqttSession> getAllSessions() {
        return sessions.values();
    }

    /**
     * 获取会话数量
     * 
     * @return 会话数量
     */
    public int getSessionCount() {
        return sessions.size();
    }

    /**
     * 清理过期会话
     */
    public void cleanExpiredSessions() {
        sessions.values().removeIf(session -> {
            if (session.isExpired()) {
                log.info("清理过期会话: clientId={}", session.getClientId());
                return true;
            }
            return false;
        });
    }

    /**
     * 关闭所有会话
     */
    public void closeAll() {
        log.info("关闭所有会话，当前会话数: {}", sessions.size());
        
        sessions.values().forEach(session -> {
            try {
                if (session.getChannel() != null && session.getChannel().isActive()) {
                    session.getChannel().close();
                }
            } catch (Exception e) {
                log.error("关闭会话失败: clientId={}", session.getClientId(), e);
            }
        });

        sessions.clear();
        channelSessions.clear();
        
        log.info("所有会话已关闭");
    }
}
