<template>
  <div class="user-home-container">
    <!-- ========== 顶部个人卡片 ========== -->
    <div class="profile-banner">
      <!-- 修复：用 :style 绑定动态渐变，响应深色模式 -->
      <div class="banner-bg" :style="bannerBgStyle"></div>
      <div class="profile-card">
        <div class="avatar-section">
          <img v-if="userStore.userInfo.avatar" :src="getFullUrl(userStore.userInfo.avatar)" class="avatar-img" />
          <div v-else class="avatar-placeholder">🐱</div>
        </div>
        <div class="info-section">
          <div class="name-row">
            <h1 class="nickname">{{ userStore.userInfo.nickname || '未设置昵称' }}</h1>
            <el-tag v-if="userStore.userInfo.role === 1" type="danger" size="small" effect="dark" class="role-tag">管理员</el-tag>
          </div>
          <p class="username">@{{ userStore.userInfo.username }}<span class="uid-text"> · UID: {{ userStore.userInfo.id }}</span></p>
          <p class="signature">{{ userStore.userInfo.signature || '这家伙很懒，什么都没留下~' }}</p>
          <div class="meta-row">
            <span v-if="userStore.userInfo.gender === 1">👦 小哥哥</span>
            <span v-else-if="userStore.userInfo.gender === 2">👧 小姐姐</span>
            <span v-else>🤫 保密</span>
            <span v-if="userStore.userInfo.birthday">🎂 {{ userStore.userInfo.birthday }}</span>
            <span v-if="userStore.userInfo.region">📍 {{ userStore.userInfo.region }}</span>
            <span v-if="userStore.userInfo.job">💼 {{ userStore.userInfo.job }}</span>
            <span>🕐 加入于 {{ formatDate(userStore.userInfo.createdAt) }}</span>
          </div>
        </div>
        <div class="action-section">
          <el-button type="primary" round @click="$router.push('/profile')" class="edit-btn">
            ✏️ 编辑资料
          </el-button>
        </div>
      </div>
    </div>

    <!-- ========== 数据统计条 ========== -->
    <div class="stats-bar">
      <div class="stat-block clickable" @click="goToCoinRecords">
        <div class="stat-num gold">💰 {{ userStore.userInfo.coins || 0 }}</div>
        <div class="stat-label">金币 (点击查看记录)</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block clickable" @click="goToTask">
        <div class="stat-num">📅 {{ userStore.userInfo.signInDays || 0 }}</div>
        <div class="stat-label">连续签到 (点击去签到)</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block clickable" @click="goToFollowing">
        <div class="stat-num pink">💜 {{ followingCount }}</div>
        <div class="stat-label">关注</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block clickable" @click="goToFollowers">
        <div class="stat-num pink">💕 {{ followerCount }}</div>
        <div class="stat-label">粉丝</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block clickable" @click="scrollToPosts">
        <div class="stat-num">📝 {{ myPosts.length }}</div>
        <div class="stat-label">动态 (点击查看)</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block clickable" @click="goToTask">
        <div class="stat-num">🏆 {{ achievements.length }}</div>
        <div class="stat-label">成就 (点击查看)</div>
      </div>
      <div class="stat-divider"></div>
      <div class="stat-block clickable" @click="scrollToBlogs">
        <div class="stat-num">📝 {{ myBlogs.length }}</div>
        <div class="stat-label">博客 (点击查看)</div>
      </div>
    </div>

    <!-- ========== 主体内容 ========== -->
    <div class="main-content">
      <div class="content-left">
        <!-- 成就墙 -->
        <div class="section-card">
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
            <p>还没有解锁成就，快去玩游戏吧~</p>
          </div>
        </div>

        <!-- 我的博客 -->
        <div class="section-card" ref="blogSectionRef">
          <div class="section-header">
            <h2><span class="sec-icon">📝</span> 我的博客</h2>
            <button class="btn-write-blog" @click="$router.push('/blog/write')">✍️ 写博客</button>
          </div>
          <div v-if="myBlogs.length > 0" class="blog-list">
            <BlogCard v-for="blog in myBlogs" :key="blog.id" :blog="blog" :show-top-badge="false" :show-status="true" :show-actions="true" @navigate="(blog) => $router.push(`/blog/${blog.id}`)" @publish="publishBlog" @delete="deleteBlog" />
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">📝</div>
            <p>还没有写博客，快去记录你的想法吧~</p>
          </div>
        </div>

        <!-- 我的动态 -->
        <div class="section-card">
          <div class="section-header">
            <h2><span class="sec-icon">💬</span> 我的动态</h2>
          </div>
          <div v-if="myPosts.length > 0" class="post-list">
            <PostCard v-for="post in myPosts.slice(0, 5)" :key="post.id" :post="post" :show-favorite="true" :show-edit-delete="userStore.isLoggedIn && post.userId === userStore.userInfo.id" />
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">📝</div>
            <p>还没有发布动态，去社区逛逛~</p>
          </div>
        </div>
      </div>

      <div class="content-right">
        <!-- 游戏战绩 -->
        <div class="section-card">
          <div class="section-header">
            <h2><span class="sec-icon">🎮</span> 游戏战绩</h2>
          </div>
          <div v-if="hotGames.length > 0" class="game-score-list">
            <div class="game-score-item" v-for="game in hotGames" :key="game.id" @click="viewGameDetail(game.id)">
              <div class="gs-icon">{{ game.icon || '🎮' }}</div>
              <div class="gs-info">
                <h4>{{ game.name }}</h4>
                <p v-if="gameScores[game.id]">
                  排名 #{{ gameScores[game.id].rank || '-' }} · {{ gameScores[game.id].score || 0 }} 分
                </p>
                <p v-else class="no-record">暂无记录</p>
              </div>
              <div class="gs-arrow">▶</div>
            </div>
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">🎮</div>
            <p>暂无游戏数据</p>
          </div>
        </div>

        <!-- 我的收藏 -->
        <div class="section-card">
          <div class="section-header">
            <h2><span class="sec-icon">⭐</span> 我的收藏</h2>
          </div>
          <div v-if="favorites.length > 0" class="favorite-list">
            <div class="fav-item clickable" v-for="fav in favorites" :key="fav.id" @click="goToFavorite(fav)">
              <span class="fav-type-badge">{{ fav.type === 'post' ? '📝' : '🎮' }}</span>
              <div class="fav-info">
                <span class="fav-name">{{ fav.targetName || (fav.type === 'post' ? '动态' : '游戏') }}</span>
                <span class="fav-time">{{ fav.createdAt || '' }}</span>
              </div>
              <span class="fav-arrow">→</span>
            </div>
          </div>
          <div v-else class="empty-placeholder">
            <div class="empty-icon">⭐</div>
            <p>还没有收藏内容</p>
          </div>
        </div>

        <!-- 留言板 -->
        <div class="section-card">
          <div class="section-header">
            <h2><span class="sec-icon">💬</span> 留言板</h2>
          </div>
          <div class="board-input-row" v-if="userStore.isLoggedIn">
            <el-input v-model="newMessage" placeholder="说点什么吧..." maxlength="200" size="small" @keyup.enter="leaveMessage" />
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
                  <span class="msg-name">{{ msg.visitorNickname || '匿名' }}</span>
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
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useUserStore } from '../stores/user'
import { useThemeStore } from '../stores/theme'
import request from '../utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { getFullUrl } from '../utils/url'
import PostCard from '../components/PostCard.vue'
import BlogCard from '../components/BlogCard.vue'

