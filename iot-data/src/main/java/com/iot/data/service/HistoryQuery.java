package com.iot.data.service;

import java.util.Date;
import java.util.List;

/**
 * Storage-neutral history query request.
 *
 * <p>Using a request object (instead of a long parameter list) lets new
 * capabilities (aggregation, down-sampling, paging, ...) be added later without
 * breaking the {@link HistoryStore#query} signature.</p>
 *
 * @author iot
 */
public class HistoryQuery
{
    /** device id */
    private Long deviceId;

    /** device no (used to resolve the physical table/subtable) */
    private String deviceNo;

    /** identifiers to filter by; null/empty means all */
    private List<String> identifiers;

    /** start time (inclusive) */
    private Date begin;

    /** end time (inclusive) */
    private Date end;

    /** max rows; null means no limit */
    private Integer limit;

    // ---- reserved for future extension (implemented per backend) ----
    /** down-sampling interval in seconds; null/<=0 means raw samples */
    private Integer intervalSeconds;

    /** aggregation when down-sampling: avg | max | min | first | last */
    private String aggregation;

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }

    public String getDeviceNo() { return deviceNo; }
    public void setDeviceNo(String deviceNo) { this.deviceNo = deviceNo; }

    public List<String> getIdentifiers() { return identifiers; }
    public void setIdentifiers(List<String> identifiers) { this.identifiers = identifiers; }

    public Date getBegin() { return begin; }
    public void setBegin(Date begin) { this.begin = begin; }

    public Date getEnd() { return end; }
    public void setEnd(Date end) { this.end = end; }

    public Integer getLimit() { return limit; }
    public void setLimit(Integer limit) { this.limit = limit; }

    public Integer getIntervalSeconds() { return intervalSeconds; }
    public void setIntervalSeconds(Integer intervalSeconds) { this.intervalSeconds = intervalSeconds; }

    public String getAggregation() { return aggregation; }
    public void setAggregation(String aggregation) { this.aggregation = aggregation; }
}
