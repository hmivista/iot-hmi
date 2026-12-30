import { listDevice } from '@/api/iot/device'
import {
  MQTT_WS_URL,
  buildDeviceStatusTopic,
  getCurrentDeptNo,
  normalizeStatusPayload,
  parseDeviceStatusTopic,
  parseStatusEventTime
} from '@/constants/iotRealtime'
import MqttConnection from '@/services/mqtt/mqttConnection'
import { ALERT_TYPES, createAlertId } from './alertTypes'

const DEVICE_PAGE_SIZE = 500
const SUBSCRIPTION_BATCH_SIZE = 100
const REGISTRY_REFRESH_INTERVAL = 60 * 1000
const SUBSCRIPTION_RETRY_DELAY = 5000

let connection = null
let deviceRegistry = new Map()
let deviceRegistryById = new Map()
let statusSnapshot = new Map()
let subscribedTopics = new Set()
let started = false
let startPromise = null
let serviceGeneration = 0
let registryRefreshTimer = null
let subscriptionRetryTimer = null
let visibilityHandler = null
let registryRequestId = 0
let subscriptionSyncPromise = Promise.resolve()

// registry 键不再用产品编号，只用设备编号
function deviceRegistryKey(deviceNo) {
  return String(deviceNo || '')
}

function statusEventTime(device) {
  const onlineTime = parseStatusEventTime(device.lastOnlineTime)
  const offlineTime = parseStatusEventTime(device.lastOfflineTime)
  if (onlineTime >= offlineTime) {
    return device.lastOnlineTime || device.lastOfflineTime || ''
  }
  return device.lastOfflineTime || device.lastOnlineTime || ''
}

