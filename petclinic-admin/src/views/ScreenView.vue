<template>
  <div class="medipaw-screen-viewport">
    <!-- 顶部通栏 (108px / 10% 高度) -->
    <header class="screen-top-bar">
      <div class="brand-left">
        <BrandLogo variant="dark" />
        <div class="brand-titles">
          <h1 class="main-title">小萌宠门诊 · 智慧门诊候诊中心</h1>
          <span class="sub-title">MEDIPAW CLINIC · REAL-TIME OUTPATIENT QUEUE SYSTEM</span>
        </div>
      </div>

      <div class="status-right">
        <!-- 极低调网络容灾微标 -->
        <div class="network-status-pill">
          <span class="dot" :class="isOnline ? 'realtime' : 'polling'"></span>
          <span class="text">{{ isOnline ? '实时同步' : '轮询保障中' }}</span>
        </div>

        <!-- 语音播报开关 -->
        <button
          type="button"
          class="voice-toggle-btn"
          :class="{ active: voiceEnabled }"
          @click="toggleVoice"
        >
          {{ voiceEnabled ? '🔊 语音播报开' : '🔇 语音已静音' }}
        </button>

        <!-- 全屏按钮 -->
        <button type="button" class="fullscreen-btn" @click="toggleFullscreen">
          {{ isFullscreen ? '⛶ 退出' : '⛶ 全屏' }}
        </button>

        <!-- 超大等宽实时时钟 -->
        <div class="screen-clock-box">
          <span class="clock-time num-tabular">{{ currentTimeStr }}</span>
          <span class="clock-date">{{ currentDateStr }}</span>
        </div>
      </div>
    </header>

    <!-- 中部 3 诊室主舞台 (74% 高度，3 等分大卡片) -->
    <main class="rooms-stage-grid">
      <div
        v-for="room in clinicRooms"
        :key="room.id"
        class="glass-room-card"
        :class="{ 'is-calling': room.currentPatient?.isCalling }"
      >
        <!-- 顶部诊室栏 -->
        <div class="room-card-head">
          <div class="room-name-box">
            <span class="room-indicator-light"></span>
            <h2 class="room-name">{{ room.name }}</h2>
          </div>
          <div class="room-doctor-box">
            <span class="doc-avatar">🩺</span>
            <span class="doc-name">{{ room.doctor }}</span>
          </div>
        </div>

        <!-- 当前呼叫核心高亮区 (46% 卡片高度) -->
        <div class="calling-hero-container">
          <div v-if="room.currentPatient" class="calling-patient-content">
            <div class="calling-status-strip">
              <span class="wave-icon">🔊</span>
              <span class="strip-text">{{ room.currentPatient.isCalling ? '正在呼叫 · 请进诊室' : '正在就诊中' }}</span>
            </div>

            <!-- 隐私脱敏展示：84px 票号 + 物种剪影 + 48px 脱敏昵称 -->
            <div class="ticket-hero-row">
              <span class="big-ticket-no num-tabular">{{ room.currentPatient.ticket }}</span>
              <span class="species-silhouette">{{ room.currentPatient.species === '猫' ? '🐱' : '🐶' }}</span>
              <span class="masked-pet-name">{{ maskPetName(room.currentPatient.name) }}</span>
            </div>

            <div class="patient-direct-guide">
              请携带宠物进入 <strong>{{ room.name }}</strong> 就诊
            </div>
          </div>

          <div v-else class="empty-room-content">
            <span class="empty-icon">☕</span>
            <span class="empty-label">诊室空闲，等待叫号</span>
          </div>
        </div>

        <!-- 下方候诊队列 (42% 卡片高度) -->
        <div class="waiting-queue-container">
          <div class="queue-head-meta">
            <span class="head-label">候诊就绪序列</span>
            <span class="wait-summary">当前等候 {{ room.waitingList.length }} 位 · 约 {{ room.waitingList.length * 5 }} 分钟</span>
          </div>

          <div class="queue-items-stream">
            <div
              v-for="(w, idx) in room.waitingList.slice(0, 4)"
              :key="idx"
              class="waiting-item-row"
            >
              <span class="wait-ticket num-tabular">{{ w.ticket }}</span>
              <span class="wait-icon">{{ w.species === '猫' ? '🐱' : '🐶' }}</span>
              <span class="wait-name">{{ maskPetName(w.name) }}</span>
              <span class="wait-tag" v-if="idx === 0">请准备</span>
              <span class="wait-mins" v-else>约 {{ (idx + 1) * 5 }} min</span>
            </div>

            <div v-if="room.waitingList.length === 0" class="empty-waiting-row">
              暂无后续候诊患者
            </div>
          </div>
        </div>
      </div>
    </main>

    <!-- 底部双功能信息带 (16% 高度，4:6 切分) -->
    <footer class="screen-footer-band">
      <!-- 左侧: 过号召回警示卡 (深红微光底) -->
      <div class="overdue-recall-card">
        <div class="recall-icon-badge">
          <span>⚠️</span>
          <strong>过号提醒</strong>
        </div>
        <div class="recall-marquee-text">
          <span v-for="(p, i) in passedList" :key="i" class="passed-ticket-chip num-tabular">
            {{ p.ticket }} {{ maskPetName(p.name) }}
          </span>
          <span class="recall-notice">—— 请过号宠主前往前台扫码重新激活排队</span>
        </div>
      </div>

      <!-- 右侧: 宠物防应激与就医温馨提示条 -->
      <div class="pet-warmth-marquee-card">
        <div class="warmth-tag">🐾 医院关怀</div>
        <div class="marquee-content-scroller">
          <span class="marquee-item">🐱 猫咪候诊建议使用透气毛巾遮挡航空箱，避免视线直接对视以缓解紧张应激反应。</span>
          <span class="marquee-divider">|</span>
          <span class="marquee-item">📱 微信打开「小萌宠门诊」小程序可随时查看实时排队进度；本院实行先诊后付，诊疗完成后手机扫码即可结算。</span>
          <span class="marquee-divider">|</span>
          <span class="marquee-item">🐶 犬类就诊请全程佩戴牵引绳，若宠物有易应激攻击倾向请提前告知前台医护保定。</span>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import BrandLogo from '@/components/medipaw/BrandLogo.vue'

