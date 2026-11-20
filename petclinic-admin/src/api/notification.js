import request from '@/utils/request'

/**
 * 站内消息与到期提醒 API
 */

// 分页查询站内提醒消息
export function listNotifications(params) {
  return request({
    url: '/notifications',
    method: 'get',
    params
  })
}

// 标记单条消息为已读
export function markAsRead(id) {
  return request({
    url: `/notifications/${id}/read`,
    method: 'put'
  })
}

// 全部标记已读
export function markAllAsRead() {
  return request({
    url: '/notifications/read-all',
    method: 'put'
  })
}

// 获取未读消息计数
export function getUnreadCount() {
  return request({
    url: '/notifications/unread-count',
    method: 'get'
  })
}
