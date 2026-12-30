package com.iot.data.service;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * Storage-neutral history sample (read model).
 *
 * <p>Returned by {@link HistoryStore#query}. It is intentionally not bound to any
 * physical table so that any backend (per-device MySQL tables, TDengine, InfluxDB,
 * ...) can populate it and callers stay independent of storage internals.</p>
 *
 * @author iot
 */
public class HistorySample implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** variable identifier */
    private String dataIdentifier;

    /** variable name snapshot */
    private String varName;

    /** numeric value when the sample is a number, otherwise null */
    private Double valueDouble;

    /** text value when the sample is not numeric, otherwise null */
    private String valueText;

    /** data quality (0 normal 1 abnormal) */
    private String quality;

    /** sample time */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date ts;

    public String getDataIdentifier() { return dataIdentifier; }
    public void setDataIdentifier(String dataIdentifier) { this.dataIdentifier = dataIdentifier; }

    public String getVarName() { return varName; }
    public void setVarName(String varName) { this.varName = varName; }

    public Double getValueDouble() { return valueDouble; }
    public void setValueDouble(Double valueDouble) { this.valueDouble = valueDouble; }

    public String getValueText() { return valueText; }
    public void setValueText(String valueText) { this.valueText = valueText; }

    public String getQuality() { return quality; }
    public void setQuality(String quality) { this.quality = quality; }

    public Date getTs() { return ts; }
    public void setTs(Date ts) { this.ts = ts; }
}
