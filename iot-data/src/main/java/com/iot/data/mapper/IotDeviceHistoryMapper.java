package com.iot.data.mapper;

import com.iot.data.service.DevicePointValue;
import com.iot.data.service.HistorySample;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * Mapper for per-device history tables (iot_device_history_{deviceNo}).
 *
 * <p>The table name is interpolated via ${table}. Callers MUST validate the
 * device no against a strict whitelist before calling to avoid SQL injection.</p>
 *
 * @author iot
 */
public interface IotDeviceHistoryMapper
{
    /** 1 if the table exists in the current schema, else 0 */
    int existsTable(@Param("table") String table);

    /** create the history table with the first monthly partition + a MAXVALUE catch-all */
    void createTable(@Param("table") String table,
                     @Param("partName") String partName,
                     @Param("boundaryDate") String boundaryDate);

    /** 1 if a named partition exists on the table, else 0 */
    int partitionExists(@Param("table") String table, @Param("partName") String partName);

    /** split a new monthly partition out of the MAXVALUE catch-all */
    void addPartition(@Param("table") String table,
                      @Param("partName") String partName,
                      @Param("boundaryDate") String boundaryDate);

    /** batch insert samples into the given device table */
    int insertBatch(@Param("table") String table,
                    @Param("deviceId") Long deviceId,
                    @Param("list") List<DevicePointValue> list);

    Date selectLatestTimestamp(@Param("table") String table,
                               @Param("dataIdentifier") String dataIdentifier);

    /** query raw samples within a time range, optionally filtered by identifiers */
    List<HistorySample> selectHistory(@Param("table") String table,
                                      @Param("identifiers") List<String> identifiers,
                                      @Param("begin") Date begin,
                                      @Param("end") Date end,
                                      @Param("limit") Integer limit);

    /**
     * Aggregated (down-sampled) query: numeric values averaged per fixed time bucket.
     * Guarantees at most one point per bucket per identifier, so the total point count
     * per identifier is bounded by (rangeSeconds / intervalSeconds).
     */
    List<HistorySample> selectHistoryAggregated(@Param("table") String table,
                                                @Param("identifiers") List<String> identifiers,
                                                @Param("begin") Date begin,
                                                @Param("end") Date end,
                                                @Param("intervalSeconds") int intervalSeconds);

    /** all history table names in the current schema (for maintenance) */
    List<String> selectHistoryTables(@Param("prefix") String prefix);

    /** partition names of a table (excluding null system rows) */
    List<String> selectPartitionNames(@Param("table") String table);

    /** drop a single partition */
    void dropPartition(@Param("table") String table, @Param("partName") String partName);
}
