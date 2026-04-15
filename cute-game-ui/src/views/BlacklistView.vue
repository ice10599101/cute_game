<template>
  <div class="blacklist-container">
    <div class="page-header">
      <h2>🚫 黑名单管理</h2>
      <p class="page-desc">管理您拉黑的用户，被拉黑的用户无法给您发送私信</p>
    </div>

    <div class="blacklist-content">
      <div v-if="blacklist.length > 0" class="user-list">
        <div v-for="user in blacklist" :key="user.id" class="user-card">
          <div class="user-avatar">
            <img v-if="user.avatar" :src="getFullUrl(user.avatar)" alt="头像" />
            <span v-else>🐱</span>
          </div>
          <div class="user-info">
            <div class="user-name">{{ user.nickname || user.username || '萌友' }}</div>
            <div class="user-bio">{{ user.bio || '这个人很懒，什么都没写~' }}</div>
          </div>
          <div class="user-actions">
            <button class="btn-unblock" @click="unblockUser(user.id)">
              ✅ 解除拉黑
            </button>
          </div>
        </div>
      </div>

      <div v-else class="empty-state">
        <div class="empty-icon">🚫</div>
        <p>黑名单是空的</p>
        <p class="empty-tip">您还没有拉黑任何用户</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import { getFullUrl } from '../utils/url'

const blacklist = ref([])

const loadBlacklist = async () => {
  try {
    const res = await request.get('/api/blacklist/list')
    blacklist.value = res || []
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const unblockUser = async (userId) => {
  try {
    await request.post('/api/blacklist/remove', null, {
      params: { blockedUserId: userId }
    })
    ElMessage.success('已解除拉黑')
    await loadBlacklist()
  } catch (err) {
    ElMessage.error(err.message || '解除拉黑失败')
  }
}

onMounted(() => {
  loadBlacklist()
})
</script>

<style scoped>
.blacklist-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  margin-bottom: 30px;
}

.page-header h2 {
  margin: 0 0 10px 0;
  font-size: 1.5rem;
  color: #333;
}

.page-desc {
  margin: 0;
  color: #999;
  font-size: 0.9rem;
}

.blacklist-content {
  background: white;
  border-radius: 12px;
  padding: 20px;
  min-height: 400px;
}

.user-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.user-card {
  display: flex;
  align-items: center;
  padding: 15px;
  background: #fafafa;
  border-radius: 8px;
  transition: all 0.3s;
}

.user-card:hover {
  background: #f0f0f0;
}

.user-avatar {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: #fff0f3;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.8rem;
  overflow: hidden;
  margin-right: 15px;
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.user-info {
  flex: 1;
}

.user-name {
  font-weight: bold;
  font-size: 1rem;
  color: #333;
  margin-bottom: 5px;
}

.user-bio {
  font-size: 0.85rem;
  color: #999;
}

.user-actions {
  display: flex;
  gap: 10px;
}

.btn-unblock {
  padding: 8px 16px;
  background: #f6ffed;
  color: #52c41a;
  border: 1px solid #b7eb8f;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-unblock:hover {
  background: #52c41a;
  color: white;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  color: #999;
}

.empty-icon {
  font-size: 4rem;
  margin-bottom: 20px;
}

.empty-state p {
  margin: 5px 0;
}

.empty-tip {
  font-size: 0.85rem;
  color: #bbb;
}
</style>

<style scoped>
:root[data-theme="dark"] .blacklist-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .blacklist-header h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .subtitle { color: var(--cute-text-sub); }
:root[data-theme="dark"] .page-desc { color: var(--cute-text-sub); }
:root[data-theme="dark"] .blacklist-content { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .user-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); border-color: var(--cute-border); }
:root[data-theme="dark"] .user-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .user-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .user-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .empty-state p { color: var(--cute-text-sub); }
</style>
