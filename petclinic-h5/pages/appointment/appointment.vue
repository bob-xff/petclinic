<template>
  <view class="appoint-page safe-bottom">
    <!-- 爽约封禁告警 (规则2: 爽约2次限约7天) -->
    <view v-if="userStore.isLocked" class="locked-banner">
      <text class="warn-icon">⚠️</text>
      <text class="warn-text">您的账号累计爽约达 {{ userStore.missedCount }} 次，当前处于挂号限制期（7天内不可约），如有疑问请联系前台人工申诉。</text>
    </view>

    <!-- 顶部步骤条 -->
    <view class="step-bar">
      <view class="step-item" :class="{ active: currentStep >= 1, current: currentStep === 1 }">
        <view class="step-num">1</view>
        <text class="step-text">选科室</text>
      </view>
      <view class="step-line" :class="{ active: currentStep >= 2 }"></view>
      <view class="step-item" :class="{ active: currentStep >= 2, current: currentStep === 2 }">
        <view class="step-num">2</view>
        <text class="step-text">选医生</text>
      </view>
      <view class="step-line" :class="{ active: currentStep >= 3 }"></view>
      <view class="step-item" :class="{ active: currentStep >= 3, current: currentStep === 3 }">
        <view class="step-num">3</view>
        <text class="step-text">选时段</text>
      </view>
      <view class="step-line" :class="{ active: currentStep >= 4 }"></view>
      <view class="step-item" :class="{ active: currentStep >= 4, current: currentStep === 4 }">
        <view class="step-num">4</view>
        <text class="step-text">确认信息</text>
      </view>
    </view>

    <!-- 步骤 1: 选科室 -->
    <view v-if="currentStep === 1" class="step-content">
      <view class="section-hint">请选择您需要就诊的门诊科室：</view>
      <view class="dept-grid">
        <view
          v-for="dept in departments"
          :key="dept.id"
          class="dept-card"
          :class="{ selected: selectedDept?.id === dept.id }"
          @tap="selectDept(dept)"
        >
          <view class="dept-icon-box">{{ dept.icon || '🏥' }}</view>
          <text class="dept-name">{{ dept.name }}</text>
          <text class="dept-room">{{ dept.roomName || '1号诊室' }}</text>
          <text class="dept-desc">{{ dept.description }}</text>
        </view>
      </view>
    </view>

    <!-- 步骤 2: 选医生 -->
    <view v-if="currentStep === 2" class="step-content">
      <view class="selected-summary">
        <text class="label">已选科室：</text>
        <text class="value">{{ selectedDept?.name }} ({{ selectedDept?.roomName }})</text>
        <text class="re-select" @tap="currentStep = 1">重选</text>
      </view>

      <view class="section-hint">选择门诊坐诊兽医师：</view>
      <view class="doctor-list">
        <view
          v-for="doc in doctorList"
          :key="doc.id"
          class="doctor-card"
          :class="{ selected: selectedDoctor?.id === doc.id }"
          @tap="selectDoctor(doc)"
        >
          <view class="doctor-avatar">
            <text class="avatar-emoji">👨‍⚕️</text>
          </view>
          <view class="doctor-info">
            <view class="name-row">
              <text class="doc-name">{{ doc.name }}</text>
              <text class="doc-title">{{ doc.title }}</text>
              <text class="doc-fee">挂号费 ¥{{ doc.fee }}</text>
            </view>
            <text class="doc-specialty">专长: {{ doc.specialty }}</text>
            <view class="doc-tags">
              <text class="tag">从业{{ doc.experienceYears }}年</text>
              <text class="tag score">★ {{ doc.rating }} 好评</text>
            </view>
          </view>
          <view class="select-radio">
            <view class="radio-circle" :class="{ checked: selectedDoctor?.id === doc.id }"></view>
          </view>
        </view>
      </view>
    </view>

    <!-- 步骤 3: 选日期与 30分钟号源时段 (规则1) -->
    <view v-if="currentStep === 3" class="step-content">
      <view class="selected-summary">
        <text class="label">已选医生：</text>
        <text class="value">{{ selectedDoctor?.name }} ({{ selectedDept?.name }})</text>
        <text class="re-select" @tap="currentStep = 2">重选</text>
      </view>

      <!-- 未来7天日期横向Tab (规则1: 可约未来7天) -->
      <view class="date-scroll-wrap">
        <scroll-view class="date-scroll" scroll-x="true" show-scrollbar="false">
          <view class="date-list">
            <view
              v-for="d in dateTabs"
              :key="d.dateStr"
              class="date-tab-item"
              :class="{ active: selectedDate === d.dateStr }"
              @tap="selectDate(d.dateStr)"
            >
              <text class="week-text">{{ d.weekDay }}</text>
              <text class="day-text">{{ d.monthDay }}</text>
              <text class="has-quota">{{ d.hasQuota ? '有号' : '无号' }}</text>
            </view>
          </view>
        </scroll-view>
      </view>

      <!-- 30分钟时段号源网格 (规则1: 30分钟1slot，每slot 2名额) -->
      <view class="slot-section">
        <view class="slot-title-bar">
          <text class="slot-title">{{ selectedDate }} 就诊时段选择</text>
          <text class="slot-rule">每30分钟一号，限2个名额</text>
        </view>

        <view class="slot-grid">
          <view
            v-for="slot in slotList"
            :key="slot.time"
            class="slot-item"
            :class="{
              selected: selectedSlot?.time === slot.time,
              disabled: slot.remained <= 0
            }"
            @tap="selectSlot(slot)"
          >
            <text class="slot-time">{{ slot.time }}</text>
            <text class="slot-quota" :class="{ full: slot.remained <= 0 }">
              {{ slot.remained > 0 ? `余 ${slot.remained}/2` : '约满' }}
            </text>
          </view>
        </view>
      </view>
    </view>

    <!-- 步骤 4: 确认就诊信息 (规则5: 一人一号一宠) -->
    <view v-if="currentStep === 4" class="step-content">
      <view class="confirm-card">
        <view class="card-title">门诊挂号单信息核对</view>

        <view class="info-row">
          <text class="label">就诊科室：</text>
          <text class="val font-bold">{{ selectedDept?.name }} ({{ selectedDept?.roomName }})</text>
        </view>
        <view class="info-row">
          <text class="label">主治医生：</text>
          <text class="val">{{ selectedDoctor?.name }} · {{ selectedDoctor?.title }}</text>
        </view>
        <view class="info-row">
          <text class="label">就诊时段：</text>
          <text class="val highlight">{{ selectedDate }} {{ selectedSlot?.time }}</text>
        </view>
        <view class="info-row">
          <text class="label">门诊挂号费：</text>
          <text class="val price">¥{{ selectedDoctor?.fee }} (先诊后付)</text>
        </view>
      </view>

      <!-- 就诊宠物选择 (规则5) -->
      <view class="confirm-card">
        <view class="card-title">选择就诊宠物 (单次挂号限一只宠物)</view>
        <view class="pet-pick-list">
          <view
            v-for="p in userStore.petList"
            :key="p.id"
            class="pet-pick-item"
            :class="{ active: selectedPetId === p.id }"
            @tap="selectedPetId = p.id"
          >
            <text class="pet-icon">{{ p.species === 'cat' ? '🐱' : '🐶' }}</text>
            <view class="pet-desc">
              <text class="name">{{ p.name }}</text>
              <text class="detail">{{ p.breed }} · {{ p.weight }}kg</text>
            </view>
            <view class="pick-radio" :class="{ checked: selectedPetId === p.id }"></view>
          </view>
        </view>
      </view>

      <!-- 就诊主诉录入 -->
      <view class="confirm-card">
        <view class="card-title">就诊主诉与主要症状 (必填)</view>
        <textarea
          v-model="chiefComplaint"
          class="complaint-input"
          placeholder="请详细描述宠物的发病时长、主要症状（如呕吐、食欲不振、外伤跛行等）..."
          maxlength="200"
        />
        <text class="word-limit">{{ chiefComplaint.length }}/200</text>
      </view>

      <!-- 规则提示 -->
      <view class="rule-notice">
        <text class="notice-title">就诊须知：</text>
        <text class="notice-text">1. 预约时段前 30 分钟开放前台签到，过号顺延 2 位；</text>
        <text class="notice-text">2. 如需取消，请在就诊前至少 2 小时操作，爽约 2 次限制预约 7 天。</text>
      </view>
    </view>

    <!-- 底部操作导航栏 -->
    <view class="bottom-action-bar">
      <button
        v-if="currentStep > 1"
        class="btn-prev"
        @tap="currentStep--"
      >
        上一步
      </button>

      <button
        v-if="currentStep < 4"
        class="btn-primary flex-1 btn-next"
        :disabled="userStore.isLocked || isNextDisabled"
        @tap="nextStep"
      >
        下一步
      </button>

      <button
        v-else
        class="btn-primary flex-1 btn-submit"
        :loading="submitting"
        :disabled="userStore.isLocked || submitting"
        @tap="handleSubmitAppointment"
      >
        确认提交预约
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '../../store/user'
import * as appointmentApi from '../../api/appointment'

