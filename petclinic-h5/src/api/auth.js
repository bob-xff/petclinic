import request from '../utils/request'

/**
 * 宠主登录
 * @param {Object} data { username, password }
 */
export function login(data) {
  return request.post('/auth/login', {
    ...data,
    role: 'OWNER'
  })
}

/**
 * 宠主注册
 * @param {Object} data { phone, password, realName }
 */
export function register(data) {
  return request.post('/auth/register', data)
}

/**
 * 获取当前登录用户信息
 */
export function getUserInfo() {
  return request.get('/auth/info')
}

/**
 * 注销当前登录令牌
 */
export function logout() {
  return request.post('/auth/logout')
}

/**
 * 全端下线：吊销当前账号全部历史令牌
 */
export function logoutAll() {
  return request.post('/auth/logout-all')
}

/**
 * 修改登录密码（修改成功后旧令牌立即失效）
 * @param {Object} data { oldPassword, newPassword }
 */
export function changePassword(data) {
  return request.put('/auth/password', data)
}

/**
 * 更新宠主个人信息
 * @param {Object} data { id, realName, phone, avatar, address }
 */
export function updateProfile(data) {
  const id = data.id || ''
  return request.put(`/owners/${id}`, data)
}

/**
 * 查询宠主爽约记录与账号状态 (规则2: 爽约2次限制预约7天)
 * @param {Number|String} ownerId
 */
export function getMissedPenaltyStatus(ownerId) {
  return request.get(`/owners/${ownerId}/check-restriction`)
}
