<template>
  <div class="sidebar-container" :class="{ 'is-collapsed': isCollapse }">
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
        background-color="#0F172A"
        text-color="#94A3B8"
        active-text-color="#FFFFFF"
        router
        class="sidebar-menu"
      >
        <!-- 医护工作台分组 -->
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

    <!-- 底部区域：Linear/Notion 风格工作空间角色切换器 + 大屏入口 -->
    <div class="sidebar-bottom-actions">
      <!-- 角色工作空间切换胶囊 (点击向上展开浮层) -->
      <el-popover
        placement="top-start"
        :width="220"
        trigger="click"
        popper-class="workspace-switcher-popover"
      >
        <template #reference>
          <div class="workspace-capsule" :title="isCollapse ? currentWorkspace.label : ''">
            <span class="ws-emoji">{{ currentWorkspace.emoji }}</span>
            <div class="ws-meta" v-show="!isCollapse">
              <span class="ws-title">{{ currentWorkspace.name }}</span>
              <span class="ws-sub">{{ currentWorkspace.roleName }}</span>
            </div>
            <el-icon v-show="!isCollapse" class="switch-arrow"><ArrowUp /></el-icon>
          </div>
        </template>

        <div class="workspace-popup-menu">
          <div class="popup-title">切换工作空间 / 角色</div>
          <div
            v-for="ws in workspaces"
            :key="ws.role"
            class="ws-option-item"
            :class="{ active: currentRole === ws.role }"
            @click="switchWorkspace(ws)"
          >
            <span class="item-emoji">{{ ws.emoji }}</span>
            <div class="item-info">
              <span class="item-name">{{ ws.name }}</span>
              <span class="item-role">{{ ws.roleName }}</span>
            </div>
            <span v-if="currentRole === ws.role" class="check-icon">✓</span>
          </div>
        </div>
      </el-popover>

      <!-- 打开候诊大屏快捷入口 -->
      <button class="screen-btn-styled" @click="openScreen" :title="isCollapse ? '打开候诊大屏' : ''">
        <el-icon :size="16"><Monitor /></el-icon>
        <span v-show="!isCollapse">打开候诊大屏</span>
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
  ArrowUp
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

defineProps({
  isCollapse: {
    type: Boolean,
    default: false
  }
})

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const activeMenu = computed(() => route.path)

const currentRole = computed(() => (userStore.role || 'nurse').toLowerCase())

const workspaces = [
  {
    role: 'nurse',
    emoji: '🏥',
    name: '前台分诊台',
    roleName: '护士长 李婷婷',
    label: '前台分诊台 · 李婷婷',
    redirect: '/checkin'
  },
  {
    role: 'doctor',
    emoji: '🩺',
    name: '1号内科诊室',
    roleName: '主治 赵建华',
    label: '1号内科诊室 · 赵建华',
    redirect: '/consultation'
  },
  {
    role: 'admin',
    emoji: '📊',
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
  router.push(ws.redirect)
}

const roleGroupTitle = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '前台分诊护士'
    case 'doctor': return '门诊主治兽医'
    case 'admin': return '综合医护'
    default: return '工作台'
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
  background-color: #0F172A;
  display: flex;
  flex-direction: column;
  transition: width 0.28s cubic-bezier(0.16, 1, 0.3, 1);
  width: 216px;
  overflow: hidden;
  user-select: none;

  &.is-collapsed {
    width: 64px;
  }
}

.sidebar-logo {
  height: 58px;
  display: flex;
  align-items: center;
  padding: 0 14px;
  background-color: #020617;
  border-bottom: 1px solid #1E293B;
  overflow: hidden;
}

.menu-scrollbar {
  flex: 1;

  :deep(.el-scrollbar__wrap) {
    overflow-x: hidden;
  }
}

.sidebar-menu {
  border-right: none;
  padding: 6px 0;

  .custom-menu-item {
    height: 42px;
    line-height: 42px;
    margin: 2px 8px;
    border-radius: 7px;
    transition: all 0.18s ease;

    .item-title {
      font-size: 13.5px;
      letter-spacing: 0.2px;
    }

    &:hover {
      background-color: #1E293B !important;
      color: #E2E8F0 !important;
      transform: translateX(2px);
    }

    &.is-active {
      background: linear-gradient(90deg, #0D7A6F 0%, #0A645B 100%) !important;
      color: #FFFFFF !important;
      font-weight: 600;
      box-shadow: 0 2px 8px rgba(13, 122, 111, 0.35);
      position: relative;

      &::before {
        content: '';
        position: absolute;
        left: -8px;
        top: 6px;
        bottom: 6px;
        width: 3.5px;
        background-color: #2DD4BF;
        border-radius: 0 4px 4px 0;
      }
    }
  }
}

.menu-group-title {
  padding: 12px 16px 4px 16px;
  font-size: 11px;
  color: #64748B;
  font-weight: 700;
  letter-spacing: 0.8px;
}

.sidebar-bottom-actions {
  padding: 10px 10px 12px;
  border-top: 1px solid #1E293B;
  background-color: #020617;
  display: flex;
  flex-direction: column;
  gap: 8px;

  .workspace-capsule {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 7px 10px;
    background: #0F172A;
    border: 1px solid #1E293B;
    border-radius: 8px;
    cursor: pointer;
    transition: all 0.2s;

    &:hover {
      background: #1E293B;
      border-color: #0D7A6F;
    }

    .ws-emoji {
      font-size: 16px;
    }

    .ws-meta {
      flex: 1;
      display: flex;
      flex-direction: column;
      line-height: 1.2;

      .ws-title {
        font-size: 12.5px;
        font-weight: 700;
        color: #F8FAFC;
        white-space: nowrap;
      }
      .ws-sub {
        font-size: 10.5px;
        color: #94A3B8;
        white-space: nowrap;
      }
    }

    .switch-arrow {
      color: #64748B;
      font-size: 12px;
    }
  }

  .screen-btn-styled {
    width: 100%;
    height: 36px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    background-color: #0F172A;
    color: #2DD4BF;
    border: 1px solid rgba(45, 212, 191, 0.25);
    border-radius: 6px;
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
      background-color: #1E293B;
      border-color: #2DD4BF;
    }
  }
}
</style>

<style lang="scss">
.workspace-switcher-popover {
  background: #0F172A !important;
  border: 1px solid #334155 !important;
  padding: 8px !important;
  border-radius: 10px !important;
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.4) !important;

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
      border-radius: 6px;
      cursor: pointer;
      transition: background 0.15s;

      .item-emoji {
        font-size: 16px;
      }
      .item-info {
        flex: 1;
        display: flex;
        flex-direction: column;
        line-height: 1.2;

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
        color: #2DD4BF;
        font-weight: bold;
      }

      &:hover {
        background: #1E293B;
      }

      &.active {
        background: #134E4A;
        .item-name {
          color: #5EEAD4;
        }
      }
    }
  }
}
</style>
