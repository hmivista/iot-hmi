package com.iot.data.service;

import com.iot.common.core.redis.RedisCache;
import com.iot.data.config.IotStorageProperties;
import com.iot.data.domain.IotDeviceRealtime;
import com.iot.data.mapper.IotDeviceRealtimeMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Latest-value store for device variables.
 *
 * <p>Write-through design: the latest value is written to MySQL
 * (iot_device_realtime, source of truth) and, when enabled, mirrored to a Redis
 * hash for hot reads (SCADA runtime, change detection).</p>
 *
 * @author iot
 */
@Component
public class RealtimeStore
{
    private static final Logger log = LoggerFactory.getLogger(RealtimeStore.class);

    private static final String REDIS_KEY_PREFIX = "iot:realtime:";

    /**
     * MySQL may deadlock concurrent multi-row upserts for the same device.
     * Stable identifier ordering plus striped per-device locking prevents the
     * common case without keeping one lock object forever for every device.
     */
    private static final int WRITE_LOCK_STRIPES = 128;
    private static final int MAX_UPSERT_ATTEMPTS = 3;
    private static final long INITIAL_RETRY_BACKOFF_MS = 25L;
    private static final ReentrantLock[] DEVICE_WRITE_LOCKS = createWriteLocks();

    @Resource
    private IotDeviceRealtimeMapper realtimeMapper;

    @Resource
    private RedisCache redisCache;

    @Resource
    private IotStorageProperties storageProperties;

    /** latest values of a device (authoritative read from MySQL) */
    public List<IotDeviceRealtime> list(Long deviceId)
    {
        if (deviceId == null)
        {
            return Collections.emptyList();
        }
        return realtimeMapper.selectByDeviceId(deviceId);
    }

    /**
     * 只取指定变量标识的实时值，供设备变量概览按页查询使用。
     *
     * @param deviceId    设备 ID
     * @param identifiers 变量标识列表；为空时返回空列表，不触发 SQL
     */
    public List<IotDeviceRealtime> listByDeviceAndIdentifiers(Long deviceId, List<String> identifiers)
    {
        if (deviceId == null || identifiers == null || identifiers.isEmpty())
        {
            return Collections.emptyList();
        }
        return realtimeMapper.selectByDeviceAndIdentifiers(deviceId, identifiers);
    }

    /**
     * Previous raw values keyed by identifier, used for change detection.
     * Reads from Redis when enabled, falling back to MySQL.
     */
    public Map<String, String> getRawValues(Long deviceId)
    {
        if (deviceId == null)
        {
            return Collections.emptyMap();
        }
        if (storageProperties.getRealtime().isRedisEnabled())
        {
            try
            {
                Map<String, String> cached = redisCache.getCacheMap(redisKey(deviceId));
                if (cached != null && !cached.isEmpty())
                {
                    return cached;
                }
            }
            catch (Exception e)
            {
                log.warn("read realtime cache failed, fallback to db: deviceId={}, reason={}", deviceId, e.getMessage());
            }
        }
        Map<String, String> result = new HashMap<>();
        for (IotDeviceRealtime item : realtimeMapper.selectByDeviceId(deviceId))
        {
            result.put(item.getDataIdentifier(), item.getCurrentValue());
        }
        return result;
    }

    /**
     * Write a batch of latest values (MySQL upsert + Redis mirror).
     *
     * @return true only when MySQL persistence succeeded
     */
    public boolean save(Long deviceId, List<DevicePointValue> values)
    {
        if (deviceId == null || values == null || values.isEmpty())
        {
            return false;
        }
        List<IotDeviceRealtime> rows = buildRows(deviceId, values);
        if (rows.isEmpty())
        {
            return false;
        }

        boolean persisted = upsertWithRetry(deviceId, rows);
        // MySQL is the source of truth. Never advance the cache if persistence
        // failed, otherwise subsequent alarm/change reads can observe data that
        // was never committed.
        if (persisted && storageProperties.getRealtime().isRedisEnabled())
        {
            mirrorRowsToRedis(deviceId, rows);
        }
        return persisted;
    }

