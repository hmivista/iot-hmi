import i18n from '@/lang'
/**
 * Shared helpers for IoT variable dataType-aware write / input values.
 *
 * Keep switch wire encodings and enum parsing in one place so template
 * configuration changes (switchValueMode / enumOptions) stay maintainable.
 */

export const VAR_DATA_TYPES = Object.freeze({
  NUMBER: 'NUMBER',
  TEXT: 'TEXT',
  SWITCH: 'SWITCH',
  ENUM: 'ENUM'
})

/** Fixed raw payloads for each switchValueMode (labels are UI-only). */
export const SWITCH_VALUE_MODES = Object.freeze({
  BOOLEAN: { on: 'true', off: 'false' },
  NUMBER: { on: '1', off: '0' },
  ON_OFF: { on: 'ON', off: 'OFF' }
})

export function isDirectVariable(item) {
  return Boolean(item && item.varType === 'DIRECT')
}

export function isCalcVariable(item) {
  return Boolean(item && item.varType === 'CALC')
}

export function isInputVariable(item) {
  return Boolean(item && item.varType === 'INPUT')
}

export function isWritableVariable(item) {
  return isDirectVariable(item)
    && (item.rwMode === 'RW' || item.rwMode === 'WO')
    && !isEnumVariable(item)
}

export function isCollectableVariable(item) {
  return isDirectVariable(item)
}

export function isEnumVariable(item) {
  if (!item) {
    return false
  }
  if (item.dataType === 'ENUM') {
    return true
  }
  // legacy fallback: STRING format alone is not enough (TEXT also uses STRING)
  return false
}

/**
 * Variables that can be selected for "send" action:
 * - DIRECT + RW/WO (device write), excluding ENUM
 * - INPUT (platform manual input)
 */
export function isSendableVariable(item) {
  if (isEnumVariable(item)) {
    return false
  }
  return isWritableVariable(item) || isInputVariable(item)
}

/**
 * Whether an option should be disabled in the send variable dropdown.
 * CALC / ENUM / DIRECT+RO are shown but disabled.
 */
export function isSendOptionDisabled(item) {
  if (!item) {
    return true
  }
  if (isCalcVariable(item)) {
    return true
  }
  if (isEnumVariable(item)) {
    return true
  }
  if (isDirectVariable(item) && item.rwMode !== 'RW' && item.rwMode !== 'WO') {
    return true
  }
  return false
}

export function sendOptionDisabledReason(item) {
  if (!item) {
    return ''
  }
  if (isCalcVariable(item)) {
    return 'alarm.config.reasonCalc'
  }
  if (isEnumVariable(item)) {
    return 'alarm.config.reasonEnum'
  }
  if (isDirectVariable(item) && item.rwMode !== 'RW' && item.rwMode !== 'WO') {
    return 'alarm.config.reasonReadonly'
  }
  return ''
}

/**
 * Resolve logical dataType for value editors.
 * INPUT variables use inputDataType (NUMBER / TEXT).
 */
export function resolveVarDataType(item) {
  if (!item) {
    return VAR_DATA_TYPES.TEXT
  }
  if (isInputVariable(item)) {
    return item.inputDataType === 'TEXT' ? VAR_DATA_TYPES.TEXT : VAR_DATA_TYPES.NUMBER
  }
  if (item.dataType) {
    return item.dataType
  }
  if (item.dataFormat === 'BOOL') {
    return VAR_DATA_TYPES.SWITCH
  }
  if (item.dataFormat === 'STRING') {
    return VAR_DATA_TYPES.TEXT
  }
  return VAR_DATA_TYPES.NUMBER
}

export function switchRawValues(item) {
  const mode = (item && item.switchValueMode) || 'BOOLEAN'
  return SWITCH_VALUE_MODES[mode] || SWITCH_VALUE_MODES.BOOLEAN
}

