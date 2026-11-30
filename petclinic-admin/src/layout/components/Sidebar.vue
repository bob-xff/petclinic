<template>
  <div class="sidebar-container" :class="{ 'is-collapsed': isCollapse, 'is-drawer': isDrawer }">
    <!-- 顶部品牌区域 -->
    <div class="sidebar-logo">
      <BrandLogo :variant="isCollapse ? 'icon' : 'dark'" size="small" />
    </div>

    <!-- 侧栏导航菜单 -->
    <el-scrollbar class="menu-scrollbar">
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        background-color="transparent"
        text-color="#94A3B8"
        active-text-color="#FFFFFF"
        router
        class="sidebar-menu"
        @select="handleMenuSelect"
      >
        <div class="menu-group-title" v-show="!isCollapse && clinicMenuItems.length > 0">
          <span>{{ roleGroupTitle }}</span>
        </div>

        <el-menu-item
          v-for="item in clinicMenuItems"
          :key="item.index"
          :index="item.index"
          class="custom-menu-item"
        >
          <el-icon :size="18"><component :is="item.icon" /></el-icon>
          <template #title>
            <span class="item-title">{{ item.title }}</span>
          </template>
        </el-menu-item>

        <!-- 管理后台分组（仅院长/管理员可见） -->
        <template v-if="adminMenuItems.length > 0">
          <div class="menu-group-title" v-show="!isCollapse">
            <span>运营管理中台</span>
          </div>

          <el-menu-item
            v-for="item in adminMenuItems"
            :key="item.index"
            :index="item.index"
            class="custom-menu-item"
          >
            <el-icon :size="18"><component :is="item.icon" /></el-icon>
            <template #title>
              <span class="item-title">{{ item.title }}</span>
            </template>
          </el-menu-item>
        </template>
      </el-menu>
    </el-scrollbar>

    <!-- 底部区域：工作空间角色切换器 + 候诊大屏直达 -->
    <div class="sidebar-bottom-actions">
      <el-popover
        placement="top-start"
        :width="232"
        trigger="click"
        popper-class="workspace-switcher-popover"
      >
        <template #reference>
          <div class="workspace-capsule" :title="isCollapse ? currentWorkspace.label : ''">
            <span class="ws-icon-badge" :class="currentRole">
              <el-icon :size="15"><component :is="currentWorkspace.icon" /></el-icon>
            </span>
            <div class="ws-meta" v-show="!isCollapse">
              <span class="ws-title">{{ currentWorkspace.name }}</span>
              <span class="ws-sub">{{ currentWorkspace.roleName }}</span>
            </div>
            <el-icon v-show="!isCollapse" class="switch-arrow"><ArrowUp /></el-icon>
          </div>
        </template>

        <div class="workspace-popup-menu">
          <div class="popup-title">切换演示工作空间 / 角色视图</div>
          <div
            v-for="ws in workspaces"
            :key="ws.role"
            class="ws-option-item"
            :class="{ active: currentRole === ws.role }"
            @click="switchWorkspace(ws)"
          >
            <span class="item-icon-box" :class="ws.role">
              <el-icon :size="15"><component :is="ws.icon" /></el-icon>
            </span>
            <div class="item-info">
              <span class="item-name">{{ ws.name }}</span>
              <span class="item-role">{{ ws.roleName }}</span>
            </div>
            <el-icon v-if="currentRole === ws.role" class="check-icon"><Check /></el-icon>
          </div>
        </div>
      </el-popover>

      <button class="screen-btn-styled" @click="openScreen" :title="isCollapse ? '打开候诊大屏' : ''">
        <el-icon :size="16"><Monitor /></el-icon>
        <span v-show="!isCollapse">候诊呼叫大屏</span>
        <span class="live-dot" />
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import BrandLogo from '@/components/medipaw/BrandLogo.vue'
import {
  Odometer,
  Ticket,
  Bell,
  FirstAidKit,
  Money,
  Document,
  User,
  DataAnalysis,
  Calendar,
  OfficeBuilding,
  Box,
  ChatLineSquare,
  Monitor,
  ArrowUp,
  Check
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

defineProps({
  isCollapse: {
    type: Boolean,
    default: false
  },
  isDrawer: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['navigate'])

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const activeMenu = computed(() => route.path)

const currentRole = computed(() => (userStore.role || 'nurse').toLowerCase())

const workspaces = [
  {
    role: 'nurse',
    icon: Ticket,
    name: '前台分诊台',
    roleName: '护士长 李婷婷',
    label: '前台分诊台 · 李婷婷',
    redirect: '/checkin'
  },
  {
    role: 'doctor',
    icon: FirstAidKit,
    name: '1号内科诊室',
    roleName: '主治 赵建华',
    label: '1号内科诊室 · 赵建华',
    redirect: '/consultation'
  },
  {
    role: 'admin',
    icon: DataAnalysis,
    name: '医院经营舱',
    roleName: '院长 张宏远',
    label: '医院经营舱 · 张宏远',
    redirect: '/admin/dashboard'
  }
]

const currentWorkspace = computed(() => {
  return workspaces.find(w => w.role === currentRole.value) || workspaces[0]
})

const switchWorkspace = (ws) => {
  userStore.role = ws.role
  localStorage.setItem('petclinic_role', ws.role)
  if (ws.role === 'nurse') {
    userStore.userInfo = { id: 2, username: 'nurse01', realName: '李婷婷 (前台分诊)', role: 'nurse' }
  } else if (ws.role === 'doctor') {
    userStore.userInfo = { id: 3, username: 'doc_internal', realName: '赵建华 (内科医生)', role: 'doctor' }
  } else {
    userStore.userInfo = { id: 1, username: 'admin', realName: '张宏远 (院长)', role: 'admin' }
  }
  localStorage.setItem('petclinic_user', JSON.stringify(userStore.userInfo))

  ElMessage.success(`工作空间已切换至：${ws.name} (${ws.roleName})`)
  emit('navigate')
  router.push(ws.redirect)
}

const handleMenuSelect = () => {
  emit('navigate')
}

const roleGroupTitle = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '前台分诊护士'
    case 'doctor': return '门诊主治兽医'
    case 'admin': return '综合临床工作台'
    default: return '临床工作台'
  }
})

