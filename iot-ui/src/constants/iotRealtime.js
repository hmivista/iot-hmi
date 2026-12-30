export const MQTT_WS_URL = process.env.VUE_APP_MQTT_WS_URL || ''
export const MQTT_NAMESPACE = process.env.VUE_APP_MQTT_NAMESPACE || 'nexushub'

/** 内置 Broker 的 WebSocket 端口，与后端 mqtt.broker.web-socket-port 保持一致 */
export const MQTT_WS_PORT = process.env.VUE_APP_MQTT_WS_PORT || 8083

// 组织编号由登录后 /getInfo 下发，禁止前端自行拼接或猜测。
let currentDeptNo = ''

export function setCurrentDeptNo(deptNo) {
  currentDeptNo = deptNo ? String(deptNo) : ''
}

export function getCurrentDeptNo() {
  return currentDeptNo
}

// Topic：{namespace}/{组织编号}/{设备编号}/{push|down}/{channel}
export function buildTopic(deptNo, deviceNo, direction, channel) {
  if (!deptNo || !deviceNo || !direction || !channel) {
    return ''
  }
  return `${MQTT_NAMESPACE}/${deptNo}/${deviceNo}/${direction}/${channel}`
}

/**
 * 把 topic 切成层级数组，保留中间的空层级。
 *
 * 采集端没配组织编号时主题是 nexushub//{设备}/up/data，中间那层是空字符串；
 * 用 filter(Boolean) 去掉空段会把 5 段变成 4 段，整条消息被当成脏数据丢掉。
 * 只去掉首尾空段（兼容 /nexushub/... 前导斜杠写法），中间空段原样保留。
 */
export function splitMqttTopic(topic) {
  const parts = String(topic || '').split('/')
  while (parts.length && parts[0] === '') {
    parts.shift()
  }
  while (parts.length && parts[parts.length - 1] === '') {
    parts.pop()
  }
  return parts
}

/**
 * 设备上下线主题：{namespace}/{deptNo}/{deviceNo}/up/status
 *
 * 与采集端（iot-s7-collector MqttProperties.buildStatusTopic）和平台
 * DeviceDataService 订阅的 {@code nexushub/{deptNo}/{deviceNo}/up/#} 完全对齐，
 * 组态、设备详情、在线状态服务统一订阅这一条。
 */
export function buildDeviceStatusTopic(deviceNo, deptNo = currentDeptNo) {
  if (!deviceNo) {
    return ''
  }
  // 组织编号还没下发（老设备 dept_no 为空的场景）时，用通配组织 + 固定设备，
  // 既不会串组织，也不会像以前那样直接返回空串导致“在线状态永远不变”。
  if (!deptNo) {
    return `${MQTT_NAMESPACE}/+/${deviceNo}/up/status`
  }
  return buildTopic(deptNo, deviceNo, 'up', 'status')
}

export function buildDeviceStatusWildcardTopic(deptNo = currentDeptNo) {
  if (!deptNo) {
    return ''
  }
  return `${MQTT_NAMESPACE}/${deptNo}/+/up/status`
}

export function parseDeviceStatusTopic(topic) {
  const parts = splitMqttTopic(topic)
  // {namespace}/{deptNo}/{deviceNo}/up/status
  if (parts.length !== 5 || parts[0] !== MQTT_NAMESPACE) {
    return null
  }
  // 组织编号允许为空（老设备 dept_no 为 NULL），设备编号必须有
  if (parts[3] !== 'up' || parts[4] !== 'status' || !parts[2]) {
    return null
  }
  return {
    namespace: parts[0],
    deptNo: parts[1],
    deviceNo: parts[2]
  }
}

/** 采集端 status 报文带的是毫秒时间戳，库里/历史数据可能是 ISO 字符串，两种都要认。 */
export function parseStatusEventTime(value) {
  if (value === null || value === undefined || value === '') {
    return 0
  }
  const text = String(value).trim()
  if (/^\d{10,13}$/.test(text)) {
    const num = Number(text)
    return text.length === 13 ? num : num * 1000
  }
  const timestamp = Date.parse(text)
  if (!Number.isNaN(timestamp)) {
    return timestamp
  }
  const fallbackTimestamp = Date.parse(text.replace(/-/g, '/'))
  return Number.isNaN(fallbackTimestamp) ? 0 : fallbackTimestamp
}

function normalizeStatusTime(value) {
  if (value === null || value === undefined || value === '') {
    return ''
  }
  const text = String(value).trim()
  if (/^\d{10,13}$/.test(text)) {
    const num = text.length === 13 ? Number(text) : Number(text) * 1000
    return new Date(num).toISOString()
  }
  return String(value)
}

