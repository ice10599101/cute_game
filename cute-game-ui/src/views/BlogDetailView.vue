<template>
  <div class="blog-detail-container" v-if="blog">
    <div class="blog-detail-layout">
      <div class="blog-detail-main">
        <div class="blog-detail-card">
          <div class="blog-cover-full" v-if="blog.coverImage">
            <img :src="getFullUrl(blog.coverImage)" alt="封面" />
          </div>

          <div class="blog-detail-body">
            <div class="blog-detail-header">
              <div class="title-row">
                <h1 class="blog-detail-title">{{ blog.title }}</h1>
                <span class="top-badge" v-if="blog.isTop">📌 置顶</span>
              </div>
              <div class="blog-detail-meta">
                <div class="author-section" @click="goUserProfile(blog.userId)">
                  <div class="author-avatar" v-if="blog.authorAvatar">
                    <img :src="getFullUrl(blog.authorAvatar)" alt="头像" class="avatar-img" />
                  </div>
                  <div class="author-avatar" v-else>🐱</div>
                  <span class="author-name">{{ blog.authorName || '萌友' }}</span>
                </div>
                <div class="meta-info">
                  <span v-if="blog.category">📂 {{ blog.category }}</span>
                  <span>👁️ {{ blog.viewCount || 0 }} 阅读</span>
                  <span>{{ formatTime(blog.createdAt) }}</span>
                  <span v-if="isEdited(blog)"> · 编辑于 {{ formatTime(blog.updatedAt) }}</span>
                </div>
              </div>
              <div class="blog-tags" v-if="blog.tags && blog.tags.length > 0">
                <span class="tag" v-for="tag in blog.tags" :key="tag" @click="goTagPage(tag)">{{ tag }}</span>
              </div>
            </div>

            <div class="blog-content" v-html="renderedContent" ref="contentRef"></div>

            <div class="blog-actions">
              <div class="action-item" :class="{ active: blog.hasLiked }" @click="handleLike">
                <span class="icon">{{ blog.hasLiked ? '❤️' : '🤍' }}</span>
                <span>{{ blog.likeCount || 0 }}</span>
              </div>
              <div class="action-item" :class="{ active: blog.hasBookmarked }" @click="handleBookmark">
                <span class="icon">{{ blog.hasBookmarked ? '⭐' : '🔖' }}</span>
                <span>{{ blog.bookmarkCount || 0 }}</span>
              </div>
              <div class="action-item" @click="scrollToComments">
                <span class="icon">💬</span>
                <span>{{ totalComments }}</span>
              </div>
              <div class="action-item" @click="handleShare">
                <span class="icon">🔗</span>
                <span>{{ blog.shareCount || 0 }}</span>
              </div>
              <div class="action-item action-report" @click="showReportDialog = true" v-if="userStore.isLoggedIn && !isOwner">
                <span class="icon">🚩</span>
                <span>举报</span>
              </div>
            </div>

            <div class="blog-owner-actions" v-if="isOwner">
              <button class="btn-edit" @click="$router.push(`/blog/edit/${blog.id}`)">✏️ 编辑</button>
              <button class="btn-delete" @click="handleDelete">🗑️ 删除</button>
            </div>
          </div>
        </div>

        <div class="related-section" v-if="relatedBlogs.length > 0">
          <h3 class="section-title">📖 相关推荐</h3>
          <div class="related-list">
            <div class="related-card" v-for="rb in relatedBlogs" :key="rb.id" @click="goBlogDetail(rb.id)">
              <div class="related-cover" v-if="rb.coverImage">
                <img :src="getFullUrl(rb.coverImage)" alt="封面" />
              </div>
              <div class="related-info">
                <h4>{{ rb.title }}</h4>
                <div class="related-meta">
                  <span>{{ rb.authorName || '萌友' }}</span>
                  <span>👁️ {{ rb.viewCount || 0 }}</span>
                  <span>❤️ {{ rb.likeCount || 0 }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="comment-section" ref="commentSectionRef">
          <h3 class="comment-title">💬 评论 ({{ totalComments }})</h3>

          <div class="comment-input-box" v-if="userStore.isLoggedIn">
            <div class="comment-avatar" v-if="userStore.userInfo.avatar">
              <img :src="getFullUrl(userStore.userInfo.avatar)" alt="头像" class="avatar-img" />
            </div>
            <div class="comment-avatar" v-else>🐱</div>
            <div class="comment-input-area">
              <div class="reply-hint" v-if="replyTarget">
                <span>回复 @{{ replyTarget.nickname }}</span>
                <button class="btn-cancel-reply" @click="cancelReply">✕</button>
              </div>
              <textarea
                v-model="commentContent"
                :placeholder="replyTarget ? `回复 @${replyTarget.nickname}...` : '写下你的评论...'"
                :rows="3"
                class="comment-textarea"
              ></textarea>
              <button class="btn-submit-comment" @click="submitComment" :disabled="!commentContent.trim()">
                发送评论
              </button>
            </div>
          </div>
          <div class="login-hint" v-else>
            <p>登录后即可评论 💬</p>
            <button class="btn-login" @click="$router.push('/login')">去登录</button>
          </div>

          <div class="comment-list" v-if="comments.length > 0">
            <div class="comment-item" v-for="comment in comments" :key="comment.id">
              <div class="comment-main">
                <div class="comment-avatar" v-if="comment.avatar">
                  <img :src="getFullUrl(comment.avatar)" alt="头像" class="avatar-img" />
                </div>
                <div class="comment-avatar" v-else>🐱</div>
                <div class="comment-body">
                  <div class="comment-header">
                    <span class="comment-user clickable-name" @click="goUserProfile(comment.userId)">{{ comment.nickname || '萌友' }}</span>
                    <span class="comment-time">{{ formatTime(comment.createdAt) }}</span>
                    <button class="btn-like-comment" :class="{ liked: comment.hasLiked }" @click="likeComment(comment)">
                      {{ comment.hasLiked ? '❤️' : '🤍' }} {{ comment.likeCount || 0 }}
                    </button>
                    <button class="btn-reply" v-if="userStore.isLoggedIn" @click="startReply(comment)">回复</button>
                    <button class="btn-delete-comment" v-if="userStore.userInfo.id === comment.userId" @click="deleteComment(comment.id)">删除</button>
                  </div>
                  <p class="comment-content">{{ comment.content }}</p>
                </div>
              </div>

              <div class="reply-list" v-if="comment.replies && comment.replies.length > 0">
                <div class="reply-item" v-for="reply in comment.replies" :key="reply.id">
                  <div class="comment-avatar small" v-if="reply.avatar">
                    <img :src="getFullUrl(reply.avatar)" alt="头像" class="avatar-img" />
                  </div>
                  <div class="comment-avatar small" v-else>🐱</div>
                  <div class="comment-body">
                    <div class="comment-header">
                      <span class="comment-user clickable-name" @click="goUserProfile(reply.userId)">{{ reply.nickname || '萌友' }}</span>
                      <span class="reply-to" v-if="reply.replyToNickname">回复 <span class="clickable-name" @click="goUserProfile(reply.replyToUserId)">@{{ reply.replyToNickname }}</span></span>
                      <span class="comment-time">{{ formatTime(reply.createdAt) }}</span>
                      <button class="btn-like-comment" :class="{ liked: reply.hasLiked }" @click="likeComment(reply)">
                        {{ reply.hasLiked ? '❤️' : '🤍' }} {{ reply.likeCount || 0 }}
                      </button>
                      <button class="btn-reply" v-if="userStore.isLoggedIn" @click="startReply(reply)">回复</button>
                      <button class="btn-delete-comment" v-if="userStore.userInfo.id === reply.userId" @click="deleteComment(reply.id)">删除</button>
                    </div>
                    <p class="comment-content">{{ reply.content }}</p>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="no-comments" v-else>
            <span>🍃</span>
            <p>还没有评论，快来抢沙发吧~</p>
          </div>

          <div class="comment-pagination" v-if="commentTotalPages > 1">
            <button class="page-btn" :disabled="commentPage <= 1" @click="changeCommentPage(commentPage - 1)">上一页</button>
            <span class="page-info">{{ commentPage }} / {{ commentTotalPages }}</span>
            <button class="page-btn" :disabled="commentPage >= commentTotalPages" @click="changeCommentPage(commentPage + 1)">下一页</button>
          </div>
        </div>
      </div>

      <div class="blog-detail-sidebar" v-if="tocItems.length > 0">
        <div class="toc-widget">
          <h3>📑 目录</h3>
          <div class="toc-list">
            <a
              v-for="item in tocItems"
              :key="item.id"
              :class="['toc-item', `toc-h${item.level}`, { active: activeHeading === item.id }]"
              @click="scrollToHeading(item.id)"
            >{{ item.text }}</a>
          </div>
        </div>
      </div>
    </div>

    <transition name="fade">
      <div class="share-modal-overlay" v-if="showShareModal" @click.self="showShareModal = false">
        <div class="share-modal">
          <h3>分享博客 🔗</h3>
          <div class="share-options">
            <button class="share-option" @click="copyLink">
              <span class="share-icon">📋</span>
              <span>复制链接</span>
            </button>
            <button class="share-option" @click="shareToWeibo">
              <span class="share-icon">📢</span>
              <span>分享到微博</span>
            </button>
            <button class="share-option" @click="shareToQQ">
              <span class="share-icon">🐧</span>
              <span>分享到QQ</span>
            </button>
            <button class="share-option" @click="shareToTwitter">
              <span class="share-icon">🐦</span>
              <span>分享到Twitter</span>
            </button>
          </div>
          <div class="share-link-box">
            <input :value="shareLink" readonly class="share-link-input" ref="shareLinkRef" />
            <button class="btn-copy" @click="copyLink">复制</button>
          </div>
          <button class="btn-close-modal" @click="showShareModal = false">关闭</button>
        </div>
      </div>
    </transition>

    <transition name="fade">
      <div class="report-modal-overlay" v-if="showReportDialog" @click.self="showReportDialog = false">
        <div class="report-modal">
          <h3>🚩 举报博客</h3>
          <div class="report-reasons">
            <label v-for="reason in reportReasons" :key="reason" class="report-reason-item">
              <input type="radio" v-model="reportReason" :value="reason" />
              <span>{{ reason }}</span>
            </label>
          </div>
          <textarea
            v-model="reportDetail"
            class="report-textarea"
            placeholder="补充说明（可选）"
            :rows="3"
            maxlength="500"
          ></textarea>
          <div class="report-actions">
            <button class="btn-cancel-report" @click="showReportDialog = false">取消</button>
            <button class="btn-submit-report" @click="submitReport" :disabled="!reportReason">提交举报</button>
          </div>
        </div>
      </div>
    </transition>
  </div>

  <div class="loading-state" v-else>
    <span class="loading-icon">📖</span>
    <p>加载中...</p>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import request from '../utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getFullUrl } from '../utils/url'
import { formatTime } from '../utils/time'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const blog = ref(null)
const comments = ref([])
const commentContent = ref('')
const replyTarget = ref(null)
const showShareModal = ref(false)
const showReportDialog = ref(false)
const commentSectionRef = ref(null)
const shareLinkRef = ref(null)
const contentRef = ref(null)
const relatedBlogs = ref([])

const commentPage = ref(1)
const commentTotalPages = ref(1)
const totalComments = ref(0)
const commentPageSize = 20

const reportReason = ref('')
const reportDetail = ref('')
const reportReasons = ['垃圾广告', '抄袭侵权', '政治敏感', '色情低俗', '虚假信息', '恶意攻击', '其他']

const tocItems = ref([])
const activeHeading = ref('')

const shareLink = computed(() => `${window.location.origin}/blog/${route.params.id}`)

const isOwner = computed(() => {
  return userStore.isLoggedIn && blog.value && blog.value.userId === userStore.userInfo.id
})

const goUserProfile = (userId) => {
  if (!userId) return
  router.push(`/user/profile/${userId}`)
}

const goTagPage = (tag) => {
  router.push(`/blog/tag/${encodeURIComponent(tag)}`)
}

const goBlogDetail = (id) => {
  router.push(`/blog/${id}`)
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const isEdited = (blog) => {
  if (!blog.updatedAt || !blog.createdAt) return false
  const diff = Math.abs(new Date(blog.updatedAt).getTime() - new Date(blog.createdAt).getTime())
  return diff > 3000
}

const renderMarkdown = (text) => {
  if (!text) return ''

  const isRichHtml = /^[\s]*</.test(text) && /<(?:p|div|h[1-6]|table|blockquote|section|article|figure|img|ul|ol|pre|code)\b/i.test(text)

  if (isRichHtml) {
    return text.replace(/(<img\b[^>]*src=")([^"]+)("[^>]*>)/gi, (m, prefix, url, suffix) => {
      return prefix + getFullUrl(url) + suffix
    })
  }

  const htmlBlocks = []
  const saveHtml = (match) => {
    htmlBlocks.push(match)
    return `\x00HTML${htmlBlocks.length - 1}\x00`
  }

  let html = text
  html = html.replace(/```(\w*)\n([\s\S]*?)```/g, (m) => saveHtml(m))
  html = html.replace(/<(?:span|font|mark|u|sub|sup|kbd|details|summary|abbr|ruby|rt|rp)\b[^>]*>[\s\S]*?<\/(?:span|font|mark|u|sub|sup|kbd|details|summary|abbr|ruby|rt|rp)>/gi, saveHtml)
  html = html.replace(/<(?:p|div|h[1-6]|table|blockquote|section|article|header|footer|figure|figcaption)\b[^>]*style="[^"]*"[^>]*>[\s\S]*?<\/(?:p|div|h[1-6]|table|blockquote|section|article|header|footer|figure|figcaption)>/gi, saveHtml)
  html = html.replace(/<(?:img|br|hr)\b[^>]*\/?>/gi, saveHtml)

  html = html.replace(/&/g, '&amp;')
  html = html.replace(/</g, '&lt;')
  html = html.replace(/>/g, '&gt;')

  html = html.replace(/^### (.+)$/gm, '<h3>$1</h3>')
  html = html.replace(/^## (.+)$/gm, '<h2>$1</h2>')
  html = html.replace(/^# (.+)$/gm, '<h1>$1</h1>')
  html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
  html = html.replace(/\*(.+?)\*/g, '<em>$1</em>')
  html = html.replace(/==(.+?)==/g, '<mark>$1</mark>')
  html = html.replace(/~~(.+?)~~/g, '<del>$1</del>')
  html = html.replace(/`(.+?)`/g, '<code>$1</code>')
  html = html.replace(/^\- (.+)$/gm, '<li>$1</li>')
  html = html.replace(/^&gt; (.+)$/gm, '<blockquote>$1</blockquote>')
  html = html.replace(/!\[(.+?)\]\((.+?)\)/g, (m, alt, url) => `<img src="${getFullUrl(url)}" alt="${alt}" style="max-width:100%;border-radius:8px;" />`)
  html = html.replace(/\[(.+?)\]\((.+?)\)/g, (m, text, url) => `<a href="${getFullUrl(url)}" target="_blank" rel="noopener">${text}</a>`)
  html = html.replace(/---/g, '<hr/>')
  html = html.replace(/\n/g, '<br/>')

  html = html.replace(/\|(.+)\|/g, (m, row) => {
    const cells = row.split('|').map(c => c.trim())
    return '<tr>' + cells.map(c => `<td>${c}</td>`).join('') + '</tr>'
  })
  html = html.replace(/(<tr>[\s\S]*?<\/tr>)/g, '<table border="1" cellpadding="6" cellspacing="0" style="border-collapse:collapse;margin:10px 0;">$1</table>')

  html = html.replace(/\x00HTML(\d+)\x00/g, (_, idx) => htmlBlocks[parseInt(idx)])

  return html
}

const renderedContent = computed(() => renderMarkdown(blog.value?.content || ''))

const extractToc = () => {
  nextTick(() => {
    if (!contentRef.value) return
    const headings = contentRef.value.querySelectorAll('h1, h2, h3')
    const items = []
    headings.forEach((h, idx) => {
      const id = `heading-${idx}`
      h.id = id
      items.push({ id, text: h.textContent, level: parseInt(h.tagName[1]) })
    })
    tocItems.value = items
  })
}

const scrollToHeading = (id) => {
  const el = document.getElementById(id)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    activeHeading.value = id
  }
}

const handleScroll = () => {
  if (tocItems.value.length === 0) return
  for (let i = tocItems.value.length - 1; i >= 0; i--) {
    const el = document.getElementById(tocItems.value[i].id)
    if (el && el.getBoundingClientRect().top <= 120) {
      activeHeading.value = tocItems.value[i].id
      return
    }
  }
  activeHeading.value = tocItems.value.length > 0 ? tocItems.value[0].id : ''
}

const loadBlog = async () => {
  try {
    const res = await request.get(`/api/blog/detail/${route.params.id}`)
    blog.value = res
    extractToc()
  } catch (err) {
    ElMessage.error('博客不存在或已被删除')
    router.push('/blog')
  }
}

const loadComments = async () => {
  try {
    const res = await request.get('/api/blog/comments', {
      params: { blogId: route.params.id, page: commentPage.value, size: commentPageSize }
    })
    comments.value = res?.records || []
    totalComments.value = res?.total || 0
    commentTotalPages.value = res?.pages || 1
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
}

const loadRelatedBlogs = async () => {
  try {
    const res = await request.get(`/api/blog/related/${route.params.id}`, { params: { limit: 4 } })
    relatedBlogs.value = res || []
  } catch (err) { /* non-critical */ }
}

const changeCommentPage = (page) => {
  commentPage.value = page
  loadComments()
  if (commentSectionRef.value) {
    commentSectionRef.value.scrollIntoView({ behavior: 'smooth' })
  }
}

const handleLike = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const newCount = await request.post('/api/blog/like', null, { params: { blogId: blog.value.id } })
    blog.value.likeCount = newCount
    blog.value.hasLiked = !blog.value.hasLiked
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
}

const handleBookmark = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    if (blog.value.hasBookmarked) {
      await request.post('/api/blog/bookmark/remove', null, { params: { blogId: blog.value.id } })
      blog.value.bookmarkCount = Math.max(0, (blog.value.bookmarkCount || 0) - 1)
      blog.value.hasBookmarked = false
      ElMessage.success('已取消收藏')
    } else {
      await request.post('/api/blog/bookmark', null, { params: { blogId: blog.value.id } })
      blog.value.bookmarkCount = (blog.value.bookmarkCount || 0) + 1
      blog.value.hasBookmarked = true
      ElMessage.success('收藏成功')
    }
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
}

const handleShare = async () => {
  try {
    const newCount = await request.post('/api/blog/share', null, { params: { blogId: blog.value.id } })
    blog.value.shareCount = newCount
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
  showShareModal.value = true
}

const likeComment = async (comment) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const newCount = await request.post('/api/blog/comment/like', null, { params: { commentId: comment.id } })
    comment.likeCount = newCount
    comment.hasLiked = !comment.hasLiked
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
}

const submitReport = async () => {
  if (!reportReason.value) {
    ElMessage.warning('请选择举报原因')
    return
  }
  try {
    const reason = reportDetail.value.trim()
      ? `${reportReason.value}：${reportDetail.value.trim()}`
      : reportReason.value
    await request.post('/api/blog/report', null, {
      params: { blogId: blog.value.id, reason }
    })
    ElMessage.success('举报已提交，我们会尽快处理')
    showReportDialog.value = false
    reportReason.value = ''
    reportDetail.value = ''
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
}

const copyLink = async () => {
  try {
    await navigator.clipboard.writeText(shareLink.value)
    ElMessage.success('链接已复制到剪贴板')
  } catch (err) {
    if (shareLinkRef.value) {
      shareLinkRef.value.select()
      document.execCommand('copy')
      ElMessage.success('链接已复制到剪贴板')
    }
  }
}

const shareToWeibo = () => {
  const url = `https://service.weibo.com/share/share.php?url=${encodeURIComponent(shareLink.value)}&title=${encodeURIComponent(blog.value.title)}`
  window.open(url, '_blank', 'width=600,height=400')
}

const shareToQQ = () => {
  const url = `https://connect.qq.com/widget/shareqq/index.html?url=${encodeURIComponent(shareLink.value)}&title=${encodeURIComponent(blog.value.title)}&summary=${encodeURIComponent(blog.value.summary || '')}`
  window.open(url, '_blank', 'width=600,height=400')
}

const shareToTwitter = () => {
  const url = `https://twitter.com/intent/tweet?url=${encodeURIComponent(shareLink.value)}&text=${encodeURIComponent(blog.value.title)}`
  window.open(url, '_blank', 'width=600,height=400')
}

const scrollToComments = () => {
  if (commentSectionRef.value) {
    commentSectionRef.value.scrollIntoView({ behavior: 'smooth' })
  }
}

const startReply = (comment) => {
  replyTarget.value = {
    id: comment.id,
    userId: comment.userId,
    nickname: comment.nickname || '萌友'
  }
  commentContent.value = ''
  if (commentSectionRef.value) {
    commentSectionRef.value.scrollIntoView({ behavior: 'smooth' })
  }
}

const cancelReply = () => {
  replyTarget.value = null
}

const submitComment = async () => {
  if (!commentContent.value.trim()) return

  try {
    const payload = {
      blogId: blog.value.id,
      content: commentContent.value.trim()
    }
    if (replyTarget.value) {
      payload.parentId = replyTarget.value.id
      payload.replyToUserId = replyTarget.value.userId
    }

    await request.post('/api/blog/comment/add', payload)
    ElMessage.success('评论成功')
    commentContent.value = ''
    replyTarget.value = null
    await loadComments()
  } catch (err) {
    ElMessage.error('评论失败')
  }
}

const deleteComment = async (commentId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '提示', { type: 'warning' })
    await request.delete(`/api/blog/comment/${commentId}`)
    ElMessage.success('评论已删除')
    await loadComments()
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
    }
  }
}

