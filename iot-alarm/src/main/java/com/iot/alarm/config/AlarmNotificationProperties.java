package com.iot.alarm.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MQTT properties owned by the alarm domain.
 */
@Component
@ConfigurationProperties(prefix = "iot.alarm-notification")
public class AlarmNotificationProperties
{
    private boolean enabled = true;

    private String namespace = "nexushub";

    private String topicPattern = "{ns}/{deptNo}/{deviceNo}/push/alarm";

    private int qos = 1;

    /** Alarm edge events must not be retained or browsers will replay popups. */
    private boolean retained = false;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }

    public String getTopicPattern() { return topicPattern; }
    public void setTopicPattern(String topicPattern) { this.topicPattern = topicPattern; }

    public int getQos() { return qos; }
    public void setQos(int qos) { this.qos = qos; }

    public boolean isRetained() { return retained; }
    public void setRetained(boolean retained) { this.retained = retained; }

    public String buildTopic(String deptNo, String deviceNo)
    {
        if (deptNo == null || deptNo.trim().isEmpty())
        {
            throw new IllegalArgumentException("报警推送主题缺少组织编号 deptNo");
        }
        if (deviceNo == null || deviceNo.trim().isEmpty())
        {
            throw new IllegalArgumentException("报警推送主题缺少设备编号 deviceNo");
        }
        return topicPattern
                .replace("{ns}", namespace == null ? "" : namespace)
                .replace("{deptNo}", deptNo)
                .replace("{deviceNo}", deviceNo);
    }
}
