<template>
  <view class="home-page safe-bottom">
    <!-- 顶部主理区与搜索栏 -->
    <view class="top-header">
      <view class="header-main">
        <view class="greeting-box">
          <text class="greeting-text">
            {{ userStore.userInfo ? ('你好，' + (userStore.userInfo.realName || '铲屎官')) : '欢迎来到小萌兽宠物医院' }}
          </text>
          <text class="sub-greeting">专业守护 · 让爱宠健康无忧</text>
        </view>
        <view class="msg-bell" @tap="navTo('/pages/message/message', true)">
          <text class="bell-icon">🔔</text>
          <view v-if="unreadCount > 0" class="badge-dot">{{ unreadCount }}</view>
        </view>
      </view>

      <!-- 搜索框 -->
      <view class="search-bar" @tap="handleSearchTap">
        <text class="search-icon">🔍</text>
        <text class="search-placeholder">搜索科室 / 医生 / 疫苗项目 / 常见病状</text>
      </view>
    </view>

    <!-- 主体内容区域 -->
    <view class="content-body">
      <!-- 1. 我的宠物 横向滚动卡片区 -->
      <view class="section-container">
        <view class="section-title-bar">
          <text class="title">我的宠物档案</text>
          <text class="more-link" @tap="navTo('/pages/pet/list')">全部宠物 ({{ pets.length }}) ›</text>
        </view>

        <scroll-view class="pet-scroll-x" scroll-x="true" show-scrollbar="false">
          <view class="pet-scroll-content">
            <view
              v-for="p in pets"
              :key="p.id"
              class="pet-chip-card"
              :class="{ active: currentPet?.id === p.id }"
              @tap="selectPet(p)"
            >
              <view class="chip-avatar">
                <text class="emoji">{{ p.species === 'cat' ? '🐱' : '🐶' }}</text>
              </view>
              <view class="chip-info">
                <view class="chip-name-row">
                  <text class="name">{{ p.name }}</text>
                  <text class="gender" :class="p.gender === '公' ? 'male' : 'female'">{{ p.gender === '公' ? '♂' : '♀' }}</text>
                </view>
                <text class="breed">{{ p.breed }}</text>
                <text class="weight">{{ p.weight }} kg</text>
              </view>
              <view v-if="currentPet?.id === p.id" class="check-mark">✓</view>
            </view>

            <!-- 添加新宠物卡片 -->
            <view class="pet-chip-card add-card" @tap="navTo('/pages/pet/list')">
              <view class="add-icon">+</view>
              <text class="add-text">添加宠物</text>
            </view>
          </view>
        </scroll-view>
      </view>

      <!-- 2. 快捷操作 4 宫格 -->
      <view class="section-container">
        <view class="grid-card">
          <view class="grid-item" @tap="navTo('/pages/appointment/appointment', true)">
            <view class="grid-icon-wrap icon-appointment">
              <text class="grid-icon">📅</text>
            </view>
            <text class="grid-label">预约挂号</text>
            <text class="grid-desc">精准分时段</text>
          </view>

          <view class="grid-item" @tap="navTo('/pages/queue/progress')">
            <view class="grid-icon-wrap icon-queue">
              <text class="grid-icon">📢</text>
            </view>
            <text class="grid-label">候诊叫号</text>
            <text class="grid-desc">实时看进度</text>
          </view>

          <view class="grid-item" @tap="navTo('/pages/vaccine/list')">
            <view class="grid-icon-wrap icon-vaccine">
              <text class="grid-icon">💉</text>
            </view>
            <text class="grid-label">电子疫苗本</text>
            <text class="grid-desc">到期智能提醒</text>
          </view>

          <view class="grid-item" @tap="navTo('/pages/bill/pay')">
            <view class="grid-icon-wrap icon-bill">
              <text class="grid-icon">💳</text>
            </view>
            <text class="grid-label">门诊缴费</text>
            <text class="grid-desc">先诊后付</text>
          </view>
        </view>
      </view>

      <!-- 3. 今日就诊与健康提醒列表 -->
      <view class="section-container">
        <view class="section-title-bar">
          <text class="title">今日提醒与待办</text>
          <text class="tag-today">TODAY</text>
        </view>

        <!-- 今日预约提醒卡片 -->
        <view v-if="todayAppointment" class="reminder-card appointment-alert" @tap="navTo('/pages/appointment/detail?id=' + todayAppointment.id)">
          <view class="remind-icon-box">🩺</view>
          <view class="remind-content">
            <view class="remind-title-row">
              <text class="remind-title">今日门诊预约</text>
              <text class="status-badge orange">待签到</text>
            </view>
            <text class="remind-detail">
              {{ todayAppointment.petName }} · {{ todayAppointment.deptName }} ({{ todayAppointment.doctorName }})
            </text>
            <text class="remind-time">就诊时段：{{ todayAppointment.timeSlot }}</text>
          </view>
          <button class="remind-action-btn" @tap.stop="navTo('/pages/queue/progress')">
            去签到
          </button>
        </view>

        <!-- 疫苗到期提醒卡片 -->
        <view v-if="vaccineReminder" class="reminder-card vaccine-alert" @tap="navTo('/pages/vaccine/list')">
          <view class="remind-icon-box green">💉</view>
          <view class="remind-content">
            <view class="remind-title-row">
              <text class="remind-title">疫苗接种预警</text>
              <text class="status-badge green">7天内到期</text>
            </view>
            <text class="remind-detail">
              {{ vaccineReminder.petName }} 的「{{ vaccineReminder.vaccineName }}」将于 {{ vaccineReminder.dueDate }} 到期
            </text>
            <text class="remind-time">请合理安排时间前来接种强化针</text>
          </view>
          <button class="remind-action-btn green-btn" @tap.stop="navTo('/pages/appointment/appointment', true)">
            去预约
          </button>
        </view>

        <!-- 待缴费提醒 -->
        <view v-if="unpaidBill" class="reminder-card bill-alert" @tap="navTo('/pages/bill/pay')">
          <view class="remind-icon-box yellow">💰</view>
          <view class="remind-content">
            <view class="remind-title-row">
              <text class="remind-title">待结算费用单</text>
              <text class="status-badge yellow">待缴费</text>
            </view>
            <text class="remind-detail">
              {{ unpaidBill.petName }} 门诊开立处方及检查项，共计 ¥{{ unpaidBill.amount }}
            </text>
            <text class="remind-time">缴费后即可前往药房取药或执行检查</text>
          </view>
          <button class="remind-action-btn yellow-btn" @tap.stop="navTo('/pages/bill/pay')">
            去缴费
          </button>
        </view>
      </view>

      <!-- 4. 门诊服务须知与爱宠科普条 -->
      <view class="section-container">
        <view class="tips-card">
          <view class="tips-header">
            <text class="tips-badge">门诊须知</text>
            <text class="tips-title">小萌兽就医规则速查</text>
          </view>
          <view class="tips-body">
            <view class="tip-line">
              <text class="dot">•</text>
              <text class="text">就诊模式：严格遵循“先诊后付”，接诊后凭账单执行检查与发药</text>
            </view>
            <view class="tip-line">
              <text class="dot">•</text>
              <text class="text">取消政策：预约前2小时可无责自主取消，30天内爽约2次限制预约7天</text>
            </view>
            <view class="tip-line">
              <text class="dot">•</text>
              <text class="text">签到时间：预约时段前30分钟开放签到，迟到15分钟内保留原号</text>
            </view>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import * as notificationApi from '../../api/notification'

