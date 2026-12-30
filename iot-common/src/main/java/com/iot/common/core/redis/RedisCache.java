package com.iot.common.core.redis;

import com.iot.common.core.tenant.TenantContext;
import com.iot.common.core.tenant.TenantProperties;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Redis 公共封装：租户业务 key 自动隔离，平台级 key 走公共白名单。 */
@Component
public class RedisCache
{
    @Resource public RedisTemplate redisTemplate;
    @Resource private TenantProperties tenantProperties;

    private static final String[] PUBLIC_PREFIXES = {
            "login_tokens:", "captcha_codes:", "pwd_err_cnt:", "rate_limit:",
            "repeat_submit:", "tenant:sync"
    };

    private String key(String key)
    {
        if (key == null)
        {
            return null;
        }
        String prefix = tenantKeyPrefix();
        if (prefix == null || isPublic(key) || key.startsWith(prefix))
        {
            return key;
        }
        return prefix + key;
    }

    /**
     * Returns the current tenant's Redis namespace. Keeping this in one place
     * makes operations that receive a key returned by {@link #keys(String)}
     * idempotent. Those keys already contain the namespace prefix.
     */
    private String tenantKeyPrefix()
    {
        if (!tenantProperties.getRedis().isEnabled())
        {
            return null;
        }
        String deptNo = TenantContext.getDeptNo();
        return deptNo == null || deptNo.trim().isEmpty() ? null : "t" + deptNo + ":";
    }

    private boolean isPublic(String key)
    {
        if (key == null) return false;
        for (String prefix : PUBLIC_PREFIXES)
        {
            if (key.startsWith(prefix)) return true;
        }
        return false;
    }

    public <T> void setCacheObject(final String key, final T value)
    {
        redisTemplate.opsForValue().set(key(key), value);
    }

    public <T> void setCacheObject(final String key, final T value, final Long timeout, final TimeUnit timeUnit)
    {
        redisTemplate.opsForValue().set(key(key), value, timeout, timeUnit);
    }

    public <T> void setCacheObject(final String key, final T value, final int timeout, final TimeUnit timeUnit)
    {
        redisTemplate.opsForValue().set(key(key), value, (long) timeout, timeUnit);
    }

    public boolean expire(final String key, final long timeout)
    {
        return expire(key, timeout, TimeUnit.SECONDS);
    }

    public boolean expire(final String key, final long timeout, final TimeUnit unit)
    {
        return redisTemplate.expire(key(key), timeout, unit);
    }

    public boolean expireAt(final String key, final java.util.Date date)
    {
        return redisTemplate.expireAt(key(key), date);
    }

    public <T> T getCacheObject(final String key)
    {
        ValueOperations<String, T> operation = redisTemplate.opsForValue();
        return operation.get(key(key));
    }

    /** Atomically replaces a value and returns the value that was previously stored. */
    public <T> T getAndSetCacheObject(final String key, final T value)
    {
        ValueOperations<String, T> operation = redisTemplate.opsForValue();
        return operation.getAndSet(key(key), value);
    }

    public boolean deleteObject(final String key)
    {
        return redisTemplate.delete(key(key));
    }

    public long deleteObject(final Collection collection)
    {
        if (collection == null || collection.isEmpty())
        {
            return 0L;
        }
        List keys = new ArrayList();
        for (Object item : collection)
        {
            keys.add(key(String.valueOf(item)));
        }
        return redisTemplate.delete(keys);
    }

    public <T> long setCacheList(final String key, final List<T> dataList)
    {
        String actualKey = key(key);
        Long count = redisTemplate.opsForList().rightPushAll(actualKey, dataList);
        return count == null ? 0 : count;
    }

    public <T> List<T> getCacheList(final String key)
    {
        return redisTemplate.opsForList().range(key(key), 0, -1);
    }

    public <T> long setCacheSet(final String key, final Set<T> dataSet)
    {
        Long count = redisTemplate.opsForSet().add(key(key), dataSet.toArray());
        return count == null ? 0 : count;
    }

