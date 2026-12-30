import request from '@/utils/request'

export function listAlarmRule(query) {
  return request({
    url: '/alarm/rule/list',
    method: 'get',
    params: query
  })
}

export function getAlarmRule(id) {
  return request({
    url: '/alarm/rule/' + id,
    method: 'get'
  })
}

export function addAlarmRule(data) {
  return request({
    url: '/alarm/rule',
    method: 'post',
    data: data
  })
}

export function updateAlarmRule(data) {
  return request({
    url: '/alarm/rule',
    method: 'put',
    data: data
  })
}

export function delAlarmRule(ids) {
  return request({
    url: '/alarm/rule/' + ids,
    method: 'delete'
  })
}

export function getAlarmingVariables(deviceNo) {
  return request({
    url: '/alarm/rule/alarming-variables',
    method: 'get',
    params: { deviceNo }
  })
}
