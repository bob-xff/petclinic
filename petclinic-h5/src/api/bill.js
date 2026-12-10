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

export function getBillItems(id) {
  return request.get(`/bills/${id}/items`)
}

/**
 * 在线缴费结算账单（训练演示环境模拟支付通道，提交真实数据库支付状态流转）
 * @param {Number|String} id 账单ID
 * @param {Object} data { payMethod, amount }
 */
export function payBill(id, data = {}) {
  return request.put('/bills/pay', {
    billId: id,
    ...data
  })
}
