<template>
  <div class="login-wrapper">
    <!-- 左侧品牌展示区（蓝绿医疗渐变） -->
    <div class="brand-panel">
      <div class="brand-header">
        <div class="brand-logo">🐾</div>
        <h1 class="brand-title">小萌宠门诊</h1>
      </div>

      <div class="brand-illustration">
        <div class="clinic-badge">
          <el-icon :size="48"><FirstAidKit /></el-icon>
        </div>
        <h2>全流程智慧门诊协同平台</h2>
        <p class="brand-desc">
          覆盖「分时预约 · 3诊室叫号 · 电子病历 · 先诊后付 · 检验回填 · 疫苗健康档案」的现代化宠物医疗服务中台
        </p>

        <div class="feature-tags">
          <div class="tag-item">
            <el-icon><Check /></el-icon>
            <span>3 诊室并行叫号调度</span>
          </div>
          <div class="tag-item">
            <el-icon><Check /></el-icon>
            <span>严谨电子病历质控防篡改</span>
          </div>
          <div class="tag-item">
            <el-icon><Check /></el-icon>
            <span>先诊后付与闭环财务流转</span>
          </div>
          <div class="tag-item">
            <el-icon><Check /></el-icon>
            <span>免疫程序模板与7天预警推算</span>
          </div>
        </div>
      </div>

      <div class="brand-footer">
        <span>© 2026 PetClinic Platform · 宠物医疗综合信息系统</span>
      </div>
    </div>

    <!-- 右侧登录表单区 -->
    <div class="form-panel">
      <div class="form-card">
        <div class="login-header">
          <h2>医护与管理人员登录</h2>
          <p class="sub-title">请选择工作角色或使用专属账号登录系统</p>
        </div>

        <!-- 快速测试角色快捷填入按钮 -->
        <div class="quick-roles">
          <span class="label">快捷填入：</span>
          <el-button size="small" type="success" plain @click="fillQuickAccount('nurse')">
            前台/护士
          </el-button>
          <el-button size="small" type="primary" plain @click="fillQuickAccount('doctor')">
            门诊兽医
          </el-button>
          <el-button size="small" type="danger" plain @click="fillQuickAccount('admin')">
            院长/管理员
          </el-button>
        </div>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          label-position="top"
          size="large"
          class="login-form"
        >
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
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <el-form-item label="登录角色" prop="role">
            <el-radio-group v-model="loginForm.role" class="role-radio-group">
              <el-radio-button label="nurse">前台护士</el-radio-button>
              <el-radio-button label="doctor">门诊兽医</el-radio-button>
              <el-radio-button label="admin">院长管理</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <div class="form-options">
            <el-checkbox v-model="rememberMe">记住密码</el-checkbox>
            <el-link type="primary" :underline="false">忘记密码？联系信息科</el-link>
          </div>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="loading"
            @click="handleLogin"
          >
            立即登录工作台
          </el-button>

          <div class="screen-link-box">
            <el-link type="info" :underline="false" @click="goToScreen">
              🖥️ 免登录进入公共候诊大屏
            </el-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { User, Lock, FirstAidKit, Check } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loginFormRef = ref(null)
const loading = ref(false)
const rememberMe = ref(true)

const loginForm = reactive({
  username: 'admin',
  password: '123456',
  role: 'admin'
})

const loginRules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }],
  role: [{ required: true, message: '请选择登录角色', trigger: 'change' }]
}

// 快速填入演示账号
const fillQuickAccount = (role) => {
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
  ElMessage.info(`已切换为【${role}】测试账号`)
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
      if (import.meta.env.VITE_DEMO_MODE === 'true') {
        console.warn('演示离线模式已开启，进入演示态:', err)
        const mockUser = {
          id: loginForm.role === 'doctor' ? 101 : 1,
          username: loginForm.username,
          realName: loginForm.role === 'admin' ? '张院长' : (loginForm.role === 'doctor' ? '李医生(主治兽医)' : '王护士(前台)'),
          role: loginForm.role,
          doctorId: loginForm.role === 'doctor' ? 1 : null,
          avatar: ''
        }
        const demoToken = 'demo_token_' + Date.now()
        localStorage.setItem('petclinic_token', demoToken)
        localStorage.setItem('petclinic_user', JSON.stringify(mockUser))
        localStorage.setItem('petclinic_role', loginForm.role)
        userStore.token = demoToken
        userStore.userInfo = mockUser
        userStore.role = loginForm.role
        const redirect = route.query.redirect || '/dashboard'
        router.push(redirect)
      } else {
        console.warn('[Auth] 登录被拒绝:', err?.message || err)
      }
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
  background: #081C20;
  overflow-x: clip;
}

