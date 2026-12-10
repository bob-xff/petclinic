<template>
  <view class="login-page">
    <!-- 顶部橙黄品牌区 -->
    <view class="brand-header">
      <view class="logo-box">
        <text class="logo-icon">🐾</text>
      </view>
      <text class="brand-title">小萌宠门诊</text>
      <text class="brand-slogan">全流程数字化门诊 · 守护毛孩子的健康</text>
    </view>

    <!-- 登录白色卡片 -->
    <view class="login-card">
      <view class="tab-header">
        <text
          class="tab-item"
          :class="{ active: loginType === 'account' }"
          @tap="loginType = 'account'"
        >
          账号登录
        </text>
        <text
          class="tab-item"
          :class="{ active: loginType === 'phone' }"
          @tap="loginType = 'phone'"
        >
          手机快捷
        </text>
      </view>

      <!-- 表单区域 -->
      <view class="form-body">
        <view class="input-item">
          <text class="input-icon">👤</text>
          <input
            v-model="form.username"
            class="input-field"
            type="text"
            placeholder="请输入宠主账号 / 手机号"
            placeholder-class="placeholder"
          />
        </view>

        <view class="input-item">
          <text class="input-icon">🔒</text>
          <input
            v-model="form.password"
            class="input-field"
            :password="!showPassword"
            placeholder="请输入登录密码"
            placeholder-class="placeholder"
          />
          <text class="pwd-toggle" @tap="showPassword = !showPassword">
            {{ showPassword ? '👁️' : '🙈' }}
          </text>
        </view>

        <!-- 协议勾选 -->
        <view class="agreement-box" @tap="agreed = !agreed">
          <view class="checkbox" :class="{ checked: agreed }">
            <text v-if="agreed" class="check-icon">✓</text>
          </view>
          <text class="agreement-text">
            我已阅读并同意
            <text class="link" @tap.stop="viewProtocol">《就诊服务协议》</text>
            与
            <text class="link" @tap.stop="viewPrivacy">《隐私政策》</text>
          </text>
        </view>

        <!-- 登录按钮 -->
        <button
          class="btn-primary login-btn"
          :loading="submitting"
          :disabled="submitting"
          @tap="handleLogin"
        >
          {{ submitting ? '正在登录...' : '立 即 登 录' }}
        </button>

        <!-- 仅开发环境且显式开启 VITE_DEMO_SHORTCUTS 时展示快捷填入 -->
        <view v-if="showDemoShortcuts" class="quick-fill">
          <text class="quick-title">开发测试快捷填入（需真实后端鉴权）：</text>
          <button class="quick-btn" @tap="quickFill('owner01', '123456')">
            填入测试宠主账号 (owner01)
          </button>
        </view>
      </view>

      <!-- 底部版权/提示 -->
      <view class="card-footer">
        <text class="role-tip">当前为【宠物主端】H5，医护/管理人员请使用 PC 工作台</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useUserStore } from '../../store/user'

const userStore = useUserStore()
const showDemoShortcuts = import.meta.env.DEV && import.meta.env.VITE_DEMO_SHORTCUTS === 'true'

const loginType = ref('account')
const showPassword = ref(false)
const agreed = ref(true)
const submitting = ref(false)

const form = reactive({
  username: '',
  password: ''
})

function quickFill(user, pwd) {
  if (!showDemoShortcuts) return
  form.username = user
  form.password = pwd
  uni.showToast({ title: '已填入测试宠主账号', icon: 'none' })
}

async function handleLogin() {
  if (!form.username.trim()) {
    return uni.showToast({ title: '请输入账号或手机号', icon: 'none' })
  }
  if (!form.password) {
    return uni.showToast({ title: '请输入密码', icon: 'none' })
  }
  if (!agreed.value) {
    return uni.showToast({ title: '请先勾选服务协议与隐私政策', icon: 'none' })
  }

  submitting.value = true
  try {
    await userStore.login(form)
    uni.showToast({ title: '登录成功，欢迎回家！', icon: 'success' })
    setTimeout(() => {
      uni.switchTab({
        url: '/pages/home/home'
      })
    }, 800)
  } catch (err) {
    console.error('登录异常:', err)
  } finally {
    submitting.value = false
  }
}

function viewProtocol() {
  uni.showModal({
    title: '门诊服务协议',
    content: '本平台遵循“先诊后付”与预约规则，提前2小时可无责取消，30天内爽约2次限制预约7天。',
    showCancel: false
  })
}

