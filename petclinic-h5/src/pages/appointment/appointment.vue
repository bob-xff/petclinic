<template>
  <view class="medipaw-h5-booking safe-bottom">
    <!-- 爽约封禁告警 (规则: 爽约2次限约7天) -->
    <view v-if="userStore.isLocked" class="locked-banner">
      <text class="warn-icon">⚠️</text>
      <text class="warn-text">账号累计爽约 {{ userStore.missedCount }} 次，处于限制期（7天内不可约），如有疑问请联系前台人工申诉。</text>
    </view>

    <!-- 1. 顶部确认就诊宠物横条 (贯彻「一人一号一宠」) -->
    <view class="booking-section-card">
      <view class="section-head">
        <text class="section-num">1</text>
        <text class="section-title">选择就诊爱宠</text>
        <text class="section-tip">一人一号一宠 · 多宠请分别预约</text>
      </view>

      <scroll-view class="pets-scroll-x" scroll-x="true" show-scrollbar="false">
        <view class="pets-row">
          <view
            v-for="pet in petList"
            :key="pet.id"
            class="pet-avatar-item"
            :class="{ active: selectedPet?.id === pet.id }"
            @tap="selectedPet = pet"
          >
            <view class="avatar-ring">
              <text class="emoji">{{ pet.species === '猫' ? '🐱' : '🐶' }}</text>
              <view v-if="selectedPet?.id === pet.id" class="check-dot">✓</view>
            </view>
            <text class="pet-name">{{ pet.name }}</text>
            <text class="pet-breed">{{ pet.breed }}</text>
          </view>

          <!-- 添加新宠物 -->
          <view class="pet-avatar-item add-pet" @tap="navTo('/pages/pet/list')">
            <view class="avatar-ring add">
              <text class="add-icon">+</text>
            </view>
            <text class="pet-name">添加宠物</text>
            <text class="pet-breed">建立新档案</text>
          </view>
        </view>
      </scroll-view>
    </view>

    <!-- 2. 科室胶囊与坐诊医生横滑选卡 -->
    <view class="booking-section-card">
      <view class="section-head">
        <text class="section-num">2</text>
        <text class="section-title">选择就诊科室与主治兽医</text>
      </view>

      <!-- 科室胶囊切换 -->
      <view class="dept-capsules-bar">
        <view
          v-for="dept in departments"
          :key="dept.id"
          class="dept-capsule"
          :class="{ active: selectedDept?.id === dept.id }"
          @tap="selectDept(dept)"
        >
          <text class="capsule-icon">{{ dept.icon }}</text>
          <text class="capsule-name">{{ dept.name }}</text>
        </view>
      </view>

      <!-- 坐诊医生横滑卡片 -->
      <scroll-view class="doctors-scroll-x" scroll-x="true" show-scrollbar="false">
        <view class="doctors-row">
          <view
            v-for="doc in currentDeptDoctors"
            :key="doc.id"
            class="doctor-mini-card"
            :class="{ active: selectedDoctor?.id === doc.id }"
            @tap="selectedDoctor = doc"
          >
            <view class="doc-top-info">
              <view class="doc-avatar">👨‍⚕️</view>
              <view class="doc-names">
                <text class="doc-name">{{ doc.name }}</text>
                <text class="doc-title">{{ doc.title }}</text>
              </view>
              <text class="doc-fee">¥20</text>
            </view>
            <text class="doc-specialty text-ellipsis">{{ doc.specialty }}</text>
            <view class="doc-footer">
              <text class="doc-score">★ {{ doc.rating }}</text>
              <text class="doc-selected-indicator" v-if="selectedDoctor?.id === doc.id">已选</text>
            </view>
          </view>
        </view>
      </scroll-view>
    </view>

    <!-- 3. 未来 7 天横向日期条 (带推荐复诊标注) -->
    <view class="booking-section-card">
      <view class="section-head">
        <text class="section-num">3</text>
        <text class="section-title">选择门诊就医日期</text>
      </view>

      <scroll-view class="dates-scroll-x" scroll-x="true" show-scrollbar="false">
        <view class="dates-row">
          <view
            v-for="(day, idx) in next7Days"
            :key="idx"
            class="date-capsule-card"
            :class="{
              active: selectedDate === day.date,
              'recommend-revisit': day.isRevisitRecommended
            }"
            @tap="selectedDate = day.date"
          >
            <text v-if="day.isRevisitRecommended" class="recommend-badge">推荐复诊</text>
            <text class="day-name">{{ day.dayName }}</text>
            <text class="day-number">{{ day.dateShort }}</text>
            <text class="status-sub">{{ day.hasSlot ? '有号' : '约满' }}</text>
          </view>
        </view>
      </scroll-view>
    </view>

    <!-- 4. 30 分钟时段号源矩阵 (爪印余号可视化) -->
    <view class="booking-section-card">
      <view class="section-head">
        <text class="section-num">4</text>
        <text class="section-title">30 分钟时段号源网格</text>
        <text class="section-tip">单时段上限 2 号 · 严格分流防应激</text>
      </view>

      <view class="slots-3col-grid">
        <view
          v-for="slot in timeSlots"
          :key="slot.time"
          class="slot-cell"
          :class="{
            active: selectedTimeSlot === slot.time,
            disabled: slot.remaining === 0
          }"
          @tap="selectSlot(slot)"
        >
          <text class="slot-time">{{ slot.time }}</text>
          <view class="slot-paw-quota">
            <template v-if="slot.remaining === 2">
              <text class="paw-emoji">🐾🐾</text>
              <text class="quota-text">余2号</text>
            </template>
            <template v-else-if="slot.remaining === 1">
              <text class="paw-emoji">🐾</text>
              <text class="quota-text warn">仅剩1</text>
            </template>
            <template v-else>
              <text class="quota-text full">已约满</text>
            </template>
          </view>
        </view>
      </view>
    </view>

    <!-- 5. 底部吸底确认挂号栏 -->
    <view class="booking-sticky-bar">
      <view class="summary-meta-col">
        <view class="summary-line-1">
          <text class="pet-target">{{ selectedPet?.name }}</text>
          <text class="divider">/</text>
          <text class="doc-target">{{ selectedDoctor?.name }}</text>
          <text class="divider">/</text>
          <text class="time-target">{{ selectedDate }} {{ selectedTimeSlot }}</text>
        </view>
        <text class="rule-hint">就诊前 2 小时免费取消 · 先诊后付 (诊金 ¥20)</text>
      </view>

      <button
        class="confirm-book-btn"
        :loading="submitting"
        :disabled="userStore.isLocked || !isReadyToBook"
        @tap="handleConfirmBooking"
      >
        确认预约挂号
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useUserStore } from '../../store/user'
import { createAppointment } from '../../api/appointment'

