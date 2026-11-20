import request from '../utils/request'

/**
 * 获取当前宠主名下的所有宠物
 * @param {Number|String} ownerId (可选，若不传则从通用列表过滤)
 */
export function getMyPets(ownerId) {
  if (ownerId) {
    return request.get(`/pets/owner/${ownerId}`)
  }
  return request.get('/pets')
}

/**
 * 获取宠物档案详情
 * @param {Number|String} id 宠物ID
 */
export function getPetDetail(id) {
  return request.get(`/pets/${id}`)
}

/**
 * 新增宠物档案
 * @param {Object} data { name, species, breed, gender, birthDate, isNeutered, allergyHistory, weight, avatar }
 */
export function addPet(data) {
  return request.post('/pets', data)
}

/**
 * 更新宠物档案
 * @param {Number|String} id 宠物ID
 * @param {Object} data
 */
export function updatePet(id, data) {
  return request.put(`/pets/${id}`, data)
}

/**
 * 逻辑删除宠物
 * @param {Number|String} id 宠物ID
 */
export function deletePet(id) {
  return request.delete(`/pets/${id}`)
}

/**
 * 获取宠物历史体重记录 (用于成长曲线绘制)
 * @param {Number|String} id 宠物ID
 */
export function getPetWeightHistory(id) {
  return request.get(`/records/pet/${id}/timeline`)
}
