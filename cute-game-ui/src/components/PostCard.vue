<template>
  <div class="post-card">
    <div class="post-header">
      <div class="post-avatar-mini" @click="goUserProfile(post.userId)">
        <img v-if="post.avatar" :src="getFullUrl(post.avatar)" alt="头像" class="avatar-img" />
        <template v-else>🐱</template>
      </div>
      <div class="post-meta">
        <span class="post-author clickable-name" @click="goUserProfile(post.userId)">{{ post.nickname || post.username || '萌友' }}</span>
        <div>
          <span class="post-time">{{ formatTime(post.createTime) || '刚刚' }}</span>
          <span class="post-edit-time" v-if="post.updateTime && post.updateTime !== post.createTime"> · 编辑于 {{ formatTime(post.updateTime) }}</span>
        </div>
      </div>
      <div class="post-actions-buttons" v-if="showEditDelete && userStore.isLoggedIn && post.userId === userStore.userInfo.id">
        <button class="btn-edit" @click="$emit('edit', post)">✏️</button>
        <button class="btn-delete" @click="$emit('delete', post.id)">🗑️</button>
      </div>
    </div>

    <div class="post-body">
      <template v-if="editing">
        <textarea v-model="localEditContent" placeholder="编辑你的动态..." rows="3" class="edit-textarea"></textarea>
        <div class="edit-actions">
          <button class="btn-cancel-edit" @click="$emit('cancel-edit')">取消</button>
          <button class="btn-save-edit" @click="$emit('save-edit', post, localEditContent)">保存</button>
        </div>
      </template>
      <template v-else>
        <p class="post-text" v-html="renderContent(post.content)"></p>
        <div class="post-images" v-if="post.images">
          <img v-for="(img, idx) in post.images.split(',')" :key="idx" :src="getFullUrl(img)" alt="动态配图" @click="previewImage = getFullUrl(img)" />
        </div>
      </template>
    </div>

    <div class="post-actions">
      <div class="action-item" :class="{ active: post.hasLiked }" @click="handleLike">
        <span class="icon">{{ post.hasLiked ? '❤️' : '🤍' }}</span>
        <span>{{ post.likeCount || 0 }}</span>
      </div>
      <div class="action-item" @click="toggleComments">
        <span class="icon">💬</span>
        <span>{{ post.commentCount || 0 }}</span>
      </div>
      <div class="action-item" v-if="showFavorite" :class="{ active: post.isFavorited }" @click="handleFavorite">
        <span class="icon">{{ post.isFavorited ? '⭐' : '☆' }}</span>
        <span>收藏</span>
      </div>
    </div>

    <transition name="fade">
      <div class="comments-section" v-if="commentsExpanded">
        <div class="comment-input-area" v-if="userStore.isLoggedIn">
          <input
            type="text"
            v-model="commentText"
            placeholder="说点什么吧..."
            @keyup.enter="submitComment"
          />
          <button class="btn-send-comment" @click="submitComment">发送</button>
        </div>
        <div class="comment-list">
          <div class="comment-item" v-for="comment in commentList" :key="comment.id">
            <div class="comment-avatar" @click="goUserProfile(comment.userId)">
              <img v-if="comment.avatar" :src="getFullUrl(comment.avatar)" alt="头像" class="avatar-img" />
              <template v-else>🐱</template>
            </div>
            <div class="comment-body">
              <div class="comment-header">
                <span class="comment-user clickable-name" @click="goUserProfile(comment.userId)">{{ comment.nickname || comment.username }}:</span>
                <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
              </div>
              <span class="comment-content" v-html="renderContent(comment.content)"></span>
            </div>
          </div>
          <div class="no-comments" v-if="!commentList || commentList.length === 0">
            还没有人评论，快来抢沙发！
          </div>
        </div>
      </div>
    </transition>

    <div class="image-preview-mask" v-if="previewImage" @click="previewImage = ''">
      <img :src="previewImage" alt="预览" @click.stop />
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '../utils/request'
import { getFullUrl } from '../utils/url'
import { formatTime } from '../utils/time'
import { useUserStore } from '../stores/user'

const props = defineProps({
  post: { type: Object, required: true },
  showEditDelete: { type: Boolean, default: false },
  showFavorite: { type: Boolean, default: false },
  editing: { type: Boolean, default: false },
  editContent: { type: String, default: '' }
})

const emit = defineEmits(['edit', 'delete', 'save-edit', 'cancel-edit', 'liked', 'comment-added', 'favorited'])

const router = useRouter()
const userStore = useUserStore()

