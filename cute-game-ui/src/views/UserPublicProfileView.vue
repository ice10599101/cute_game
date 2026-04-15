<template>
  <div class="user-profile-container">
    <div class="profile-banner">
      <div class="banner-bg"></div>
      <div class="profile-card" v-if="profileData.id">
        <div class="avatar-section">
          <img v-if="profileData.avatar" :src="getFullUrl(profileData.avatar)" class="avatar-img" />
          <div v-else class="avatar-placeholder">🐱</div>
        </div>
        <div class="info-section">
          <div class="name-row">
            <h1 class="nickname">{{ profileData.nickname || '未设置昵称' }}</h1>
          </div>
          <p class="username">@{{ profileData.username }}<span class="uid-text"> · UID: {{ profileData.id }}</span></p>
          <p class="signature" v-if="profileData.signature">{{ profileData.signature }}</p>
          <p class="signature hidden-field" v-else>该用户设置了签名不公开</p>
          <div class="meta-row">
            <span v-if="profileData.gender === 1">👦 小哥哥</span>
            <span v-else-if="profileData.gender === 2">👧 小姐姐</span>
            <span v-else>🤫 保密</span>
            <span v-if="profileData.birthday">🎂 {{ profileData.birthday }}</span>
            <span v-else class="hidden-field">🎂 生日未公开</span>
            <span v-if="profileData.region">📍 {{ profileData.region }}</span>
            <span v-else class="hidden-field">📍 地区未公开</span>
            <span v-if="profileData.job">💼 {{ profileData.job }}</span>
            <span v-else class="hidden-field">💼 职业未公开</span>
            <span>🕐 加入于 {{ formatDate(profileData.createdAt) }}</span>
          </div>
        </div>
        <div class="action-section" v-if="userStore.isLoggedIn && profileData.id !== userStore.userInfo.id">
          <el-button :type="isFollowing ? 'default' : 'primary'" round @click="toggleFollow" class="follow-btn">
            {{ isFollowing ? '✓ 已关注' : '+ 关注' }}
          </el-button>
          <el-button type="primary" round @click="sendMessage" class="message-btn">
            💬 私信
          </el-button>
          <el-button :type="isBlocked ? 'default' : 'danger'" round @click="toggleBlock" class="block-btn" plain>
            {{ isBlocked ? '✓ 已拉黑' : '🚫 拉黑' }}
          </el-button>
        </div>
        <div class="action-section" v-else-if="profileData.id === userStore.userInfo.id">
          <el-button type="primary" round @click="$router.push('/user/home')" class="edit-btn">
            ✏️ 我的主页
          </el-button>
        </div>
      </div>
    </div>

    <div class="stats-bar">
      <div class="stat-block">
        <div class="stat-num gold">💰 {{ profileData.coins || 0 }}</div>
        <div class="stat-label">金币</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block">
        <div class="stat-num">📅 {{ profileData.signInDays || 0 }}</div>
        <div class="stat-label">连续签到</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block">
        <router-link :to="`/user/following/${profileData.id}`" class="stat-link">
          <div class="stat-num pink">💜 {{ followingCount }}</div>
          <div class="stat-label">关注</div>
        </router-link>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block">
        <router-link :to="`/user/followers/${profileData.id}`" class="stat-link">
          <div class="stat-num pink">💕 {{ followerCount }}</div>
          <div class="stat-label">粉丝</div>
        </router-link>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block">
        <div class="stat-num">📝 {{ posts.length }}</div>
        <div class="stat-label">动态</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block">
        <div class="stat-num">🏆 {{ achievements.length }}</div>
        <div class="stat-label">成就</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block">
        <div class="stat-num">📝 {{ userBlogs.length }}</div>
        <div class="stat-label">博客</div>
      </div>
    </div>

    <div class="main-content">
      <div class="content-left">
        <div class="section-card" v-if="showAchievements">
          <div class="section-header">
            <h2><span class="sec-icon">🏆</span> 成就墙</h2>
          </div>
          <div v-if="achievements.length > 0" class="achievement-grid">
            <div class="achievement-item" v-for="item in achievements" :key="item.id">
              <div class="ach-icon">
                <img v-if="item.iconUrl" :src="getFullUrl(item.iconUrl)" class="ach-icon-img" />
                <span v-else>🏅</span>
              </div>
              <div class="ach-info">
                <h4>{{ item.name }}</h4>
                <p>{{ item.description }}</p>
                <span class="ach-reward">+{{ item.rewardCoins }} 💰</span>
              </div>
            </div>
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">🏆</div>
            <p>还没有解锁成就</p>
          </div>
        </div>
        <div class="section-card" v-else>
          <div class="section-header">
            <h2><span class="sec-icon">🔒</span> 成就墙</h2>
          </div>
          <div class="empty-placeholder">
            <div class="empty-icon">🔒</div>
            <p>该用户设置了成就不公开</p>
          </div>
        </div>

        <div class="section-card">
          <div class="section-header">
            <h2><span class="sec-icon">📝</span> TA的博客</h2>
          </div>
          <div v-if="userBlogs.length > 0" class="blog-list">
            <BlogCard v-for="blog in userBlogs" :key="blog.id" :blog="blog" :show-top-badge="false" @navigate="(blog) => $router.push(`/blog/${blog.id}`)" />
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">📝</div>
            <p>还没有发布博客</p>
          </div>
        </div>

        <div class="section-card" v-if="showPosts">
          <div class="section-header">
            <h2><span class="sec-icon">💬</span> TA的动态</h2>
          </div>
          <div v-if="posts.length > 0" class="post-list">
            <PostCard v-for="post in posts.slice(0, 5)" :key="post.id" :post="post" :show-favorite="true" />
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">💬</div>
            <p>还没有发布动态</p>
          </div>
        </div>
        <div class="section-card" v-else>
          <div class="section-header">
            <h2><span class="sec-icon">🔒</span> TA的动态</h2>
          </div>
          <div class="empty-placeholder">
            <div class="empty-icon">🔒</div>
            <p>该用户设置了动态不公开</p>
          </div>
        </div>
      </div>

      <div class="content-right">
        <div class="section-card" v-if="showGameScore">
          <div class="section-header">
            <h2><span class="sec-icon">🎮</span> 游戏战绩</h2>
          </div>
          <div v-if="hotGames.length > 0" class="game-score-list">
            <div class="game-score-item" v-for="game in hotGames" :key="game.id">
              <div class="gs-icon">{{ game.icon || '🎮' }}</div>
              <div class="gs-info">
                <h4>{{ game.name }}</h4>
                <p v-if="gameScores[game.id]">
                  排名 #{{ gameScores[game.id].rank || '-' }} · {{ gameScores[game.id].score || 0 }} 分
                </p>
                <p v-else class="no-record">暂无记录</p>
              </div>
            </div>
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">🎮</div>
            <p>暂无游戏数据</p>
          </div>
        </div>
        <div class="section-card" v-else>
          <div class="section-header">
            <h2><span class="sec-icon">🔒</span> 游戏战绩</h2>
          </div>
          <div class="empty-placeholder">
            <div class="empty-icon">🔒</div>
            <p>该用户设置了战绩不公开</p>
          </div>
        </div>

        <div class="section-card" v-if="showBoard">
          <div class="section-header">
            <h2><span class="sec-icon">💬</span> 留言板</h2>
          </div>
          <div class="board-input-row" v-if="userStore.isLoggedIn">
            <el-input v-model="newMessage" placeholder="给TA留言..." maxlength="200" size="small" @keyup.enter="leaveMessage" />
            <el-button type="primary" size="small" @click="leaveMessage" :disabled="!newMessage.trim()">发送</el-button>
          </div>
          <div v-if="boardMessages.length > 0" class="message-list">
            <div class="msg-item" v-for="msg in boardMessages" :key="msg.id">
              <div class="msg-avatar">
                <img v-if="msg.visitorAvatar" :src="getFullUrl(msg.visitorAvatar)" class="msg-avatar-img" />
                <span v-else>🐱</span>
              </div>
              <div class="msg-body">
                <div class="msg-header">
                  <span class="msg-name clickable-name" @click="goUserProfile(msg.visitorId)">{{ msg.visitorNickname || '匿名' }}</span>
                  <span class="msg-time">{{ msg.createTime }}</span>
                </div>
                <p class="msg-content">{{ msg.content }}</p>
              </div>
            </div>
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">💬</div>
            <p>还没有人留言，来抢沙发吧~</p>
          </div>
        </div>
        <div class="section-card" v-else>
          <div class="section-header">
            <h2><span class="sec-icon">🔒</span> 留言板</h2>
          </div>
          <div class="empty-placeholder">
            <div class="empty-icon">🔒</div>
            <p>该用户关闭了留言板</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import { getFullUrl } from '../utils/url'
