import request from '@/utils/request'

/** 读取当前组织的企业资料配置（控制台名称 / logo / 主题） */
export function getBrandConfig() {
  return request({
    url: '/system/brand',
    method: 'get'
  })
}

/** 保存当前组织的企业资料配置，只需传要修改的字段 */
export function updateBrandConfig(data) {
  return request({
    url: '/system/brand',
    method: 'put',
    data: data
  })
}
