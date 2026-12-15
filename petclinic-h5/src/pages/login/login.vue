<template>
  <view class="login-page">
    <view class="login-container">
      <!-- 顶部简洁品牌标识 -->
      <view class="brand-header">
        <view class="logo-emblem">
          <svg width="28" height="28" viewBox="0 0 40 40" fill="none">
            <rect width="40" height="40" rx="11" fill="url(#h5_paw_grad)" />
            <circle cx="13.5" cy="15.5" r="2.6" fill="#FFFFFF" />
            <circle cx="20" cy="12.5" r="2.8" fill="#FFFFFF" />
            <circle cx="26.5" cy="15.5" r="2.6" fill="#FFFFFF" />
            <path d="M13.2 24.2C13.2 20.8 16.2 18.8 20 18.8C23.8 18.8 26.8 20.8 26.8 24.2C26.8 27.1 24.4 28.8 22.1 28.5C21.2 28.4 20.6 28.1 20 28.1C19.4 28.1 18.8 28.4 17.9 28.5C15.6 28.8 13.2 27.1 13.2 24.2Z" fill="#FFFFFF" />
            <circle cx="20" cy="23.8" r="2.2" fill="#F59E0B" />
            <defs>
              <linearGradient id="h5_paw_grad" x1="0" y1="0" x2="40" y2="40" gradientUnits="userSpaceOnUse">
                <stop stop-color="#0F9486" />
                <stop offset="1" stop-color="#0A645B" />
              </linearGradient>
            </defs>
          </svg>
        </view>
        <view class="brand-copy">
          <text class="brand-title">小萌宠门诊</text>
          <text class="brand-slogan">MediPaw Clinic · 宠物主预约与健康档案端</text>
        </view>
      </view>

      <!-- 主表单卡片 -->
      <view class="login-card">
        <view class="mode-tabs">
          <view
            class="mode-tab"
            :class="{ active: mode === 'login' }"
            @tap="mode = 'login'"
          >
            <text>账号登录</text>
          </view>
          <view
            class="mode-tab"
            :class="{ active: mode === 'register' }"
            @tap="mode = 'register'"
          >
            <text>新宠主注册</text>
          </view>
        </view>

        <view class="form-body">
          <view class="field-group">
            <text class="field-label">宠主账号</text>
            <input
              v-model="form.username"
              class="field-input"
              type="text"
              :placeholder="mode === 'login' ? '请输入用户名（如 owner01）' : '请设置登录用户名'"
              placeholder-class="placeholder"
            />
          </view>

          <template v-if="mode === 'register'">
            <view class="field-group">
              <text class="field-label">真实姓名</text>
              <input
                v-model="form.realName"
                class="field-input"
                type="text"
                placeholder="请输入您的姓名"
                placeholder-class="placeholder"
              />
            </view>

            <view class="field-group">
              <text class="field-label">手机号码</text>
              <input
                v-model="form.phone"
                class="field-input"
                type="tel"
                placeholder="请输入 11 位常用手机号"
                placeholder-class="placeholder"
              />
            </view>
          </template>

          <view class="field-group">
            <text class="field-label">登录密码</text>
            <view class="pwd-wrap">
              <input
                v-model="form.password"
                class="field-input pwd-input"
                :password="!showPassword"
                placeholder="请输入登录密码"
                placeholder-class="placeholder"
              />
              <text class="pwd-toggle" @tap="showPassword = !showPassword">
                {{ showPassword ? '隐藏' : '显示' }}
              </text>
            </view>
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

          <button
            class="submit-btn"
            :loading="submitting"
            :disabled="submitting"
            @tap="handleSubmit"
          >
            {{ submitting ? '正在处理...' : (mode === 'login' ? '立即登录' : '注册并登录') }}
          </button>

          <!-- 仅开发环境且显式开启 VITE_DEMO_SHORTCUTS 时展示快捷填入 -->
          <view v-if="showDemoShortcuts && mode === 'login'" class="quick-fill">
            <text class="quick-title">开发环境测试快捷填入</text>
            <button class="quick-btn" @tap="quickFill('owner01', '123456')">
              测试宠主 owner01（密码 123456）
            </button>
          </view>
        </view>

        <view class="card-footer">
          <text class="role-tip">仅限宠物主使用 · 医护及管理端请访问 PC 工作台</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useUserStore } from '../../store/user'
import { register as registerOwner } from '../../api/auth'

const userStore = useUserStore()
const showDemoShortcuts = import.meta.env.DEV && import.meta.env.VITE_DEMO_SHORTCUTS === 'true'

const mode = ref('login')
const showPassword = ref(false)
const agreed = ref(true)
const submitting = ref(false)

const form = reactive({
  username: '',
  realName: '',
  phone: '',
  password: ''
})

function quickFill(user, pwd) {
  if (!showDemoShortcuts) return
  form.username = user
  form.password = pwd
  uni.showToast({ title: '已填入测试宠主账号 owner01', icon: 'none' })
}

