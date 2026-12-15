<template>
  <view class="mine-page safe-bottom">
    <!-- 顶部用户卡片 -->
    <view class="user-hero-card">
      <view class="user-profile">
        <view class="user-avatar">
          <text class="avatar-icon">🧑‍🦰</text>
        </view>
        <view class="user-info">
          <view class="name-row">
            <text class="user-name">{{ userStore.userInfo?.realName || userStore.userInfo?.username || '宠主用户' }}</text>
            <text class="role-badge">认证宠主</text>
          </view>
          <text class="user-phone">手机号: {{ maskedPhone }}</text>

          <!-- 信用履约状态 (规则2: 爽约2次限约7天) -->
          <view class="credit-pill" :class="{ warning: userStore.missedCount > 0 }">
            <text class="credit-dot"></text>
            <text class="credit-text">
              {{ userStore.missedCount === 0 ? '信用守约优良 · 爽约 0 次' : `近30天累计爽约 ${userStore.missedCount} 次 (满2次限约)` }}
            </text>
          </view>
        </view>
      </view>

      <!-- 快速业务数据指标 -->
      <view class="stats-row">
        <view class="stat-item" @tap="navTo('/pages/pet/list')">
          <text class="stat-num">{{ userStore.petList.length }}</text>
          <text class="stat-label">我的宠物</text>
        </view>
        <view class="divider"></view>
        <view class="stat-item" @tap="openLatestAppointment">
          <text class="stat-num">{{ stats.activeApptCount }}</text>
          <text class="stat-label">近期预约</text>
        </view>
        <view class="divider"></view>
        <view class="stat-item" @tap="navTo('/pages/vaccine/list')">
          <text class="stat-num">{{ stats.vaccineCount }}</text>
          <text class="stat-label">疫苗档案</text>
        </view>
        <view class="divider"></view>
        <view class="stat-item" @tap="navTo('/pages/bill/pay')">
          <text class="stat-num font-price">{{ stats.unpaidBillCount }}</text>
          <text class="stat-label">待付账单</text>
        </view>
      </view>
    </view>

    <!-- 核心业务功能菜单 -->
    <view class="card menu-card">
      <view class="menu-item" @tap="navTo('/pages/pet/list')">
        <view class="menu-icon-box orange">🐾</view>
        <text class="menu-name">多宠档案管理</text>
        <text class="menu-sub">{{ userStore.petList.length }} 只爱宠</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="navTo('/pages/appointment/appointment', true)">
        <view class="menu-icon-box blue">📅</view>
        <text class="menu-name">快速预约挂号</text>
        <text class="menu-sub">分时段号源</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="navTo('/pages/queue/progress')">
        <view class="menu-icon-box purple">📢</view>
        <text class="menu-name">实时候诊与叫号进度</text>
        <text class="menu-sub">3诊室并行</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="navTo('/pages/vaccine/list')">
        <view class="menu-icon-box green">💉</view>
        <text class="menu-name">电子疫苗本与推算</text>
        <text class="menu-sub">到期智能提醒</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="navTo('/pages/exam/list')">
        <view class="menu-icon-box blue">🧪</view>
        <text class="menu-name">检验检查与化验报告</text>
        <text class="menu-sub">指标与影像</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="openLatestRecord">
        <view class="menu-icon-box yellow">📋</view>
        <text class="menu-name">门诊病历与处方明细</text>
        <text class="menu-sub">只读防篡改</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="navTo('/pages/bill/pay')">
        <view class="menu-icon-box pink">💳</view>
        <text class="menu-name">门诊费用结算单</text>
        <text class="menu-sub font-orange">先诊后付</text>
        <text class="menu-arrow">›</text>
      </view>
    </view>

    <!-- 诊所服务与支持菜单 -->
    <view class="card menu-card">
      <view class="menu-item" @tap="callClinic">
        <view class="menu-icon-box gray">📞</view>
        <text class="menu-name">医院前台 / 24小时急诊电话</text>
        <text class="menu-sub">020-88886666</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="showClinicAddress">
        <view class="menu-icon-box gray">📍</view>
        <text class="menu-name">诊所院区导航地址</text>
        <text class="menu-sub">创新科技园B栋102</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="viewRulesModal">
        <view class="menu-icon-box gray">⚖️</view>
        <text class="menu-name">门诊 10 条业务准则声明</text>
        <text class="menu-sub">锁定口径</text>
        <text class="menu-arrow">›</text>
      </view>
    </view>

    <!-- 账号安全与退出 -->
    <view class="card menu-card">
      <view class="menu-item" @tap="openPasswordModal">
        <view class="menu-icon-box blue">🔐</view>
        <text class="menu-name">修改登录密码</text>
        <text class="menu-sub">定期更换更安全</text>
        <text class="menu-arrow">›</text>
      </view>

      <view class="menu-item" @tap="handleLogoutAll">
        <view class="menu-icon-box pink">🛡️</view>
        <text class="menu-name">下线所有设备会话</text>
        <text class="menu-sub">吊销历史令牌</text>
        <text class="menu-arrow">›</text>
      </view>
    </view>

    <!-- 退出登录按钮 -->
    <view class="logout-section">
      <button class="btn-logout" @tap="handleLogout">
        退出当前宠主账号
      </button>
    </view>

    <!-- 修改密码弹窗 -->
    <view v-if="pwdModalVisible" class="pwd-modal-mask" @tap="pwdModalVisible = false">
      <view class="pwd-modal-card" @tap.stop>
        <text class="pwd-modal-title">修改登录密码</text>
        <input v-model="pwdForm.oldPassword" class="pwd-input" :password="true" placeholder="请输入当前密码" />
        <input v-model="pwdForm.newPassword" class="pwd-input" :password="true" placeholder="请输入新密码（至少 6 位）" />
        <input v-model="pwdForm.confirmPassword" class="pwd-input" :password="true" placeholder="请再次输入新密码" />
        <view class="pwd-modal-actions">
          <button class="btn-cancel" @tap="pwdModalVisible = false">取消</button>
          <button class="btn-confirm" :disabled="pwdSaving" @tap="submitPasswordChange">
            {{ pwdSaving ? '提交中...' : '确认修改' }}
          </button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import { changePassword, getMissedPenaltyStatus } from '../../api/auth'
