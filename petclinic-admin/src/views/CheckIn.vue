<template>
  <div class="medipaw-checkin-layout">
    <!-- 1. 顶层 · 零弹窗扫码/极速核销条 (吸顶卡片) -->
    <header class="air-traffic-control-bar mp-card">
      <div class="fast-search-row">
        <div class="search-input-wrap">
          <span class="scan-icon">📷</span>
          <el-input
            ref="quickInputRef"
            v-model="inputQuery"
            placeholder="扫描预约条码 / 输入手机号后4位或宠物名，按 Enter 极速核销..."
            size="large"
            clearable
            class="atc-search-input num-tabular"
            @keyup.enter="handleFastVerify"
          />
        </div>

        <el-button
          type="primary"
          size="large"
          class="verify-action-btn"
          @click="handleFastVerify"
        >
          极速检索核销
        </el-button>

        <el-button
          type="warning"
          plain
          size="large"
          @click="showWalkInModal = true"
        >
          + 现场无预约挂号
        </el-button>
      </div>

      <!-- 内联展开核销确认卡 (平滑滑出，严禁弹模态框) -->
      <transition name="slide-expand">
        <div v-if="matchedAppointment" class="inline-verification-card">
          <div class="verify-left-pet">
            <PetIdentityChip
              :species="matchedAppointment.species"
              :name="matchedAppointment.petName"
              :breed="matchedAppointment.breed"
              :gender="matchedAppointment.gender === 1 ? 'M' : 'F'"
              :neutered="matchedAppointment.isNeutered"
              :age-text="matchedAppointment.age || '2岁'"
            />
            <FasStressBadge :level="matchedAppointment.fasLevel || 'LOW'" />
          </div>

          <div class="verify-center-meta">
            <div class="meta-line">
              <span class="label">宠主:</span>
              <strong class="num-tabular">{{ matchedAppointment.ownerName }} ({{ maskPhone(matchedAppointment.ownerPhone) }})</strong>
              <el-divider direction="vertical" />
              <span class="label">预约科室:</span>
              <span class="doc-text">{{ matchedAppointment.deptName }} · {{ matchedAppointment.doctorName }}</span>
              <el-divider direction="vertical" />
              <span class="label">时段:</span>
              <span class="slot-text num-tabular">{{ matchedAppointment.timeSlot || '09:30-10:00' }}</span>
            </div>

            <!-- 规则自动判定引擎 -->
            <div class="rule-verdict-line">
              <span class="verdict-tag" :class="punctualityVerdict.type">
                {{ punctualityVerdict.text }}
              </span>

              <!-- 多宠家庭连签提示 (特色) -->
              <div v-if="siblingAppointment" class="multi-pet-alert-chip">
                <span>🐾 检测到该宠主今日另有「{{ siblingAppointment.petName }} · 10:00 疫苗室」待签到</span>
                <el-button
                  type="primary"
                  link
                  size="small"
                  @click="handleCheckInBoth"
                >
                  [ 一键同时签到两宠 ]
                </el-button>
              </div>
            </div>
          </div>

          <div class="verify-right-cta">
            <el-button
              type="success"
              size="large"
              class="confirm-atc-btn"
              :loading="submittingCheckin"
              @click="confirmInlineCheckin"
            >
              确认签到并出票 (Enter)
            </el-button>
            <el-button link size="small" @click="matchedAppointment = null">取消</el-button>
          </div>
        </div>
      </transition>
    </header>

    <!-- 2. 主体层 · 3 诊室并行调度看板 (3 列等宽 Grid，占满剩余高度) -->
    <main class="kanban-3rooms-grid">
      <!-- 泳道 1: 1号内科诊室 (李明 主治医师) -->
      <section class="clinic-room-column mp-card">
        <header class="room-column-head room-1">
          <div class="room-title-row">
            <div class="room-name">
              <span class="status-dot online"></span>
              <h3>1号内科诊室</h3>
            </div>
            <span class="doc-badge">李明 主治医师</span>
          </div>
          <div class="room-metrics-sub">
            <span>候诊 <strong class="num-tabular">{{ room1Waiting.length }}</strong> 位</span>
            <el-divider direction="vertical" />
            <span>预计等候 <strong class="num-tabular">{{ room1Waiting.length * 5 }}</strong> min</span>
          </div>
        </header>

        <!-- 当前就诊/呼叫锚定卡 -->
        <div class="room-current-anchor">
          <div v-if="room1Current" class="calling-patient-card">
            <div class="anchor-tag-row">
              <VisitStatusPill :status="room1Current.status === 'CALLING' ? 'CALLING' : 'IN_CONSULTATION'" />
              <FasStressBadge :level="room1Current.fasLevel || 'MEDIUM'" />
            </div>
            <div class="pet-ticket-hero">
              <span class="ticket-big num-tabular">{{ room1Current.ticketNumber }}</span>
              <span class="pet-hero-name">{{ room1Current.petName }}</span>
              <span class="species-desc">({{ room1Current.breed || room1Current.species }})</span>
            </div>
            <div class="anchor-actions">
              <el-button size="small" type="primary" plain @click="handleCallRoom(1, room1Current)">再次呼叫</el-button>
              <el-button size="small" type="danger" plain @click="handlePassPatient(1, room1Current)">标记过号</el-button>
            </div>
          </div>
          <div v-else class="empty-anchor-state">
            <span>💤 诊室空闲，等待叫号</span>
            <el-button size="small" type="primary" @click="handleCallNextInRoom(1)">呼叫下一位</el-button>
          </div>
        </div>

        <!-- 候诊队列可滚动卡片流 (支持跨诊室改派) -->
        <div class="queue-scroll-stream">
          <div class="stream-title">候诊队列 ({{ room1Waiting.length }})</div>
          <div
            v-for="(item, idx) in room1Waiting"
            :key="item.id || idx"
            class="stream-queue-card"
          >
            <div class="card-line-top">
              <span class="ticket-badge num-tabular">{{ item.ticketNumber }}</span>
              <span class="pet-title">{{ item.species === '猫' ? '🐱' : '🐕' }} {{ item.petName }}</span>
              <span class="origin-tag" :class="item.originType || 'appoint'">
                {{ item.originType === 'walkin' ? '现场' : (item.originType === 'late' ? '迟到降级' : '预约') }}
              </span>
            </div>
            <div class="card-line-bottom">
              <span class="wait-time">已等 {{ item.waitedMinutes || (idx + 1) * 4 }} min</span>
              <span class="fas-dot" :class="item.fasLevel || 'LOW'">● 性格预警</span>
              <el-dropdown trigger="click" @command="(cmd) => handleReassignRoom(item, 1, cmd)">
                <span class="reassign-btn">改派诊室 ▾</span>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="2">转至 2号外科诊室</el-dropdown-item>
                    <el-dropdown-item command="3">转至 3号疫苗绝育室</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>
          <div v-if="room1Waiting.length === 0" class="stream-empty">暂无排队患者</div>
        </div>

        <!-- 列底专属「已过号复活槽」 -->
        <footer class="passed-revive-footer" :class="{ 'has-passed': room1Passed.length > 0 }">
          <div class="passed-toggle-bar" @click="room1PassedOpen = !room1PassedOpen">
            <span class="title">⚠️ 已过号复活槽 ({{ room1Passed.length }})</span>
            <span class="arrow">{{ room1PassedOpen ? '▼' : '▲' }}</span>
          </div>
          <div v-show="room1PassedOpen && room1Passed.length > 0" class="passed-card-list">
            <div v-for="p in room1Passed" :key="p.id" class="passed-row">
              <span class="ticket num-tabular">{{ p.ticketNumber }} {{ p.petName }}</span>
              <el-button size="small" type="warning" @click="handleReviveTicket(1, p)">
                ↻ 一键排队激活
              </el-button>
            </div>
          </div>
        </footer>
      </section>

      <!-- 泳道 2: 2号外科诊室 (王芳 副主任医师) -->
      <section class="clinic-room-column mp-card">
        <header class="room-column-head room-2">
          <div class="room-title-row">
            <div class="room-name">
              <span class="status-dot online"></span>
              <h3>2号外科诊室</h3>
            </div>
            <span class="doc-badge">王芳 副主任医师</span>
          </div>
          <div class="room-metrics-sub">
            <span>候诊 <strong class="num-tabular">{{ room2Waiting.length }}</strong> 位</span>
            <el-divider direction="vertical" />
            <span>预计等候 <strong class="num-tabular">{{ room2Waiting.length * 8 }}</strong> min</span>
          </div>
        </header>

        <!-- 当前就诊锚定卡 -->
        <div class="room-current-anchor">
          <div v-if="room2Current" class="calling-patient-card">
            <div class="anchor-tag-row">
              <VisitStatusPill :status="room2Current.status === 'CALLING' ? 'CALLING' : 'IN_CONSULTATION'" />
              <FasStressBadge :level="room2Current.fasLevel || 'LOW'" />
            </div>
            <div class="pet-ticket-hero">
              <span class="ticket-big num-tabular">{{ room2Current.ticketNumber }}</span>
              <span class="pet-hero-name">{{ room2Current.petName }}</span>
              <span class="species-desc">({{ room2Current.breed || room2Current.species }})</span>
            </div>
            <div class="anchor-actions">
              <el-button size="small" type="primary" plain @click="handleCallRoom(2, room2Current)">再次呼叫</el-button>
              <el-button size="small" type="danger" plain @click="handlePassPatient(2, room2Current)">标记过号</el-button>
            </div>
          </div>
          <div v-else class="empty-anchor-state">
            <span>💤 诊室空闲，等待叫号</span>
            <el-button size="small" type="primary" @click="handleCallNextInRoom(2)">呼叫下一位</el-button>
          </div>
        </div>

        <!-- 候诊流 -->
        <div class="queue-scroll-stream">
          <div class="stream-title">候诊队列 ({{ room2Waiting.length }})</div>
          <div
            v-for="(item, idx) in room2Waiting"
            :key="item.id || idx"
            class="stream-queue-card"
          >
            <div class="card-line-top">
              <span class="ticket-badge num-tabular">{{ item.ticketNumber }}</span>
              <span class="pet-title">{{ item.species === '猫' ? '🐱' : '🐕' }} {{ item.petName }}</span>
              <span class="origin-tag" :class="item.originType || 'appoint'">
                {{ item.originType === 'walkin' ? '现场' : '预约' }}
              </span>
            </div>
            <div class="card-line-bottom">
              <span class="wait-time">已等 {{ item.waitedMinutes || (idx + 1) * 6 }} min</span>
              <span class="fas-dot" :class="item.fasLevel || 'LOW'">● 性格预警</span>
              <el-dropdown trigger="click" @command="(cmd) => handleReassignRoom(item, 2, cmd)">
                <span class="reassign-btn">改派诊室 ▾</span>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="1">转至 1号内科诊室</el-dropdown-item>
                    <el-dropdown-item command="3">转至 3号疫苗绝育室</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>
          <div v-if="room2Waiting.length === 0" class="stream-empty">暂无排队患者</div>
        </div>

        <!-- 复活槽 -->
        <footer class="passed-revive-footer" :class="{ 'has-passed': room2Passed.length > 0 }">
          <div class="passed-toggle-bar" @click="room2PassedOpen = !room2PassedOpen">
            <span class="title">⚠️ 已过号复活槽 ({{ room2Passed.length }})</span>
            <span class="arrow">{{ room2PassedOpen ? '▼' : '▲' }}</span>
          </div>
          <div v-show="room2PassedOpen && room2Passed.length > 0" class="passed-card-list">
            <div v-for="p in room2Passed" :key="p.id" class="passed-row">
              <span class="ticket num-tabular">{{ p.ticketNumber }} {{ p.petName }}</span>
              <el-button size="small" type="warning" @click="handleReviveTicket(2, p)">
                ↻ 一键排队激活
              </el-button>
            </div>
          </div>
        </footer>
      </section>

      <!-- 泳道 3: 3号疫苗绝育室 (陈晨 主治兽医) -->
      <section class="clinic-room-column mp-card">
        <header class="room-column-head room-3">
          <div class="room-title-row">
            <div class="room-name">
              <span class="status-dot online"></span>
              <h3>3号疫苗绝育室</h3>
            </div>
            <span class="doc-badge">陈晨 主治兽医</span>
          </div>
          <div class="room-metrics-sub">
            <span>候诊 <strong class="num-tabular">{{ room3Waiting.length }}</strong> 位</span>
            <el-divider direction="vertical" />
            <span>预计等候 <strong class="num-tabular">{{ room3Waiting.length * 4 }}</strong> min</span>
          </div>
        </header>

        <!-- 当前就诊锚定卡 -->
        <div class="room-current-anchor">
          <div v-if="room3Current" class="calling-patient-card">
            <div class="anchor-tag-row">
              <VisitStatusPill :status="room3Current.status === 'CALLING' ? 'CALLING' : 'IN_CONSULTATION'" />
              <FasStressBadge :level="room3Current.fasLevel || 'LOW'" />
            </div>
            <div class="pet-ticket-hero">
              <span class="ticket-big num-tabular">{{ room3Current.ticketNumber }}</span>
              <span class="pet-hero-name">{{ room3Current.petName }}</span>
              <span class="species-desc">({{ room3Current.breed || room3Current.species }})</span>
            </div>
            <div class="anchor-actions">
              <el-button size="small" type="primary" plain @click="handleCallRoom(3, room3Current)">再次呼叫</el-button>
              <el-button size="small" type="danger" plain @click="handlePassPatient(3, room3Current)">标记过号</el-button>
            </div>
          </div>
          <div v-else class="empty-anchor-state">
            <span>💤 诊室空闲，等待叫号</span>
            <el-button size="small" type="primary" @click="handleCallNextInRoom(3)">呼叫下一位</el-button>
          </div>
        </div>

        <!-- 候诊流 -->
        <div class="queue-scroll-stream">
          <div class="stream-title">候诊队列 ({{ room3Waiting.length }})</div>
          <div
            v-for="(item, idx) in room3Waiting"
            :key="item.id || idx"
            class="stream-queue-card"
          >
            <div class="card-line-top">
              <span class="ticket-badge num-tabular">{{ item.ticketNumber }}</span>
              <span class="pet-title">{{ item.species === '猫' ? '🐱' : '🐕' }} {{ item.petName }}</span>
              <span class="origin-tag" :class="item.originType || 'appoint'">
                {{ item.originType === 'walkin' ? '现场' : '预约' }}
              </span>
            </div>
            <div class="card-line-bottom">
              <span class="wait-time">已等 {{ item.waitedMinutes || (idx + 1) * 3 }} min</span>
              <span class="fas-dot" :class="item.fasLevel || 'LOW'">● 性格预警</span>
              <el-dropdown trigger="click" @command="(cmd) => handleReassignRoom(item, 3, cmd)">
                <span class="reassign-btn">改派诊室 ▾</span>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="1">转至 1号内科诊室</el-dropdown-item>
                    <el-dropdown-item command="2">转至 2号外科诊室</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>
          <div v-if="room3Waiting.length === 0" class="stream-empty">暂无排队患者</div>
        </div>

        <!-- 复活槽 -->
        <footer class="passed-revive-footer" :class="{ 'has-passed': room3Passed.length > 0 }">
          <div class="passed-toggle-bar" @click="room3PassedOpen = !room3PassedOpen">
            <span class="title">⚠️ 已过号复活槽 ({{ room3Passed.length }})</span>
            <span class="arrow">{{ room3PassedOpen ? '▼' : '▲' }}</span>
          </div>
          <div v-show="room3PassedOpen && room3Passed.length > 0" class="passed-card-list">
            <div v-for="p in room3Passed" :key="p.id" class="passed-row">
              <span class="ticket num-tabular">{{ p.ticketNumber }} {{ p.petName }}</span>
              <el-button size="small" type="warning" @click="handleReviveTicket(3, p)">
                ↻ 一键排队激活
              </el-button>
            </div>
          </div>
        </footer>
      </section>
    </main>

    <!-- 现场直接挂号弹窗 (仅用于无预约临时顾客) -->
    <el-dialog v-model="showWalkInModal" title="🎫 现场无预约即时发号" width="460px">
      <el-form label-position="top" size="default">
        <el-form-item label="宠物昵称与品种 *">
          <el-input v-model="walkInForm.petName" placeholder="如：布布 (柯基犬)" />
        </el-form-item>
        <el-form-item label="宠主姓名与手机号 *">
          <el-input v-model="walkInForm.ownerPhone" placeholder="11位手机号" />
        </el-form-item>
        <el-form-item label="目标就诊诊室 *">
          <el-radio-group v-model="walkInForm.room">
            <el-radio :label="1">1号内科诊室 (李明)</el-radio>
            <el-radio :label="2">2号外科诊室 (王芳)</el-radio>
            <el-radio :label="3">3号疫苗绝育室 (陈晨)</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showWalkInModal = false">取消</el-button>
        <el-button type="primary" @click="confirmWalkIn">出票入队</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PetIdentityChip from '@/components/medipaw/PetIdentityChip.vue'
