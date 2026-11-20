import request from '../utils/request'

/**
 * 获取科室列表 (内科, 外科, 猫科, 疫苗绝育科等)
 */
export function getDepartments() {
  return request.get('/depts')
}

/**
 * 按科室获取医生列表
 * @param {Object} params { deptId }
 */
export function getDoctors(params) {
  return request.get('/doctors', params)
}

/**
 * 获取医生详情
 * @param {Number|String} doctorId
 */
export function getDoctorDetail(doctorId) {
  return request.get(`/doctors/${doctorId}`)
}

/**
 * 查询医生未来7天的排班与号源情况 (规则1: 可约未来7天)
 * @param {Number|String} doctorId
 * @param {Object} params { startDate, endDate }
 */
export function getDoctorSchedules(doctorId, params) {
  return request.get('/schedules/available', { doctorId, ...params })
}

/**
 * 查询指定排班30分钟时段的号源余量 (规则1: 30分钟1slot，每slot 2名额)
 * @param {Number|String} scheduleId
 */
export function getAvailableSlots(scheduleId) {
  return request.get(`/schedules/${scheduleId}`)
}

/**
 * 提交门诊挂号预约 (规则5: 一次诊次 = 一只宠物)
 * @param {Object} data { petId, doctorId, scheduleId, appointDate, timeSlot, remark }
 */
export function createAppointment(data) {
  return request.post('/appointments', data)
}

/**
 * 获取当前宠主的预约列表
 * @param {Object} params { pageNum, pageSize, status, ownerId }
 */
export function getMyAppointments(params) {
  return request.get('/appointments/my', params)
}

/**
 * 获取预约单详情
 * @param {Number|String} id 预约ID
 */
export function getAppointmentDetail(id) {
  return request.get(`/appointments/${id}`)
}

/**
 * 取消预约 (规则2: 提前2小时可取消)
 * @param {Number|String} id 预约ID
 * @param {String} reason 取消原因
 */
export function cancelAppointment(id, reason = '') {
  return request.put(`/appointments/${id}/cancel?reason=${encodeURIComponent(reason)}`)
}
