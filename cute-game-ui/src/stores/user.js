import { defineStore } from 'pinia'
import request from '../utils/request'

export const useUserStore = defineStore('user', {
  state: () => ({
    userInfo: {},
    isLoggedIn: !!(localStorage.getItem('cute_token') || localStorage.getItem('token'))
  }),
  
  persist: {
    key: 'cute-user-store',
    storage: localStorage,
    paths: ['userInfo', 'isLoggedIn']
  },
  
  actions: {
    setTokens(accessToken, refreshToken) {
      localStorage.setItem('cute_token', accessToken)
      localStorage.setItem('cute_refresh_token', refreshToken)
      this.isLoggedIn = true
    },
    
    setToken(token) {
      localStorage.setItem('cute_token', token)
      this.isLoggedIn = true
    },
    
    getRefreshToken() {
      return localStorage.getItem('cute_refresh_token')
    },
    
    async refreshAccessToken() {
      const refreshToken = this.getRefreshToken()
      if (!refreshToken) {
        this.logout()
        return false
      }
      
      try {
        const response = await request.post('/api/auth/refresh', {}, {
          headers: {
            'Refresh-Token': refreshToken
          }
        })
        
        localStorage.setItem('cute_token', response.accessToken)
        if (response.refreshToken) {
          localStorage.setItem('cute_refresh_token', response.refreshToken)
        }
        return true
      } catch (error) {
        this.logout()
        return false
      }
    },
    
    async fetchUserInfo() {
      try {
        const data = await request.get('/api/user/info')
        if (data) {
          this.userInfo = data
        }
      } catch (error) {
        console.error('获取用户信息失败:', error)
      }
    },
    
    logout() {
      localStorage.removeItem('cute_token')
      localStorage.removeItem('cute_refresh_token')
      localStorage.removeItem('token')
      this.userInfo = {}
      this.isLoggedIn = false
    }
  }
})