import request from '@/utils/request'

/**
 * 处方明细与发药管理 API
 * 规则：处方关联诊断；开立后关联待缴费账单；必须先支付后发药
 */

// 根据就诊 ID 获取处方及明细项
export function getPrescriptionByVisitId(visitId) {
  return request({
    url: `/prescriptions/visit/${visitId}`,
    method: 'get'
  })
}

// 暂存处方草稿
export function savePrescription(data) {
  return request({
    url: '/prescriptions/draft',
    method: 'post',
    data
  })
}

// 正式开具处方（关联诊断，汇总金额入账单）
export function submitPrescription(data) {
  return request({
    url: '/prescriptions',
    method: 'post',
    data
  })
}

// 处方分页列表（前台/药房查验）
export function listPrescriptions(params) {
  return request({
    url: '/prescriptions',
    method: 'get',
    params
  })
}

// 药房确认发药（先验付款状态为已支付）
export function dispensePrescription(prescriptionId) {
  return request({
    url: `/prescriptions/${prescriptionId}/dispense`,
    method: 'post'
  })
}