import PostCard from '../components/PostCard.vue'
import BlogCard from '../components/BlogCard.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const targetUserId = ref(route.params.userId)

// === 数据状态 ===
const profileData = ref({})
const posts = ref([])
const achievements = ref([])
const followingCount = ref(0)
const followerCount = ref(0)
const boardMessages = ref([])
const newMessage = ref('')
const hotGames = ref([])
const gameScores = reactive({})
const userBlogs = ref([])

// === 隐私控制 ===
const isFollowing = ref(false)
const isBlocked = ref(false)
const showAchievements = ref(true)
const showPosts = ref(true)
const showGameScore = ref(true)
const showBoard = ref(true)

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const goUserProfile = (userId) => {
  if (!userId) return
  if (userStore.isLoggedIn && userId === userStore.userInfo.id) {
    router.push('/user/home')
  } else {
    router.push(`/user/profile/${userId}`)
  }
}

// === 加载公开资料 ===
const loadProfile = async () => {
  try {
    const res = await request.get(`/api/user/public-profile?userId=${targetUserId.value}`)
    if (res) profileData.value = res
  } catch (err) {
    ElMessage.error('该用户不存在')
    router.push('/')
  }
}

// === 🌟 核心修复：加载隐私设置（决定哪些模块可见）走公开通道 ===
const loadPrivacySettings = async () => {
  try {
    const res = await request.get(`/api/user/public-privacy?userId=${targetUserId.value}`)
    if (res) {
      showAchievements.value = res.showAchievements === 1
      showPosts.value = res.showPosts === 1
      showGameScore.value = res.showGameScore === 1
      showBoard.value = res.showBoard === 1
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

// === 加载统计数据和内容 ===
const loadAllData = async () => {
  const results = await Promise.allSettled([
    request.get(`/api/post/my-list?userId=${targetUserId.value}`).catch(() => []),
    request.get(`/api/achievement/my-list?userId=${targetUserId.value}`).catch(() => []),
    request.get(`/api/board/list?ownerId=${targetUserId.value}`).catch(() => []),
    request.get('/api/game/hot-list').catch(() => []),
    request.get('/api/blog/user-list', { params: { userId: targetUserId.value, size: 10 } }).catch(() => [])
  ])

  const rawPosts = results[0].status === 'fulfilled' ? (results[0].value || []) : []
  posts.value = rawPosts.map(post => ({
    id: post.id,
    userId: post.userId,
    content: post.content,
    images: post.images,
    likeCount: post.likeCount,
    commentCount: post.commentCount || 0,
    hasLiked: post.hasLiked || false,
    commentList: [],
    createTime: post.createdAt || post.createTime,
    avatar: post.authorAvatar || profileData.value.avatar,
    nickname: post.authorName || profileData.value.nickname,
    username: profileData.value.username
  }))
  achievements.value = results[1].status === 'fulfilled' ? (results[1].value || []) : []
  boardMessages.value = results[2].status === 'fulfilled' ? (results[2].value || []) : []
  hotGames.value = results[3].status === 'fulfilled' ? (results[3].value || []) : []

  const blogRes = results[4].status === 'fulfilled' ? results[4].value : null
  userBlogs.value = blogRes?.records || (Array.isArray(blogRes) ? blogRes : [])

  // 加载游戏排名
  for (const game of hotGames.value) {
    try {
      const rankRes = await request.get(`/api/game-score/my-rank?gameId=${game.id}&type=all&userId=${targetUserId.value}`)
      if (rankRes) gameScores[game.id] = rankRes
    } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
  }
}

// === 加载关注状态 ===
const loadFollowStatus = async () => {
  if (!userStore.isLoggedIn) return
  try {
    const res = await request.get(`/api/relation/status?targetUserId=${targetUserId.value}`)
    isFollowing.value = res?.isFollowing || false
    // 加载粉丝和关注数
    followingCount.value = res?.followingCount || 0
    followerCount.value = res?.followerCount || 0
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

// === 关注/取消关注 ===
const toggleFollow = async () => {
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录~')
  try {
    await request.post('/api/relation/toggle', null, { params: { targetUserId: targetUserId.value } })
    isFollowing.value = !isFollowing.value
    ElMessage.success(isFollowing.value ? '关注成功' : '已取消关注')
    // 重新加载关注状态和数量
    await loadFollowStatus()
  } catch (err) {
    ElMessage.error('操作失败，请重试')
  }
}

// === 发送私信 ===
const sendMessage = () => {
  router.push(`/message?userId=${targetUserId.value}`)
}

// === 拉黑/取消拉黑 ===
const toggleBlock = async () => {
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录~')
  try {
    if (isBlocked.value) {
      await request.post('/api/blacklist/remove', null, {
        params: { blockedUserId: targetUserId.value }
      })
      isBlocked.value = false
      ElMessage.success('已解除拉黑')
    } else {
      await request.post('/api/blacklist/add', null, {
        params: { blockedUserId: targetUserId.value }
      })
      isBlocked.value = true
      ElMessage.success('已拉黑该用户')
    }
  } catch (err) {
    ElMessage.error(err.message || '操作失败')
  }
}

// === 检查是否被拉黑 ===
const checkBlocked = async () => {
  if (!userStore.isLoggedIn) return
  try {
    const res = await request.get('/api/blacklist/list')
    if (res && Array.isArray(res)) {
      isBlocked.value = res.some(user => user.id === parseInt(targetUserId.value))
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

// === 留言 ===
const leaveMessage = async () => {
  if (!newMessage.value.trim()) return
  try {
    await request.post('/api/board/leave', null, {
      params: { ownerId: targetUserId.value, content: newMessage.value.trim() }
    })
    newMessage.value = ''
    ElMessage.success('留言成功~')
    const res = await request.get(`/api/board/list?ownerId=${targetUserId.value}`)
    boardMessages.value = res || []
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

onMounted(async () => {
  await loadProfile()
  await loadPrivacySettings()
  await loadAllData()
  await loadFollowStatus()
  await checkBlocked()
})

watch(() => route.params.userId, async (newId) => {
  if (newId && newId !== targetUserId.value) {
    targetUserId.value = newId
    await loadProfile()
    await loadPrivacySettings()
    await loadAllData()
    await loadFollowStatus()
    await checkBlocked()
  }
})
</script>

<style scoped>
.user-profile-container {
  max-width: 1200px;
  margin: 0 auto;
  padding-bottom: 60px;
}

/* ====== 顶部 Banner ====== */
.profile-banner {
  position: relative;
  border-radius: 24px;
  overflow: hidden;
  margin-bottom: 24px;
}
.banner-bg {
  height: 220px;
  background: linear-gradient(135deg, #D4F0FF 0%, #E8D5F5 50%, #FFD1DC 100%);
  position: relative;
}
.banner-bg::after {
  content: '';
  position: absolute;
  bottom: 0; left: 0; right: 0;
  height: 80px;
  background: linear-gradient(transparent, rgba(255, 255, 255, 0.9));
}
.profile-card {
  display: flex;
  align-items: flex-end;
  gap: 24px;
  padding: 0 32px 24px;
  position: relative;
  z-index: 2;
  margin-top: -70px;
}
.avatar-section { flex-shrink: 0; }
.avatar-img {
  width: 120px; height: 120px;
  border-radius: 50%; object-fit: cover;
  border: 5px solid #fff;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}
.avatar-placeholder {
  width: 120px; height: 120px;
  border-radius: 50%; background: #fff;
  border: 5px solid #fff;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  display: flex; justify-content: center; align-items: center;
  font-size: 3.5rem;
}
.info-section { flex: 1; min-width: 0; }
.name-row { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.nickname { font-size: 1.8rem; font-weight: 900; color: #5c4b4d; margin: 0; }
.username { font-size: 0.95rem; color: #bbaaaa; margin: 0 0 6px; }
.uid-text { font-size: 0.8rem; color: #ccc; }
.signature { font-size: 0.95rem; color: #7d6a6c; margin: 0 0 8px; line-height: 1.5; }
.signature.hidden-field, .hidden-field { color: #ddd; font-style: italic; }
.meta-row { display: flex; flex-wrap: wrap; gap: 16px; font-size: 0.85rem; color: #bbaaaa; }
.action-section { flex-shrink: 0; align-self: flex-start; margin-top: 10px; display: flex; gap: 10px; flex-wrap: wrap; }
.follow-btn { font-weight: bold; }
.message-btn { background: #1890ff; border-color: #1890ff; font-weight: bold; }
.block-btn { font-weight: bold; }
.edit-btn { background: #ff85a1; border-color: #ff85a1; font-weight: bold; }

/* ====== 数据统计条 ====== */
.stats-bar {
  display: flex; background: #fff; border-radius: 20px;
  padding: 20px 10px; box-shadow: 0 4px 16px rgba(0, 0, 0, 0.03); margin-bottom: 24px;
}
.stat-block { flex: 1; text-align: center; }
.stat-link {
  text-decoration: none;
  color: inherit;
  display: block;
  transition: all 0.3s ease;
}
.stat-link:hover .stat-num {
  color: #ff6b9d;
  transform: scale(1.1);
}
.stat-link:hover {
  transform: translateY(-4px);
}
.stat-num { font-size: 1.3rem; font-weight: 900; color: #5c4b4d; }
.stat-num.gold { color: #f5a623; }
.stat-num.pink { color: #ff85a1; }
.stat-label { font-size: 0.8rem; color: #bbaaaa; margin-top: 2px; }
.stat-divider { width: 1px; background: #f0e6e6; margin: 4px 0; }

/* ====== 主体双栏 ====== */
.main-content { display: grid; grid-template-columns: 1fr 380px; gap: 24px; }
.content-left, .content-right { display: flex; flex-direction: column; gap: 24px; }
.section-card { background: #fff; border-radius: 20px; padding: 24px; box-shadow: 0 4px 16px rgba(0, 0, 0, 0.03); }
.section-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px; padding-bottom: 12px; border-bottom: 2px solid #fff5f7; }
.section-header h2 { font-size: 1.1rem; color: #5c4b4d; margin: 0; display: flex; align-items: center; gap: 8px; }
.sec-icon { font-size: 1.3rem; }

/* ====== 成就墙 ====== */
.achievement-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 14px; }
.achievement-item { display: flex; align-items: flex-start; gap: 12px; padding: 14px; background: linear-gradient(135deg, #fffbeb, #fff9f0); border-radius: 14px; border: 1px solid #ffe8cc; transition: transform 0.2s; }
.achievement-item:hover { transform: translateY(-2px); }
.ach-icon { width: 44px; height: 44px; flex-shrink: 0; display: flex; justify-content: center; align-items: center; font-size: 1.8rem; background: rgba(255, 255, 255, 0.8); border-radius: 12px; }
.ach-icon-img { width: 36px; height: 36px; object-fit: contain; }
.ach-info { min-width: 0; }
.ach-info h4 { margin: 0 0 4px; font-size: 0.95rem; color: #5c4b4d; }
.ach-info p { margin: 0; font-size: 0.8rem; color: #bbaaaa; line-height: 1.4; }
.ach-reward { display: inline-block; margin-top: 4px; font-size: 0.75rem; color: #f5a623; font-weight: bold; }

/* ====== 动态列表 ====== */
.post-list { display: flex; flex-direction: column; gap: 16px; }
.post-item { padding: 14px; background: #fafafa; border-radius: 14px; transition: 0.2s; }
.post-item:hover { background: #fff5f7; }
.post-time { font-size: 0.8rem; color: #ccc; margin-bottom: 6px; }
.post-content { font-size: 0.95rem; color: #5c4b4d; line-height: 1.6; margin-bottom: 8px; white-space: pre-wrap; word-break: break-word; }
.post-images { margin-bottom: 8px; }
.post-images img { max-width: 100%; border-radius: 12px; max-height: 300px; object-fit: cover; border: 1px solid #f0f0f0; }
.post-actions { display: flex; gap: 20px; color: #8c7b7d; margin-top: 8px; }
.action-item { display: flex; align-items: center; gap: 6px; cursor: pointer; transition: 0.3s; font-size: 0.9rem; }
.action-item:hover, .action-item.active { color: #ff85a1; }
.action-item.active .icon { transform: scale(1.1); }

/* 评论区 */
.comments-section { margin-top: 15px; border-top: 1px dashed #f0f0f0; padding-top: 12px; }
.comment-input-area { display: flex; gap: 8px; margin-bottom: 12px; }
.comment-input-area input { flex: 1; border: 1px solid #f0f0f0; border-radius: 20px; padding: 6px 12px; outline: none; background: #fafafa; font-size: 0.9rem; }
.comment-input-area input:focus { border-color: #ffb6c1; }
.btn-send-comment { background: #ff85a1; color: white; border: none; border-radius: 20px; padding: 0 16px; cursor: pointer; font-weight: bold; font-size: 0.85rem; }
.btn-send-comment:hover { background: #ff6b8e; }

.comment-list { display: flex; flex-direction: column; gap: 10px; font-size: 0.85rem; }
.comment-item { background: #fdfdfd; padding: 8px 12px; border-radius: 12px; display: flex; gap: 8px; align-items: flex-start; }
.comment-avatar { width: 24px; height: 24px; background: #FFF0F3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 0.75rem; overflow: hidden; flex-shrink: 0; }
.comment-body { flex: 1; min-width: 0; }
.comment-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 2px; }
.comment-user { font-weight: bold; color: #5c4b4d; font-size: 0.85rem; }
.clickable-name { cursor: pointer; transition: 0.2s; }
.clickable-name:hover { color: #ff85a1; }
.comment-content { color: #555; line-height: 1.4; word-break: break-word; }
.comment-time { font-size: 0.7rem; color: #ccc; }
.no-comments { text-align: center; color: #ccc; font-size: 0.8rem; padding: 8px 0; }

/* 动画 */
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* ====== 游戏战绩 ====== */
.game-score-list { display: flex; flex-direction: column; gap: 12px; }
.game-score-item { display: flex; align-items: center; gap: 12px; padding: 10px; border-radius: 14px; transition: 0.2s; }
.game-score-item:hover { background: #fff5f7; }
.gs-icon { width: 44px; height: 44px; background: #f9f9f9; border-radius: 12px; display: flex; justify-content: center; align-items: center; font-size: 1.5rem; flex-shrink: 0; }
.gs-info { flex: 1; min-width: 0; }
.gs-info h4 { margin: 0 0 2px; font-size: 0.95rem; color: #5c4b4d; }
.gs-info p { margin: 0; font-size: 0.8rem; color: #bbaaaa; }
.gs-info .no-record { color: #ddd; }

/* ====== 留言板 ====== */
.board-input-row { display: flex; gap: 8px; margin-bottom: 16px; }
.board-input-row .el-input { flex: 1; }
.message-list { display: flex; flex-direction: column; gap: 14px; }
.msg-item { display: flex; gap: 10px; }
.msg-avatar { width: 36px; height: 36px; flex-shrink: 0; display: flex; justify-content: center; align-items: center; font-size: 1.2rem; background: #f5f5f5; border-radius: 50%; }
.msg-avatar-img { width: 36px; height: 36px; border-radius: 50%; object-fit: cover; }
.msg-body { flex: 1; min-width: 0; }
.msg-header { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
.msg-name { font-size: 0.85rem; font-weight: bold; color: #5c4b4d; }
.clickable-name { cursor: pointer; transition: 0.2s; }
.clickable-name:hover { color: #ff85a1; }
.msg-time { font-size: 0.75rem; color: #ccc; }
.msg-content { font-size: 0.9rem; color: #7d6a6c; line-height: 1.5; margin: 0; word-break: break-word; }

/* ====== 空状态 ====== */
.empty-placeholder { text-align: center; padding: 30px 0; color: #ccc; }
.empty-icon { font-size: 2.5rem; margin-bottom: 8px; opacity: 0.5; }
.empty-placeholder p { margin: 0; font-size: 0.9rem; }

/* ====== 博客列表 ====== */
.blog-list { display: flex; flex-direction: column; gap: 14px; }
.blog-item {
  display: flex; gap: 15px; padding: 14px; border-radius: 14px;
  cursor: pointer; transition: 0.2s; border: 1px solid #f5f5f5;
}
.blog-item:hover { background: #fff5f7; border-color: #ffe0e8; }
.blog-item-cover { width: 100px; height: 70px; border-radius: 10px; overflow: hidden; flex-shrink: 0; }
.blog-item-cover img { width: 100%; height: 100%; object-fit: cover; }
.blog-item-info { flex: 1; min-width: 0; }
.blog-item-title { font-size: 1rem; color: #5c4b4d; margin: 0 0 6px 0; font-weight: 700; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.blog-item-summary { font-size: 0.85rem; color: #bbaaaa; margin: 0 0 8px 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; line-height: 1.4; }
.blog-item-meta { display: flex; align-items: center; gap: 10px; font-size: 0.8rem; color: #bbaaaa; flex-wrap: wrap; }
.blog-item-time { margin-left: auto; }

/* ====== 响应式 ====== */
@media (max-width: 900px) {
  .main-content { grid-template-columns: 1fr; }
  .profile-card { flex-direction: column; align-items: center; text-align: center; padding: 0 20px 20px; }
  .action-section { align-self: center; }
  .meta-row { justify-content: center; }
  .stats-bar { flex-wrap: wrap; gap: 8px; }
  .stat-block { min-width: 30%; }
  .achievement-grid { grid-template-columns: 1fr; }
}
</style>

<style scoped>
</style>

<style>
:root[data-theme="dark"] .profile-header { background: linear-gradient(135deg, #2a1a3e, #3a2545); }
:root[data-theme="dark"] .nickname { color: var(--cute-text-main); }
:root[data-theme="dark"] .edit-btn { background: var(--cute-primary); border-color: var(--cute-primary); }
:root[data-theme="dark"] .stats-bar { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .stat-num { color: var(--cute-text-main); }
:root[data-theme="dark"] .stat-divider { background: var(--cute-border); }
:root[data-theme="dark"] .section-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .section-header h2 { color: var(--cute-text-main); }
:root[data-theme="dark"] .achievement-item { background: linear-gradient(135deg, #2a2418, #302a1e) !important; border-color: #4a3820 !important; }
:root[data-theme="dark"] .ach-info h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .post-item { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .post-item:hover { background: rgba(255,133,161,0.08); }
:root[data-theme="dark"] .post-content { color: var(--cute-text-sub); }
:root[data-theme="dark"] .post-images img { border-color: var(--cute-border); }
:root[data-theme="dark"] .comment-input-area input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-item { background: var(--cute-input-bg); }
:root[data-theme="dark"] .comment-user { color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-content { color: var(--cute-text-sub); }
:root[data-theme="dark"] .game-score-item:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .gs-icon { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .gs-info h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .msg-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .msg-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .avatar-img { border-color: var(--cute-border); }
:root[data-theme="dark"] .avatar-placeholder { background: var(--cute-tag-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .info-section { background: var(--cute-bg-card); }
:root[data-theme="dark"] .ach-icon { background: rgba(255,255,255,0.08); }
:root[data-theme="dark"] .post-time { color: var(--cute-text-sub); opacity: 0.7; }
:root[data-theme="dark"] .comment-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .comment-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .gs-info p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .msg-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .msg-content { color: var(--cute-text-sub); }
:root[data-theme="dark"] .empty-placeholder { color: var(--cute-text-sub); }
:root[data-theme="dark"] .post-actions { color: var(--cute-text-sub); }
:root[data-theme="dark"] .section-header { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .no-comments { color: var(--cute-text-sub); }
:root[data-theme="dark"] .gs-info .no-record { color: var(--cute-text-sub); }
</style>