import { getMyAppointments } from '../../api/appointment'
import { getUpcomingVaccines } from '../../api/vaccine'
import { getMyBills } from '../../api/bill'
import { getMyRecords } from '../../api/record'

const userStore = useUserStore()

const stats = reactive({
  activeApptCount: 0,
  vaccineCount: 0,
  unpaidBillCount: 0,
  latestApptId: null,
  latestRecordId: null
})

const pwdModalVisible = ref(false)
const pwdSaving = ref(false)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const maskedPhone = computed(() => {
  const raw = String(userStore.userInfo?.phone || '').trim()
  if (!raw) return '未绑定手机号'
  return raw.length >= 7 ? `${raw.slice(0, 3)}****${raw.slice(-4)}` : raw
})

onShow(async () => {
  if (!userStore.isLoggedIn) {
    stats.activeApptCount = 0
    stats.vaccineCount = 0
    stats.unpaidBillCount = 0
    stats.latestApptId = null
    stats.latestRecordId = null
    return
  }
  await loadSummaryData()
})

async function loadSummaryData() {
  const ownerId = userStore.userInfo?.ownerId
  const tasks = [
    userStore.fetchPets().catch(() => []),
    getMyAppointments({ pageNum: 1, pageSize: 20 }).catch(() => null),
    getUpcomingVaccines().catch(() => null),
    getMyBills({ pageNum: 1, pageSize: 20 }).catch(() => null),
    getMyRecords({ pageNum: 1, pageSize: 10 }).catch(() => null)
  ]
  if (ownerId) {
    tasks.push(getMissedPenaltyStatus(ownerId).catch(() => null))
  }

  const [, apptRes, vaxRes, billRes, recRes, penaltyRes] = await Promise.all(tasks)

  const appts = Array.isArray(apptRes) ? apptRes : (apptRes?.records || [])
  const activeAppts = appts.filter(a => !['cancelled', 'missed', 'finished', 'completed'].includes(String(a.status || '').toLowerCase()))
  stats.activeApptCount = activeAppts.length
  stats.latestApptId = appts[0]?.id || null

  const vaccines = Array.isArray(vaxRes) ? vaxRes : (vaxRes?.records || [])
  stats.vaccineCount = vaccines.length

  const bills = Array.isArray(billRes) ? billRes : (billRes?.records || [])
  stats.unpaidBillCount = bills.filter(b => {
    const s = String(b.payStatus ?? b.status ?? '').toLowerCase()
    return s === 'unpaid' || s === 'pending_payment' || s === 'pending_pay' || s === '0'
  }).length

  const recs = Array.isArray(recRes) ? recRes : (recRes?.records || [])
  stats.latestRecordId = recs[0]?.id || null

  if (typeof penaltyRes === 'boolean') {
    userStore.isLocked = penaltyRes
  }
}

