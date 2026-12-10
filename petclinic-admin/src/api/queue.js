import request from '@/utils/request'

/**
 * 叫号调度与队列管理 API
 * 规则：3诊室并行；过号顺延2位；呼叫2次未到转“已过号/待重排”
 */

// 获取指定科室/诊室的当前排队队列状态
export function getQueueStatus(deptId = null) {
  return request({
    url: '/queue/status',
    method: 'get',
    params: { deptId }
  })
}

// 叫号：呼叫下一位患者
export function callNext(roomOrPayload, deptId = null, doctorId = null) {
  const data = typeof roomOrPayload === 'object' && roomOrPayload !== null
    ? roomOrPayload
    : { roomNo: roomOrPayload, deptId, doctorId }
  return request({
    url: '/queue/call-next',
    method: 'post',
    data
  })
}

// 顺延过号（后延2位，若累计呼叫>=2次转为待重排）
export function skipTicket(ticketId) {
  return request({
    url: `/queue/tickets/${ticketId}/skip`,
    method: 'post'
  })
}

// 重复呼叫当前患者
export function recallTicket(ticketId) {
  return request({
    url: `/queue/tickets/${ticketId}/recall`,
    method: 'post'
  })
}

// 过号重新激活排队（前台人工激活）
export function requeueTicket(ticketId) {
  return request({
    url: `/queue/tickets/${ticketId}/requeue`,
    method: 'post'
  })
}

// 大屏聚合数据接口（免登录/支持轮询降级）
export function getScreenQueueData() {
  return request({
    url: '/queue/screen/active',
    method: 'get'
  })
}
