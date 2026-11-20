<template>
  <div class="navbar-container">
    <div class="navbar-left">
      <!-- 菜单折叠切换按钮 -->
      <div class="collapse-btn" @click="$emit('toggle-collapse')">
        <el-icon :size="20">
          <Fold v-if="!isCollapse" />
          <Expand v-else />
        </el-icon>
      </div>

      <!-- 面包屑导航 -->
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item v-if="currentTitle && currentTitle !== '首页工作台'">
          {{ currentTitle }}
        </el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <div class="navbar-right">
      <!-- WebSocket 状态指示 -->
      <div class="ws-badge">
        <el-tooltip
          :content="queueStore.isOnline ? '叫号系统：实时 WebSocket 连通' : (queueStore.isDegraded ? '叫号系统：降级 3秒轮询' : '叫号系统：连接中')"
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

      <!-- 角色标签 -->
      <el-tag :type="roleTagType" size="small" effect="light" class="role-tag">
        {{ roleName }}
      </el-tag>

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
            <el-dropdown-item command="profile">
              <el-icon><User /></el-icon>个人档案
            </el-dropdown-item>
            <el-dropdown-item command="screen" divided>
              <el-icon><Monitor /></el-icon>候诊大屏
            </el-dropdown-item>
            <el-dropdown-item command="logout" divided class="text-danger">
              <el-icon><SwitchButton /></el-icon>退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { useQueueStore } from '@/store/modules/queue'
import { Fold, Expand, CaretBottom, User, Monitor, SwitchButton } from '@element-plus/icons-vue'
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

const defaultAvatar = 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'

const currentTitle = computed(() => route.meta?.title || '')

const roleName = computed(() => {
  const role = (userStore.role || '').toLowerCase()
  if (role === 'admin') return '院长 / 管理员'
  if (role === 'doctor') return '门诊兽医'
  if (role === 'nurse') return '前台 / 护士'
  return '医护人员'
})

const roleTagType = computed(() => {
  const role = (userStore.role || '').toLowerCase()
  if (role === 'admin') return 'danger'
  if (role === 'doctor') return 'primary'
  if (role === 'nurse') return 'success'
  return 'info'
})

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出当前工作台吗？', '提示', {
      confirmButtonText: '确定退出',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(async () => {
      await userStore.logout()
      ElMessage.success('已安全退出')
      router.push('/login')
    }).catch(() => {})
  } else if (command === 'screen') {
    window.open('/screen', '_blank')
  } else if (command === 'profile') {
    ElMessage.info(`当前工号：${userStore.userInfo?.id || '001'} | 职位：${roleName.value}`)
  }
}
</script>

<style scoped lang="scss">
.navbar-container {
  height: 56px;
  background-color: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: 16px;

  .collapse-btn {
    cursor: pointer;
    display: flex;
    align-items: center;
    color: #475569;
    padding: 6px;
    border-radius: 6px;

    &:hover {
      background-color: #f1f5f9;
      color: #0f172a;
    }
  }
}

.navbar-right {
  display: flex;
  align-items: center;
  gap: 16px;

  .ws-badge {
    .status-indicator-box {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 12px;
      padding: 4px 10px;
      background-color: #f8fafc;
      border: 1px solid #e2e8f0;
      border-radius: 14px;
      cursor: pointer;

      .status-pulse {
        width: 8px;
        height: 8px;
        border-radius: 50%;

        &.online {
          background-color: #10b981;
          box-shadow: 0 0 0 2px rgba(16, 185, 129, 0.2);
        }

        &.degraded {
          background-color: #f59e0b;
          box-shadow: 0 0 0 2px rgba(245, 158, 11, 0.2);
        }

        &.offline {
          background-color: #ef4444;
        }
      }

      .status-label {
        color: #475569;
        font-weight: 500;
      }
    }
  }

  .role-tag {
    font-weight: 600;
  }

  .user-profile {
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;
    padding: 4px 8px;
    border-radius: 6px;

    &:hover {
      background-color: #f8fafc;
    }

    .user-avatar {
      background-color: #2563eb;
      color: #ffffff;
      font-weight: 600;
    }

    .user-name {
      font-size: 14px;
      font-weight: 500;
      color: #1e293b;
    }
  }
}

.text-danger {
  color: #ef4444;
}
</style>
