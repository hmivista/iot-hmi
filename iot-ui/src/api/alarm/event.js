import request from '@/utils/request'

export function listAlarmEvent(query) {
  return request({
    url: '/alarm/event/list',
    method: 'get',
    params: query
  })
}

export function getAlarmEvent(id) {
  return request({
    url: '/alarm/event/' + id,
    method: 'get'
  })
}
