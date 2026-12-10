<template>
  <view class="detail-page safe-bottom">
    <view v-if="!appointment" class="card" style="padding: 60rpx 32rpx; text-align: center;">
      <text style="display:block; font-size: 30rpx; font-weight: 600; color: #334155;">{{ loadError || '暂无预约详情记录' }}</text>
      <button class="btn-primary" style="margin-top: 28rpx;" @tap="reAppoint">去预约挂号</button>
    </view>
    <template v-else>
    <!-- 顶部状态横幅 -->
    <view class="status-banner" :class="statusBgClass">
      <view class="status-icon-wrap">
        <text class="status-icon">{{ statusIcon }}</text>
      </view>
      <view class="status-text-box">
        <text class="status-title">{{ appointment.statusText }}</text>
        <text class="status-desc">{{ statusDesc }}</text>
      </view>
    </view>

    <!-- 挂号核销签到码 (用于到店前台扫码或自助机取号) -->
    <view class="card checkin-code-card" v-if="appointment.status === 0 || appointment.status === 1">
      <view class="code-title">到店就诊核销码</view>
      <view class="qr-placeholder">
        <view class="mock-qr">
          <text class="qr-text">PET-AP-{{ appointment.appointNo }}</text>
        </view>
      </view>
      <text class="code-num">预约号: {{ appointment.appointNo }}</text>
      <text class="code-tip">到店后出示给前台护士，或在预约前30分钟点击下方自助签到</text>
    </view>

    <!-- 挂号预约详细信息卡片 -->
    <view class="card info-card">
      <view class="card-title-row">
        <text class="title">就诊信息</text>
        <text class="dept-badge">{{ appointment.deptName }}</text>
      </view>

      <view class="info-list">
        <view class="info-item">
          <text class="label">就诊诊室</text>
          <text class="val highlight">{{ appointment.roomName }}</text>
        </view>
        <view class="info-item">
          <text class="label">主治医生</text>
          <text class="val">{{ appointment.doctorName }} ({{ appointment.doctorTitle }})</text>
        </view>
        <view class="info-item">
          <text class="label">预约时间</text>
          <text class="val font-bold">{{ appointment.appointDate }} {{ appointment.timeSlot }}</text>
        </view>
        <view class="info-item">
          <text class="label">门诊挂号费</text>
          <text class="val price">¥{{ appointment.fee }} (先诊后付)</text>
        </view>
      </view>
    </view>

    <!-- 宠物信息卡片 -->
    <view class="card pet-card">
      <view class="card-title-row">
        <text class="title">就诊宠物信息</text>
      </view>
      <view class="pet-flex">
        <view class="pet-avatar">
          <text class="emoji">{{ appointment.petSpecies === 'cat' ? '🐱' : '🐶' }}</text>
        </view>
        <view class="pet-meta">
          <view class="name-line">
            <text class="p-name">{{ appointment.petName }}</text>
            <text class="p-breed">{{ appointment.petBreed }}</text>
          </view>
          <text class="p-weight">登记体重：{{ appointment.petWeight }} kg</text>
        </view>
      </view>

      <view class="complaint-box">
        <text class="c-label">就诊主诉：</text>
        <text class="c-content">{{ appointment.chiefComplaint || '暂无详细描述' }}</text>
      </view>
    </view>

    <!-- 业务规则告知 -->
    <view class="rules-card">
      <view class="rules-title">📌 就诊与退改须知</view>
      <text class="rule-p">• 取消规则：提前 2 小时以上可无责取消；30天内爽约达2次系统将限制挂号7天。</text>
      <text class="rule-p">• 签到规则：预约时段前 30 分钟开启签到；迟到 15 分钟内保留原号，超时转普通轮候。</text>
      <text class="rule-p">• 费用规则：本诊所实行“先诊后付”，接诊并开立处方检查后统一在 H5 或前台结账。</text>
    </view>

    <!-- 底部操作悬浮栏 -->
    <view class="action-footer">
      <!-- 待就诊状态：可取消 + 自助签到 -->
      <block v-if="appointment.status === 0">
        <button class="btn-cancel" @tap="handleCancelAppointment">
          取消预约
        </button>
        <button class="btn-primary flex-1" @tap="handleCheckIn">
          到店签到取号
        </button>
      </block>

      <!-- 候诊中状态：直接查看排队进度 -->
      <block v-else-if="appointment.status === 1">
        <button class="btn-primary flex-1 btn-queue" @tap="navToQueue">
          实时排队进度 (查看叫号)
        </button>
      </block>

      <!-- 已完成状态：查看病历详情 -->
      <block v-else-if="appointment.status === 4">
        <button class="btn-primary flex-1" @tap="navToRecord">
          查看电子病历与处方
        </button>
      </block>

      <!-- 已取消或爽约状态：返回重新预约 -->
      <block v-else>
        <button class="btn-primary flex-1" @tap="reAppoint">
          重新预约
        </button>
      </block>
    </view>
    </template>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import * as appointmentApi from '../../api/appointment'
