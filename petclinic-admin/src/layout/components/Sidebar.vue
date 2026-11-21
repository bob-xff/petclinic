<template>
  <div class="sidebar-container" :class="{ 'is-collapsed': isCollapse }">
    <!-- 顶部品牌区域 (带活力宠爪标识) -->
    <div class="sidebar-logo">
      <div class="logo-icon-box">
        <span class="logo-emoji">🐾</span>
      </div>
      <div class="logo-text-group" v-show="!isCollapse">
        <span class="logo-title">小萌兽宠物门诊</span>
        <span class="logo-sub">智慧门诊协同平台</span>
      </div>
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

    <!-- 底部大屏快捷启动入口 -->
    <div class="sidebar-footer" v-show="!isCollapse">
      <button class="screen-btn-styled" @click="openScreen">
        <el-icon :size="16"><Monitor /></el-icon>
        <span>打开候诊大屏</span>
        <span class="live-dot" />
      </button>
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
    case 'nurse': return '前台分诊护士'
    case 'doctor': return '门诊主治兽医'
    case 'admin': return '综合医护'
    default: return '工作台'
  }
})

// 所有医护工作台菜单项定义（带角色控制）
const allClinicMenuItems = [
  { index: '/dashboard', icon: Odometer, title: '首页工作台', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/checkin', icon: Ticket, title: '签到分诊台', roles: ['nurse', 'admin'] },
  { index: '/queue', icon: Bell, title: '叫号调度中心', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/consultation', icon: FirstAidKit, title: '接诊工作台', roles: ['doctor', 'admin'] },
  { index: '/billing', icon: Money, title: '门诊收费清算', roles: ['nurse', 'admin'] },
  { index: '/exam-report', icon: Document, title: '检验检查报告', roles: ['nurse', 'doctor', 'admin'] },
  { index: '/customers', icon: User, title: '客户与宠物档案', roles: ['nurse', 'doctor', 'admin'] }
]

// 运营管理菜单项（仅 admin）
const allAdminMenuItems = [
  { index: '/admin/dashboard', icon: DataAnalysis, title: '院长经营看板', roles: ['admin'] },
  { index: '/admin/schedule', icon: Calendar, title: '周排班与号源', roles: ['admin'] },
  { index: '/admin/department', icon: OfficeBuilding, title: '科室与兽医师', roles: ['admin'] },
  { index: '/admin/drugs', icon: Box, title: '药品价格字典', roles: ['admin'] },
  { index: '/admin/reviews', icon: ChatLineSquare, title: '就诊评价审核', roles: ['admin'] }
]

// 根据角色过滤可见菜单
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
  height: 60px;
  display: flex;
  align-items: center;
  padding: 0 16px;
  background-color: #020617;
  gap: 12px;
  border-bottom: 1px solid #1E293B;

  .logo-icon-box {
    width: 34px;
    height: 34px;
    background: linear-gradient(135deg, #0D9488 0%, #0F766E 100%);
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    box-shadow: 0 2px 8px rgba(13, 148, 136, 0.35);

    .logo-emoji {
      font-size: 20px;
      line-height: 1;
    }
  }

  .logo-text-group {
    display: flex;
    flex-direction: column;
    overflow: hidden;

    .logo-title {
      font-size: 14.5px;
      font-weight: 700;
      color: #FFFFFF;
      white-space: nowrap;
      letter-spacing: 0.3px;
    }

    .logo-sub {
      font-size: 11px;
      color: #0D9488;
      font-weight: 500;
      letter-spacing: 0.2px;
    }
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
  padding: 8px 0;

  .custom-menu-item {
    height: 44px;
    line-height: 44px;
    margin: 3px 10px;
    border-radius: 8px;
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
      background: linear-gradient(90deg, #0D9488 0%, #0F766E 100%) !important;
      color: #FFFFFF !important;
      font-weight: 600;
      box-shadow: 0 2px 10px rgba(13, 148, 136, 0.3);
      position: relative;

      &::before {
        content: '';
        position: absolute;
        left: -10px;
        top: 6px;
        bottom: 6px;
        width: 4px;
        background-color: #2DD4BF;
        border-radius: 0 4px 4px 0;
      }
    }
  }
}

.menu-group-title {
  padding: 14px 18px 6px 18px;
  font-size: 11px;
  color: #64748B;
  font-weight: 700;
  letter-spacing: 0.8px;
  display: flex;
  align-items: center;
}

.sidebar-footer {
  padding: 12px 14px;
  border-top: 1px solid #1E293B;
  background-color: #020617;

  .screen-btn-styled {
    width: 100%;
    height: 38px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    background-color: #0F172A;
    color: #2DD4BF;
    border: 1px solid rgba(45, 212, 191, 0.25);
    border-radius: 6px;
    font-size: 13px;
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
      box-shadow: 0 0 12px rgba(45, 212, 191, 0.2);
    }
  }
}
</style>
