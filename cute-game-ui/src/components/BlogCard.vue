<template>
  <div class="blog-card" :class="{ 'is-top': blog.isTop }" @click="handleClick">
    <div class="top-badge" v-if="blog.isTop && showTopBadge">📌 置顶</div>
    <div class="status-badge" v-if="showStatus && blog.status !== undefined" :class="blog.status === 1 ? 'published' : 'draft'">
      {{ blog.status === 1 ? '✅ 已发布' : '📝 草稿' }}
    </div>
    <div class="blog-cover" v-if="blog.coverImage">
      <img :src="getFullUrl(blog.coverImage)" alt="封面" />
    </div>
    <div class="blog-info" :class="{ 'no-cover': !blog.coverImage }">
      <h2 class="blog-title">{{ blog.title }}</h2>
      <p class="blog-summary">{{ blog.summary }}</p>
      <div class="blog-tags" v-if="blog.tags && blog.tags.length > 0">
        <span class="tag" v-for="tag in blog.tags" :key="tag" @click.stop="$emit('click-tag', tag)">{{ tag }}</span>
      </div>
      <div class="blog-meta">
        <div class="meta-left">
          <div class="author-info" @click.stop="goUserProfile(blog.userId)">
            <div class="author-avatar" v-if="blog.authorAvatar">
              <img :src="getFullUrl(blog.authorAvatar)" alt="头像" class="avatar-img" />
            </div>
            <div class="author-avatar" v-else>🐱</div>
            <span class="author-name">{{ blog.authorName || '萌友' }}</span>
          </div>
          <span class="meta-item" v-if="blog.category">📂 {{ blog.category }}</span>
          <el-tag v-if="showStatus && blog.status === 0" type="warning" size="small">草稿</el-tag>
          <el-tag v-else-if="showStatus && blog.status === 1" type="success" size="small">已发布</el-tag>
        </div>
        <div class="meta-right">
          <span class="meta-item">👁️ {{ blog.viewCount || 0 }}</span>
          <span class="meta-item">{{ blog.hasLiked ? '❤️' : '🤍' }} {{ blog.likeCount || 0 }}</span>
          <span class="meta-item" v-if="blog.bookmarkCount !== undefined">🔖 {{ blog.bookmarkCount }}</span>
          <span class="meta-item time">{{ formatTime(blog.createdAt) }}</span>
        </div>
      </div>
      <div class="blog-actions-row" v-if="showActions">
        <button class="btn-action btn-edit" @click.stop="$router.push(`/blog/edit/${blog.id}`)">✏️ 编辑</button>
        <button class="btn-action btn-publish" v-if="blog.status === 0" @click.stop="$emit('publish', blog)">🚀 发布</button>
        <button class="btn-action btn-delete" @click.stop="$emit('delete', blog)">🗑️ 删除</button>
      </div>
      <div class="blog-bookmark-action" v-if="showRemoveBookmark">
        <button class="btn-remove-bookmark" @click.stop="$emit('remove-bookmark', blog)">⭐ 取消收藏</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { getFullUrl } from '../utils/url'
import { formatTime } from '../utils/time'

defineOptions({ inheritAttrs: false })

const props = defineProps({
  blog: { type: Object, required: true },
  showTopBadge: { type: Boolean, default: true },
  showStatus: { type: Boolean, default: false },
  showActions: { type: Boolean, default: false },
  showRemoveBookmark: { type: Boolean, default: false }
})

const emit = defineEmits(['click-tag', 'publish', 'delete', 'remove-bookmark', 'navigate'])

const router = useRouter()

const handleClick = () => {
  emit('navigate', props.blog)
}

const goUserProfile = (userId) => {
  if (!userId) return
  router.push(`/user/profile/${userId}`)
}
</script>