const userStore = useUserStore()
const themeStore = useThemeStore()
const router = useRouter()

// === 修复：banner 背景动态响应深色模式 ===
const bannerBgStyle = computed(() => {
  if (themeStore.isDark) {
    return { background: 'linear-gradient(135deg, #2a1838 0%, #382818 50%, #1a2838 100%)' }
  }
  return { background: 'linear-gradient(135deg, #FFD1DC 0%, #FFE6A1 50%, #D4F0FF 100%)' }
})

// === 数据状态 ===
const myPosts = ref([])
const achievements = ref([])
const favorites = ref([])
const followingCount = ref(0)
const followerCount = ref(0)
const boardMessages = ref([])
const newMessage = ref('')
const hotGames = ref([])
const gameScores = reactive({})
const myBlogs = ref([])
const blogSectionRef = ref(null)

const goToFavorite = (fav) => {
  if (fav.type === 'post') {
    router.push(`/community?postId=${fav.targetId}`)
  } else if (fav.type === 'game') {
    router.push(`/game/${fav.targetId}`)
  }
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const viewGameDetail = (id) => {
  router.push(`/game/detail/${id}`)
}

const goToCoinRecords = () => {
  router.push('/coin-records')
}

const goToTask = () => {
  router.push('/task')
}

const scrollToPosts = () => {
  const postSection = document.querySelector('.section-card:nth-of-type(2)')
  if (postSection) {
    postSection.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

const scrollToBlogs = () => {
  if (blogSectionRef.value) {
    blogSectionRef.value.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

const goToFollowing = () => {
  const userId = userStore.userInfo.id
  if (userId) {
    router.push(`/user/following/${userId}`)
  }
}

const goToFollowers = () => {
  const userId = userStore.userInfo.id
  if (userId) {
    router.push(`/user/followers/${userId}`)
  }
}

const loadAllData = async () => {
  const userId = userStore.userInfo.id
  if (!userId) return

  const results = await Promise.allSettled([
    request.get('/api/post/my-list').catch(() => []),
    request.get('/api/achievement/my-list').catch(() => []),
    request.get('/api/favorite/my-list').catch(() => []),
    request.get('/api/relation/following').catch(() => []),
    request.get('/api/relation/followers').catch(() => []),
    request.get('/api/board/list', { params: { ownerId: userId } }).catch(() => []),
    request.get('/api/game/hot-list').catch(() => []),
    request.get('/api/blog/my-list', { params: { size: 10 } }).catch(() => [])
  ])

  const rawPosts = results[0].status === 'fulfilled' ? (results[0].value || []) : []
  myPosts.value = rawPosts.map(post => ({
    id: post.id,
    userId: post.userId,
    content: post.content,
    images: post.images,
    likeCount: post.likeCount,
    createTime: post.createdAt || post.createTime,
    updateTime: post.updatedAt || post.updateTime,
    commentCount: post.commentCount || 0,
    hasLiked: post.hasLiked || false,
    avatar: post.authorAvatar || userStore.userInfo.avatar,
    nickname: post.authorName || userStore.userInfo.nickname || userStore.userInfo.username,
    username: userStore.userInfo.username
  }))
  
  achievements.value = results[1].status === 'fulfilled' ? (results[1].value || []) : []
  favorites.value = results[2].status === 'fulfilled' ? (results[2].value || []) : []
  followingCount.value = results[3].status === 'fulfilled' ? (results[3].value?.length || 0) : 0
  followerCount.value = results[4].status === 'fulfilled' ? (results[4].value?.length || 0) : 0
  boardMessages.value = results[5].status === 'fulfilled' ? (results[5].value || []) : []
  hotGames.value = results[6].status === 'fulfilled' ? (results[6].value || []) : []

  const blogRes = results[7].status === 'fulfilled' ? results[7].value : null
  myBlogs.value = blogRes?.records || (Array.isArray(blogRes) ? blogRes : [])

  for (const game of hotGames.value) {
    try {
      const rankRes = await request.get('/api/game-score/my-rank', {
        params: { gameId: game.id, type: 'all' }
      })
      if (rankRes) gameScores[game.id] = rankRes
    } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
  }
}

const leaveMessage = async () => {
  if (!newMessage.value.trim()) return
  try {
    await request.post('/api/board/leave', null, {
      params: { ownerId: userStore.userInfo.id, content: newMessage.value.trim() }
    })
    newMessage.value = ''
    ElMessage.success('留言成功~')
    const res = await request.get('/api/board/list', { params: { ownerId: userStore.userInfo.id } })
    boardMessages.value = res || []
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const publishBlog = async (blog) => {
  try {
    await request.put(`/api/blog/update/${blog.id}`, { status: 1 })
    ElMessage.success('博客已发布')
    await loadAllData()
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '发布失败'))
  }
}

const deleteBlog = async (blog) => {
  try {
    await ElMessageBox.confirm('确定要删除这篇博客吗？此操作不可恢复', '提示', { type: 'warning' })
    await request.delete(`/api/blog/${blog.id}`)
    ElMessage.success('博客已删除')
    await loadAllData()
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
    }
  }
}

onMounted(async () => {
  if (userStore.isLoggedIn) {
    await userStore.fetchUserInfo()
    await loadAllData()
  }
})
</script>

<!-- =====================================================
  scoped：亮色模式下的组件私有样式
  深色覆盖全部移到下方非 scoped 块
====================================================== -->
<style scoped>
.user-home-container {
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
  /* 注意：不再硬编码颜色，由 :style="bannerBgStyle" 动态控制 */
  position: relative;
}
.banner-bg::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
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
  width: 120px;
  height: 120px;
  border-radius: 50%;
  object-fit: cover;
  border: 5px solid #fff;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}
.avatar-placeholder {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: #fff;
  border: 5px solid #fff;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 3.5rem;
}
.info-section { flex: 1; min-width: 0; }
.name-row { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.nickname { font-size: 1.8rem; font-weight: 900; color: #5c4b4d; margin: 0; }
.role-tag { flex-shrink: 0; }
.username { font-size: 0.95rem; color: #bbaaaa; margin: 0 0 6px; }
.uid-text { font-size: 0.8rem; color: #ccc; }
.signature { font-size: 0.95rem; color: #7d6a6c; margin: 0 0 8px; line-height: 1.5; }
.meta-row { display: flex; flex-wrap: wrap; gap: 16px; font-size: 0.85rem; color: #bbaaaa; }
.action-section { flex-shrink: 0; align-self: flex-start; margin-top: 10px; }
.edit-btn { background: #ff85a1; border-color: #ff85a1; font-weight: bold; }
.edit-btn:hover { background: #ff6b8e; }

/* ====== 数据统计条 ====== */
.stats-bar {
  display: flex;
  background: #fff;
  border-radius: 20px;
  padding: 20px 10px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.03);
  margin-bottom: 24px;
}
.stat-block { flex: 1; text-align: center; }
.stat-num { font-size: 1.3rem; font-weight: 900; color: #5c4b4d; }
.stat-num.gold { color: #f5a623; }
.stat-num.pink { color: #ff85a1; }
.stat-label { font-size: 0.8rem; color: #bbaaaa; margin-top: 2px; }
.stat-divider { width: 1px; background: #f0e6e6; margin: 4px 0; }
.clickable { cursor: pointer; transition: transform 0.2s, background 0.2s; border-radius: 12px; }
.clickable:hover { transform: translateY(-2px); background: #fff5f7; }

/* ====== 主体双栏 ====== */
.main-content { display: grid; grid-template-columns: 1fr 380px; gap: 24px; }
.content-left, .content-right { display: flex; flex-direction: column; gap: 24px; }
.section-card { background: #fff; border-radius: 20px; padding: 24px; box-shadow: 0 4px 16px rgba(0, 0, 0, 0.03); }
.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 2px solid #fff5f7;
}
.section-header h2 { font-size: 1.1rem; color: #5c4b4d; margin: 0; display: flex; align-items: center; gap: 8px; }
.sec-icon { font-size: 1.3rem; }

/* ====== 成就墙 ====== */
.achievement-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 14px; }
.achievement-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px;
  background: linear-gradient(135deg, #fffbeb, #fff9f0);
  border-radius: 14px;
  border: 1px solid #ffe8cc;
  transition: transform 0.2s;
}
.achievement-item:hover { transform: translateY(-2px); }
.ach-icon { width: 44px; height: 44px; flex-shrink: 0; display: flex; justify-content: center; align-items: center; font-size: 1.8rem; background: rgba(255,255,255,0.8); border-radius: 12px; }
.ach-icon-img { width: 36px; height: 36px; object-fit: contain; }
.ach-info { min-width: 0; }
.ach-info h4 { margin: 0 0 4px; font-size: 0.95rem; color: #5c4b4d; }
.ach-info p { margin: 0; font-size: 0.8rem; color: #bbaaaa; line-height: 1.4; }
.ach-reward { display: inline-block; margin-top: 4px; font-size: 0.75rem; color: #f5a623; font-weight: bold; }

/* ====== 动态列表 ====== */
.post-list { display: flex; flex-direction: column; gap: 20px; }
.post-card { background: white; border-radius: 20px; padding: 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.post-header { display: flex; align-items: center; gap: 12px; margin-bottom: 15px; }
.post-avatar-mini { width: 40px; height: 40px; background: #FFF0F3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 1.2rem; overflow: hidden; }
.post-avatar-mini .avatar-img { width: 100%; height: 100%; border-radius: 50%; object-fit: cover; }
.post-meta { flex: 1; display: flex; flex-direction: column; }
.post-author { font-weight: bold; font-size: 1rem; }
.post-time { font-size: 0.8rem; color: #bbaaaa; }
.post-edit-time { font-size: 0.75rem; color: #999; }
.post-body { margin-bottom: 15px; padding-left: 52px; }
.post-text { line-height: 1.6; color: #4a4a4a; margin: 0 0 10px 0; white-space: pre-wrap; word-break: break-word; }
.post-images img { max-width: 100%; border-radius: 12px; max-height: 300px; object-fit: cover; border: 1px solid #f0f0f0; }
.post-actions { display: flex; gap: 30px; padding-left: 52px; color: #8c7b7d; }
.action-item { display: flex; align-items: center; gap: 6px; cursor: pointer; transition: 0.3s; font-size: 0.95rem; }
.action-item:hover, .action-item.active { color: #ff85a1; }
.action-item.active .icon { transform: scale(1.1); }

/* ====== 游戏战绩 ====== */
.game-score-list { display: flex; flex-direction: column; gap: 12px; }
.game-score-item { display: flex; align-items: center; gap: 12px; padding: 10px; border-radius: 14px; cursor: pointer; transition: 0.2s; }
.game-score-item:hover { background: #fff5f7; }
.gs-icon { width: 44px; height: 44px; background: #f9f9f9; border-radius: 12px; display: flex; justify-content: center; align-items: center; font-size: 1.5rem; flex-shrink: 0; }
.gs-info { flex: 1; min-width: 0; }
.gs-info h4 { margin: 0 0 2px; font-size: 0.95rem; color: #5c4b4d; }
.gs-info p { margin: 0; font-size: 0.8rem; color: #bbaaaa; }
.gs-info .no-record { color: #ddd; }
.gs-arrow { color: #ff85a1; font-size: 0.8rem; flex-shrink: 0; }

/* ====== 收藏列表 ====== */
.favorite-list { display: flex; flex-direction: column; gap: 10px; }
.fav-item { display: flex; align-items: center; gap: 12px; padding: 10px; border-radius: 12px; transition: 0.2s; }
.fav-item:hover { background: #fff5f7; }
.fav-type-badge { font-size: 1.3rem; }
.fav-info { flex: 1; display: flex; justify-content: space-between; align-items: center; min-width: 0; }
.fav-name { font-size: 0.95rem; color: #5c4b4d; font-weight: bold; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.fav-time { font-size: 0.75rem; color: #ccc; flex-shrink: 0; margin-left: 10px; }
.fav-item.clickable { cursor: pointer; }
.fav-item.clickable:hover { background: #fff5f7; transform: translateX(3px); }
.fav-arrow { color: #ff85a1; font-weight: bold; }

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
.msg-time { font-size: 0.75rem; color: #ccc; }
.msg-content { font-size: 0.9rem; color: #7d6a6c; line-height: 1.5; margin: 0; word-break: break-word; }

/* ====== 空状态 ====== */
.empty-placeholder { text-align: center; padding: 30px 0; color: #ccc; }
.empty-icon { font-size: 2.5rem; margin-bottom: 8px; opacity: 0.5; }
.empty-placeholder p { margin: 0; font-size: 0.9rem; }

/* ====== 博客列表 ====== */
.btn-write-blog {
  background: #ff85a1; color: white; border: none; padding: 6px 16px;
  border-radius: 20px; cursor: pointer; font-weight: bold; font-size: 0.85rem; transition: 0.3s;
}
.btn-write-blog:hover { background: #ff6b8e; }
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
.blog-item-cat { color: #8c7b7d; }
.blog-item-time { margin-left: auto; }

/* ====== 评论区 ====== */
.comments-section { margin-top: 20px; padding-left: 52px; border-top: 1px dashed #f0f0f0; padding-top: 15px; }
.comment-input-area { display: flex; gap: 10px; margin-bottom: 15px; }
.comment-input-area input { flex: 1; border: 1px solid #f0f0f0; border-radius: 20px; padding: 8px 15px; outline: none; background: #fafafa; }
.comment-input-area input:focus { border-color: #ffb6c1; }
.btn-send-comment { background: #ff85a1; color: white; border: none; border-radius: 20px; padding: 0 20px; cursor: pointer; font-weight: bold; }
.comment-list { display: flex; flex-direction: column; gap: 12px; font-size: 0.9rem; }
.comment-item { background: #fdfdfd; padding: 10px 15px; border-radius: 12px; display: flex; gap: 10px; align-items: flex-start; }
.comment-avatar { width: 24px; height: 24px; background: #FFF0F3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 0.8rem; overflow: hidden; flex-shrink: 0; }
.comment-body { flex: 1; }
.comment-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.comment-user { font-weight: bold; color: #5c4b4d; }
.comment-content { color: #555; }
.comment-time { font-size: 0.75rem; color: #ccc; }
.no-comments { text-align: center; color: #ccc; font-size: 0.85rem; padding: 10px 0; }

/* ====== 动画 ====== */
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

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

<!-- =====================================================
  非 scoped：深色模式覆盖
  所有 :root[data-theme="dark"] 规则必须在非 scoped 块中，
  否则 Vue 的 scoped hash 会导致选择器失效。
====================================================== -->
<style>
/* --------------------------------------------------
   1. banner 渐变遮罩层（::after 伪元素）
      亮色下是白色渐变，深色下改为透明到卡片色
-------------------------------------------------- */
:root[data-theme="dark"] .banner-bg::after {
  background: linear-gradient(transparent, var(--cute-bg-card, #1e1e2e));
}

/* --------------------------------------------------
   2. profile-card：头像下方的信息卡片区域
-------------------------------------------------- */
:root[data-theme="dark"] .profile-card {
  background: var(--cute-bg-card);
}
:root[data-theme="dark"] .nickname {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .username,
:root[data-theme="dark"] .uid-text,
:root[data-theme="dark"] .meta-row {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .signature {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .avatar-img {
  border-color: var(--cute-border);
}
:root[data-theme="dark"] .avatar-placeholder {
  background: var(--cute-tag-bg);
  border-color: var(--cute-border);
}

/* --------------------------------------------------
   3. 数据统计条
-------------------------------------------------- */
:root[data-theme="dark"] .stats-bar {
  background: var(--cute-bg-card);
  box-shadow: var(--cute-shadow, 0 4px 16px rgba(0,0,0,0.3));
}
:root[data-theme="dark"] .stat-num {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .stat-label {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .stat-divider {
  background: var(--cute-border);
}
:root[data-theme="dark"] .clickable:hover {
  background: var(--cute-hover-bg);
}

/* --------------------------------------------------
   4. 各板块卡片
-------------------------------------------------- */
:root[data-theme="dark"] .section-card {
  background: var(--cute-bg-card);
  box-shadow: var(--cute-shadow, 0 4px 16px rgba(0,0,0,0.3));
}
:root[data-theme="dark"] .section-header {
  border-bottom-color: var(--cute-border);
}
:root[data-theme="dark"] .section-header h2 {
  color: var(--cute-text-main);
}

/* --------------------------------------------------
   5. 成就墙
-------------------------------------------------- */
:root[data-theme="dark"] .achievement-item {
  background: linear-gradient(135deg, var(--cute-hover-bg), var(--cute-input-bg));
  border-color: var(--cute-border);
}
:root[data-theme="dark"] .ach-icon {
  background: rgba(255, 255, 255, 0.05);
}
:root[data-theme="dark"] .ach-info h4 {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .ach-info p {
  color: var(--cute-text-sub);
}

/* --------------------------------------------------
   6. 动态列表
-------------------------------------------------- */
:root[data-theme="dark"] .post-card {
  background: var(--cute-hover-bg);
  border: 1px solid var(--cute-border);
}
:root[data-theme="dark"] .post-avatar-mini {
  background: var(--cute-tag-bg);
}
:root[data-theme="dark"] .post-author {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .post-time,
:root[data-theme="dark"] .post-edit-time {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .post-text {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .post-images img {
  border-color: var(--cute-border);
}
:root[data-theme="dark"] .post-actions {
  color: var(--cute-text-sub);
}

/* --------------------------------------------------
   7. 评论区
-------------------------------------------------- */
:root[data-theme="dark"] .comments-section {
  border-top-color: var(--cute-border);
}
:root[data-theme="dark"] .comment-input-area input {
  background: var(--cute-input-bg);
  border-color: var(--cute-border);
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .comment-input-area input::placeholder {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .comment-input-area input:focus {
  border-color: var(--cute-primary, #ff85a1);
}
:root[data-theme="dark"] .comment-item {
  background: var(--cute-input-bg);
}
:root[data-theme="dark"] .comment-avatar {
  background: var(--cute-tag-bg);
}
:root[data-theme="dark"] .comment-user {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .comment-content {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .comment-time {
  color: var(--cute-text-sub);
  opacity: 0.6;
}
:root[data-theme="dark"] .no-comments {
  color: var(--cute-text-sub);
}

/* --------------------------------------------------
   8. 游戏战绩
-------------------------------------------------- */
:root[data-theme="dark"] .game-score-item:hover {
  background: var(--cute-hover-bg);
}
:root[data-theme="dark"] .gs-icon {
  background: var(--cute-input-bg);
}
:root[data-theme="dark"] .gs-info h4 {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .gs-info p {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .gs-info .no-record {
  color: var(--cute-border);
}

/* --------------------------------------------------
   9. 收藏列表
-------------------------------------------------- */
:root[data-theme="dark"] .fav-item:hover,
:root[data-theme="dark"] .fav-item.clickable:hover {
  background: var(--cute-hover-bg);
}
:root[data-theme="dark"] .fav-name {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .fav-time {
  color: var(--cute-text-sub);
}

/* --------------------------------------------------
   10. 留言板
-------------------------------------------------- */
:root[data-theme="dark"] .msg-avatar {
  background: var(--cute-tag-bg);
}
:root[data-theme="dark"] .msg-name {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .msg-time {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .msg-content {
  color: var(--cute-text-main);
}

/* --------------------------------------------------
   11. 空状态
-------------------------------------------------- */
:root[data-theme="dark"] .empty-placeholder p {
  color: var(--cute-text-sub);
}
</style>