import request from '../utils/request'

/**
 * 获取指定宠物的疫苗与驱虫历史接种记录 (规则8: 程序模板化、推算下针日期)
 * @param {Object} params { petId }
 */
export function getVaccineRecords(params) {
  const petId = params?.petId
  if (petId) {
    return request.get(`/vaccines/pet/${petId}`)
  }
  return request.get('/vaccines', params)
}

/**
 * 获取系统标准免疫程序模板库 (幼犬/幼猫/狂犬等)
 * @param {Object} params { species }
 */
export function getVaccineTemplates(params) {
  return request.get('/dicts/type/vaccine_template', params)
}

/**
 * 获取即将到期(未来30天内)的疫苗与驱虫计划
 */
export function getUpcomingVaccines() {
  return request.get('/vaccines')
}
