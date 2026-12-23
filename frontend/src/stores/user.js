import { defineStore } from 'pinia'
import { login as loginApi, me as meApi } from '../api/auth'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('sl_user') || 'null')
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('sl_token') || '',
    user: readUser()
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    isLibrarian: (state) => state.user?.role === 'LIBRARIAN',
    displayName: (state) => state.user?.name || '',
    initial: (state) => (state.user?.name || '读').slice(0, 1)
  },
  actions: {
    async login(payload) {
      const data = await loginApi(payload)
      this.token = data.token
      this.user = {
        id: data.userId,
        readerNo: data.readerNo,
        name: data.name,
        role: data.role
      }
      localStorage.setItem('sl_token', this.token)
      localStorage.setItem('sl_user', JSON.stringify(this.user))
      return data
    },
    async refresh() {
      if (!this.token) return
      try {
        const data = await meApi()
        this.user = {
          id: data.userId,
          readerNo: data.readerNo,
          name: data.name,
          role: data.role
        }
        localStorage.setItem('sl_user', JSON.stringify(this.user))
      } catch {
        this.logout()
      }
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('sl_token')
      localStorage.removeItem('sl_user')
    }
  }
})
