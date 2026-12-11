import { defineStore } from 'pinia'
import { login, logout, logoutAll, getUserInfo } from '@/api/auth'

export const useUserStore = defineStore('user', {
  state: () => {
    let parsedUser = null
    try {
      const userStr = localStorage.getItem('petclinic_user')
      parsedUser = userStr ? JSON.parse(userStr) : null
    } catch (e) {
      console.warn('[UserStore] 本地用户缓存解析失败，已清理:', e)
      localStorage.removeItem('petclinic_user')
    }
    const storedRole = localStorage.getItem('petclinic_role') || (parsedUser?.role ? String(parsedUser.role).toLowerCase() : '')
    return {
      token: localStorage.getItem('petclinic_token') || '',
      userInfo: parsedUser,
      role: storedRole
    }
  },

  getters: {
    isLoggedIn: (state) => !!state.token,
    userName: (state) => state.userInfo?.realName || state.userInfo?.username || '医护人员',
    avatar: (state) => state.userInfo?.avatar || '',
    doctorId: (state) => state.userInfo?.doctorId || null,
    isAdmin: (state) => state.role === 'admin',
    isDoctor: (state) => state.role === 'doctor',
    isNurse: (state) => state.role === 'nurse'
  },

  actions: {
    /**
     * 账号登录
     */
    async login(loginForm) {
      try {
        const res = await login(loginForm)
        const token = res.token || res.accessToken || res
        this.token = token
        localStorage.setItem('petclinic_token', token)

        const userObj = res.userInfo || res
        const normalizedRole = (userObj.role || loginForm.role || '').toLowerCase()
        this.userInfo = userObj
        this.role = normalizedRole
        localStorage.setItem('petclinic_user', JSON.stringify(userObj))
        localStorage.setItem('petclinic_role', normalizedRole)
        return res
      } catch (error) {
        return Promise.reject(error)
      }
    },

    /**
     * 获取用户信息与角色
     */
    async getInfo() {
      try {
        const data = await getUserInfo()
        const normalizedRole = (data.role || '').toLowerCase()
        this.userInfo = data
        this.role = normalizedRole
        localStorage.setItem('petclinic_user', JSON.stringify(data))
        localStorage.setItem('petclinic_role', normalizedRole)
        return data
      } catch (error) {
        return Promise.reject(error)
      }
    },

    /**
     * 退出登录
     */
    async logout() {
      try {
        if (this.token) {
          await logout().catch(() => {})
        }
      } finally {
        this.resetState()
      }
    },

    /**
     * 注销所有设备的活跃登录态
     */
    async logoutAll() {
      try {
        if (this.token) {
          await logoutAll().catch(() => {})
        }
      } finally {
        this.resetState()
      }
    },

    /**
     * 重置清除登录状态
     */
    resetState() {
      this.token = ''
      this.userInfo = null
      this.role = ''
      localStorage.removeItem('petclinic_token')
      localStorage.removeItem('petclinic_user')
      localStorage.removeItem('petclinic_role')
    }
  }
})
