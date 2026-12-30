package com.iot.alarm.engine;

import com.iot.alarm.domain.AlarmRule;
import com.iot.alarm.mapper.AlarmRuleMapper;
import com.iot.common.core.mqtt.DeviceRealtimeUpdateListener;
import com.iot.common.core.tenant.TenantContext;
import com.iot.device.domain.IotDevice;
import com.iot.device.mapper.IotDeviceMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Evaluates enabled alarm rules when device realtime values change.
 *
 * <p>Edge-triggered: alarm fires once when conditions become true, recovery fires
 * once when conditions become false after an active alarm.</p>
 */
@Component
public class AlarmRuleEvaluator implements DeviceRealtimeUpdateListener
{
    private static final Logger log = LoggerFactory.getLogger(AlarmRuleEvaluator.class);

    private static final long RULE_CACHE_TTL_MS = 30_000L;

    private static final long DEVICE_CACHE_TTL_MS = 30_000L;

    private static final int EVALUATION_LOCK_STRIPES = 128;

    private static final ReentrantLock[] EVALUATION_LOCKS = createEvaluationLocks();

    @Resource
    private AlarmRuleMapper alarmRuleMapper;

    @Resource
    private IotDeviceMapper deviceMapper;

    @Resource
    private AlarmStateStore alarmStateStore;

    @Resource
    private AlarmEventPublisher alarmEventPublisher;

    @Resource
    private AlarmActionExecutor alarmActionExecutor;

    private final Map<String, RuleCacheEntry> ruleCache = new ConcurrentHashMap<>();

    private final Map<String, DeviceCacheEntry> deviceCache = new ConcurrentHashMap<>();

    @Override
    public void onRealtimeUpdated(String deviceNo, Long deviceId,
            Map<String, String> values, Date timestamp)
    {
        if (deviceNo == null || values == null || values.isEmpty())
        {
            return;
        }
        try
        {
            List<AlarmRule> rules = loadEnabledRules(deviceNo);
            if (rules.isEmpty())
            {
                return;
            }
            IotDevice device = loadDevice(deviceNo);
            if (device == null)
            {
                return;
            }
            Date eventTime = timestamp == null ? new Date() : timestamp;
            for (AlarmRule rule : rules)
            {
                evaluateRule(rule, device, values, eventTime);
            }
        }
        catch (Exception e)
        {
            // never break uplink ingestion
            log.warn("alarm evaluation failed: deviceNo={}, reason={}", deviceNo, e.getMessage());
        }
    }

    private void evaluateRule(AlarmRule rule, IotDevice device, Map<String, String> values, Date eventTime)
    {
        if (rule == null || rule.getId() == null)
        {
            return;
        }
        ReentrantLock lock = evaluationLock(rule.getId());
        lock.lock();
        try
        {
            evaluateRuleLocked(rule, device, values, eventTime);
        }
        finally
        {
            lock.unlock();
        }
    }

    private void evaluateRuleLocked(AlarmRule rule, IotDevice device,
            Map<String, String> values, Date eventTime)
    {
        if (!AlarmScheduleMatcher.isEffective(rule, eventTime))
        {
            // Leaving the effective window closes any active edge. This avoids
            // a stale ALARMING state suppressing the next valid-window trigger.
            recoverIfActive(rule, device, values, eventTime, "schedule ended");
            return;
        }

        AlarmMatchResult match = AlarmConditionMatcher.evaluate(
                rule.getAlarmRuleConditions(), rule.getCombinationType(), values);

        // Incomplete snapshots must not flap the edge (repeat alarm popups).
        if (match == AlarmMatchResult.INCONCLUSIVE)
        {
            return;
        }

        if (match == AlarmMatchResult.MATCHED)
        {
            // Already alarming: keep waiting for a clear recovery edge.
            if (!alarmStateStore.tryMarkAlarming(rule.getId()))
            {
                return;
            }
            // alarmStatus: 1 means platform alarm popup/push is enabled
            if (isEnabled(rule.getAlarmStatus()))
            {
                log.info("alarm triggered: ruleId={}, ruleName={}, deviceId={}, deviceNo={}, level={}",
                        rule.getId(), rule.getName(), device.getDeviceId(), device.getDeviceNo(), rule.getAlarmLevel());
                alarmEventPublisher.publishAlarm(rule, device, values, eventTime);
            }
            if (isEnabled(rule.getTriggerActionStatus()))
            {
                alarmActionExecutor.execute(rule.getTriggerActions(), device, values);
            }
            return;
        }

        // NOT_MATCHED — only recover when currently ALARMING
        if (!alarmStateStore.isAlarming(rule.getId()))
        {
            return;
        }

        recover(rule, device, values, eventTime, "conditions cleared");
    }

