import request from '@/utils/request'

/**
 * 医生排班与号源引擎 API
 * 规则：每30分钟1个slot，每slot 2个名额；支持未来7天
 */

// 获取周视图排班矩阵
export function getWeekSchedule(params) {
  return request({
    url: '/schedules/week',
    method: 'get',
    params
  })
}

// 获取某医生某一天的具体时段号源
export function getScheduleSlots(doctorId, date) {
  return request({
    url: '/schedules/slots',
    method: 'get',
    params: { doctorId, date }
  })
}

// 批量保存/生成周排班计划
export function saveScheduleBatch(data) {
  return request({
    url: '/schedules/batch',
    method: 'post',
    data
  })
}

// 新增单个时段排班
export function createSchedule(data) {
  return request({
    url: '/schedules',
    method: 'post',
    data
  })
}

// 修改排班容量或状态
export function updateSchedule(id, data) {
  return request({
    url: `/schedules/${id}`,
    method: 'put',
    data
  })
}

// 删除某排班
export function deleteSchedule(id) {
  return request({
    url: `/schedules/${id}`,
    method: 'delete'
  })
}
