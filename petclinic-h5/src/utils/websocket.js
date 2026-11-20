/**
 * utils/websocket.js
 * uni.connectSocket 实时排队叫号客户端封装
 * - 叫号 WebSocket 连接 (ws://localhost:8080/ws/queue)
 * - 15秒心跳保活机制 (PING/PONG)
 * - 指数退避断线重连 (1s, 2s, 5s, 10s)
 * - 3次重连失败自动无缝降级为 HTTP 轮询 (每3秒拉取一次)
 */

export class QueueSocketClient {
  constructor(options = {}) {
    this.url = options.url || 'ws://localhost:8080/ws/queue'
    this.ticketId = options.ticketId || null
    this.deptId = options.deptId || null
    this.onMessage = options.onMessage || (() => {})
    this.onStatusChange = options.onStatusChange || (() => {})
    this.pollingFn = options.pollingFn || null // 降级轮询执行函数

    this.socketTask = null
    this.isConnected = false
    this.isManualClosed = false
    this.reconnectAttempts = 0
    this.maxReconnectAttempts = 3
    this.reconnectDelays = [1000, 2000, 5000, 10000]

    this.heartbeatTimer = null
    this.heartbeatInterval = 15000 // 15秒心跳

    this.pollingTimer = null
    this.pollingInterval = 3000 // 3秒降级轮询
  }

  /**
   * 启动连接
   */
  connect() {
    this.isManualClosed = false
    this.stopPolling()

    const token = uni.getStorageSync('petclinic_token')
    let wsUrl = this.url
    const params = []
    if (this.ticketId) params.push(`ticketId=${this.ticketId}`)
    if (this.deptId) params.push(`deptId=${this.deptId}`)
    if (token) params.push(`token=${token}`)
    if (params.length > 0) {
      wsUrl += (wsUrl.includes('?') ? '&' : '?') + params.join('&')
    }

    this.onStatusChange('CONNECTING', '正在连接排队叫号服务...')
    console.log('[WS] 正在连接:', wsUrl)

    try {
      this.socketTask = uni.connectSocket({
        url: wsUrl,
        complete: ()=>{}
      })

      this.socketTask.onOpen(() => {
        console.log('[WS] 连接成功建立')
        this.isConnected = true
        this.reconnectAttempts = 0
        this.onStatusChange('CONNECTED', '实时排队通道已连接')
        this.startHeartbeat()
      })

      this.socketTask.onMessage((res) => {
        try {
          if (res.data === 'PONG') {
            return
          }
          const message = typeof res.data === 'string' ? JSON.parse(res.data) : res.data
          console.log('[WS] 收到叫号事件:', message)
          this.onMessage(message)
        } catch (e) {
          console.warn('[WS] 消息解析非 JSON 格式:', res.data)
          this.onMessage({ type: 'RAW', content: res.data })
        }
      })

      this.socketTask.onError((err) => {
        console.warn('[WS] 连接出现异常:', err)
        this.isConnected = false
        this.handleReconnect()
      })

      this.socketTask.onClose(() => {
        console.log('[WS] 连接已关闭')
        this.isConnected = false
        this.stopHeartbeat()
        if (!this.isManualClosed) {
          this.handleReconnect()
        }
      })
    } catch (err) {
      console.error('[WS] 创建失败:', err)
      this.handleReconnect()
    }
  }

  /**
   * 心跳维持
   */
  startHeartbeat() {
    this.stopHeartbeat()
    this.heartbeatTimer = setInterval(() => {
      if (this.isConnected && this.socketTask) {
        this.socketTask.send({
          data: JSON.stringify({ type: 'PING', timestamp: Date.now() }),
          fail: (err) => {
            console.warn('[WS] 心跳发送失败:', err)
          }
        })
      }
    }, this.heartbeatInterval)
  }

  stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  /**
   * 断线重连与降级机制
   */
  handleReconnect() {
    if (this.isManualClosed) return
    this.stopHeartbeat()

    if (this.reconnectAttempts < this.maxReconnectAttempts) {
      const delay = this.reconnectDelays[this.reconnectAttempts] || 3000
      this.reconnectAttempts++
      this.onStatusChange('RECONNECTING', `网络波动，正在进行第 ${this.reconnectAttempts} 次重连...`)
      console.log(`[WS] ${delay}ms 后进行第 ${this.reconnectAttempts} 次重连`)

      setTimeout(() => {
        if (!this.isManualClosed && !this.isConnected) {
          this.connect()
        }
      }, delay)
    } else {
      // 达到重连上限，自动触发降级机制 (HTTP 轮询)
      console.warn('[WS] 重连超过 3 次，无缝降级为 HTTP 轮询模式')
      this.onStatusChange('FALLBACK_POLLING', '已无缝切换为高频轮询模式 (3s)')
      this.startPolling()
    }
  }

  /**
   * 降级轮询调度
   */
  startPolling() {
    this.stopPolling()
    // 立即执行一次
    if (this.pollingFn) {
      this.pollingFn()
    }
    this.pollingTimer = setInterval(() => {
      if (this.pollingFn && !this.isManualClosed) {
        this.pollingFn()
      }
    }, this.pollingInterval)
  }

  stopPolling() {
    if (this.pollingTimer) {
      clearInterval(this.pollingTimer)
      this.pollingTimer = null
    }
  }

  /**
   * 主动关闭连接并清理资源
   */
  close() {
    this.isManualClosed = true
    this.stopHeartbeat()
    this.stopPolling()
    if (this.socketTask) {
      try {
        this.socketTask.close({ reason: 'Client closed manually' })
      } catch (e) {
        // ignore
      }
      this.socketTask = null
    }
    this.isConnected = false
    this.onStatusChange('DISCONNECTED', '连接已断开')
  }
}

export default QueueSocketClient
