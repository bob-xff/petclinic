<template>
  <view class="queue-page safe-bottom">
    <!-- 连接状态提醒条 (WebSocket 实时 / 轮询降级) -->
    <view class="connection-bar" :class="connectionStatus">
      <view class="dot-pulse"></view>
      <text class="conn-text">{{ connectionNotice }}</text>
    </view>

    <!-- 核心叫号票卡片 (仅存在真实候诊票据时展示) -->
    <view v-if="myTicket" class="ticket-hero-card">
      <view class="ticket-header">
        <text class="clinic-name">小萌宠门诊 · 门诊候诊</text>
        <view class="room-pill">{{ myTicket.roomName || '门诊诊室' }}</view>
      </view>

      <!-- 票号与呼叫状态动画圈 -->
      <view class="ticket-pulse-wrapper">
        <view class="pulse-ring ring-1" :class="{ calling: myTicket.status === 1 }"></view>
        <view class="pulse-ring ring-2" :class="{ calling: myTicket.status === 1 }"></view>
        <view class="ticket-circle" :class="{ calling: myTicket.status === 1 }">
          <text class="ticket-label">您的就诊票号</text>
          <text class="ticket-number">{{ myTicket.ticketNo }}</text>
          <text class="ticket-state-tag">{{ getTicketStatusText(myTicket.status) }}</text>
        </view>
      </view>

      <!-- 等候动态估算 -->
      <view class="wait-summary">
        <view class="summary-box">
          <text class="val font-orange">{{ myTicket.aheadCount }}</text>
          <text class="lab">前面等候 (位)</text>
        </view>
        <view class="divider-v"></view>
        <view class="summary-box">
          <text class="val font-blue">{{ myTicket.estimatedMinutes }}</text>
          <text class="lab">预计候诊 (分钟)</text>
        </view>
        <view class="divider-v"></view>
        <view class="summary-box">
          <text class="val font-green">{{ myTicket.petName }}</text>
          <text class="lab">就诊爱宠</text>
        </view>
      </view>

      <!-- 当状态为呼叫中(1)时强提醒 -->
      <view v-if="myTicket.status === 1" class="calling-alert">
        <text class="bell-ring">🔔</text>
        <text class="alert-txt">已叫到您的号码！请立即前往【{{ myTicket.roomName }}】就诊</text>
      </view>
    </view>

    <view v-else class="ticket-hero-card" style="text-align: center; padding: 48rpx 28rpx;">
      <text style="display:block; font-size: 30rpx; font-weight: 700; color: #0F172A;">当前暂无有效候诊排号</text>
      <text style="display:block; font-size: 24rpx; color: #64748B; margin-top: 12rpx;">预约成功后在到店前30分钟自助签到或前台扫码，将在此实时显示叫号进度</text>
    </view>

    <!-- 3 诊室并行实时叫号看板 (规则4: 3诊室并行叫号) -->
    <view class="card parallel-clinics-card">
      <view class="card-title-bar">
        <text class="title">3 诊室并行叫号大屏镜像</text>
        <text class="sub">与候诊大厅大屏实时联动</text>
      </view>

      <view class="rooms-grid">
        <view
          v-for="room in parallelRooms"
          :key="room.id"
          class="room-box"
          :class="{ active: myTicket && room.name === myTicket.roomName }"
        >
          <view class="room-top">
            <text class="r-name">{{ room.name }}</text>
            <text class="r-doc">{{ room.doctor }}</text>
          </view>
          <view class="r-calling">
            <text class="label">当前正在呼叫</text>
            <text class="call-no" :class="{ 'is-me': myTicket && room.currentCallingNo === myTicket.ticketNo }">
              {{ room.currentCallingNo || '空闲中' }}
            </text>
          </view>
          <view class="r-waiting">
            <text class="wait-text">排队中: {{ room.waitingCount }} 人</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 叫号与过号调度规则说明 (规则4) -->
    <view class="rules-card">
      <view class="rules-header">
        <text class="icon">📢</text>
        <text class="title">叫号与候诊规则说明</text>
      </view>
      <view class="rules-content">
        <text class="p">• 语音呼叫：兽医师将在诊室呼叫 2 次，大屏与手机端同步播报。</text>
        <text class="p">• 顺延机制：若呼叫 2 次未到，系统自动将您【顺延 2 位】继续等待。</text>
        <text class="p">• 过号重排：顺延后再次呼叫仍未到，将转为【已过号】，需前往前台重新激活。</text>
      </view>
    </view>

    <!-- 实时连接刷新 -->
    <view class="demo-test-box">
      <text class="demo-title">连接诊断：</text>
      <view class="demo-btns">
        <button class="btn-demo" @tap="loadQueueSnapshot">手动刷新队列</button>
        <button class="btn-demo" @tap="reconnectWS">重连实时推送</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import { QueueSocketClient } from '../../utils/websocket'