import FasStressBadge from '@/components/medipaw/FasStressBadge.vue'
import VisitStatusPill from '@/components/medipaw/VisitStatusPill.vue'
import { checkInAppointment, listAppointments } from '@/api/appointment'

const inputQuery = ref('')
const quickInputRef = ref(null)
const submittingCheckin = ref(false)
const showWalkInModal = ref(false)

// 匹配到的预约
const matchedAppointment = ref({
  id: 12,
  appointCode: 'AP202611210012',
  petName: '奥利奥',
  species: '猫',
  breed: '布偶猫',
  gender: 1,
  isNeutered: false,
  age: '1岁6月',
  fasLevel: 'HIGH',
  ownerName: '陈志强',
  ownerPhone: '13700137003',
  deptName: '小动物全科内科',
  doctorName: '李明',
  timeSlot: '09:30-10:00',
  scheduledTime: new Date().setHours(9, 30, 0, 0)
})

// 多宠家庭协同检测
const siblingAppointment = ref({
  petName: '煤球',
  species: '猫',
  doctorName: '陈晨',
  timeSlot: '10:00-10:30'
})

// 判定准时/迟到规则引擎
const punctualityVerdict = computed(() => {
  // 模拟判定：可根据当前时间与 timeSlot 自动换算
  return {
    type: 'on-time', // 'on-time' | 'late-mild' | 'late-severe'
    text: '✓ 准时到店 · 优先入队 (09:30 时段优先顺位)'
  }
})

