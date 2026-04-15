<template>
  <div class="announcement-page">
    <!-- 页面标题区 -->
    <div class="page-header">
      <h1>📢 小镇公告栏</h1>
      <p class="page-desc">管理员发布的重要通知、活动资讯和系统公告</p>
    </div>

    <!-- 置顶公告（高亮） -->
    <div v-if="pinnedList.length > 0" class="pinned-section">
      <div
        class="announcement-card pinned-card"
        v-for="item in pinnedList"
        :key="item.id"
        @click="openDetail(item)"
      >
        <div class="pin-badge">📌 置顶</div>
        <div class="card-body">
          <div class="card-top">
            <span class="type-tag" :class="'tag-' + item.type">{{ typeLabel(item.type) }}</span>
            <span class="card-time">{{ item.createdAt }}</span>
          </div>
          <h2 class="card-title">{{ item.title }}</h2>
          <p class="card-preview">{{ item.content?.substring(0, 120) }}{{ item.content?.length > 120 ? '...' : '' }}</p>
          <div class="card-footer">
            <div class="author-info">
              <img v-if="item.authorAvatar" :src="getFullUrl(item.authorAvatar)" class="author-avatar" />
              <span v-else class="author-avatar-emoji">👑</span>
              <span class="author-name">{{ item.authorName || '管理员' }}</span>
            </div>
            <span class="read-more">阅读全文 →</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 普通公告列表 -->
    <div class="normal-section" v-if="normalList.length > 0">
      <h3 class="section-title">📋 全部公告</h3>
      <div class="announcement-list">
        <div
          class="announcement-card normal-card"
          v-for="item in normalList"
          :key="item.id"
          @click="openDetail(item)"
        >
          <div class="card-body">
            <div class="card-top">
              <span class="type-tag" :class="'tag-' + item.type">{{ typeLabel(item.type) }}</span>
              <span class="card-time">{{ item.createdAt }}</span>
            </div>
            <h2 class="card-title">{{ item.title }}</h2>
            <p class="card-preview">{{ item.content?.substring(0, 100) }}{{ item.content?.length > 100 ? '...' : '' }}</p>
            <div class="card-footer">
              <div class="author-info">
                <img v-if="item.authorAvatar" :src="getFullUrl(item.authorAvatar)" class="author-avatar" />
                <span v-else class="author-avatar-emoji">👑</span>
                <span class="author-name">{{ item.authorName || '管理员' }}</span>
              </div>
              <span class="read-more">阅读全文 →</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <div v-if="pinnedList.length === 0 && normalList.length === 0" class="empty-state">
      <div class="empty-icon">📢</div>
      <p>暂无公告，小镇一切安好~</p>
    </div>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" :title="currentAnnouncement?.title" width="680px" class="detail-dialog">
      <div class="detail-content" v-if="currentAnnouncement">
        <div class="detail-meta">
          <span class="type-tag" :class="'tag-' + currentAnnouncement.type">{{ typeLabel(currentAnnouncement.type) }}</span>
          <span class="detail-time">发布于 {{ currentAnnouncement.createdAt }}</span>
          <span v-if="currentAnnouncement.updatedAt !== currentAnnouncement.createdAt" class="detail-time">
            · 更新于 {{ currentAnnouncement.updatedAt }}
          </span>
        </div>
        <div class="detail-author">
          <img v-if="currentAnnouncement.authorAvatar" :src="getFullUrl(currentAnnouncement.authorAvatar)" class="author-avatar" />
          <span v-else class="author-avatar-emoji">👑</span>
          <span class="author-name">{{ currentAnnouncement.authorName || '管理员' }}</span>
        </div>
        <div class="detail-body-text" v-html="formatContent(currentAnnouncement.content)"></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '../utils/request'
import { getFullUrl } from '../utils/url'

const announcementList = ref([])
const detailVisible = ref(false)
const currentAnnouncement = ref(null)

const typeLabel = (type) => {
  const map = { notice: '📢 通知', urgent: '🚨 紧急', event: '🎉 活动' }
  return map[type] || '📢 通知'
}

const pinnedList = computed(() => announcementList.value.filter(a => a.pinned === 1))
const normalList = computed(() => announcementList.value.filter(a => a.pinned !== 1))

const loadList = async () => {
  try {
    announcementList.value = (await request.get('/api/announcement/list')) || []
  } catch (e) { /* 已拦截 */ }
}