import * as queueApi from '../../api/queue'

const userStore = useUserStore()
const appointmentId = ref(null)
const appointment = ref(null)
const loadError = ref('')

const mapStatusCode = (status) => {
  if (typeof status === 'number') return status
  const s = String(status || '').toUpperCase()
  if (s === 'BOOKED') return 0
  if (s === 'CHECKED_IN' || s === 'WAITING' || s === 'CALLING') return 1
  if (s === 'IN_VISIT' || s === 'CONSULTING') return 2
  if (s === 'COMPLETED' || s === 'FINISHED') return 4
  if (s === 'CANCELLED') return 5
  if (s === 'MISSED') return 6
  return 0
}

const mapStatusText = (code) => {
  const map = { 0: '待到店就诊', 1: '候诊排队中', 2: '接诊进行中', 4: '诊疗已完成', 5: '已取消', 6: '已爽约' }
  return map[code] || '待处理'
}

const normalizeAppointment = (raw) => {
  if (!raw) return null
  const code = mapStatusCode(raw.status)
  return {
    id: raw.id,
    appointNo: raw.appointNo || raw.appointCode || `AP${raw.id}`,
    deptName: raw.deptName || '门诊科室',
    roomName: raw.roomName || raw.deptName || '门诊诊室',
    doctorName: raw.doctorName || '主治兽医',
    doctorTitle: raw.doctorTitle || '执业兽医师',
    fee: raw.fee || '30.00',
    appointDate: raw.appointDate || '--',
    timeSlot: raw.timeSlot || '--',
    petSpecies: raw.petSpecies || (raw.species === '猫' ? 'cat' : 'dog'),
    petName: raw.petName || '待诊爱宠',
    petBreed: raw.petBreed || raw.breed || '',
    petWeight: raw.petWeight || '--',
    chiefComplaint: raw.chiefComplaint || raw.remark || '常规预约就诊',
    status: code,
    statusText: mapStatusText(code)
  }
}

onLoad((options) => {
  if (options && options.id) {
    appointmentId.value = options.id
  }
})

onMounted(async () => {
  if (!userStore.token) {
    loadError.value = '请先登录宠主账号查看预约详情'
    return
  }
  try {
    if (appointmentId.value) {
      const res = await appointmentApi.getAppointmentDetail(appointmentId.value)
      appointment.value = normalizeAppointment(res)
    } else {
      const list = await appointmentApi.getMyAppointments({ pageNum: 1, pageSize: 1 })
      const records = list?.records || (Array.isArray(list) ? list : [])
      appointment.value = records.length > 0 ? normalizeAppointment(records[0]) : null
    }
  } catch (e) {
    loadError.value = e?.message || '获取预约详情失败'
    uni.showToast({ title: loadError.value, icon: 'none' })
  }
})

const statusBgClass = computed(() => {
  switch (appointment.value?.status) {
    case 0: return 'bg-orange'
    case 1: return 'bg-blue'
    case 2: return 'bg-purple'
    case 4: return 'bg-green'
    case 5: return 'bg-gray'
    case 6: return 'bg-red'
    default: return 'bg-orange'
  }
})

