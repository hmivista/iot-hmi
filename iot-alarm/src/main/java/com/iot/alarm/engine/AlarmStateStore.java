package com.iot.alarm.engine;

import com.iot.common.core.redis.RedisCache;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * Persists per-rule alarm active state in Redis (edge-trigger support).
 */
@Component
public class AlarmStateStore
{
    private static final String KEY_PREFIX = "iot:alarm:state:";
    private static final String ALARMING = "ALARMING";
    private static final String NORMAL = "NORMAL";
    private static final int TTL_DAYS = 30;

    @Resource
    private RedisCache redisCache;

    public boolean isAlarming(Long ruleId)
    {
        if (ruleId == null)
        {
            return false;
        }
        String state = redisCache.getCacheObject(key(ruleId));
        return ALARMING.equals(state);
    }

    /**
     * Transition to ALARMING only when the rule is not already alarming.
     *
     * @return true if this call performed the NORMAL/absent → ALARMING edge
     */
    public boolean tryMarkAlarming(Long ruleId)
    {
        if (ruleId == null)
        {
            return false;
        }
        Object previous = redisCache.getAndSetCacheObject(key(ruleId), ALARMING);
        redisCache.expire(key(ruleId), TTL_DAYS, TimeUnit.DAYS);
        return !ALARMING.equals(previous);
    }

    public void markAlarming(Long ruleId)
    {
        writeState(ruleId, ALARMING);
    }

    public void markNormal(Long ruleId)
    {
        writeState(ruleId, NORMAL);
    }

    public void clear(Long ruleId)
    {
        if (ruleId == null)
        {
            return;
        }
        redisCache.deleteObject(key(ruleId));
    }

    private void writeState(Long ruleId, String state)
    {
        if (ruleId == null)
        {
            return;
        }
        redisCache.setCacheObject(key(ruleId), state, TTL_DAYS, TimeUnit.DAYS);
    }

    private String key(Long ruleId)
    {
        return KEY_PREFIX + ruleId;
    }
}