import * as queueApi from '../../api/queue'

const userStore = useUserStore()
let socketClient = null
const targetTicketId = ref(null)

const connectionStatus = ref('reconnecting')
const connectionNotice = ref('正在连接实时叫号服务...')

const myTicket = ref(null)
const parallelRooms = ref([])

const mapTicketStatusCode = (status) => {
  if (typeof status === 'number') return status
  const s = String(status || '').toUpperCase()
  if (s === 'CALLING') return 1
  if (s === 'IN_VISIT') return 2
  if (s === 'COMPLETED' || s === 'FINISHED') return 3
  if (s === 'PASSED' || s === 'REQUEUE') return 4
  return 0
}

async function loadQueueSnapshot() {
  try {
    const screenRes = await queueApi.getDepartmentQueue().catch(() => null)
    if (screenRes && Array.isArray(screenRes.consultingRooms)) {
      const waitingByDept = {}
      ;(Array.isArray(screenRes.waitingList) ? screenRes.waitingList : []).forEach(w => {
        const key = w.deptId || w.deptName
        waitingByDept[key] = (waitingByDept[key] || 0) + 1
      })
      parallelRooms.value = screenRes.consultingRooms.map((cr, idx) => ({
        id: cr.deptId || idx + 1,
        name: cr.deptName || `${cr.roomNo || ''} 诊室`,
        doctor: cr.doctorName || '值班兽医',
        currentCallingNo: cr.ticketNo && cr.ticketNo !== '--' ? cr.ticketNo : '',
        waitingCount: waitingByDept[cr.deptId] || waitingByDept[cr.deptName] || 0
      }))
    }

    if (userStore.token) {
      let ticketData = null
      if (targetTicketId.value) {
        ticketData = await queueApi.getTicketDetail(targetTicketId.value).catch(() => null)
      }
      if (!ticketData) {
        const myTickets = await queueApi.getMyQueueTickets().catch(() => [])
        const arr = Array.isArray(myTickets) ? myTickets : (myTickets?.records || [])
        ticketData = arr.length > 0 ? arr[0] : null
      }
      if (ticketData) {
        const ahead = ticketData.aheadCount ?? Math.max(0, (ticketData.sequenceNo || 1) - 1)
        myTicket.value = {
          id: ticketData.id,
          ticketNo: ticketData.ticketNo || ticketData.ticketNumber,
          roomName: ticketData.deptName || ticketData.roomNo || '门诊诊室',
          doctorName: ticketData.doctorName || '主治兽医',
          petName: ticketData.petName || '就诊宠物',
          aheadCount: ahead,
          estimatedMinutes: ahead * 6,
          status: mapTicketStatusCode(ticketData.status)
        }
      } else {
        myTicket.value = null
      }
    }
  } catch (e) {
    console.warn('[QueueProgress] 刷新排队状态失败:', e)
  }
}

onLoad((options) => {
  if (options && options.ticketId) {
    targetTicketId.value = options.ticketId
  }
})

onMounted(async () => {
  await loadQueueSnapshot()
  initQueueSocket()
})

onUnmounted(() => {
  if (socketClient) {
    socketClient.close()
  }
})

function initQueueSocket() {
  socketClient = new QueueSocketClient({
    ticketId: myTicket.value?.ticketNo || '',
    onStatusChange: (status, msg) => {
      if (status === 'CONNECTED') {
        connectionStatus.value = 'connected'
        connectionNotice.value = '实时叫号通道已建立 (WebSocket)'
      } else if (status === 'RECONNECTING') {
        connectionStatus.value = 'reconnecting'
        connectionNotice.value = msg
      } else if (status === 'FALLBACK_POLLING') {
        connectionStatus.value = 'polling'
        connectionNotice.value = '叫号服务已自动降级为 3 秒轮询'
      } else {
        connectionStatus.value = 'disconnected'
        connectionNotice.value = msg
      }
    },
    onMessage: (msg) => {
      handleSocketMessage(msg)
    },
    pollingFn: async () => {
      await loadQueueSnapshot()
    }
  })

  socketClient.connect()
}