function openLatestAppointment() {
  if (stats.latestApptId) {
    navTo(`/pages/appointment/detail?id=${stats.latestApptId}`)
  } else {
    navTo('/pages/appointment/appointment', true)
  }
}

function openLatestRecord() {
  if (stats.latestRecordId) {
    navTo(`/pages/record/detail?id=${stats.latestRecordId}`)
  } else {
    uni.showToast({ title: '暂无可查阅的电子病历', icon: 'none' })
  }
}

function openPasswordModal() {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdModalVisible.value = true
}

async function submitPasswordChange() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    uni.showToast({ title: '请填写完整密码信息', icon: 'none' })
    return
  }
  if (pwdForm.newPassword.length < 6) {
    uni.showToast({ title: '新密码至少需要 6 位', icon: 'none' })
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirmPassword) {
    uni.showToast({ title: '两次输入的新密码不一致', icon: 'none' })
    return
  }
  pwdSaving.value = true
  try {
    await changePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    pwdModalVisible.value = false
    uni.showToast({ title: '密码已修改，请重新登录', icon: 'success' })
    setTimeout(() => {
      userStore.logout()
    }, 600)
  } catch (err) {
    uni.showToast({ title: err?.message || '修改密码失败', icon: 'none' })
  } finally {
    pwdSaving.value = false
  }
}

function handleLogoutAll() {
  uni.showModal({
    title: '下线所有设备会话？',
    content: '确认后将吊销该账号在所有设备上的登录令牌，需要重新登录。',
    confirmColor: '#FF4D4F',
    confirmText: '全部下线',
    cancelText: '取消',
    success: async (res) => {
      if (res.confirm) {
        await userStore.logoutAll()
      }
    }
  })
}

function navTo(url, isTab = false) {
  if (isTab) {
    uni.switchTab({ url })
  } else {
    uni.navigateTo({ url })
  }
}

function callClinic() {
  uni.makePhoneCall({
    phoneNumber: '020-88886666',
    fail: () => {
      uni.showModal({
        title: '急诊与前台热线',
        content: '电话：020-88886666\n门诊营业时间：08:30 ~ 21:00\n急诊通道：全天候 24h 接诊',
        showCancel: false
      })
    }
  })
}

function showClinicAddress() {
  uni.showModal({
    title: '医院地址',
    content: '小萌宠门诊（示范分院）：\n广东省广州市海珠区创新科技园区 B 栋 102 门诊部',
    showCancel: false
  })
}

function viewRulesModal() {
  uni.showModal({
    title: '门诊10条已锁定核心规则',
    content: '1.每30分钟1slot(限2人)\n2.提前2小时取消，爽约2次限约7天\n3.前30分钟签到，迟到15分转普通队列\n4.3诊室并行，过号顺延2位\n5.一次诊次=一只宠物\n6.病历体重必填，提交后不可修改只能追加\n7.先诊后付，未发药可退已做检查不退\n8.疫苗程序模板化推算\n9.复诊提醒需重约\n10.宠主只看自己数据',
    showCancel: false
  })
}

function handleLogout() {
  uni.showModal({
    title: '确认退出登录？',
    content: '退出后需要重新登录方可操作挂号与缴费。',
    confirmColor: '#FF4D4F',
    confirmText: '退出',
    cancelText: '取消',
    success: (res) => {
      if (res.confirm) {
        userStore.logout()
      }
    }
  })
}
</script>

<style lang="scss" scoped>
.mine-page {
  min-height: 100dvh;
  background-color: #F4F6F3;
  background-image: radial-gradient(80% 35% at 15% 0%, rgba(13, 148, 136, 0.08) 0%, transparent 65%);
  padding: 24rpx 24rpx calc(36rpx + env(safe-area-inset-bottom));
}

