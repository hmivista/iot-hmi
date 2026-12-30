package com.iot.data.service;

import java.util.Date;
import java.util.List;

/**
 * Pluggable history (time-series) storage backend.
 *
 * <p>The default implementation stores data in per-device MySQL tables with
 * monthly partitions. A time-series database implementation can be swapped in
 * via {@code iot.storage.history.type} without touching callers. Callers depend
 * only on the storage-neutral {@link HistorySample} / {@link HistoryQuery}.</p>
 *
 * @author iot
 */
public interface HistoryStore
{
    /**
     * Persist a batch of samples for a device.
     *
     * @param deviceNo  device no (used to resolve the physical table/subtable)
     * @param deviceId  device id
     * @param values    parsed samples sharing the same sample time
     */
    void save(String deviceNo, Long deviceId, List<DevicePointValue> values);

    /**
     * Return the latest persisted sample time for one variable.
     *
     * @return latest timestamp, or {@code null} when no sample exists
     */
    Date findLatestTimestamp(String deviceNo, String dataIdentifier);

    /**
     * Query samples for a time range.
     *
     * @param query storage-neutral query request
     * @return samples ordered by time ascending
     */
    List<HistorySample> query(HistoryQuery query);

    /** drop history older than the configured retention window */
    void purgeExpired();
}