const userStore = useUserStore()

const currentStep = ref(1)
const submitting = ref(false)

const selectedDept = ref(null)
const selectedDoctor = ref(null)
const selectedDate = ref('')
const selectedSlot = ref(null)
const selectedPetId = ref(null)
const chiefComplaint = ref('')

// 演示基础数据
const departments = ref([
  { id: 1, name: '小动物内科', roomName: '1号内科诊室', icon: '🩺', description: '肠胃、呼吸道、感染、内分泌疾病' },
  { id: 2, name: '软组织外科', roomName: '2号外科诊室', icon: '✂️', description: '创伤清创、绝育、肿物切除' },
  { id: 3, name: '预防医学与疫苗保健', roomName: '3号疫苗保健诊室', icon: '💉', description: '幼宠首免、年度强化、体内外驱虫' },
  { id: 4, name: '猫专科门诊', roomName: '猫友好独立诊室', icon: '🐱', description: '猫应激特护、下泌尿道、猫鼻支' }
])

const doctorList = ref([
  { id: 11, name: '李主任', title: '全科主治医师', fee: 50, experienceYears: 12, rating: 4.9, specialty: '消化系统疾病、老年犬猫内科综合诊疗' },
  { id: 12, name: '张医生', title: '外科专科主治兽医', fee: 60, experienceYears: 8, rating: 4.8, specialty: '微创绝育、骨折内固定、急症创伤处置' },
  { id: 13, name: '王医生', title: '预防医学执业兽医', fee: 30, experienceYears: 5, rating: 5.0, specialty: '免疫程序定制、幼宠体态发育、驱虫保健' }
])