// 左侧品牌展示舱
.brand-panel {
  flex: 1.08;
  min-width: 0;
  background: radial-gradient(circle at 12% 18%, rgba(45, 212, 191, 0.28) 0%, transparent 48%),
    radial-gradient(circle at 86% 85%, rgba(245, 158, 11, 0.16) 0%, transparent 45%),
    linear-gradient(145deg, #06282B 0%, #0D6B62 55%, #094D49 100%);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 28px;
  padding: clamp(28px, 4vw, 56px);
  color: #ffffff;
  position: relative;

  .brand-header {
    display: flex;
    align-items: center;
    gap: 12px;
    position: relative;
    z-index: 1;

    .brand-logo {
      width: 44px;
      height: 44px;
      border-radius: 13px;
      background: rgba(255, 255, 255, 0.14);
      border: 1px solid rgba(255, 255, 255, 0.25);
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 24px;
    }

    .brand-title {
      font-size: clamp(20px, 1.8vw, 24px);
      font-weight: 800;
      letter-spacing: 0.06em;
      margin: 0;
    }
  }

  .brand-illustration {
    max-width: 540px;
    position: relative;
    z-index: 1;

    .clinic-badge {
      width: 68px;
      height: 68px;
      border-radius: 18px;
      background: rgba(255, 255, 255, 0.14);
      backdrop-filter: blur(12px);
      display: flex;
      align-items: center;
      justify-content: center;
      margin-bottom: 22px;
      border: 1px solid rgba(255, 255, 255, 0.28);
      box-shadow: 0 12px 30px rgba(0, 0, 0, 0.16);
    }

    h2 {
      font-size: clamp(24px, 2.4vw, 34px);
      font-weight: 800;
      line-height: 1.25;
      margin: 0 0 14px;
      letter-spacing: 0.01em;
    }

    .brand-desc {
      font-size: clamp(13.5px, 1.05vw, 15px);
      line-height: 1.7;
      color: rgba(240, 253, 250, 0.86);
      margin-bottom: 28px;
    }

    .feature-tags {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
      gap: 10px;

      .tag-item {
        display: flex;
        align-items: center;
        gap: 9px;
        font-size: 13px;
        color: #f0fdfa;
        padding: 10px 12px;
        border-radius: 11px;
        background: rgba(255, 255, 255, 0.08);
        border: 1px solid rgba(255, 255, 255, 0.14);
        backdrop-filter: blur(8px);

        .el-icon {
          color: #5EEAD4;
          font-weight: bold;
          flex-shrink: 0;
        }
      }
    }
  }

  .brand-footer {
    font-size: 12px;
    color: rgba(204, 251, 241, 0.72);
    position: relative;
    z-index: 1;
  }
}

// 右侧登录表单区
.form-panel {
  flex: 0.95;
  min-width: 0;
  background: #F4F6F3;
  background-image: radial-gradient(circle at 80% 15%, rgba(13, 148, 136, 0.07) 0%, transparent 55%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: clamp(20px, 4vw, 48px);

  .form-card {
    width: 100%;
    max-width: 440px;
    background: rgba(255, 255, 255, 0.96);
    border: 1px solid rgba(15, 23, 42, 0.08);
    border-radius: 20px;
    padding: clamp(22px, 3vw, 34px);
    box-shadow: 0 18px 46px rgba(15, 23, 42, 0.08);

    .login-header {
      margin-bottom: 20px;

      h2 {
        font-size: clamp(20px, 1.8vw, 24px);
        font-weight: 800;
        color: #0f172a;
        margin: 0 0 6px;
      }

      .sub-title {
        font-size: 13.5px;
        color: #64748b;
        margin: 0;
      }
    }

    .quick-roles {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px;
      margin-bottom: 18px;
      padding: 10px 12px;
      background-color: #f8fafc;
      border-radius: 10px;
      border: 1px solid #e2e8f0;

      .label {
        font-size: 12px;
        color: #64748b;
        font-weight: 600;
      }
    }

    .login-form {
      .role-radio-group {
        width: 100%;
        display: flex;

        :deep(.el-radio-button) {
          flex: 1;
          .el-radio-button__inner {
            width: 100%;
          }
        }
      }

      .form-options {
        display: flex;
        flex-wrap: wrap;
        justify-content: space-between;
        align-items: center;
        gap: 8px;
        margin-bottom: 20px;
      }

      .submit-btn {
        width: 100%;
        height: 44px;
        font-size: 15px;
        font-weight: 600;
        border-radius: 10px;
      }

      .screen-link-box {
        margin-top: 18px;
        text-align: center;
      }
    }
  }
}

/* 响应式：平板 / 高缩放比 / 手机端流畅上下流式排版，绝不裁切 */
@media (max-width: 960px) {
  .login-wrapper {
    flex-direction: column;
  }

  .brand-panel {
    flex: none;
    padding: 24px 20px;
    gap: 18px;

    .brand-illustration {
      .clinic-badge {
        display: none;
      }
      .brand-desc {
        margin-bottom: 16px;
      }
    }
  }

  .form-panel {
    flex: 1;
    padding: 20px 16px 32px;
  }
}
</style>
