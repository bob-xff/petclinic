/**
 * 宠物门诊高可用 WebSocket 连接管理器
 * 特性：
 * 1. 15秒心跳探测（PING/PONG）
 * 2. 指数退避断线重连（1s -> 2s -> 5s -> 10s）
 * 3. 超过最大重试次数自动优雅降级为 3 秒定时轮询拉取
 * 4. 事件发布与订阅机制（支持按事件类型或广播订阅）
 */

class QueueWebSocketManager {
  constructor() {
    this.ws = null
    this.url = ''
    this.status = 'DISCONNECTED' // DISCONNECTED | CONNECTING | CONNECTED | RECONNECTING | DEGRADED
    this.heartbeatTimer = null
    this.heartbeatInterval = 15000 // 15秒心跳
    this.reconnectAttempts = 0
    this.backoffDelays = [1000, 2000, 5000, 10000]
    this.maxReconnectAttempts = 4
    this.reconnectTimer = null
    this.pollingTimer = null
    this.pollingInterval = 3000 // 降级 3 秒轮询
    this.pollingCallback = null
    this.listeners = new Map() // topic/event -> Set of callbacks
    this.statusListeners = new Set() // 状态变化监听器
  }

  /**
   * 初始化连接
   * @param {string} path - 相对路径或绝对 ws 协议地址，如 '/ws/queue'
   * @param {Function} pollingCallback - 降级轮询执行函数
   */
  connect(path = '/ws/queue', pollingCallback = null) {
    if (pollingCallback) {
      this.pollingCallback = pollingCallback
    }

    // 构建完整 WebSocket URL
    if (path.startsWith('ws://') || path.startsWith('wss://')) {
      this.url = path
    } else {
      const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
      const host = window.location.host
      this.url = `${protocol}//${host}${path}`
    }

    this._cleanupTimers()
    this._initSocket()
  }

  _initSocket() {
    try {
      this._updateStatus('CONNECTING')
      this.ws = new WebSocket(this.url)

      this.ws.onopen = () => {
        console.log('[QueueWS] WebSocket 连接成功:', this.url)
        this.reconnectAttempts = 0
        this._updateStatus('CONNECTED')
        this._stopPolling()
        this._startHeartbeat()
      }

      this.ws.onmessage = (event) => {
        this._handleMessage(event)
      }

      this.ws.onerror = (error) => {
        console.warn('[QueueWS] WebSocket 遇到错误:', error)
      }

      this.ws.onclose = (event) => {
        console.warn(`[QueueWS] WebSocket 关闭: code=${event.code}, reason=${event.reason}`)
        this._stopHeartbeat()
        this._scheduleReconnect()
      }
    } catch (err) {
      console.error('[QueueWS] 创建连接失败:', err)
      this._scheduleReconnect()
    }
  }

  _startHeartbeat() {
    this._stopHeartbeat()
    this.heartbeatTimer = setInterval(() => {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.send({ type: 'PING', timestamp: Date.now() })
      }
    }, this.heartbeatInterval)
  }

  _stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  _scheduleReconnect() {
    if (this.status === 'DEGRADED') {
      return
    }

    if (this.reconnectAttempts < this.maxReconnectAttempts) {
      const delay = this.backoffDelays[this.reconnectAttempts] || 10000
      this.reconnectAttempts++
      this._updateStatus('RECONNECTING')
      console.log(`[QueueWS] 将在 ${delay}ms 后尝试第 ${this.reconnectAttempts} 次重连...`)

      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = setTimeout(() => {
        this._initSocket()
      }, delay)
    } else {
      console.warn('[QueueWS] 超过最大重试次数，系统自动降级为 3 秒轮询模式')
      this._fallbackToPolling()
    }
  }

  _fallbackToPolling() {
    this._updateStatus('DEGRADED')
    this._startPolling()
  }

  _startPolling() {
    this._stopPolling()
    if (!this.pollingCallback) return

    // 立即执行一次
    try {
      this.pollingCallback()
    } catch (e) {
      console.error('[QueueWS] 降级轮询执行错误:', e)
    }

    // 启动 3 秒轮询
    this.pollingTimer = setInterval(() => {
      if (this.pollingCallback) {
        try {
          this.pollingCallback()
        } catch (e) {
          console.error('[QueueWS] 降级轮询执行错误:', e)
        }
      }
    }, this.pollingInterval)
  }

  _stopPolling() {
    if (this.pollingTimer) {
      clearInterval(this.pollingTimer)
      this.pollingTimer = null
    }
  }

  _handleMessage(event) {
    try {
      const data = JSON.parse(event.data)
      if (data.type === 'PONG') {
        // 心跳响应
        return
      }

      // 广播所有通用消息
      this._emit('*', data)

      // 按事件类型分发
      if (data.type) {
        this._emit(data.type, data.payload || data)
      }
      if (data.topic) {
        this._emit(data.topic, data.payload || data)
      }
    } catch (err) {
      // 纯文本消息处理
      this._emit('*', event.data)
    }
  }

  send(data) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      const payload = typeof data === 'string' ? data : JSON.stringify(data)
      this.ws.send(payload)
      return true
    }
    return false
  }

  /**
   * 订阅指定事件或主题
   * @param {string} topic 事件名，如 'QUEUE_UPDATE', 'CALL_TICKET', '*'
   * @param {Function} callback 回调函数
   */
  subscribe(topic, callback) {
    if (!this.listeners.has(topic)) {
      this.listeners.set(topic, new Set())
    }
    this.listeners.get(topic).add(callback)

    return () => {
      this.unsubscribe(topic, callback)
    }
  }

  unsubscribe(topic, callback) {
    if (this.listeners.has(topic)) {
      this.listeners.get(topic).delete(callback)
    }
  }

  _emit(topic, payload) {
    if (this.listeners.has(topic)) {
      this.listeners.get(topic).forEach((cb) => {
        try {
          cb(payload)
        } catch (e) {
          console.error(`[QueueWS] 监听器执行异常 (${topic}):`, e)
        }
      })
    }
  }

  onStatusChange(callback) {
    this.statusListeners.add(callback)
    callback(this.status)
    return () => {
      this.statusListeners.delete(callback)
    }
  }

  _updateStatus(newStatus) {
    this.status = newStatus
    this.statusListeners.forEach((cb) => {
      try {
        cb(newStatus)
      } catch (e) {
        console.error('[QueueWS] 状态回调异常:', e)
      }
    })
  }

  _cleanupTimers() {
    this._stopHeartbeat()
    clearTimeout(this.reconnectTimer)
    this._stopPolling()
  }

  disconnect() {
    this._cleanupTimers()
    if (this.ws) {
      this.ws.close()
      this.ws = null
    }
    this._updateStatus('DISCONNECTED')
  }
}

// 导出单例实例
export const queueWs = new QueueWebSocketManager()
export default queueWs
