<template>
  <div class="game-detail-container" v-if="gameInfo.id">
    <div class="breadcrumb">
      <span @click="$router.push('/game')">游戏大厅</span> > <span>{{ gameInfo.name }}</span>
    </div>

    <div class="detail-layout">
      <div class="game-main-area">
        <div class="game-header">
          <div class="g-title-wrap">
            <span class="g-icon">{{ gameInfo.icon }}</span>
            <div class="g-title-text">
              <h2>{{ gameInfo.name }}</h2>
              <p>{{ gameInfo.description }}</p>
            </div>
          </div>
          <div class="g-actions">
            <button class="action-btn" :class="{ favored: isFavorite }" @click="toggleFavorite">
              {{ isFavorite ? '⭐ 已收藏' : '☆ 收藏' }}
            </button>
          </div>
        </div>

        <div class="game-screen-wrapper">
          <div v-if="!isPlaying" class="game-cover">
            <div class="cover-content">
              <h3>准备好挑战 {{ gameInfo.name }} 了吗？</h3>
              <p>本次游玩不消耗金币，尽情打破纪录吧！</p>
              <button class="start-btn" @click="startGame">进入游戏</button>
            </div>
          </div>
          
          <div v-else class="actual-game-container">
            <component 
              v-if="currentGameComponent" 
              :is="currentGameComponent" 
              :gameId="Number(gameId)"
              @save-score="handleGameScore" 
            />
            
            <div v-else class="game-not-found">
              <h2>🚧 游戏组件还在努力施工中...</h2>
              <p>当前游戏 ID: {{ gameId }} 暂未绑定具体的游戏代码</p>
              <button class="cute-button secondary" @click="isPlaying = false">返回详情</button>
            </div>
          </div>
        </div>
      </div>

      <div class="game-sidebar">
        <div class="side-card my-record">
          <div class="card-title">🏆 我的最佳战绩</div>
          <div class="record-score">{{ myBestScore }} <span class="unit">分</span></div>
          <p class="record-rank">当前全服排名：第 {{ myRank || '-' }} 名</p>
        </div>

        <div class="side-card rating-card">
          <div class="card-title">⭐ 游戏评分</div>
          <div class="rating-stats" v-if="ratingStats">
            <div class="avg-rating">
              <span class="avg-num">{{ (ratingStats.avgRating || 0).toFixed(1) }}</span>
              <div class="stars">
                <span v-for="i in 5" :key="i" :class="['star', { filled: i <= Math.round(ratingStats.avgRating || 0) }]">★</span>
              </div>
              <span class="total-ratings">{{ ratingStats.totalRatings || 0 }} 人评分</span>
            </div>
          </div>
          <div class="my-rating" v-if="userStore.isLoggedIn && canRate !== null">
            <p class="rating-label">{{ canRate ? '给这个游戏打个分吧~' : (myRating ? '我的评分' : '玩完一把才能评分哦') }}</p>
            <div class="rating-stars" v-if="canRate || myRating">
              <span 
                v-for="i in 5" 
                :key="i" 
                :class="['star-btn', { filled: i <= (hoverRating || myRating?.rating || 0), disabled: !canRate && !myRating }]"
                @click="canRate && submitRating(i)"
                @mouseenter="canRate && (hoverRating = i)"
                @mouseleave="hoverRating = 0"
              >★</span>
            </div>
            <div class="rating-comment" v-if="myRating">
              <input 
                v-model="ratingComment" 
                placeholder="写点评价吧（可选）" 
                @blur="updateRatingComment"
                :disabled="!canRate"
              />
            </div>
          </div>
          <div class="rating-list-section" v-if="ratingList.length > 0">
            <div class="rating-list-header">最新评分</div>
            <div class="rating-item" v-for="item in ratingList" :key="item.userId">
              <span class="rating-item-stars">{{ '★'.repeat(item.rating) }}{{ '☆'.repeat(5 - item.rating) }}</span>
              <span class="rating-item-user">{{ item.nickname || '匿名' }}</span>
            </div>
          </div>
        </div>

        <div class="side-card leaderboard">
          <div class="card-title">🔥 游戏大神榜</div>
          <div class="rank-list">
            <div class="rank-item" v-for="(user, index) in topPlayers" :key="index">
              <span class="r-idx" :class="'top-' + (index + 1)">{{ index + 1 }}</span>
              <span class="r-avatar">🐱</span>
              <span class="r-name clickable-name" @click="goUserProfile(user.userId)">{{ user.nickname || user.username }}</span>
              <span class="r-score">{{ user.score }}</span>
            </div>
            <div v-if="topPlayers.length === 0" class="empty-rank">暂无排名，快来抢占榜首吧！</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, defineAsyncComponent } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
