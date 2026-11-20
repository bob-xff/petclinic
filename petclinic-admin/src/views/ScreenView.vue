<template>
  <div class="screen-container">
    <!-- 大屏顶部 Header -->
    <header class="screen-header">
      <div class="header-left">
        <span class="hospital-logo">🐾</span>
        <div class="title-group">
          <h1 class="main-title">小萌兽宠物医院 · 门诊实时候诊大屏</h1>
          <span class="sub-title">PET CLINIC REAL-TIME QUEUE DISPLAY</span>
        </div>
      </div>

      <div class="header-right">
        <!-- 实时连接状态与语音开关 -->
        <div class="status-box">
          <span
            class="status-dot"
            :class="{
              online: queueStore.isOnline,
              degraded: queueStore.isDegraded,
              offline: !queueStore.isOnline && !queueStore.isDegraded
            }"
          />
          <span class="status-name">
            {{ queueStore.isOnline ? 'WS 实时连通' : (queueStore.isDegraded ? '降级 3秒轮询' : '连接中断') }}
          </span>
        </div>

        <el-button
          size="small"
          :type="voiceEnabled ? 'success' : 'info'"
          round
          class="voice-btn"
          @click="toggleVoice"
        >
          {{ voiceEnabled ? '🔊 语音播报已开' : '🔇 语音播报静音' }}
        </el-button>

        <el-button size="small" type="primary" round class="fullscreen-btn" @click="toggleFullscreen">
          {{ isFullscreen ? '退出全屏' : '全屏展示' }}
        </el-button>

        <!-- 实时走时时钟 -->
        <div class="clock-box">
          <span class="clock-time">{{ currentTime }}</span>
          <span class="clock-date">{{ currentDate }}</span>
        </div>
      </div>
    </header>

    <!-- 3 诊室叫号主内容区（3列并列布局） -->
    <main class="screen-main">
      <div
        v-for="room in queueStore.rooms"
        :key="room.roomId"
        class="room-card"
        :class="{ 'is-calling': room.currentTicket?.callCount > 0 }"
      >
        <!-- 诊室标头 -->
        <div class="room-header">
          <div class="room-number">{{ room.roomNumber }}</div>
          <div class="room-name-box">
            <h2 class="room-name">{{ room.roomName }}</h2>
            <span class="doc-duty">{{ room.doctorName || '坐诊医生' }}</span>
          </div>
        </div>

        <!-- 当前接诊/正在呼叫 -->
        <div class="current-call-box">
          <div class="call-status-badge" :class="room.currentTicket ? 'calling' : 'idle'">
            {{ room.currentTicket ? (room.currentTicket.callCount > 1 ? '请速就诊 (第2次呼叫)' : '正在就诊') : '空闲等候中' }}
          </div>

          <div v-if="room.currentTicket" class="ticket-display">
            <div class="ticket-number-giant">{{ room.currentTicket.ticketNumber }}</div>
            <div class="ticket-patient">
              <span class="pet-name">{{ maskName(room.currentTicket.petName) }}</span>
              <span class="owner-name">({{ maskName(room.currentTicket.ownerName) }})</span>
            </div>
          </div>

          <div v-else class="empty-ticket-display">
            <div class="empty-icon">☕</div>
            <div class="empty-text">诊室就绪，等待叫号</div>
          </div>
        </div>

        <!-- 诊室下属候诊队列 -->
        <div class="room-waiting-section">
          <div class="section-title">
            <span>候诊等候队列</span>
            <span class="waiting-count">等候 {{ room.waitingList ? room.waitingList.length : 0 }} 位</span>
          </div>

          <div class="waiting-cards-list">
            <div
              v-for="(item, idx) in (room.waitingList || []).slice(0, 5)"
              :key="idx"
              class="waiting-card"
            >
              <span class="w-seq">{{ idx + 1 }}</span>
              <span class="w-ticket">{{ item.ticketNumber }}</span>
              <span class="w-pet">{{ maskName(item.petName) }}</span>
              <span class="w-breed" v-if="item.breed">({{ item.breed }})</span>
            </div>

            <div v-if="!room.waitingList || !room.waitingList.length" class="empty-waiting">
              暂无后续排队患者
            </div>
          </div>
        </div>
      </div>
    </main>

    <!-- 底部滚动通知跑马灯 (脱敏候诊播报) -->
    <footer class="screen-footer">
      <div class="marquee-label">
        <span>📢 候诊提示</span>
      </div>
      <div class="marquee-content">
        <div class="marquee-text">
          温馨提示：请听到叫号后携带爱宠前往对应诊室就诊。初诊与复诊均需先经由前台签到核销。若过号将自动顺延2位，呼叫2次未到需至前台重新激活排队。祝所有毛孩子早日康复！
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useQueueStore } from '@/store/modules/queue'
import dayjs from 'dayjs'

