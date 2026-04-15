<template>
  <div class="following-list-page">
    <div class="page-header">
      <h1>💜 关注列表</h1>
      <p>看看 {{ userInfo?.nickname || 'TA' }} 关注了哪些小伙伴</p>
    </div>

    <div class="user-grid">
      <div 
        v-for="user in followingList" 
        :key="user.id" 
        class="user-card"
        @click="goToUserProfile(user.id)"
      >
        <div class="user-avatar">
          <img v-if="user.avatar" :src="getFullUrl(user.avatar)" :alt="user.nickname" class="avatar-img" />
          <div v-else class="avatar-placeholder">🐱</div>
        </div>
        <div class="user-info">
          <h3 class="user-nickname">{{ user.nickname || user.username || '萌友' }}</h3>
          <p class="user-username">@{{ user.username }}</p>
          <p class="user-bio">{{ user.signature || '这个人很懒，什么都没写~' }}</p>
        </div>
      </div>
    </div>

    <div v-if="followingList.length === 0 && !loading" class="empty-state">
      <div class="empty-icon">👥</div>
      <p>还没有关注任何人</p>
      <button class="btn-back" @click="$router.back()">返回上一页</button>
    </div>

    <div v-if="loading" class="loading">
      <div class="loading-spinner">加载中...</div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import request from '@/utils/request'
import { getFullUrl } from '../utils/url'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const followingList = ref([])
const loading = ref(false)
const userInfo = ref({})

const loadFollowingList = async () => {
  loading.value = true
  try {
    const userId = route.params.userId
    const res = await request.get(`/api/relation/following?userId=${userId}`)
    followingList.value = res || []
    const userRes = await request.get(`/api/user/info/${userId}`)
    userInfo.value = userRes
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
} finally {
    loading.value = false
  }
}

const goToUserProfile = (userId) => {
  router.push(`/user/profile/${userId}`)
}

onMounted(() => {
  loadFollowingList()
})
</script>

<style scoped>
.following-list-page {
  min-height: 100vh;
  padding: 20px;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.page-header {
  text-align: center;
  margin-bottom: 40px;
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

.user-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 24px;
  max-width: 1400px;
  margin: 0 auto;
}

.user-card {
  background: white;
  border-radius: 16px;
  padding: 24px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.user-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.15);
}

.user-avatar {
  display: flex;
  justify-content: center;
  margin-bottom: 16px;
}

.avatar-placeholder {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48px;
}

.avatar-img {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  object-fit: cover;
  border: 4px solid #f0f0f0;
}

.user-info {
  text-align: center;
}

.user-nickname {
  font-size: 20px;
  color: #333;
  margin-bottom: 8px;
  font-weight: 600;
}

.user-username {
  font-size: 14px;
  color: #999;
  margin-bottom: 12px;
}

.user-bio {
  font-size: 14px;
  color: #666;
  line-height: 1.5;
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

.btn-back {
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

.btn-back:hover {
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
:root[data-theme="dark"] .following-list-page { background: var(--cute-bg-page); }
:root[data-theme="dark"] .page-header { background: var(--cute-bg-card) !important; box-shadow: var(--cute-shadow); border: 1px solid var(--cute-border); }
:root[data-theme="dark"] .page-header h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .page-header p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .user-card { background: var(--cute-bg-card) !important; box-shadow: var(--cute-shadow); border: 1px solid var(--cute-border); }
:root[data-theme="dark"] .user-card:hover { background: var(--cute-hover-bg) !important; box-shadow: 0 12px 24px rgba(255,133,161,0.15) !important; }
:root[data-theme="dark"] .user-nickname { color: var(--cute-text-main); }
:root[data-theme="dark"] .user-username { color: var(--cute-text-sub); opacity: 0.7; }
:root[data-theme="dark"] .user-bio { color: var(--cute-text-sub); }
:root[data-theme="dark"] .avatar-placeholder { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .avatar-img { border-color: var(--cute-border); }
:root[data-theme="dark"] .empty-state { background: var(--cute-bg-card) !important; box-shadow: var(--cute-shadow); border: 1px solid var(--cute-border); }
:root[data-theme="dark"] .empty-state p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-back { background: linear-gradient(135deg, var(--cute-primary), #ff6b8e); }
:root[data-theme="dark"] .btn-back:hover { box-shadow: 0 8px 20px rgba(255,133,161,0.4); }
:root[data-theme="dark"] .loading-spinner { color: var(--cute-text-sub); }
</style>