const userStore = useUserStore()

const pets = computed(() => userStore.petList)
const currentPet = computed(() => userStore.currentPet)
const unreadCount = ref(2)

// 演示提醒数据
const todayAppointment = ref({
  id: 201,
  petName: '奥利奥 (Oreo)',
  deptName: '1号内科诊室',
  doctorName: '李主任',
  timeSlot: '09:30~10:00',
  status: 0
})

const vaccineReminder = ref({
  petName: '奥利奥',
  vaccineName: '猫三联核心疫苗(第二针)',
  dueDate: '2026-11-24'
})

const unpaidBill = ref({
  petName: '旺财',
  amount: '185.00'
})

onMounted(async () => {
  await loadData()
})

onPullDownRefresh(async () => {
  await loadData()
  uni.stopPullDownRefresh()
})

async function loadData() {
  if (userStore.token) {
    await userStore.fetchPets()
    try {
      const res = await notificationApi.getUnreadCount()
      if (res && res.count !== undefined) {
        unreadCount.value = res.count
      }
    } catch (e) {
      // 演示保底
    }
  }
}

function selectPet(pet) {
  userStore.setCurrentPet(pet)
  uni.showToast({
    title: `已切换当前宠物: ${pet.name}`,
    icon: 'none'
  })
}

function navTo(url, isTab = false) {
  if (isTab) {
    uni.switchTab({ url })
  } else {
    uni.navigateTo({ url })
  }
}

