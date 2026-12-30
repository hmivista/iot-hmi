import { Notification } from 'element-ui'
import router from '@/router'
import i18n from '@/lang'
import { ALERT_TYPES } from './alertTypes'

// Alarm levels share one triangle glyph; color is driven by the variant class.
const ALARM_TRIANGLE_ICON = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 8v5"/><path d="M12 17h.01"/><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/></svg>'

const ICONS = {
  'presence-online': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.5l4 4L19 7.5"/></svg>',
  'presence-offline': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M6 12h12"/></svg>',
  alarm: ALARM_TRIANGLE_ICON,
  'alarm-normal': ALARM_TRIANGLE_ICON,
  'alarm-important': ALARM_TRIANGLE_ICON,
  'alarm-critical': ALARM_TRIANGLE_ICON,
  'alarm-recovery': '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><path d="M9 12l2 2 4-4"/></svg>'
}

const ALARM_LEVEL_VARIANTS = {
  0: 'alarm-normal',
  1: 'alarm-important',
  2: 'alarm-critical'
}

const ALARM_LEVEL_LABEL_KEYS = {
  0: 'alarm.notification.levelNormal',
  1: 'alarm.notification.levelImportant',
  2: 'alarm.notification.levelCritical'
}

function t(key) {
  return i18n.t(key)
}