const isOnline = ref(true)
const voiceEnabled = ref(true)
const isFullscreen = ref(false)

// 走时时钟
const currentTimeStr = ref('')
const currentDateStr = ref('')

const updateTime = () => {
  const now = new Date()
  currentTimeStr.value = now.toLocaleTimeString('zh-CN', { hour12: false })
  const days = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  currentDateStr.value = `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${days[now.getDay()]}`
}

let timer = null

// 隐私脱敏方法 (严禁泄露宠主全名、电话或病情)
const maskPetName = (name) => {
  if (!name) return '爱宠'
  if (name.length <= 1) return name + '*'
  return name[0] + '*'
}

// 3 诊室大屏数据
const clinicRooms = ref([
  {
    id: 1,
    name: '1号内科诊室',
    doctor: '李明 主治医师',
    currentPatient: {
      ticket: 'A003',
      name: '豆豆',
      species: '犬',
      isCalling: true
    },
    waitingList: [
      { ticket: 'A004', name: '奶糖', species: '猫' },
      { ticket: 'A005', name: '招财', species: '犬' },
      { ticket: 'A006', name: '布丁', species: '猫' },
      { ticket: 'A007', name: '旺仔', species: '犬' }
    ]
  },
  {
    id: 2,
    name: '2号外科诊室',
    doctor: '王芳 副主任医师',
    currentPatient: {
      ticket: 'B001',
      name: '可可',
      species: '犬',
      isCalling: false
    },
    waitingList: [
      { ticket: 'B002', name: '皮皮', species: '犬' },
      { ticket: 'B003', name: '大白', species: '犬' }
    ]
  },
  {
    id: 3,
    name: '3号疫苗绝育室',
    doctor: '陈晨 主治兽医',
    currentPatient: null,
    waitingList: [
      { ticket: 'C001', name: '团子', species: '猫' },
      { ticket: 'C002', name: '煤球', species: '猫' }
    ]
  }
])

// 过号患者脱敏名单
const passedList = ref([
  { ticket: 'A001', name: '球球' },
  { ticket: 'B000', name: '皮皮' }
])

// 语音播报
const toggleVoice = () => {
  voiceEnabled.value = !voiceEnabled.value
}

// 全屏
const toggleFullscreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen()
    isFullscreen.value = true
  } else {
    if (document.exitFullscreen) {
      document.exitFullscreen()
      isFullscreen.value = false
    }
  }
}