/**
 * 统一状态报文解析，所有消费方（在线状态服务、组态、详情页）都用这一份。
 *
 * 采集端上报：{event: 'online'|'offline', timestamp: 毫秒, reason: 's7-collector'}
 * 兼容旧格式：{onlineStatus: '0'|'1', eventTime: '...'} 或 [{status: 1}]
 *
 * @returns {{onlineStatus: '1'|'0', event: 'online'|'offline', eventTime: string}|null}
 */
export function normalizeStatusPayload(message) {
  let payload = message
  if (Array.isArray(payload)) {
    payload = payload[0]
  }
  if (!payload || typeof payload !== 'object') {
    return null
  }

  let onlineStatus = null
  const raw = payload.onlineStatus !== undefined ? payload.onlineStatus : payload.status
  if (raw === '1' || raw === 1 || raw === true) {
    onlineStatus = '1'
  } else if (raw === '0' || raw === 0 || raw === false) {
    onlineStatus = '0'
  }

  if (!onlineStatus) {
    const event = String(payload.event || '').trim().toLowerCase()
    if (event === 'online' || event === 'connected' || event === 'connect') {
      onlineStatus = '1'
    } else if (event === 'offline' || event === 'disconnected' || event === 'disconnect') {
      onlineStatus = '0'
    }
  }
  if (!onlineStatus) {
    return null
  }

  const timeValue = payload.eventTime !== undefined
    ? payload.eventTime
    : (payload.timestamp !== undefined ? payload.timestamp : payload.time)
  return {
    onlineStatus,
    event: onlineStatus === '1' ? 'online' : 'offline',
    eventTime: normalizeStatusTime(timeValue)
  }
}

export function buildDeviceAlarmTopic(deviceNo, deptNo = currentDeptNo) {
  return buildTopic(deptNo, deviceNo, 'push', 'alarm')
}

export function buildDeviceAlarmWildcardTopic(deptNo = currentDeptNo) {
  if (!deptNo) {
    return ''
  }
  return `${MQTT_NAMESPACE}/${deptNo}/+/push/alarm`
}

export function parseDeviceAlarmTopic(topic) {
  const parts = splitMqttTopic(topic)
  // {namespace}/{deptNo}/{deviceNo}/push/alarm
  if (parts.length !== 5 || parts[0] !== MQTT_NAMESPACE) {
    return null
  }
  if (parts[3] !== 'push' || parts[4] !== 'alarm' || !parts[2]) {
    return null
  }
  return {
    namespace: parts[0],
    deptNo: parts[1],
    deviceNo: parts[2]
  }
}

export function buildRealtimeTopic(deviceNo, deptNo = currentDeptNo) {
  return buildTopic(deptNo, deviceNo, 'push', 'realtime')
}

/* ------------------------------------------------------------------ */
/* MQTT over WebSocket：浏览器直连内置 Broker                          */
/* ------------------------------------------------------------------ */

/* ------------------------------------------------------------------ */
/* 后端 MQTT 接入参数（读 yml，不写死地址）                            */
/* ------------------------------------------------------------------ */

let brokerInfoCache = null
let brokerInfoPromise = null

/** 已加载的后端 Broker 参数（同步读取，供 computed 使用）。 */
export function getBrokerInfo() {
  return brokerInfoCache
}

/**
 * 读取后端 MQTT 接入参数：/open/mqtt/broker-info。
 *
 * 后端从 yml 取 mqtt.connection-mode、mqtt.broker.web-socket-port 等，
 * 9201 配置页改端口后，前端下次加载会自动跟上，不用再改代码或 env。
 */
export function loadBrokerInfo() {
  if (brokerInfoPromise) {
    return brokerInfoPromise
  }
  const base = process.env.VUE_APP_BASE_API || ''
  brokerInfoPromise = fetch(base + '/open/mqtt/broker-info', { method: 'GET' })
    .then(res => res.json())
    .then(res => {
      brokerInfoCache = (res && res.data) ? res.data : null
      return brokerInfoCache
    })
    .catch(() => null)
  return brokerInfoPromise
}

/** 内置 Broker 模式下，用后端下发的 WebSocket 端口拼地址。 */
function resolveWsUrlFromBrokerInfo() {
  const info = brokerInfoCache
  if (!info || info.connectionMode !== 'internal' || info.webSocketEnabled === false || !info.webSocketPort) {
    return ''
  }
  const path = info.webSocketPath || '/mqtt'
  const protocol = window.location.protocol === 'https:' ? 'wss://' : 'ws://'
  return protocol + window.location.hostname + ':' + info.webSocketPort + path
}

