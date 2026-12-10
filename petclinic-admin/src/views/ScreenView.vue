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
        <div class="marquee-viewport">
          <div class="marquee-content-scroller">
            <span class="marquee-item">🐱 猫咪候诊建议使用透气毛巾遮挡航空箱，避免视线直接对视以缓解紧张应激反应。</span>
            <span class="marquee-divider">|</span>
            <span class="marquee-item">📱 微信打开「小萌宠门诊」小程序可随时查看实时排队进度；本院实行先诊后付，诊疗完成后手机扫码即可结算。</span>
            <span class="marquee-divider">|</span>
            <span class="marquee-item">🐶 犬类就诊请全程佩戴牵引绳，若宠物有易应激攻击倾向请提前告知前台医护保定。</span>
          </div>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import BrandLogo from '@/components/medipaw/BrandLogo.vue'
import { getScreenQueueData } from '@/api/queue'
import queueWs from '@/utils/websocket'

const isOnline = ref(false)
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

// 隐私脱敏方法 (严禁在公共大屏泄露宠主全名、电话或病情)
const maskPetName = (name) => {
  if (!name) return '爱宠'
  if (name.includes('*')) return name
  if (name.length <= 1) return name + '*'
  return name[0] + '*'
}

// 3 诊室实时大屏数据（完全由真实后端驱动）
const clinicRooms = ref([])
// 过号患者脱敏名单
const passedList = ref([])
const unsubList = []

const loadScreenData = async () => {
  try {
    const data = await getScreenQueueData()
    if (!data) return
    const rooms = (Array.isArray(data.consultingRooms) ? data.consultingRooms : []).map((cr, idx) => {
      const hasTicket = cr.ticketNo && cr.ticketNo !== '--'
      return {
        id: cr.deptId || idx + 1,
        name: cr.deptName || `${cr.roomNo || ''} 诊室`,
        doctor: cr.doctorName || '待排班兽医',
        currentPatient: hasTicket
          ? {
              ticket: cr.ticketNo,
              name: cr.maskedPetName || '爱宠',
              species: cr.petSpecies || '门诊',
              isCalling: (cr.callCount || 1) >= 1
            }
          : null,
        waitingList: []
      }
    })

    if (Array.isArray(data.waitingList)) {
      data.waitingList.forEach((w) => {
        const room =
          rooms.find((r) => (w.deptId && r.id === w.deptId) || (w.deptName && r.name === w.deptName)) ||
          rooms[0]
        if (room) {
          room.waitingList.push({
            ticket: w.ticketNo || w.ticketNumber,
            name: w.maskedPetName || '爱宠',
            species: w.petSpecies || '门诊'
          })
        }
      })
    }

    clinicRooms.value = rooms
    passedList.value = (Array.isArray(data.passedList) ? data.passedList : []).map((p) => ({
      ticket: p.ticketNo || p.ticketNumber,
      name: p.maskedPetName || '爱宠'
    }))
  } catch (err) {
    console.warn('[ScreenView] 获取大屏队列数据失败:', err?.message || err)
  }
}

const announceTicket = (ticket) => {
  if (!voiceEnabled.value || !ticket || !('speechSynthesis' in window)) return
  const no = ticket.ticketNumber || ticket.ticketNo || ''
  const roomName = ticket.roomName || ticket.deptName || '对应诊室'
  if (!no) return
  const utterance = new SpeechSynthesisUtterance(`请 ${no} 号到 ${roomName} 就诊`)
  utterance.lang = 'zh-CN'
  utterance.rate = 0.95
  window.speechSynthesis.speak(utterance)
}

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

  queueWs.onStatusChange((status) => {
    isOnline.value = status === 'CONNECTED'
  })
  queueWs.connect('/ws/queue', () => {
    loadScreenData()
  })
  unsubList.push(
    queueWs.subscribe('QUEUE_UPDATE', () => loadScreenData()),
    queueWs.subscribe('CALL_TICKET', (ticket) => {
      announceTicket(ticket)
      loadScreenData()
    })
  )
  loadScreenData()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  unsubList.forEach((fn) => fn && fn())
  queueWs.disconnect()
})
</script>

