<template>
  <div class="user-list-page">
    <div class="page-header">
      <h1>👥 小镇居民</h1>
      <p>发现更多有趣的小伙伴，一起玩游戏吧！</p>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-bar">
      <div class="stat-card">
        <span class="stat-icon">👥</span>
        <div class="stat-content">
          <span class="stat-value">{{ userList.length }}</span>
          <span class="stat-label">总用户数</span>
        </div>
      </div>
      <div class="stat-card">
        <span class="stat-icon">💰</span>
        <div class="stat-content">
          <span class="stat-value">{{ totalCoins }}</span>
          <span class="stat-label">金币总数</span>
        </div>
      </div>
      <div class="stat-card">
        <span class="stat-icon">📅</span>
        <div class="stat-content">
          <span class="stat-value">{{ totalSignInDays }}</span>
          <span class="stat-label">累计签到</span>
        </div>
      </div>
    </div>

    <!-- 用户列表 -->
    <div class="user-table-container">
      <table class="user-table">
        <thead>
          <tr>
            <th width="80">排名</th>
            <th width="100">头像</th>
            <th>用户名</th>
            <th width="120">金币</th>
            <th width="120">签到天数</th>
            <th width="150">注册时间</th>
          </tr>
        </thead>
        <tbody>
          <tr 
            v-for="(user, index) in userList" 
            :key="user.id"
            class="user-row"
            @click="goToUserProfile(user.id)"
          >
            <td>
              <span class="rank-badge" :class="getRankClass(index)">{{ index + 1 }}</span>
            </td>
            <td>
              <div class="avatar-cell">
                <img 
                  v-if="user.avatar" 
                  :src="getFullUrl(user.avatar)" 
                  :alt="user.nickname" 
                  class="table-avatar"
                  @error="handleAvatarError"
                />
                <div v-else class="avatar-placeholder-small">🐱</div>
              </div>
            </td>
            <td>
              <div class="user-cell-info">
                <span class="user-name">{{ user.nickname || user.username || '萌友' }}</span>
                <span class="user-signature">{{ user.signature || '暂无签名' }}</span>
              </div>
            </td>
            <td>
              <span class="coins-badge">💰 {{ user.coins || 0 }}</span>
            </td>
            <td>
              <span class="signin-badge">📅 {{ user.signInDays || 0 }}天</span>
            </td>
            <td>
              <span class="create-time">{{ formatDate(user.createdAt) }}</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="userList.length === 0 && !loading" class="empty-state">
      <div class="empty-icon">🏠</div>
      <p>小镇里还没有居民，快来成为第一个吧！</p>
      <button class="btn-register" @click="$router.push('/login')">立即注册 / 登录</button>
    </div>

    <div v-if="loading" class="loading">
      <div class="loading-spinner">加载中...</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import { getFullUrl } from '../utils/url'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userList = ref([])
const loading = ref(false)

// 计算总金币数
const totalCoins = computed(() => {
  return userList.value.reduce((sum, user) => sum + (user.coins || 0), 0)
})

// 计算总签到天数
const totalSignInDays = computed(() => {
  return userList.value.reduce((sum, user) => sum + (user.signInDays || 0), 0)
})

// 获取排名样式
const getRankClass = (index) => {
  if (index === 0) return 'rank-1'
  if (index === 1) return 'rank-2'
  if (index === 2) return 'rank-3'
  return ''
}

// 格式化日期
const formatDate = (dateString) => {
  if (!dateString) return '-'
  const date = new Date(dateString)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const loadUsers = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/user/list')
    userList.value = res?.records || []
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
} finally {
    loading.value = false
  }
}

const goToUserProfile = (userId) => {
  router.push(`/user/profile/${userId}`)
}

// 处理头像加载错误
const handleAvatarError = (event) => {
  // 当头像加载失败时，隐藏 img 元素，显示默认的占位图
  event.target.style.display = 'none'
}

onMounted(() => {
  loadUsers()
})
</script>