const statusIcon = computed(() => {
  switch (appointment.value?.status) {
    case 0: return '⏳'
    case 1: return '📢'
    case 2: return '🩺'
    case 4: return '✅'
    case 5: return '✖️'
    case 6: return '⚠️'
    default: return '🐾'
  }
})

const statusDesc = computed(() => {
  switch (appointment.value?.status) {
    case 0: return '请在就诊开始前30分钟内到店完成签到取号'
    case 1: return '已成功取号，当前排队等待兽医师呼叫'
    case 2: return '兽医师接诊中，请进入诊室'
    case 4: return '本次门诊已结束，电子病历与处方已归档'
    case 5: return '预约已取消'
    case 6: return '逾期未签到就诊，已记入爽约'
    default: return ''
  }
})

// 取消预约 (规则2: 提前2小时)
function handleCancelAppointment() {
  uni.showModal({
    title: '确认取消预约？',
    content: '门诊号源宝贵。就诊前2小时可无责取消，30天内爽约2次将限制预约7天。',
    confirmColor: '#FF4D4F',
    confirmText: '确定取消',
    cancelText: '我再想想',
    success: async (res) => {
      if (res.confirm) {
        try {
          await appointmentApi.cancelAppointment(appointment.value.id, '宠主自主取消')
          appointment.value.status = 5
          appointment.value.statusText = '已取消'
          uni.showToast({ title: '预约已取消', icon: 'success' })
        } catch (e) {
          uni.showModal({
            title: '取消未成功',
            content: e?.message || '距就诊不足 2 小时或预约状态不支持取消',
            showCancel: false
          })
        }
      }
    }
  })
}

// 到店签到 (规则3: 预约前30分钟)
async function handleCheckIn() {
  uni.showLoading({ title: '正在办理签到...' })
  try {
    const ticket = await queueApi.checkInAppointment(appointment.value.id)
    appointment.value.status = 1
    appointment.value.statusText = '候诊排队中'
    uni.showToast({ title: '签到成功，已进入候诊队列', icon: 'success' })
    setTimeout(() => {
      uni.navigateTo({
        url: ticket?.id ? `/pages/queue/progress?ticketId=${ticket.id}` : '/pages/queue/progress'
      })
    }, 900)
  } catch (e) {
    uni.showModal({
      title: '签到未通过',
      content: e?.message || '当前尚未到达预约可签到时间窗口',
      showCancel: false
    })
  } finally {
    uni.hideLoading()
  }
}

function navToQueue() {
  uni.navigateTo({
    url: '/pages/queue/progress?ticketId=T201'
  })
}

function navToRecord() {
  uni.navigateTo({
    url: '/pages/record/detail?id=501'
  })
}

function reAppoint() {
  uni.switchTab({
    url: '/pages/appointment/appointment'
  })
}
</script>

<style lang="scss" scoped>
.detail-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding-bottom: 140rpx;
}

