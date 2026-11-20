import request from '@/utils/request'

/**
 * 预约挂号与签到 API
 * 规则：提前2小时可取消；预约前30分钟可签到；迟到15分钟内保留，超时转普通队列
 */

// 分页查询预约记录
export function listAppointments(params) {
  return request({
    url: '/appointments',
    method: 'get',
    params
  })
}

// 预约码检索（签到台快捷扫码/输入核销）
export function getAppointmentByCode(appointCode) {
  return request({
    url: `/appointments/code/${appointCode}`,
    method: 'get'
  })
}

// 前台确认签到并出票分诊
export function checkInAppointment(id, data = {}) {
  return request({
    url: `/appointments/${id}/check-in`,
    method: 'put',
    data
  })
}

// 现场加号/现场发号（无线上预约宠主现场挂号取号）
export function createWalkInAppointment(data) {
  return request({
    url: '/appointments/walk-in',
    method: 'post',
    data
  })
}

// 取消预约（提前2小时无责取消）
export function cancelAppointment(id, params = {}) {
  return request({
    url: `/appointments/${id}/cancel`,
    method: 'put',
    params
  })
}
