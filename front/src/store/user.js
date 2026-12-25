import { defineStore } from 'pinia'
import request from '@/api/request'

export const useUserStore = defineStore('user', {
  state: () => ({
    user: JSON.parse(localStorage.getItem('userInfo') || 'null'),
    accessToken: localStorage.getItem('accessToken') || '',
    refreshToken: localStorage.getItem('refreshToken') || ''
  }),
  getters: {
    isLogin: (state) => !!state.accessToken,
    isAdmin: (state) => !!state.user && state.user.role === 0,
    isVip: (state) => {
      if (!state.user || state.user.memberStatus !== 1) return false
      if (!state.user.memberExpireTime) return true
      return new Date(state.user.memberExpireTime.replace(' ', 'T')) > new Date()
    }
  },
  actions: {
    async login(form) {
      const data = await request.post('/user/login', form)
      this.setAuth(data)
      return data
    },
    setAuth(data) {
      this.accessToken = data.accessToken
      this.refreshToken = data.refreshToken
      this.user = data.user
      localStorage.setItem('accessToken', data.accessToken)
      localStorage.setItem('refreshToken', data.refreshToken)
      localStorage.setItem('userInfo', JSON.stringify(data.user))
    },
    async fetchInfo() {
      const data = await request.get('/user/info')
      this.user = data
      localStorage.setItem('userInfo', JSON.stringify(data))
      return data
    },
    clear() {
      this.user = null
      this.accessToken = ''
      this.refreshToken = ''
      localStorage.removeItem('accessToken')
      localStorage.removeItem('refreshToken')
      localStorage.removeItem('userInfo')
    },
    async logout() {
      try {
        await request.post('/user/logout', { refreshToken: this.refreshToken })
      } catch (e) {
        // ignore
      }
      this.clear()
    }
  }
})