function handleSearchTap() {
  uni.showToast({
    title: '支持输入内科/外科/医生名快捷搜索',
    icon: 'none'
  })
}
</script>

<style lang="scss" scoped>
.home-page {
  min-height: 100vh;
  background-color: $bg-page;
}

.top-header {
  background: $primary-gradient;
  padding: 40rpx 32rpx 36rpx;
  border-bottom-left-radius: 40rpx;
  border-bottom-right-radius: 40rpx;

  .header-main {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 28rpx;

    .greeting-box {
      .greeting-text {
        font-size: 38rpx;
        font-weight: bold;
        color: #ffffff;
        display: block;
        margin-bottom: 6rpx;
      }
      .sub-greeting {
        font-size: 22rpx;
        color: rgba(255, 255, 255, 0.85);
      }
    }

    .msg-bell {
      width: 76rpx;
      height: 76rpx;
      background: rgba(255, 255, 255, 0.25);
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      position: relative;

      .bell-icon {
        font-size: 38rpx;
      }

      .badge-dot {
        position: absolute;
        top: 2rpx;
        right: 2rpx;
        background: $danger;
        color: #ffffff;
        font-size: 20rpx;
        min-width: 32rpx;
        height: 32rpx;
        line-height: 32rpx;
        text-align: center;
        border-radius: 16rpx;
        font-weight: bold;
        padding: 0 6rpx;
      }
    }
  }

  .search-bar {
    display: flex;
    align-items: center;
    background: #ffffff;
    height: 80rpx;
    border-radius: $radius-round;
    padding: 0 28rpx;
    box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.08);

    .search-icon {
      font-size: 32rpx;
      margin-right: 16rpx;
    }

    .search-placeholder {
      font-size: 26rpx;
      color: $text-placeholder;
    }
  }
}

.content-body {
  padding: 24rpx;

  .section-container {
    margin-bottom: 28rpx;

    .section-title-bar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 16rpx;
      padding: 0 4rpx;

      .title {
        font-size: 32rpx;
        font-weight: bold;
        color: $text-main;
      }

      .more-link {
        font-size: 24rpx;
        color: $text-secondary;
      }

      .tag-today {
        font-size: 20rpx;
        font-weight: 800;
        color: $primary;
        background: $primary-light;
        padding: 2rpx 12rpx;
        border-radius: $radius-sm;
      }
    }
  }
}

