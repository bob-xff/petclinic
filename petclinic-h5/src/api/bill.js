import request from '../utils/request'

/**
 * 获取我的门诊账单列表 (规则7: 先诊后付，状态 0:待支付, 1:已支付, 2:部分退款, 3:全额退款)
 * @param {Object} params { payStatus, pageNum, pageSize }
 */
export function getMyBills(params) {
  return request.get('/bills', params)
}

/**
 * 获取账单费用明细 (诊金、处方药、化验检查、处置耗材)
 * @param {Number|String} id 账单ID
 */
export function getBillDetail(id) {
  return request.get(`/bills/${id}`)
}

/**
 * 模拟在线支付账单 (模拟微信/支付宝快捷扣费)
 * @param {Number|String} id 账单ID
 * @param {Object} data { payMethod, amount }
 */
export function payBill(id, data = {}) {
  return request.put('/bills/pay', {
    billId: id,
    ...data
  })
}