const router = useRouter()

const goUserProfile = (userId) => {
  if (!userId) return
  router.push(`/user/profile/${userId}`)
}


const route = useRoute()
const userStore = useUserStore()
const gameId = Number(route.params.id)

// ======== 🎮 动态组件注册字典 ========
const gameComponentsMap = {
  1: defineAsyncComponent(() => import('../components/games/PuzzleGame.vue')),
  2: defineAsyncComponent(() => import('../components/games/SnakeGame.vue')),
  3: defineAsyncComponent(() => import('../components/games/Game2048.vue')),
  4: defineAsyncComponent(() => import('../components/games/MemoryGame.vue')),
  5: defineAsyncComponent(() => import('../components/games/TetrisGame.vue')),
  6: defineAsyncComponent(() => import('../components/games/WhackAMoleGame.vue'))
}

const currentGameComponent = computed(() => {
  return gameComponentsMap[gameId] || null
})

const gameInfo = ref({})
const isFavorite = ref(false)
const isPlaying = ref(false)

const myBestScore = ref(0)
const myRank = ref(null)
const topPlayers = ref([])

const ratingStats = ref(null)
const myRating = ref(null)
const canRate = ref(null)
const ratingList = ref([])
const hoverRating = ref(0)
const ratingComment = ref('')

