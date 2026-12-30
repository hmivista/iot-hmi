package com.iot.data.service.impl;

import com.iot.data.service.DevicePointValue;
import com.iot.data.service.HistoryQuery;
import com.iot.data.service.HistorySample;
import com.iot.data.service.HistoryStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Placeholder time-series database history backend.
 *
 * <p>Reserved for a future migration to TDengine / InfluxDB / TimescaleDB, etc.
 * Because the per-device MySQL model already maps 1:1 to a TSDB "one device =
 * one subtable" model, switching only requires implementing this class and
 * setting {@code iot.storage.history.type=tsdb}.</p>
 *
 * <p>Active only when {@code iot.storage.history.type=tsdb}.</p>
 *
 * @author iot
 */
@Component
@ConditionalOnProperty(prefix = "iot.storage.history", name = "type", havingValue = "tsdb")
public class TsdbHistoryStore implements HistoryStore
{
    private static final Logger log = LoggerFactory.getLogger(TsdbHistoryStore.class);

    public TsdbHistoryStore()
    {
        log.warn("TsdbHistoryStore is active but not implemented yet; history writes are dropped. "
                + "Implement this class before setting iot.storage.history.type=tsdb in production.");
    }

    @Override
    public void save(String deviceNo, Long deviceId, List<DevicePointValue> values)
    {
        // TODO: write to the time-series database
    }

    @Override
    public Date findLatestTimestamp(String deviceNo, String dataIdentifier)
    {
        // TODO: query the time-series database
        return null;
    }

    @Override
    public List<HistorySample> query(HistoryQuery query)
    {
        // TODO: query the time-series database
        return Collections.emptyList();
    }

    @Override
    public void purgeExpired()
    {
        // TODO: TSDB usually manages retention natively (keep/TTL)
    }
}