const queueStore = useQueueStore()

const currentTime = ref('')
const currentDate = ref('')
const voiceEnabled = ref(true)
const isFullscreen = ref(false)

let timer = null

const updateClock = () => {
  const now = dayjs()
  currentTime.value = now.format('HH:mm:ss')
  currentDate.value = now.format('YYYY-MM-DD 星期dd')
}

// 隐私脱敏处理 (Rule 10: 隐私脱敏，如"李*"，"可**")
const maskName = (name) => {
  if (!name) return '**'
  if (name.length <= 1) return name
  if (name.length === 2) return name[0] + '*'
  return name[0] + '*'.repeat(name.length - 2) + name[name.length - 1]
}

const toggleVoice = () => {
  voiceEnabled.value = !voiceEnabled.value
}

const toggleFullscreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen()
    isFullscreen.value = true
  } else {
    document.exitFullscreen()
    isFullscreen.value = false
  }
}

onMounted(() => {
  updateClock()
  timer = setInterval(updateClock, 1000)
  // 初始化队列连接
  queueStore.initQueueConnection()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped lang="scss">
.screen-container {
  height: 100vh;
  width: 100vw;
  background-color: #060d1a;
  color: #ffffff;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'PingFang SC', 'Microsoft YaHei', sans-serif;
  user-select: none;
}

// 顶部 Header
.screen-header {
  height: 80px;
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.9) 0%, rgba(6, 13, 26, 0.7) 100%);
  border-bottom: 2px solid #1e3a8a;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 32px;
  flex-shrink: 0;

  .header-left {
    display: flex;
    align-items: center;
    gap: 16px;

    .hospital-logo {
      font-size: 40px;
    }

    .title-group {
      .main-title {
        margin: 0;
        font-size: 26px;
        font-weight: 800;
        letter-spacing: 1.5px;
        background: linear-gradient(90deg, #38bdf8 0%, #818cf8 100%);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
      }
      .sub-title {
        font-size: 11px;
        color: #64748b;
        letter-spacing: 2px;
        font-weight: 600;
      }
    }
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 20px;

    .status-box {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;
      background: rgba(30, 41, 59, 0.6);
      padding: 6px 14px;
      border-radius: 20px;
      border: 1px solid #334155;

      .status-dot {
        width: 10px;
        height: 10px;
        border-radius: 50%;

        &.online {
          background-color: #34d399;
          box-shadow: 0 0 10px #34d399;
        }
        &.degraded {
          background-color: #f59e0b;
          box-shadow: 0 0 10px #f59e0b;
        }
        &.offline {
          background-color: #ef4444;
        }
      }

      .status-name {
        color: #94a3b8;
      }
    }

    .clock-box {
      text-align: right;
      .clock-time {
        display: block;
        font-size: 28px;
        font-weight: 800;
        font-family: 'Courier New', Courier, monospace;
        color: #38bdf8;
        line-height: 1;
      }
      .clock-date {
        display: block;
        font-size: 12px;
        color: #94a3b8;
        margin-top: 4px;
      }
    }
  }
}

// 3 诊室叫号主体区
.screen-main {
  flex: 1;
  display: flex;
  gap: 24px;
  padding: 24px 32px;
  overflow: hidden;

  .room-card {
    flex: 1;
    background: linear-gradient(180deg, #0d1b2a 0%, #0a1120 100%);
    border: 2px solid #1e3a8a;
    border-radius: 16px;
    display: flex;
    flex-direction: column;
    padding: 24px;
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.4);
    position: relative;
    transition: all 0.3s;

    &.is-calling {
      border-color: #38bdf8;
      box-shadow: 0 0 24px rgba(56, 189, 248, 0.25);
    }

    .room-header {
      display: flex;
      align-items: center;
      gap: 16px;
      padding-bottom: 16px;
      border-bottom: 1px solid #1e293b;

      .room-number {
        font-size: 28px;
        font-weight: 900;
        background: #2563eb;
        color: #ffffff;
        padding: 4px 14px;
        border-radius: 8px;
        letter-spacing: 1px;
      }

      .room-name-box {
        .room-name {
          margin: 0;
          font-size: 22px;
          font-weight: 700;
          color: #f8fafc;
        }
        .doc-duty {
          font-size: 13px;
          color: #94a3b8;
        }
      }
    }

    .current-call-box {
      margin: 20px 0;
      background: radial-gradient(circle at center, rgba(30, 58, 138, 0.35) 0%, rgba(13, 27, 42, 0.8) 100%);
      border: 1px solid rgba(56, 189, 248, 0.3);
      border-radius: 12px;
      padding: 24px 16px;
      text-align: center;
      position: relative;

      .call-status-badge {
        display: inline-block;
        padding: 4px 16px;
        border-radius: 20px;
        font-size: 13px;
        font-weight: 700;
        margin-bottom: 12px;

        &.calling {
          background-color: #10b981;
          color: #ffffff;
          animation: pulse 1.5s infinite;
        }

        &.idle {
          background-color: #475569;
          color: #cbd5e1;
        }
      }

      .ticket-display {
        .ticket-number-giant {
          font-size: 64px;
          font-weight: 900;
          letter-spacing: 4px;
          color: #facc15;
          text-shadow: 0 0 20px rgba(250, 204, 21, 0.4);
          line-height: 1.1;
        }

        .ticket-patient {
          margin-top: 10px;
          font-size: 24px;
          font-weight: 700;
          color: #ffffff;

          .owner-name {
            font-size: 18px;
            color: #94a3b8;
            margin-left: 8px;
            font-weight: 400;
          }
        }
      }

      .empty-ticket-display {
        padding: 24px 0;
        color: #64748b;
        .empty-icon {
          font-size: 36px;
          margin-bottom: 8px;
        }
        .empty-text {
          font-size: 16px;
        }
      }
    }

    .room-waiting-section {
      flex: 1;
      display: flex;
      flex-direction: column;
      overflow: hidden;

      .section-title {
        display: flex;
        justify-content: space-between;
        align-items: center;
        font-size: 14px;
        color: #94a3b8;
        font-weight: 600;
        margin-bottom: 12px;
        border-bottom: 1px solid #1e293b;
        padding-bottom: 8px;

        .waiting-count {
          color: #38bdf8;
        }
      }

      .waiting-cards-list {
        flex: 1;
        overflow-y: auto;
        display: flex;
        flex-direction: column;
        gap: 8px;

        .waiting-card {
          display: flex;
          align-items: center;
          background: rgba(30, 41, 59, 0.5);
          border: 1px solid #1e293b;
          border-radius: 8px;
          padding: 10px 14px;
          font-size: 15px;

          .w-seq {
            width: 24px;
            font-weight: 800;
            color: #64748b;
          }

          .w-ticket {
            font-weight: 700;
            color: #38bdf8;
            margin-right: 12px;
            font-size: 16px;
          }

          .w-pet {
            font-weight: 600;
            color: #f1f5f9;
          }

          .w-breed {
            font-size: 13px;
            color: #94a3b8;
            margin-left: 6px;
          }
        }

        .empty-waiting {
          text-align: center;
          padding: 32px 0;
          color: #475569;
          font-size: 14px;
        }
      }
    }
  }
}

// 底部通知滚动栏
.screen-footer {
  height: 48px;
  background-color: #020617;
  border-top: 1px solid #1e293b;
  display: flex;
  align-items: center;
  padding: 0 32px;
  overflow: hidden;

  .marquee-label {
    background: #1e3a8a;
    color: #38bdf8;
    padding: 4px 12px;
    border-radius: 4px;
    font-size: 13px;
    font-weight: 700;
    margin-right: 16px;
    flex-shrink: 0;
  }

  .marquee-content {
    flex: 1;
    overflow: hidden;
    white-space: nowrap;

    .marquee-text {
      display: inline-block;
      animation: marquee 25s linear infinite;
      font-size: 14px;
      color: #94a3b8;
    }
  }
}

@keyframes marquee {
  0% { transform: translateX(100%); }
  100% { transform: translateX(-100%); }
}

@keyframes pulse {
  0% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.85; transform: scale(1.03); }
  100% { opacity: 1; transform: scale(1); }
}
</style>