<style scoped>
.blog-card { background: #fff; border-radius: 16px; overflow: hidden; margin-bottom: 16px; box-shadow: 0 2px 12px rgba(255,133,161,0.07); cursor: pointer; transition: 0.25s; display: flex; position: relative; }
.blog-card:hover { box-shadow: 0 6px 24px rgba(255,133,161,0.14); transform: translateY(-2px); }
.blog-card.is-top { border: 2px solid #ff85a1; }

.top-badge { position: absolute; top: 10px; left: 10px; background: #ff85a1; color: #fff; padding: 2px 10px; border-radius: 12px; font-size: 0.78rem; z-index: 1; }
.status-badge { position: absolute; top: 10px; right: 10px; padding: 2px 10px; border-radius: 12px; font-size: 0.78rem; z-index: 1; }
.status-badge.published { background: #e8f5e9; color: #4caf50; }
.status-badge.draft { background: #fff3e0; color: #ff9800; }

.blog-cover { width: 200px; min-height: 140px; flex-shrink: 0; overflow: hidden; }
.blog-cover img { width: 100%; height: 100%; object-fit: cover; transition: 0.3s; }
.blog-card:hover .blog-cover img { transform: scale(1.05); }

.blog-info { flex: 1; padding: 16px 18px; display: flex; flex-direction: column; justify-content: center; min-width: 0; }
.blog-info.no-cover { padding: 18px 20px; }

.blog-title { font-size: 1.1rem; font-weight: 700; color: #5c4b4d; margin: 0 0 8px 0; line-height: 1.4; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.blog-summary { font-size: 0.88rem; color: #9a8a8a; line-height: 1.5; margin: 0 0 10px 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }

.blog-tags { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 10px; }
.tag { background: #fff0f3; color: #ff85a1; padding: 2px 10px; border-radius: 12px; font-size: 0.78rem; cursor: pointer; transition: 0.2s; }
.tag:hover { background: #ff85a1; color: #fff; }

.blog-meta { display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; }
.meta-left { display: flex; align-items: center; gap: 10px; }
.meta-right { display: flex; align-items: center; gap: 10px; }
.meta-item { font-size: 0.8rem; color: #bbaaaa; }
.meta-item.time { font-size: 0.75rem; }

.author-info { display: flex; align-items: center; gap: 5px; cursor: pointer; }
.author-info:hover .author-name { color: #ff85a1; }
.author-avatar { width: 24px; height: 24px; border-radius: 50%; display: flex; align-items: center; justify-content: center; background: #fff0f3; font-size: 0.7rem; overflow: hidden; }
.author-avatar .avatar-img { width: 100%; height: 100%; object-fit: cover; border-radius: 50%; }
.author-name { font-size: 0.82rem; color: #5c4b4d; font-weight: 500; transition: 0.2s; }

.blog-actions-row { display: flex; gap: 8px; margin-top: 10px; }
.btn-action { padding: 4px 12px; border-radius: 14px; border: 1px solid #eee; background: #fff; cursor: pointer; font-size: 0.82rem; transition: 0.2s; }
.btn-action:hover { border-color: #ff85a1; }
.btn-edit:hover { background: #e8f5e9; border-color: #4caf50; }
.btn-publish:hover { background: #e3f2fd; border-color: #2196f3; }
.btn-delete:hover { background: #fce4ec; border-color: #f44336; }

.blog-bookmark-action { margin-top: 8px; }
.btn-remove-bookmark { background: none; border: 1px solid #ffc107; color: #ffc107; padding: 4px 12px; border-radius: 14px; cursor: pointer; font-size: 0.82rem; transition: 0.2s; }
.btn-remove-bookmark:hover { background: #fff8e1; }

@media (max-width: 600px) {
  .blog-card { flex-direction: column; }
  .blog-cover { width: 100%; min-height: 120px; max-height: 160px; }
}
</style>

<style>
:root[data-theme="dark"] .blog-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .blog-card:hover { box-shadow: 0 6px 24px rgba(0,0,0,0.3); }
:root[data-theme="dark"] .blog-card.is-top { border-color: var(--cute-primary); }
:root[data-theme="dark"] .blog-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-summary { color: var(--cute-text-sub); }
:root[data-theme="dark"] .tag { background: rgba(255,133,161,0.15); color: var(--cute-primary); }
:root[data-theme="dark"] .tag:hover { background: var(--cute-primary); color: #fff; }
:root[data-theme="dark"] .meta-item { color: var(--cute-text-sub); }
:root[data-theme="dark"] .author-avatar { background: rgba(255,133,161,0.15); }
:root[data-theme="dark"] .author-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .author-name:hover { color: var(--cute-primary); }
:root[data-theme="dark"] .btn-action { border-color: var(--cute-border); background: var(--cute-bg-card); color: var(--cute-text-main); }
:root[data-theme="dark"] .status-badge.published { background: rgba(76,175,80,0.15); }
:root[data-theme="dark"] .status-badge.draft { background: rgba(255,152,0,0.15); }
</style>