<style scoped lang="scss">
.medipaw-screen-viewport {
  width: 100%;
  min-height: 100dvh;
  margin: 0;
  padding: 0;
  background:
    radial-gradient(60% 45% at 50% 0%, rgba(20, 184, 166, 0.22) 0%, transparent 65%),
    radial-gradient(45% 40% at 90% 95%, rgba(245, 158, 11, 0.1) 0%, transparent 65%),
    #07151A;
  color: #F8FAFC;
  font-family: 'Inter', 'PingFang SC', 'HarmonyOS Sans SC', 'Microsoft YaHei', sans-serif;
  overflow-x: clip;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  box-sizing: border-box;
}

/* 顶部通栏 (流体高度，支持多分辨率与缩放折行) */
.screen-top-bar {
  min-height: clamp(72px, 10vh, 104px);
  padding: clamp(10px, 1.4vw, 18px) clamp(14px, 2.5vw, 36px);
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px 20px;
  border-bottom: 1px solid rgba(94, 234, 212, 0.14);
  background: rgba(7, 21, 26, 0.72);
  backdrop-filter: blur(12px);
  flex-shrink: 0;

  .brand-left {
    display: flex;
    align-items: center;
    gap: clamp(10px, 1.2vw, 16px);
    min-width: 0;

    .brand-titles {
      min-width: 0;
      .main-title {
        margin: 0;
        font-size: clamp(17px, 1.85vw, 26px);
        font-weight: 800;
        letter-spacing: 0.04em;
        color: #F8FAFC;
      }
      .sub-title {
        display: block;
        font-size: clamp(9px, 0.8vw, 11px);
        letter-spacing: 0.12em;
        color: #5EEAD4;
      }
    }
  }

  .status-right {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: clamp(8px, 1.2vw, 18px);

    .network-status-pill {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 5px 11px;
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
      border: 1px solid rgba(255, 255, 255, 0.16);
      color: #E2E8F0;
      font-size: 12px;
      font-weight: 600;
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
        font-size: clamp(20px, 2.2vw, 32px);
        font-weight: 800;
        color: #2DD4BF;
        line-height: 1.08;
      }
      .clock-date {
        font-size: 12px;
        color: #94A3B8;
      }
    }
  }
}