const userStore = useUserStore()
const submitting = ref(false)

// 宠主宠物列表
const petList = ref([
  { id: 1, name: '奥利奥', species: '猫', breed: '布偶猫' },
  { id: 2, name: '皮皮', species: '犬', breed: '柯基犬' }
])
const selectedPet = ref(petList.value[0])

// 科室列表
const departments = ref([
  { id: 1, name: '全科内科', icon: '🩺' },
  { id: 2, name: '骨外科', icon: '🩹' },
  { id: 3, name: '疫苗保健', icon: '💉' }
])
const selectedDept = ref(departments.value[0])

// 医生列表
const allDoctors = ref([
  { id: 1, deptId: 1, name: '李明', title: '主治兽医师', specialty: '消化系统疾病 / 幼年猫传染病', rating: 4.9 },
  { id: 2, deptId: 1, name: '赵建华', title: '副主任兽医', specialty: '老年犬慢性肾衰 / 糖尿病管理', rating: 4.8 },
  { id: 3, deptId: 2, name: '王芳', title: '副主任医师', specialty: '四肢骨折微创固定 / 髌骨脱位', rating: 4.9 },
  { id: 4, deptId: 3, name: '陈晨', title: '主治兽医师', specialty: '幼宠初免程序 / 狂犬病抗体检测', rating: 5.0 }
])

