<template>
  <div class="navbar-container">
    <div class="navbar-left">
      <!-- 菜单折叠切换按钮 -->
      <div class="collapse-btn" @click="$emit('toggle-collapse')">
        <el-icon :size="18">
          <Fold v-if="!isCollapse" />
          <Expand v-else />
        </el-icon>
      </div>

      <!-- 面包屑导航 -->
      <el-breadcrumb separator="/" class="custom-breadcrumb">
        <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item v-if="currentTitle && currentTitle !== '首页工作台'">
          {{ currentTitle }}
        </el-breadcrumb-item>
      </el-breadcrumb>

      <!-- 诊室运行状态指示胶囊 -->
      <div class="clinic-status-badge">
        <span class="pulse-dot green" />
        <span class="status-text">{{ currentClinicRoomText }}</span>
      </div>
    </div>

    <div class="navbar-right">
      <!-- 全局快捷检索框 (手机号/宠物名/预约码) -->
      <div class="global-search-box">
        <el-input
          v-model="quickSearchKeyword"
          placeholder="手机号 / 宠物名 / 预约码快捷检索..."
          :prefix-icon="Search"
          size="default"
          clearable
          class="search-input"
          @keyup.enter="handleGlobalSearch"
        />
      </div>

      <!-- WebSocket 状态指示 -->
      <div class="ws-badge">
        <el-tooltip
          :content="queueStore.isOnline ? '排队叫号系统：全双工 WebSocket 实时推送已连接' : (queueStore.isDegraded ? '排队叫号系统：网络降级中，每 3 秒自动轮询同步' : '叫号系统：正在尝试建立连接')"
          placement="bottom"
        >
          <div class="status-indicator-box">
            <span
              class="status-pulse"
              :class="{
                online: queueStore.isOnline,
                degraded: queueStore.isDegraded,
                offline: !queueStore.isOnline && !queueStore.isDegraded
              }"
            />
            <span class="status-label">
              {{ queueStore.isOnline ? 'WS 实时' : (queueStore.isDegraded ? '3s 降级轮询' : '连接中') }}
            </span>
          </div>
        </el-tooltip>
      </div>

      <!-- 角色身份胶囊 -->
      <div class="role-badge" :class="currentRole">
        <span>{{ roleEmoji }}</span>
        <span>{{ roleName }}</span>
      </div>

      <!-- 用户下拉菜单 -->
      <el-dropdown trigger="click" @command="handleCommand">
        <div class="user-profile">
          <el-avatar :size="32" :src="userStore.avatar || defaultAvatar" class="user-avatar">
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
            <el-dropdown-item command="logout" divided class="text-danger">
              <el-icon><SwitchButton /></el-icon>退出当前登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { useQueueStore } from '@/store/modules/queue'
import { Fold, Expand, CaretBottom, Monitor, SwitchButton, Search } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'

defineProps({
  isCollapse: {
    type: Boolean,
    default: false
  }
})

defineEmits(['toggle-collapse'])

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const queueStore = useQueueStore()

const quickSearchKeyword = ref('')
const defaultAvatar = 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'

const currentTitle = computed(() => route.meta?.title || '')
const currentRole = computed(() => (userStore.role || '').toLowerCase())

const roleName = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '前台护士'
    case 'doctor': return '门诊兽医'
    case 'admin': return '院长管理'
    default: return '医护人员'
  }
})

const roleEmoji = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '👩‍⚕️'
    case 'doctor': return '👨‍⚕️'
    case 'admin': return '🏥'
    default: return '🐾'
  }
})

const currentClinicRoomText = computed(() => {
  switch (currentRole.value) {
    case 'doctor': return '1号内科诊室 · 接诊中'
    case 'nurse': return '分诊服务台 · 运行正常'
    case 'admin': return '医院运营中台 · 全局监控'
    default: return '小萌兽门诊 · 运行正常'
  }
})

const handleGlobalSearch = () => {
  if (!quickSearchKeyword.value.trim()) return
  router.push({
    path: '/customers',
    query: { keyword: quickSearchKeyword.value.trim() }
  })
}

const handleCommand = (command) => {
  switch (command) {
    case 'screen':
      window.open('/screen', '_blank')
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
  height: 56px;
  background-color: #FFFFFF;
  border-bottom: 1px solid #E2E8F0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 18px;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.04);
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: 16px;

  .collapse-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    border-radius: 6px;
    cursor: pointer;
    color: #475569;
    transition: background-color 0.2s;

    &:hover {
      background-color: #F1F5F9;
      color: #0D9488;
    }
  }

  .custom-breadcrumb {
    font-size: 13.5px;
  }

  .clinic-status-badge {
    display: flex;
    align-items: center;
    gap: 6px;
    background-color: #F0FDFA;
    border: 1px solid #CCFBF1;
    color: #0D9488;
    padding: 3px 10px;
    border-radius: 9999px;
    font-size: 12px;
    font-weight: 600;
  }
}

.navbar-right {
  display: flex;
  align-items: center;
  gap: 14px;

  .global-search-box {
    width: 240px;

    :deep(.el-input__wrapper) {
      border-radius: 20px;
      background-color: #F8FAFC;
      border: 1px solid #E2E8F0;
      box-shadow: none;

      &.is-focus {
        border-color: #0D9488;
        background-color: #FFFFFF;
      }
    }
  }

  .status-indicator-box {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 4px 10px;
    background-color: #F8FAFC;
    border: 1px solid #E2E8F0;
    border-radius: 20px;
    font-size: 12px;
    font-weight: 500;
    color: #475569;

    .status-pulse {
      width: 7px;
      height: 7px;
      border-radius: 50%;

      &.online {
        background-color: #10B981;
        box-shadow: 0 0 6px #10B981;
      }

      &.degraded {
        background-color: #F59E0B;
        box-shadow: 0 0 6px #F59E0B;
      }

      &.offline {
        background-color: #EF4444;
      }
    }
  }

  .role-badge {
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 3px 10px;
    border-radius: 12px;
    font-size: 12px;
    font-weight: 600;

    &.nurse {
      background-color: #ECFDF5;
      color: #059669;
      border: 1px solid #A7F3D0;
    }

    &.doctor {
      background-color: #F0FDFA;
      color: #0D9488;
      border: 1px solid #99F6E4;
    }

    &.admin {
      background-color: #EFF6FF;
      color: #2563EB;
      border: 1px solid #BFDBFE;
    }
  }

  .user-profile {
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;
    padding: 4px 8px;
    border-radius: 6px;
    transition: background-color 0.2s;

    &:hover {
      background-color: #F1F5F9;
    }

    .user-avatar {
      background-color: #0D9488;
      color: #FFFFFF;
      font-weight: 600;
      font-size: 14px;
    }

    .user-name {
      font-size: 13.5px;
      font-weight: 600;
      color: #0F172A;
    }
  }
}
</style>
