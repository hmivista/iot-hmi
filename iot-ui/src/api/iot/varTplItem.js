import request from '@/utils/request'

export function listVarTplItem(query) {
  return request({
    url: '/vartpl/variable/list',
    method: 'get',
    params: query
  })
}

export function getVarTplItem(varItemId) {
  return request({
    url: '/vartpl/variable/' + varItemId,
    method: 'get'
  })
}

export function addVarTplItem(data) {
  return request({
    url: '/vartpl/variable',
    method: 'post',
    data: data
  })
}

export function updateVarTplItem(data) {
  return request({
    url: '/vartpl/variable',
    method: 'put',
    data: data
  })
}

export function delVarTplItem(varItemId) {
  return request({
    url: '/vartpl/variable/' + varItemId,
    method: 'delete'
  })
}

export function updateVarTplItemSort(data) {
  return request({
    url: '/vartpl/variable/updateSort',
    method: 'put',
    data: data
  })
}

export function moveVarTplItemGroup(data) {
  return request({
    url: '/vartpl/variable/moveGroup',
    method: 'put',
    data: data
  })
}