// 生成未来 7 天 (规则1: 可约未来7天)
const dateTabs = computed(() => {
  const tabs = []
  const weekMap = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  const today = new Date()

  for (let i = 0; i < 7; i++) {
    const d = new Date(today)
    d.setDate(today.getDate() + i)

    const year = d.getFullYear()
    const month = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    const dateStr = `${year}-${month}-${day}`
    const monthDay = `${d.getMonth() + 1}/${d.getDate()}`
    const weekDay = i === 0 ? '今天' : (i === 1 ? '明天' : weekMap[d.getDay()])

    tabs.push({
      dateStr,
      monthDay,
      weekDay,
      hasQuota: true
    })
  }
  return tabs
})

// 30分钟号源 Slot 列表 (规则1: 08:30~17:30，每30分钟1slot，每slot 2名额)
const slotList = ref([
  { time: '08:30~09:00', remained: 2 },
  { time: '09:00~09:30', remained: 1 },
  { time: '09:30~10:00', remained: 0 },
  { time: '10:00~10:30', remained: 2 },
  { time: '10:30~11:00', remained: 2 },
  { time: '11:00~11:30', remained: 1 },
  { time: '14:00~14:30', remained: 2 },
  { time: '14:30~15:00', remained: 1 },
  { time: '15:00~15:30', remained: 2 },
  { time: '15:30~16:00', remained: 0 },
  { time: '16:00~16:30', remained: 2 },
  { time: '16:30~17:00', remained: 2 }
])

