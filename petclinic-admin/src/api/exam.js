import request from '@/utils/request'

/**
 * 检验检查与报告回填 API
 * 支持 8 大常见宠物检验项目（血常规、生化、B超、DR、粪便等）
 */

// 分页查询检验检查单列表
export function listExamOrders(params) {
  return request({
    url: '/exams',
    method: 'get',
    params
  })
}

// 查询检查单详情
export function getExamOrderById(id) {
  return request({
    url: `/exams/${id}`,
    method: 'get'
  })
}

// 门诊兽医开具检查申请单
export function createExamOrder(data) {
  return request({
    url: '/exams',
    method: 'post',
    data
  })
}

// 检验员回填检查报告与指标判异
export function fillExamReport(id, data) {
  return request({
    url: `/exams/${id}/report`,
    method: 'post',
    data
  })
}

// 上传检查影像或报告单图片
export function uploadExamImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/exams/upload',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
