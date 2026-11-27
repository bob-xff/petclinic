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
  height: 100vh;
  width: 100vw;
  overflow: hidden;
}

// 左侧品牌区
.brand-panel {
  flex: 1.1;
  background: linear-gradient(135deg, #1e3a8a 0%, #0d9488 100%);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 48px 56px;
  color: #ffffff;
  position: relative;

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: radial-gradient(circle at 20% 30%, rgba(255, 255, 255, 0.1) 0%, transparent 60%);
    pointer-events: none;
  }

  .brand-header {
    display: flex;
    align-items: center;
    gap: 12px;

    .brand-logo {
      font-size: 32px;
    }

    .brand-title {
      font-size: 24px;
      font-weight: 700;
      letter-spacing: 1px;
      margin: 0;
    }
  }

  .brand-illustration {
    max-width: 520px;

    .clinic-badge {
      width: 76px;
      height: 76px;
      border-radius: 18px;
      background: rgba(255, 255, 255, 0.15);
      backdrop-filter: blur(10px);
      display: flex;
      align-items: center;
      justify-content: center;
      margin-bottom: 24px;
      border: 1px solid rgba(255, 255, 255, 0.3);
    }

    h2 {
      font-size: 32px;
      font-weight: 700;
      line-height: 1.3;
      margin-bottom: 16px;
    }

    .brand-desc {
      font-size: 15px;
      line-height: 1.7;
      color: #e0f2fe;
      margin-bottom: 32px;
    }

    .feature-tags {
      display: flex;
      flex-direction: column;
      gap: 12px;

      .tag-item {
        display: flex;
        align-items: center;
        gap: 10px;
        font-size: 14px;
        color: #f0fdfa;

        .el-icon {
          color: #34d399;
          font-weight: bold;
        }
      }
    }
  }

  .brand-footer {
    font-size: 12px;
    color: #93c5fd;
  }
}

// 右侧表单区
.form-panel {
  flex: 1;
  background-color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;

  .form-card {
    width: 100%;
    max-width: 420px;

    .login-header {
      margin-bottom: 24px;

      h2 {
        font-size: 24px;
        font-weight: 700;
        color: #0f172a;
        margin-bottom: 8px;
      }

      .sub-title {
        font-size: 14px;
        color: #64748b;
        margin: 0;
      }
    }

    .quick-roles {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 20px;
      padding: 10px 12px;
      background-color: #f8fafc;
      border-radius: 6px;
      border: 1px solid #e2e8f0;

      .label {
        font-size: 12px;
        color: #64748b;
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
        justify-content: space-between;
        align-items: center;
        margin-bottom: 22px;
      }

      .submit-btn {
        width: 100%;
        height: 44px;
        font-size: 15px;
        font-weight: 600;
        border-radius: 6px;
      }

      .screen-link-box {
        margin-top: 20px;
        text-align: center;
      }
    }
  }
}
</style>