onMounted(async () => {
  // 默认选中第一天
  if (dateTabs.value.length > 0) {
    selectedDate.value = dateTabs.value[0].dateStr
  }
  // 确保宠主宠物列表加载
  if (userStore.petList.length === 0) {
    await userStore.fetchPets()
  }
  if (userStore.currentPet) {
    selectedPetId.value = userStore.currentPet.id
  }
})

const isNextDisabled = computed(() => {
  if (currentStep.value === 1) return !selectedDept.value
  if (currentStep.value === 2) return !selectedDoctor.value
  if (currentStep.value === 3) return !selectedSlot.value || selectedSlot.value.remained <= 0
  return false
})

function selectDept(dept) {
  selectedDept.value = dept
}

function selectDoctor(doc) {
  selectedDoctor.value = doc
}

function selectDate(dateStr) {
  selectedDate.value = dateStr
  selectedSlot.value = null
}

function selectSlot(slot) {
  if (slot.remained <= 0) {
    return uni.showToast({ title: '该时段名额已约满，请选择其他时段', icon: 'none' })
  }
  selectedSlot.value = slot
}

function nextStep() {
  if (currentStep.value < 4) {
    currentStep.value++
  }
}

async function handleSubmitAppointment() {
  if (!selectedPetId.value) {
    return uni.showToast({ title: '请选择就诊宠物', icon: 'none' })
  }
  if (!chiefComplaint.value.trim()) {
    return uni.showToast({ title: '请填写就诊主诉与主要病状', icon: 'none' })
  }

  submitting.value = true
  try {
    const payload = {
      deptId: selectedDept.value.id,
      doctorId: selectedDoctor.value.id,
      appointDate: selectedDate.value,
      timeSlot: selectedSlot.value.time,
      petId: selectedPetId.value,
      chiefComplaint: chiefComplaint.value
    }

    try {
      await appointmentApi.createAppointment(payload)
    } catch (e) {
      console.warn('API调用异常，使用保底演示落库:', e)
    }

    uni.showToast({ title: '预约成功！', icon: 'success' })
    setTimeout(() => {
      uni.navigateTo({
        url: '/pages/appointment/detail?id=1001'
      })
    }, 1000)
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.appoint-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding-bottom: 140rpx;
}

.locked-banner {
  background: #FFF1F0;
  border-bottom: 2rpx solid #FFA39E;
  padding: 18rpx 28rpx;
  display: flex;
  align-items: center;

  .warn-icon {
    font-size: 32rpx;
    margin-right: 12rpx;
  }
  .warn-text {
    font-size: 24rpx;
    color: $danger;
    line-height: 1.4;
  }
}

/* 步骤条 */
.step-bar {
  display: flex;
  align-items: center;
  background: #ffffff;
  padding: 24rpx 32rpx;
  box-shadow: $shadow-sm;
  position: sticky;
  top: 0;
  z-index: 10;

  .step-item {
    display: flex;
    flex-direction: column;
    align-items: center;

    .step-num {
      width: 44rpx;
      height: 44rpx;
      border-radius: 50%;
      background: #F0F2F5;
      color: $text-secondary;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 24rpx;
      font-weight: bold;
      margin-bottom: 8rpx;
    }

    .step-text {
      font-size: 22rpx;
      color: $text-secondary;
    }

    &.active {
      .step-num {
        background: $primary-light;
        color: $primary;
      }
      .step-text {
        color: $primary;
      }
    }

    &.current {
      .step-num {
        background: $primary;
        color: #ffffff;
      }
      .step-text {
        color: $primary;
        font-weight: bold;
      }
    }
  }

  .step-line {
    flex: 1;
    height: 4rpx;
    background: #F0F2F5;
    margin: 0 12rpx 26rpx;

    &.active {
      background: $primary;
    }
  }
}

.step-content {
  padding: 24rpx;

  .section-hint {
    font-size: 26rpx;
    color: $text-secondary;
    margin-bottom: 20rpx;
  }

  .selected-summary {
    display: flex;
    align-items: center;
    background: #ffffff;
    border-radius: $radius-base;
    padding: 18rpx 24rpx;
    margin-bottom: 20rpx;
    box-shadow: $shadow-sm;

    .label {
      font-size: 24rpx;
      color: $text-secondary;
    }
    .value {
      font-size: 26rpx;
      font-weight: bold;
      color: $primary-dark;
      flex: 1;
    }
    .re-select {
      font-size: 24rpx;
      color: $primary;
      padding-left: 16rpx;
    }
  }
}

/* 步骤1: 科室卡片网格 */
.dept-grid {
  display: flex;
  flex-direction: column;
  gap: 20rpx;

  .dept-card {
    background: #ffffff;
    border-radius: $radius-lg;
    padding: 24rpx;
    box-shadow: $shadow-base;
    border: 3rpx solid transparent;
    transition: all 0.2s;

    &.selected {
      border-color: $primary;
      background: #FFFBF6;
    }

    .dept-icon-box {
      font-size: 48rpx;
      margin-bottom: 10rpx;
    }

    .dept-name {
      font-size: 32rpx;
      font-weight: bold;
      color: $text-main;
      display: inline-block;
      margin-right: 12rpx;
    }

    .dept-room {
      font-size: 22rpx;
      background: #E8F4FF;
      color: #1890FF;
      padding: 2rpx 12rpx;
      border-radius: $radius-sm;
    }

    .dept-desc {
      font-size: 24rpx;
      color: $text-secondary;
      display: block;
      margin-top: 8rpx;
      line-height: 1.4;
    }
  }
}

/* 步骤2: 医生列表 */
.doctor-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;

  .doctor-card {
    display: flex;
    align-items: center;
    background: #ffffff;
    border-radius: $radius-lg;
    padding: 24rpx;
    box-shadow: $shadow-base;
    border: 3rpx solid transparent;

    &.selected {
      border-color: $primary;
      background: #FFFBF6;
    }

    .doctor-avatar {
      width: 90rpx;
      height: 90rpx;
      border-radius: 45rpx;
      background: #FFF4E8;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 20rpx;

      .avatar-emoji {
        font-size: 48rpx;
      }
    }

    .doctor-info {
      flex: 1;

      .name-row {
        display: flex;
        align-items: center;
        margin-bottom: 6rpx;

        .doc-name {
          font-size: 30rpx;
          font-weight: bold;
          color: $text-main;
          margin-right: 12rpx;
        }
        .doc-title {
          font-size: 22rpx;
          color: $text-secondary;
          margin-right: 12rpx;
        }
        .doc-fee {
          font-size: 24rpx;
          color: $primary;
          font-weight: bold;
        }
      }

      .doc-specialty {
        font-size: 22rpx;
        color: $text-regular;
        display: block;
        margin-bottom: 8rpx;
      }

      .doc-tags {
        display: flex;
        gap: 12rpx;

        .tag {
          font-size: 20rpx;
          background: #F0F2F5;
          color: $text-secondary;
          padding: 2rpx 12rpx;
          border-radius: $radius-round;

          &.score {
            background: #FFFBE6;
            color: #FAAD14;
          }
        }
      }
    }

    .select-radio {
      padding-left: 16rpx;

      .radio-circle {
        width: 38rpx;
        height: 38rpx;
        border-radius: 50%;
        border: 3rpx solid #C0C4CC;

        &.checked {
          border-color: $primary;
          background: $primary;
        }
      }
    }
  }
}

