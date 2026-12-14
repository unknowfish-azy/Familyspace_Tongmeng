import { defineStore } from 'pinia'
import { authApi, userApi } from '../api/modules'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('familyspace_token') || '',
    user: null
  }),
  actions: {
    async login(account, password, loginType = 'AUTO') {
      const res = await authApi.login({ account, password, loginType })
      this.token = res.data.token
      localStorage.setItem('familyspace_token', this.token)
      await this.loadMe()
    },
    async register(payload) {
      const res = await authApi.register(payload)
      this.token = res.data.token
      localStorage.setItem('familyspace_token', this.token)
      await this.loadMe()
    },
    async loadMe() {
      if (!this.token) return
      const res = await userApi.me()
      this.user = res.data
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('familyspace_token')
    }
  }
})
