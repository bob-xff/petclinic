import request from '@/utils/request'

/**
 * 数据字典与药品收费目录 API
 */

// 根据字典类型获取键值对（科室、宠物类型、接种类别等）
export function getDictByType(type) {
  return request({
    url: `/dicts/type/${type}`,
    method: 'get'
  })
}

// 分页查询字典列表
export function listDicts(params) {
  return request({
    url: '/dicts',
    method: 'get',
    params
  })
}

// 保存字典项
export function saveDict(data) {
  return request({
    url: '/dicts',
    method: 'post',
    data
  })
}

// 删除字典项
export function deleteDict(id) {
  return request({
    url: `/dicts/${id}`,
    method: 'delete'
  })
}

// 分页查询药品耗材及收费项目目录
export function listDrugs(params) {
  return request({
    url: '/dicts/drugs',
    method: 'get',
    params
  })
}

// 保存药品或诊疗收费项目
export function saveDrug(data) {
  return request({
    url: '/dicts/drugs',
    method: 'post',
    data
  })
}

// 删除药品或收费项目
export function deleteDrug(id) {
  return request({
    url: `/dicts/drugs/${id}`,
    method: 'delete'
  })
}