const openDetail = (item) => {
  currentAnnouncement.value = item
  detailVisible.value = true
}

const formatContent = (text) => {
  if (!text) return ''
  return text.replace(/\n/g, '<br>')
}

onMounted(loadList)
</script>

<style scoped>
.announcement-page {
  max-width: 800px;
  margin: 0 auto;
  padding-bottom: 60px;
}

/* 页面标题 */
.page-header {
  text-align: center;
  margin-bottom: 32px;
}
.page-header h1 {
  font-size: 2rem;
  font-weight: 900;
  color: #5c4b4d;
  margin: 0 0 8px;
}
.page-desc {
  font-size: 0.95rem;
  color: #bbaaaa;
  margin: 0;
}

/* 置顶公告 */
.pinned-section {
  margin-bottom: 24px;
}
.pinned-card {
  background: linear-gradient(135deg, #fff5f0, #fff0f5);
  border: 2px solid #ffd1dc;
  position: relative;
}
.pin-badge {
  position: absolute;
  top: 16px;
  right: 16px;
  font-size: 0.8rem;
  font-weight: bold;
  color: #ff85a1;
  background: #fff;
  padding: 4px 12px;
  border-radius: 20px;
  box-shadow: 0 2px 8px rgba(255, 133, 161, 0.15);
}

/* 通用卡片 */
.announcement-card {
  background: #fff;
  border-radius: 20px;
  margin-bottom: 16px;
  cursor: pointer;
  transition: all 0.25s;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.03);
  overflow: hidden;
}
.announcement-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 28px rgba(0, 0, 0, 0.08);
}
.card-body {
  padding: 24px;
}
.card-top {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

/* 类型标签 */
.type-tag {
  font-size: 0.78rem;
  font-weight: bold;
  padding: 3px 10px;
  border-radius: 20px;
}
.tag-notice { background: #e8f4fd; color: #1890ff; }
.tag-urgent { background: #fff1f0; color: #ff4d4f; }
.tag-event { background: #fffbeb; color: #faad14; }

.card-time {
  font-size: 0.8rem;
  color: #ccc;
}
.card-title {
  font-size: 1.15rem;
  font-weight: bold;
  color: #5c4b4d;
  margin: 0 0 10px;
  line-height: 1.4;
}
.card-preview {
  font-size: 0.9rem;
  color: #999;
  line-height: 1.6;
  margin: 0 0 14px;
}
.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* 作者信息 */
.author-info {
  display: flex;
  align-items: center;
  gap: 8px;
}
.author-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
}
.author-avatar-emoji {
  font-size: 1.1rem;
}
.author-name {
  font-size: 0.85rem;
  color: #bbaaaa;
  font-weight: bold;
}
.read-more {
  font-size: 0.85rem;
  color: #ff85a1;
  font-weight: bold;
}

/* 全部公告标题 */
.section-title {
  font-size: 1.1rem;
  color: #5c4b4d;
  margin: 0 0 16px;
}
.normal-card {
  border-left: 4px solid #ffd1dc;
}

/* 空状态 */
.empty-state {
  text-align: center;
  padding: 60px 0;
  color: #ccc;
}
.empty-icon {
  font-size: 4rem;
  margin-bottom: 16px;
  opacity: 0.4;
}

/* 详情弹窗 */
.detail-content {
  padding: 8px 0;
}
.detail-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}
.detail-time {
  font-size: 0.8rem;
  color: #ccc;
}
.detail-author {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f5f0f0;
}
.detail-author .author-avatar {
  width: 32px;
  height: 32px;
}
.detail-author .author-avatar-emoji {
  font-size: 1.5rem;
}
.detail-author .author-name {
  font-size: 0.95rem;
  color: #5c4b4d;
}
.detail-body-text {
  font-size: 0.95rem;
  color: #5c4b4d;
  line-height: 1.8;
  white-space: pre-wrap;
}
</style>

<style scoped>
:root[data-theme="dark"] .announcement-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .page-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .announcement-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); border-color: var(--cute-border); }
:root[data-theme="dark"] .tag-urgent { background: rgba(255,77,79,0.15) !important; }
:root[data-theme="dark"] .tag-event { background: rgba(250,173,20,0.12) !important; }
:root[data-theme="dark"] .ann-content, :root[data-theme="dark"] .ann-meta, :root[data-theme="dark"] .empty-notice p { color: var(--cute-text-sub); }
</style>
