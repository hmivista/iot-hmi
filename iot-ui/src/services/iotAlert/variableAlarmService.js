import { listDevice } from '@/api/iot/device'
import {
  MQTT_WS_URL,
  buildDeviceAlarmWildcardTopic,
  getCurrentDeptNo,
  parseDeviceAlarmTopic
} from '@/constants/iotRealtime'
import MqttConnection from '@/services/mqtt/mqttConnection'
import { ALERT_TYPES, createAlertId } from './alertTypes'

const DEVICE_PAGE_SIZE = 500
const REGISTRY_REFRESH_INTERVAL = 60 * 1000
const SUBSCRIPTION_RETRY_DELAY = 5000

let connection = null
// Registry is only used to enrich device display info; it never gates popups.
let deviceRegistry = new Map()
let deviceRegistryById = new Map()
let wildcardSubscribed = false
let started = false
let startPromise = null
let serviceGeneration = 0
let registryRefreshTimer = null
let subscriptionRetryTimer = null
let visibilityHandler = null
let registryRequestId = 0
let subscriptionSyncPromise = Promise.resolve()
let recentEventKeys = new Map()
// ruleId -> true while frontend considers the rule in ALARMING state.
// Suppresses repeat VARIABLE_ALARM popups until a recovery event arrives.
let activeAlarmingRules = new Map()

// registry 键不再用产品编号，只用设备编号
function deviceRegistryKey(deviceNo) {
  return String(deviceNo || '')
}

async function fetchAllDevices() {
  const firstResponse = await listDevice({ pageNum: 1, pageSize: DEVICE_PAGE_SIZE })
  const rows = (firstResponse.rows || []).slice()
  const total = Number(firstResponse.total) || rows.length
  const pageCount = Math.ceil(total / DEVICE_PAGE_SIZE)
  if (pageCount <= 1) {
    return rows
  }
  const requests = []
  for (let pageNum = 2; pageNum <= pageCount; pageNum += 1) {
    requests.push(listDevice({ pageNum, pageSize: DEVICE_PAGE_SIZE }))
  }
  const responses = await Promise.all(requests)
  responses.forEach(response => rows.push(...(response.rows || [])))
  return rows
}

async function loadDeviceRegistry(generation = serviceGeneration) {
  const requestId = ++registryRequestId
  let rows
  try {
    rows = await fetchAllDevices()
  } catch (e) {
    // Registry is optional; alarm popups still work with payload-only info.
    return null
  }
  if (!started || generation !== serviceGeneration || requestId !== registryRequestId) {
    return null
  }
  const nextRegistry = new Map()
  const nextRegistryById = new Map()
  rows.forEach(row => {
    if (!row || row.deviceId == null || !row.deviceNo) {
      return
    }
    const device = {
      deviceId: row.deviceId,
      deviceName: row.deviceName,
      deviceNo: row.deviceNo,
      deptId: row.deptId
    }
    nextRegistry.set(deviceRegistryKey(row.deviceNo), device)
    nextRegistryById.set(String(row.deviceId), device)
  })
  deviceRegistry = nextRegistry
  deviceRegistryById = nextRegistryById
  return deviceRegistry
}

function clearSubscriptionRetry() {
  if (subscriptionRetryTimer) {
    window.clearTimeout(subscriptionRetryTimer)
    subscriptionRetryTimer = null
  }
}

function scheduleSubscriptionRetry(store) {
  if (!started || subscriptionRetryTimer) {
    return
  }
  subscriptionRetryTimer = window.setTimeout(() => {
    subscriptionRetryTimer = null
    syncSubscriptions(store).catch(() => {})
  }, SUBSCRIPTION_RETRY_DELAY)
}

async function performSubscriptionSync(store) {
  if (!connection || !connection.connected) {
    return
  }
  // A single wildcard subscription avoids per-device registry coupling: any
  // device the broker delivers an alarm for will surface a popup, even if the
  // device is not in the current permission-scoped device list yet.
  const wildcardTopic = buildDeviceAlarmWildcardTopic()
  try {
    if (!wildcardSubscribed) {
      await connection.subscribe(wildcardTopic, { qos: 1 })
      wildcardSubscribed = true
    }
    clearSubscriptionRetry()
    store.commit('iotAlert/SET_ALARM_CONNECTION_STATE', 'connected')
  } catch (error) {
    wildcardSubscribed = false
    if (started) {
      store.commit('iotAlert/SET_ALARM_CONNECTION_STATE', 'subscription_error')
      scheduleSubscriptionRetry(store)
    }
    throw error
  }
}

