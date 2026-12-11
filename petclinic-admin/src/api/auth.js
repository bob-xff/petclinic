import request from '@/utils/request'

/**
 * 用户认证与权限相关 API
 */

// 用户登录（支持前台 nurse、兽医 doctor、管理员 admin）
export function login(data) {
  return request({
    url: '/auth/login',
    method: 'post',
    data
  })
}

// 退出登录
export function logout() {
  return request({
    url: '/auth/logout',
    method: 'post'
  })
}

// 注销当前账号在所有端的全部会话
export function logoutAll() {
  return request({
    url: '/auth/logout-all',
    method: 'post'
  })
}

// 获取当前登录用户信息与角色权限
export function getUserInfo() {
  return request({
    url: '/auth/info',
    method: 'get'
  })
}

// 修改密码
export function updatePassword(data) {
  return request({
    url: '/auth/password',
    method: 'put',
    data
  })
}
