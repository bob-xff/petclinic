import request from '@/utils/request'

/**
 * 医生与科室档案 API
 */

// 分页查询医生列表
export function listDoctors(params) {
  return request({
    url: '/doctors',
    method: 'get',
    params
  })
}

// 查询医生详情
export function getDoctorById(id) {
  return request({
    url: `/doctors/${id}`,
    method: 'get'
  })
}

// 新增医生档案
export function createDoctor(data) {
  return request({
    url: '/doctors',
    method: 'post',
    data
  })
}

// 修改医生档案
export function updateDoctor(id, data) {
  return request({
    url: `/doctors/${id}`,
    method: 'put',
    data
  })
}

// 删除医生档案
export function deleteDoctor(id) {
  return request({
    url: `/doctors/${id}`,
    method: 'delete'
  })
}

// 查询科室列表（含关联诊室）
export function listDepartments(params) {
  return request({
    url: '/depts',
    method: 'get',
    params
  })
}

// 保存/更新科室信息
export function saveDepartment(data) {
  return request({
    url: data.id ? `/depts/${data.id}` : '/depts',
    method: data.id ? 'put' : 'post',
    data
  })
}

// 删除科室
export function deleteDepartment(id) {
  return request({
    url: `/depts/${id}`,
    method: 'delete'
  })
}