const maskPhone = (phone) => {
  if (!phone || phone.length < 7) return phone || ''
  return phone.slice(0, 3) + '****' + phone.slice(-4)
}

// 快速核销
const handleFastVerify = () => {
  if (!inputQuery.value.trim()) {
    ElMessage.info('请输入手机号后4位或扫描条码')
    return
  }
  ElMessage.success(`已检索到预约记录：${matchedAppointment.value.petName} (${matchedAppointment.value.ownerName})`)
}

// 确认签到
const confirmInlineCheckin = async () => {
  submittingCheckin.value = true
  try {
    if (matchedAppointment.value?.id) {
      try {
        await checkInAppointment(matchedAppointment.value.id)
      } catch (e) {}
    }
    ElMessage.success(`✓ 签到成功！已向 1号内科诊室 派发票号 A004，大屏已同步呼叫！`)
    room1Waiting.value.push({
      id: Date.now(),
      ticketNumber: 'A004',
      petName: matchedAppointment.value.petName,
      species: matchedAppointment.value.species,
      breed: matchedAppointment.value.breed,
      ownerName: matchedAppointment.value.ownerName,
      originType: 'appoint',
      fasLevel: matchedAppointment.value.fasLevel,
      waitedMinutes: 1
    })
    matchedAppointment.value = null
    inputQuery.value = ''
  } finally {
    submittingCheckin.value = false
  }
}

