<template>
  <div class="sidebar-container" :class="{ 'is-collapsed': isCollapse }">
    <!-- 顶部品牌区域 -->
    <div class="sidebar-logo">
      <div class="logo-icon">🐾</div>
      <span class="logo-title" v-show="!isCollapse">小萌兽宠物门诊</span>
    </div>

    <!-- 侧栏导航菜单 -->
    <el-scrollbar class="menu-scrollbar">
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        background-color="#0f172a"
        text-color="#94a3b8"
        active-text-color="#ffffff"
        router
        class="sidebar-menu"
      >
        <!-- 医护工作台分组 -->
        <div class="menu-group-title" v-show="!isCollapse && clinicMenuItems.length > 0">
          {{ roleGroupTitle }}
        </div>

        <el-menu-item
          v-for="item in clinicMenuItems"
          :key="item.index"
          :index="item.index"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>{{ item.title }}</template>
        </el-menu-item>

        <!-- 管理后台分组（仅院长/管理员可见） -->
        <template v-if="adminMenuItems.length > 0">
          <div class="menu-group-title" v-show="!isCollapse">运营管理</div>

          <el-menu-item
            v-for="item in adminMenuItems"
            :key="item.index"
            :index="item.index"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <template #title>{{ item.title }}</template>
          </el-menu-item>
        </template>
      </el-menu>
    </el-scrollbar>

    <!-- 底部大屏快捷启动入口 -->
    <div class="sidebar-footer" v-show="!isCollapse">
      <el-button
        type="primary"
        plain
        class="screen-btn"
        :icon="Monitor"
        @click="openScreen"
      >
        打开候诊大屏
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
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
  Monitor
} from '@element-plus/icons-vue'

defineProps({
  isCollapse: {
    type: Boolean,
    default: false
  }
})

const route = useRoute()
const userStore = useUserStore()
const activeMenu = computed(() => route.path)

// 当前用户角色
const currentRole = computed(() => (userStore.role || '').toLowerCase())

// 角色对应的工作台分组标题
const roleGroupTitle = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '前台护士工作台'
    case 'doctor': return '门诊医生工作台'
    case 'admin': return '医护工作台'
    default: return '工作台'
  }
})

// 所有医护工作台菜单项定义（带角色控制）
const allClinicMenuItems = [
  { index: '/dashboard', icon: Odometer, title: '首页工作台', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/checkin', icon: Ticket, title: '签到分诊', roles: ['nurse', 'admin'] },
  { index: '/queue', icon: Bell, title: '叫号调度', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/consultation', icon: FirstAidKit, title: '接诊工作台', roles: ['doctor', 'admin'] },
  { index: '/billing', icon: Money, title: '收费管理', roles: ['nurse', 'admin'] },
  { index: '/exam-report', icon: Document, title: '检验报告', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/customers', icon: User, title: '客户档案', roles: ['nurse', 'doctor', 'admin'] }
]

// 运营管理菜单项（仅 admin）
const allAdminMenuItems = [
  { index: '/admin/dashboard', icon: DataAnalysis, title: '经营看板', roles: ['admin'] },
  { index: '/admin/schedule', icon: Calendar, title: '排班管理', roles: ['admin'] },
  { index: '/admin/department', icon: OfficeBuilding, title: '科室医生', roles: ['admin'] },
  { index: '/admin/drugs', icon: Box, title: '药品字典', roles: ['admin'] },
  { index: '/admin/reviews', icon: ChatLineSquare, title: '评价管理', roles: ['admin'] }
]

// 根据角色过滤可见菜单
const clinicMenuItems = computed(() => {
  const role = currentRole.value
  if (!role) return allClinicMenuItems // 未登录时显示全部（路由守卫会拦截）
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
  background-color: #0f172a;
  display: flex;
  flex-direction: column;
  transition: width 0.28s;
  width: 220px;
  overflow: hidden;

  &.is-collapsed {
    width: 64px;
  }
}

.sidebar-logo {
  height: 56px;
  display: flex;
  align-items: center;
  padding: 0 16px;
  background-color: #020617;
  gap: 10px;
  border-bottom: 1px solid #1e293b;

  .logo-icon {
    font-size: 24px;
    flex-shrink: 0;
  }

  .logo-title {
    font-size: 15px;
    font-weight: 700;
    color: #ffffff;
    white-space: nowrap;
    letter-spacing: 0.5px;
  }
}

.menu-scrollbar {
  flex: 1;

  :deep(.el-scrollbar__wrap) {
    overflow-x: hidden;
  }
}

.sidebar-menu {
  border-right: none;

  .el-menu-item {
    height: 48px;
    line-height: 48px;
    margin: 4px 8px;
    border-radius: 6px;

    &:hover {
      background-color: #1e293b !important;
      color: #ffffff !important;
    }

    &.is-active {
      background-color: #2563eb !important;
      color: #ffffff !important;
      font-weight: 600;
    }
  }
}

.menu-group-title {
  padding: 12px 18px 4px 18px;
  font-size: 11px;
  color: #64748b;
  text-transform: uppercase;
  font-weight: 700;
  letter-spacing: 1px;
}

.sidebar-footer {
  padding: 12px 14px;
  border-top: 1px solid #1e293b;
  background-color: #020617;

  .screen-btn {
    width: 100%;
  }
}
</style>
