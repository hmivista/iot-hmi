package com.iot.data.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Storage configuration for device data.
 *
 * <pre>
 * iot:
 *   storage:
 *     realtime:
 *       redis-enabled: true      # write-through Redis hot cache for latest values
 *     history:
 *       type: mysql              # mysql | tsdb (pluggable history backend)
 *       retention-months: 12     # keep N months, older month partitions are dropped
 *       default-store-all: true  # when a variable has no storage strategy configured
 * </pre>
 *
 * @author iot
 */
@Component
@ConfigurationProperties(prefix = "iot.storage")
public class IotStorageProperties
{
    private Realtime realtime = new Realtime();

    private History history = new History();

    public Realtime getRealtime() { return realtime; }
    public void setRealtime(Realtime realtime) { this.realtime = realtime; }

    public History getHistory() { return history; }
    public void setHistory(History history) { this.history = history; }

    public static class Realtime
    {
        /** enable Redis write-through cache for the latest value */
        private boolean redisEnabled = true;

        public boolean isRedisEnabled() { return redisEnabled; }
        public void setRedisEnabled(boolean redisEnabled) { this.redisEnabled = redisEnabled; }
    }

    public static class History
    {
        /** history backend type: mysql | tsdb */
        private String type = "mysql";

        /** months of history to keep; older monthly partitions are dropped */
        private int retentionMonths = 12;

        /** when a variable has no storage strategy flags set, store every sample */
        private boolean defaultStoreAll = true;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public int getRetentionMonths() { return retentionMonths; }
        public void setRetentionMonths(int retentionMonths) { this.retentionMonths = retentionMonths; }

        public boolean isDefaultStoreAll() { return defaultStoreAll; }
        public void setDefaultStoreAll(boolean defaultStoreAll) { this.defaultStoreAll = defaultStoreAll; }
    }
}
