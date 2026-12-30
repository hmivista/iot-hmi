package com.iot.framework.mqtt;

import com.iot.common.core.mqtt.DeviceUplinkDataHandler;
import com.iot.common.core.mqtt.DeviceUplinkStatusHandler;
import com.iot.common.core.tenant.TenantContext;
import com.iot.common.utils.StringUtils;
import com.iot.tenant.datasource.TenantDeptResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.regex.Pattern;

/**
 * 设备上行报文入口。
 *
 * <p>主题格式固定为 {@code nexushub/{deptNo}/{deviceNo}/up/{data|status}}，
 * 解析出的组织编号先通过主库校验，再切换租户库交给业务处理器。</p>
 *
 * <p>消息异步执行由 {@link MqttMessageListenerRegistry} 统一调度，
 * 本类不再自建线程池，避免双缓冲导致背压失真。</p>
 */
@Component
@ConditionalOnProperty(prefix = "mqtt", name = "enabled", havingValue = "true")
public class DeviceDataService
{
    private static final Logger log = LoggerFactory.getLogger(DeviceDataService.class);
    private static final Pattern DEPT_NO = Pattern.compile("^[A-Z0-9_-]{2,32}$");

    /** 上行订阅主题，层级数固定为五段。 */
    @Value("${iot.mqtt.uplink-topic:nexushub/+/+/up/#}")
    private String uplinkTopic;

    @Value("${iot.mqtt.uplink-qos:1}")
    private int uplinkQos;

    @Resource private MqttMessageService mqttMessageService;
    @Resource private TenantDeptResolver tenantDeptResolver;
    @Resource private ObjectProvider<DeviceUplinkDataHandler> dataHandlerProvider;
    @Resource private ObjectProvider<DeviceUplinkStatusHandler> statusHandlerProvider;

    @PostConstruct
    public void subscribe()
    {
        // 注册监听并订阅主题，二合一避免漏注册。
        mqttMessageService.subscribe(uplinkTopic, uplinkQos, this::onMessage);
        log.info("device uplink subscribed: topic={}, qos={}", uplinkTopic, uplinkQos);
    }

    private void onMessage(MqttMessageListenerRegistry.MqttMessageData message)
    {
        if (message == null || StringUtils.isEmpty(message.getPayload()))
        {
            return;
        }
        TenantContext.clear();
        TopicParts parts = parseTopic(message.getTopic());
        if (parts == null)
        {
            return;
        }
        try
        {
            TenantDeptResolver.TenantRoute route = tenantDeptResolver.resolve(parts.deptNo);
            TenantContext.set(route.getDeptNo(), route.getDbName());
            if ("data".equals(parts.dataType))
            {
                DeviceUplinkDataHandler handler = dataHandlerProvider.getIfAvailable();
                if (handler == null)
                {
                    log.warn("device data handler unavailable, uplink dropped: topic={}", message.getTopic());
                    return;
                }
                handler.handle(parts.deviceNo, message.getPayload(), message.getTimestamp());
            }
            else
            {
                DeviceUplinkStatusHandler handler = statusHandlerProvider.getIfAvailable();
                if (handler == null)
                {
                    log.warn("device status handler unavailable, uplink dropped: topic={}", message.getTopic());
                    return;
                }
                handler.handle(parts.deviceNo, message.getPayload(), message.getTimestamp());
            }
        }
        catch (Exception e)
        {
            // 组织不存在、库未就绪或业务异常都不能污染线程状态。
            log.error("device uplink failed: topic={}, reason={}", message.getTopic(), e.getMessage(), e);
        }
        finally
        {
            TenantContext.clear();
        }
    }

    /** 严格解析五段主题；段义不做启发式猜测。 */
    static TopicParts parseTopic(String topic)
    {
        if (StringUtils.isEmpty(topic))
        {
            return null;
        }
        String[] parts = topic.split("/", -1);
        if (parts.length != 5)
        {
            return null;
        }
        if (!DEPT_NO.matcher(parts[1]).matches())
        {
            return null;
        }
        if (!"up".equals(parts[3]))
        {
            return null;
        }
        if (StringUtils.isEmpty(parts[2]))
        {
            return null;
        }
        if (!"data".equals(parts[4]) && !"status".equals(parts[4]))
        {
            return null;
        }
        return new TopicParts(parts[1], parts[2], parts[3], parts[4]);
    }

    static class TopicParts
    {
        private final String deptNo;
        private final String deviceNo;
        private final String direction;
        private final String dataType;

        TopicParts(String deptNo, String deviceNo, String direction, String dataType)
        {
            this.deptNo = deptNo;
            this.deviceNo = deviceNo;
            this.direction = direction;
            this.dataType = dataType;
        }
    }
}
