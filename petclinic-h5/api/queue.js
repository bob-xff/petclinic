import request from '../utils/request'

/**
 * 获取当前宠主名下的有效排队叫号票
 */
export function getMyQueueTickets() {
  return request.get('/queue/waiting')
}

/**
 * 获取指定排队票详情与前面等待人数 (规则4: 3诊室并行叫号)
 * @param {Number|String} ticketId
 */
export function getTicketDetail(ticketId) {
  return request.get(`/queue/ticket/${ticketId}`)
}

/**
 * 查看指定科室/诊室的当前排队状态与叫号进度
 * @param {Number|String} deptId
 */
export function getDepartmentQueue(deptId) {
  return request.get('/queue/screen/active', { deptId })
}

/**
 * 宠物主到达门诊自主 扫码签到 (规则3: 预约前30分钟可签到)
 * @param {Number|String} appointmentId
 */
export function checkInAppointment(appointmentId) {
  return request.put(`/appointments/${appointmentId}/check-in`)
}
