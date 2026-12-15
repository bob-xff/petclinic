<template>
  <div class="login-wrapper">
    <!-- 左侧品牌展示区 -->
    <section class="brand-panel">
      <div class="brand-header">
        <BrandLogo variant="dark" size="large" />
      </div>

      <div class="brand-hero">
        <div class="clinical-pill">
          <span class="pulse-dot" />
          <span>MEDIPAW CLINICAL WORKSPACE</span>
        </div>
        <h1>小动物门诊全流程<br />数字化协同工作台</h1>
        <p class="brand-desc">
          围绕「分时预约 · 三诊室并行叫号 · SOAP 电子病历归档 · 先诊后付闭环 · 检验影像回填」构建，为前台分诊、临床兽医与院长提供统一入口。
        </p>

        <div class="feature-grid">
          <div class="feature-card">
            <div class="feature-icon">
              <el-icon :size="18"><Check /></el-icon>
            </div>
            <div class="feature-text">
              <strong>3 诊室实时同步</strong>
              <span>WebSocket 叫号与过号顺延状态机</span>
            </div>
          </div>

          <div class="feature-card">
            <div class="feature-icon">
              <el-icon :size="18"><Check /></el-icon>
            </div>
            <div class="feature-text">
              <strong>病历归档防篡改</strong>
              <span>提交锁定 + 审计追加补记留痕</span>
            </div>
          </div>

          <div class="feature-card">
            <div class="feature-icon">
              <el-icon :size="18"><Check /></el-icon>
            </div>
            <div class="feature-text">
              <strong>先诊后付状态锁</strong>
              <span>结账自动解锁发药与检验采检</span>
            </div>
          </div>

          <div class="feature-card">
            <div class="feature-icon">
              <el-icon :size="18"><Check /></el-icon>
            </div>
            <div class="feature-text">
              <strong>JWT + SQL 数据隔离</strong>
              <span>RBAC 鉴权与跨端令牌即时吊销</span>
            </div>
          </div>
        </div>
      </div>

      <footer class="brand-footer">
        <span>小萌宠门诊 · MediPaw Clinic</span>
        <span>Clinical Precision × Biological Warmth</span>
      </footer>
    </section>

    <!-- 右侧登录表单区 -->
    <section class="form-panel">
      <div class="form-card">
        <div class="login-header">
          <span class="workspace-tag">职工与医护入口</span>
          <h2>欢迎回到门诊工作台</h2>
          <p class="sub-title">请使用工号或系统账号完成身份认证</p>
        </div>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          label-position="top"
          size="large"
          class="login-form"
          @submit.prevent
        >
          <el-form-item label="工作角色" prop="role">
            <div class="role-segmented" role="radiogroup" aria-label="登录角色">
              <button
                v-for="item in roleOptions"
                :key="item.value"
                type="button"
                class="role-tab"
                :class="{ active: loginForm.role === item.value }"
                @click="loginForm.role = item.value"
              >
                {{ item.label }}
              </button>
            </div>
          </el-form-item>

          <el-form-item label="登录账号" prop="username">
            <el-input
              v-model="loginForm.username"
              placeholder="请输入工号或用户名"
              :prefix-icon="User"
              clearable
            />
          </el-form-item>

          <el-form-item label="登录密码" prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入登录密码"
              :prefix-icon="Lock"
              show-password
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <div class="form-options">
            <el-checkbox v-model="rememberMe">记住本次账号标识</el-checkbox>
            <el-tooltip content="如需重置口令，请登录后在右上角个人菜单修改或联系系统管理员" placement="top">
              <span class="help-tip">忘记密码？</span>
            </el-tooltip>
          </div>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="loading"
            @click="handleLogin"
          >
            {{ loading ? '正在验证身份...' : '登录工作台' }}
          </el-button>

          <!-- 仅开发环境且显式开启 VITE_DEMO_SHORTCUTS 时展示单行等宽测试快捷填充 -->
          <div v-if="showDemoShortcuts" class="quick-roles">
            <div class="quick-head">
              <span>开发环境测试账号快捷填入</span>
            </div>
            <div class="quick-grid">
              <button type="button" class="quick-pill" @click="fillQuickAccount('nurse')">
                <strong>前台护士</strong>
                <span>nurse01</span>
              </button>
              <button type="button" class="quick-pill" @click="fillQuickAccount('doctor')">
                <strong>门诊兽医</strong>
                <span>doc_internal</span>
              </button>
              <button type="button" class="quick-pill" @click="fillQuickAccount('admin')">
                <strong>院长管理</strong>
                <span>admin</span>
              </button>
            </div>
          </div>

          <div class="screen-link-box">
            <button type="button" class="screen-entry-btn" @click="goToScreen">
              <el-icon :size="15"><Monitor /></el-icon>
              <span>免登录打开公共候诊叫号大屏</span>
            </button>
          </div>
        </el-form>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import BrandLogo from '@/components/medipaw/BrandLogo.vue'
