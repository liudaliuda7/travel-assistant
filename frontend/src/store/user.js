import { defineStore } from 'pinia'
import { auth } from '../api/modules'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: JSON.parse(localStorage.getItem('user') || 'null')
  }),
  getters: {
    isLogin: (s) => !!s.token,
    isAdmin: (s) => s.user && s.user.role === 'ADMIN'
  },
  actions: {
    async login(data) {
      const res = await auth.login(data)
      this.token = res.data.token
      this.user = res.data.user
      localStorage.setItem('token', this.token)
      localStorage.setItem('user', JSON.stringify(this.user))
      return res
    },
    setUser(u) {
      this.user = u
      localStorage.setItem('user', JSON.stringify(u))
    },
    async logout() {
      try { await auth.logout() } catch (e) {}
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }
})