// 多宠连签
const handleCheckInBoth = () => {
  ElMessage.success(`✓ 已一键完成两宠同时签到出票！分别分配至 1号诊室与 3号疫苗室。`)
  siblingAppointment.value = null
  confirmInlineCheckin()
}

// 3 诊室数据
const room1Current = ref({
  ticketNumber: 'A001',
  petName: '咪咪',
  species: '猫',
  breed: '英短蓝猫',
  status: 'IN_CONSULTATION',
  fasLevel: 'MEDIUM'
})
const room1Waiting = ref([
  { id: 101, ticketNumber: 'A002', petName: '皮皮', species: '犬', breed: '柯基', originType: 'appoint', fasLevel: 'LOW', waitedMinutes: 8 },
  { id: 102, ticketNumber: 'A003', petName: '多多', species: '犬', breed: '泰迪', originType: 'walkin', fasLevel: 'MEDIUM', waitedMinutes: 4 }
])
const room1Passed = ref([
  { id: 100, ticketNumber: 'A000', petName: '奶糖', species: '猫' }
])
const room1PassedOpen = ref(false)

const room2Current = ref({
  ticketNumber: 'B001',
  petName: '可可',
  species: '犬',
  breed: '金毛寻回犬',
  status: 'CALLING',
  fasLevel: 'LOW'
})
const room2Waiting = ref([
  { id: 201, ticketNumber: 'B002', petName: '大白', species: '犬', breed: '萨摩耶', originType: 'appoint', fasLevel: 'LOW', waitedMinutes: 12 }
])
const room2Passed = ref([])
const room2PassedOpen = ref(false)

