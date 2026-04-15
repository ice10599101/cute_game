import axios from 'axios'
import { ElMessage, ElLoading } from 'element-plus'
import router from '../router'
import { useUserStore } from '../stores/user'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

NProgress.configure({
  showSpinner: false,
  trickleSpeed: 200,
  minimum: 0.3
})

const request = axios.create({
  baseURL: '', 
  timeout: 60000
})

let isRefreshing = false
let refreshSubscribers = []
let loadingInstance = null
let requestCount = 0

function subscribeTokenRefresh(cb) {
  refreshSubscribers.push(cb)
}

function onRefreshed(token) {
  refreshSubscribers.forEach(cb => cb(token))
  refreshSubscribers = []
}

function showLoading() {
  if (requestCount === 0) {
    NProgress.start()
  }
  requestCount++
}

function hideLoading() {
  requestCount--
  if (requestCount <= 0) {
    requestCount = 0
    NProgress.done()
  }
}

request.interceptors.request.use(
  config => {
    showLoading()
    
    const publicPaths = [
      '/api/auth/',
      '/api/game/leaderboard',
      '/api/game/list',
      '/api/game/detail',
      '/api/game/hot-list',
      '/api/game-statistics/',
      '/api/post/all-list',
      '/api/post/comments',
      '/api/announcement/list',
      '/api/announcement/detail',
      '/api/user/public-profile',
      '/api/user/public-stats',
      '/api/user/public-privacy',
      '/api/user/info/',
      '/api/user/list',
      '/api/common/statistics',
      '/api/board/public',
      '/api/board/list',
      '/api/competition/list',
      '/api/competition/leaderboard',
      '/api/competition/active',
      '/api/competition/detail',
      '/api/game-score/leaderboard',
      '/api/game-rating/stats/',
      '/api/game-rating/list/',
      '/api/blog/list',
      '/api/blog/detail',
      '/api/blog/comments',
      '/api/blog/user-list',
      '/api/blog/hot',
      '/api/blog/tags',
      '/api/blog/tag/',
      '/api/blog/related/',
      '/api/blog/rss',
      '/api/blog/share',
      '/api/stock/dates',
      '/api/stock/overview',
      '/api/stock/search',
      '/api/stock/kline',
      '/api/stock/intraday-changes',
      '/api/stock/limit-up',
      '/api/stock/limit-down',
      '/api/stock/previous-limit-up',
      '/api/stock/sectors',
      '/api/stock/capital-flow',
      '/api/stock/index-quotes',
      '/api/stock/dragon-tiger',
      '/api/stock/dragon-tiger-statistic',
      '/api/stock/sector-heatmap',
      '/api/stock/stock-diagnosis',
      '/api/stock/individual-fund-flow',
      '/api/stock/margin-trading',
      '/api/stock/block-trade',
      '/api/stock/strong-pool',
      '/api/stock/market-sentiment',
    ]
    
    const isPublicPath = publicPaths.some(path => config.url.startsWith(path))
    
    if (!isPublicPath) {
      const token = localStorage.getItem('cute_token') || localStorage.getItem('token')
      if (token) {
        config.headers['Authorization'] = `Bearer ${token}` 
      }
    }
    return config
  },
  error => {
    hideLoading()
    return Promise.reject(error)
  }
)

request.interceptors.response.use(
  response => {
    hideLoading()
    const res = response.data
    if (res.code === 200) return res.data
    ElMessage.error({
      message: res.message || '操作遇到了小问题~',
      duration: 2000
    })
    return Promise.reject(new Error(res.message || 'Error'))
  },
  async error => {
    hideLoading()
    const originalRequest = error.config
    
    if (error.response && error.response.status === 401) {
      if (!originalRequest._retry) {
        if (isRefreshing) {
          return new Promise(resolve => {
            subscribeTokenRefresh(token => {
              originalRequest.headers['Authorization'] = `Bearer ${token}`
              resolve(request(originalRequest))
            })
          })
        }
        
        originalRequest._retry = true
        isRefreshing = true
        
        const userStore = useUserStore()
        const refreshed = await userStore.refreshAccessToken()
        
        isRefreshing = false
        
        if (refreshed) {
          const newToken = localStorage.getItem('cute_token')
          onRefreshed(newToken)
          originalRequest.headers['Authorization'] = `Bearer ${newToken}`
          return request(originalRequest)
        } else {
          if (!error.config.url.includes('/api/auth/login')) {
            ElMessage.warning({
              message: '登录已过期，请重新登录小镇哦~',
              duration: 2000
            })
            router.push('/login')
          } else {
            if (error.response.data && error.response.data.message) {
              ElMessage.error({
                message: error.response.data.message,
                duration: 2000
              })
            } else {
              ElMessage.error({
                message: '登录失败，请检查账号和密码',
                duration: 2000
              })
            }
          }
        }
      } else {
        if (!error.config.url.includes('/api/auth/login')) {
          ElMessage.warning({
            message: '登录已过期，请重新登录小镇哦~',
            duration: 2000
          })
          const userStore = useUserStore()
          userStore.logout()
          router.push('/login')
        }
      }
    } else if (error.response && error.response.data && error.response.data.message) {
      ElMessage.error({
        message: error.response.data.message,
        duration: 2000
      })
    } else if (!error.response) {
      ElMessage.error({
        message: '网络连接失败，请检查网络设置',
        duration: 2000
      })
    }
    return Promise.reject(error)
  }
)

export default request