    public <T> Set<T> getCacheSet(final String key)
    {
        return redisTemplate.opsForSet().members(key(key));
    }

    public <T> void setCacheMap(final String key, final Map<String, T> dataMap)
    {
        if (dataMap != null)
        {
            redisTemplate.opsForHash().putAll(key(key), dataMap);
        }
    }

    public <T> Map<String, T> getCacheMap(final String key)
    {
        return redisTemplate.opsForHash().entries(key(key));
    }

    public <T> void setCacheMapValue(final String key, final String hKey, final T value)
    {
        redisTemplate.opsForHash().put(key(key), hKey, value);
    }

    public <T> T getCacheMapValue(final String key, final String hKey)
    {
        HashOperations<String, String, T> opsForHash = redisTemplate.opsForHash();
        return opsForHash.get(key(key), hKey);
    }

    public <T> List<T> getMultiCacheMapValue(final String key, final Set<Object> hKeys)
    {
        return redisTemplate.opsForHash().multiGet(key(key), hKeys);
    }

    /** 使用 SCAN，禁止在共享 Redis 上执行 KEYS。 */
    public Collection<String> keys(final String pattern)
    {
        String actualPattern = key(pattern);
        Set<String> result = new LinkedHashSet<>();
        redisTemplate.execute((RedisCallback<Void>) connection -> {
            ScanOptions options = ScanOptions.scanOptions().match(actualPattern).count(1000).build();
            RedisSerializer<String> serializer = redisTemplate.getStringSerializer();
            try (Cursor<byte[]> cursor = connection.scan(options))
            {
                while (cursor.hasNext())
                {
                    result.add(serializer.deserialize(cursor.next()));
                }
            }
            return null;
        });
        return result;
    }

    public long getKeyTTL(final String key)
    {
        return redisTemplate.getExpire(key(key));
    }

    public boolean hasKey(final String key)
    {
        return redisTemplate.hasKey(key(key));
    }

    public long increment(final String key)
    {
        return redisTemplate.opsForValue().increment(key(key));
    }

    public long decrement(final String key)
    {
        return redisTemplate.opsForValue().decrement(key(key));
    }

    public <T> long addToSet(final String key, final T... values)
    {
        return redisTemplate.opsForSet().add(key(key), values);
    }

    public long removeFromSet(final String key, final Object... values)
    {
        return redisTemplate.opsForSet().remove(key(key), values);
    }

    public <T> boolean isMemberOfSet(final String key, final T value)
    {
        return redisTemplate.opsForSet().isMember(key(key), value);
    }

    public <T> long addToListLeft(final String key, final T value)
    {
        return redisTemplate.opsForList().leftPush(key(key), value);
    }

    public <T> T popFromListRight(final String key)
    {
        return (T) redisTemplate.opsForList().rightPop(key(key));
    }

    public <T> long addToSortedSet(final String key, final T value, final double score)
    {
        Boolean added = redisTemplate.opsForZSet().add(key(key), value, score);
        return added != null && added ? 1L : 0L;
    }

    public <T> Set<T> getFromSortedSetByScore(final String key, final double min, final double max)
    {
        return redisTemplate.opsForZSet().rangeByScore(key(key), min, max);
    }

    public <T> List<T> getCacheListByRange(final String key, final long start, final long end)
    {
        return redisTemplate.opsForList().range(key(key), start, end);
    }

    public long increment(final String key, final long delta)
    {
        return redisTemplate.opsForValue().increment(key(key), delta);
    }

    public long decrement(final String key, final long delta)
    {
        return redisTemplate.opsForValue().decrement(key(key), delta);
    }

    public boolean deleteFromMap(final String key, final String... hashKeys)
    {
        redisTemplate.opsForHash().delete(key(key), (Object[]) hashKeys);
        return true;
    }

    public boolean containsKey(final String key)
    {
        return redisTemplate.hasKey(key(key));
    }

    public long getExpire(final String key)
    {
        return redisTemplate.getExpire(key(key));
    }

    public void removeCacheMapValue(final String key, final String hKey)
    {
        redisTemplate.opsForHash().delete(key(key), hKey);
    }
}