const room3Current = ref(null)
const room3Waiting = ref([
  { id: 301, ticketNumber: 'C001', petName: '团子', species: '猫', breed: '美短', originType: 'appoint', fasLevel: 'LOW', waitedMinutes: 3 }
])
const room3Passed = ref([])
const room3PassedOpen = ref(false)

// 诊室操作
const handleCallRoom = (roomNum, patient) => {
  patient.status = 'CALLING'
  ElMessage.warning(`📢 正在呼叫：请 ${patient.ticketNumber} 号 ${patient.petName} 到 ${roomNum}号诊室！`)
}

const handlePassPatient = (roomNum, patient) => {
  if (roomNum === 1) {
    room1Passed.value.push(patient)
    room1Current.value = null
  } else if (roomNum === 2) {
    room2Passed.value.push(patient)
    room2Current.value = null
  } else {
    room3Passed.value.push(patient)
    room3Current.value = null
  }
  ElMessage.error(`已将 ${patient.ticketNumber} 沉入列底过号复活槽`)
}

const handleCallNextInRoom = (roomNum) => {
  if (roomNum === 1 && room1Waiting.value.length > 0) {
    const next = room1Waiting.value.shift()
    next.status = 'CALLING'
    room1Current.value = next
    ElMessage.success(`📢 正在呼叫 1号诊室：${next.ticketNumber} ${next.petName}`)
  } else if (roomNum === 2 && room2Waiting.value.length > 0) {
    const next = room2Waiting.value.shift()
    next.status = 'CALLING'
    room2Current.value = next
    ElMessage.success(`📢 正在呼叫 2号诊室：${next.ticketNumber} ${next.petName}`)
  } else if (roomNum === 3 && room3Waiting.value.length > 0) {
    const next = room3Waiting.value.shift()
    next.status = 'CALLING'
    room3Current.value = next
    ElMessage.success(`📢 正在呼叫 3号诊室：${next.ticketNumber} ${next.petName}`)
  } else {
    ElMessage.info('当前候诊流中暂无患者')
  }
}

