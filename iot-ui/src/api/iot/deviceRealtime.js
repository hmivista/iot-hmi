import request from '@/utils/request'

/**
 * Device realtime / history APIs.
 *
 * Storage design:
 * - realtime (current value + update time): MySQL iot_device_realtime
 *   (unique key device_id + data_identifier) mirrored to a Redis hot cache.
 * - history: per-device table iot_device_history_{deviceNo}, month-partitioned;
 *   queried by time range, never scanned for "latest value".
 */

// Latest values of a device (device detail current value)
export function fetchDeviceRealtimeValues(deviceId) {
  return request({
    url: '/iot/device/realtime/' + deviceId,
    method: 'get'
  })
}

// Device detail variable overview: variable definitions + realtime values of current page
export function fetchDeviceVariableOverview(params) {
  const deviceId = params.deviceId
  return request({
    url: '/iot/device/' + deviceId + '/variable-overview',
    method: 'get',
    params: {
      varGroupId: params.varGroupId,
      varType: params.varType,
      varName: params.varName,
      dataIdentifier: params.dataIdentifier,
      pageNum: params.pageNum,
      pageSize: params.pageSize
    }
  })
}

// History samples for charts.
// params: { deviceId, dataIdentifier?, beginTime?, endTime?, limit? }
export function fetchDeviceHistoryValues(params) {
  return request({
    url: '/iot/deviceLog/history',
    method: 'get',
    params
  })
}

export function writeDeviceVariable(data) {
  return request({
    url: '/iot/device/runtime/write',
    method: 'post',
    data
  })
}

export function collectDeviceVariable(data) {
  return request({
    url: '/iot/device/runtime/collect',
    method: 'post',
    data
  })
}

export function inputDeviceVariable(data) {
  return request({
    url: '/iot/device/runtime/input',
    method: 'post',
    data
  })
}