/* 状态横幅 */
.status-banner {
  display: flex;
  align-items: center;
  padding: 36rpx 32rpx;
  color: #ffffff;

  &.bg-orange { background: $primary-gradient; }
  &.bg-blue { background: linear-gradient(135deg, #40A9FF 0%, #1890FF 100%); }
  &.bg-purple { background: linear-gradient(135deg, #9254DE 0%, #722ED1 100%); }
  &.bg-green { background: linear-gradient(135deg, #73D13D 0%, #52C41A 100%); }
  &.bg-gray { background: #8C8C8C; }
  &.bg-red { background: linear-gradient(135deg, #FF7875 0%, #FF4D4F 100%); }

  .status-icon-wrap {
    width: 80rpx;
    height: 80rpx;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.25);
    display: flex;
    align-items: center;
    justify-content: center;
    margin-right: 20rpx;

    .status-icon {
      font-size: 44rpx;
    }
  }

  .status-text-box {
    flex: 1;

    .status-title {
      font-size: 34rpx;
      font-weight: bold;
      display: block;
      margin-bottom: 4rpx;
    }

    .status-desc {
      font-size: 22rpx;
      opacity: 0.9;
    }
  }
}

.card {
  margin: 20rpx 24rpx;
  background: #ffffff;
  border-radius: $radius-lg;
  padding: 28rpx;
  box-shadow: $shadow-base;
}

/* 核销签到码 */
.checkin-code-card {
  text-align: center;

  .code-title {
    font-size: 28rpx;
    font-weight: bold;
    color: $text-main;
    margin-bottom: 18rpx;
  }

  .qr-placeholder {
    display: flex;
    justify-content: center;
    margin-bottom: 16rpx;

    .mock-qr {
      width: 280rpx;
      height: 280rpx;
      background: #F7F8FA;
      border: 3rpx dashed #D9D9D9;
      border-radius: $radius-base;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 20rpx;

      .qr-text {
        font-size: 24rpx;
        color: $text-secondary;
        font-family: monospace;
        word-break: break-all;
      }
    }
  }

  .code-num {
    font-size: 28rpx;
    font-weight: bold;
    color: $primary-dark;
    display: block;
    margin-bottom: 8rpx;
  }

  .code-tip {
    font-size: 22rpx;
    color: $text-secondary;
  }
}

/* 信息卡片 */
.info-card, .pet-card {
  .card-title-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20rpx;
    padding-bottom: 16rpx;
    border-bottom: 1rpx solid $border-color;

    .title {
      font-size: 28rpx;
      font-weight: bold;
      color: $text-main;
    }

    .dept-badge {
      font-size: 22rpx;
      background: $primary-light;
      color: $primary;
      padding: 4rpx 14rpx;
      border-radius: $radius-round;
      font-weight: 500;
    }
  }

  .info-list {
    .info-item {
      display: flex;
      justify-content: space-between;
      font-size: 26rpx;
      margin-bottom: 14rpx;

      .label {
        color: $text-secondary;
      }
      .val {
        color: $text-main;

        &.highlight { color: #1890FF; font-weight: bold; }
        &.price { color: #FAAD14; font-weight: bold; }
      }
    }
  }
}

.pet-flex {
  display: flex;
  align-items: center;
  margin-bottom: 20rpx;

  .pet-avatar {
    width: 80rpx;
    height: 80rpx;
    border-radius: 40rpx;
    background: #FFF2E6;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-right: 18rpx;

    .emoji { font-size: 44rpx; }
  }

  .pet-meta {
    .name-line {
      display: flex;
      align-items: center;
      margin-bottom: 6rpx;

      .p-name {
        font-size: 28rpx;
        font-weight: bold;
        color: $text-main;
        margin-right: 12rpx;
      }
      .p-breed {
        font-size: 22rpx;
        color: $text-secondary;
      }
    }

    .p-weight {
      font-size: 22rpx;
      color: $primary;
    }
  }
}

.complaint-box {
  background: #F9F9F9;
  border-radius: $radius-sm;
  padding: 16rpx;

  .c-label {
    font-size: 22rpx;
    font-weight: bold;
    color: $text-secondary;
    display: block;
    margin-bottom: 4rpx;
  }
  .c-content {
    font-size: 24rpx;
    color: $text-regular;
    line-height: 1.4;
  }
}

.rules-card {
  margin: 20rpx 24rpx;
  background: #FFFBE6;
  border-radius: $radius-base;
  padding: 22rpx;

  .rules-title {
    font-size: 24rpx;
    font-weight: bold;
    color: #D48806;
    margin-bottom: 10rpx;
  }
  .rule-p {
    font-size: 20rpx;
    color: #8C6B2D;
    line-height: 1.5;
    display: block;
    margin-bottom: 6rpx;
  }
}

.action-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #ffffff;
  padding: 20rpx 32rpx;
  display: flex;
  gap: 20rpx;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.06);
  z-index: 20;

  .btn-cancel {
    width: 220rpx;
    height: 84rpx;
    line-height: 80rpx;
    font-size: 28rpx;
    border-radius: $radius-round;
    background: #ffffff;
    border: 2rpx solid #D9D9D9;
    color: $text-secondary;
  }

  .btn-queue {
    background: linear-gradient(135deg, #40A9FF 0%, #1890FF 100%);
    box-shadow: 0 8rpx 20rpx rgba(24, 144, 255, 0.2);
  }
}
</style>
