package com.iot.data.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Realtime push configuration.
 *
 * <p>After the realtime table is updated, the platform publishes the changed
 * values to an MQTT topic so the front-end (via MQTT over WebSocket) can refresh
 * without polling.</p>
 *
 * <pre>
 * iot:
 *   realtime-push:
 *     enabled: true
 *     namespace: nexushub          # topic namespace prefix (same as device topics)
 *     topic-pattern: "{ns}/{deviceNo}/push/realtime"
 *     qos: 0
 *     retained: true               # new subscribers immediately get the last frame
 * </pre>
 *
 * @author iot
 */
@Component
@ConfigurationProperties(prefix = "iot.realtime-push")
public class RealtimePushProperties
{
    /** enable publishing realtime updates to MQTT */
    private boolean enabled = true;

    /** topic namespace prefix (must match the device topic namespace) */
    private String namespace = "nexushub";

    /** realtime variable topic template; supports {ns} {deviceNo} placeholders */
    private String topicPattern = "{ns}/{deviceNo}/push/realtime";

    /** device status topic template */
    private String statusTopicPattern = "{ns}/{deviceNo}/push/status";

    /** realtime variable publish QoS */
    private int qos = 0;

    /** retain the latest realtime variable frame */
    private boolean retained = true;

    /** status publish QoS; status changes should be acknowledged */
    private int statusQos = 1;

    /** retain the latest status so newly opened detail pages receive it immediately */
    private boolean statusRetained = true;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }

    public String getTopicPattern() { return topicPattern; }
    public void setTopicPattern(String topicPattern) { this.topicPattern = topicPattern; }

    public String getStatusTopicPattern() { return statusTopicPattern; }
    public void setStatusTopicPattern(String statusTopicPattern) { this.statusTopicPattern = statusTopicPattern; }

    public int getQos() { return qos; }
    public void setQos(int qos) { this.qos = qos; }

    public boolean isRetained() { return retained; }
    public void setRetained(boolean retained) { this.retained = retained; }

    public int getStatusQos() { return statusQos; }
    public void setStatusQos(int statusQos) { this.statusQos = statusQos; }

    public boolean isStatusRetained() { return statusRetained; }
    public void setStatusRetained(boolean statusRetained) { this.statusRetained = statusRetained; }

    /** build the concrete topic for realtime variable data */
    public String buildTopic(String deptNo, String deviceNo)
    {
        return buildTopic(topicPattern, deptNo, deviceNo);
    }

    /** build the concrete topic for device status */
    public String buildStatusTopic(String deptNo, String deviceNo)
    {
        return buildTopic(statusTopicPattern, deptNo, deviceNo);
    }

    private String buildTopic(String pattern, String deptNo, String deviceNo)
    {
        if (deptNo == null || deptNo.trim().isEmpty())
        {
            throw new IllegalArgumentException("推送主题缺少组织编号 deptNo");
        }
        if (deviceNo == null || deviceNo.trim().isEmpty())
        {
            throw new IllegalArgumentException("推送主题缺少设备编号 deviceNo");
        }
        return pattern
                .replace("{ns}", namespace == null ? "" : namespace)
                .replace("{deptNo}", deptNo)
                .replace("{deviceNo}", deviceNo);
    }
}