/**
 * 浏览器使用的 WebSocket 地址。
 *
 * 优先级：环境变量 > 后端 yml 下发的端口 > 页面协议推导（8083）。
 *
 *   http 页面（本地/内网部署）：直连内置 Broker 的 WebSocket 端口 8083。
 *     ws://{当前主机}:8083/mqtt
 *     不需要 Nginx，只要服务器防火墙放行 8083。
 *
 *   https 页面：浏览器禁止 https 页面连接 ws://（混合内容），
 *     只能走同域反代 wss://{host}/mqtt（由 Nginx 转到本机 8083）。
 */
export function resolveMqttWsUrl() {
  if (MQTT_WS_URL) {
    return MQTT_WS_URL
  }
  const fromServer = resolveWsUrlFromBrokerInfo()
  if (fromServer) {
    return fromServer
  }
  if (window.location.protocol === 'https:') {
    return 'wss://' + window.location.host + '/mqtt'
  }
  return 'ws://' + window.location.hostname + ':' + MQTT_WS_PORT + '/mqtt'
}

/** 网页订阅账号：只用于读取上行数据，生产应换成受限账号而非管理员 */
export const MQTT_WEB_USERNAME = process.env.VUE_APP_MQTT_USERNAME || ''
export const MQTT_WEB_PASSWORD = process.env.VUE_APP_MQTT_PASSWORD || ''

/**
 * 设备上行原始数据主题：{namespace}/{deptNo}/{deviceNo}/up/data
 *
 * deptNo 缺失时只对当前设备用通配（+/deviceNo），不订阅整组织/整租户；
 * 消费方仍按 deviceNo 二次过滤，避免把其它租户同名设备的数据串到元件上。
 *
 * 注意：组态页与设备详情页已改订 {@link buildDeviceRealtimePushTopic}（平台归一化 + 变量模板格式化），
 * 本函数仅保留给原始采集链路排查或旧页面兼容；新页面不要用它渲染变量值，否则小数位/单位会丢。
 */
export function buildDeviceUpDataTopic(deviceNo, deptNo = currentDeptNo) {
  if (!deviceNo) {
    return ''
  }
  if (!deptNo) {
    return MQTT_NAMESPACE + '/+/' + deviceNo + '/up/data'
  }
  return buildTopic(deptNo, deviceNo, 'up', 'data')
}

/**
 * 平台归一化实时值推送主题：{namespace}/{deptNo}/{deviceNo}/push/realtime
 *
 * 数据由平台 DeviceDataDispatcher 按变量模板格式化后发布
 * （number_format 保留小数位、var_unit 单位），前端直接展示，不在客户端二次舍入。
 * payload 是数组，见 {@link parseRealtimePushPayload}。
 *
 * 缺 deptNo 时与 up/data 一样退化为「通配组织 + 固定设备」，消费方仍按 deviceNo 过滤。
 */
export function buildDeviceRealtimePushTopic(deviceNo, deptNo = currentDeptNo) {
  if (!deviceNo) {
    return ''
  }
  if (!deptNo) {
    return MQTT_NAMESPACE + '/+/' + deviceNo + '/push/realtime'
  }
  return buildTopic(deptNo, deviceNo, 'push', 'realtime')
}

/**
 * 解析平台推送的实时值数组（push/realtime）。
 *
 * 平台 payload：
 *   [{dataIdentifier, varName, currentValue, varUnit, varType, quality, updateTime}]
 * 返回结构对齐表格行：{dataIdentifier, currentValue, varUnit, updateTime}
 *
 * @param {string} payload MQTT 消息体
 * @returns {Array<{dataIdentifier: string, currentValue: *, varUnit: string, updateTime: (string|null)}>}
 */
export function parseRealtimePushPayload(payload) {
  let raw
  try {
    raw = JSON.parse(payload)
  } catch (e) {
    return []
  }
  if (!Array.isArray(raw)) {
    return []
  }
  return raw
    .filter(item => item && item.dataIdentifier)
    .map(item => ({
      dataIdentifier: String(item.dataIdentifier),
      currentValue: item.currentValue === undefined ? null : item.currentValue,
      varUnit: item.varUnit || '',
      updateTime: item.updateTime || null
    }))
}

/**
 * 解析设备上行 up/data 的扁平 JSON。
 *
 * 采集端上报形如 {"WIR_W1001.PV": 4310, "XV_R0205.sta": 1}，
 * key 就是变量表里的 data_identifier，可直接对应组态元件的 sensor_id。
 * 只取标量：对象或数组属于消息级字段，不参与逐点刷新。
 */
export function parseUpDataPayload(payload) {
  let raw
  try {
    raw = JSON.parse(payload)
  } catch (e) {
    return []
  }
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return []
  }
  const list = []
  Object.keys(raw).forEach(key => {
    const value = raw[key]
    if (value !== null && typeof value === 'object') {
      return
    }
    list.push({ dataIdentifier: key, currentValue: value, updateTime: null })
  })
  return list
}
