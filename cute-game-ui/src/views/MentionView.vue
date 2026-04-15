<template>
  <div class="mention-container">
    <div class="mention-header">
      <h1>🔔 @我的消息</h1>
      <p class="subtitle">看看谁在动态或评论中提到了你~</p>
    </div>

    <div class="mention-actions" v-if="mentions.length > 0">
      <button class="btn-mark-all" @click="markAllAsRead" :disabled="unreadCount === 0">
        全部标记已读
      </button>
      <span class="unread-badge" v-if="unreadCount > 0">{{ unreadCount }} 条未读</span>
    </div>

    <div class="mention-list" v-if="mentions.length > 0">
      <div 
        class="mention-card" 
        v-for="mention in mentions" 
        :key="mention.id"
        :class="{ unread: !mention.isRead }"
        @click="goToPost(mention)"
      >
        <div class="mention-avatar">
          <img v-if="mention.mentionerAvatar" :src="getFullUrl(mention.mentionerAvatar)" alt="头像" />
          <span v-else>🐱</span>
        </div>
        <div class="mention-content">
          <div class="mention-meta">
            <span class="mentioner-name">{{ mention.mentionerName }}</span>
            <span class="mention-type">{{ mention.type === 'post' ? '在动态中' : '在评论中' }}提到了你</span>
          </div>
          <div class="mention-preview" v-if="mention.postTitle">
            <span class="preview-label">动态：</span>
            {{ mention.postTitle }}
          </div>
          <div class="mention-preview" v-if="mention.commentContent">
            <span class="preview-label">评论：</span>
            {{ mention.commentContent }}
          </div>
          <div class="mention-time">{{ formatTime(mention.createdAt) }}</div>
        </div>
        <div class="mention-status">
          <span class="unread-dot" v-if="!mention.isRead"></span>
        </div>
      </div>
    </div>

    <div class="empty-state" v-else>
      <span class="empty-icon">📭</span>
      <p>还没有人@你哦~</p>
      <p class="empty-hint">去社区发发动态，让更多人认识你吧！</p>
    </div>

    <div class="load-more" v-if="hasMore">
      <button class="btn-load-more" @click="loadMore" :disabled="isLoading">
        {{ isLoading ? '加载中...' : '加载更多' }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import { getFullUrl } from '../utils/url'
import { formatTime } from '../utils/time'

const router = useRouter()

const mentions = ref([])
const unreadCount = ref(0)
const currentPage = ref(1)
const hasMore = ref(true)
const isLoading = ref(false)


const loadMentions = async () => {
  isLoading.value = true
  try {
    const res = await request.get('/api/mention/my-mentions', {
      params: { page: currentPage.value, size: 20 }
    })
    
    if (res && res.length > 0) {
      mentions.value = [...mentions.value, ...res]
      hasMore.value = res.length === 20
    } else {
      hasMore.value = false
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
} finally {
    isLoading.value = false
  }
}

const loadUnreadCount = async () => {
  try {
    const count = await request.get('/api/mention/unread-count')
    unreadCount.value = count || 0
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadMore = async () => {
  currentPage.value++
  await loadMentions()
}

const markAllAsRead = async () => {
  try {
    await request.post('/api/mention/mark-all-read')
    mentions.value.forEach(m => m.isRead = true)
    unreadCount.value = 0
    ElMessage.success('已全部标记为已读')
  } catch (err) {
    ElMessage.error('操作失败')
  }
}

const goToPost = async (mention) => {
  if (!mention.isRead) {
    try {
      await request.post(`/api/mention/mark-read/${mention.id}`)
      mention.isRead = true
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
  }
  
  if (mention.postId) {
    router.push(`/community?postId=${mention.postId}`)
  }
}

onMounted(async () => {
  await Promise.all([loadMentions(), loadUnreadCount()])
})
</script>

<style scoped>
.mention-container { max-width: 800px; margin: 0 auto; padding: 20px; }

.mention-header { text-align: center; margin-bottom: 30px; }
.mention-header h1 { font-size: 1.8rem; color: #5c4b4d; margin-bottom: 8px; }
.subtitle { color: #8c7b7d; font-size: 0.95rem; }

.mention-actions { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; padding: 0 10px; }
.btn-mark-all { background: #ff85a1; color: white; border: none; padding: 8px 20px; border-radius: 20px; cursor: pointer; font-size: 0.9rem; transition: 0.3s; }
.btn-mark-all:hover { background: #ff6b8e; }
.btn-mark-all:disabled { background: #ccc; cursor: not-allowed; }
.unread-badge { background: #FFF0F3; color: #ff85a1; padding: 5px 12px; border-radius: 15px; font-size: 0.85rem; }

.mention-list { display: flex; flex-direction: column; gap: 15px; }
.mention-card { background: white; border-radius: 16px; padding: 20px; display: flex; gap: 15px; align-items: flex-start; cursor: pointer; transition: 0.3s; box-shadow: 0 2px 10px rgba(0,0,0,0.03); }
.mention-card:hover { transform: translateY(-2px); box-shadow: 0 4px 15px rgba(0,0,0,0.08); }
.mention-card.unread { border-left: 4px solid #ff85a1; background: #fffafb; }

.mention-avatar { width: 48px; height: 48px; border-radius: 50%; background: #FFF0F3; display: flex; align-items: center; justify-content: center; font-size: 1.5rem; overflow: hidden; flex-shrink: 0; }
.mention-avatar img { width: 100%; height: 100%; object-fit: cover; }

.mention-content { flex: 1; }
.mention-meta { margin-bottom: 8px; }
.mentioner-name { font-weight: bold; color: #5c4b4d; margin-right: 8px; }
.mention-type { color: #8c7b7d; font-size: 0.9rem; }
.mention-preview { background: #f9f9f9; padding: 10px 12px; border-radius: 8px; font-size: 0.9rem; color: #666; margin-bottom: 8px; }
.preview-label { color: #ff85a1; font-weight: 500; }
.mention-time { font-size: 0.8rem; color: #bbaaaa; }

.mention-status { width: 12px; }
.unread-dot { width: 10px; height: 10px; background: #ff85a1; border-radius: 50%; display: inline-block; }

.empty-state { text-align: center; padding: 80px 20px; }
.empty-icon { font-size: 4rem; display: block; margin-bottom: 20px; }
.empty-state p { color: #8c7b7d; font-size: 1.1rem; margin-bottom: 10px; }
.empty-hint { font-size: 0.9rem !important; color: #bbaaaa !important; }

.load-more { text-align: center; margin-top: 20px; }
.btn-load-more { background: white; border: 1px solid #f0f0f0; padding: 10px 30px; border-radius: 20px; cursor: pointer; color: #8c7b7d; transition: 0.3s; }
.btn-load-more:hover { border-color: #ff85a1; color: #ff85a1; }
.btn-load-more:disabled { opacity: 0.5; cursor: not-allowed; }
</style>

<style scoped>
/* ====== MentionView 深色主题适配 ====== */
</style>

<style>
:root[data-theme="dark"] .mention-header h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .subtitle { color: var(--cute-text-sub); }
:root[data-theme="dark"] .mention-card { background: var(--cute-bg-card) !important; border-color: var(--cute-border) !important; box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .mention-card.unread { border-left-color: var(--cute-primary); background: rgba(255,133,161,0.03) !important; }
:root[data-theme="dark"] .mention-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .mentioner-name { color: var(--cute-text-main); font-weight: 600; }
:root[data-theme="dark"] .mention-type { color: var(--cute-text-sub); }
:root[data-theme="dark"] .mention-preview { background: var(--cute-input-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .preview-label { color: var(--cute-primary); }
:root[data-theme="dark"] .mention-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .unread-dot { background: var(--cute-primary); }
:root[data-theme="dark"] .empty-state p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .empty-hint { color: var(--cute-text-sub); opacity: 0.7; }
:root[data-theme="dark"] .btn-load-more { background: var(--cute-bg-card); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-load-more:hover { border-color: var(--cute-primary); color: var(--cute-primary); }
</style>
