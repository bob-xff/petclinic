import request from '@/utils/request'

/**
 * 宠物疫苗接种与驱虫健康管理 API
 * 规则：程序模板化；按上次接种推算；提前7天到期提醒
 */

// 分页查询疫苗接种与驱虫记录
export function listVaccineRecords(params) {
  return request({
    url: '/vaccines/records',
    method: 'get',
    params
  })
}

// 登记疫苗接种或驱虫执行
export function createVaccineRecord(data) {
  return request({
    url: '/vaccines/records',
    method: 'post',
    data
  })
}

// 获取系统内置疫苗免疫程序模板库（幼犬/成犬/猫三联等）
export function getVaccineTemplates() {
  return request({
    url: '/vaccines/templates',
    method: 'get'
  })
}

// 根据上次接种日期与模板推算下一针日期
export function calculateNextDueDate(data) {
  return request({
    url: '/vaccines/calculate-next',
    method: 'post',
    data
  })
}

// 获取未来7天内即将到期的疫苗提醒预警列表
export function getVaccineReminders(params) {
  return request({
    url: '/vaccines/reminders',
    method: 'get',
    params
  })
}