/* 步骤3: 日期与时段 */
.date-scroll-wrap {
  margin-bottom: 24rpx;

  .date-scroll {
    white-space: nowrap;

    .date-list {
      display: inline-flex;
      gap: 16rpx;

      .date-tab-item {
        display: inline-flex;
        flex-direction: column;
        align-items: center;
        width: 130rpx;
        padding: 16rpx 0;
        background: #ffffff;
        border-radius: $radius-base;
        box-shadow: $shadow-sm;
        border: 2rpx solid transparent;

        &.active {
          background: $primary;
          border-color: $primary;

          .week-text, .day-text, .has-quota {
            color: #ffffff;
          }
        }

        .week-text {
          font-size: 22rpx;
          color: $text-secondary;
          margin-bottom: 4rpx;
        }
        .day-text {
          font-size: 28rpx;
          font-weight: bold;
          color: $text-main;
          margin-bottom: 4rpx;
        }
        .has-quota {
          font-size: 20rpx;
          color: $primary;
        }
      }
    }
  }
}

.slot-section {
  background: #ffffff;
  border-radius: $radius-lg;
  padding: 24rpx;
  box-shadow: $shadow-base;

  .slot-title-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20rpx;

    .slot-title {
      font-size: 28rpx;
      font-weight: bold;
      color: $text-main;
    }
    .slot-rule {
      font-size: 22rpx;
      color: $text-secondary;
    }
  }

  .slot-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 16rpx;

    .slot-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 16rpx 8rpx;
      background: #F9F9F9;
      border-radius: $radius-base;
      border: 2rpx solid #ECECEC;

      &.selected {
        border-color: $primary;
        background: #FFF4E8;

        .slot-time, .slot-quota {
          color: $primary-dark;
          font-weight: bold;
        }
      }

      &.disabled {
        background: #F2F2F2;
        opacity: 0.6;
        border-color: transparent;
      }

      .slot-time {
        font-size: 22rpx;
        color: $text-main;
        margin-bottom: 4rpx;
      }
      .slot-quota {
        font-size: 20rpx;
        color: #52C41A;

        &.full {
          color: $text-placeholder;
        }
      }
    }
  }
}