// 加载游戏详情和榜单
const loadGameDetail = async () => {
  try {
    const detailRes = await request.get(`/api/game/detail?gameId=${gameId}`).catch(() => ({
      id: gameId, name: '加载中...', description: '准备探索萌友小镇的奇妙游戏世界吧~', icon: '🎮'
    }))
    gameInfo.value = detailRes
    
    // 🌟 修复点 1：使用 my-list 替代不存在的 check 接口
    if (userStore.isLoggedIn) {
      try {
         const favList = await request.get(`/api/favorite/my-list?type=game`)
         isFavorite.value = favList && favList.some(item => String(item.targetId) === String(gameId))
      } catch(e) { isFavorite.value = false }
    }

    await refreshLeaderboard()
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const refreshLeaderboard = async () => {
  try {
    const myScoreRes = await request.get(`/api/game-score/my-rank?gameId=${gameId}`).catch(() => ({ score: 0, rank: null }))
    myBestScore.value = myScoreRes.score || 0
    myRank.value = myScoreRes.rank

    const rankListRes = await request.get(`/api/game-score/leaderboard?gameId=${gameId}`).catch(() => [])
    topPlayers.value = rankListRes || []
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const startGame = () => {
  isPlaying.value = true
}

const handleGameScore = async (payload) => {
  const { score, type } = payload 
  
  if (type === 'quit') {
    isPlaying.value = false 
  }

  if (score <= 0) return

  if (!userStore.isLoggedIn) {
    ElMessage.warning('登录后您的精彩战绩才能被保存上榜哦！')
    return
  }

  try {
    await request.post('/api/game-score/upload-score', null, { 
      params: {
        gameId: Number(gameId), 
        score: score 
      }
    })

    request.post('/api/game-statistics/record', null, {
      params: { gameId: Number(gameId), score: score }
    }).catch(() => {})
    
    if (type === 'game-over') {
      ElMessage.success(`游戏结束！得分：${score}，成绩已成功上报！`)
    } else {
      ElMessage.success('成绩已保存，退出游戏。')
    }

    await refreshLeaderboard()
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const toggleFavorite = async () => {
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录后再进行收藏操作哦~')
  try {
    await request.post('/api/favorite/toggle', null, { params: { type: 'game', targetId: gameId } })
    isFavorite.value = !isFavorite.value
    ElMessage.success(isFavorite.value ? '已加入收藏夹' : '已取消收藏')
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadRatingData = async () => {
  try {
    const stats = await request.get(`/api/game-rating/stats/${gameId}`)
    ratingStats.value = stats || { avgRating: 0, totalRatings: 0 }
    
    if (userStore.isLoggedIn) {
      const canRateRes = await request.get(`/api/game-rating/can-rate?gameId=${gameId}`)
      canRate.value = canRateRes
      
      const userRating = await request.get(`/api/game-rating/my-rating?gameId=${gameId}`)
      myRating.value = userRating
      if (userRating) {
        ratingComment.value = userRating.comment || ''
      }
    }

    const listRes = await request.get(`/api/game-rating/list/${gameId}`, { params: { size: 5 } })
    ratingList.value = listRes?.records || listRes || []
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const submitRating = async (rating) => {
  if (!canRate.value) {
    ElMessage.warning('玩完一把才能评分哦~')
    return
  }
  try {
    await request.post('/api/game-rating/rate', null, {
      params: { gameId, rating, comment: ratingComment.value }
    })
    ElMessage.success('评分成功！')
    await loadRatingData()
  } catch (err) {
    ElMessage.error('评分失败')
  }
}

const updateRatingComment = async () => {
  if (!myRating.value || !canRate.value) return
  try {
    await request.post('/api/game-rating/rate', null, {
      params: { gameId, rating: myRating.value.rating, comment: ratingComment.value }
    })
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

onMounted(async () => {
  await loadGameDetail()
  await loadRatingData()
})
</script>

<style scoped>
/* 样式保留你的原版 */
.game-detail-container { max-width: 1200px; margin: 0 auto; padding: 20px; }
.breadcrumb { margin-bottom: 20px; color: #bbaaaa; font-size: 0.95rem; }
.breadcrumb span { cursor: pointer; transition: 0.3s; }
.breadcrumb span:first-child:hover { color: #ff85a1; }
.clickable-name { cursor: pointer; transition: 0.2s; }
.clickable-name:hover { color: #ff85a1; }

.detail-layout { display: grid; grid-template-columns: 1fr 320px; gap: 30px; }

.game-main-area { display: flex; flex-direction: column; gap: 20px; }
.game-header { background: white; border-radius: 20px; padding: 30px; display: flex; justify-content: space-between; align-items: center; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.g-title-wrap { display: flex; align-items: center; gap: 20px; }
.g-icon { font-size: 3.5rem; background: #fdfdfd; border: 1px solid #eee; border-radius: 16px; padding: 10px; }
.g-title-text h2 { margin: 0 0 10px 0; font-size: 1.8rem; color: #5c4b4d; }
.g-title-text p { margin: 0; color: #7d6a6c; }
.action-btn { background: white; border: 1px solid #ddd; padding: 8px 20px; border-radius: 20px; cursor: pointer; font-weight: bold; color: #7d6a6c; transition: 0.3s; }
.action-btn.favored { background: #fff0f3; border-color: #ffb6c1; color: #ff85a1; }

.game-screen-wrapper { background: #f8f9fa; border-radius: 20px; min-height: 600px; position: relative; overflow: hidden; box-shadow: 0 10px 30px rgba(0,0,0,0.05); display: flex; align-items: center; justify-content: center;}
.game-cover { width: 100%; height: 100%; position: absolute; top:0; left:0; background: linear-gradient(rgba(26,26,46,0.8), rgba(26,26,46,0.9)), url('https://images.unsplash.com/photo-1550745165-9bc0b252726f?ixlib=rb-4.0.3&auto=format&fit=crop&w=800&q=80') center/cover; display: flex; justify-content: center; align-items: center; text-align: center; z-index: 10;}
.cover-content h3 { color: white; font-size: 2rem; margin-bottom: 10px; }
.cover-content p { color: #bbaaaa; margin-bottom: 30px; }
.start-btn { background: #ff85a1; color: white; border: none; padding: 15px 40px; font-size: 1.2rem; font-weight: bold; border-radius: 30px; cursor: pointer; box-shadow: 0 0 20px rgba(255,133,161,0.5); transition: 0.3s; }
.start-btn:hover { transform: scale(1.05); }

.actual-game-container { width: 100%; height: 100%; padding: 20px; overflow-y: auto;}

.game-not-found { text-align: center; color: #7d6a6c; padding: 50px; }
.game-not-found h2 { color: #5c4b4d; margin-bottom: 15px; }
.cute-button { margin-top: 20px; border: none; padding: 10px 25px; border-radius: 20px; cursor: pointer; font-weight: bold; }
.cute-button.secondary { background: #ddd; color: #555; }

.side-card { background: white; border-radius: 20px; padding: 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); margin-bottom: 25px; }
.card-title { font-size: 1.1rem; font-weight: bold; color: #5c4b4d; margin-bottom: 20px; padding-bottom: 10px; border-bottom: 1px dashed #f0f0f0; }
.my-record { text-align: center; }
.record-score { font-size: 2.8rem; font-weight: 900; color: #ff85a1; margin: 10px 0; }
.unit { font-size: 1rem; color: #bbaaaa; }
.record-rank { color: #7d6a6c; font-size: 0.9rem; margin: 0; }

.rank-list { display: flex; flex-direction: column; gap: 15px; }
.rank-item { display: flex; align-items: center; gap: 12px; }
.r-idx { width: 24px; height: 24px; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 0.8rem; font-weight: bold; background: #eee; color: #888; }
.top-1 { background: #ffe6a1; color: #b08e2f; }
.top-2 { background: #ffd1dc; color: #b05b6f; }
.top-3 { background: #e0f2f1; color: #4db6ac; }
.r-avatar { width: 32px; height: 32px; background: #f5f5f5; border-radius: 50%; display: flex; justify-content: center; align-items: center; }
.r-name { flex: 1; font-weight: bold; color: #5c4b4d; font-size: 0.95rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;}
.r-score { font-weight: bold; color: #8e44ad; }
.empty-rank { text-align: center; color: #bbaaaa; font-size: 0.85rem; padding: 20px 0; }

.rating-card .rating-stats { margin-bottom: 15px; }
.rating-list-section { margin-top: 12px; border-top: 1px dashed #f0d0d0; padding-top: 10px; }
.rating-list-header { font-size: 0.85rem; font-weight: bold; color: #5c4b4d; margin-bottom: 8px; }
.rating-item { display: flex; justify-content: space-between; align-items: center; padding: 4px 0; font-size: 0.8rem; }
.rating-item-stars { color: #ffd700; }
.rating-item-user { color: #8b7e7e; }
.avg-rating { text-align: center; }
.avg-num { font-size: 2.5rem; font-weight: 900; color: #ff85a1; }
.stars { margin: 8px 0; }
.stars .star { font-size: 1.2rem; color: #ddd; }
.stars .star.filled { color: #ffc107; }
.total-ratings { font-size: 0.85rem; color: #bbaaaa; }

.my-rating { border-top: 1px dashed #f0f0f0; padding-top: 15px; margin-top: 10px; }
.rating-label { font-size: 0.9rem; color: #7d6a6c; margin-bottom: 10px; text-align: center; }
.rating-stars { display: flex; justify-content: center; gap: 5px; margin-bottom: 10px; }
.star-btn { font-size: 1.8rem; color: #ddd; cursor: pointer; transition: 0.2s; }
.star-btn.filled { color: #ffc107; }
.star-btn.disabled { cursor: default; opacity: 0.6; }
.star-btn:not(.disabled):hover { transform: scale(1.1); }
.rating-comment input { width: 100%; border: 1px solid #f0f0f0; border-radius: 10px; padding: 8px 12px; font-size: 0.85rem; outline: none; }
.rating-comment input:focus { border-color: #ffb6c1; }
</style>

<style scoped>
/* ====== GameDetailView 深色主题适配 ====== */
</style>

<style>
:root[data-theme="dark"] .game-detail { background-color: var(--cute-bg); }
:root[data-theme="dark"] .game-header { background: linear-gradient(135deg, #2a1a3e 0%, #3a2545 100%); }
:root[data-theme="dark"] .game-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .game-desc { color: var(--cute-text-sub); }
:root[data-theme="dark"] .game-content { grid-template-columns: 1fr 320px; }
:root[data-theme="dark"] .game-area { background: var(--cute-bg-card); border-color: var(--cute-border); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .side-card { background: var(--cute-bg-card); border-color: var(--cute-border); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .card-title { color: var(--cute-text-main); border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .record-score { color: var(--cute-primary); text-shadow: 0 2px 10px rgba(255,133,161,0.3); }
:root[data-theme="dark"] .record-rank { color: var(--cute-text-sub); }
:root[data-theme="dark"] .rank-list { border-top-color: var(--cute-border); }
:root[data-theme="dark"] .r-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .r-score { color: var(--cute-primary); }
:root[data-theme="dark"] .empty-rank { color: var(--cute-text-sub); }
:root[data-theme="dark"] .rating-card { background: var(--cute-bg-card) !important; }
:root[data-theme="dark"] .avg-num { text-shadow: 0 2px 15px rgba(255,193,7,0.4); }
:root[data-theme="dark"] .total-ratings { color: var(--cute-text-sub); }
:root[data-theme="dark"] .rating-label { color: var(--cute-text-sub); }
:root[data-theme="dark"] .rating-stars .star-btn.disabled { opacity: 0.4; }
:root[data-theme="dark"] .rating-comment input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .rating-comment input:focus { border-color: var(--cute-primary); }
:root[data-theme="dark"] .action-btns button { background: var(--cute-bg-card); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .action-btns button:hover { background: var(--cute-hover-bg); border-color: var(--cute-primary); color: var(--cute-primary); }
:root[data-theme="dark"] .action-btns button.favorited { background: rgba(255,193,7,0.1); border-color: #ffc107; color: #ffc107; }
:root[data-theme="dark"] .back-link { color: var(--cute-text-sub); }
:root[data-theme="dark"] .back-link:hover { color: var(--cute-primary); }
</style>
