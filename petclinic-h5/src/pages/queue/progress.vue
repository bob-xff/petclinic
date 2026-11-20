<template>
  <view class="queue-page safe-bottom">
    <!-- 连接状态提醒条 (WebSocket 实时 / 轮询降级) -->
    <view class="connection-bar" :class="connectionStatus">
      <view class="dot-pulse"></view>
      <text class="conn-text">{{ connectionNotice }}</text>
    </view>

    <!-- 核心叫号票卡片 (呼吸微动动画) -->
    <view class="ticket-hero-card">
      <view class="ticket-header">
        <text class="clinic-name">小萌兽宠物医院 · 门诊候诊</text>
        <view class="room-pill">{{ myTicket.roomName || '1号内科诊室' }}</view>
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
          :class="{ active: room.name === myTicket.roomName }"
        >
          <view class="room-top">
            <text class="r-name">{{ room.name }}</text>
            <text class="r-doc">{{ room.doctor }}</text>
          </view>
          <view class="r-calling">
            <text class="label">当前正在呼叫</text>
            <text class="call-no" :class="{ 'is-me': room.currentCallingNo === myTicket.ticketNo }">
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

    <!-- 演示联调快捷模拟按钮 -->
    <view class="demo-test-box">
      <text class="demo-title">实训联调测试工具：</text>
      <view class="demo-btns">
        <button class="btn-demo" @tap="mockCallMe">模拟呼叫我的号</button>
        <button class="btn-demo" @tap="mockAdvanceQueue">模拟排队顺延</button>
        <button class="btn-demo" @tap="reconnectWS">重连 WebSocket</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { QueueSocketClient } from '../../utils/websocket'
import * as queueApi from '../../api/queue'

let socketClient = null

const connectionStatus = ref('connected')
const connectionNotice = ref('实时叫号通道已建立 (WebSocket)')

const myTicket = ref({
  id: 1,
  ticketNo: 'A003',
  roomName: '1号内科诊室',
  doctorName: '李主任',
  petName: '奥利奥 (Oreo)',
  aheadCount: 2,
  estimatedMinutes: 15,
  status: 0 // 0:排队中, 1:呼叫中, 2:就诊中, 3:已完成, 4:已过号
})

const parallelRooms = ref([
  { id: 1, name: '1号内科诊室', doctor: '李主任', currentCallingNo: 'A002', waitingCount: 3 },
  { id: 2, name: '2号外科诊室', doctor: '张医生', currentCallingNo: 'B001', waitingCount: 1 },
  { id: 3, name: '3号疫苗保健室', doctor: '王医生', currentCallingNo: 'C004', waitingCount: 2 }
])

onLoad((options) => {
  if (options && options.ticketId) {
    console.log('加载指定排队票:', options.ticketId)
  }
})

onMounted(() => {
  initQueueSocket()
})

onUnmounted(() => {
  if (socketClient) {
    socketClient.close()
  }
})

function initQueueSocket() {
  socketClient = new QueueSocketClient({
    ticketId: myTicket.value.ticketNo,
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
      // 降级轮询接口
      try {
        const res = await queueApi.getMyQueueTickets()
        if (res && res.records) {
          // 更新状态
        }
      } catch (e) {
        // ignore
      }
    }
  })

  socketClient.connect()
}

function handleSocketMessage(msg) {
  if (msg.type === 'CALL_TICKET') {
    if (msg.ticketNo === myTicket.value.ticketNo) {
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

function mockCallMe() {
  myTicket.value.status = 1
  myTicket.value.aheadCount = 0
  myTicket.value.estimatedMinutes = 0
  parallelRooms.value[0].currentCallingNo = myTicket.value.ticketNo

  uni.vibrateLong()
  uni.showModal({
    title: '🔔 诊室呼叫通知',
    content: `【${myTicket.value.ticketNo}】请到 ${myTicket.value.roomName} 就诊！`,
    showCancel: false
  })
}

function mockAdvanceQueue() {
  if (myTicket.value.aheadCount > 0) {
    myTicket.value.aheadCount--
    myTicket.value.estimatedMinutes = myTicket.value.aheadCount * 8
    uni.showToast({ title: '队列前进一步', icon: 'none' })
  }
}

function reconnectWS() {
  if (socketClient) {
    socketClient.connect()
  }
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