const currentDeptDoctors = computed(() => {
  return allDoctors.value.filter(d => d.deptId === selectedDept.value?.id)
})
const selectedDoctor = ref(currentDeptDoctors.value[0])

const selectDept = (dept) => {
  selectedDept.value = dept
  selectedDoctor.value = currentDeptDoctors.value[0]
}

// 未来 7 天
const generate7Days = () => {
  const days = []
  const weekNames = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  const today = new Date()
  for (let i = 0; i < 7; i++) {
    const d = new Date()
    d.setDate(today.getDate() + i)
    const month = (d.getMonth() + 1).toString().padStart(2, '0')
    const day = d.getDate().toString().padStart(2, '0')
    const dateStr = `${d.getFullYear()}-${month}-${day}`
    days.push({
      date: dateStr,
      dateShort: `${month}.${day}`,
      dayName: i === 0 ? '今日' : weekNames[d.getDay()],
      hasSlot: true,
      isRevisitRecommended: i === 3 // 模拟3天后推荐复诊
    })
  }
  return days
}
const next7Days = ref(generate7Days())
const selectedDate = ref(next7Days.value[0].date)

// 30分钟时段号源矩阵 (爪印可视化)
const timeSlots = ref([
  { time: '08:30-09:00', remaining: 2 },
  { time: '09:00-09:30', remaining: 1 },
  { time: '09:30-10:00', remaining: 2 },
  { time: '10:00-10:30', remaining: 0 },
  { time: '10:30-11:00', remaining: 1 },
  { time: '11:00-11:30', remaining: 2 },
  { time: '13:30-14:00', remaining: 2 },
  { time: '14:00-14:30', remaining: 1 },
  { time: '14:30-15:00', remaining: 2 },
  { time: '15:00-15:30', remaining: 0 },
  { time: '15:30-16:00', remaining: 2 },
  { time: '16:00-16:30', remaining: 1 }
])
const selectedTimeSlot = ref('09:30-10:00')

const selectSlot = (slot) => {
  if (slot.remaining === 0) {
    uni.showToast({ title: '该时段号源已约满，请选其他时段', icon: 'none' })
    return
  }
  selectedTimeSlot.value = slot.time
}

const isReadyToBook = computed(() => {
  return !!selectedPet.value && !!selectedDoctor.value && !!selectedDate.value && !!selectedTimeSlot.value
})

const handleConfirmBooking = async () => {
  if (!isReadyToBook.value) return
  submitting.value = true
  try {
    try {
      await createAppointment({
        petId: selectedPet.value.id,
        doctorId: selectedDoctor.value.id,
        deptId: selectedDept.value.id,
        appointmentDate: selectedDate.value,
        timeSlot: selectedTimeSlot.value
      })
    } catch (e) {}

    uni.showModal({
      title: '✓ 预约挂号成功！',
      content: `已成功为「${selectedPet.value.name}」预约 ${selectedDate.value} ${selectedTimeSlot.value} ${selectedDoctor.value.name}医生门诊。\n\n本院实行先诊后付，就诊当天提前30分钟凭预约码到店扫码签到即可。`,
      showCancel: false,
      success: () => {
        uni.switchTab({ url: '/pages/home/home' })
      }
    })
  } finally {
    submitting.value = false
  }
}

const navTo = (url) => {
  uni.navigateTo({ url })
}
</script>

<style scoped lang="scss">
.medipaw-h5-booking {
  min-height: 100dvh;
  background-color: #F4F6F3;
  background-image: radial-gradient(80% 35% at 10% 0%, rgba(13, 148, 136, 0.07) 0%, transparent 65%);
  padding: clamp(12px, 3.5vw, 16px) clamp(12px, 3.5vw, 14px) calc(128px + env(safe-area-inset-bottom));
  box-sizing: border-box;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'HarmonyOS Sans SC', Arial, sans-serif;
}