function syncSubscriptions(store) {
  subscriptionSyncPromise = subscriptionSyncPromise
    .catch(() => {})
    .then(() => performSubscriptionSync(store))
  return subscriptionSyncPromise
}

function shouldNotify(event) {
  if (!event) {
    return false
  }
  const ruleKey = event.ruleId != null ? String(event.ruleId) : null
  const recovered = event.recovered || event.event === 'recovery'
    || event.alarmState === 'RECOVERED'
    || event.type === ALERT_TYPES.VARIABLE_ALARM_RECOVERY

  // Edge-triggered UI: while already alarming, ignore further alarm frames
  // for the same rule and wait for recovery before allowing another popup.
  if (ruleKey) {
    if (recovered) {
      activeAlarmingRules.delete(ruleKey)
    } else if (activeAlarmingRules.has(ruleKey)) {
      return false
    } else {
      activeAlarmingRules.set(ruleKey, Date.now())
    }
  }

  const key = `${ruleKey || 'unknown'}:${event.event}:${event.eventTime || ''}`
  const now = Date.now()
  const last = recentEventKeys.get(key)
  if (last && now - last < 2000) {
    return false
  }
  recentEventKeys.set(key, now)
  if (recentEventKeys.size > 200) {
    const entries = [...recentEventKeys.entries()].sort((a, b) => a[1] - b[1])
    entries.slice(0, 50).forEach(([entryKey]) => recentEventKeys.delete(entryKey))
  }
  if (activeAlarmingRules.size > 200) {
    const entries = [...activeAlarmingRules.entries()].sort((a, b) => a[1] - b[1])
    entries.slice(0, 50).forEach(([entryKey]) => activeAlarmingRules.delete(entryKey))
  }
  return true
}

function resolveDevice(message, topicMeta) {
  if (message.deviceId != null && deviceRegistryById.has(String(message.deviceId))) {
    return deviceRegistryById.get(String(message.deviceId))
  }
  if (topicMeta && deviceRegistry.has(deviceRegistryKey(topicMeta.deviceNo))) {
    return deviceRegistry.get(deviceRegistryKey(topicMeta.deviceNo))
  }
  // Fallback: build a device view from the payload + topic so a popup is always
  // shown even when the device is missing from the local registry.
  return {
    deviceId: message.deviceId != null ? message.deviceId : null,
    deviceName: message.deviceName,
    deviceNo: message.deviceNo || (topicMeta ? topicMeta.deviceNo : ''),
    deptId: message.deptId
  }
}

function buildAlarmEvent(message, device) {
  const recovered = message.type === ALERT_TYPES.VARIABLE_ALARM_RECOVERY
    || message.event === 'recovery'
    || message.alarmState === 'RECOVERED'
    || message.recovered === true
  return {
    id: createAlertId(),
    type: recovered ? ALERT_TYPES.VARIABLE_ALARM_RECOVERY : ALERT_TYPES.VARIABLE_ALARM,
    ruleId: message.ruleId,
    ruleName: message.ruleName,
    deviceId: device.deviceId != null ? device.deviceId : message.deviceId,
    deviceName: device.deviceName || message.deviceName,
    deviceNo: device.deviceNo || message.deviceNo,
    deptId: device.deptId != null ? device.deptId : message.deptId,
    alarmLevel: message.alarmLevel == null ? 0 : Number(message.alarmLevel),
    message: message.message,
    alarmValue: message.alarmValue,
    alarmVariables: Array.isArray(message.alarmVariables) ? message.alarmVariables : [],
    event: recovered ? 'recovery' : 'alarm',
    alarmState: recovered ? 'RECOVERED' : 'ALARMING',
    recovered,
    eventTime: message.eventTime,
    varName: message.varName || message.dataIdentifier
  }
}

