import request from '@/utils/request'

/**
 * 门诊收费与退款管理 API
 * 规则：先诊后付；未发药可退，已执行化验/检查不可退
 */

// 分页查询收费单
export function listBills(params) {
  return request({
    url: '/bills',
    method: 'get',
    params
  })
}

// 查询账单明细（含费用项目与执行状态）
export function getBillById(id) {
  return request({
    url: `/bills/${id}`,
    method: 'get'
  })
}

// 查询账单条目明细列表
export function getBillItems(id) {
  return request({
    url: `/bills/${id}/items`,
    method: 'get'
  })
}

// 根据就诊 ID 获取关联账单
export function getBillByVisitId(visitId) {
  return request({
    url: `/bills/visit/${visitId}`,
    method: 'get'
  })
}

// 前台确认收费 / 模拟在线支付
export function payBill(id, data = {}) {
  return request({
    url: `/bills/${id}/pay`,
    method: 'put',
    data: {
      billId: id,
      ...data
    }
  })
}

// 办理退费（严格校验未发药与未执行项目）
export function refundBill(id, data = {}) {
  return request({
    url: `/bills/${id}/refund`,
    method: 'put',
    data: {
      billId: id,
      ...data
    }
  })
}
