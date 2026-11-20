import request from '../utils/request'

/**
 * 分页获取门诊历史病历列表 (规则10: 宠主只看自己的宠物病历)
 * @param {Object} params { petId, ownerId, pageNum, pageSize }
 */
export function getMyRecords(params) {
  return request.get('/records/page', params)
}

/**
 * 获取完整电子病历详情 (包含主诉、诊断、体重、处方明细、检查申请与追加日志)
 * (规则6: 主诉/诊断/体重必填；处方关联诊断；提交后不可改，只能追加修正)
 * @param {Number|String} id 病历ID
 */
export function getRecordDetail(id) {
  return request.get(`/records/${id}`)
}

/**
 * 获取指定宠物的全生命周期病历时间线 (就诊、疫苗、驱虫、化验综合流)
 * @param {Number|String} petId
 */
export function getPetTimeline(petId) {
  return request.get(`/records/pet/${petId}/timeline`)
}