/* 宠物横向滚动 */
.pet-scroll-x {
  white-space: nowrap;
  width: 100%;

  .pet-scroll-content {
    display: inline-flex;
    gap: 20rpx;
    padding: 6rpx 4rpx;

    .pet-chip-card {
      display: inline-flex;
      align-items: center;
      width: 380rpx;
      background: #ffffff;
      border-radius: $radius-base;
      padding: 20rpx;
      box-shadow: $shadow-base;
      position: relative;
      border: 3rpx solid transparent;
      box-sizing: border-box;

      &.active {
        border-color: $primary;
        background: #FFFBF6;
      }

      .chip-avatar {
        width: 80rpx;
        height: 80rpx;
        border-radius: 40rpx;
        background: #FFF2E6;
        display: flex;
        align-items: center;
        justify-content: center;
        margin-right: 18rpx;

        .emoji {
          font-size: 42rpx;
        }
      }

      .chip-info {
        flex: 1;
        overflow: hidden;

        .chip-name-row {
          display: flex;
          align-items: center;
          margin-bottom: 6rpx;

          .name {
            font-size: 28rpx;
            font-weight: bold;
            color: $text-main;
            margin-right: 8rpx;
          }

          .gender {
            font-size: 22rpx;
            font-weight: bold;
            &.male { color: #1890FF; }
            &.female { color: #FF69B4; }
          }
        }

        .breed {
          font-size: 22rpx;
          color: $text-secondary;
          display: block;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .weight {
          font-size: 22rpx;
          color: $primary;
          font-weight: 500;
        }
      }

      .check-mark {
        position: absolute;
        top: 12rpx;
        right: 12rpx;
        width: 32rpx;
        height: 32rpx;
        background: $primary;
        color: #ffffff;
        border-radius: 50%;
        font-size: 20rpx;
        display: flex;
        align-items: center;
        justify-content: center;
        font-weight: bold;
      }

      &.add-card {
        width: 220rpx;
        flex-direction: column;
        justify-content: center;
        border: 2rpx dashed #D9D9D9;
        background: #FAFAFA;

        .add-icon {
          font-size: 44rpx;
          color: $primary;
          font-weight: bold;
          line-height: 1;
          margin-bottom: 6rpx;
        }
        .add-text {
          font-size: 24rpx;
          color: $text-secondary;
        }
      }
    }
  }
}

/* 4 宫格快捷区 */
.grid-card {
  display: flex;
  background: #ffffff;
  border-radius: $radius-lg;
  padding: 30rpx 16rpx;
  box-shadow: $shadow-base;

  .grid-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;

    &:active {
      opacity: 0.8;
    }

    .grid-icon-wrap {
      width: 96rpx;
      height: 96rpx;
      border-radius: 28rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-bottom: 12rpx;

      &.icon-appointment { background: #FFF4E8; }
      &.icon-queue { background: #E8F4FF; }
      &.icon-vaccine { background: #EDF9E8; }
      &.icon-bill { background: #FFF9E6; }

      .grid-icon {
        font-size: 46rpx;
      }
    }

    .grid-label {
      font-size: 26rpx;
      font-weight: 600;
      color: $text-main;
      margin-bottom: 4rpx;
    }

    .grid-desc {
      font-size: 20rpx;
      color: $text-placeholder;
    }
  }
}

/* 提醒卡片 */
.reminder-card {
  background: #ffffff;
  border-radius: $radius-base;
  padding: 24rpx;
  margin-bottom: 18rpx;
  box-shadow: $shadow-base;
  display: flex;
  align-items: center;

  .remind-icon-box {
    width: 80rpx;
    height: 80rpx;
    border-radius: 20rpx;
    background: $primary-light;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 40rpx;
    margin-right: 20rpx;
    flex-shrink: 0;

    &.green { background: #F6FFED; }
    &.yellow { background: #FFFBE6; }
  }

  .remind-content {
    flex: 1;
    overflow: hidden;

    .remind-title-row {
      display: flex;
      align-items: center;
      margin-bottom: 6rpx;

      .remind-title {
        font-size: 28rpx;
        font-weight: 600;
        color: $text-main;
        margin-right: 12rpx;
      }

      .status-badge {
        font-size: 20rpx;
        padding: 2rpx 12rpx;
        border-radius: $radius-round;
        font-weight: 500;

        &.orange { background: $primary-light; color: $primary; }
        &.green { background: #F6FFED; color: #52C41A; }
        &.yellow { background: #FFFBE6; color: #FAAD14; }
      }
    }

    .remind-detail {
      font-size: 24rpx;
      color: $text-regular;
      display: block;
      margin-bottom: 4rpx;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .remind-time {
      font-size: 22rpx;
      color: $text-secondary;
      display: block;
    }
  }

  .remind-action-btn {
    margin-left: 16rpx;
    height: 60rpx;
    line-height: 60rpx;
    padding: 0 24rpx;
    font-size: 24rpx;
    border-radius: $radius-round;
    background: $primary;
    color: #ffffff;
    border: none;
    flex-shrink: 0;

    &.green-btn { background: #52C41A; }
    &.yellow-btn { background: #FAAD14; }
  }
}

/* 门诊须知卡片 */
.tips-card {
  background: #ffffff;
  border-radius: $radius-base;
  padding: 24rpx;
  box-shadow: $shadow-base;

  .tips-header {
    display: flex;
    align-items: center;
    margin-bottom: 16rpx;

    .tips-badge {
      font-size: 20rpx;
      background: #E8F4FF;
      color: #1890FF;
      padding: 2rpx 10rpx;
      border-radius: $radius-sm;
      margin-right: 12rpx;
      font-weight: bold;
    }

    .tips-title {
      font-size: 26rpx;
      font-weight: 600;
      color: $text-main;
    }
  }

  .tips-body {
    .tip-line {
      display: flex;
      font-size: 22rpx;
      color: $text-secondary;
      line-height: 1.6;
      margin-bottom: 8rpx;

      .dot {
        margin-right: 8rpx;
        color: $primary;
      }
      .text {
        flex: 1;
      }
    }
  }
}
</style>