import { User, Lock, Check, Monitor } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loginFormRef = ref(null)
const loading = ref(false)
const rememberMe = ref(true)

const showDemoShortcuts = import.meta.env.DEV && import.meta.env.VITE_DEMO_SHORTCUTS === 'true'

const roleOptions = [
  { value: 'nurse', label: '前台护士' },
  { value: 'doctor', label: '门诊兽医' },
  { value: 'admin', label: '院长管理' }
]

const loginForm = reactive({
  username: '',
  password: '',
  role: 'admin'
})

const loginRules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }],
  role: [{ required: true, message: '请选择登录角色', trigger: 'change' }]
}

// 仅在开发模式（VITE_DEMO_SHORTCUTS=true）下允许填入内置演示账号
const fillQuickAccount = (role) => {
  if (!showDemoShortcuts) return
  loginForm.role = role
  if (role === 'nurse') {
    loginForm.username = 'nurse01'
    loginForm.password = '123456'
  } else if (role === 'doctor') {
    loginForm.username = 'doc_internal'
    loginForm.password = '123456'
  } else if (role === 'admin') {
    loginForm.username = 'admin'
    loginForm.password = '123456'
  }
  ElMessage.info(`已填入测试账号 (${loginForm.username})，点击登录校验真实 JWT`)
}

const handleLogin = () => {
  loginFormRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await userStore.login(loginForm)
      ElMessage.success('登录成功，欢迎进入门诊工作台')
      const redirect = route.query.redirect || '/dashboard'
      router.push(redirect)
    } catch (err) {
      console.warn('[Auth] 登录被拒绝或服务不可达:', err?.message || err)
    } finally {
      loading.value = false
    }
  })
}

const goToScreen = () => {
  router.push('/screen')
}
</script>

<style scoped lang="scss">
.login-wrapper {
  display: flex;
  min-height: 100dvh;
  width: 100%;
  background: #F4F6F3;
  overflow-x: clip;
}

.brand-panel {
  flex: 1.05;
  min-width: 0;
  background:
    radial-gradient(65% 55% at 15% 15%, rgba(45, 212, 191, 0.22) 0%, transparent 60%),
    radial-gradient(50% 45% at 90% 88%, rgba(245, 158, 11, 0.14) 0%, transparent 55%),
    linear-gradient(148deg, #052629 0%, #0B4F4A 52%, #073836 100%);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 32px;
  padding: clamp(28px, 4.5vw, 56px);
  color: #ffffff;
}

.brand-hero {
  max-width: 540px;

  .clinical-pill {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 6px 12px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    border: 1px solid rgba(94, 234, 212, 0.28);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.1em;
    color: #99F6E4;
    margin-bottom: 18px;

    .pulse-dot {
      width: 7px;
      height: 7px;
      border-radius: 50%;
      background: #34D399;
      box-shadow: 0 0 8px rgba(52, 211, 153, 0.85);
    }
  }

  h1 {
    font-size: clamp(26px, 2.6vw, 38px);
    font-weight: 800;
    line-height: 1.25;
    margin: 0 0 16px;
    color: #F8FAFC;
    letter-spacing: -0.01em;
  }

  .brand-desc {
    font-size: clamp(13.5px, 1.05vw, 15px);
    line-height: 1.75;
    color: rgba(240, 253, 250, 0.82);
    margin: 0 0 28px;
  }
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;

  .feature-card {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    padding: 12px 14px;
    border-radius: 12px;
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(255, 255, 255, 0.12);
    backdrop-filter: blur(8px);

    .feature-icon {
      width: 28px;
      height: 28px;
      border-radius: 8px;
      background: rgba(94, 234, 212, 0.18);
      color: #5EEAD4;
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
    }

    .feature-text {
      display: flex;
      flex-direction: column;
      gap: 2px;

      strong {
        font-size: 13px;
        font-weight: 700;
        color: #FFFFFF;
      }

      span {
        font-size: 11.5px;
        line-height: 1.4;
        color: rgba(204, 251, 241, 0.78);
      }
    }
  }
}

.brand-footer {
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 12px;
  color: rgba(204, 251, 241, 0.65);
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  padding-top: 16px;
}

.form-panel {
  flex: 0.95;
  min-width: 0;
  background:
    radial-gradient(50% 45% at 85% 15%, rgba(13, 148, 136, 0.08) 0%, transparent 60%),
    #F4F6F3;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: clamp(20px, 4vw, 48px);
}

.form-card {
  width: 100%;
  max-width: 456px;
  background: #FFFFFF;
  border: 1px solid rgba(15, 23, 42, 0.08);
  border-radius: 20px;
  padding: clamp(24px, 3.2vw, 36px);
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.07);
}

