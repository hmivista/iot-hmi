package com.iot.data.service.impl;

import com.iot.data.config.IotStorageProperties;
import com.iot.data.mapper.IotDeviceHistoryMapper;
import com.iot.data.service.DevicePointValue;
import com.iot.data.service.HistoryQuery;
import com.iot.data.service.HistorySample;
import com.iot.data.service.HistoryStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * MySQL history backend: one table per device (iot_device_history_{deviceNo}),
 * range-partitioned by month on {@code ts}.
 *
 * <p>Tables and monthly partitions are created lazily and idempotently at write
 * time. A MAXVALUE catch-all partition guarantees writes never fail because a
 * month partition has not been split out yet. Retention is enforced by dropping
 * partitions older than the configured window.</p>
 *
 * <p>Active when {@code iot.storage.history.type=mysql} (the default).</p>
 *
 * @author iot
 */
@Component
@ConditionalOnProperty(prefix = "iot.storage.history", name = "type", havingValue = "mysql", matchIfMissing = true)
public class MysqlHistoryStore implements HistoryStore
{
    private static final Logger log = LoggerFactory.getLogger(MysqlHistoryStore.class);

    private static final String TABLE_PREFIX = "iot_device_history_";

    /** strict whitelist for device no to keep it safe as a table-name suffix */
    private static final Pattern DEVICE_NO_PATTERN = Pattern.compile("^[A-Za-z0-9_]{1,50}$");

    private static final Pattern MONTH_PARTITION_PATTERN = Pattern.compile("^p(\\d{6})$");

    @Resource
    private IotDeviceHistoryMapper historyMapper;

    @Resource
    private IotStorageProperties storageProperties;

    /** tables already ensured to exist */
    private final Set<String> ensuredTables = ConcurrentHashMap.newKeySet();

    /** table+month already ensured to have a partition */
    private final Set<String> ensuredMonths = ConcurrentHashMap.newKeySet();

    @Override
    public void save(String deviceNo, Long deviceId, List<DevicePointValue> values)
    {
        if (values == null || values.isEmpty())
        {
            return;
        }
        String table = tableName(deviceNo);
        if (table == null)
        {
            log.warn("skip history save, illegal deviceNo={}", deviceNo);
            return;
        }
        Date ts = values.get(0).getTs();
        if (ts == null)
        {
            ts = new Date();
        }
        try
        {
            ensureReady(table, ts);
            historyMapper.insertBatch(table, deviceId, values);
        }
        catch (Exception e)
        {
            log.error("insert history failed: table={}, size={}, reason={}", table, values.size(), e.getMessage(), e);
        }
    }

    @Override
    public Date findLatestTimestamp(String deviceNo, String dataIdentifier)
    {
        String table = tableName(deviceNo);
        if (table == null || dataIdentifier == null)
        {
            return null;
        }
        try
        {
            if (historyMapper.existsTable(table) <= 0)
            {
                return null;
            }
            return historyMapper.selectLatestTimestamp(table, dataIdentifier);
        }
        catch (Exception e)
        {
            log.warn("query latest history timestamp failed: table={}, identifier={}, reason={}",
                    table, dataIdentifier, e.getMessage());
            return null;
        }
    }

    @Override
    public List<HistorySample> query(HistoryQuery query)
    {
        if (query == null)
        {
            return Collections.emptyList();
        }
        String table = tableName(query.getDeviceNo());
        if (table == null)
        {
            return Collections.emptyList();
        }
        try
        {
            if (historyMapper.existsTable(table) <= 0)
            {
                return Collections.emptyList();
            }
            Integer interval = query.getIntervalSeconds();
            if (interval != null && interval > 0)
            {
                // 后端按时间分桶聚合，保证每个变量返回点数有上界
                return historyMapper.selectHistoryAggregated(table, query.getIdentifiers(),
                        query.getBegin(), query.getEnd(), interval);
            }
            return historyMapper.selectHistory(table, query.getIdentifiers(),
                    query.getBegin(), query.getEnd(), query.getLimit());
        }
        catch (Exception e)
        {
            log.error("query history failed: table={}, reason={}", table, e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    @Override
    public void purgeExpired()
    {
        int retention = storageProperties.getHistory().getRetentionMonths();
        if (retention <= 0)
        {
            return;
        }
        int cutoff = Integer.parseInt(YearMonth.now().minusMonths(retention).toString().replace("-", ""));
        List<String> tables;
        try
        {
            tables = historyMapper.selectHistoryTables(TABLE_PREFIX + "%");
        }
        catch (Exception e)
        {
            log.error("list history tables failed: {}", e.getMessage(), e);
            return;
        }
        for (String table : tables)
        {
            try
            {
                for (String partName : historyMapper.selectPartitionNames(table))
                {
                    java.util.regex.Matcher m = MONTH_PARTITION_PATTERN.matcher(partName);
                    if (!m.matches())
                    {
                        continue;
                    }
                    int month = Integer.parseInt(m.group(1));
                    if (month < cutoff)
                    {
                        historyMapper.dropPartition(table, partName);
                        ensuredMonths.remove(table + "#" + partName);
                        log.info("dropped expired history partition: table={}, partition={}", table, partName);
                    }
                }
            }
            catch (Exception e)
            {
                log.warn("purge partitions failed: table={}, reason={}", table, e.getMessage());
            }
        }
    }

    private void ensureReady(String table, Date ts)
    {
        LocalDate date = toLocalDate(ts);
        String partName = "p" + date.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMM"));
        String boundaryDate = date.withDayOfMonth(1).plusMonths(1).toString();

        if (!ensuredTables.contains(table))
        {
            synchronized (ensuredTables)
            {
                if (!ensuredTables.contains(table))
                {
                    if (historyMapper.existsTable(table) <= 0)
                    {
                        historyMapper.createTable(table, partName, boundaryDate);
                        log.info("created history table: {} (first partition {})", table, partName);
                    }
                    ensuredTables.add(table);
                    ensuredMonths.add(table + "#" + partName);
                }
            }
        }

        String monthKey = table + "#" + partName;
        if (!ensuredMonths.contains(monthKey))
        {
            synchronized (ensuredMonths)
            {
                if (!ensuredMonths.contains(monthKey))
                {
                    try
                    {
                        if (historyMapper.partitionExists(table, partName) <= 0)
                        {
                            historyMapper.addPartition(table, partName, boundaryDate);
                            log.info("added history partition: table={}, partition={}", table, partName);
                        }
                    }
                    catch (Exception e)
                    {
                        // non-fatal: the MAXVALUE catch-all still accepts the row
                        log.debug("add partition skipped: table={}, partition={}, reason={}", table, partName, e.getMessage());
                    }
                    ensuredMonths.add(monthKey);
                }
            }
        }
    }

    private String tableName(String deviceNo)
    {
        if (deviceNo == null || !DEVICE_NO_PATTERN.matcher(deviceNo).matches())
        {
            return null;
        }
        return TABLE_PREFIX + deviceNo;
    }

    private LocalDate toLocalDate(Date date)
    {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