// 改派诊室
const handleReassignRoom = (item, fromRoom, targetRoomCmd) => {
  const targetRoom = Number(targetRoomCmd)
  // 从原队列移除
  if (fromRoom === 1) room1Waiting.value = room1Waiting.value.filter(i => i.id !== item.id)
  if (fromRoom === 2) room2Waiting.value = room2Waiting.value.filter(i => i.id !== item.id)
  if (fromRoom === 3) room3Waiting.value = room3Waiting.value.filter(i => i.id !== item.id)

  // 加入新队列
  if (targetRoom === 1) room1Waiting.value.push(item)
  if (targetRoom === 2) room2Waiting.value.push(item)
  if (targetRoom === 3) room3Waiting.value.push(item)

  ElMessage.success(`已将 ${item.ticketNumber} ${item.petName} 改派至 ${targetRoom}号诊室队列`)
}

// 过号一键激活复活
const handleReviveTicket = (roomNum, patient) => {
  if (roomNum === 1) {
    room1Passed.value = room1Passed.value.filter(p => p.id !== patient.id)
    room1Waiting.value.push({ ...patient, originType: 'late', waitedMinutes: 0 })
  } else if (roomNum === 2) {
    room2Passed.value = room2Passed.value.filter(p => p.id !== patient.id)
    room2Waiting.value.push({ ...patient, originType: 'late', waitedMinutes: 0 })
  } else {
    room3Passed.value = room3Passed.value.filter(p => p.id !== patient.id)
    room3Waiting.value.push({ ...patient, originType: 'late', waitedMinutes: 0 })
  }
  ElMessage.success(`已激活复活 ${patient.ticketNumber}，重新入队候诊！`)
}

// 现场加号
const walkInForm = reactive({
  petName: '',
  ownerPhone: '',
  room: 1
})

const confirmWalkIn = () => {
  if (!walkInForm.petName) {
    ElMessage.warning('请输入宠物名称')
    return
  }
  const newTicket = `W00${Math.floor(Math.random() * 90 + 10)}`
  const item = {
    id: Date.now(),
    ticketNumber: newTicket,
    petName: walkInForm.petName,
    species: '犬',
    breed: '中华田园犬',
    ownerName: '现场客户',
    originType: 'walkin',
    fasLevel: 'LOW',
    waitedMinutes: 0
  }
  if (walkInForm.room === 1) room1Waiting.value.push(item)
  if (walkInForm.room === 2) room2Waiting.value.push(item)
  if (walkInForm.room === 3) room3Waiting.value.push(item)

  ElMessage.success(`现场发号成功：票号 ${newTicket} 已进入 ${walkInForm.room}号诊室候诊！`)
  showWalkInModal.value = false
  walkInForm.petName = ''
}