function escapeHtml(text) {
  return String(text || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function buildMetaItem(label, value) {
  if (!value) {
    return ''
  }
  return `<div class="iot-alert-card__meta-row">
    <span class="iot-alert-card__meta-label">${escapeHtml(label)}</span>
    <span class="iot-alert-card__meta-value">${escapeHtml(value)}</span>
  </div>`
}

function buildCardHtml(options) {
  const icon = ICONS[options.variant] || ICONS.alarm
  const metaItems = (options.meta || [])
    .map(item => buildMetaItem(item.label, item.value))
    .filter(Boolean)
    .join('')
  const metaHtml = metaItems ? `<div class="iot-alert-card__meta">${metaItems}</div>` : ''
  const hintHtml = options.hint
    ? `<div class="iot-alert-card__hint">${escapeHtml(options.hint)}</div>`
    : ''

  return `
    <div class="iot-alert-card">
      <div class="iot-alert-card__header">
        <div class="iot-alert-card__icon iot-alert-card__icon--${options.variant}">${icon}</div>
        <div class="iot-alert-card__headline">
          <div class="iot-alert-card__title">${escapeHtml(options.title)}</div>
          <div class="iot-alert-card__subtitle">${escapeHtml(options.subtitle || '')}</div>
        </div>
      </div>
      ${metaHtml}
      <div class="iot-alert-card__detail">${escapeHtml(options.detail || '')}</div>
      ${hintHtml}
    </div>
  `.trim()
}

const activeNotifications = []
const NOTIFICATION_TOP = 72
const NOTIFICATION_GAP = 10
const ALARM_NOTIFICATION_DURATION = 8000
const variableAlarmNotifications = new Map()

function relayoutNotifications() {
  let top = NOTIFICATION_TOP
  activeNotifications.forEach((entry, index) => {
    const element = entry.instance && entry.instance.$el
    if (!element) {
      return
    }
    element.style.top = top + 'px'
    element.style.zIndex = String(4000 - index)
    top += element.offsetHeight + NOTIFICATION_GAP
  })
}

function scheduleNotificationLayout() {
  window.requestAnimationFrame(() => {
    relayoutNotifications()
    window.requestAnimationFrame(relayoutNotifications)
  })
}

function removeNotification(entry) {
  const index = activeNotifications.indexOf(entry)
  if (index !== -1) {
    activeNotifications.splice(index, 1)
  }
  scheduleNotificationLayout()
  window.setTimeout(relayoutNotifications, 320)
}

function presentStyledNotification(options) {
  const entry = { instance: null }
  const instance = Notification({
    title: ' ',
    message: buildCardHtml(options),
    dangerouslyUseHTMLString: true,
    customClass: `iot-notification iot-notification--${options.variant}`,
    duration: options.duration === undefined ? 6000 : options.duration,
    position: 'top-right',
    offset: NOTIFICATION_TOP,
    showClose: true,
    onClick: options.onClick,
    onClose: () => {
      removeNotification(entry)
      if (options.onClose) {
        options.onClose(entry)
      }
    }
  })
  entry.instance = instance
  activeNotifications.unshift(entry)
  scheduleNotificationLayout()
  return entry
}

function navigateToDevice(deviceId) {
  if (deviceId != null && deviceId !== '') {
    router.push('/device/ViewDeviceDetail/' + deviceId).catch(() => {})
  }
}

function navigateToAlarmLog(alert) {
  const query = {}
  if (alert && alert.ruleId != null && alert.ruleId !== '') {
    query.ruleId = String(alert.ruleId)
  }
  if (alert && alert.ruleName) {
    query.ruleName = alert.ruleName
  }
  if (alert && alert.deviceNo) {
    query.deviceNo = alert.deviceNo
  }
  if (alert && (alert.recovered || alert.event === 'recovery' || alert.alarmState === 'RECOVERED')) {
    query.eventType = 2
  } else if (alert) {
    query.eventType = 1
  }
  router.push({ path: '/alarm/ViewAlarmLog', query }).catch(() => {})
}

function navigateToDevicePresenceLog(deviceId) {
  if (deviceId != null && deviceId !== '') {
    router.push({
      path: '/device/ViewDeviceDetail/' + deviceId,
      query: { tab: 'presenceLog' }
    }).catch(() => {})
  }
}

function unknownDeviceLabel(alert) {
  return alert.deviceName || alert.deviceNo || t('alarm.notification.unknownDevice')
}

function alarmLevelMeta(level) {
  const num = Number(level)
  return {
    variant: ALARM_LEVEL_VARIANTS[num] || ALARM_LEVEL_VARIANTS[0]
  }
}

function alarmLevelVariant(level) {
  return alarmLevelMeta(level).variant
}

function alarmLevelLabel(level) {
  const num = Number(level)
  return t(ALARM_LEVEL_LABEL_KEYS[num] || ALARM_LEVEL_LABEL_KEYS[0])
}

function presentDevicePresenceAlert(alert) {
  const isOnline = alert.onlineStatus === '1' || alert.event === 'online'
  presentStyledNotification({
    variant: isOnline ? 'presence-online' : 'presence-offline',
    title: isOnline ? t('alarm.notification.presenceOnlineTitle') : t('alarm.notification.presenceOfflineTitle'),
    subtitle: unknownDeviceLabel(alert),
    meta: [
      { label: t('alarm.notification.deviceName'), value: alert.deviceName },
      { label: t('alarm.notification.deviceNo'), value: alert.deviceNo },
      { label: t('alarm.notification.time'), value: alert.eventTime }
    ],
    detail: isOnline
      ? t('alarm.notification.presenceOnlineDetail')
      : t('alarm.notification.presenceOfflineDetail'),
    hint: t('alarm.notification.viewDeviceLog'),
    duration: isOnline ? 5000 : 8000,
    onClick: () => navigateToDevicePresenceLog(alert.deviceId)
  })
}

function isVariableAlarmRecovery(alert) {
  return alert.type === ALERT_TYPES.VARIABLE_ALARM_RECOVERY
    || alert.recovered
    || alert.event === 'recovery'
    || alert.alarmState === 'RECOVERED'
}

function variableAlarmNotificationKey(alert) {
  if (alert.ruleId != null && alert.ruleId !== '') {
    return `rule:${alert.ruleId}`
  }
  return `device:${alert.deviceId || alert.deviceNo || 'unknown'}:rule:${alert.ruleName || 'unknown'}`
}

function closeVariableAlarmNotification(key) {
  const entry = variableAlarmNotifications.get(key)
  if (entry && entry.instance) {
    entry.instance.close()
  }
}

function presentVariableAlarmAlert(alert) {
  const recovered = isVariableAlarmRecovery(alert)
  const levelVariant = alarmLevelVariant(alert.alarmLevel)
  const notificationKey = variableAlarmNotificationKey(alert)
  // A recovery supersedes an outstanding alarm popup for the same rule; a
  // re-alarm likewise supersedes its previous recovery popup.
  closeVariableAlarmNotification(notificationKey)

  const entry = presentStyledNotification({
    variant: recovered ? 'alarm-recovery' : levelVariant,
    title: recovered ? t('alarm.notification.recoveryTitle') : alarmLevelLabel(alert.alarmLevel),
    subtitle: alert.ruleName || unknownDeviceLabel(alert),
    meta: [
      { label: t('alarm.notification.rule'), value: alert.ruleName },
      { label: t('alarm.notification.device'), value: alert.deviceName || alert.deviceNo },
      { label: t('alarm.notification.level'), value: recovered ? '' : alarmLevelLabel(alert.alarmLevel) },
      { label: t('alarm.notification.alarmValue'), value: alert.alarmValue },
      { label: t('alarm.notification.time'), value: alert.eventTime || alert.alarmTime }
    ],
    detail: recovered
      ? (alert.message || t('alarm.notification.recoveryDefaultDetail'))
      : (alert.message || t('alarm.notification.alarmDefaultDetail')),
    hint: t('alarm.notification.viewAlarmDetail'),
    duration: ALARM_NOTIFICATION_DURATION,
    onClick: () => navigateToAlarmLog(alert),
    onClose: () => {
      if (variableAlarmNotifications.get(notificationKey) === entry) {
        variableAlarmNotifications.delete(notificationKey)
      }
    }
  })
  variableAlarmNotifications.set(notificationKey, entry)
}

export function presentAlert(alert) {
  if (!alert) {
    return
  }
  if (alert.type === ALERT_TYPES.DEVICE_PRESENCE) {
    presentDevicePresenceAlert(alert)
    return
  }
  if (alert.type === ALERT_TYPES.VARIABLE_ALARM || alert.type === ALERT_TYPES.VARIABLE_ALARM_RECOVERY) {
    presentVariableAlarmAlert(alert)
  }
}

export function closeActiveAlerts() {
  const entries = activeNotifications.slice()
  activeNotifications.length = 0
  variableAlarmNotifications.clear()
  entries.forEach(entry => {
    if (entry.instance) {
      entry.instance.close()
    }
  })
}
