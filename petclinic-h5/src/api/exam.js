import request from '../utils/request'

/**
 * 获取当前宠主的检验检查单与化验报告列表
 * @param {Object} params { petId }
 */
export function getMyExams(params = {}) {
  return request.get('/exams/my', params)
}

/**
 * 获取指定诊次的检查项目列表
 * @param {Number|String} visitId
 */
export function getExamsByVisit(visitId) {
  return request.get(`/exams/visit/${visitId}`)
}

/**
 * 获取单张检验检查单详情
 * @param {Number|String} id
 */
export function getExamDetail(id) {
  return request.get(`/exams/${id}`)
}
