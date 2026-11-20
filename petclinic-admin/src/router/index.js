import { createRouter, createWebHistory } from 'vue-router'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

NProgress.configure({ showSpinner: false })

// 路由定义
const routes = [
  // 登录页（无主布局）
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '医护与管理登录', public: true }
  },

  // 公共候诊大屏（独立全屏，免登录）
  {
    path: '/screen',
    name: 'ScreenView',
    component: () => import('@/views/ScreenView.vue'),
    meta: { title: '候诊大厅叫号大屏', public: true }
  },

  // 医护协同与运营管理（带 Layout 侧栏与顶栏）
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      // 1. 首页工作台
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '首页工作台', icon: 'Odometer', roles: ['nurse', 'doctor', 'admin'] }
      },
      // 2. 签到分诊
      {
        path: 'checkin',
        name: 'CheckIn',
        component: () => import('@/views/CheckIn.vue'),
        meta: { title: '签到分诊', icon: 'Ticket', roles: ['nurse', 'admin'] }
      },
      // 3. 叫号调度
      {
        path: 'queue',
        name: 'QueueBoard',
        component: () => import('@/views/QueueBoard.vue'),
        meta: { title: '叫号调度', icon: 'Bell', roles: ['nurse', 'doctor', 'admin'] }
      },
      // 4. 接诊工作台
      {
        path: 'consultation',
        name: 'Consultation',
        component: () => import('@/views/Consultation.vue'),
        meta: { title: '接诊工作台', icon: 'FirstAidKit', roles: ['doctor', 'admin'] }
      },
      // 5. 收费管理
      {
        path: 'billing',
        name: 'Billing',
        component: () => import('@/views/Billing.vue'),
        meta: { title: '收费管理', icon: 'Money', roles: ['nurse', 'admin'] }
      },
      // 6. 检验报告
      {
        path: 'exam-report',
        name: 'ExamReport',
        component: () => import('@/views/ExamReport.vue'),
        meta: { title: '检验报告', icon: 'Document', roles: ['nurse', 'doctor', 'admin'] }
      },
      // 7. 客户档案
      {
        path: 'customers',
        name: 'Customers',
        component: () => import('@/views/Customers.vue'),
        meta: { title: '客户档案', icon: 'User', roles: ['nurse', 'doctor', 'admin'] }
      },

      // 管理后台分组
      // 8. 经营看板
      {
        path: 'admin/dashboard',
        name: 'AdminDashboard',
        component: () => import('@/views/admin/AdminDashboard.vue'),
        meta: { title: '经营看板', icon: 'DataAnalysis', roles: ['admin'] }
      },
      // 9. 排班管理
      {
        path: 'admin/schedule',
        name: 'Schedule',
        component: () => import('@/views/admin/Schedule.vue'),
        meta: { title: '排班管理', icon: 'Calendar', roles: ['admin'] }
      },
      // 10. 科室医生
      {
        path: 'admin/department',
        name: 'Department',
        component: () => import('@/views/admin/Department.vue'),
        meta: { title: '科室医生', icon: 'OfficeBuilding', roles: ['admin'] }
      },
      // 11. 药品字典
      {
        path: 'admin/drugs',
        name: 'Drugs',
        component: () => import('@/views/admin/Drugs.vue'),
        meta: { title: '药品字典', icon: 'Box', roles: ['admin'] }
      },
      // 12. 评价管理
      {
        path: 'admin/reviews',
        name: 'Reviews',
        component: () => import('@/views/admin/Reviews.vue'),
        meta: { title: '评价管理', icon: 'ChatLineSquare', roles: ['admin'] }
      }
    ]
  },

  // 404 重定向
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

// 白名单路径（无需 Token）
const whiteList = ['/login', '/screen']

// 全局路由导航守卫（含角色权限校验）
router.beforeEach((to, from, next) => {
  NProgress.start()

  // 动态修改页面标题
  if (to.meta.title) {
    document.title = `${to.meta.title} - 小萌兽宠物门诊管理系统`
  }

  const token = localStorage.getItem('petclinic_token')

  if (token) {
    if (to.path === '/login') {
      next({ path: '/dashboard' })
      NProgress.done()
    } else {
      // 角色权限校验：检查路由的 meta.roles 是否包含当前用户角色
      const userRole = (localStorage.getItem('petclinic_role') || '').toLowerCase()
      const allowedRoles = to.meta.roles

      if (allowedRoles && allowedRoles.length > 0 && userRole) {
        if (allowedRoles.includes(userRole)) {
          next()
        } else {
          // 无权访问，重定向到首页工作台
          console.warn(`[Router] 角色 "${userRole}" 无权访问 "${to.path}"，已重定向到首页`)
          if (from.path !== '/dashboard') {
            next({ path: '/dashboard', replace: true })
          } else {
            NProgress.done()
          }
        }
      } else {
        next()
      }
    }
  } else {
    // 免登录白名单（如登录页与大厅公共大屏）
    if (whiteList.includes(to.path) || to.meta.public) {
      next()
    } else {
      next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
      NProgress.done()
    }
  }
})

router.afterEach(() => {
  NProgress.done()
})

export default router