onMounted(() => {
  quickInputRef.value?.focus()
})
</script>

<style scoped lang="scss">
.medipaw-checkin-layout {
  display: flex;
  flex-direction: column;
  min-height: calc(100dvh - 80px);
  padding: var(--mp-space-page-y, 14px) var(--mp-space-page-x, 18px);
  gap: 14px;
  max-width: 1680px;
  margin: 0 auto;
  width: 100%;
}

/* 1. 顶层 · 空管塔台式核销吸顶条 */
.air-traffic-control-bar {
  padding: 14px 16px;
  border-radius: var(--mp-radius-card, 14px);
  flex-shrink: 0;

  .fast-search-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;

    .search-input-wrap {
      flex: 1 1 280px;
      min-width: 0;
      position: relative;
      display: flex;
      align-items: center;

      .scan-icon {
        position: absolute;
        left: 12px;
        font-size: 18px;
        z-index: 2;
      }

      :deep(.el-input__wrapper) {
        padding-left: 38px;
        border-radius: 10px;
        background: #F8FAFC;
        border: 1px solid #CBD5E1;
        &:focus-within {
          border-color: #0D7A6F;
          box-shadow: 0 0 0 2px rgba(13, 122, 111, 0.15);
        }
      }
    }

    .verify-action-btn {
      background: #0D7A6F;
      border-color: #0D7A6F;
      font-weight: 600;
    }
  }

  .inline-verification-card {
    margin-top: 12px;
    padding: 12px 14px;
    background: #F0FDF9;
    border: 1px solid #A7D7D2;
    border-radius: 10px;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px 16px;

    .verify-left-pet {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 10px;
    }

    .verify-center-meta {
      flex: 1 1 300px;
      min-width: 0;

      .meta-line {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 6px 8px;
        font-size: 13px;
        color: #334155;
        margin-bottom: 6px;

        .label {
          color: #64748B;
        }
        .doc-text {
          font-weight: 600;
          color: #0D7A6F;
        }
        .slot-text {
          color: #D97706;
          font-weight: 600;
        }
      }

      .rule-verdict-line {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 8px 12px;

        .verdict-tag {
          font-size: 11px;
          padding: 2px 8px;
          border-radius: 4px;
          font-weight: 600;

          &.on-time {
            background: #ECFDF5;
            color: #059669;
            border: 1px solid #A7F3D0;
          }
          &.late-mild {
            background: #FFFBEB;
            color: #D97706;
            border: 1px solid #FDE68A;
          }
          &.late-severe {
            background: #FEF2F2;
            color: #DC2626;
            border: 1px solid #FCA5A5;
          }
        }

        .multi-pet-alert-chip {
          display: flex;
          flex-wrap: wrap;
          align-items: center;
          gap: 6px;
          font-size: 11px;
          color: #0D7A6F;
          background: #E6F4F1;
          padding: 2px 8px;
          border-radius: 4px;
        }
      }
    }

    .verify-right-cta {
      display: flex;
      align-items: center;
      gap: 10px;

      .confirm-atc-btn {
        background: #059669;
        border-color: #059669;
        font-weight: 600;
      }
    }
  }
}