<style scoped>
.user-list-page {
  min-height: 100vh;
  padding: 20px;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.page-header {
  text-align: center;
  margin-bottom: 30px;
  padding: 20px;
  background: white;
  border-radius: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.page-header h1 {
  font-size: 32px;
  color: #333;
  margin-bottom: 10px;
}

.page-header p {
  color: #666;
  font-size: 16px;
}

/* 统计栏 */
.stats-bar {
  display: flex;
  gap: 20px;
  margin-bottom: 30px;
  justify-content: center;
  flex-wrap: wrap;
}

.stat-card {
  background: white;
  border-radius: 16px;
  padding: 20px 32px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  flex: 1;
  min-width: 200px;
  max-width: 300px;
}

.stat-icon {
  font-size: 40px;
}

.stat-content {
  display: flex;
  flex-direction: column;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #667eea;
}

.stat-label {
  font-size: 14px;
  color: #999;
  margin-top: 4px;
}

/* 表格容器 */
.user-table-container {
  background: white;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  overflow-x: auto;
}

.user-table {
  width: 100%;
  border-collapse: collapse;
}

.user-table thead {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.user-table th {
  padding: 16px;
  text-align: left;
  font-weight: 600;
  font-size: 14px;
}

.user-table tbody tr {
  border-bottom: 1px solid #f0f0f0;
  cursor: pointer;
  transition: all 0.3s ease;
}

.user-table tbody tr:hover {
  background: #f8f9ff;
  transform: scale(1.01);
}

.user-table td {
  padding: 16px;
  vertical-align: middle;
}

/* 排名徽章 */
.rank-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  font-weight: bold;
  font-size: 14px;
  background: #f0f0f0;
  color: #666;
}

.rank-badge.rank-1 {
  background: linear-gradient(135deg, #ffd700 0%, #ffed4e 100%);
  color: #fff;
  box-shadow: 0 2px 8px rgba(255, 215, 0, 0.4);
}

.rank-badge.rank-2 {
  background: linear-gradient(135deg, #c0c0c0 0%, #e8e8e8 100%);
  color: #fff;
  box-shadow: 0 2px 8px rgba(192, 192, 192, 0.4);
}

.rank-badge.rank-3 {
  background: linear-gradient(135deg, #cd7f32 0%, #e8a87c 100%);
  color: #fff;
  box-shadow: 0 2px 8px rgba(205, 127, 50, 0.4);
}

/* 头像单元格 */
.avatar-cell {
  display: flex;
  align-items: center;
}

.table-avatar {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid #f0f0f0;
}

.avatar-placeholder-small {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}

/* 用户信息单元格 */
.user-cell-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.user-name {
  font-weight: 600;
  color: #333;
  font-size: 15px;
}

.user-signature {
  font-size: 13px;
  color: #999;
}

/* 金币徽章 */
.coins-badge {
  display: inline-block;
  padding: 6px 12px;
  background: linear-gradient(135deg, #ffd700 0%, #ffed4e 100%);
  color: #fff;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
  box-shadow: 0 2px 6px rgba(255, 215, 0, 0.3);
}

/* 签到徽章 */
.signin-badge {
  display: inline-block;
  padding: 6px 12px;
  background: #f0f0f0;
  color: #666;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
}

/* 注册时间 */
.create-time {
  color: #999;
  font-size: 13px;
}

.empty-state {
  text-align: center;
  padding: 80px 20px;
  background: white;
  border-radius: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.empty-icon {
  font-size: 80px;
  margin-bottom: 20px;
}

.empty-state p {
  font-size: 18px;
  color: #666;
  margin-bottom: 20px;
}

.btn-register {
  padding: 12px 32px;
  font-size: 16px;
  color: white;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
  border-radius: 24px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.btn-register:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(102, 126, 234, 0.5);
}

.loading {
  text-align: center;
  padding: 40px;
}

.loading-spinner {
  font-size: 18px;
  color: #666;
}
</style>

<style scoped>
:root[data-theme="dark"] .user-list-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .page-header { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .page-header h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .page-header p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .search-bar input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .user-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); border-color: var(--cute-border); }
:root[data-theme="dark"] .user-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .user-desc { color: var(--cute-text-sub); }
:root[data-theme="dark"] .stat-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .stat-label { color: var(--cute-text-sub); }
:root[data-theme="dark"] .empty-state, :root[data-theme="dark"] .empty-list { color: var(--cute-text-sub); }
</style>