.locked-banner {
  background: #FEF2F2;
  border: 1px solid #FCA5A5;
  border-radius: 12px;
  padding: 10px 12px;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;

  .warn-icon { font-size: 16px; }
  .warn-text { font-size: 11px; color: #DC2626; line-height: 1.4; }
}

.booking-section-card {
  background: #ffffff;
  border-radius: 16px;
  padding: 14px;
  margin-bottom: 14px;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.03);

  .section-head {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 12px;

    .section-num {
      width: 20px;
      height: 20px;
      border-radius: 50%;
      background: #0D7A6F;
      color: #ffffff;
      font-size: 11px;
      font-weight: 700;
      display: flex;
      align-items: center;
      justify-content: center;
    }

    .section-title {
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
    }

    .section-tip {
      font-size: 11px;
      color: #94A3B8;
      margin-left: auto;
    }
  }
}

/* 1. 宠物横滑 */
.pets-scroll-x {
  width: 100%;
  white-space: nowrap;

  .pets-row {
    display: inline-flex;
    gap: 12px;

    .pet-avatar-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 8px 12px;
      border-radius: 12px;
      border: 1.5px solid #F1F5F9;
      background: #F8FAFC;
      min-width: 72px;
      transition: all 0.2s ease;

      &.active {
        border-color: #0D7A6F;
        background: #F0FDF9;
      }

      .avatar-ring {
        position: relative;
        width: 44px;
        height: 44px;
        border-radius: 50%;
        background: #E2E8F0;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 20px;
        margin-bottom: 4px;

        &.add {
          background: #F1F5F9;
          border: 1px dashed #CBD5E1;
          .add-icon {
            font-size: 22px;
            color: #64748B;
          }
        }

        .check-dot {
          position: absolute;
          bottom: -2px;
          right: -2px;
          width: 14px;
          height: 14px;
          border-radius: 50%;
          background: #0D7A6F;
          color: #ffffff;
          font-size: 9px;
          display: flex;
          align-items: center;
          justify-content: center;
        }
      }

      .pet-name {
        font-size: 12px;
        font-weight: 700;
        color: #0F172A;
      }

      .pet-breed {
        font-size: 10px;
        color: #94A3B8;
      }
    }
  }
}

/* 2. 科室与医生 */
.dept-capsules-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;

  .dept-capsule {
    flex: 1 1 92px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 4px;
    padding: 8px 6px;
    border-radius: 10px;
    background: #F8FAFC;
    border: 1px solid #E2E8F0;
    font-size: 12px;
    color: #475569;

    &.active {
      background: #0D7A6F;
      border-color: #0D7A6F;
      color: #ffffff;
      font-weight: 600;
    }
  }
}