/* 中部 3 诊室舞台 (流体栅格：桌面3列 -> 窄屏/缩放自动折叠为自适应网格) */
.rooms-stage-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: clamp(14px, 1.8vw, 28px);
  padding: clamp(14px, 1.8vw, 24px) clamp(14px, 2.5vw, 36px);
  min-height: 0;

  .glass-room-card {
    background: linear-gradient(180deg, rgba(19, 50, 60, 0.82) 0%, rgba(12, 32, 39, 0.88) 100%);
    border: 1px solid rgba(94, 234, 212, 0.18);
    border-radius: 20px;
    box-shadow: 0 12px 34px rgba(0, 0, 0, 0.34), inset 0 1px 0 rgba(255, 255, 255, 0.08);
    backdrop-filter: blur(14px);
    display: flex;
    flex-direction: column;
    overflow: hidden;
    min-height: 360px;
    transition: all 0.3s ease;

    &.is-calling {
      border-color: #F59E0B;
      box-shadow: 0 0 28px rgba(245, 158, 11, 0.32), inset 0 1px 0 rgba(252, 211, 77, 0.25);
    }

    .room-card-head {
      padding: clamp(12px, 1.2vw, 18px) clamp(14px, 1.5vw, 22px);
      background: rgba(0, 0, 0, 0.22);
      border-bottom: 1px solid rgba(94, 234, 212, 0.12);
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;

      .room-name-box {
        display: flex;
        align-items: center;
        gap: 10px;
        min-width: 0;

        .room-indicator-light {
          width: 10px;
          height: 10px;
          border-radius: 50%;
          flex-shrink: 0;
          background: #2DD4BF;
          box-shadow: 0 0 10px #2DD4BF;
        }

        .room-name {
          margin: 0;
          font-size: clamp(16px, 1.4vw, 21px);
          font-weight: 800;
          color: #F8FAFC;
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }
      }

      .room-doctor-box {
        font-size: clamp(12px, 1vw, 14px);
        color: #94A3B8;
        display: flex;
        align-items: center;
        gap: 6px;
        white-space: nowrap;
      }
    }

    .calling-hero-container {
      flex: 0 0 auto;
      min-height: clamp(168px, 24vh, 250px);
      padding: clamp(14px, 1.6vw, 22px);
      display: flex;
      flex-direction: column;
      justify-content: center;
      align-items: center;
      border-bottom: 1px dashed rgba(94, 234, 212, 0.16);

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
          margin-bottom: 12px;
          animation: mp-pulse-glow 2s infinite ease-in-out;
        }

        .ticket-hero-row {
          display: flex;
          flex-wrap: wrap;
          justify-content: center;
          align-items: baseline;
          gap: 10px 14px;
          margin-bottom: 10px;

          .big-ticket-no {
            font-size: clamp(42px, 4.8vw, 80px);
            font-weight: 900;
            color: #F59E0B;
            line-height: 1;
            text-shadow: 0 0 22px rgba(245, 158, 11, 0.38);
          }

          .species-silhouette {
            font-size: clamp(26px, 2.8vw, 42px);
          }

          .masked-pet-name {
            font-size: clamp(24px, 2.8vw, 44px);
            font-weight: 800;
            color: #F8FAFC;
          }
        }

        .patient-direct-guide {
          font-size: clamp(13px, 1.05vw, 15px);
          color: #94A3B8;
          text-align: center;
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

        .empty-icon { font-size: 34px; }
        .empty-label { font-size: 15px; }
      }
    }

    .waiting-queue-container {
      flex: 1;
      padding: clamp(12px, 1.2vw, 18px) clamp(14px, 1.5vw, 22px);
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
          background: rgba(255, 255, 255, 0.045);
          border: 1px solid rgba(255, 255, 255, 0.05);
          border-radius: 10px;
          font-size: clamp(13.5px, 1.05vw, 15px);

          .wait-ticket {
            font-weight: 700;
            color: #5EEAD4;
            width: 68px;
            flex-shrink: 0;
          }

          .wait-icon {
            margin-right: 8px;
            font-size: 16px;
          }

          .wait-name {
            flex: 1;
            min-width: 0;
            color: #F8FAFC;
            font-weight: 600;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }

          .wait-tag {
            font-size: 11px;
            padding: 2px 8px;
            border-radius: 4px;
            background: rgba(245, 158, 11, 0.25);
            color: #FCD34D;
            border: 1px solid #F59E0B;
            white-space: nowrap;
          }

          .wait-mins {
            font-size: 12px;
            color: #64748B;
            white-space: nowrap;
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

/* 底部双功能信息带 */
.screen-footer-band {
  min-height: 76px;
  margin: 0 clamp(14px, 2.5vw, 36px) clamp(14px, 1.8vw, 22px);
  display: grid;
  grid-template-columns: 4fr 6fr;
  gap: 16px;
  flex-shrink: 0;

  .overdue-recall-card {
    background: rgba(127, 29, 29, 0.42);
    border: 1px solid rgba(239, 68, 68, 0.38);
    border-radius: 14px;
    padding: 12px 16px;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px 12px;
    overflow: hidden;

    .recall-icon-badge {
      display: flex;
      align-items: center;
      gap: 6px;
      color: #F87171;
      font-size: 13px;
      font-weight: 600;
      white-space: nowrap;
    }

    .recall-marquee-text {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px;
      font-size: 13px;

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
    background: rgba(17, 45, 53, 0.65);
    border: 1px solid rgba(94, 234, 212, 0.16);
    border-radius: 14px;
    padding: 12px 16px;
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
      border-radius: 6px;
      white-space: nowrap;
      flex-shrink: 0;
    }

    .marquee-viewport {
      flex: 1;
      min-width: 0;
      overflow: hidden;
    }

    .marquee-content-scroller {
      display: flex;
      align-items: center;
      gap: 12px;
      font-size: 12.5px;
      color: #CBD5E1;
      white-space: nowrap;
      animation: marquee-roll 35s linear infinite;

      .marquee-divider {
        color: #475569;
      }
    }
  }
}

/* 响应式：高倍缩放 / 720p 投影 / 平板 / 竖屏设备 */
@media (max-width: 1180px) {
  .rooms-stage-grid {
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 310px), 1fr));
  }

  .screen-footer-band {
    grid-template-columns: 1fr;
    min-height: auto;
  }
}

@media (max-width: 680px) {
  .screen-top-bar .status-right .screen-clock-box {
    display: none;
  }
}

@keyframes marquee-roll {
  0% { transform: translateX(0%); }
  100% { transform: translateX(-50%); }
}
</style>