function normalizeRegistryDevice(row) {
  return {
    deviceId: row.deviceId,
    deviceName: row.deviceName,
    deviceNo: row.deviceNo,
    deptId: row.deptId,
    onlineStatus: row.onlineStatus,
    eventTime: statusEventTime(row)
  }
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

async function loadDeviceRegistry(store, generation = serviceGeneration, reconcile = false) {
  const requestId = ++registryRequestId
  const rows = await fetchAllDevices()
  if (!started || generation !== serviceGeneration || requestId !== registryRequestId) {
    return null
  }
  const nextRegistry = new Map()
  const nextRegistryById = new Map()
  const seedEvents = []
  const reconciledEvents = []
  rows.forEach((row) => {
    if (!row || row.deviceId == null || !row.deviceNo) {
      return
    }
    const device = normalizeRegistryDevice(row)
    nextRegistry.set(deviceRegistryKey(device.deviceNo), device)
    nextRegistryById.set(String(device.deviceId), device)
    if (device.onlineStatus === '0' || device.onlineStatus === '1') {
      const snapshot = {
        onlineStatus: device.onlineStatus,
        eventTime: device.eventTime,
        eventTimestamp: parseStatusEventTime(device.eventTime)
      }
      const snapshotKey = String(device.deviceId)
      const currentSnapshot = statusSnapshot.get(snapshotKey)
      const currentTimestamp = currentSnapshot ? currentSnapshot.eventTimestamp : 0
      const isNewer = !currentSnapshot
        || !currentTimestamp
        || !snapshot.eventTimestamp
        || snapshot.eventTimestamp >= currentTimestamp
      if (isNewer) {
        statusSnapshot.set(snapshotKey, snapshot)
      }
      const event = buildPresenceEvent(snapshot, device)
      if (reconcile && currentSnapshot && isNewer && currentSnapshot.onlineStatus !== snapshot.onlineStatus) {
        reconciledEvents.push(event)
      } else {
        seedEvents.push(event)
      }
    }
  })
  deviceRegistry = nextRegistry
  deviceRegistryById = nextRegistryById
  if (store && seedEvents.length) {
    await store.dispatch('iotAlert/seedDeviceStatuses', seedEvents)
  }
  if (store && reconciledEvents.length) {
    for (const event of reconciledEvents) {
      await store.dispatch('iotAlert/receiveDeviceStatus', { event, notify: true })
    }
  }
  return nextRegistry
}

function resolveDevice(message, topicMeta) {
  if (message && message.deviceId != null) {
    const device = deviceRegistryById.get(String(message.deviceId))
    if (device) {
      return device
    }
  }
  if (!topicMeta) {
    return null
  }
  return deviceRegistry.get(deviceRegistryKey(topicMeta.deviceNo)) || null
}

function shouldEmitPresenceAlert(deviceId, onlineStatus, eventTime, retained) {
  const key = String(deviceId)
  const previous = statusSnapshot.get(key)
  const nextTimestamp = parseStatusEventTime(eventTime)
  if (!previous) {
    statusSnapshot.set(key, { onlineStatus, eventTime, eventTimestamp: nextTimestamp })
    return !retained
  }
  const previousTimestamp = previous.eventTimestamp || parseStatusEventTime(previous.eventTime)
  if (nextTimestamp && previousTimestamp && nextTimestamp < previousTimestamp) {
    return false
  }
  const changed = previous.onlineStatus !== onlineStatus
  statusSnapshot.set(key, { onlineStatus, eventTime, eventTimestamp: nextTimestamp })
  return changed
}

function buildPresenceEvent(message, device) {
  const onlineStatus = message.onlineStatus
  const event = message.event || (onlineStatus === '1' ? 'online' : 'offline')
  return {
    id: createAlertId(),
    type: ALERT_TYPES.DEVICE_PRESENCE,
    deviceId: device.deviceId,
    deviceName: device.deviceName || device.deviceNo,
    deviceNo: device.deviceNo,
    deptId: device.deptId,
    onlineStatus,
    event,
    eventTime: message.eventTime || ''
  }
}

function chunk(items, size) {
  const chunks = []
  for (let index = 0; index < items.length; index += size) {
    chunks.push(items.slice(index, index + size))
  }
  return chunks
}

function clearSubscriptionRetry() {
  if (subscriptionRetryTimer) {
    window.clearTimeout(subscriptionRetryTimer)
    subscriptionRetryTimer = null
  }
}

function scheduleSubscriptionRetry(store) {
  if (!started) {
    return
  }
  clearSubscriptionRetry()
  subscriptionRetryTimer = window.setTimeout(() => {
    subscriptionRetryTimer = null
    syncSubscriptions(store)
  }, SUBSCRIPTION_RETRY_DELAY)
}

async function performSubscriptionSync(store, reset = false) {
  if (!connection || !connection.connected) {
    return
  }
  if (reset) {
    subscribedTopics = new Set()
  }
  const desiredTopics = new Set()
  deviceRegistry.forEach(device => {
    const topic = buildDeviceStatusTopic(device.deviceNo)
    if (topic) {
      desiredTopics.add(topic)
    }
  })
  const removedTopics = [...subscribedTopics].filter(topic => !desiredTopics.has(topic))
  const addedTopics = [...desiredTopics].filter(topic => !subscribedTopics.has(topic))
  try {
    for (const topics of chunk(removedTopics, SUBSCRIPTION_BATCH_SIZE)) {
      await connection.unsubscribe(topics)
    }
    for (const topics of chunk(addedTopics, SUBSCRIPTION_BATCH_SIZE)) {
      await connection.subscribe(topics, { qos: 1 })
    }
    subscribedTopics = desiredTopics
    clearSubscriptionRetry()
    store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'connected')
  } catch (error) {
    if (!started) {
      return
    }
    store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'subscription_error')
    scheduleSubscriptionRetry(store)
  }
}

function syncSubscriptions(store, reset = false) {
  subscriptionSyncPromise = subscriptionSyncPromise
    .catch(() => {})
    .then(() => performSubscriptionSync(store, reset))
  return subscriptionSyncPromise
}

