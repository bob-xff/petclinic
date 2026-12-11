<template>
  <header class="navbar-container">
    <div class="navbar-left">
      <button
        type="button"
        class="collapse-btn"
        :title="isMobile ? '打开导航菜单' : (isCollapse ? '展开侧栏' : '收起侧栏')"
        @click="$emit('toggle-collapse')"
      >
        <el-icon :size="18">
          <Menu v-if="isMobile" />
          <Expand v-else-if="isCollapse" />
          <Fold v-else />
        </el-icon>
      </button>

      <el-breadcrumb separator="/" class="custom-breadcrumb">
        <el-breadcrumb-item :to="{ path: '/dashboard' }">工作台</el-breadcrumb-item>
        <el-breadcrumb-item v-if="currentTitle && currentTitle !== '首页工作台'">
          {{ currentTitle }}
        </el-breadcrumb-item>
      </el-breadcrumb>

      <div class="clinic-status-badge">
        <span class="pulse-dot green" />
        <span class="status-text">{{ currentClinicRoomText }}</span>
      </div>
    </div>

    <div class="navbar-right">
      <button type="button" class="global-search-trigger" @click="openCommandPalette">
        <el-icon :size="14" class="search-icon"><Search /></el-icon>
        <span class="search-text">快速检索手机号 / 宠物名 / 病历...</span>
        <span class="kbd-shortcut">Ctrl+K</span>
      </button>

      <button type="button" class="screen-quick-btn" @click="openScreen" title="在新标签页打开候诊大屏">
        <el-icon :size="15"><Monitor /></el-icon>
        <span class="btn-label">候诊大屏</span>
      </button>

      <el-tooltip content="排队叫号中枢：全双工实时同步通道已就绪" placement="bottom">
        <div class="ws-badge">
          <span class="status-pulse online" />
          <span class="status-label">WS 实时</span>
        </div>
      </el-tooltip>

      <div class="role-badge" :class="currentRole">
        <el-icon :size="13"><component :is="roleIcon" /></el-icon>
        <span class="role-text">{{ roleName }}</span>
      </div>

      <el-dropdown trigger="click" @command="handleCommand">
        <div class="user-profile">
          <el-avatar :size="30" class="user-avatar">
            {{ userStore.userName?.charAt(0) || '医' }}
          </el-avatar>
          <span class="user-name">{{ userStore.userName }}</span>
          <el-icon><CaretBottom /></el-icon>
        </div>

        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="screen">
              <el-icon><Monitor /></el-icon>打开候诊叫号大屏
            </el-dropdown-item>
            <el-dropdown-item command="password" divided>
              <el-icon><Lock /></el-icon>修改登录密码
            </el-dropdown-item>
            <el-dropdown-item command="logout-all">
              <el-icon><CircleClose /></el-icon>下线全部活跃设备
            </el-dropdown-item>
            <el-dropdown-item command="logout" divided class="text-danger">
              <el-icon><SwitchButton /></el-icon>退出当前登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>

    <CommandPalette ref="commandPaletteRef" />

    <el-dialog
      v-model="pwdDialogVisible"
      title="账号安全 · 修改登录密码"
      width="420px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-form :model="pwdForm" label-width="88px" @submit.prevent>
        <el-form-item label="当前密码">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="至少 6 位字符" />
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdSubmitting" @click="submitChangePassword">确认修改并重登</el-button>
      </template>
    </el-dialog>
  </header>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { updatePassword } from '@/api/auth'
import CommandPalette from '@/components/layout/CommandPalette.vue'
import {
  Fold,
  Expand,
  Menu,
  Search,
  CaretBottom,
  Monitor,
  SwitchButton,
  FirstAidKit,
  Ticket,
  DataAnalysis,
  Lock,
  CircleClose
} from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'

defineProps({
  isCollapse: {
    type: Boolean,
    default: false
  },
  isMobile: {
    type: Boolean,
    default: false
  }
})

defineEmits(['toggle-collapse'])

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const commandPaletteRef = ref(null)
const pwdDialogVisible = ref(false)
const pwdSubmitting = ref(false)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const currentTitle = computed(() => route.meta?.title || '')
const currentRole = computed(() => (userStore.role || 'nurse').toLowerCase())