const allClinicMenuItems = [
  { index: '/dashboard', icon: Odometer, title: '首页工作台', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/checkin', icon: Ticket, title: '签到分诊台', roles: ['nurse', 'admin'] },
  { index: '/queue', icon: Bell, title: '叫号调度中心', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/consultation', icon: FirstAidKit, title: '接诊工作台', roles: ['doctor', 'admin'] },
  { index: '/billing', icon: Money, title: '门诊收费清算', roles: ['nurse', 'admin'] },
  { index: '/exam-report', icon: Document, title: '检验检查报告', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/customers', icon: User, title: '客户与宠物档案', roles: ['nurse', 'doctor', 'admin'] }
]

const allAdminMenuItems = [
  { index: '/admin/dashboard', icon: DataAnalysis, title: '院长经营看板', roles: ['admin'] },
  { index: '/admin/schedule', icon: Calendar, title: '周排班与号源', roles: ['admin'] },
  { index: '/admin/department', icon: OfficeBuilding, title: '科室与兽医师', roles: ['admin'] },
  { index: '/admin/drugs', icon: Box, title: '药品价格字典', roles: ['admin'] },
  { index: '/admin/reviews', icon: ChatLineSquare, title: '就诊评价审核', roles: ['admin'] }
]

const clinicMenuItems = computed(() => {
  const role = currentRole.value
  if (!role) return allClinicMenuItems
  return allClinicMenuItems.filter(item => item.roles.includes(role))
})

const adminMenuItems = computed(() => {
  const role = currentRole.value
  if (!role) return []
  return allAdminMenuItems.filter(item => item.roles.includes(role))
})

const openScreen = () => {
  window.open('/screen', '_blank')
}
</script>

<style scoped lang="scss">
.sidebar-container {
  height: 100%;
  width: 228px;
  background: linear-gradient(180deg, #07191E 0%, #0A1522 65%, #060D16 100%);
  border: 1px solid rgba(45, 212, 191, 0.14);
  border-radius: var(--mp-radius-shell, 18px);
  box-shadow: 0 14px 36px rgba(2, 6, 23, 0.18), inset 0 1px 0 rgba(255, 255, 255, 0.06);
  display: flex;
  flex-direction: column;
  transition: width 0.26s cubic-bezier(0.16, 1, 0.3, 1);
  overflow: hidden;
  user-select: none;

  &.is-collapsed {
    width: 72px;
  }

  &.is-drawer {
    width: 100%;
    border-radius: 0;
    border: none;
    box-shadow: none;
  }
}

.sidebar-logo {
  height: 62px;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  padding: 0 16px;
  background: rgba(255, 255, 255, 0.02);
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
  flex-shrink: 0;
  overflow: hidden;
}

.is-collapsed .sidebar-logo {
  justify-content: center;
  padding: 0;
}

.menu-scrollbar {
  flex: 1;

  :deep(.el-scrollbar__wrap) {
    overflow-x: hidden;
  }
}

.sidebar-menu {
  border-right: none;
  padding: 10px 0;
  width: 100% !important;

  .custom-menu-item {
    height: 42px;
    line-height: 42px;
    margin: 3px 10px;
    padding: 0 12px !important;
    border-radius: 10px;
    transition: all 0.18s ease;

    .item-title {
      font-size: 13.5px;
      letter-spacing: 0.2px;
      font-weight: 500;
    }

    &:hover {
      background-color: rgba(255, 255, 255, 0.07) !important;
      color: #F8FAFC !important;
    }

    &.is-active {
      background: linear-gradient(135deg, rgba(13, 148, 136, 0.92) 0%, rgba(10, 100, 91, 0.96) 100%) !important;
      color: #FFFFFF !important;
      font-weight: 600;
      box-shadow: 0 6px 16px rgba(13, 148, 136, 0.34), inset 0 1px 0 rgba(255, 255, 255, 0.18);
      position: relative;

      &::before {
        content: '';
        position: absolute;
        left: -10px;
        top: 8px;
        bottom: 8px;
        width: 3.5px;
        background-color: #5EEAD4;
        border-radius: 0 4px 4px 0;
      }
    }
  }
}

.is-collapsed .sidebar-menu .custom-menu-item {
  margin: 4px 10px;
  padding: 0 !important;
  justify-content: center;
}

.menu-group-title {
  padding: 12px 18px 4px 18px;
  font-size: 11px;
  color: #64748B;
  font-weight: 700;
  letter-spacing: 0.9px;
  text-transform: uppercase;
}

.sidebar-bottom-actions {
  padding: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
  background: rgba(2, 6, 23, 0.55);
  display: flex;
  flex-direction: column;
  gap: 8px;

  .workspace-capsule {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 10px;
    background: rgba(255, 255, 255, 0.04);
    border: 1px solid rgba(255, 255, 255, 0.08);
    border-radius: 10px;
    cursor: pointer;
    transition: all 0.2s;

    &:hover {
      background: rgba(255, 255, 255, 0.08);
      border-color: rgba(45, 212, 191, 0.45);
    }

    .ws-icon-badge {
      width: 30px;
      height: 30px;
      border-radius: 8px;
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
      color: #5EEAD4;
      background: rgba(13, 148, 136, 0.22);
      border: 1px solid rgba(94, 234, 212, 0.28);

      &.admin {
        color: #FCD34D;
        background: rgba(245, 158, 11, 0.2);
        border-color: rgba(252, 211, 77, 0.28);
      }
    }

    .ws-meta {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
      line-height: 1.25;

      .ws-title {
        font-size: 12.5px;
        font-weight: 700;
        color: #F8FAFC;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
      .ws-sub {
        font-size: 11px;
        color: #94A3B8;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
    }

    .switch-arrow {
      color: #64748B;
      font-size: 12px;
      flex-shrink: 0;
    }
  }

  .screen-btn-styled {
    width: 100%;
    height: 36px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    background: rgba(13, 148, 136, 0.14);
    color: #5EEAD4;
    border: 1px solid rgba(94, 234, 212, 0.25);
    border-radius: 9px;
    font-size: 12.5px;
    font-weight: 600;
    cursor: pointer;
    transition: all 0.2s ease;

    .live-dot {
      width: 6px;
      height: 6px;
      background-color: #10B981;
      border-radius: 50%;
      box-shadow: 0 0 6px #10B981;
    }

    &:hover {
      background: rgba(13, 148, 136, 0.28);
      border-color: #5EEAD4;
      color: #FFFFFF;
    }
  }
}

.is-collapsed .sidebar-bottom-actions .workspace-capsule {
  justify-content: center;
  padding: 6px;
}
</style>

<style lang="scss">
.workspace-switcher-popover {
  background: #0B1926 !important;
  border: 1px solid rgba(94, 234, 212, 0.22) !important;
  padding: 8px !important;
  border-radius: 12px !important;
  box-shadow: 0 14px 32px rgba(2, 6, 23, 0.45) !important;

  .workspace-popup-menu {
    display: flex;
    flex-direction: column;
    gap: 4px;

    .popup-title {
      font-size: 11px;
      font-weight: 700;
      color: #64748B;
      padding: 4px 8px;
    }

    .ws-option-item {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 8px 10px;
      border-radius: 8px;
      cursor: pointer;
      transition: background 0.15s;

      .item-icon-box {
        width: 28px;
        height: 28px;
        border-radius: 7px;
        display: flex;
        align-items: center;
        justify-content: center;
        color: #5EEAD4;
        background: rgba(13, 148, 136, 0.2);

        &.admin {
          color: #FCD34D;
          background: rgba(245, 158, 11, 0.18);
        }
      }

      .item-info {
        flex: 1;
        display: flex;
        flex-direction: column;
        line-height: 1.25;

        .item-name {
          font-size: 13px;
          font-weight: 600;
          color: #F8FAFC;
        }
        .item-role {
          font-size: 11px;
          color: #94A3B8;
        }
      }

      .check-icon {
        color: #5EEAD4;
        font-weight: bold;
      }

      &:hover {
        background: rgba(255, 255, 255, 0.06);
      }

      &.active {
        background: rgba(13, 148, 136, 0.28);
        .item-name {
          color: #5EEAD4;
        }
      }
    }
  }
}
</style>
