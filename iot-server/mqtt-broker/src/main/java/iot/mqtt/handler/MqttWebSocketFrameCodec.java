package iot.mqtt.handler;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageCodec;
import io.netty.handler.codec.http.websocketx.BinaryWebSocketFrame;
import io.netty.handler.codec.http.websocketx.ContinuationWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketFrame;

import java.util.List;

/**
 * WebSocket 帧与 MQTT 字节流之间的转换。
 *
 * Netty 4.1 的 netty-codec-mqtt 只提供 MqttDecoder / MqttEncoder，
 * 没有把 MQTT 报文塞进 WebSocket 帧的编解码器，这里补上这一层：
 *
 *   入站：Binary/Continuation 帧的 content 取出，交给 MqttDecoder 解成 MqttMessage
 *   出站：MqttEncoder 产出的 ByteBuf 包成 BinaryWebSocketFrame 写回浏览器
 *
 * 文本帧、Ping/Pong、Close 由 WebSocketServerProtocolHandler 处理，这里不碰。
 *
 * @author iot
 */
public class MqttWebSocketFrameCodec extends MessageToMessageCodec<WebSocketFrame, ByteBuf> {

    @Override
    protected void encode(ChannelHandlerContext ctx, ByteBuf msg, List<Object> out) {
        // msg 由 MessageToMessageCodec 负责释放，包装成帧时额外 retain 一次
        out.add(new BinaryWebSocketFrame(msg.retain()));
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, WebSocketFrame msg, List<Object> out) {
        if (msg instanceof BinaryWebSocketFrame || msg instanceof ContinuationWebSocketFrame) {
            out.add(msg.content().retain());
        }
    }
}