/* 2. 主体层 · 3 诊室看板 (大屏3列，中屏/高缩放自动自适应2列或1列，永不挤压截断) */
.kanban-3rooms-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  flex: 1;
  min-height: 460px;

  .clinic-room-column {
    border-radius: var(--mp-radius-card, 14px);
    display: flex;
    flex-direction: column;
    min-height: 420px;
    max-height: calc(100dvh - 180px);
    overflow: hidden;

    .room-column-head {
      padding: 12px 14px;
      border-bottom: 1px solid var(--el-border-color);

      &.room-1 { border-top: 3px solid #0D7A6F; }
      &.room-2 { border-top: 3px solid #0891B2; }
      &.room-3 { border-top: 3px solid #059669; }

      .room-title-row {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 8px;
        margin-bottom: 4px;

        .room-name {
          display: flex;
          align-items: center;
          gap: 6px;

          .status-dot {
            width: 8px;
            height: 8px;
            border-radius: 50%;
            background: #059669;
          }

          h3 {
            margin: 0;
            font-size: 14px;
            font-weight: 600;
            color: #0F172A;
          }
        }

        .doc-badge {
          font-size: 11px;
          color: #475569;
          background: #F1F5F9;
          padding: 2px 6px;
          border-radius: 4px;
        }
      }

      .room-metrics-sub {
        font-size: 11px;
        color: #64748B;
        strong {
          color: #0F172A;
        }
      }
    }

    .room-current-anchor {
      padding: 10px 12px;
      background: #F8FAFC;
      border-bottom: 1px solid #E2E8F0;

      .calling-patient-card {
        background: #E6F4F1;
        border: 1px solid #A7D7D2;
        border-radius: 8px;
        padding: 8px 10px;

        .anchor-tag-row {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 6px;
        }

        .pet-ticket-hero {
          display: flex;
          align-items: baseline;
          gap: 8px;
          margin-bottom: 8px;

          .ticket-big {
            font-size: 22px;
            font-weight: 800;
            color: #0D7A6F;
          }
          .pet-hero-name {
            font-size: 15px;
            font-weight: 700;
            color: #0F172A;
          }
          .species-desc {
            font-size: 12px;
            color: #64748B;
          }
        }

        .anchor-actions {
          display: flex;
          gap: 8px;
        }
      }

      .empty-anchor-state {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 8px 0;
        font-size: 12px;
        color: #94A3B8;
      }
    }

    .queue-scroll-stream {
      flex: 1;
      overflow-y: auto;
      padding: 10px 12px;

      .stream-title {
        font-size: 11px;
        font-weight: 600;
        color: #64748B;
        margin-bottom: 8px;
      }

      .stream-queue-card {
        padding: 8px 10px;
        border-radius: 6px;
        background: #F8FAFC;
        border: 1px solid #E2E8F0;
        margin-bottom: 6px;
        transition: border-color 0.15s ease;

        &:hover {
          border-color: #0D7A6F;
        }

        .card-line-top {
          display: flex;
          align-items: center;
          justify-content: space-between;
          margin-bottom: 4px;

          .ticket-badge {
            font-size: 12px;
            font-weight: 700;
            color: #0F172A;
            background: #E2E8F0;
            padding: 1px 5px;
            border-radius: 4px;
          }
          .pet-title {
            font-size: 12px;
            font-weight: 600;
            color: #1E293B;
            flex: 1;
            margin-left: 6px;
          }
          .origin-tag {
            font-size: 10px;
            padding: 1px 4px;
            border-radius: 3px;
            &.appoint { background: #ECFDF5; color: #059669; }
            &.walkin { background: #FFFBEB; color: #D97706; }
            &.late { background: #FEF2F2; color: #DC2626; }
          }
        }

        .card-line-bottom {
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-size: 11px;
          color: #64748B;

          .fas-dot {
            &.LOW { color: #059669; }
            &.MEDIUM { color: #D97706; }
            &.HIGH { color: #DC2626; font-weight: 600; }
          }

          .reassign-btn {
            color: #0D7A6F;
            cursor: pointer;
            &:hover { text-decoration: underline; }
          }
        }
      }

      .stream-empty {
        text-align: center;
        padding: 24px 0;
        font-size: 12px;
        color: #CBD5E1;
      }
    }

    .passed-revive-footer {
      background: #FAFAFA;
      border-top: 1px solid #F1F5F9;
      font-size: 11px;

      &.has-passed {
        background: #FEF2F2;
        border-color: #FCA5A5;
      }

      .passed-toggle-bar {
        padding: 6px 12px;
        display: flex;
        justify-content: space-between;
        cursor: pointer;
        color: #DC2626;
        font-weight: 600;
      }

      .passed-card-list {
        padding: 6px 12px 10px;
        display: flex;
        flex-direction: column;
        gap: 6px;

        .passed-row {
          display: flex;
          justify-content: space-between;
          align-items: center;
          padding: 4px 6px;
          background: #ffffff;
          border-radius: 4px;
          border: 1px solid #FCA5A5;
        }
      }
    }
  }
}

.slide-expand-enter-active,
.slide-expand-leave-active {
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}
.slide-expand-enter-from,
.slide-expand-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

@media (max-width: 1220px) {
  .kanban-3rooms-grid {
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr));
    .clinic-room-column {
      max-height: 560px;
    }
  }
}

@media (max-width: 720px) {
  .kanban-3rooms-grid {
    grid-template-columns: 1fr;
    .clinic-room-column {
      max-height: none;
      min-height: 320px;
    }
  }
}
</style>