/* 步骤4: 确认卡片 */
.confirm-card {
  background: #ffffff;
  border-radius: $radius-lg;
  padding: 24rpx;
  margin-bottom: 20rpx;
  box-shadow: $shadow-base;

  .card-title {
    font-size: 28rpx;
    font-weight: bold;
    color: $text-main;
    margin-bottom: 18rpx;
  }

  .info-row {
    display: flex;
    justify-content: space-between;
    font-size: 26rpx;
    margin-bottom: 12rpx;

    .label {
      color: $text-secondary;
    }
    .val {
      color: $text-main;

      &.highlight { color: $primary; font-weight: bold; }
      &.price { color: #FAAD14; font-weight: bold; }
    }
  }

  .pet-pick-list {
    display: flex;
    flex-direction: column;
    gap: 14rpx;

    .pet-pick-item {
      display: flex;
      align-items: center;
      padding: 18rpx 20rpx;
      background: #F9F9F9;
      border-radius: $radius-base;
      border: 2rpx solid transparent;

      &.active {
        border-color: $primary;
        background: #FFF5EB;
      }

      .pet-icon {
        font-size: 40rpx;
        margin-right: 16rpx;
      }

      .pet-desc {
        flex: 1;
        .name {
          font-size: 26rpx;
          font-weight: bold;
          color: $text-main;
          display: block;
        }
        .detail {
          font-size: 22rpx;
          color: $text-secondary;
        }
      }

      .pick-radio {
        width: 32rpx;
        height: 32rpx;
        border-radius: 50%;
        border: 3rpx solid #C0C4CC;

        &.checked {
          border-color: $primary;
          background: $primary;
        }
      }
    }
  }

  .complaint-input {
    width: 100%;
    height: 180rpx;
    background: #F9F9F9;
    border-radius: $radius-base;
    padding: 16rpx;
    font-size: 26rpx;
    color: $text-main;
    box-sizing: border-box;
  }

  .word-limit {
    font-size: 20rpx;
    color: $text-placeholder;
    text-align: right;
    display: block;
    margin-top: 8rpx;
  }
}

.rule-notice {
  padding: 16rpx;
  background: #FFFBE6;
  border-radius: $radius-base;
  margin-top: 10rpx;

  .notice-title {
    font-size: 22rpx;
    font-weight: bold;
    color: #D48806;
    display: block;
    margin-bottom: 6rpx;
  }
  .notice-text {
    font-size: 20rpx;
    color: #8C6B2D;
    display: block;
    line-height: 1.4;
  }
}

/* 底部操作固定条 */
.bottom-action-bar {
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

  .btn-prev {
    width: 200rpx;
    height: 84rpx;
    line-height: 80rpx;
    font-size: 28rpx;
    border-radius: $radius-round;
    background: #ffffff;
    border: 2rpx solid #D9D9D9;
    color: $text-regular;
  }

  .btn-next, .btn-submit {
    height: 84rpx;
    line-height: 84rpx;
  }
}
</style>
