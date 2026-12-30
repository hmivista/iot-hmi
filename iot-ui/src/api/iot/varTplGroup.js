import request from '@/utils/request'

export function listVarTplGroup(query) {
  return request({
    url: '/vartpl/group/list',
    method: 'get',
    params: query
  })
}

export function getVarTplGroup(varGroupId) {
  return request({
    url: '/vartpl/group/' + varGroupId,
    method: 'get'
  })
}

export function addVarTplGroup(data) {
  return request({
    url: '/vartpl/group',
    method: 'post',
    data: data
  })
}

export function updateVarTplGroup(data) {
  return request({
    url: '/vartpl/group',
    method: 'put',
    data: data
  })
}

export function delVarTplGroup(varGroupId) {
  return request({
    url: '/vartpl/group/' + varGroupId,
    method: 'delete'
  })
}

export function enableVarTplGroup(varTplId) {
  return request({
    url: '/vartpl/group/enable/' + varTplId,
    method: 'put'
  })
}

export function disableVarTplGroup(varTplId) {
  return request({
    url: '/vartpl/group/disable/' + varTplId,
    method: 'put'
  })
}
