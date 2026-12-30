package com.iot.device.domain;

import com.iot.common.annotation.Excel;
import com.iot.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import java.math.BigDecimal;

public class IotVarTplItem extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long varItemId;
    private Long varTplId;
    private Long varGroupId;
    private String varTplName;
    @Excel(name = "变量名称")
    private String varName;
    @Excel(name = "变量标识符")
    private String dataIdentifier;
    private String varUnit;
    private String varType;
    private String dataFormat;
    private String dataType;
    private String numberFormat;
    private String thousandsSep;
    private String switchValueMode;
    private String switchOnLabel;
    private String switchOffLabel;
    private String enumOptions;
    private String storageMode;
    private String storageChange;
    private String storageTimed;
    private Integer storageInterval;
    private Integer storageIntervalSeconds;
    private String storageAll;
    private String rwMode;
    private String pointAddress;
    private String byteOrder;
    private Integer bitIndex;
    private Integer slaveId;
    private String functionCode;
    private Integer registerCount;
    private BigDecimal scale;
    private BigDecimal offset;
    private String calcExpression;
    private String calcStorageMode;
    private String inputDataType;
    private String defaultValue;
    private Long sort;
    private String disable;
    private String delFlag;

    public Long getVarItemId() { return varItemId; }
    public void setVarItemId(Long varItemId) { this.varItemId = varItemId; }
    public Long getVarTplId() { return varTplId; }
    public void setVarTplId(Long varTplId) { this.varTplId = varTplId; }
    public Long getVarGroupId() { return varGroupId; }
    public void setVarGroupId(Long varGroupId) { this.varGroupId = varGroupId; }
    public String getVarTplName() { return varTplName; }
    public void setVarTplName(String varTplName) { this.varTplName = varTplName; }
    public String getVarName() { return varName; }
    public void setVarName(String varName) { this.varName = varName; }
    public String getDataIdentifier() { return dataIdentifier; }
    public void setDataIdentifier(String dataIdentifier) { this.dataIdentifier = dataIdentifier; }
    public String getVarUnit() { return varUnit; }
    public void setVarUnit(String varUnit) { this.varUnit = varUnit; }
    public String getVarType() { return varType; }
    public void setVarType(String varType) { this.varType = varType; }
    public String getDataFormat() { return dataFormat; }
    public void setDataFormat(String dataFormat) { this.dataFormat = dataFormat; }
    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }
    public String getNumberFormat() { return numberFormat; }
    public void setNumberFormat(String numberFormat) { this.numberFormat = numberFormat; }
    public String getThousandsSep() { return thousandsSep; }
    public void setThousandsSep(String thousandsSep) { this.thousandsSep = thousandsSep; }
    public String getSwitchValueMode() { return switchValueMode; }
    public void setSwitchValueMode(String switchValueMode) { this.switchValueMode = switchValueMode; }
    public String getSwitchOnLabel() { return switchOnLabel; }
    public void setSwitchOnLabel(String switchOnLabel) { this.switchOnLabel = switchOnLabel; }
    public String getSwitchOffLabel() { return switchOffLabel; }
    public void setSwitchOffLabel(String switchOffLabel) { this.switchOffLabel = switchOffLabel; }
    public String getEnumOptions() { return enumOptions; }
    public void setEnumOptions(String enumOptions) { this.enumOptions = enumOptions; }
    public String getStorageMode() { return storageMode; }
    public void setStorageMode(String storageMode) { this.storageMode = storageMode; }
    public String getStorageChange() { return storageChange; }
    public void setStorageChange(String storageChange) { this.storageChange = storageChange; }
    public String getStorageTimed() { return storageTimed; }
    public void setStorageTimed(String storageTimed) { this.storageTimed = storageTimed; }
    public Integer getStorageInterval() { return storageInterval; }
    public void setStorageInterval(Integer storageInterval) { this.storageInterval = storageInterval; }
    public Integer getStorageIntervalSeconds() { return storageIntervalSeconds; }
    public void setStorageIntervalSeconds(Integer storageIntervalSeconds) { this.storageIntervalSeconds = storageIntervalSeconds; }
    public String getStorageAll() { return storageAll; }
    public void setStorageAll(String storageAll) { this.storageAll = storageAll; }
    public String getRwMode() { return rwMode; }
    public void setRwMode(String rwMode) { this.rwMode = rwMode; }
    public String getPointAddress() { return pointAddress; }
    public void setPointAddress(String pointAddress) { this.pointAddress = pointAddress; }
    public String getByteOrder() { return byteOrder; }
    public void setByteOrder(String byteOrder) { this.byteOrder = byteOrder; }
    public Integer getBitIndex() { return bitIndex; }
    public void setBitIndex(Integer bitIndex) { this.bitIndex = bitIndex; }
    public Integer getSlaveId() { return slaveId; }
    public void setSlaveId(Integer slaveId) { this.slaveId = slaveId; }
    public String getFunctionCode() { return functionCode; }
    public void setFunctionCode(String functionCode) { this.functionCode = functionCode; }
    public Integer getRegisterCount() { return registerCount; }
    public void setRegisterCount(Integer registerCount) { this.registerCount = registerCount; }
    public BigDecimal getScale() { return scale; }
    public void setScale(BigDecimal scale) { this.scale = scale; }
    public BigDecimal getOffset() { return offset; }
    public void setOffset(BigDecimal offset) { this.offset = offset; }
    public String getCalcExpression() { return calcExpression; }
    public void setCalcExpression(String calcExpression) { this.calcExpression = calcExpression; }
    public String getCalcStorageMode() { return calcStorageMode; }
    public void setCalcStorageMode(String calcStorageMode) { this.calcStorageMode = calcStorageMode; }
    public String getInputDataType() { return inputDataType; }
    public void setInputDataType(String inputDataType) { this.inputDataType = inputDataType; }
    public String getDefaultValue() { return defaultValue; }
    public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }
    public Long getSort() { return sort; }
    public void setSort(Long sort) { this.sort = sort; }
    public String getDisable() { return disable; }
    public void setDisable(String disable) { this.disable = disable; }
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("varItemId", getVarItemId())
            .append("varTplId", getVarTplId())
            .append("varName", getVarName())
            .append("dataIdentifier", getDataIdentifier())
            .toString();
    }
}
