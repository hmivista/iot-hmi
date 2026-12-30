package com.iot.framework.mqtt;

import com.iot.common.annotation.Anonymous;
import com.iot.common.core.domain.AjaxResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MQTT 接入参数（只读）。
 *
 * <p>前端不再写死 WebSocket 地址，启动时读这份配置自己拼地址，
 * 这样 9201 配置页把端口改成 18884/8084 后，页面、组态、设备接入指引会一起跟着变。</p>
 *
 * <p>只暴露连接参数（端口/模式/是否开启认证），不返回任何账号密码。
 * 页面需要匿名访问（登录页/组态预览也要能取），因此用 {@link Anonymous} 免鉴权。</p>
 */
@RestController
@RequestMapping("/open/mqtt")
public class MqttBrokerInfoController
{
    @Value("${mqtt.enabled:false}")
    private boolean enabled;

    /** internal（内置 Netty Broker） / emqx（外部 EMQX） */
    @Value("${mqtt.connection-mode:internal}")
    private String connectionMode;

    @Value("${mqtt.broker.port:1883}")
    private int tcpPort;

    @Value("${mqtt.broker.web-socket-port:8083}")
    private int webSocketPort;

    @Value("${mqtt.broker.web-socket-enabled:false}")
    private boolean webSocketEnabled;

    @Value("${mqtt.broker.auth-enabled:false}")
    private boolean authEnabled;

    @Value("${mqtt.emqx.broker-url:}")
    private String emqxUrl;

    @Anonymous
    @GetMapping("/broker-info")
    public AjaxResult brokerInfo()
    {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("enabled", enabled);
        data.put("connectionMode", connectionMode);
        data.put("tcpPort", tcpPort);
        data.put("webSocketPort", webSocketPort);
        data.put("webSocketEnabled", webSocketEnabled);
        // 内置 Broker 的 WebSocket 路径固定为 /mqtt（MqttConnectionManager.startWebSocket）
        data.put("webSocketPath", "/mqtt");
        data.put("authEnabled", authEnabled);
        data.put("emqxUrl", emqxUrl == null ? "" : emqxUrl);
        return AjaxResult.success(data);
    }
}