    private void recoverIfActive(AlarmRule rule, IotDevice device,
            Map<String, String> values, Date eventTime, String reason)
    {
        if (alarmStateStore.isAlarming(rule.getId()))
        {
            recover(rule, device, values, eventTime, reason);
        }
    }

    private void recover(AlarmRule rule, IotDevice device,
            Map<String, String> values, Date eventTime, String reason)
    {
        if (isEnabled(rule.getAlarmStatus()))
        {
            log.info("alarm recovered: ruleId={}, ruleName={}, deviceId={}, deviceNo={}, reason={}",
                    rule.getId(), rule.getName(), device.getDeviceId(), device.getDeviceNo(), reason);
            alarmEventPublisher.publishRecovery(rule, device, values, eventTime);
        }
        alarmStateStore.markNormal(rule.getId());
        if (isEnabled(rule.getRecoveryActionStatus()))
        {
            alarmActionExecutor.execute(rule.getRecoveryActions(), device, values);
        }
    }

    /** A status/switch column is treated as on only when it equals 1. */
    private static boolean isEnabled(Integer flag)
    {
        return flag != null && flag == 1;
    }

    private ReentrantLock evaluationLock(Long ruleId)
    {
        int hash = ruleId == null ? 0 : ruleId.hashCode();
        return EVALUATION_LOCKS[(hash & Integer.MAX_VALUE) % EVALUATION_LOCK_STRIPES];
    }

    private static ReentrantLock[] createEvaluationLocks()
    {
        ReentrantLock[] locks = new ReentrantLock[EVALUATION_LOCK_STRIPES];
        for (int i = 0; i < EVALUATION_LOCK_STRIPES; i++)
        {
            locks[i] = new ReentrantLock();
        }
        return locks;
    }

    private List<AlarmRule> loadEnabledRules(String deviceNo)
    {
        long now = System.currentTimeMillis();
        String cacheKey = tenantCacheKey(deviceNo);
        RuleCacheEntry cached = ruleCache.get(cacheKey);
        if (cached != null && now - cached.loadedAtMs < RULE_CACHE_TTL_MS)
        {
            return cached.rules;
        }
        List<AlarmRule> rules = alarmRuleMapper.selectEnabledRulesByDeviceNo(deviceNo);
        if (rules == null)
        {
            rules = Collections.emptyList();
        }
        ruleCache.put(cacheKey, new RuleCacheEntry(rules, now));
        return rules;
    }

    /**
     * Resolve the device for enrichment, cached briefly so a high message rate
     * does not issue one device query per uplink. Only devices that already
     * have enabled rules reach this point.
     */
    private IotDevice loadDevice(String deviceNo)
    {
        String cacheKey = tenantCacheKey(deviceNo);
        long now = System.currentTimeMillis();
        DeviceCacheEntry cached = deviceCache.get(cacheKey);
        if (cached != null && now - cached.loadedAtMs < DEVICE_CACHE_TTL_MS)
        {
            return cached.device;
        }
        IotDevice device = deviceMapper.selectIotDeviceByDeviceNo(deviceNo);
        if (device != null)
        {
            deviceCache.put(cacheKey, new DeviceCacheEntry(device, now));
        }
        return device;
    }

    /** Invalidate cached rules after CRUD so edits take effect quickly. */
    public void invalidateCache()
    {
        ruleCache.clear();
        AlarmConditionMatcher.clearParsedCache();
    }

    public void invalidateCache(String deviceNo)
    {
        if (deviceNo != null)
        {
            ruleCache.remove(tenantCacheKey(deviceNo));
        }
    }

    private String tenantCacheKey(String value)
    {
        String deptNo = TenantContext.getDeptNo();
        return (deptNo == null ? "_platform" : deptNo) + ":" + value;
    }

    private static final class RuleCacheEntry
    {
        private final List<AlarmRule> rules;
        private final long loadedAtMs;

        private RuleCacheEntry(List<AlarmRule> rules, long loadedAtMs)
        {
            this.rules = rules;
            this.loadedAtMs = loadedAtMs;
        }
    }

    private static final class DeviceCacheEntry
    {
        private final IotDevice device;
        private final long loadedAtMs;

        private DeviceCacheEntry(IotDevice device, long loadedAtMs)
        {
            this.device = device;
            this.loadedAtMs = loadedAtMs;
        }
    }
}
