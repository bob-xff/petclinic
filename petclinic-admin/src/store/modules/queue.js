import { defineStore } from 'pinia'
import queueWs from '@/utils/websocket'
import { getQueueStatus, callNext, skipTicket, recallTicket, requeueTicket, getScreenQueueData } from '@/api/queue'
import { ElMessage } from 'element-plus'

export const useQueueStore = defineStore('queue', {
  state: () => ({
    // 3 个诊室实时队列数据（带初始仿真数据）
    rooms: [
      {
        roomId: 1,
        roomNumber: '101',
        roomName: '1号内科诊室',
        doctorName: '张医生 (主治医师)',
        currentTicket: { ticketNumber: 'A001', petName: '可可', breed: '金毛犬', ownerName: '李建国', callCount: 1, status: 1 },
        waitingList: [
          { ticketNumber: 'A002', petName: '咪咪', breed: '英短蓝猫', ownerName: '王芳', waitMinutes: 12 },
          { ticketNumber: 'A003', petName: '旺财', breed: '中华田园犬', ownerName: '张伟', waitMinutes: 5 }
        ]
      },
      {
        roomId: 2,
        roomNumber: '102',
        roomName: '2号外科诊室',
        doctorName: '王医生 (主任医师)',
        currentTicket: { ticketNumber: 'B001', petName: '豆豆', breed: '柯基犬', ownerName: '陈志强', callCount: 2, status: 1 },
        waitingList: [
          { ticketNumber: 'B002', petName: '皮皮', breed: '泰迪犬', ownerName: '赵敏', waitMinutes: 8 }
        ]
      },
      {
        roomId: 3,
        roomNumber: '103',
        roomName: '3号疫苗绝育诊室',
        doctorName: '刘医生 (执业兽医)',
        currentTicket: null,
        waitingList: [
          { ticketNumber: 'C001', petName: '雪球', breed: '萨摩耶', ownerName: '孙磊', waitMinutes: 15 }
        ]
      }
    ],
    // WebSocket 连接状态
    connectionStatus: 'DISCONNECTED', // CONNECTED | RECONNECTING | DEGRADED | DISCONNECTED
    lastUpdated: null,
    unsubscribeList: []
  }),

  getters: {
    totalWaiting: (state) => {
      return state.rooms.reduce((acc, r) => acc + (r.waitingList ? r.waitingList.length : 0), 0)
    },
    isOnline: (state) => state.connectionStatus === 'CONNECTED',
    isDegraded: (state) => state.connectionStatus === 'DEGRADED'
  },

  actions: {
    /**
     * 初始化 WebSocket 并接入 3 秒降级轮询
     */
    initQueueConnection() {
      // 监听连接状态
      queueWs.onStatusChange((status) => {
        this.connectionStatus = status
      })

      // 建立连接，并挂接降级轮询回调
      queueWs.connect('/ws/queue', () => {
        this.fetchActiveQueueData()
      })

      // 订阅队列全局更新事件
      const unsubQueue = queueWs.subscribe('QUEUE_UPDATE', (payload) => {
        this.applyQueueUpdate(payload)
      })

      // 订阅叫号播报事件
      const unsubCall = queueWs.subscribe('CALL_TICKET', (ticket) => {
        this.onTicketCalled(ticket)
      })

      this.unsubscribeList = [unsubQueue, unsubCall]

      // 首次主动拉取一次全量数据
      this.fetchActiveQueueData()
    },

    /**
     * 拉取当前 3 诊室最新队列状态（通过 HTTP）
     */
    async fetchActiveQueueData() {
      try {
        const res = await getScreenQueueData().catch(() => null)
        if (res) {
          this.mergeRoomData(res)
        } else {
          // 若无大屏数据，尝试常规队列状态
          const statusRes = await getQueueStatus().catch(() => null)
          if (statusRes) {
            this.mergeRoomData(statusRes)
          }
        }
        this.lastUpdated = new Date()
      } catch (e) {
        console.warn('[QueueStore] 拉取队列失败:', e)
      }
    },

    /**
     * 合并后端返回的各诊室数据 (兼容对象结构与数组结构)
     */
    mergeRoomData(serverData) {
      if (!serverData) return

      // 若为大屏聚合对象 { consultingRooms: [...], waitingList: [...] }
      if (serverData.consultingRooms && Array.isArray(serverData.consultingRooms)) {
        serverData.consultingRooms.forEach((cr, index) => {
          const room = this.rooms[index] || this.rooms.find(r => r.roomNumber === cr.roomNo || cr.roomNo?.includes(r.roomNumber))
          if (room) {
            if (cr.deptName) room.roomName = cr.deptName
            if (cr.doctorName && cr.doctorName !== '值班兽医师') room.doctorName = cr.doctorName
            if (cr.ticketNo && cr.ticketNo !== '--') {
              room.currentTicket = {
                ticketNumber: cr.ticketNo,
                petName: cr.maskedPetName || '就诊宠物',
                ownerName: '就诊宠主',
                callCount: 1,
                status: 1
              }
            } else {
              room.currentTicket = null
            }
          }
        })

        if (serverData.waitingList && Array.isArray(serverData.waitingList)) {
          // 清空各诊室等待列表并重新按科室规整
          this.rooms.forEach(r => { r.waitingList = [] })
          serverData.waitingList.forEach((w) => {
            const targetRoom = this.rooms.find(r => r.roomId === w.deptId || r.roomNumber === w.roomNo) || this.rooms[0]
            if (targetRoom) {
              targetRoom.waitingList.push({
                ticketNumber: w.ticketNumber || w.ticketNo,
                petName: w.petName || '待诊宠物',
                breed: w.breed || w.species || '全科门诊',
                ownerName: w.ownerName || '宠主',
                waitMinutes: w.waitMinutes || 5
              })
            }
          })
        }
        return
      }

      // 若直接为数组
      if (Array.isArray(serverData)) {
        serverData.forEach((srvRoom) => {
          const localRoom = this.rooms.find((r) => r.roomNumber === srvRoom.roomNumber || r.roomId === srvRoom.roomId)
          if (localRoom) {
            localRoom.currentTicket = srvRoom.currentTicket || null
            localRoom.waitingList = srvRoom.waitingList || []
            if (srvRoom.doctorName) localRoom.doctorName = srvRoom.doctorName
          }
        })
      }
    },

    /**
     * 收到 WebSocket 增量更新通知
     */
    applyQueueUpdate(payload) {
      if (!payload) return
      if (Array.isArray(payload)) {
        this.mergeRoomData(payload)
      } else if (payload.roomNumber) {
        const room = this.rooms.find((r) => r.roomNumber === payload.roomNumber)
        if (room) {
          if (payload.currentTicket !== undefined) room.currentTicket = payload.currentTicket
          if (payload.waitingList !== undefined) room.waitingList = payload.waitingList
        }
      }
    },

    /**
     * 叫号广播响应（语音播报或震动提示）
     */
    onTicketCalled(ticket) {
      if (!ticket) return
      // 浏览器语音合成（Web Speech API）播报
      if ('speechSynthesis' in window) {
        const text = `请 ${ticket.ticketNumber} 号 ${ticket.petName || ''} 到 ${ticket.roomName || '对应诊室'} 就诊`
        const utterance = new SpeechSynthesisUtterance(text)
        utterance.lang = 'zh-CN'
        utterance.rate = 0.95
        window.speechSynthesis.speak(utterance)
      }
    },

    /**
     * 医生点击叫号：呼叫下一位患者
     */
    async callNextTicket(roomNumber) {
      try {
        const res = await callNext(roomNumber)
        ElMessage.success(`正在呼叫：${res.ticketNumber} (${res.petName || '宠物'})`)
        await this.fetchActiveQueueData()
        return res
      } catch (err) {
        return Promise.reject(err)
      }
    },

    /**
     * 顺延过号（后延2位，第二次呼叫未到转为已过号）
     */
    async skipCurrentTicket(ticketId) {
      try {
        await skipTicket(ticketId)
        ElMessage.warning('已办理顺延过号处理')
        await this.fetchActiveQueueData()
      } catch (err) {
        return Promise.reject(err)
      }
    },

    /**
     * 重复呼叫
     */
    async recallCurrentTicket(ticketId) {
      try {
        await recallTicket(ticketId)
        ElMessage.info('已重新发起呼叫播报')
      } catch (err) {
        return Promise.reject(err)
      }
    },

    /**
     * 过号重新激活排队
     */
    async requeueTicket(ticketId) {
      try {
        await requeueTicket(ticketId)
        ElMessage.success('号票已重新排入候诊队列')
        await this.fetchActiveQueueData()
      } catch (err) {
        return Promise.reject(err)
      }
    },

    /**
     * 卸载与清理
     */
    destroy() {
      this.unsubscribeList.forEach((unsub) => unsub && unsub())
      queueWs.disconnect()
    }
  }
})
