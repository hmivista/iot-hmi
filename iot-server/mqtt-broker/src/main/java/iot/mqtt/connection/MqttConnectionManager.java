package iot.mqtt.connection;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketFrameAggregator;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.codec.mqtt.MqttDecoder;
import io.netty.handler.codec.mqtt.MqttEncoder;
import io.netty.handler.timeout.IdleStateHandler;
import iot.mqtt.constant.MqttConstants;
import iot.mqtt.handler.MqttMessageHandler;
import iot.mqtt.handler.MqttWebSocketFrameCodec;
import iot.mqtt.monitor.MqttMetrics;
import iot.mqtt.router.MessageRouter;
import iot.mqtt.security.MqttAuthenticator;
import iot.mqtt.session.SessionManager;
import iot.mqtt.subscription.SubscriptionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

/**
 * MQTT连接管理器
 * 负责管理MQTT服务器的启动、停止和连接配置
 * 
 * @author iot
 * @date 2026-05-18
 */
public class MqttConnectionManager {

    private static final Logger log = LoggerFactory.getLogger(MqttConnectionManager.class);

    private final int port;
    private final int webSocketPort;
    private final boolean webSocketEnabled;
    private final int maxMessageSize;
    private final int keepAlive;
    private final SessionManager sessionManager;
    private final SubscriptionManager subscriptionManager;
    private final MessageRouter messageRouter;
    private final MqttAuthenticator authenticator;
    private final MqttMetrics metrics;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private Channel webSocketChannel;

    public MqttConnectionManager(int port, SessionManager sessionManager, 
                                 SubscriptionManager subscriptionManager,
                                 MessageRouter messageRouter) {
        this(port, sessionManager, subscriptionManager, messageRouter, null, null,
                MqttConstants.DEFAULT_WEBSOCKET_PORT, false,
                MqttConstants.DEFAULT_MAX_MESSAGE_SIZE, MqttConstants.DEFAULT_KEEP_ALIVE);
    }

    public MqttConnectionManager(int port, SessionManager sessionManager, 
                                 SubscriptionManager subscriptionManager,
                                 MessageRouter messageRouter,
                                 MqttAuthenticator authenticator,
                                 MqttMetrics metrics) {
        this(port, sessionManager, subscriptionManager, messageRouter, authenticator, metrics,
                MqttConstants.DEFAULT_WEBSOCKET_PORT, false,
                MqttConstants.DEFAULT_MAX_MESSAGE_SIZE, MqttConstants.DEFAULT_KEEP_ALIVE);
    }

    /**
     * 完整构造：同时描述 MQTT TCP 与 MQTT over WebSocket 两个监听。
     *
     * @param webSocketPort    WebSocket 监听端口（webSocketEnabled=false 时不绑定）
     * @param webSocketEnabled 是否启用 WebSocket 监听（浏览器实时订阅依赖它）
     * @param maxMessageSize   单条 MQTT 报文上限，TCP 解码与 WS 帧长度都用它
     * @param keepAlive        心跳间隔（秒），空闲超时取它的两倍
     */
    public MqttConnectionManager(int port, SessionManager sessionManager,
                                 SubscriptionManager subscriptionManager,
                                 MessageRouter messageRouter,
                                 MqttAuthenticator authenticator,
                                 MqttMetrics metrics,
                                 int webSocketPort,
                                 boolean webSocketEnabled,
                                 int maxMessageSize,
                                 int keepAlive) {
        this.port = port;
        this.sessionManager = sessionManager;
        this.subscriptionManager = subscriptionManager;
        this.messageRouter = messageRouter;
        this.authenticator = authenticator;
        this.metrics = metrics;
        this.webSocketPort = webSocketPort;
        this.webSocketEnabled = webSocketEnabled;
        this.maxMessageSize = maxMessageSize > 0 ? maxMessageSize : MqttConstants.DEFAULT_MAX_MESSAGE_SIZE;
        this.keepAlive = keepAlive > 0 ? keepAlive : MqttConstants.DEFAULT_KEEP_ALIVE;
    }

    /**
     * 启动MQTT服务器：先起 TCP，再按配置起 WebSocket。
     */
    public void start() {
        log.info("正在启动MQTT服务器，TCP端口: {}，WebSocket: {}",
                port, webSocketEnabled ? webSocketPort : "未启用");

        // 两个监听共用事件循环组：浏览器订阅不该再单独吃掉一组线程
        int cpuCores = Runtime.getRuntime().availableProcessors();
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup(cpuCores * 2);

        startTcp();
        if (webSocketEnabled) {
            startWebSocket();
        }
    }