    private List<IotDeviceRealtime> buildRows(Long deviceId, List<DevicePointValue> values)
    {
        Date now = new Date();
        // Deduplicate one batch and retain the last value for each identifier.
        Map<String, IotDeviceRealtime> rowsByIdentifier = new LinkedHashMap<>();
        for (DevicePointValue value : values)
        {
            if (value == null || value.getDataIdentifier() == null || value.getDataIdentifier().trim().isEmpty())
            {
                continue;
            }
            IotDeviceRealtime row = new IotDeviceRealtime();
            row.setDeviceId(deviceId);
            row.setDataIdentifier(value.getDataIdentifier());
            row.setVarName(value.getVarName());
            row.setCurrentValue(value.getRawValue());
            row.setQuality(value.getQuality());
            row.setUpdateTime(value.getTs() != null ? value.getTs() : now);
            row.setCreateTime(now);
            rowsByIdentifier.put(row.getDataIdentifier(), row);
        }
        List<IotDeviceRealtime> rows = new ArrayList<>(rowsByIdentifier.values());
        // All concurrent batches acquire unique-index locks in this exact order.
        rows.sort(Comparator.comparing(IotDeviceRealtime::getDataIdentifier));
        return rows;
    }

    private boolean upsertWithRetry(Long deviceId, List<IotDeviceRealtime> rows)
    {
        ReentrantLock lock = writeLock(deviceId);
        lock.lock();
        try
        {
            for (int attempt = 1; attempt <= MAX_UPSERT_ATTEMPTS; attempt++)
            {
                try
                {
                    realtimeMapper.upsertBatch(rows);
                    return true;
                }
                catch (Exception e)
                {
                    if (!isDeadlock(e) || attempt == MAX_UPSERT_ATTEMPTS)
                    {
                        log.error("upsert realtime failed: deviceId={}, size={}, attempt={}, reason={}",
                                deviceId, rows.size(), attempt, e.getMessage(), e);
                        return false;
                    }
                    long backoffMs = INITIAL_RETRY_BACKOFF_MS * attempt;
                    log.warn("realtime upsert deadlock, retrying: deviceId={}, size={}, attempt={}, backoffMs={}",
                            deviceId, rows.size(), attempt, backoffMs);
                    if (!sleepBackoff(backoffMs))
                    {
                        return false;
                    }
                }
            }
            return false;
        }
        finally
        {
            lock.unlock();
        }
    }

    private void mirrorRowsToRedis(Long deviceId, List<IotDeviceRealtime> rows)
    {
        try
        {
            String key = redisKey(deviceId);
            Map<String, String> fields = new LinkedHashMap<>(rows.size());
            for (IotDeviceRealtime row : rows)
            {
                if (row == null || row.getDataIdentifier() == null)
                {
                    continue;
                }
                fields.put(row.getDataIdentifier(), row.getCurrentValue());
            }
            if (!fields.isEmpty())
            {
                // One HMSET/putAll round-trip instead of N sequential HSET calls.
                redisCache.setCacheMap(key, fields);
            }
        }
        catch (Exception e)
        {
            log.warn("mirror realtime to redis failed: deviceId={}, reason={}", deviceId, e.getMessage());
        }
    }

    private boolean isDeadlock(Throwable error)
    {
        Throwable current = error;
        while (current != null)
        {
            if (current instanceof SQLException)
            {
                SQLException sqlException = (SQLException) current;
                if (sqlException.getErrorCode() == 1213 || "40001".equals(sqlException.getSQLState()))
                {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    private boolean sleepBackoff(long backoffMs)
    {
        try
        {
            Thread.sleep(backoffMs);
            return true;
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            log.warn("realtime upsert retry interrupted");
            return false;
        }
    }

    private ReentrantLock writeLock(Long deviceId)
    {
        int hash = deviceId == null ? 0 : deviceId.hashCode();
        return DEVICE_WRITE_LOCKS[(hash & Integer.MAX_VALUE) % WRITE_LOCK_STRIPES];
    }

    private static ReentrantLock[] createWriteLocks()
    {
        ReentrantLock[] locks = new ReentrantLock[WRITE_LOCK_STRIPES];
        for (int i = 0; i < WRITE_LOCK_STRIPES; i++)
        {
            locks[i] = new ReentrantLock();
        }
        return locks;
    }

    /** clear cached latest values of a device */
    public void evict(Long deviceId)
    {
        if (deviceId == null)
        {
            return;
        }
        try
        {
            redisCache.deleteObject(redisKey(deviceId));
        }
        catch (Exception e)
        {
            log.warn("evict realtime cache failed: deviceId={}, reason={}", deviceId, e.getMessage());
        }
    }

    private String redisKey(Long deviceId)
    {
        return REDIS_KEY_PREFIX + deviceId;
    }
}
