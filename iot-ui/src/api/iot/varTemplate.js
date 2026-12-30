import request from '@/utils/request'

export function listVarTemplate(query) {
  return request({
    url: '/iot/varTemplate/list',
    method: 'get',
    params: query
  })
}

export function getVarTemplate(varTplId) {
  return request({
    url: '/iot/varTemplate/' + varTplId,
    method: 'get'
  })
}

export function addVarTemplate(data) {
  return request({
    url: '/iot/varTemplate',
    method: 'post',
    data: data
  })
}

export function updateVarTemplate(data) {
  return request({
    url: '/iot/varTemplate',
    method: 'put',
    data: data
  })
}

export function delVarTemplate(varTplId) {
  return request({
    url: '/iot/varTemplate/' + varTplId,
    method: 'delete'
  })
}

export function updateVarTemplateSort(data) {
  return request({
    url: '/iot/varTemplate/updateSort',
    method: 'put',
    data: data
  })
}

// 复制变量模板（连同它下面的分组和变量项一起复制）
// 后端在一个事务里完成三层复制，并把变量项重新挂到新的分组上。
export function copyVarTemplate(data) {
  return request({
    url: '/iot/varTemplate/copy',
    method: 'post',
    data: data
  })
}