const roleName = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '前台护士'
    case 'doctor': return '门诊兽医'
    case 'admin': return '院长管理'
    default: return '医护人员'
  }
})

const roleIcon = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return Ticket
    case 'doctor': return FirstAidKit
    default: return DataAnalysis
  }
})

const currentClinicRoomText = computed(() => {
  switch (currentRole.value) {
    case 'doctor': return '1号内科诊室 · 接诊中'
    case 'nurse': return '分诊调度台 · 运行正常'
    case 'admin': return '医院运营中台 · 全局监控'
    default: return '小萌宠门诊 · 门诊运行中'
  }
})

const openCommandPalette = () => {
  commandPaletteRef.value?.open()
}

const openScreen = () => {
  window.open('/screen', '_blank')
}

const submitChangePassword = async () => {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    ElMessage.warning('请完整填写当前密码和新密码')
    return
  }
  if (pwdForm.newPassword.length < 6) {
    ElMessage.warning('新密码长度至少为 6 位')
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  pwdSubmitting.value = true
  try {
    await updatePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    pwdDialogVisible.value = false
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    userStore.resetState()
    ElMessage.success('密码修改成功，所有历史令牌已失效，请使用新密码登录')
    router.push('/login')
  } catch (e) {
    ElMessage.error(e?.message || '修改密码失败')
  } finally {
    pwdSubmitting.value = false
  }
}

const handleCommand = (command) => {
  switch (command) {
    case 'screen':
      openScreen()
      break
    case 'password':
      pwdForm.oldPassword = ''
      pwdForm.newPassword = ''
      pwdForm.confirmPassword = ''
      pwdDialogVisible.value = true
      break
    case 'logout-all':
      ElMessageBox.confirm('确认注销该账号在所有浏览器/设备上的登录会话吗？', '全端安全下线', {
        confirmButtonText: '确认下线',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        await userStore.logoutAll()
        ElMessage.success('已吊销全部设备会话，请重新登录')
        router.push('/login')
      }).catch(() => {})
      break
    case 'logout':
      ElMessageBox.confirm('确定要退出当前医护登录状态吗？', '安全登出提示', {
        confirmButtonText: '退出登录',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        await userStore.logout()
        ElMessage.success('已安全退出')
        router.push('/login')
      }).catch(() => {})
      break
  }
}
</script>

<style scoped lang="scss">
.navbar-container {
  position: sticky;
  top: 10px;
  z-index: 25;
  margin: 10px var(--mp-space-page-x, 20px) 0;
  height: var(--mp-header-h, 56px);
  padding: 0 14px;
  background: var(--mp-aura-glass, rgba(255, 255, 255, 0.82));
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border: 1px solid var(--mp-aura-border, rgba(15, 23, 42, 0.08));
  border-radius: 14px;
  box-shadow: 0 4px 18px rgba(15, 23, 42, 0.04);
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;

  .collapse-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 34px;
    height: 34px;
    border-radius: 9px;
    border: 1px solid transparent;
    background: transparent;
    cursor: pointer;
    color: #475569;
    flex-shrink: 0;
    transition: all 0.2s;

    &:hover {
      background-color: #E6F4F1;
      border-color: rgba(13, 122, 111, 0.2);
      color: #0D7A6F;
    }
  }

  .custom-breadcrumb {
    font-size: 13.5px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .clinic-status-badge {
    display: flex;
    align-items: center;
    gap: 6px;
    background-color: rgba(13, 122, 111, 0.08);
    border: 1px solid rgba(13, 122, 111, 0.18);
    color: #0D7A6F;
    padding: 4px 10px;
    border-radius: 9999px;
    font-size: 12px;
    font-weight: 600;
    white-space: nowrap;

    .pulse-dot {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: #059669;
      box-shadow: 0 0 6px rgba(5, 150, 105, 0.6);
    }
  }
}

.navbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;

  .global-search-trigger {
    display: flex;
    align-items: center;
    gap: 8px;
    background: rgba(248, 250, 252, 0.9);
    border: 1px solid #E2E8F0;
    border-radius: 9px;
    padding: 6px 10px;
    cursor: pointer;
    transition: all 0.2s;
    width: clamp(160px, 18vw, 250px);
    min-width: 0;

    &:hover {
      border-color: #0D7A6F;
      background: #FFFFFF;
      box-shadow: 0 2px 8px rgba(13, 122, 111, 0.08);
    }

    .search-icon {
      color: #64748B;
      flex-shrink: 0;
    }
    .search-text {
      font-size: 12.5px;
      color: #94A3B8;
      flex: 1;
      text-align: left;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .kbd-shortcut {
      background: #F1F5F9;
      border: 1px solid #CBD5E1;
      color: #64748B;
      font-size: 10px;
      padding: 1px 5px;
      border-radius: 4px;
      font-weight: 600;
      font-family: monospace;
      flex-shrink: 0;
    }
  }

  .screen-quick-btn {
    display: flex;
    align-items: center;
    gap: 5px;
    background: rgba(13, 122, 111, 0.08);
    border: 1px solid rgba(13, 122, 111, 0.25);
    color: #0D7A6F;
    font-size: 12px;
    font-weight: 600;
    padding: 6px 10px;
    border-radius: 8px;
    cursor: pointer;
    white-space: nowrap;
    transition: all 0.15s;

    &:hover {
      background: #0D7A6F;
      color: #FFFFFF;
    }
  }

  .ws-badge {
    display: flex;
    align-items: center;
    gap: 5px;
    padding: 5px 8px;
    background-color: #F8FAFC;
    border: 1px solid #E2E8F0;
    border-radius: 8px;
    font-size: 11.5px;
    font-weight: 500;
    color: #475569;
    white-space: nowrap;

    .status-pulse {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background-color: #10B981;
      box-shadow: 0 0 6px #10B981;
    }
  }

  .role-badge {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 5px 9px;
    border-radius: 8px;
    font-size: 12px;
    font-weight: 600;
    white-space: nowrap;

    &.nurse {
      background-color: #ECFDF5;
      color: #059669;
      border: 1px solid #A7F3D0;
    }
    &.doctor {
      background-color: #E6F4F1;
      color: #0D7A6F;
      border: 1px solid #A7D7D2;
    }
    &.admin {
      background-color: #FFFBEB;
      color: #D97706;
      border: 1px solid #FDE68A;
    }
  }

  .user-profile {
    display: flex;
    align-items: center;
    gap: 6px;
    cursor: pointer;
    padding: 3px 6px;
    border-radius: 8px;
    transition: background-color 0.2s;

    &:hover {
      background-color: #F1F5F9;
    }

    .user-avatar {
      background: var(--mp-brand-grad);
      color: #FFFFFF;
      font-weight: 700;
      font-size: 13px;
      flex-shrink: 0;
    }

    .user-name {
      font-size: 13px;
      font-weight: 600;
      color: #0F172A;
      max-width: 110px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

/* 响应式断层：确保 1280 缩放、平板、手机端零挤压零横向溢出 */
@media (max-width: 1260px) {
  .navbar-left .clinic-status-badge {
    display: none;
  }
  .navbar-right .global-search-trigger {
    width: 165px;
    .kbd-shortcut {
      display: none;
    }
  }
}

@media (max-width: 960px) {
  .navbar-container {
    top: 0;
    margin: 0;
    border-radius: 0;
    border-left: none;
    border-right: none;
    border-top: none;
  }
  .navbar-right {
    .ws-badge .status-label {
      display: none;
    }
    .global-search-trigger {
      width: auto;
      padding: 6px 9px;
      .search-text {
        display: none;
      }
    }
  }
}

@media (max-width: 640px) {
  .navbar-container {
    padding: 0 10px;
  }
  .navbar-left .custom-breadcrumb {
    font-size: 13px;
  }
  .navbar-right {
    gap: 6px;
    .screen-quick-btn .btn-label,
    .role-badge,
    .user-profile .user-name {
      display: none;
    }
  }
}
</style>
