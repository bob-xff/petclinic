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
        <el-breadcrumb-item :to="{ path: '/dashboard' }">工作台</el-breadcrumb-item>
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
      <!-- 全局极速指令搜索条 (Ctrl+K) -->
      <div class="global-search-trigger" @click="openCommandPalette">
        <span class="search-icon">🔍</span>
        <span class="search-text">快速检索手机号 / 宠物名 / 病历...</span>
        <span class="kbd-shortcut">Ctrl+K</span>
      </div>

      <!-- 大屏快捷直达按钮 -->
      <button class="screen-quick-btn" @click="openScreen">
        <el-icon :size="15"><Monitor /></el-icon>
        <span>候诊大屏</span>
      </button>

      <!-- WebSocket 状态指示 -->
      <div class="ws-badge">
        <el-tooltip
          content="排队叫号中枢：全双工实时同步通道已就绪"
          placement="bottom"
        >
          <div class="status-indicator-box">
            <span class="status-pulse online" />
            <span class="status-label">WS 实时</span>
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
          <el-avatar :size="32" class="user-avatar">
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

    <!-- Command Palette 弹窗 -->
    <CommandPalette ref="commandPaletteRef" />
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import CommandPalette from '@/components/layout/CommandPalette.vue'
import { Fold, Expand, CaretBottom, Monitor, SwitchButton } from '@element-plus/icons-vue'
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
const commandPaletteRef = ref(null)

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

const roleEmoji = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '🧑‍⚕️'
    case 'doctor': return '🩺'
    case 'admin': return '📊'
    default: return '🐾'
  }
})

const currentClinicRoomText = computed(() => {
  switch (currentRole.value) {
    case 'doctor': return '1号内科诊室 · 接诊中 | 候诊 4 位'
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

const handleCommand = (command) => {
  switch (command) {
    case 'screen':
      openScreen()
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
  height: 52px;
  background-color: #FFFFFF;
  border-bottom: 1px solid #E5E7EB;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 16px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.03);
}

.navbar-left {
  display: flex;
  align-items: center;
  gap: 14px;

  .collapse-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    border-radius: 6px;
    cursor: pointer;
    color: #475569;
    transition: all 0.2s;

    &:hover {
      background-color: #F1F5F9;
      color: #0D7A6F;
    }
  }

  .custom-breadcrumb {
    font-size: 13.5px;
  }

  .clinic-status-badge {
    display: flex;
    align-items: center;
    gap: 6px;
    background-color: #E6F4F1;
    border: 1px solid #C5E5E2;
    color: #0D7A6F;
    padding: 3px 10px;
    border-radius: 9999px;
    font-size: 12px;
    font-weight: 600;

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
  gap: 12px;

  .global-search-trigger {
    display: flex;
    align-items: center;
    gap: 8px;
    background: #F8FAFC;
    border: 1px solid #E2E8F0;
    border-radius: 8px;
    padding: 6px 12px;
    cursor: pointer;
    transition: all 0.2s;
    min-width: 250px;

    &:hover {
      border-color: #0D7A6F;
      background: #FFFFFF;
      box-shadow: 0 2px 6px rgba(13, 122, 111, 0.08);
    }

    .search-icon {
      font-size: 13px;
    }
    .search-text {
      font-size: 12.5px;
      color: #94A3B8;
      flex: 1;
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
    }
  }

  .screen-quick-btn {
    display: flex;
    align-items: center;
    gap: 5px;
    background: #F0FDF9;
    border: 1px solid #A7D7D2;
    color: #0D7A6F;
    font-size: 12px;
    font-weight: 600;
    padding: 5px 10px;
    border-radius: 6px;
    cursor: pointer;
    transition: all 0.15s;

    &:hover {
      background: #0D7A6F;
      color: #FFFFFF;
    }
  }

  .status-indicator-box {
    display: flex;
    align-items: center;
    gap: 5px;
    padding: 4px 8px;
    background-color: #F8FAFC;
    border: 1px solid #E2E8F0;
    border-radius: 6px;
    font-size: 11.5px;
    font-weight: 500;
    color: #475569;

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
    padding: 3px 8px;
    border-radius: 6px;
    font-size: 12px;
    font-weight: 600;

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
    border-radius: 6px;
    transition: background-color 0.2s;

    &:hover {
      background-color: #F1F5F9;
    }

    .user-avatar {
      background-color: #0D7A6F;
      color: #FFFFFF;
      font-weight: 700;
      font-size: 13px;
    }

    .user-name {
      font-size: 13px;
      font-weight: 600;
      color: #0F172A;
    }
  }
}
</style>
