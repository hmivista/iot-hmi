import request from '@/utils/request'

// 提交问题反馈（任意登录用户可提交，主键/状态/提交人由服务端决定）
export function addIssueReport(data) {
  return request({
    url: '/iot/issue/report',
    method: 'post',
    data: data
  })
}

// 上传反馈附件：走 /file/upload（带 category 归档目录），返回 /feedback/日期/文件名 相对路径
export function uploadIssueAttachment(formData) {
  return request({
    url: '/file/upload',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    data: formData,
    timeout: 60000
  })
}

// 查询问题反馈列表
export function listIssueReport(query) {
  return request({
    url: '/iot/issue/report/list',
    method: 'get',
    params: query
  })
}

// 查询问题反馈详细
export function getIssueReport(id) {
  return request({
    url: '/iot/issue/report/' + id,
    method: 'get'
  })
}

// 处理问题反馈（标记已处理、填写处理备注）
export function updateIssueReport(data) {
  return request({
    url: '/iot/issue/report',
    method: 'put',
    data: data
  })
}

// 删除问题反馈
export function delIssueReport(ids) {
  return request({
    url: '/iot/issue/report/' + ids,
    method: 'delete'
  })
}
