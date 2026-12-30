package com.iot.data.service;

import java.util.Date;

/**
 * A single parsed variable value from one uplink message.
 * Shared by the realtime store (latest value) and the history store (time-series).
 *
 * @author iot
 */
public class DevicePointValue
{
    /** variable identifier (map key of the uplink payload) */
    private String dataIdentifier;

    /** variable name snapshot from the template */
    private String varName;

    /** variable unit snapshot from the template (var_unit), shown by the UI */
    private String varUnit;

    /** variable type snapshot from the template (NUMBER / SWITCH / ENUM / STRING) */
    private String varType;

    /** raw value in string form (as reported) */
    private String rawValue;

    /** numeric value when the raw value is a number, otherwise null */
    private Double valueDouble;

    /** text value when the raw value is not numeric, otherwise null */
    private String valueText;

    /** data quality (0 normal 1 abnormal) */
    private String quality = "0";

    /** sample time (uplink timestamp) */
    private Date ts;

    public String getDataIdentifier() { return dataIdentifier; }
    public void setDataIdentifier(String dataIdentifier) { this.dataIdentifier = dataIdentifier; }

    public String getVarName() { return varName; }
    public void setVarName(String varName) { this.varName = varName; }

    public String getVarUnit() { return varUnit; }
    public void setVarUnit(String varUnit) { this.varUnit = varUnit; }

    public String getVarType() { return varType; }
    public void setVarType(String varType) { this.varType = varType; }

    public String getRawValue() { return rawValue; }
    public void setRawValue(String rawValue) { this.rawValue = rawValue; }

    public Double getValueDouble() { return valueDouble; }
    public void setValueDouble(Double valueDouble) { this.valueDouble = valueDouble; }

    public String getValueText() { return valueText; }
    public void setValueText(String valueText) { this.valueText = valueText; }

    public String getQuality() { return quality; }
    public void setQuality(String quality) { this.quality = quality; }

    public Date getTs() { return ts; }
    public void setTs(Date ts) { this.ts = ts; }
}