function handleSocketMessage(msg) {
  if (msg.type === 'CALL_TICKET' || msg.type === 'QUEUE_UPDATE') {
    loadQueueSnapshot()
    if (msg.type === 'CALL_TICKET' && myTicket.value && (msg.ticketNo === myTicket.value.ticketNo || msg.ticketNumber === myTicket.value.ticketNo)) {
      myTicket.value.status = 1
      uni.showModal({
        title: '📢 轮到您就诊啦！',
        content: `请携带【${myTicket.value.petName}】迅速前往【${myTicket.value.roomName}】接诊！`,
        showCancel: false,
        confirmColor: '#FF9A3C'
      })
    }
  }
}

function getTicketStatusText(status) {
  const map = {
    0: '排队候诊中',
    1: '正在呼叫中！',
    2: '就诊中',
    3: '诊疗已完成',
    4: '过号顺延中'
  }
  return map[status] || '排队中'
}

function reconnectWS() {
  if (socketClient) {
    socketClient.connect()
  }
  loadQueueSnapshot()
}
</script>

<style lang="scss" scoped>
.queue-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding: 24rpx;
}

/* 连接状态横幅 */
.connection-bar {
  display: flex;
  align-items: center;
  padding: 12rpx 24rpx;
  border-radius: $radius-round;
  font-size: 22rpx;
  margin-bottom: 24rpx;

  &.connected {
    background: #E6F7FF;
    color: #1890FF;
    .dot-pulse { background: #1890FF; }
  }

  &.reconnecting {
    background: #FFFBE6;
    color: #FAAD14;
    .dot-pulse { background: #FAAD14; }
  }

  &.polling {
    background: #F6FFED;
    color: #52C41A;
    .dot-pulse { background: #52C41A; }
  }

  &.disconnected {
    background: #FFF1F0;
    color: #FF4D4F;
    .dot-pulse { background: #FF4D4F; }
  }

  .dot-pulse {
    width: 14rpx;
    height: 14rpx;
    border-radius: 50%;
    margin-right: 14rpx;
  }

  .conn-text {
    font-weight: 500;
  }
}

/* 核心叫号票卡片 */
.ticket-hero-card {
  background: #ffffff;
  border-radius: $radius-xl;
  padding: 36rpx 28rpx;
  margin-bottom: 28rpx;
  box-shadow: $shadow-base;
  text-align: center;
  position: relative;
  overflow: hidden;

  .ticket-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 30rpx;

    .clinic-name {
      font-size: 26rpx;
      font-weight: 600;
      color: $text-secondary;
    }

    .room-pill {
      font-size: 22rpx;
      background: $primary-light;
      color: $primary-dark;
      padding: 4rpx 16rpx;
      border-radius: $radius-round;
      font-weight: 600;
    }
  }

  /* 呼吸动效环 */
  .ticket-pulse-wrapper {
    position: relative;
    width: 320rpx;
    height: 320rpx;
    margin: 0 auto 36rpx;
    display: flex;
    align-items: center;
    justify-content: center;

    .pulse-ring {
      position: absolute;
      border-radius: 50%;
      border: 2rpx solid rgba(255, 154, 60, 0.3);

      &.ring-1 {
        width: 310rpx;
        height: 310rpx;
        animation: pulse 2.5s infinite;
      }
      &.ring-2 {
        width: 270rpx;
        height: 270rpx;
        animation: pulse 2.5s infinite 0.6s;
      }

      &.calling {
        border-color: rgba(255, 77, 79, 0.5);
        animation: urgent-pulse 1s infinite;
      }
    }

    .ticket-circle {
      width: 230rpx;
      height: 230rpx;
      border-radius: 50%;
      background: $primary-gradient;
      box-shadow: 0 10rpx 28rpx rgba(255, 154, 60, 0.4);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      color: #ffffff;
      z-index: 5;

      &.calling {
        background: linear-gradient(135deg, #FF7875 0%, #FF4D4F 100%);
        box-shadow: 0 10rpx 28rpx rgba(255, 77, 79, 0.4);
      }

      .ticket-label {
        font-size: 20rpx;
        opacity: 0.85;
        margin-bottom: 4rpx;
      }

      .ticket-number {
        font-size: 56rpx;
        font-weight: bold;
        letter-spacing: 2rpx;
        line-height: 1;
        margin-bottom: 6rpx;
      }

      .ticket-state-tag {
        font-size: 20rpx;
        background: rgba(255, 255, 255, 0.25);
        padding: 2rpx 14rpx;
        border-radius: $radius-round;
      }
    }
  }

  /* 等候统计 */
  .wait-summary {
    display: flex;
    justify-content: space-around;
    background: #F9F9F9;
    border-radius: $radius-base;
    padding: 20rpx 0;

    .summary-box {
      display: flex;
      flex-direction: column;
      align-items: center;

      .val {
        font-size: 34rpx;
        font-weight: bold;
        margin-bottom: 4rpx;

        &.font-orange { color: $primary; }
        &.font-blue { color: #1890FF; }
        &.font-green { color: #52C41A; font-size: 26rpx; line-height: 44rpx; }
      }

      .lab {
        font-size: 20rpx;
        color: $text-secondary;
      }
    }

    .divider-v {
      width: 2rpx;
      background: #E8E8E8;
    }
  }

  .calling-alert {
    margin-top: 24rpx;
    background: #FFF1F0;
    border-radius: $radius-base;
    padding: 16rpx 20rpx;
    display: flex;
    align-items: center;
    border: 2rpx solid #FFA39E;

    .bell-ring {
      font-size: 36rpx;
      margin-right: 12rpx;
    }

    .alert-txt {
      font-size: 24rpx;
      color: $danger;
      font-weight: bold;
      text-align: left;
    }
  }
}

/* 3诊室并行 */
.parallel-clinics-card {
  .card-title-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20rpx;

    .title {
      font-size: 28rpx;
      font-weight: bold;
      color: $text-main;
    }
    .sub {
      font-size: 20rpx;
      color: $text-placeholder;
    }
  }

  .rooms-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 16rpx;

    .room-box {
      background: #F9F9F9;
      border-radius: $radius-base;
      padding: 18rpx 12rpx;
      border: 2rpx solid transparent;
      text-align: center;

      &.active {
        border-color: $primary;
        background: #FFF9F2;
      }

      .room-top {
        margin-bottom: 12rpx;
        .r-name {
          font-size: 22rpx;
          font-weight: bold;
          color: $text-main;
          display: block;
        }
        .r-doc {
          font-size: 18rpx;
          color: $text-secondary;
        }
      }

      .r-calling {
        margin-bottom: 10rpx;
        .label {
          font-size: 18rpx;
          color: $text-placeholder;
          display: block;
        }
        .call-no {
          font-size: 30rpx;
          font-weight: bold;
          color: $text-main;

          &.is-me {
            color: $danger;
          }
        }
      }

      .r-waiting {
        .wait-text {
          font-size: 18rpx;
          color: $text-secondary;
          background: #EAEAEA;
          padding: 2rpx 8rpx;
          border-radius: $radius-sm;
        }
      }
    }
  }
}

.rules-card {
  background: #FFFBE6;
  border-radius: $radius-base;
  padding: 24rpx;
  margin-bottom: 24rpx;

  .rules-header {
    display: flex;
    align-items: center;
    margin-bottom: 12rpx;

    .icon { font-size: 28rpx; margin-right: 10rpx; }
    .title { font-size: 24rpx; font-weight: bold; color: #D48806; }
  }

  .rules-content {
    .p {
      font-size: 20rpx;
      color: #8C6B2D;
      line-height: 1.5;
      display: block;
      margin-bottom: 6rpx;
    }
  }
}

.demo-test-box {
  background: #ffffff;
  border-radius: $radius-base;
  padding: 20rpx;
  box-shadow: $shadow-sm;

  .demo-title {
    font-size: 22rpx;
    color: $text-placeholder;
    display: block;
    margin-bottom: 12rpx;
  }

  .demo-btns {
    display: flex;
    gap: 12rpx;

    .btn-demo {
      flex: 1;
      height: 56rpx;
      line-height: 54rpx;
      font-size: 20rpx;
      background: #F0F2F5;
      color: $text-regular;
      border-radius: $radius-round;
      border: 1rpx solid #D9D9D9;
      padding: 0;
    }
  }
}

@keyframes pulse {
  0% { transform: scale(0.9); opacity: 0.8; }
  50% { transform: scale(1.05); opacity: 0.3; }
  100% { transform: scale(0.9); opacity: 0.8; }
}

@keyframes urgent-pulse {
  0% { transform: scale(0.92); opacity: 1; }
  50% { transform: scale(1.08); opacity: 0.4; }
  100% { transform: scale(0.92); opacity: 1; }
}
</style>
