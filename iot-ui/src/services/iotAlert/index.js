import { startDevicePresenceAlerts, stopDevicePresenceAlerts } from './devicePresenceService'
import { startVariableAlarmAlerts, stopVariableAlarmAlerts } from './variableAlarmService'

/**
 * Global IoT alert services entry.
 */
export async function startGlobalAlertServices(store) {
  await Promise.all([
    startDevicePresenceAlerts(store),
    startVariableAlarmAlerts(store)
  ])
}

export function stopGlobalAlertServices() {
  stopDevicePresenceAlerts()
  stopVariableAlarmAlerts()
}
