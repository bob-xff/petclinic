import request from '@/utils/request'

/**
 * 宠物档案相关 API
 */

// 分页查询宠物列表
export function listPets(params) {
  return request({
    url: '/pets',
    method: 'get',
    params
  })
}

// 获取宠物详情
export function getPetById(id) {
  return request({
    url: `/pets/${id}`,
    method: 'get'
  })
}

// 新建宠物档案
export function createPet(data) {
  return request({
    url: '/pets',
    method: 'post',
    data
  })
}

// 更新宠物档案
export function updatePet(id, data) {
  return request({
    url: `/pets/${id}`,
    method: 'put',
    data
  })
}

// 删除宠物档案（逻辑删除）
export function deletePet(id) {
  return request({
    url: `/pets/${id}`,
    method: 'delete'
  })
}

// 获取宠物历史体重记录（供 ECharts 体重成长曲线渲染）
export function getPetWeightHistory(petId) {
  return request({
    url: `/pets/${petId}/weights`,
    method: 'get'
  })
}
