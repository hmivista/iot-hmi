export const ALERT_TYPES = {
  DEVICE_PRESENCE: 'DEVICE_PRESENCE',
  VARIABLE_ALARM: 'VARIABLE_ALARM',
  VARIABLE_ALARM_RECOVERY: 'VARIABLE_ALARM_RECOVERY'
}

export function createAlertId() {
  return 'alert-' + Date.now() + '-' + Math.random().toString(16).slice(2, 8)
}
