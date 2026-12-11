import { defineStore } from 'pinia'
import * as authApi from '../api/auth'
import * as petApi from '../api/pet'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: uni.getStorageSync('petclinic_token') || '',
    userInfo: uni.getStorageSync('petclinic_user') || null,
    petList: [],
    currentPet: null,
    missedCount: 0,
    isLocked: false,
    unreadCount: 0
  }),

  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    hasPets: (state) => state.petList.length > 0
  },

  actions: {
    /**
     * 登录
     */
    async login(loginForm) {
      try {
        const res = await authApi.login(loginForm)
        const token = res?.token || res?.accessToken
        if (typeof token !== 'string' || !token.trim()) {
          throw new Error('登录响应未返回有效的认证令牌')
        }
        const user = res.userInfo || res

        this.token = token
        this.userInfo = user
        this.missedCount = user?.missedCount || 0
        this.isLocked = this.missedCount >= 2

        uni.setStorageSync('petclinic_token', this.token)
        uni.setStorageSync('petclinic_user', this.userInfo)

        // 登录成功后拉取名下宠物列表
        await this.fetchPets()

        return true
      } catch (err) {
        console.error('[UserStore] 登录失败:', err)
        throw err
      }
    },

    /**
     * 退出登录
     */
    async logout() {
      if (this.token) {
        await authApi.logout().catch(() => {})
      }
      this.token = ''
      this.userInfo = null
      this.petList = []
      this.currentPet = null
      this.missedCount = 0
      this.isLocked = false

      uni.removeStorageSync('petclinic_token')
      uni.removeStorageSync('petclinic_user')

      uni.reLaunch({
        url: '/pages/login/login'
      })
    },

    /**
     * 全端注销（使所有设备的令牌全部失效）
     */
    async logoutAll() {
      if (this.token) {
        await authApi.logoutAll().catch(() => {})
      }
      this.token = ''
      this.userInfo = null
      this.petList = []
      this.currentPet = null
      this.missedCount = 0
      this.isLocked = false

      uni.removeStorageSync('petclinic_token')
      uni.removeStorageSync('petclinic_user')

      uni.reLaunch({
        url: '/pages/login/login'
      })
    },

    /**
     * 拉取当前宠主名下宠物（绝不注入虚假演示宠物数据）
     */
    async fetchPets() {
      if (!this.token) {
        this.petList = []
        this.currentPet = null
        return []
      }
      try {
        const list = await petApi.getMyPets()
        const normalized = Array.isArray(list) ? list : (list?.records || [])
        this.petList = normalized
        if (normalized.length > 0) {
          if (!this.currentPet || !normalized.some(p => p.id === this.currentPet.id)) {
            this.currentPet = normalized[0]
          }
        } else {
          this.currentPet = null
        }
        return this.petList
      } catch (err) {
        console.warn('[UserStore] 拉取宠物档案失败:', err)
        this.petList = []
        this.currentPet = null
        throw err
      }
    },

    /**
     * 切换当前活跃宠物
     */
    setCurrentPet(pet) {
      this.currentPet = pet
    },

    /**
     * 恢复/校验登录态
     */
    async checkLogin() {
      const storedToken = uni.getStorageSync('petclinic_token')
      const storedUser = uni.getStorageSync('petclinic_user')
      if (storedToken && !String(storedToken).startsWith('mock_jwt_token_')) {
        this.token = storedToken
        this.userInfo = storedUser || null
        await this.fetchPets()
      } else if (storedToken) {
        uni.removeStorageSync('petclinic_token')
        uni.removeStorageSync('petclinic_user')
      }
    }
  }
})