.login-header {
  margin-bottom: 22px;

  .workspace-tag {
    display: inline-block;
    font-size: 11px;
    font-weight: 700;
    color: #0D7A6F;
    background: #E6F4F1;
    padding: 3px 10px;
    border-radius: 999px;
    margin-bottom: 10px;
  }

  h2 {
    font-size: clamp(21px, 1.8vw, 24px);
    font-weight: 800;
    color: #0F172A;
    margin: 0 0 6px;
  }

  .sub-title {
    font-size: 13.5px;
    color: #64748B;
    margin: 0;
  }
}

.role-segmented {
  width: 100%;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
  padding: 4px;
  border-radius: 12px;
  background: #F1F5F9;
  border: 1px solid #E2E8F0;

  .role-tab {
    height: 36px;
    border: none;
    border-radius: 9px;
    background: transparent;
    color: #475569;
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover {
      color: #0F172A;
    }

    &.active {
      background: #FFFFFF;
      color: #0D7A6F;
      font-weight: 700;
      box-shadow: 0 2px 6px rgba(15, 23, 42, 0.08);
    }
  }
}

.login-form {
  :deep(.el-form-item__label) {
    font-size: 13px;
    font-weight: 600;
    color: #334155;
    margin-bottom: 6px;
  }

  :deep(.el-input__wrapper) {
    border-radius: 10px;
    box-shadow: 0 0 0 1px #CBD5E1 inset;
    padding: 2px 12px;

    &.is-focus {
      box-shadow: 0 0 0 1.5px #0D9488 inset;
    }
  }
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;

  .help-tip {
    font-size: 12.5px;
    color: #0D7A6F;
    cursor: pointer;
    font-weight: 500;
  }
}

.submit-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  font-weight: 700;
  border-radius: 11px;
  border: none;
  background: linear-gradient(135deg, #0D7A6F 0%, #0F766E 100%);
  box-shadow: 0 6px 16px rgba(13, 122, 111, 0.24);

  &:hover {
    background: linear-gradient(135deg, #0F897D 0%, #0D7A6F 100%);
  }
}

.quick-roles {
  margin-top: 18px;
  padding: 12px;
  border-radius: 12px;
  background: #F8FAFC;
  border: 1px dashed #CBD5E1;

  .quick-head {
    font-size: 11.5px;
    font-weight: 600;
    color: #64748B;
    margin-bottom: 8px;
  }

  .quick-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 8px;

    .quick-pill {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 2px;
      padding: 7px 6px;
      border-radius: 9px;
      border: 1px solid #E2E8F0;
      background: #FFFFFF;
      cursor: pointer;
      transition: all 0.15s ease;

      strong {
        font-size: 12px;
        font-weight: 700;
        color: #1E293B;
      }

      span {
        font-size: 10.5px;
        color: #64748B;
        font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      }

      &:hover {
        border-color: #0D9488;
        background: #F0FDFA;

        strong {
          color: #0D7A6F;
        }
      }
    }
  }
}

.screen-link-box {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid #F1F5F9;
  display: flex;
  justify-content: center;

  .screen-entry-btn {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    border: none;
    background: transparent;
    color: #475569;
    font-size: 12.5px;
    font-weight: 500;
    cursor: pointer;
    padding: 4px 10px;
    border-radius: 8px;

    &:hover {
      color: #0D7A6F;
      background: #F0FDFA;
    }
  }
}

@media (max-width: 960px) {
  .login-wrapper {
    flex-direction: column;
  }

  .brand-panel {
    flex: none;
    padding: 24px 20px;
    gap: 18px;
  }

  .feature-grid {
    grid-template-columns: 1fr;
  }

  .form-panel {
    flex: 1;
    padding: 20px 16px 32px;
  }
}
</style>