function handleMessage(store, topic, payload, packet) {
  // Alarm edge events must not be retained. Ignore historical retained frames.
  if (packet && packet.retain) {
    return
  }
  let message
  try {
    message = JSON.parse(payload.toString())
  } catch (e) {
    return
  }
  if (!message || (!message.type && !message.event && !message.alarmState)) {
    return
  }
  const topicMeta = parseDeviceAlarmTopic(topic)
  // 防御性校验：跨组织主题直接丢弃。
  if (topicMeta && getCurrentDeptNo() && topicMeta.deptNo !== getCurrentDeptNo()) {
    return
  }
  const device = resolveDevice(message, topicMeta)
  const event = buildAlarmEvent(message, device)
  if (!shouldNotify(event)) {
    return
  }
  store.dispatch('iotAlert/receiveVariableAlarm', event)
}

function startRegistryRefresh(store) {
  registryRefreshTimer = window.setInterval(() => {
    loadDeviceRegistry(serviceGeneration).catch(() => {})
  }, REGISTRY_REFRESH_INTERVAL)
  visibilityHandler = () => {
    if (document.visibilityState === 'visible') {
      loadDeviceRegistry(serviceGeneration).catch(() => {})
    }
  }
  document.addEventListener('visibilitychange', visibilityHandler)
}

export async function startVariableAlarmAlerts(store) {
  if (startPromise) {
    await startPromise
    if (!started) {
      return startVariableAlarmAlerts(store)
    }
    return
  }
  if (started) {
    return
  }
  if (!store) {
    throw new Error('IoT alert store is unavailable')
  }
  if (!MQTT_WS_URL) {
    // Throw deliberately: GlobalAlertCenter retries and avoids a silent no-popup state.
    throw new Error('VUE_APP_MQTT_WS_URL is required for alarm notifications')
  }

  const generation = ++serviceGeneration
  const pendingStart = (async () => {
    started = true
    wildcardSubscribed = false
    store.commit('iotAlert/SET_ALARM_CONNECTION_STATE', 'connecting')
    try {
      // Registry is best-effort enrichment; do not block subscription on it.
      loadDeviceRegistry(generation).catch(() => {})
      connection = new MqttConnection({
        url: MQTT_WS_URL,
        clientIdPrefix: 'iot-global-alarm-',
        onConnect: () => {
          if (started && generation === serviceGeneration) {
            wildcardSubscribed = false
            syncSubscriptions(store).catch(() => {})
          }
        },
        onMessage: (topic, payload, packet) => {
          if (started && generation === serviceGeneration) {
            handleMessage(store, topic, payload, packet)
          }
        },
        onDisconnect: () => {
          if (started && generation === serviceGeneration) {
            wildcardSubscribed = false
            store.commit('iotAlert/SET_ALARM_CONNECTION_STATE', 'disconnected')
          }
        },
        onReconnect: () => {
          if (started && generation === serviceGeneration) {
            store.commit('iotAlert/SET_ALARM_CONNECTION_STATE', 'reconnecting')
          }
        }
      })
      connection.connect()
      startRegistryRefresh(store)
    } catch (error) {
      started = false
      store.commit('iotAlert/SET_ALARM_CONNECTION_STATE', 'error')
      throw error
    }
  })()
  startPromise = pendingStart
  try {
    await pendingStart
  } finally {
    if (startPromise === pendingStart) {
      startPromise = null
    }
  }
}

export function stopVariableAlarmAlerts() {
  serviceGeneration += 1
  registryRequestId += 1
  started = false
  startPromise = null
  wildcardSubscribed = false
  clearSubscriptionRetry()
  if (registryRefreshTimer) {
    window.clearInterval(registryRefreshTimer)
    registryRefreshTimer = null
  }
  if (visibilityHandler) {
    document.removeEventListener('visibilitychange', visibilityHandler)
    visibilityHandler = null
  }
  const active = connection
  connection = null
  deviceRegistry = new Map()
  deviceRegistryById = new Map()
  recentEventKeys = new Map()
  activeAlarmingRules = new Map()
  subscriptionSyncPromise = Promise.resolve()
  if (active) {
    active.disconnect()
  }
}

/** Refresh registry immediately after device create/edit for display enrichment. */
export function refreshVariableAlarmRegistry(store) {
  if (!started) {
    return Promise.resolve()
  }
  return loadDeviceRegistry(serviceGeneration)
}