.user-hero-card {
  background: linear-gradient(135deg, #0A645B 0%, #0D9488 58%, #14B8A6 100%);
  border-radius: $radius-xl;
  padding: 36rpx 28rpx 24rpx;
  color: #ffffff;
  margin-bottom: 24rpx;
  box-shadow: 0 12px 28px rgba(13, 122, 111, 0.22);

  .user-profile {
    display: flex;
    align-items: center;
    margin-bottom: 30rpx;

    .user-avatar {
      width: 120rpx;
      height: 120rpx;
      border-radius: 60rpx;
      background: #ffffff;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 24rpx;
      box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.1);

      .avatar-icon { font-size: 64rpx; }
    }

    .user-info {
      flex: 1;

      .name-row {
        display: flex;
        align-items: center;
        margin-bottom: 6rpx;

        .user-name {
          font-size: 34rpx;
          font-weight: bold;
          margin-right: 14rpx;
        }

        .role-badge {
          font-size: 20rpx;
          background: rgba(255, 255, 255, 0.28);
          padding: 2rpx 14rpx;
          border-radius: $radius-round;
          font-weight: 500;
        }
      }

      .user-phone {
        font-size: 22rpx;
        opacity: 0.9;
        display: block;
        margin-bottom: 8rpx;
      }

      .credit-pill {
        display: inline-flex;
        align-items: center;
        background: rgba(255, 255, 255, 0.22);
        padding: 4rpx 16rpx;
        border-radius: $radius-round;
        font-size: 20rpx;

        &.warning {
          background: rgba(255, 77, 79, 0.35);
        }

        .credit-dot {
          width: 10rpx;
          height: 10rpx;
          border-radius: 50%;
          background: #52C41A;
          margin-right: 10rpx;
        }

        .credit-text {
          font-weight: 500;
        }
      }
    }
  }

  .stats-row {
    display: flex;
    justify-content: space-around;
    background: rgba(0, 0, 0, 0.08);
    border-radius: $radius-base;
    padding: 18rpx 0;

    .stat-item {
      display: flex;
      flex-direction: column;
      align-items: center;

      .stat-num {
        font-size: 32rpx;
        font-weight: bold;
        margin-bottom: 2rpx;

        &.font-price { color: #FFF; }
      }

      .stat-label {
        font-size: 20rpx;
        opacity: 0.85;
      }
    }

    .divider {
      width: 1rpx;
      background: rgba(255, 255, 255, 0.2);
    }
  }
}

.menu-card {
  background: #ffffff;
  border-radius: $radius-lg;
  padding: 8rpx 24rpx;
  margin-bottom: 24rpx;
  box-shadow: $shadow-base;

  .menu-item {
    display: flex;
    align-items: center;
    padding: 24rpx 0;
    border-bottom: 1rpx solid #F5F5F5;

    &:last-child {
      border-bottom: none;
    }

    .menu-icon-box {
      width: 64rpx;
      height: 64rpx;
      border-radius: 18rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 32rpx;
      margin-right: 20rpx;

      &.orange { background: #FFF4E8; }
      &.blue { background: #E8F4FF; }
      &.purple { background: #F9F0FF; }
      &.green { background: #EDF9E8; }
      &.yellow { background: #FFF9E6; }
      &.pink { background: #FFF0F6; }
      &.gray { background: #F5F5F5; }
    }

    .menu-name {
      flex: 1;
      font-size: 28rpx;
      font-weight: 500;
      color: $text-main;
    }

    .menu-sub {
      font-size: 24rpx;
      color: $text-secondary;
      margin-right: 12rpx;

      &.font-orange { color: $primary; font-weight: bold; }
    }

    .menu-arrow {
      font-size: 32rpx;
      color: $text-placeholder;
    }
  }
}

.logout-section {
  padding: 16rpx 0 32rpx;

  .btn-logout {
    height: 84rpx;
    line-height: 80rpx;
    background: #ffffff;
    border: 2rpx solid #E8E8E8;
    color: $danger;
    font-size: 28rpx;
    font-weight: 500;
    border-radius: $radius-round;
  }
}

.pwd-modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 999;
  padding: 32rpx;
}

.pwd-modal-card {
  width: 100%;
  max-width: 600rpx;
  background: #ffffff;
  border-radius: $radius-lg;
  padding: 36rpx 28rpx;
  box-shadow: 0 20px 44px rgba(15, 23, 42, 0.2);

  .pwd-modal-title {
    display: block;
    font-size: 32rpx;
    font-weight: 700;
    color: $text-main;
    margin-bottom: 24rpx;
  }

  .pwd-input {
    height: 82rpx;
    background: #F8FAFC;
    border: 1rpx solid #E2E8F0;
    border-radius: $radius-base;
    padding: 0 24rpx;
    font-size: 26rpx;
    margin-bottom: 18rpx;
  }

  .pwd-modal-actions {
    display: flex;
    gap: 16rpx;
    margin-top: 12rpx;

    .btn-cancel,
    .btn-confirm {
      flex: 1;
      height: 78rpx;
      line-height: 78rpx;
      border-radius: $radius-round;
      font-size: 26rpx;
    }

    .btn-cancel {
      background: #F1F5F9;
      color: $text-secondary;
    }

    .btn-confirm {
      background: $primary;
      color: #ffffff;
    }
  }
}
</style>