onMounted(() => {
  updateTime()
  timer = setInterval(updateTime, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped lang="scss">
.medipaw-screen-viewport {
  width: 100vw;
  height: 100vh;
  margin: 0;
  padding: 0;
  background: radial-gradient(circle at 50% 0%, #133842 0%, #0B1E24 75%);
  color: #F8FAFC;
  font-family: 'Inter', 'PingFang SC', 'Microsoft YaHei', sans-serif;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  box-sizing: border-box;
}

/* 顶部通栏 (108px) */
.screen-top-bar {
  height: 108px;
  padding: 0 36px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid rgba(94, 234, 212, 0.12);
  background: rgba(11, 30, 36, 0.6);
  backdrop-filter: blur(8px);
  flex-shrink: 0;

  .brand-left {
    display: flex;
    align-items: center;
    gap: 16px;

    .brand-titles {
      .main-title {
        margin: 0;
        font-size: 26px;
        font-weight: 800;
        letter-spacing: 0.05em;
        color: #F8FAFC;
      }
      .sub-title {
        font-size: 11px;
        letter-spacing: 0.14em;
        color: #5EEAD4;
      }
    }
  }

  .status-right {
    display: flex;
    align-items: center;
    gap: 18px;

    .network-status-pill {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 4px 10px;
      border-radius: 20px;
      background: rgba(255, 255, 255, 0.06);
      font-size: 12px;
      color: #94A3B8;

      .dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        &.realtime {
          background: #10B981;
          box-shadow: 0 0 8px #10B981;
        }
        &.polling {
          background: #F59E0B;
        }
      }
    }

    .voice-toggle-btn, .fullscreen-btn {
      padding: 6px 14px;
      border-radius: 20px;
      background: rgba(255, 255, 255, 0.08);
      border: 1px solid rgba(255, 255, 255, 0.15);
      color: #E2E8F0;
      font-size: 12px;
      cursor: pointer;
      transition: all 0.2s ease;

      &:hover {
        background: rgba(45, 212, 191, 0.2);
        border-color: #2DD4BF;
      }

      &.active {
        background: rgba(16, 185, 129, 0.2);
        border-color: #10B981;
        color: #6EE7B7;
      }
    }

    .screen-clock-box {
      display: flex;
      flex-direction: column;
      align-items: flex-end;

      .clock-time {
        font-size: 30px;
        font-weight: 800;
        color: #2DD4BF;
        line-height: 1.1;
      }
      .clock-date {
        font-size: 12px;
        color: #94A3B8;
      }
    }
  }
}

/* 中部 3 诊室舞台 (74%) */
.rooms-stage-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 28px;
  padding: 24px 36px;
  overflow: hidden;

  .glass-room-card {
    background: rgba(17, 45, 53, 0.78);
    border: 1px solid rgba(94, 234, 212, 0.16);
    border-radius: 20px;
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.35);
    backdrop-filter: blur(12px);
    display: flex;
    flex-direction: column;
    overflow: hidden;
    transition: all 0.3s ease;

    &.is-calling {
      border-color: #F59E0B;
      box-shadow: 0 0 24px rgba(245, 158, 11, 0.35);
    }

    .room-card-head {
      padding: 16px 22px;
      background: rgba(0, 0, 0, 0.2);
      border-bottom: 1px solid rgba(94, 234, 212, 0.1);
      display: flex;
      justify-content: space-between;
      align-items: center;

      .room-name-box {
        display: flex;
        align-items: center;
        gap: 10px;

        .room-indicator-light {
          width: 10px;
          height: 10px;
          border-radius: 50%;
          background: #2DD4BF;
          box-shadow: 0 0 10px #2DD4BF;
        }

        .room-name {
          margin: 0;
          font-size: 20px;
          font-weight: 700;
          color: #F8FAFC;
        }
      }

      .room-doctor-box {
        font-size: 14px;
        color: #94A3B8;
        display: flex;
        align-items: center;
        gap: 6px;
      }
    }

    .calling-hero-container {
      height: 48%;
      padding: 20px;
      display: flex;
      flex-direction: column;
      justify-content: center;
      align-items: center;
      border-bottom: 1px dashed rgba(94, 234, 212, 0.15);

      .calling-patient-content {
        display: flex;
        flex-direction: column;
        align-items: center;
        width: 100%;

        .calling-status-strip {
          display: flex;
          align-items: center;
          gap: 6px;
          padding: 4px 14px;
          border-radius: 20px;
          background: rgba(245, 158, 11, 0.2);
          border: 1px solid #F59E0B;
          color: #FCD34D;
          font-size: 13px;
          font-weight: 600;
          margin-bottom: 14px;
          animation: mp-pulse-glow 2s infinite ease-in-out;
        }

        .ticket-hero-row {
          display: flex;
          align-items: baseline;
          gap: 14px;
          margin-bottom: 12px;

          .big-ticket-no {
            font-size: 80px;
            font-weight: 900;
            color: #F59E0B;
            line-height: 1;
            text-shadow: 0 0 20px rgba(245, 158, 11, 0.4);
          }

          .species-silhouette {
            font-size: 42px;
          }

          .masked-pet-name {
            font-size: 46px;
            font-weight: 800;
            color: #F8FAFC;
          }
        }

        .patient-direct-guide {
          font-size: 15px;
          color: #94A3B8;
          strong {
            color: #2DD4BF;
          }
        }
      }

      .empty-room-content {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 8px;
        color: #64748B;

        .empty-icon { font-size: 36px; }
        .empty-label { font-size: 16px; }
      }
    }

    .waiting-queue-container {
      flex: 1;
      padding: 16px 22px;
      display: flex;
      flex-direction: column;

      .queue-head-meta {
        display: flex;
        justify-content: space-between;
        font-size: 12px;
        color: #64748B;
        margin-bottom: 10px;

        .wait-summary {
          color: #2DD4BF;
        }
      }

      .queue-items-stream {
        display: flex;
        flex-direction: column;
        gap: 8px;

        .waiting-item-row {
          display: flex;
          align-items: center;
          padding: 8px 12px;
          background: rgba(255, 255, 255, 0.04);
          border-radius: 8px;
          font-size: 15px;

          .wait-ticket {
            font-weight: 700;
            color: #5EEAD4;
            width: 70px;
          }

          .wait-icon {
            margin-right: 8px;
            font-size: 16px;
          }

          .wait-name {
            flex: 1;
            color: #F8FAFC;
            font-weight: 600;
          }

          .wait-tag {
            font-size: 11px;
            padding: 2px 8px;
            border-radius: 4px;
            background: rgba(245, 158, 11, 0.25);
            color: #FCD34D;
            border: 1px solid #F59E0B;
          }

          .wait-mins {
            font-size: 12px;
            color: #64748B;
          }
        }

        .empty-waiting-row {
          text-align: center;
          padding: 20px 0;
          color: #475569;
          font-size: 13px;
        }
      }
    }
  }
}

/* 底部双功能信息带 (16%) */
.screen-footer-band {
  height: 90px;
  margin: 0 36px 20px 36px;
  display: grid;
  grid-template-columns: 4fr 6fr;
  gap: 20px;
  flex-shrink: 0;

  .overdue-recall-card {
    background: rgba(127, 29, 29, 0.4);
    border: 1px solid rgba(239, 68, 68, 0.35);
    border-radius: 12px;
    padding: 0 16px;
    display: flex;
    align-items: center;
    gap: 12px;
    overflow: hidden;

    .recall-icon-badge {
      display: flex;
      align-items: center;
      gap: 6px;
      color: #F87171;
      font-size: 13px;
      white-space: nowrap;
    }

    .recall-marquee-text {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;
      white-space: nowrap;

      .passed-ticket-chip {
        background: rgba(220, 38, 38, 0.3);
        border: 1px solid #DC2626;
        color: #FECACA;
        padding: 2px 8px;
        border-radius: 4px;
        font-weight: 700;
      }

      .recall-notice {
        color: #FCA5A5;
        font-size: 12px;
      }
    }
  }

  .pet-warmth-marquee-card {
    background: rgba(17, 45, 53, 0.6);
    border: 1px solid rgba(94, 234, 212, 0.15);
    border-radius: 12px;
    padding: 0 16px;
    display: flex;
    align-items: center;
    gap: 12px;
    overflow: hidden;

    .warmth-tag {
      background: rgba(45, 212, 191, 0.15);
      border: 1px solid #2DD4BF;
      color: #5EEAD4;
      font-size: 12px;
      padding: 3px 8px;
      border-radius: 4px;
      white-space: nowrap;
    }

    .marquee-content-scroller {
      display: flex;
      align-items: center;
      gap: 12px;
      font-size: 12px;
      color: #CBD5E1;
      white-space: nowrap;
      animation: marquee-roll 35s linear infinite;

      .marquee-divider {
        color: #475569;
      }
    }
  }
}

@keyframes marquee-roll {
  0% { transform: translateX(0%); }
  100% { transform: translateX(-50%); }
}
</style>
