import request from '@/utils/request'

/**
 * 宠物主（客户档案）相关 API
 */

// 分页查询宠物主列表
export function listOwners(params) {
  return request({
    url: '/owners',
    method: 'get',
    params
  })
}

// 查询宠物主详情
export function getOwnerById(id) {
  return request({
    url: `/owners/${id}`,
    method: 'get'
  })
}

// 新建客户建档
export function createOwner(data) {
  return request({
    url: '/owners',
    method: 'post',
    data
  })
}

// 修改客户资料
export function updateOwner(id, data) {
  return request({
    url: `/owners/${id}`,
    method: 'put',
    data
  })
}

// 获取某宠主名下的全部宠物
export function getOwnerPets(ownerId) {
  return request({
    url: `/owners/${ownerId}/pets`,
    method: 'get'
  })
}

// 解除爽约限制 / 重置爽约次数
export function resetOwnerMissCount(id) {
  return request({
    url: `/owners/${id}/reset-miss-count`,
    method: 'post'
  })
}
