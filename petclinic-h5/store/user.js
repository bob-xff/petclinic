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
        // res 格式通常包含 token 与 userInfo
        const token = res.token || res.accessToken || res
        const user = res.userInfo || res.user || {
          id: 1,
          username: loginForm.username,
          realName: '林小姐',
          phone: loginForm.username || '13800138000',
          role: 'owner',
          missedCount: 0
        }

        this.token = typeof token === 'string' ? token : 'mock_jwt_token_' + Date.now()
        this.userInfo = user
        this.missedCount = user.missedCount || 0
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
    logout() {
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
     * 拉取当前宠主名下宠物
     */
    async fetchPets() {
      if (!this.token) return []
      try {
        const list = await petApi.getMyPets()
        this.petList = Array.isArray(list) ? list : (list?.records || [])
        if (this.petList.length > 0 && !this.currentPet) {
          this.currentPet = this.petList[0]
        }
        return this.petList
      } catch (err) {
        console.warn('[UserStore] 拉取宠物失败，注入默认演示宠物档案:', err)
        // 演示保底数据
        const mockPets = [
          {
            id: 101,
            name: '奥利奥 (Oreo)',
            species: 'cat',
            breed: '英国短毛猫 (蓝白)',
            gender: '公',
            age: '1岁3个月',
            birthDate: '2025-08-10',
            weight: 4.35,
            isNeutered: 1,
            allergyHistory: '对阿莫西林过敏',
            avatar: '🐱'
          },
          {
            id: 102,
            name: '旺财 (Lucky)',
            species: 'dog',
            breed: '柴犬',
            gender: '母',
            age: '2岁',
            birthDate: '2024-11-05',
            weight: 9.8,
            isNeutered: 1,
            allergyHistory: '无已知过敏',
            avatar: '🐶'
          }
        ]
        this.petList = mockPets
        if (!this.currentPet) {
          this.currentPet = mockPets[0]
        }
        return mockPets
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
      if (storedToken) {
        this.token = storedToken
        this.userInfo = storedUser || { username: 'owner_demo', realName: '宠主林女士', role: 'owner' }
        await this.fetchPets()
      }
    }
  }
})