export function buildSwitchOptions(item, labels = {}) {
  const values = switchRawValues(item)
  return [
    {
      value: values.on,
      label: (item && item.switchOnLabel) || labels.onLabel || i18n.t('alarm.config.switchOnDefault')
    },
    {
      value: values.off,
      label: (item && item.switchOffLabel) || labels.offLabel || i18n.t('alarm.config.switchOffDefault')
    }
  ]
}

export function parseEnumOptions(item) {
  if (!item || item.enumOptions == null || item.enumOptions === '') {
    return []
  }
  try {
    const options = typeof item.enumOptions === 'string'
      ? JSON.parse(item.enumOptions)
      : item.enumOptions
    if (!Array.isArray(options)) {
      return []
    }
    return options
      .filter(option => option && option.value != null && String(option.value) !== '')
      .map(option => ({
        value: String(option.value),
        label: option.label != null && String(option.label) !== ''
          ? String(option.label)
          : String(option.value)
      }))
  } catch (e) {
    return []
  }
}

export function formatEnumOptionLabel(option) {
  if (!option) {
    return ''
  }
  if (option.label && option.label !== option.value) {
    return option.label + ' (' + option.value + ')'
  }
  return option.label || option.value || ''
}

/**
 * Validate a send / input value against a template item.
 */
export function validateWriteValue(item, rawValue) {
  if (!item) {
    return { valid: false, message: i18n.t('alarm.config.validateSelectVariable') }
  }
  if (!isSendableVariable(item)) {
    return { valid: false, message: i18n.t('alarm.config.validateNotSendable') }
  }

  const dataType = resolveVarDataType(item)
  const text = rawValue == null ? '' : String(rawValue).trim()

  if (dataType === VAR_DATA_TYPES.NUMBER) {
    if (text === '') {
      return { valid: false, message: i18n.t('alarm.config.validateNumberRequired') }
    }
    if (!/^[+-]?(\d+(\.\d*)?|\.\d+)([eE][+-]?\d+)?$/.test(text)) {
      return { valid: false, message: i18n.t('alarm.config.validateNumberInvalid') }
    }
    const number = Number(text)
    if (!Number.isFinite(number)) {
      return { valid: false, message: i18n.t('alarm.config.validateNumberInvalid') }
    }
    return { valid: true, value: text }
  }

  if (dataType === VAR_DATA_TYPES.SWITCH) {
    const allowed = buildSwitchOptions(item).map(option => String(option.value))
    if (!allowed.includes(text)) {
      return { valid: false, message: i18n.t('alarm.config.validateSwitchRequired') }
    }
    return { valid: true, value: text }
  }

  if (dataType === VAR_DATA_TYPES.ENUM) {
    const options = parseEnumOptions(item)
    if (!options.length) {
      return { valid: false, message: i18n.t('alarm.config.validateEnumEmpty') }
    }
    if (!options.some(option => option.value === text)) {
      return { valid: false, message: i18n.t('alarm.config.validateEnumRequired') }
    }
    return { valid: true, value: text }
  }

  // TEXT (including INPUT text)
  if (text === '') {
    return { valid: false, message: i18n.t('alarm.config.validateTextRequired') }
  }
  return { valid: true, value: String(rawValue) }
}

/* ------------------------------------------------------------------
 * 数值精度（变量模板 numberFormat）
 *
 * 规则与后端 com.iot.data.util.PrecisionFormatter 完全一致：
 *   INTEGER        四舍五入取整
 *   DECIMAL_1..4   固定小数位（尾零保留）
 *   DECIMAL_ALL    保留全部有效小数（去尾零）
 *
 * 实时值、历史曲线、组态画面、下发回显的展示口径只能有一份实现，
 * 各页面不要再自己写 toFixed / Math.round。
 * ------------------------------------------------------------------ */