function handleMessage(store, topic, payload, packet) {
  let message
  try {
    message = JSON.parse(payload.toString())
  } catch (e) {
    return
  }
  // 采集端发的是 {event:'online'|'offline', timestamp:毫秒}，统一解析成
  // onlineStatus/event/eventTime 之后再往下走，业务侧不用再关心报文差异。
  const status = normalizeStatusPayload(message)
  if (!status) {
    return
  }
  const source = Array.isArray(message) ? (message[0] || {}) : message
  message = Object.assign({}, source, {
    onlineStatus: status.onlineStatus,
    event: status.event,
    eventTime: status.eventTime
  })
  const topicMeta = parseDeviceStatusTopic(topic)
  // 防御性校验：只处理当前组织的主题，避免多组织共用连接时串数据。
  if (topicMeta && getCurrentDeptNo() && topicMeta.deptNo !== getCurrentDeptNo()) {
    return
  }
  const device = resolveDevice(message, topicMeta)
  if (!device || device.deviceId == null) {
    return
  }
  const notify = shouldEmitPresenceAlert(
    device.deviceId,
    message.onlineStatus,
    message.eventTime,
    Boolean(packet && packet.retain)
  )
  store.dispatch('iotAlert/receiveDeviceStatus', {
    event: buildPresenceEvent(message, device),
    notify
  })
}

async function refreshRegistryAndSubscriptions(store) {
  const registry = await loadDeviceRegistry(store, serviceGeneration, true)
  if (!registry) {
    return
  }
  await syncSubscriptions(store)
}

function handleVisibilityChange(store) {
  if (document.visibilityState === 'visible') {
    refreshRegistryAndSubscriptions(store).catch(() => {
      store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'registry_error')
    })
  }
}

function startRegistryRefresh(store) {
  registryRefreshTimer = window.setInterval(() => {
    refreshRegistryAndSubscriptions(store).catch(() => {
      store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'registry_error')
    })
  }, REGISTRY_REFRESH_INTERVAL)
  visibilityHandler = () => handleVisibilityChange(store)
  document.addEventListener('visibilitychange', visibilityHandler)
}

export async function startDevicePresenceAlerts(store) {
  if (startPromise) {
    const pendingStart = startPromise
    await pendingStart
    if (!started) {
      return startDevicePresenceAlerts(store)
    }
    return
  }
  if (started || !MQTT_WS_URL || !store) {
    return Promise.resolve()
  }
  const generation = ++serviceGeneration
  const pendingStart = (async () => {
    started = true
    store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'connecting')
    try {
      const registry = await loadDeviceRegistry(store, generation)
      if (!registry || !started || generation !== serviceGeneration) {
        return
      }
      connection = new MqttConnection({
        url: MQTT_WS_URL,
        clientIdPrefix: 'iot-global-presence-',
        onConnect: () => {
          if (started && generation === serviceGeneration) {
            syncSubscriptions(store, true)
          }
        },
        onMessage: (topic, payload, packet) => {
          if (started && generation === serviceGeneration) {
            handleMessage(store, topic, payload, packet)
          }
        },
        onDisconnect: () => {
          if (started && generation === serviceGeneration) {
            store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'disconnected')
          }
        },
        onReconnect: () => {
          if (started && generation === serviceGeneration) {
            store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'reconnecting')
          }
        },
        onError: () => {
          if (started && generation === serviceGeneration) {
            store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'error')
          }
        }
      })
      connection.connect()
      startRegistryRefresh(store)
    } catch (error) {
      started = false
      store.commit('iotAlert/SET_PRESENCE_CONNECTION_STATE', 'error')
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

export function stopDevicePresenceAlerts() {
  started = false
  serviceGeneration += 1
  registryRequestId += 1
  clearSubscriptionRetry()
  if (registryRefreshTimer) {
    window.clearInterval(registryRefreshTimer)
    registryRefreshTimer = null
  }
  if (visibilityHandler) {
    document.removeEventListener('visibilitychange', visibilityHandler)
    visibilityHandler = null
  }
  if (connection) {
    connection.disconnect()
    connection = null
  }
  deviceRegistry = new Map()
  deviceRegistryById = new Map()
  statusSnapshot = new Map()
  subscribedTopics = new Set()
  subscriptionSyncPromise = Promise.resolve()
}

export function refreshDevicePresenceRegistry(store) {
  if (!started) {
    return Promise.resolve()
  }
  return refreshRegistryAndSubscriptions(store)
}
