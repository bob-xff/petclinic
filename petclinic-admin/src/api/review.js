import request from '@/utils/request'

/**
 * 就诊满意度评价与质控审核 API
 */

// 分页查询评价列表（支持按星级、审核状态筛选）
export function listReviews(params) {
  return request({
    url: '/reviews',
    method: 'get',
    params
  })
}

// 评价审核操作（通过 status=1 / 隐藏屏蔽 status=2）
export function auditReview(id, data) {
  return request({
    url: `/reviews/${id}/audit`,
    method: 'post',
    data
  })
}

// 诊所官方回复宠主评价
export function replyReview(id, data) {
  return request({
    url: `/reviews/${id}/reply`,
    method: 'post',
    data
  })
}