function viewPrivacy() {
  uni.showModal({
    title: '隐私政策',
    content: '候诊大屏与公开区域脱敏展示宠主信息，平台严格保护您的个人与宠物健康数据。',
    showCancel: false
  })
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  background-color: $bg-page;
  position: relative;
  overflow: hidden;
}

.brand-header {
  height: 440rpx;
  background: $primary-gradient;
  border-bottom-left-radius: 48rpx;
  border-bottom-right-radius: 48rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-bottom: 80rpx;

  .logo-box {
    width: 130rpx;
    height: 130rpx;
    background: rgba(255, 255, 255, 0.95);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 8rpx 20rpx rgba(0, 0, 0, 0.12);
    margin-bottom: 20rpx;

    .logo-icon {
      font-size: 64rpx;
    }
  }

  .brand-title {
    font-size: 40rpx;
    font-weight: bold;
    color: #ffffff;
    letter-spacing: 2rpx;
    margin-bottom: 8rpx;
  }

  .brand-slogan {
    font-size: $font-xs;
    color: rgba(255, 255, 255, 0.88);
  }
}

.login-card {
  margin: -100rpx 36rpx 40rpx;
  background: #ffffff;
  border-radius: $radius-xl;
  padding: 44rpx 36rpx;
  box-shadow: 0 12rpx 36rpx rgba(0, 0, 0, 0.08);

  .tab-header {
    display: flex;
    border-bottom: 2rpx solid #F0F0F0;
    margin-bottom: 40rpx;

    .tab-item {
      flex: 1;
      text-align: center;
      padding-bottom: 20rpx;
      font-size: $font-md;
      color: $text-secondary;
      position: relative;
      font-weight: 500;

      &.active {
        color: $primary;
        font-weight: bold;

        &::after {
          content: '';
          position: absolute;
          bottom: -2rpx;
          left: 50%;
          transform: translateX(-50%);
          width: 56rpx;
          height: 6rpx;
          background: $primary;
          border-radius: 3rpx;
        }
      }
    }
  }

  .form-body {
    .input-item {
      display: flex;
      align-items: center;
      height: 96rpx;
      background: #F9F9F9;
      border-radius: $radius-round;
      padding: 0 28rpx;
      margin-bottom: 28rpx;
      border: 1rpx solid #ECECEC;

      .input-icon {
        font-size: 36rpx;
        margin-right: 18rpx;
      }

      .input-field {
        flex: 1;
        font-size: $font-base;
        color: $text-main;
      }

      .pwd-toggle {
        font-size: 36rpx;
        padding: 10rpx;
      }
    }

    .agreement-box {
      display: flex;
      align-items: center;
      margin: 16rpx 0 36rpx;

      .checkbox {
        width: 32rpx;
        height: 32rpx;
        border-radius: 6rpx;
        border: 2rpx solid #C0C4CC;
        display: flex;
        align-items: center;
        justify-content: center;
        margin-right: 14rpx;

        &.checked {
          background: $primary;
          border-color: $primary;
        }

        .check-icon {
          color: #ffffff;
          font-size: 22rpx;
          font-weight: bold;
        }
      }

      .agreement-text {
        font-size: $font-xs;
        color: $text-secondary;
        line-height: 1.4;

        .link {
          color: $primary;
        }
      }
    }

    .login-btn {
      width: 100%;
      height: 92rpx;
      line-height: 92rpx;
      font-size: $font-md;
      letter-spacing: 4rpx;
      margin-bottom: 30rpx;
    }

    .quick-fill {
      background: $primary-light;
      border-radius: $radius-base;
      padding: 20rpx;
      text-align: center;
      margin-top: 10rpx;

      .quick-title {
        font-size: 22rpx;
        color: $text-secondary;
        display: block;
        margin-bottom: 12rpx;
      }

      .quick-btn {
        background: #ffffff;
        color: $primary-dark;
        border: 1rpx solid #FFD4A3;
        font-size: 24rpx;
        height: 60rpx;
        line-height: 58rpx;
        border-radius: $radius-round;
      }
    }
  }

  .card-footer {
    margin-top: 36rpx;
    text-align: center;

    .role-tip {
      font-size: 20rpx;
      color: $text-placeholder;
    }
  }
}
</style>
