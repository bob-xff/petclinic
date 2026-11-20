import request from '../utils/request'

/**
 * 分页获取宠主站内通知消息 (类型: VACCINE_REMINDER, APPOINTMENT, QUEUE_CALL, FOLLOW_UP, SYSTEM)
 * @param {Object} params { type, pageNum, pageSize }
 */
export function getNotifications(params) {
  return request.get('/notifications/my', params)
}

/**
 * 标记单条通知为已读
 * @param {Number|String} id
 */
export function markAsRead(id) {
  return request.put(`/notifications/${id}/read`)
}

/**
 * 全部标记为已读
 */
export function markAllAsRead() {
  return request.put('/notifications/read-all')
}

/**
 * 获取未读消息总数 (用于 TabBar 徽标更新)
 */
export function getUnreadCount() {
  return request.get('/notifications/unread')
}
