import { defineStore } from 'pinia'
import { authApi } from '../api'
import { applyTheme } from '../theme'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('yantuji_token') || '',
    user: JSON.parse(localStorage.getItem('yantuji_user') || 'null'),
    subjects: []
  }),
  getters: {
    isLogged: (state) => !!state.token,
    isAdmin: (state) => state.user?.role === 'ADMIN'
  },
  actions: {
    async login(credentials) {
      const data = await authApi.login(credentials)
      this.setSession(data)
      return data
    },
    async register(payload) {
      const data = await authApi.register(payload)
      this.setSession(data)
      return data
    },
    setSession(data) {
      this.token = data.token
      this.user = { userId: data.userId, username: data.username, role: data.role }
      localStorage.setItem('yantuji_token', data.token)
      localStorage.setItem('yantuji_user', JSON.stringify(this.user))
    },
    logout() {
      this.token = ''
      this.user = null
      this.subjects = []
      localStorage.removeItem('yantuji_token')
      localStorage.removeItem('yantuji_user')
    },
    async loadProfile() {
      if (!this.isLogged) return
      this.user = await authApi.profile()
      localStorage.setItem('yantuji_user', JSON.stringify(this.user))
      this.subjects = this.user.subjects || []
      applyTheme(this.user)
    }
  }
})