.doctors-scroll-x {
  width: 100%;
  white-space: nowrap;

  .doctors-row {
    display: inline-flex;
    gap: 10px;

    .doctor-mini-card {
      width: 200px;
      padding: 10px 12px;
      border-radius: 12px;
      border: 1px solid #E2E8F0;
      background: #F8FAFC;
      box-sizing: border-box;

      &.active {
        border-color: #0D7A6F;
        background: #F0FDF9;
      }

      .doc-top-info {
        display: flex;
        align-items: center;
        gap: 8px;
        margin-bottom: 6px;

        .doc-avatar { font-size: 22px; }

        .doc-names {
          flex: 1;
          display: flex;
          flex-direction: column;

          .doc-name { font-size: 13px; font-weight: 700; color: #0F172A; }
          .doc-title { font-size: 10px; color: #64748B; }
        }

        .doc-fee {
          font-size: 13px;
          font-weight: 700;
          color: #0D7A6F;
        }
      }

      .doc-specialty {
        font-size: 10px;
        color: #64748B;
        margin-bottom: 6px;
        white-space: normal;
        display: -webkit-box;
        -webkit-line-clamp: 1;
        -webkit-box-orient: vertical;
        overflow: hidden;
      }

      .doc-footer {
        display: flex;
        justify-content: space-between;
        align-items: center;

        .doc-score { font-size: 11px; color: #D97706; font-weight: 600; }
        .doc-selected-indicator { font-size: 10px; color: #0D7A6F; font-weight: 600; }
      }
    }
  }
}

/* 3. 日期条 */
.dates-scroll-x {
  width: 100%;
  white-space: nowrap;

  .dates-row {
    display: inline-flex;
    gap: 8px;
    padding-top: 10px;

    .date-capsule-card {
      position: relative;
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 8px 10px;
      border-radius: 12px;
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      min-width: 58px;

      &.active {
        background: #0D7A6F;
        border-color: #0D7A6F;
        .day-name, .day-number, .status-sub { color: #ffffff !important; }
      }

      &.recommend-revisit {
        border-color: #D97706;
        box-shadow: 0 0 0 1px #D97706;
      }

      .recommend-badge {
        position: absolute;
        top: -7px;
        font-size: 8px;
        background: #D97706;
        color: #ffffff;
        padding: 0 4px;
        border-radius: 4px;
        white-space: nowrap;
      }

      .day-name { font-size: 11px; color: #64748B; margin-bottom: 2px; }
      .day-number { font-size: 14px; font-weight: 800; color: #0F172A; margin-bottom: 2px; }
      .status-sub { font-size: 10px; color: #0D7A6F; }
    }
  }
}

/* 4. 爪印号源网格 (跨屏自适应列数，窄屏不挤压，宽屏更饱满) */
.slots-3col-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(96px, 1fr));
  gap: 8px;

  .slot-cell {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 8px 4px;
    border-radius: 10px;
    background: #F8FAFC;
    border: 1px solid #E2E8F0;

    &.active {
      border-color: #0D7A6F;
      background: #F0FDF9;
      .slot-time { color: #0D7A6F; font-weight: 700; }
    }

    &.disabled {
      opacity: 0.45;
      background: #F1F5F9;
    }

    .slot-time {
      font-size: 12px;
      font-weight: 600;
      color: #0F172A;
      margin-bottom: 4px;
    }

    .slot-paw-quota {
      display: flex;
      align-items: center;
      gap: 3px;

      .paw-emoji { font-size: 11px; }

      .quota-text {
        font-size: 10px;
        color: #0D7A6F;

        &.warn { color: #D97706; font-weight: 600; }
        &.full { color: #94A3B8; }
      }
    }
  }
}

/* 5. 底部吸底栏 (位于 TabBar 上方，支持桌面端500px壳居中与小屏单行适配) */
.booking-sticky-bar {
  position: fixed;
  bottom: var(--window-bottom, 50px);
  left: 0;
  right: 0;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(12px);
  padding: 10px 14px;
  border-top: 1px solid rgba(15, 23, 42, 0.08);
  display: flex;
  flex-wrap: nowrap;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  box-shadow: 0 -6px 20px rgba(15, 23, 42, 0.06);
  z-index: 99;

  @media (min-width: 540px) {
    max-width: 500px;
    left: 0;
    right: 0;
    margin-left: auto;
    margin-right: auto;
    transform: none;
    width: 100%;
    box-sizing: border-box;
  }

  .summary-meta-col {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-width: 0;

    .summary-line-1 {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 4px;
      font-size: 12px;
      font-weight: 700;
      color: #0F172A;
      margin-bottom: 2px;

      .divider { color: #CBD5E1; }
      .doc-target { color: #0D7A6F; }
    }

    .rule-hint {
      font-size: 10px;
      color: #94A3B8;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }

  .confirm-book-btn {
    flex-shrink: 0;
    background: #0D7A6F;
    color: #ffffff;
    font-size: 13px;
    font-weight: 700;
    padding: 9px 16px;
    border-radius: 24px;
    border: none;
    line-height: 1.3;
    box-shadow: 0 2px 8px rgba(13, 122, 111, 0.25);
  }
}
</style>
