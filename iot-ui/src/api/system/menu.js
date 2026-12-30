import request from '@/utils/request'

// 查询菜单列表
export function listMenu(query) {
  return request({
    url: '/system/menu/list',
    method: 'get',
    params: query
  })
}

// 查询菜单详细
export function getMenu(menuId) {
  return request({
    url: '/system/menu/' + menuId,
    method: 'get'
  })
}

// 查询菜单下拉树结构
export function treeselect() {
  return request({
    url: '/system/menu/treeselect',
    method: 'get'
  })
}

// 根据角色ID查询菜单下拉树结构
export function roleMenuTreeselect(roleId) {
  return request({
    url: '/system/menu/roleMenuTreeselect/' + roleId,
    method: 'get'
  })
}

// 新增菜单
export function addMenu(data) {
  return request({
    url: '/system/menu',
    method: 'post',
    data: data
  })
}

// 修改菜单
export function updateMenu(data) {
  return request({
    url: '/system/menu',
    method: 'put',
    data: data
  })
}

// 保存菜单排序
export function updateMenuSort(data) {
  return request({
    url: '/system/menu/updateSort',
    method: 'put',
    data: data
  })
}

// 删除菜单
export function delMenu(menuId) {
  return request({
    url: '/system/menu/' + menuId,
    method: 'delete'
  })
}

// 组织菜单池：平台默认菜单 + 该组织已启用的菜单
export function menuPoolOverview(deptNo) {
  return request({
    url: '/system/menu/pool/overview',
    method: 'get',
    params: { deptNo: deptNo }
  })
}

// 提交组织启用的菜单集合（缺的补、多的删）
export function menuPoolSync(deptNo, menuIds, mode) {
  return request({
    url: '/system/menu/pool/sync',
    method: 'post',
    data: { deptNo: deptNo, menuIds: menuIds, mode: mode || 'custom' }
  })
}

// 保存单条菜单的自定义名称/英文名/图标（只写自定义快照，点保存时统一落库）
export function menuPoolCustom(deptNo, data) {
  return request({
    url: '/system/menu/pool/custom',
    method: 'post',
    data: { deptNo: deptNo, ...data }
  })
}

// 平台「配置租户菜单」：全量平台菜单 + 租户通用默认菜单
export function tenantDefaultOverview() {
  return request({
    url: '/system/menu/pool/tenant-default',
    method: 'get'
  })
}

// 保存租户通用默认菜单（整表替换）
export function tenantDefaultSync(menuIds) {
  return request({
    url: '/system/menu/pool/tenant-default/sync',
    method: 'post',
    data: { menuIds: menuIds }
  })
}

// 保存组织菜单来源：default=系统默认菜单 custom=自定义菜单
export function menuPoolMode(deptNo, mode) {
  return request({
    url: '/system/menu/pool/mode',
    method: 'post',
    data: { deptNo, mode }
  })
}

// 组织在「自定义菜单」里新增自建菜单（外部链接 / 内嵌页面 / 菜单组）
export function createOwnMenu(data) {
  return request({
    url: '/system/menu/pool/own',
    method: 'post',
    data
  })
}

// 修改自建菜单
export function updateOwnMenu(data) {
  return request({
    url: '/system/menu/pool/own',
    method: 'put',
    data
  })
}

// 删除自建菜单（连同自建子级）
export function removeOwnMenu(menuId, deptNo) {
  return request({
    url: '/system/menu/pool/own/' + menuId,
    method: 'delete',
    params: { deptNo }
  })
}

// 调整租户通用默认菜单的先后顺序（写平台菜单 order_num，传新的 id 顺序）
export function reorderTenantDefaultMenus(menuIds) {
  return request({
    url: '/system/menu/pool/tenant-default/order',
    method: 'put',
    data: { menuIds: menuIds }
  })
}

// 调整自定义菜单里的先后顺序（同一父级内部重排，传新的 id 顺序）
export function reorderMenus(deptNo, menuIds) {
  return request({
    url: '/system/menu/pool/order',
    method: 'put',
    data: { deptNo, menuIds }
  })
}
