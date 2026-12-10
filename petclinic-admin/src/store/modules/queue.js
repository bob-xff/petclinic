import { defineStore } from 'pinia'
import queueWs from '@/utils/websocket'
import { getQueueStatus, callNext, skipTicket, recallTicket, requeueTicket, getScreenQueueData } from '@/api/queue'
import { ElMessage } from 'element-plus'

export const useQueueStore = defineStore('queue', {
  state: () => ({
    // 诊室实时队列数据（完全由真实后端驱动）
    rooms: [],
    // 已过号/待重排候诊列表（完全由真实后端驱动）
    passedList: [],
    // WebSocket 连接状态
    connectionStatus: 'DISCONNECTED', // CONNECTED | RECONNECTING | DEGRADED | DISCONNECTED
    lastUpdated: null,
    loadError: '',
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
      queueWs.onStatusChange((status) => {
        this.connectionStatus = status
      })

      queueWs.connect('/ws/queue', () => {
        this.fetchActiveQueueData()
      })

      const unsubQueue = queueWs.subscribe('QUEUE_UPDATE', (payload) => {
        if (payload && (payload.consultingRooms || Array.isArray(payload))) {
          this.mergeRoomData(payload)
        } else {
          this.fetchActiveQueueData()
        }
      })

      const unsubCall = queueWs.subscribe('CALL_TICKET', (ticket) => {
        this.onTicketCalled(ticket)
        this.fetchActiveQueueData()
      })

      this.unsubscribeList = [unsubQueue, unsubCall]
      this.fetchActiveQueueData()
    },

    /**
     * 拉取当前诊室最新队列状态（通过真实 HTTP 接口）
     */
    async fetchActiveQueueData() {
      this.loadError = ''
      try {
        const res = await getScreenQueueData()
        if (res) {
          this.mergeRoomData(res)
          this.lastUpdated = new Date()
          return
        }
        const statusRes = await getQueueStatus()
        if (statusRes) {
          this.mergeRoomData(statusRes)
          this.lastUpdated = new Date()
        }
      } catch (e) {
        this.loadError = e?.message || '拉取诊室实时队列失败'
        console.warn('[QueueStore] 拉取队列失败:', e)
      }
    },

    /**
     * 合并后端返回的各诊室数据 (兼容大屏聚合 VO 与数组结构)
     */
    mergeRoomData(serverData) {
      if (!serverData) return

      if (serverData.consultingRooms && Array.isArray(serverData.consultingRooms)) {
        const nextRooms = serverData.consultingRooms.map((cr, index) => {
          const ticketNo = cr.ticketNo && cr.ticketNo !== '--' ? cr.ticketNo : null
          return {
            roomId: cr.deptId || index + 1,
            deptId: cr.deptId,
            doctorId: cr.doctorId,
            roomNumber: cr.roomNo || `${index + 1}0${index + 1}`,
            roomName: cr.deptName || `诊室 ${index + 1}`,
            doctorName: cr.doctorName || '待排班兽医',
            currentTicket: ticketNo
              ? {
                  ticketId: cr.ticketId,
                  ticketNumber: ticketNo,
                  petName: cr.petName || cr.maskedPetName || '就诊宠物',
                  species: cr.petSpecies || '',
                  ownerName: cr.ownerName || '就诊宠主',
                  callCount: cr.callCount || 1,
                  status: 1
                }
              : null,
            waitingList: []
          }
        })

        if (Array.isArray(serverData.waitingList)) {
          serverData.waitingList.forEach((w) => {
            const targetRoom =
              nextRooms.find((r) => (w.deptId && r.deptId === w.deptId) || (w.deptName && r.roomName === w.deptName)) ||
              nextRooms[0]
            if (targetRoom) {
              targetRoom.waitingList.push({
                ticketId: w.ticketId || w.id,
                ticketNumber: w.ticketNumber || w.ticketNo,
                petName: w.petName || w.maskedPetName || '待诊宠物',
                breed: w.petSpecies || w.species || '门诊宠物',
                ownerName: w.ownerName || '宠主',
                callCount: w.callCount || 0,
                waitMinutes: w.waitMinutes ?? 0
              })
            }
          })
        }

        this.rooms = nextRooms
        this.passedList = Array.isArray(serverData.passedList)
          ? serverData.passedList.map((p) => ({
              ticketId: p.ticketId || p.id,
              ticketNumber: p.ticketNo || p.ticketNumber,
              petName: p.petName || p.maskedPetName || '过号宠物',
              ownerName: p.ownerName || '--',
              deptName: p.deptName || '诊室',
              callCount: p.callCount || 2,
              skipReason: '呼叫未到或已过号，待重新激活排队',
              updateTime: p.waitMinutes ? `${p.waitMinutes} 分钟前` : '--'
            }))
          : []
        return
      }

      if (Array.isArray(serverData)) {
        this.rooms = serverData
      }
    },

    /**
     * 收到 WebSocket 增量更新通知
     */
    applyQueueUpdate(payload) {
      if (!payload) return
      if (payload.consultingRooms || Array.isArray(payload)) {
        this.mergeRoomData(payload)
      }
    },

    /**
     * 叫号广播响应（语音播报或震动提示）
     */
    onTicketCalled(ticket) {
      if (!ticket) return
      if ('speechSynthesis' in window) {
        const text = `请 ${ticket.ticketNumber || ticket.ticketNo} 号 ${ticket.petName || ''} 到 ${ticket.roomName || '对应诊室'} 就诊`
        const utterance = new SpeechSynthesisUtterance(text)
        utterance.lang = 'zh-CN'
        utterance.rate = 0.95
        window.speechSynthesis.speak(utterance)
      }
    },

    /**
     * 医生/分诊台点击叫号：呼叫下一位患者
     */
    async callNextTicket(room) {
      try {
        const payload =
          typeof room === 'object' && room !== null
            ? { deptId: room.deptId || room.roomId, doctorId: room.doctorId, roomNo: room.roomNumber }
            : { roomNo: room }
        const res = await callNext(payload)
        const calledNo = res?.ticketNo || res?.ticketNumber || '下一位'
        ElMessage.success(`正在呼叫：${calledNo}`)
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
      if (!ticketId) {
        return Promise.reject(new Error('缺少有效的票据 ID'))
      }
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
      if (!ticketId) {
        return Promise.reject(new Error('缺少有效的票据 ID'))
      }
      try {
        await recallTicket(ticketId)
        ElMessage.info('已重新发起呼叫播报')
        await this.fetchActiveQueueData()
      } catch (err) {
        return Promise.reject(err)
      }
    },

    /**
     * 过号重新激活排队
     */
    async requeueTicket(ticketId) {
      if (!ticketId) {
        return Promise.reject(new Error('缺少有效的票据 ID'))
      }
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