async function handleSubmit() {
  if (!form.username.trim()) {
    return uni.showToast({ title: '请输入宠主账号', icon: 'none' })
  }
  if (mode.value === 'register') {
    if (!form.realName.trim()) {
      return uni.showToast({ title: '请输入真实姓名', icon: 'none' })
    }
    if (!form.phone.trim()) {
      return uni.showToast({ title: '请输入手机号', icon: 'none' })
    }
  }
  if (!form.password) {
    return uni.showToast({ title: '请输入登录密码', icon: 'none' })
  }
  if (!agreed.value) {
    return uni.showToast({ title: '请先勾选服务协议与隐私政策', icon: 'none' })
  }

  submitting.value = true
  try {
    if (mode.value === 'register') {
      await registerOwner({
        username: form.username.trim(),
        password: form.password,
        realName: form.realName.trim(),
        phone: form.phone.trim()
      })
    }
    await userStore.login({
      username: form.username.trim(),
      password: form.password
    })
    uni.showToast({ title: mode.value === 'register' ? '注册并登录成功！' : '登录成功！', icon: 'success' })
    setTimeout(() => {
      uni.switchTab({
        url: '/pages/home/home'
      })
    }, 600)
  } catch (err) {
    console.error('认证失败:', err)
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
  min-height: 100dvh;
  background-color: #F4F6F3;
  background-image:
    radial-gradient(85% 45% at 15% 0%, rgba(13, 148, 136, 0.1) 0%, transparent 65%),
    radial-gradient(65% 40% at 95% 90%, rgba(245, 158, 11, 0.07) 0%, transparent 60%);
  padding: clamp(24px, 6vw, 44px) clamp(14px, 4vw, 22px) 32px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.login-container {
  width: 100%;
  max-width: 440px;
}

.brand-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
  padding: 0 4px;

  .logo-emblem {
    width: 46px;
    height: 46px;
    border-radius: 14px;
    background: #FFFFFF;
    border: 1px solid rgba(15, 23, 42, 0.06);
    box-shadow: 0 6px 16px rgba(13, 122, 111, 0.12);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .brand-copy {
    display: flex;
    flex-direction: column;
    gap: 2px;

    .brand-title {
      font-size: 20px;
      font-weight: 800;
      color: #0F172A;
      letter-spacing: 0.03em;
    }

    .brand-slogan {
      font-size: 12px;
      color: #64748B;
    }
  }
}

.login-card {
  background: #FFFFFF;
  border-radius: 20px;
  border: 1px solid rgba(15, 23, 42, 0.07);
  padding: 20px 18px 22px;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.06);
}

.mode-tabs {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px;
  padding: 4px;
  background: #F1F5F9;
  border-radius: 12px;
  margin-bottom: 18px;

  .mode-tab {
    height: 36px;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 13.5px;
    font-weight: 600;
    color: #64748B;

    &.active {
      background: #FFFFFF;
      color: #0D7A6F;
      font-weight: 700;
      box-shadow: 0 2px 6px rgba(15, 23, 42, 0.08);
    }
  }
}

.form-body {
  .field-group {
    margin-bottom: 14px;

    .field-label {
      display: block;
      font-size: 12.5px;
      font-weight: 600;
      color: #334155;
      margin-bottom: 6px;
    }

    .field-input {
      width: 100%;
      height: 44px;
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      border-radius: 11px;
      padding: 0 14px;
      font-size: 14px;
      color: #0F172A;
      box-sizing: border-box;
    }

    .pwd-wrap {
      position: relative;
      display: flex;
      align-items: center;

      .pwd-input {
        padding-right: 58px;
      }

      .pwd-toggle {
        position: absolute;
        right: 10px;
        font-size: 12px;
        font-weight: 600;
        color: #0D7A6F;
        padding: 4px 8px;
        border-radius: 6px;
        background: #E6F4F1;
      }
    }
  }

  .agreement-box {
    display: flex;
    align-items: flex-start;
    margin: 6px 0 18px;

    .checkbox {
      width: 16px;
      height: 16px;
      border-radius: 4px;
      border: 1.5px solid #94A3B8;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 8px;
      margin-top: 2px;
      flex-shrink: 0;

      &.checked {
        background: #0D7A6F;
        border-color: #0D7A6F;
      }

      .check-icon {
        color: #FFFFFF;
        font-size: 11px;
        font-weight: 800;
      }
    }

    .agreement-text {
      font-size: 12px;
      color: #64748B;
      line-height: 1.45;

      .link {
        color: #0D7A6F;
        font-weight: 500;
      }
    }
  }

  .submit-btn {
    width: 100%;
    height: 44px;
    line-height: 44px;
    border-radius: 12px;
    background: linear-gradient(135deg, #0D7A6F 0%, #0F766E 100%);
    color: #FFFFFF;
    font-size: 15px;
    font-weight: 700;
    border: none;
    box-shadow: 0 6px 16px rgba(13, 122, 111, 0.22);
  }

  .quick-fill {
    margin-top: 16px;
    padding: 12px;
    border-radius: 12px;
    background: #F8FAFC;
    border: 1px dashed #CBD5E1;

    .quick-title {
      display: block;
      font-size: 11.5px;
      color: #64748B;
      font-weight: 600;
      margin-bottom: 8px;
      text-align: center;
    }

    .quick-btn {
      width: 100%;
      height: 36px;
      line-height: 36px;
      background: #FFFFFF;
      color: #0D7A6F;
      border: 1px solid #CBD5E1;
      font-size: 12.5px;
      font-weight: 600;
      border-radius: 9px;
    }
  }
}

.card-footer {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #F1F5F9;
  text-align: center;

  .role-tip {
    font-size: 11px;
    color: #94A3B8;
  }
}
</style>