const commentsExpanded = ref(false)
const commentText = ref('')
const commentList = ref([])
const previewImage = ref('')
const localEditContent = ref(props.editContent || '')

watch(() => props.editContent, (val) => {
  localEditContent.value = val || ''
})

watch(() => props.editing, (val) => {
  if (val) {
    localEditContent.value = props.editContent || props.post.content || ''
  }
})

const goUserProfile = (userId) => {
  if (!userId) return
  router.push(`/user/profile/${userId}`)
}

const renderContent = (content) => {
  if (!content) return ''
  return content.replace(/@(\S+)/g, '<span class="mention-highlight">@$1</span>')
}

const handleLike = async () => {
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录~')
  try {
    const newLikeCount = await request.post('/api/post/like', null, { params: { postId: props.post.id } })
    props.post.likeCount = newLikeCount
    props.post.hasLiked = !props.post.hasLiked
    emit('liked', props.post)
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
}

const handleFavorite = async () => {
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录~')
  try {
    await request.post('/api/favorite/toggle', null, {
      params: { targetId: props.post.id, type: 'post' }
    })
    props.post.isFavorited = !props.post.isFavorited
    ElMessage.success(props.post.isFavorited ? '已收藏' : '已取消收藏')
    emit('favorited', props.post)
  } catch (err) {
    ElMessage.error('操作失败')
  }
}

const toggleComments = async () => {
  if (commentsExpanded.value) {
    commentsExpanded.value = false
    return
  }
  try {
    const res = await request.get(`/api/post/comments?postId=${props.post.id}`)
    commentList.value = res || []
    commentsExpanded.value = true
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '加载评论失败'))
  }
}

const submitComment = async () => {
  const content = commentText.value
  if (!content || !content.trim()) return
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录~')
  try {
    await request.post('/api/post/comment/add', null, {
      params: { postId: props.post.id, content: content.trim() }
    })
    ElMessage.success('评论成功')
    commentText.value = ''
    const res = await request.get(`/api/post/comments?postId=${props.post.id}`)
    commentList.value = res || []
    props.post.commentCount = (props.post.commentCount || 0) + 1
    emit('comment-added', props.post)
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '评论失败'))
  }
}
</script>