const handleDelete = async () => {
  try {
    await ElMessageBox.confirm('确定要删除这篇博客吗？此操作不可恢复', '提示', { type: 'warning' })
    await request.delete(`/api/blog/${blog.value.id}`)
    ElMessage.success('博客已删除')
    router.push('/blog')
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
    }
  }
}

onMounted(() => {
  loadBlog()
  loadComments()
  loadRelatedBlogs()
  window.addEventListener('scroll', handleScroll)
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', handleScroll)
})
</script>

<style scoped>
.blog-detail-container { max-width: 1100px; margin: 0 auto; padding: 20px; color: #5c4b4d; }

.blog-detail-layout { display: grid; grid-template-columns: 1fr 220px; gap: 25px; }
.blog-detail-main { min-width: 0; }

.blog-detail-card { background: white; border-radius: 20px; overflow: hidden; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.blog-cover-full { width: 100%; max-height: 400px; overflow: hidden; }
.blog-cover-full img { width: 100%; height: 100%; object-fit: cover; }

.blog-detail-body { padding: 40px 50px; }

.blog-detail-header { margin-bottom: 30px; padding-bottom: 25px; border-bottom: 1px dashed #f0f0f0; }
.title-row { display: flex; align-items: center; gap: 12px; }
.blog-detail-title { font-size: 2rem; font-weight: 900; color: #5c4b4d; margin: 0; line-height: 1.4; flex: 1; }
.top-badge { background: #ff85a1; color: white; padding: 4px 12px; border-radius: 12px; font-size: 0.8rem; font-weight: bold; white-space: nowrap; }

.blog-detail-meta { display: flex; align-items: center; gap: 25px; margin: 20px 0 15px; flex-wrap: wrap; }
.author-section { display: flex; align-items: center; gap: 10px; cursor: pointer; }
.author-avatar {
  width: 40px; height: 40px; background: #FFF0F3; border-radius: 50%;
  display: flex; justify-content: center; align-items: center; font-size: 1.2rem; overflow: hidden;
}
.avatar-img { width: 100%; height: 100%; border-radius: 50%; object-fit: cover; }
.author-name { font-weight: 600; color: #5c4b4d; font-size: 1rem; }
.author-section:hover .author-name { color: #ff85a1; }
.meta-info { display: flex; gap: 15px; color: #bbaaaa; font-size: 0.9rem; flex-wrap: wrap; }

.blog-tags { display: flex; gap: 8px; flex-wrap: wrap; }
.tag { background: #FFF0F3; color: #ff85a1; padding: 4px 14px; border-radius: 15px; font-size: 0.85rem; cursor: pointer; transition: 0.2s; }
.tag:hover { background: #ff85a1; color: white; }

.blog-content { line-height: 1.9; font-size: 1.05rem; color: #4a4a4a; word-break: break-word; }
.blog-content :deep(h1) { font-size: 1.6rem; margin: 30px 0 15px; border-bottom: 2px solid #f0f0f0; padding-bottom: 10px; color: #5c4b4d; }
.blog-content :deep(h2) { font-size: 1.4rem; margin: 25px 0 12px; color: #5c4b4d; }
.blog-content :deep(h3) { font-size: 1.2rem; margin: 20px 0 10px; color: #5c4b4d; }
.blog-content :deep(strong) { color: #5c4b4d; }
.blog-content :deep(code) { background: #f5f5f5; padding: 2px 8px; border-radius: 4px; font-size: 0.9em; color: #ff85a1; }
.blog-content :deep(pre) { background: #f8f8f8; padding: 20px; border-radius: 12px; overflow-x: auto; margin: 15px 0; }
.blog-content :deep(pre code) { background: none; padding: 0; color: #5c4b4d; font-size: 0.9rem; }
.blog-content :deep(blockquote) { border-left: 4px solid #ffb6c1; padding: 12px 20px; margin: 15px 0; background: #fff8f9; border-radius: 0 12px 12px 0; color: #7d6a6c; }
.blog-content :deep(hr) { border: none; border-top: 1px solid #f0f0f0; margin: 30px 0; }
.blog-content :deep(img) { max-width: 100%; border-radius: 10px; margin: 15px 0; }
.blog-content :deep(a) { color: #ff85a1; text-decoration: none; }
.blog-content :deep(a:hover) { text-decoration: underline; }
.blog-content :deep(li) { margin-left: 20px; margin-bottom: 5px; }
.blog-content :deep(ul), .blog-content :deep(ol) { padding-left: 20px; margin: 10px 0; }
.blog-content :deep(table) { border-collapse: collapse; width: 100%; margin: 15px 0; font-size: 0.95rem; }
.blog-content :deep(th), .blog-content :deep(td) { border: 1px solid #e0e0e0; padding: 8px 12px; text-align: left; }
.blog-content :deep(th) { background: #fafafa; font-weight: bold; color: #5c4b4d; }
.blog-content :deep(tr:nth-child(even)) { background: #fafafa; }
.blog-content :deep(mark) { background: #fff3cd; padding: 1px 4px; border-radius: 3px; }
.blog-content :deep(p) { margin: 10px 0; }
.blog-content :deep(figure) { margin: 15px 0; text-align: center; }
.blog-content :deep(figcaption) { font-size: 0.85rem; color: #8c7b7d; margin-top: 5px; }
.blog-content :deep(video) { max-width: 100%; border-radius: 10px; }
.blog-content :deep(iframe) { max-width: 100%; border-radius: 10px; }

.blog-actions {
  display: flex; gap: 25px; padding: 25px 0; margin-top: 30px;
  border-top: 1px dashed #f0f0f0; color: #8c7b7d; flex-wrap: wrap;
}
.action-item { display: flex; align-items: center; gap: 6px; cursor: pointer; transition: 0.3s; font-size: 1rem; }
.action-item:hover, .action-item.active { color: #ff85a1; }
.action-item.active .icon { transform: scale(1.1); }
.action-report { margin-left: auto; font-size: 0.9rem; color: #bbaaaa; }
.action-report:hover { color: #ff6b8e; }

.blog-owner-actions { display: flex; gap: 12px; padding-top: 15px; border-top: 1px dashed #f0f0f0; }
.btn-edit {
  background: #f5f5f5; color: #5c4b4d; border: none; padding: 8px 20px;
  border-radius: 20px; cursor: pointer; transition: 0.3s;
}
.btn-edit:hover { background: #eee; }
.btn-delete {
  background: none; color: #ff6b8e; border: 1px solid #ff6b8e; padding: 8px 20px;
  border-radius: 20px; cursor: pointer; transition: 0.3s;
}
.btn-delete:hover { background: #fff0f3; }

.related-section { background: white; border-radius: 20px; padding: 25px 30px; margin-top: 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.section-title { font-size: 1.1rem; margin: 0 0 20px 0; color: #5c4b4d; }
.related-list { display: grid; grid-template-columns: repeat(2, 1fr); gap: 15px; }
.related-card {
  display: flex; gap: 12px; padding: 12px; border-radius: 12px; cursor: pointer;
  border: 1px solid #f0f0f0; transition: 0.3s;
}
.related-card:hover { border-color: #ffb6c1; background: #fff8f9; transform: translateY(-2px); }
.related-cover { width: 80px; height: 60px; border-radius: 8px; overflow: hidden; flex-shrink: 0; }
.related-cover img { width: 100%; height: 100%; object-fit: cover; }
.related-info { flex: 1; min-width: 0; }
.related-info h4 { font-size: 0.9rem; margin: 0 0 8px 0; color: #5c4b4d; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.related-meta { display: flex; gap: 10px; font-size: 0.78rem; color: #bbaaaa; }

.comment-section {
  background: white; border-radius: 20px; padding: 30px 40px; margin-top: 25px;
  box-shadow: 0 4px 15px rgba(0,0,0,0.02);
}
.comment-title { font-size: 1.2rem; margin: 0 0 25px 0; color: #5c4b4d; }

.comment-input-box {
  display: flex; gap: 15px; margin-bottom: 30px; padding-bottom: 25px;
  border-bottom: 1px dashed #f0f0f0;
}
.comment-input-box .comment-avatar { flex-shrink: 0; }
.comment-input-area { flex: 1; }
.reply-hint {
  display: flex; align-items: center; gap: 8px; margin-bottom: 8px;
  font-size: 0.9rem; color: #ff85a1; background: #fff0f3; padding: 6px 12px;
  border-radius: 8px; width: fit-content;
}
.btn-cancel-reply {
  background: none; border: none; color: #bbaaaa; cursor: pointer; font-size: 1rem; padding: 0;
}
.btn-cancel-reply:hover { color: #ff6b8e; }
.comment-textarea {
  width: 100%; border: 1px solid #f0f0f0; border-radius: 12px; padding: 12px 15px;
  font-size: 0.95rem; resize: none; outline: none; background: #fafafa;
  font-family: inherit; box-sizing: border-box;
}
.comment-textarea:focus { border-color: #ffb6c1; background: white; box-shadow: 0 0 0 3px rgba(255,182,193,0.2); }
.btn-submit-comment {
  margin-top: 10px; background: #ff85a1; color: white; border: none;
  padding: 8px 24px; border-radius: 20px; cursor: pointer; font-weight: bold; transition: 0.3s;
}
.btn-submit-comment:hover { background: #ff6b8e; }
.btn-submit-comment:disabled { background: #f5c6cb; cursor: not-allowed; }

.login-hint { text-align: center; padding: 25px; color: #bbaaaa; margin-bottom: 25px; border-bottom: 1px dashed #f0f0f0; }
.login-hint p { margin: 0 0 10px 0; }
.btn-login {
  background: #ff85a1; color: white; border: none; padding: 8px 24px;
  border-radius: 20px; cursor: pointer; font-weight: bold;
}

.comment-list { display: flex; flex-direction: column; gap: 20px; }
.comment-item { padding-bottom: 15px; border-bottom: 1px solid #f5f5f5; }
.comment-item:last-child { border-bottom: none; }

.comment-main { display: flex; gap: 12px; }
.comment-avatar {
  width: 40px; height: 40px; background: #FFF0F3; border-radius: 50%;
  display: flex; justify-content: center; align-items: center; font-size: 1.1rem;
  overflow: hidden; flex-shrink: 0;
}
.comment-avatar.small { width: 32px; height: 32px; font-size: 0.9rem; }
.comment-body { flex: 1; }
.comment-header { display: flex; align-items: center; gap: 10px; margin-bottom: 6px; flex-wrap: wrap; }
.comment-user { font-weight: 600; color: #5c4b4d; font-size: 0.95rem; }
.clickable-name { cursor: pointer; transition: 0.2s; }
.clickable-name:hover { color: #ff85a1; }
.comment-time { font-size: 0.8rem; color: #bbaaaa; }
.btn-like-comment {
  background: none; border: none; cursor: pointer; font-size: 0.82rem;
  color: #bbaaaa; padding: 0; transition: 0.2s;
}
.btn-like-comment:hover { color: #ff85a1; }
.btn-like-comment.liked { color: #ff85a1; }
.btn-reply {
  background: none; border: none; color: #bbaaaa; cursor: pointer;
  font-size: 0.85rem; padding: 0; transition: 0.2s;
}
.btn-reply:hover { color: #ff85a1; }
.btn-delete-comment {
  background: none; border: none; color: #bbaaaa; cursor: pointer;
  font-size: 0.85rem; padding: 0; transition: 0.2s; margin-left: auto;
}
.btn-delete-comment:hover { color: #ff6b8e; }
.comment-content { color: #555; font-size: 0.95rem; line-height: 1.6; margin: 0; }

.reply-list { margin-left: 52px; margin-top: 12px; display: flex; flex-direction: column; gap: 12px; padding-left: 15px; border-left: 2px solid #f5f5f5; }
.reply-item { display: flex; gap: 10px; }
.reply-to { font-size: 0.85rem; color: #bbaaaa; }
.reply-to .clickable-name { color: #ff85a1; font-weight: 500; }

.no-comments { text-align: center; padding: 30px 0; color: #bbaaaa; }
.no-comments span { font-size: 2rem; display: block; margin-bottom: 8px; }
.no-comments p { margin: 0; font-size: 0.95rem; }

.comment-pagination { display: flex; justify-content: center; align-items: center; gap: 20px; padding: 20px 0 0; }
.page-btn {
  background: white; border: 1px solid #f0f0f0; padding: 6px 16px; border-radius: 20px;
  cursor: pointer; color: #5c4b4d; transition: 0.3s; font-size: 0.9rem;
}
.page-btn:hover:not(:disabled) { border-color: #ff85a1; color: #ff85a1; }
.page-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.page-info { color: #8c7b7d; font-size: 0.9rem; }

.blog-detail-sidebar { position: relative; }
.toc-widget {
  background: white; border-radius: 20px; padding: 20px; box-shadow: 0 4px 15px rgba(0,0,0,0.02);
  position: sticky; top: 20px; max-height: calc(100vh - 40px); overflow-y: auto;
}
.toc-widget h3 { margin: 0 0 15px 0; font-size: 1rem; color: #5c4b4d; border-bottom: 1px dashed #f0f0f0; padding-bottom: 10px; }
.toc-list { display: flex; flex-direction: column; gap: 6px; }
.toc-item {
  display: block; font-size: 0.82rem; color: #8c7b7d; cursor: pointer;
  transition: 0.2s; text-decoration: none; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.toc-item:hover { color: #ff85a1; }
.toc-item.active { color: #ff85a1; font-weight: 600; }
.toc-h1 { padding-left: 0; }
.toc-h2 { padding-left: 12px; }
.toc-h3 { padding-left: 24px; }

.share-modal-overlay, .report-modal-overlay {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.4); display: flex; justify-content: center; align-items: center;
  z-index: 200;
}
.share-modal, .report-modal {
  background: white; border-radius: 20px; padding: 30px; width: 420px; max-width: 90vw;
  box-shadow: 0 8px 30px rgba(0,0,0,0.15);
}
.share-modal h3, .report-modal h3 { margin: 0 0 20px 0; font-size: 1.2rem; color: #5c4b4d; text-align: center; }
.share-options { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-bottom: 20px; }
.share-option {
  display: flex; flex-direction: column; align-items: center; gap: 8px;
  background: #fafafa; border: 1px solid #f0f0f0; border-radius: 12px; padding: 15px 8px;
  cursor: pointer; transition: 0.3s;
}
.share-option:hover { border-color: #ffb6c1; background: #fff0f3; }
.share-icon { font-size: 1.5rem; }
.share-option span:last-child { font-size: 0.8rem; color: #8c7b7d; }
.share-link-box { display: flex; gap: 8px; margin-bottom: 15px; }
.share-link-input {
  flex: 1; border: 1px solid #f0f0f0; border-radius: 10px; padding: 10px 12px;
  font-size: 0.85rem; outline: none; background: #fafafa; color: #5c4b4d;
}
.btn-copy {
  background: #ff85a1; color: white; border: none; padding: 0 20px;
  border-radius: 10px; cursor: pointer; font-weight: bold;
}
.btn-close-modal {
  width: 100%; background: #f5f5f5; color: #5c4b4d; border: none;
  padding: 10px; border-radius: 12px; cursor: pointer; font-size: 0.95rem; transition: 0.3s;
}
.btn-close-modal:hover { background: #eee; }

.report-reasons { display: flex; flex-direction: column; gap: 10px; margin-bottom: 15px; }
.report-reason-item {
  display: flex; align-items: center; gap: 8px; cursor: pointer;
  font-size: 0.95rem; color: #5c4b4d;
}
.report-reason-item input[type="radio"] { accent-color: #ff85a1; }
.report-textarea {
  width: 100%; border: 1px solid #f0f0f0; border-radius: 12px; padding: 12px;
  font-size: 0.9rem; resize: none; outline: none; background: #fafafa;
  font-family: inherit; box-sizing: border-box; margin-bottom: 15px;
}
.report-textarea:focus { border-color: #ffb6c1; background: white; }
.report-actions { display: flex; gap: 12px; justify-content: flex-end; }
.btn-cancel-report {
  background: #f5f5f5; color: #5c4b4d; border: none; padding: 8px 20px;
  border-radius: 20px; cursor: pointer; transition: 0.3s;
}
.btn-cancel-report:hover { background: #eee; }
.btn-submit-report {
  background: #ff85a1; color: white; border: none; padding: 8px 20px;
  border-radius: 20px; cursor: pointer; font-weight: bold; transition: 0.3s;
}
.btn-submit-report:hover { background: #ff6b8e; }
.btn-submit-report:disabled { background: #f5c6cb; cursor: not-allowed; }

.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

.loading-state { text-align: center; padding: 100px 0; color: #bbaaaa; }
.loading-icon { font-size: 3rem; display: block; margin-bottom: 15px; }

:root[data-theme="dark"] .blog-detail-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-detail-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .blog-detail-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-detail-header { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .author-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .author-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .meta-info { color: var(--cute-text-sub); }
:root[data-theme="dark"] .tag { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .blog-content { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-content :deep(h1), :root[data-theme="dark"] .blog-content :deep(h2), :root[data-theme="dark"] .blog-content :deep(h3) { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-content :deep(h1) { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .blog-content :deep(code) { background: var(--cute-code-bg); }
:root[data-theme="dark"] .blog-content :deep(pre) { background: var(--cute-code-bg); }
:root[data-theme="dark"] .blog-content :deep(pre code) { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-content :deep(blockquote) { background: var(--cute-hover-bg); border-left-color: var(--cute-primary); color: var(--cute-text-sub); }
:root[data-theme="dark"] .blog-content :deep(hr) { border-top-color: var(--cute-border); }
:root[data-theme="dark"] .blog-content :deep(th) { background: var(--cute-input-bg); color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-content :deep(td) { border-color: var(--cute-border); }
:root[data-theme="dark"] .blog-content :deep(tr:nth-child(even)) { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .blog-content :deep(mark) { background: #3a3520; color: #f0e68c; }
:root[data-theme="dark"] .blog-actions { border-top-color: var(--cute-border); color: var(--cute-text-sub); }
:root[data-theme="dark"] .blog-owner-actions { border-top-color: var(--cute-border); }
:root[data-theme="dark"] .btn-edit { background: var(--cute-input-bg); color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-delete { background: transparent; border-color: var(--cute-primary); color: var(--cute-primary); }
:root[data-theme="dark"] .btn-delete:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .related-section { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .section-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .related-card { border-color: var(--cute-border); }
:root[data-theme="dark"] .related-card:hover { border-color: var(--cute-primary); background: var(--cute-hover-bg); }
:root[data-theme="dark"] .related-info h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .related-meta { color: var(--cute-text-sub); }
:root[data-theme="dark"] .comment-section { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .comment-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-input-box { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .comment-textarea { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-textarea:focus { background: var(--cute-hover-bg); border-color: var(--cute-primary); }
:root[data-theme="dark"] .reply-hint { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .login-hint { color: var(--cute-text-sub); border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .comment-user { color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-time { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-like-comment { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-like-comment:hover { color: var(--cute-primary); }
:root[data-theme="dark"] .btn-like-comment.liked { color: var(--cute-primary); }
:root[data-theme="dark"] .btn-reply { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-reply:hover { color: var(--cute-primary); }
:root[data-theme="dark"] .btn-delete-comment { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-delete-comment:hover { color: var(--cute-primary); }
:root[data-theme="dark"] .comment-content { color: var(--cute-text-sub); }
:root[data-theme="dark"] .reply-list { border-left-color: var(--cute-border); }
:root[data-theme="dark"] .reply-to { color: var(--cute-text-sub); }
:root[data-theme="dark"] .no-comments { color: var(--cute-text-sub); }
:root[data-theme="dark"] .comment-item { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .page-btn { background: var(--cute-bg-card); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .toc-widget { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .toc-widget h3 { color: var(--cute-text-main); border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .toc-item { color: var(--cute-text-sub); }
:root[data-theme="dark"] .toc-item:hover { color: var(--cute-primary); }
:root[data-theme="dark"] .toc-item.active { color: var(--cute-primary); }
:root[data-theme="dark"] .share-modal, :root[data-theme="dark"] .report-modal { background: var(--cute-bg-card); }
:root[data-theme="dark"] .share-modal h3, :root[data-theme="dark"] .report-modal h3 { color: var(--cute-text-main); }
:root[data-theme="dark"] .share-option { background: var(--cute-hover-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .share-option:hover { border-color: var(--cute-primary); background: var(--cute-tag-bg); }
:root[data-theme="dark"] .share-option span:last-child { color: var(--cute-text-sub); }
:root[data-theme="dark"] .share-link-input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-close-modal { background: var(--cute-input-bg); color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-close-modal:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .report-reason-item { color: var(--cute-text-main); }
:root[data-theme="dark"] .report-textarea { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-cancel-report { background: var(--cute-input-bg); color: var(--cute-text-main); }
:root[data-theme="dark"] .loading-state { color: var(--cute-text-sub); }

@media (max-width: 768px) {
  .blog-detail-layout { grid-template-columns: 1fr; }
  .blog-detail-sidebar { display: none; }
  .blog-detail-body { padding: 25px 20px; }
  .related-list { grid-template-columns: 1fr; }
  .comment-section { padding: 20px; }
}
</style>
