import request from '@/utils/request'

/**
 * 门诊就诊流转与状态机 API
 * 状态机：已预约 -> 候诊中 -> 就诊中 -> 待缴费 -> 已完成（异常：已取消、爽约、已过号）
 */

// 分页查询就诊记录
export function listVisits(params) {
  return request({
    url: '/visits',
    method: 'get',
    params
  })
}

// 获取就诊详情
export function getVisitById(id) {
  return request({
    url: `/visits/${id}`,
    method: 'get'
  })
}

// 医生开始接诊
export function startVisit(visitId) {
  return request({
    url: `/visits/${visitId}/start`,
    method: 'post'
  })
}

// 医生完成接诊（提交病历与处方后，状态流转为待缴费）
export function finishVisit(visitId, data = {}) {
  return request({
    url: `/visits/${visitId}/finish`,
    method: 'post',
    data
  })
}

// 今日门诊概览统计（待诊、在诊、完成、爽约数）
export function getTodayVisitStats() {
  return request({
    url: '/visits/today-stats',
    method: 'get'
  })
}

// 院长经营看板聚合统计（真实数据库汇总）
export function getDashboardStats(params = {}) {
  return request({
    url: '/visits/dashboard-stats',
    method: 'get',
    params
  })
}