<style scoped>
.post-card { background: #fff; border-radius: 16px; padding: 18px 20px; margin-bottom: 14px; box-shadow: 0 2px 12px rgba(255,133,161,0.07); transition: box-shadow 0.2s; }
.post-card:hover { box-shadow: 0 4px 20px rgba(255,133,161,0.13); }

.post-header { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.post-avatar-mini { width: 36px; height: 36px; border-radius: 50%; display: flex; align-items: center; justify-content: center; background: #fff0f3; font-size: 1.1rem; cursor: pointer; overflow: hidden; flex-shrink: 0; }
.post-avatar-mini .avatar-img { width: 100%; height: 100%; object-fit: cover; border-radius: 50%; }
.post-meta { flex: 1; min-width: 0; }
.post-author { font-weight: 600; color: #5c4b4d; font-size: 0.9rem; cursor: pointer; }
.post-author:hover { color: #ff85a1; }
.post-time { font-size: 0.8rem; color: #bbaaaa; }
.post-edit-time { font-size: 0.75rem; color: #ccc; }
.post-actions-buttons { display: flex; gap: 6px; }
.post-actions-buttons button { background: none; border: none; cursor: pointer; font-size: 0.9rem; padding: 2px 6px; border-radius: 8px; transition: 0.2s; }
.post-actions-buttons .btn-edit:hover { background: #e8f5e9; }
.post-actions-buttons .btn-delete:hover { background: #fce4ec; }

.post-body { margin-bottom: 10px; }
.post-text { font-size: 0.95rem; color: #5c4b4d; line-height: 1.6; margin: 0 0 10px 0; word-break: break-word; }
.post-images { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 8px; }
.post-images img { width: 100px; height: 100px; object-fit: cover; border-radius: 10px; border: 1px solid #f0f0f0; cursor: pointer; transition: 0.2s; }
.post-images img:hover { opacity: 0.85; transform: scale(1.03); }

.edit-textarea { width: 100%; border: 1px solid #f0d0d8; border-radius: 10px; padding: 10px; font-size: 0.95rem; resize: vertical; outline: none; font-family: inherit; }
.edit-textarea:focus { border-color: #ff85a1; }
.edit-actions { display: flex; gap: 8px; margin-top: 8px; justify-content: flex-end; }
.btn-cancel-edit { padding: 4px 14px; border-radius: 16px; border: 1px solid #ddd; background: #fff; cursor: pointer; font-size: 0.85rem; }
.btn-save-edit { padding: 4px 14px; border-radius: 16px; border: none; background: #ff85a1; color: #fff; cursor: pointer; font-size: 0.85rem; }

.post-actions { display: flex; gap: 18px; padding-top: 8px; border-top: 1px solid #f5f0f0; }
.action-item { display: flex; align-items: center; gap: 4px; cursor: pointer; font-size: 0.88rem; color: #bbaaaa; padding: 4px 10px; border-radius: 20px; transition: 0.2s; user-select: none; }
.action-item:hover { background: #fff0f3; color: #ff85a1; }
.action-item.active { color: #ff4d6a; font-weight: 600; }

.comments-section { margin-top: 12px; padding-top: 12px; border-top: 1px dashed #f0f0f0; }
.comment-input-area { display: flex; gap: 8px; margin-bottom: 12px; }
.comment-input-area input { flex: 1; border: 1px solid #f0d0d8; border-radius: 20px; padding: 8px 14px; font-size: 0.88rem; outline: none; }
.comment-input-area input:focus { border-color: #ff85a1; }
.btn-send-comment { padding: 6px 16px; border-radius: 20px; border: none; background: #ff85a1; color: #fff; cursor: pointer; font-size: 0.85rem; transition: 0.2s; }
.btn-send-comment:hover { background: #ff6b8a; }

.comment-list { display: flex; flex-direction: column; gap: 10px; }
.comment-item { display: flex; gap: 8px; align-items: flex-start; }
.comment-avatar { width: 28px; height: 28px; border-radius: 50%; display: flex; align-items: center; justify-content: center; background: #fff0f3; font-size: 0.8rem; cursor: pointer; overflow: hidden; flex-shrink: 0; }
.comment-avatar .avatar-img { width: 100%; height: 100%; object-fit: cover; border-radius: 50%; }
.comment-body { flex: 1; min-width: 0; }
.comment-header { display: flex; align-items: center; gap: 6px; margin-bottom: 2px; }
.comment-user { font-weight: 600; font-size: 0.82rem; color: #5c4b4d; cursor: pointer; }
.comment-user:hover { color: #ff85a1; }
.comment-time { font-size: 0.75rem; color: #ccc; }
.comment-content { font-size: 0.88rem; color: #5c4b4d; line-height: 1.5; word-break: break-word; }
.no-comments { text-align: center; color: #bbaaaa; font-size: 0.85rem; padding: 8px 0; }

.image-preview-mask { position: fixed; top: 0; left: 0; width: 100%; height: 100%; background: rgba(0,0,0,0.7); display: flex; align-items: center; justify-content: center; z-index: 9999; cursor: pointer; }
.image-preview-mask img { max-width: 90%; max-height: 90%; border-radius: 8px; }

.mention-highlight { color: #ff85a1; font-weight: 500; cursor: pointer; }

.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>

<style>
:root[data-theme="dark"] .post-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .post-card:hover { box-shadow: 0 4px 20px rgba(0,0,0,0.3); }
:root[data-theme="dark"] .post-avatar-mini { background: rgba(255,133,161,0.15); }
:root[data-theme="dark"] .post-author { color: var(--cute-text-main); }
:root[data-theme="dark"] .post-author:hover { color: var(--cute-primary); }
:root[data-theme="dark"] .post-time { color: var(--cute-text-sub); }
:root[data-theme="dark"] .post-edit-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .post-text { color: var(--cute-text-main); }
:root[data-theme="dark"] .post-images img { border-color: var(--cute-border); }
:root[data-theme="dark"] .edit-textarea { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .post-actions { border-top-color: var(--cute-border); }
:root[data-theme="dark"] .action-item { color: var(--cute-text-sub); }
:root[data-theme="dark"] .action-item:hover { background: rgba(255,133,161,0.1); color: var(--cute-primary); }
:root[data-theme="dark"] .action-item.active { color: #ff4d6a; }
:root[data-theme="dark"] .comment-input-area input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-user { color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-user:hover { color: var(--cute-primary); }
:root[data-theme="dark"] .comment-content { color: var(--cute-text-main); }
:root[data-theme="dark"] .no-comments { color: var(--cute-text-sub); }
:root[data-theme="dark"] .comments-section { border-top-color: var(--cute-border); }
:root[data-theme="dark"] .comment-avatar { background: rgba(255,133,161,0.15); }
:root[data-theme="dark"] .mention-highlight { color: var(--cute-primary); }
</style>
