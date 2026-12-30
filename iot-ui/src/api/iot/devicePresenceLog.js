import request from '@/utils/request'

/**
 * Device presence log APIs.
 *
 * Records are written when MQTT status uplink successfully updates device online status.
 */

export function listDevicePresenceLog(query) {
  return request({
    url: '/iot/deviceLog/presence/list',
    method: 'get',
    params: query
  })
}