/** numberFormat 取值枚举。 */
export const NUMBER_FORMATS = Object.freeze({
  INTEGER: 'INTEGER',
  DECIMAL_1: 'DECIMAL_1',
  DECIMAL_2: 'DECIMAL_2',
  DECIMAL_3: 'DECIMAL_3',
  DECIMAL_4: 'DECIMAL_4',
  DECIMAL_ALL: 'DECIMAL_ALL'
})

/** 未配置精度时的兜底，与后端一致：保留全部有效小数。 */
export const DEFAULT_NUMBER_FORMAT = NUMBER_FORMATS.DECIMAL_ALL

/** 精度下拉选项（i18n 键），表单直接复用，避免各页面硬编码字符串。 */
export const NUMBER_FORMAT_OPTIONS = Object.freeze([
  { value: 'INTEGER', labelKey: 'varTemplate.config.integer' },
  { value: 'DECIMAL_1', labelKey: 'varTemplate.config.decimal1' },
  { value: 'DECIMAL_2', labelKey: 'varTemplate.config.decimal2' },
  { value: 'DECIMAL_3', labelKey: 'varTemplate.config.decimal3' },
  { value: 'DECIMAL_4', labelKey: 'varTemplate.config.decimal4' },
  { value: 'DECIMAL_ALL', labelKey: 'varTemplate.config.decimalAll' }
])

/** dataType 对应的默认 dataFormat，仅在新增变量或用户主动改类型时使用。 */
const DEFAULT_DATA_FORMAT = Object.freeze({
  NUMBER: 'DOUBLE',
  TEXT: 'STRING',
  SWITCH: 'BOOL',
  ENUM: 'STRING'
})

/**
 * 变量模板保存时决定 dataFormat。
 *
 * 编辑已有变量且数据类型没变时必须保留原始 dataFormat（UINT16 / FLOAT / INT16 等），
 * 否则 S7 点位的原始类型会被强制覆盖成 DOUBLE，采集端解析会出错。
 *
 * @param {string} dataType 当前表单的数据类型
 * @param {string} originalDataType 打开编辑时的数据类型
 * @param {string} originalDataFormat 模板里原有的 dataFormat
 */
export function resolveDataFormat(dataType, originalDataType, originalDataFormat) {
  if (originalDataFormat && dataType === originalDataType) {
    return originalDataFormat
  }
  return DEFAULT_DATA_FORMAT[dataType] || DEFAULT_DATA_FORMAT.NUMBER
}

/**
 * 按精度格式化数值，返回展示字符串；非数值原样返回。
 * @param {string|number} value 原始值
 * @param {string} numberFormat INTEGER / DECIMAL_1..4 / DECIMAL_ALL
 */
export function formatNumberByPrecision(value, numberFormat) {
  if (value === null || value === undefined || value === '') {
    return ''
  }
  const num = Number(value)
  if (!Number.isFinite(num)) {
    return String(value)
  }
  if (numberFormat === NUMBER_FORMATS.INTEGER) {
    return String(roundHalfUp(num, 0))
  }
  const scale = decimalScale(numberFormat)
  if (scale !== null) {
    return roundHalfUp(num, scale).toFixed(scale)
  }
  // DECIMAL_ALL 或未知配置：保留全部有效小数，去掉多余尾零
  return String(Number(num.toFixed(10)))
}

/** DECIMAL_n 返回小数位数 n；DECIMAL_ALL 或非法值返回 null。 */
function decimalScale(numberFormat) {
  const matched = /^DECIMAL_(\d)$/.exec(numberFormat || '')
  return matched ? Number(matched[1]) : null
}

/**
 * 四舍五入（逢五远离零），对齐 Java BigDecimal.HALF_UP。
 * 用指数位移规避 1.005 * 100 = 100.49999 这类二进制误差。
 */
function roundHalfUp(num, scale) {
  const sign = num < 0 ? -1 : 1
  const shifted = Number(Math.abs(num) + 'e' + scale)
  const rounded = Math.round(shifted)
  return sign * Number(rounded + 'e-' + scale)
}