    /**
     * 启动 MQTT TCP 监听（设备侧采集通道）。
     */
    private void startTcp() {
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(createChannelInitializer())
                    .option(ChannelOption.SO_BACKLOG, 1024)
                    .option(ChannelOption.SO_REUSEADDR, true)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childOption(ChannelOption.SO_RCVBUF, 65536)
                    .childOption(ChannelOption.SO_SNDBUF, 65536)
                    .childOption(ChannelOption.ALLOCATOR, io.netty.buffer.PooledByteBufAllocator.DEFAULT);

            // 绑定端口
            ChannelFuture future = bootstrap.bind(port).sync();

            if (future.isSuccess()) {
                serverChannel = future.channel();
                log.info("MQTT服务器启动成功，监听端口: {}", port);
            } else {
                log.error("MQTT服务器启动失败", future.cause());
                stop();
            }

        } catch (Exception e) {
            log.error("MQTT服务器启动异常", e);
            stop();
            throw new RuntimeException("MQTT服务器启动失败", e);
        }
    }

    /**
     * 启动 MQTT over WebSocket 监听（浏览器实时订阅通道）。
     *
     * 失败时不拖垮 TCP：设备采集是主链路，不能因为浏览器端口被占用就整个不可用。
     * 但必须打 ERROR 并写明后果，避免“配置了等于没配”的静默降级。
     */
    private void startWebSocket() {
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(createWebSocketChannelInitializer())
                    .option(ChannelOption.SO_BACKLOG, 1024)
                    .option(ChannelOption.SO_REUSEADDR, true)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childOption(ChannelOption.ALLOCATOR, io.netty.buffer.PooledByteBufAllocator.DEFAULT);

            ChannelFuture future = bootstrap.bind(webSocketPort).sync();

            if (future.isSuccess()) {
                webSocketChannel = future.channel();
                log.info("MQTT WebSocket 启动成功，监听端口: {}，路径: {}",
                        webSocketPort, MqttConstants.DEFAULT_WEBSOCKET_PATH);
            } else {
                log.error("MQTT WebSocket 启动失败，端口: {}", webSocketPort, future.cause());
            }

        } catch (Exception e) {
            log.error("MQTT WebSocket 启动异常，端口 {} 可能已被占用。"
                    + "MQTT TCP 采集不受影响，但页面实时刷新将不可用", webSocketPort, e);
        }
    }

    /**
     * 创建 TCP 通道初始化器。
     */
    private ChannelInitializer<SocketChannel> createChannelInitializer() {
        return new ChannelInitializer<SocketChannel>() {
            @Override
            protected void initChannel(SocketChannel ch) {
                ChannelPipeline pipeline = ch.pipeline();

                // IdleStateHandler: 读写空闲超时配置
                pipeline.addLast("idleStateHandler", 
                        new IdleStateHandler(0, 0, keepAlive * 2, TimeUnit.SECONDS));

                // MQTT编解码器 - 配置最大消息大小
                pipeline.addLast("mqttDecoder", new MqttDecoder(maxMessageSize));
                pipeline.addLast("mqttEncoder", MqttEncoder.INSTANCE);

                // 业务处理器 - 使用认证器和监控
                pipeline.addLast("mqttHandler", 
                        new MqttMessageHandler(sessionManager, subscriptionManager, messageRouter, authenticator, metrics));
            }
        };
    }

    /**
     * 创建 WebSocket 通道初始化器。
     *
     * 报文还原顺序：HTTP 握手 → WebSocket 帧 → 聚合完整帧 → MQTT 字节流 → MQTT 报文。
     * 会话、订阅、认证全部复用 TCP 那一套，浏览器与设备在 Broker 眼里没有区别。
     */
    private ChannelInitializer<SocketChannel> createWebSocketChannelInitializer() {
        return new ChannelInitializer<SocketChannel>() {
            @Override
            protected void initChannel(SocketChannel ch) {
                ChannelPipeline pipeline = ch.pipeline();

                pipeline.addLast("httpCodec", new HttpServerCodec());
                pipeline.addLast("httpAggregator", new HttpObjectAggregator(maxMessageSize + 1024));
                pipeline.addLast("websocketProtocol", new WebSocketServerProtocolHandler(
                        MqttConstants.DEFAULT_WEBSOCKET_PATH,
                        MqttConstants.WEBSOCKET_SUBPROTOCOLS,
                        true,
                        maxMessageSize));
                // 一条 MQTT 报文可能被拆成多个 WS continuation 帧，先聚合再解码
                pipeline.addLast("wsFrameAggregator", new WebSocketFrameAggregator(maxMessageSize));
                // WS 二进制帧 <-> MQTT 字节流
                pipeline.addLast("mqttWebSocketCodec", new MqttWebSocketFrameCodec());

                pipeline.addLast("idleStateHandler",
                        new IdleStateHandler(0, 0, keepAlive * 2, TimeUnit.SECONDS));
                pipeline.addLast("mqttDecoder", new MqttDecoder(maxMessageSize));
                pipeline.addLast("mqttEncoder", MqttEncoder.INSTANCE);
                pipeline.addLast("mqttHandler",
                        new MqttMessageHandler(sessionManager, subscriptionManager, messageRouter, authenticator, metrics));
            }
        };
    }

    /**
     * 停止MQTT服务器
     */
    public void stop() {
        log.info("正在停止MQTT服务器...");

        // 关闭所有会话
        if (sessionManager != null) {
            sessionManager.closeAll();
        }

        // 关闭服务器通道
        if (webSocketChannel != null && webSocketChannel.isOpen()) {
            webSocketChannel.close().syncUninterruptibly();
        }
        if (serverChannel != null && serverChannel.isOpen()) {
            serverChannel.close().syncUninterruptibly();
        }

        // 优雅关闭事件循环组
        if (bossGroup != null) {
            bossGroup.shutdownGracefully().syncUninterruptibly();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully().syncUninterruptibly();
        }

        log.info("MQTT服务器已停止");
    }

    /**
     * 检查服务器是否正在运行
     */
    public boolean isRunning() {
        return serverChannel != null && serverChannel.isActive();
    }

    /**
     * WebSocket 监听是否真正在跑（用于启动后自检，避免“配置开了但端口没起”）
     */
    public boolean isWebSocketRunning() {
        return webSocketChannel != null && webSocketChannel.isActive();
    }

    /**
     * 获取 WebSocket 端口
     */
    public int getWebSocketPort() {
        return webSocketPort;
    }

    /**
     * 获取端口
     */
    public int getPort() {
        return port;
    }

    /**
     * 获取会话管理器
     */
    public SessionManager getSessionManager() {
        return sessionManager;
    }

    /**
     * 获取订阅管理器
     */
    public SubscriptionManager getSubscriptionManager() {
        return subscriptionManager;
    }

    /**
     * 获取消息路由器
     */
    public MessageRouter getMessageRouter() {
        return messageRouter;
    }
}
