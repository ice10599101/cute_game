<template>
  <div class="home-container">
    <section class="hero-banner-compact">
      <div class="banner-left">
        <div class="banner-badge">NEW · 小镇迎新派对进行中 🎉</div>
        <h1 class="banner-title">萌友小镇 🌸</h1>
        <p class="banner-desc">发现可爱，分享快乐，结识同伴</p>
        <div class="banner-actions">
          <button class="btn-play" @click="$router.push('/game')">🎮 开始游戏</button>
          <button class="btn-home" @click="$router.push('/user/home')">进入家园 🏡</button>
        </div>
        <div class="banner-stats">
          <div class="stat-item" @click="$router.push('/user/list')" style="cursor: pointer;">
            <span class="stat-num">{{ statistics.userCount.toLocaleString() }}</span>
            <span class="stat-label">小镇居民</span>
          </div>
          <div class="stat-item" @click="$router.push('/game')" style="cursor: pointer;">
            <span class="stat-num">{{ statistics.gameCount.toLocaleString() }}</span>
            <span class="stat-label">精选游戏</span>
          </div>
          <div class="stat-item" @click="$router.push('/community')" style="cursor: pointer;">
            <span class="stat-num">{{ statistics.postCount.toLocaleString() }}</span>
            <span class="stat-label">萌友动态</span>
          </div>
        </div>
      </div>
      <div class="banner-right">
        <div class="wheel-card" @click="openWheelDialog">
          <div class="wheel-card-header">
            <span class="wheel-card-badge">HOT</span>
            <span class="wheel-card-title">幸运抽奖</span>
          </div>
          <div class="wheel-card-body">
            <div class="wheel-card-icon">🎁</div>
            <div class="wheel-card-desc">每日免费抽</div>
            <div class="wheel-card-count">
              <span class="count-num">{{ freeDrawsLeft }}</span>
              <span class="count-label">次机会</span>
            </div>
          </div>
          <div class="wheel-card-footer">
            <span>点击参与 →</span>
          </div>
        </div>
      </div>
    </section>

    <section class="functional-modules">
      <div class="func-card luck-card" @click="handleDrawLuck">
        <div class="func-icon">🧧</div>
        <div class="func-info">
          <h4>今日锦囊</h4>
          <p class="highlight-text">{{ dailyLuck.phrase || '点击抽取今日好运...' }}</p>
        </div>
        <div class="coin-fly" v-if="dailyLuck.reward">+{{ dailyLuck.reward }}💰</div>
      </div>
      <div class="func-card board-card" @click="$router.push('/announcement')">
        <div class="func-icon">📢</div>
        <div class="func-info">
          <h4>公共布告</h4>
          <transition name="fade" mode="out-in">
            <p :key="currentBoardIndex" class="board-text">
              <strong>{{ publicBoard[currentBoardIndex]?.nickname || '系统' }}:</strong> 
              {{ publicBoard[currentBoardIndex]?.content || '欢迎来到萌友小镇~' }}
            </p>
          </transition>
        </div>
      </div>
      <div class="func-card task-card" @click="$router.push('/task')">
        <div class="func-icon">📋</div>
        <div class="func-info">
          <h4>每日任务</h4>
          <p>完成今日挑战，领取 100 金币</p>
        </div>
      </div>
    </section>

    <main class="main-layout">
      <div class="layout-left">
        <div class="module-card">
          <div class="section-header">
            <div class="title-wrap"><span class="title-icon">📝</span><h2>博客动态</h2></div>
            <span class="view-more" @click="$router.push('/blog')">更多博客 →</span>
          </div>
          <div class="home-blog-list" v-if="homeBlogs.length > 0">
            <BlogCard v-for="blog in homeBlogs" :key="blog.id" :blog="blog" :show-top-badge="false" @navigate="(blog) => $router.push(`/blog/${blog.id}`)" />
          </div>
          <div v-else class="empty-data">暂无博客，快去写第一篇吧~</div>
        </div>

        <div class="module-card mt-30">
          <div class="section-header">
            <div class="title-wrap"><span class="title-icon">⚔️</span><h2>赛事中心</h2></div>
            <span class="view-more" @click="$router.push('/competition')">全部赛事 →</span>
          </div>
          <div class="competition-wrapper">
            <div class="comp-group">
              <h3 class="comp-group-title"><span class="dot live"></span> 正在进行</h3>
              <div class="comp-card live-card" v-for="comp in activeComps" :key="comp.id">
                <div class="comp-icon">🏆</div>
                <div class="comp-info">
                  <h4>{{ comp.name || comp.title || '限时挑战赛' }}</h4>
                  <p>状态: 进行中 | 奖励丰厚</p>
                </div>
                <button class="btn-join live-btn" @click="$router.push('/competition')">去打榜</button>
              </div>
            </div>
            
            <div class="comp-group" v-if="upcomingComps.length > 0">
              <h3 class="comp-group-title"><span class="dot upcoming"></span> 即将开始</h3>
              <div class="comp-card upcoming-card" v-for="comp in upcomingComps" :key="comp.id">
                <div class="comp-icon">⏳</div>
                <div class="comp-info">
                  <h4>{{ comp.name || comp.title }}</h4>
                  <p>开赛时间: {{ comp.startTime || '即将公布' }}</p>
                </div>
                <button class="btn-join upcoming-btn">预报名</button>
              </div>
            </div>

            <div v-if="activeComps.length === 0 && upcomingComps.length === 0" class="empty-data">
              当前暂无赛事，敬请期待...
            </div>
          </div>
        </div>

        <div class="module-card mt-30">
          <div class="section-header">
            <div class="title-wrap"><span class="title-icon">💬</span><h2>萌友圈动态</h2></div>
            <span class="view-more" @click="$router.push('/community')">更多动态 →</span>
          </div>
          <div class="home-post-list" v-if="homePosts.length > 0">
            <PostCard v-for="post in homePosts" :key="post.id" :post="post" :show-favorite="true" />
          </div>
          <div v-else class="empty-data">暂无动态，去社区逛逛吧~</div>
        </div>
      </div>

      <div class="layout-right">
        <div class="side-widget">
          <div class="widget-header"><span class="title-icon">🔥</span><h2>热门推荐</h2></div>
          <div class="hot-game-list">
            <div class="hot-game-item" v-for="game in hotGames" :key="game.id" @click="$router.push(`/game/detail/${game.id}`)">
              <div class="game-icon">{{ game.icon || '🎮' }}</div>
              <div class="game-info">
                <h4>{{ game.name }}</h4>
                <div class="game-meta">⭐ {{ game.rating || '5.0' }} | 👥 {{ game.playCount || 0 }}</div>
              </div>
              <button class="play-arrow-btn">▶</button>
            </div>
          </div>
        </div>

        <div class="side-widget">
          <div class="widget-header"><span class="title-icon">👑</span><h2>金币土豪榜</h2></div>
          <div class="leaderboard-list">
            <div class="rank-item" v-for="(user, index) in rankList" :key="user.id">
              <div class="rank-pill" :class="'rank-' + (index + 1)">{{ index + 1 }}</div>
              <div class="rank-avatar" v-if="user.avatar">
                <img :src="getFullUrl(user.avatar)" alt="头像" class="avatar-img" />
              </div>
              <div class="rank-avatar" v-else>🐱</div>
              <div class="rank-name clickable-name" @click="goUserProfile(user.id)">{{ user.nickname || user.username }}</div>
              <div class="rank-coins">💰 {{ user.coins }}</div>
            </div>
          </div>
        </div>

        <div class="side-widget">
          <div class="widget-header">
            <div class="title-wrap"><span class="title-icon">🎮</span><h2>游戏高分榜</h2></div>
            <select v-model="selectedGameId" @change="switchGame" class="game-select-mini">
              <option v-for="game in hotGames" :key="game.id" :value="game.id">
                {{ game.name }}
              </option>
            </select>
          </div>
          <div class="score-tabs">
            <div class="tab-item" :class="{ active: scoreTab === 'all' }" @click="switchScoreTab('all')">总榜</div>
            <div class="tab-item" :class="{ active: scoreTab === 'week' }" @click="switchScoreTab('week')">周榜</div>
            <div class="tab-item" :class="{ active: scoreTab === 'month' }" @click="switchScoreTab('month')">月榜</div>
          </div>
          <div class="leaderboard-list mt-15">
            <div class="rank-item" v-for="(user, index) in scoreRankList" :key="index">
              <div class="rank-pill" :class="'rank-' + (index + 1)">{{ index + 1 }}</div>
              <div class="rank-avatar" v-if="user.avatar">
                <img :src="getFullUrl(user.avatar)" alt="头像" class="avatar-img" />
              </div>
              <div class="rank-avatar" v-else>🐱</div>
              <div class="rank-name clickable-name" @click="goUserProfile(user.userId)">{{ user.nickname || user.username }}</div>
              <div class="rank-score-val">{{ user.score || 0 }} 分</div>
            </div>
            <div v-if="scoreRankList.length === 0" class="empty-data" style="padding: 20px 0;">榜单暂无数据</div>
          </div>
        </div>

      </div>
    </main>

    <div class="wheel-dialog-overlay" v-if="showWheelDialog" @click.self="showWheelDialog = false">
      <div class="wheel-dialog">
        <div class="wheel-dialog-header">
          <div class="header-decor-left">🌟</div>
          <h2>🎀 萌友幸运转盘</h2>
          <div class="header-decor-right">✨</div>
          <button class="wheel-close-btn" @click="showWheelDialog = false">✕</button>
        </div>
        
        <div class="wheel-info-bar">
          <div class="info-item">
            <div class="info-icon-wrapper">🆓</div>
            <div class="info-text">
              <span class="info-label">今日免费</span>
              <span class="info-value">{{ freeDrawsLeft }} 次</span>
            </div>
          </div>
          <div class="info-divider"></div>
          <div class="info-item">
            <div class="info-icon-wrapper">💰</div>
            <div class="info-text">
              <span class="info-label">金币抽奖</span>
              <span class="info-value">50/次</span>
            </div>
          </div>
          <div class="info-divider"></div>
          <div class="info-item">
            <div class="info-icon-wrapper">🎯</div>
            <div class="info-text">
              <span class="info-label">额外机会</span>
              <span class="info-value">{{ extraDrawsLeft }} 次</span>
            </div>
          </div>
        </div>

        <div class="wheel-wrapper">
          <div class="wheel-pointer"></div>
          <div class="wheel-border">
            <div 
              class="wheel" 
              :style="{ transform: `rotate(${wheelRotation}deg)`, background: wheelBackground }"
            >
              <div 
                v-for="(prize, index) in prizes" 
                :key="index"
                class="prize-label"
                :style="{ transform: `rotate(${index * (360 / prizes.length) + (360 / prizes.length / 2)}deg) translateY(-110px) translateX(-50%)` }"
              >
                <div 
                  class="prize-label-inner"
                  :style="{ transform: `rotate(${- (index * (360 / prizes.length) + (360 / prizes.length / 2))}deg)` }"
                >
                  <span class="prize-icon">{{ prize.icon }}</span>
                  <span class="prize-name">{{ prize.name }}</span>
                </div>
              </div>
            </div>
          </div>
          <div class="wheel-center" @click="() => { if (!isSpinning) spinWheel(); }">
            <div class="wheel-center-inner">
              <span class="center-icon">🎰</span>
              <span class="center-text">抽奖</span>
            </div>
          </div>
        </div>

        <div class="wheel-controls">
          <button 
            class="btn-spin" 
            v-if="freeDrawsLeft > 0"
            :disabled="isSpinning"
            @click="() => {
spinWheel(); }"
          >
            {{ isSpinning ? '🎰 抽奖中...' : '🎲 开始抽奖' }}
          </button>
          <button 
            class="btn-coin-spin" 
            :disabled="isSpinning || extraDrawsLeft <= 0 || (userStore.userInfo.coins || 0) < 50"
            @click="() => {
spinWheelWithCoin(); }"
          >
            💰 50金币抽奖 ({{ extraDrawsLeft }})
          </button>
          <div 
            v-if="freeDrawsLeft <= 0 && extraDrawsLeft <= 0"
            class="no-spins-left"
          >
            今日抽奖次数已用完，明天再来吧~
          </div>
        </div>

        <div class="prize-list">
          <div class="prize-list-header">
            <span class="prize-list-title">🎁 奖品一览</span>
            <span class="prize-list-hint">点击奖品查看详情</span>
          </div>
          <div class="prize-grid">
            <div v-for="(prize, index) in prizes" :key="index" class="prize-item">
              <div class="prize-item-inner">
                <span class="prize-icon">{{ prize.icon }}</span>
                <div class="prize-info">
                  <span class="prize-text">{{ prize.name }}</span>
                  <span class="prize-prob">{{ prize.probability }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="prize-result-overlay" v-if="showPrizeResult" @click.self="showPrizeResult = false">
      <div class="prize-result-dialog">
        <div class="confetti" v-if="showConfetti">
          <span v-for="i in 30" :key="i" class="confetti-piece" :style="getConfettiStyle(i)">
            {{ ['🎉', '🎊', '✨', '💖', '⭐', '🌟'][i % 6] }}
          </span>
        </div>
        <div class="result-header">
          <span class="result-star">⭐</span>
          <h2>恭喜中奖！</h2>
          <span class="result-star">⭐</span>
        </div>
        <div class="prize-icon-bounce">
          <div class="prize-icon-large">{{ currentPrize?.icon }}</div>
        </div>
        <div class="prize-name-large">{{ currentPrize?.name }}</div>
        <p class="prize-desc">{{ currentPrize?.desc }}</p>
        <button class="btn-collect" @click="collectPrize">
          <span class="btn-collect-text">🎁 收下奖励</span>
        </button>
      </div>
    </div>

    <transition name="fade">
      <div class="image-preview-overlay" v-if="previewImageUrl" @click="previewImageUrl = ''">
        <div class="image-preview-box" @click.stop>
          <button class="image-preview-close" @click="previewImageUrl = ''">✕</button>
          <img :src="previewImageUrl" alt="预览" />
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useUserStore } from '../stores/user'
import { useThemeStore } from '../stores/theme'
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import { getFullUrl } from '../utils/url'
import PostCard from '../components/PostCard.vue'
import BlogCard from '../components/BlogCard.vue'

const router = useRouter()

const goUserProfile = (userId) => {
  if (!userId) return
  router.push(`/user/profile/${userId}`)
}

const userStore = useUserStore()
const themeStore = useThemeStore()
const hotGames = ref([])
const rankList = ref([])
const publicBoard = ref([])
const dailyLuck = ref({})
const previewImageUrl = ref('')
const currentBoardIndex = ref(0)
const statistics = ref({ userCount: 0, gameCount: 0, postCount: 0 })
let timer = null

// 幸运转盘状态
const showWheelDialog = ref(false)
const showPrizeResult = ref(false)
const showConfetti = ref(false)
const isSpinning = ref(false)
const wheelRotation = ref(0)
const freeDrawsLeft = ref(1)
const extraDrawsLeft = ref(3)
const currentPrize = ref(null)
const isUsingCoinSpin = ref(false)

// 打开转盘弹窗
const openWheelDialog = async () => {
  showWheelDialog.value = true
  await loadWheelInfo()
}

// 加载转盘信息
const loadWheelInfo = async () => {
  if (!userStore.isLoggedIn) return
  try {
    const res = await request.get('/api/wheel/info')
    if (res) {
      freeDrawsLeft.value = res.freeSpinsLeft ?? 1
      extraDrawsLeft.value = res.coinSpinsLeft ?? 3
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

// 奖品配置
const prizes = ref([
  { icon: '🎀', name: '超级大奖', desc: '500金币 + 专属头像框7天', probability: '1%', color: '#FFE4E1', darkColor: '#4a2a2e', coins: 500 },
  { icon: '🎮', name: '游戏礼包', desc: '200金币 + 游戏加成卡', probability: '5%', color: '#E6E6FA', darkColor: '#3a3048', coins: 200 },
  { icon: '💰', name: '金币奖励', desc: '获得88金币', probability: '20%', color: '#FFFACD', darkColor: '#484020', coins: 88 },
  { icon: '📝', name: '动态置顶', desc: '动态置顶24小时', probability: '10%', color: '#E0FFFF', darkColor: '#203840', coins: 0 },
  { icon: '🎨', name: '专属表情包', desc: '解锁1个专属表情包', probability: '15%', color: '#FFEFD5', darkColor: '#483820', coins: 0 },
  { icon: '🌟', name: '经验加成', desc: '经验值+50', probability: '19%', color: '#F0FFF0', darkColor: '#203828', coins: 0 },
  { icon: '🐱', name: '谢谢参与', desc: '安慰奖：10金币', probability: '30%', color: '#FFF0F5', darkColor: '#3a2028', coins: 10 }
])

const wheelBackground = computed(() => {
  const segmentDeg = 360 / prizes.value.length
  let gradient = 'conic-gradient('
  prizes.value.forEach((prize, index) => {
    const startDeg = index * segmentDeg
    const endDeg = (index + 1) * segmentDeg
    const prizeColor = themeStore.isDark ? (prize.darkColor || prize.color) : prize.color
    gradient += `${prizeColor} ${startDeg}deg ${endDeg}deg`
    if (index < prizes.value.length - 1) {
      gradient += ', '
    }
  })
  gradient += ')'
  return gradient
})

const activeComps = ref([])
const upcomingComps = ref([])
const homeBlogs = ref([])
const homePosts = ref([])

// 🌟 排行榜状态
const scoreTab = ref('all') 
const scoreRankList = ref([])
const selectedGameId = ref(1) // 默认游戏ID

const loadData = async () => {
  try {
    const [games, ranks, boards, stats] = await Promise.all([
      request.get('/api/game/hot-list').catch(() => []),
      request.get('/api/game/leaderboard').catch(() => []),
      request.get('/api/board/public').catch(() => []),
      request.get('/api/common/statistics').catch(() => {})
    ])
    
    // 严谨剥离数据
    hotGames.value = games || []
    
    // 🌟 如果有热门游戏，把下拉框默认值设为第一个游戏的 ID
    if (hotGames.value.length > 0) {
      selectedGameId.value = hotGames.value[0].id
    }

    rankList.value = ranks || []
    publicBoard.value = boards || []
    statistics.value = stats || { userCount: 0, gameCount: 0, postCount: 0 }
    
    await loadCompetitions()
    await loadScoreRank('all')
    await loadHomeBlogs()
    await loadHomePosts()

    if (publicBoard.value.length > 1) {
      timer = setInterval(() => {
        currentBoardIndex.value = (currentBoardIndex.value + 1) % publicBoard.value.length
      }, 4000)
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadCompetitions = async () => {
  try {
    const res = await request.get('/api/competition/list').catch(() => [])
    const list = res || []
    activeComps.value = list.filter(c => c.status === 1 || !c.status) 
    upcomingComps.value = list.filter(c => c.status === 0) 
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadHomeBlogs = async () => {
  try {
    const res = await request.get('/api/blog/list', { params: { size: 10 } })
    homeBlogs.value = res?.records || (Array.isArray(res) ? res : [])
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadHomePosts = async () => {
  try {
    const res = await request.get('/api/post/all-list', { params: { size: 5 } })
    const records = res?.records || (Array.isArray(res) ? res : [])
    homePosts.value = records.map(item => {
      const post = item.post || item
      return {
        id: post.id,
        userId: post.userId,
        content: post.content,
        images: post.images,
        likeCount: post.likeCount,
        commentCount: post.commentCount || 0,
        createTime: post.createdAt || post.createTime,
        updateTime: post.updatedAt || post.updateTime,
        nickname: item.authorName || post.nickname || post.username,
        username: item.authorName || post.nickname || post.username,
        avatar: item.authorAvatar || post.avatar,
        hasLiked: item.hasLiked || false
      }
    })
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

// 🌟 核心：按下拉框选中的游戏 ID 请求榜单
const loadScoreRank = async (type) => {
  try {
    const res = await request.get(`/api/game-score/leaderboard`, {
      params: {
        gameId: selectedGameId.value, // 动态传递下拉框的 ID
        type: type
      }
    }).catch(() => null)
    
    scoreRankList.value = res || []
  } catch (err) {
    scoreRankList.value = []
  }
}

// 切换下拉框时触发
const switchGame = () => {
  loadScoreRank(scoreTab.value)
}

// 切换时间 Tab 时触发
const switchScoreTab = (type) => {
  scoreTab.value = type
  loadScoreRank(type)
}

const handleDrawLuck = async () => {
  if (!userStore.isLoggedIn) return ElMessage.warning('登录后才能抽取锦囊哦~')
  try {
    // 🌟 修复点 2：将 luck 修正为 lottery，对齐后端的接口
    const data = await request.post('/api/entertainment/lottery')
    dailyLuck.value = data
    ElMessage.success(`抽中锦囊！获得 ${data.reward} 金币`)
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const spinWheel = async () => {
if (isSpinning.value) {
return
  }
  if (freeDrawsLeft.value <= 0 && extraDrawsLeft.value <= 0) {
    ElMessage.warning('今日抽奖次数已用完~')
    return
  }

  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录~')
    return
  }
isSpinning.value = true
  isUsingCoinSpin.value = false

  let res = null
  try {
res = await request.post('/api/wheel/spin-free')
} catch (err) {
ElMessage.error(err.message || '抽奖失败')
    isSpinning.value = false
    await loadWheelInfo()
    return
  }

  await doSpin(res)
}

const spinWheelWithCoin = async () => {
if (isSpinning.value) {
return
  }
  if ((userStore.userInfo.coins || 0) < 50) {
    ElMessage.warning('金币不足~')
    return
  }
  if (extraDrawsLeft.value <= 0) {
    ElMessage.warning('今日额外抽奖次数已用完~')
    return
  }

  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录~')
    return
  }
isSpinning.value = true
  isUsingCoinSpin.value = true

  let res = null
  try {
res = await request.post('/api/wheel/spin-coin')
} catch (err) {
ElMessage.error(err.message || '抽奖失败')
    isSpinning.value = false
    await loadWheelInfo()
    return
  }

  await doSpin(res)
}

const doSpin = async (res) => {
  const prizeIndex = res.prizeIndex
  const prize = res.prize
  const segmentDeg = 360 / prizes.value.length
  
  const targetRotation = wheelRotation.value + 1800 + (prizeIndex * segmentDeg) + (segmentDeg / 2)
  wheelRotation.value = targetRotation

  setTimeout(() => {
    currentPrize.value = prize
    showConfetti.value = true
    showPrizeResult.value = true
    isSpinning.value = false
    
    if (res.freeSpinsLeft !== undefined) {
      freeDrawsLeft.value = res.freeSpinsLeft
    }
    if (res.coinSpinsLeft !== undefined) {
      extraDrawsLeft.value = res.coinSpinsLeft
    }
    if (res.userCoins !== undefined) {
      userStore.userInfo.coins = res.userCoins
    }
    userStore.fetchUserInfo()
  }, 4000)
}

const collectPrize = () => {
  if (!currentPrize.value) {
    showPrizeResult.value = false
    showConfetti.value = false
    currentPrize.value = null
    return
  }

  if (currentPrize.value.coins > 0) {
    ElMessage.success(`🎊 恭喜获得 ${currentPrize.value.coins} 金币！已发放到您的账户~`)
  } else if (currentPrize.value.name === '动态置顶') {
    ElMessage.success('📝 动态置顶功能正在开发中，敬请期待！')
  } else if (currentPrize.value.name === '专属表情包') {
    ElMessage.success('🎨 专属表情包功能正在开发中，敬请期待！')
  } else if (currentPrize.value.name === '经验加成') {
    ElMessage.success('🌟 经验加成功能正在开发中，敬请期待！')
  } else if (currentPrize.value.name === '游戏礼包') {
    ElMessage.success('🎮 游戏礼包功能正在开发中，敬请期待！')
  } else if (currentPrize.value.name === '超级大奖') {
    ElMessage.success('🎀 专属头像框功能正在开发中，金币已发放！')
  } else {
    ElMessage.success('🎁 奖励已领取！')
  }
  
  showPrizeResult.value = false
  showConfetti.value = false
  currentPrize.value = null
}

const getConfettiStyle = (index) => {
  const angle = (index * 18) * Math.PI / 180
  const distance = 80 + Math.random() * 60
  return {
    left: '50%',
    top: '50%',
    transform: `translate(-50%, -50%) translate(${Math.cos(angle) * distance}px, ${Math.sin(angle) * distance}px) rotate(${Math.random() * 360}deg)`,
    opacity: 0,
    animation: `confetti-fall 2s ease-out ${index * 0.05}s forwards`
  }
}

const handleImageClick = (e) => {
  if (e.target.tagName === 'IMG' && e.target.closest('.home-post-content')) {
    previewImageUrl.value = e.target.src
  }
}

onMounted(() => {
  loadData()
  document.addEventListener('click', handleImageClick)
})
onUnmounted(() => {
  clearInterval(timer)
  document.removeEventListener('click', handleImageClick)
})
</script>

<style scoped>
.home-container { display: flex; flex-direction: column; gap: 30px; max-width: 1200px; margin: 0 auto; padding-bottom: 60px; color: #5c4b4d; }

/* 1. 顶部 Banner */
.hero-banner-compact { background: linear-gradient(135deg, #FFB6C1 0%, #FFD1DC 100%); border-radius: 24px; padding: 35px 50px; display: flex; justify-content: space-between; position: relative; overflow: hidden; }
.banner-left { position: relative; z-index: 2; max-width: 600px; }
.banner-badge { display: inline-block; background: rgba(255, 255, 255, 0.5); color: #c75c74; padding: 4px 14px; border-radius: 20px; font-size: 0.8rem; font-weight: bold; margin-bottom: 12px; }
.banner-title { font-size: 2.8rem; margin: 0 0 10px 0; font-weight: 900; color: #5c4b4d; }
.banner-desc { font-size: 1.05rem; color: #7d6a6c; margin-bottom: 25px; }
.banner-actions { display: flex; gap: 16px; margin-bottom: 25px; }
.btn-play { background: #ff85a1; color: white; border: none; padding: 10px 28px; border-radius: 30px; font-size: 1rem; font-weight: bold; cursor: pointer; box-shadow: 0 4px 12px rgba(255, 133, 161, 0.4); }
.btn-home { background: white; color: #ff85a1; border: none; padding: 10px 28px; border-radius: 30px; font-size: 1rem; font-weight: bold; cursor: pointer; }
.banner-stats { display: flex; gap: 40px; }
.stat-item { display: flex; flex-direction: column; }
.stat-num { font-size: 1.5rem; font-weight: bold; color: #5c4b4d; }
.stat-label { font-size: 0.8rem; color: #7d6a6c; margin-top: 2px; }
.banner-right { position: absolute; right: 0; top: 0; width: 40%; height: 100%; }
.decor { position: absolute; opacity: 0.9; }
.cat-face { right: 8%; top: 10%; font-size: 7rem; }
.gift-box { right: 35%; top: 20%; font-size: 2.5rem; }
.heart-pink { right: 25%; bottom: 15%; font-size: 3rem; }

/* 2. 小镇速递 */
.functional-modules { display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; }
.func-card { background: white; border-radius: 16px; padding: 20px; display: flex; align-items: center; gap: 15px; box-shadow: 0 4px 12px rgba(0,0,0,0.02); cursor: pointer; transition: 0.3s; position: relative; }
.func-card:hover { transform: translateY(-4px); box-shadow: 0 8px 20px rgba(0,0,0,0.05); }
.func-icon { font-size: 2.2rem; }
.func-info h4 { margin: 0; font-size: 1rem; color: #5c4b4d; }
.func-info p { margin: 4px 0 0; font-size: 0.85rem; color: #bbaaaa; }
.highlight-text { color: #ff85a1 !important; font-weight: bold; }
.board-text { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.coin-fly { position: absolute; right: 15px; top: 15px; color: #F5A623; font-weight: bold; }

/* 3. 左右分栏 */
.main-layout { display: grid; grid-template-columns: 1fr 340px; gap: 30px; }
.module-card, .side-widget { background: white; border-radius: 20px; padding: 24px; box-shadow: 0 4px 12px rgba(0,0,0,0.02); }
.side-widget { margin-bottom: 30px; }
.mt-30 { margin-top: 30px; }
.mt-15 { margin-top: 15px; }
.section-header, .widget-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.title-wrap { display: flex; align-items: center; gap: 10px; }
.title-icon { font-size: 1.4rem; }
h2 { font-size: 1.25rem; font-weight: bold; margin: 0; }
.view-more { font-size: 0.85rem; color: #bbaaaa; cursor: pointer; }

/* 动态列表 */
.post-list { display: flex; flex-direction: column; gap: 16px; }
.post-card { border-bottom: 1px solid #f8f0f0; padding-bottom: 20px; }
.post-card:last-child { border-bottom: none; padding-bottom: 0; }
.post-header { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
.post-avatar { width: 40px; height: 40px; background: #fff0f3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 1.4rem; overflow: hidden; }
.avatar-img { width: 100%; height: 100%; border-radius: 50%; object-fit: cover; }
.post-name { font-weight: bold; font-size: 1rem; display: block; }
.post-time { font-size: 0.8rem; color: #bbaaaa; }
.post-more-btn { margin-left: auto; background: none; border: none; color: #ccc; cursor: pointer; }
.post-content { color: #7d6a6c; line-height: 1.6; margin-bottom: 10px; }
.post-edit-time { font-size: 0.75rem; color: #999; }
.post-images img { max-width: 120px; max-height: 120px; border-radius: 8px; object-fit: cover; border: 1px solid #f0f0f0; margin-bottom: 8px; }
.post-footer { display: flex; gap: 20px; color: #bbaaaa; font-size: 0.9rem; }
.action-btn { display: flex; align-items: center; gap: 6px; cursor: pointer; }

/* 赛事中心样式 */
.competition-wrapper { display: flex; flex-direction: column; gap: 25px; }
.comp-group-title { font-size: 1.05rem; color: #5c4b4d; margin: 0 0 15px 0; display: flex; align-items: center; gap: 8px; }
.dot { width: 8px; height: 8px; border-radius: 50%; }
.dot.live { background: #ff4d4f; box-shadow: 0 0 8px rgba(255,77,79,0.5); animation: pulse 1.5s infinite; }
.dot.upcoming { background: #1890ff; }
@keyframes pulse { 0% { opacity: 1; transform: scale(1); } 50% { opacity: 0.5; transform: scale(1.5); } 100% { opacity: 1; transform: scale(1); } }
.comp-card { display: flex; align-items: center; gap: 15px; padding: 15px; border-radius: 16px; margin-bottom: 12px; transition: 0.3s; }
.live-card { background: #fff1f0; border: 1px solid #ffa39e; }
.upcoming-card { background: #e6f7ff; border: 1px solid #91d5ff; }
.comp-icon { font-size: 2.2rem; }
.comp-info h4 { margin: 0 0 5px 0; font-size: 1.05rem; color: #5c4b4d; }
.comp-info p { margin: 0; font-size: 0.85rem; color: #7d6a6c; }
.btn-join { margin-left: auto; border: none; padding: 8px 20px; border-radius: 20px; font-weight: bold; cursor: pointer; }
.live-btn { background: #ff4d4f; color: white; box-shadow: 0 4px 10px rgba(255,77,79,0.3); }
.upcoming-btn { background: white; color: #1890ff; border: 1px solid #1890ff; }

/* 排行榜通用 */
.leaderboard-list { display: flex; flex-direction: column; gap: 12px; }
.rank-item { display: flex; align-items: center; gap: 12px; padding: 8px 0; border-bottom: 1px solid #fcfcfc; }
.rank-pill { width: 24px; height: 24px; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 0.8rem; font-weight: bold; background: #f5f5f5; color: #999; }
.rank-1 { background: #fff8e1; color: #ffb300; }
.rank-2 { background: #ffebee; color: #e57373; }
.rank-3 { background: #e0f2f1; color: #4db6ac; }
.rank-avatar { width: 32px; height: 32px; background: #f5f5f5; border-radius: 50%; display: flex; justify-content: center; align-items: center; overflow: hidden; }
.rank-name { flex: 1; font-size: 0.95rem; font-weight: bold; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;}
.clickable-name { cursor: pointer; transition: 0.2s; }
.clickable-name:hover { color: #ff85a1; }
.rank-coins, .rank-score-val { font-size: 0.9rem; font-weight: bold; }
.rank-coins { color: #f5a623; }
.rank-score-val { color: #8e44ad; }

/* Tab 切换 */
.score-tabs { display: flex; background: #f5f7fa; border-radius: 20px; padding: 4px; }
.tab-item { flex: 1; text-align: center; padding: 6px 0; font-size: 0.85rem; font-weight: bold; color: #bbaaaa; cursor: pointer; border-radius: 16px; transition: 0.3s; }
.tab-item.active { background: white; color: #ff85a1; box-shadow: 0 2px 8px rgba(0,0,0,0.05); }

/* 🌟 下拉框样式 */
.game-select-mini {
  padding: 4px 10px;
  border-radius: 12px;
  border: 1px solid #ffb6c1;
  outline: none;
  background: #fff0f3;
  color: #ff85a1;
  font-weight: bold;
  font-family: inherit;
  font-size: 0.85rem;
  cursor: pointer;
  transition: 0.3s;
}
.game-select-mini:hover {
  background: #ff85a1;
  color: white;
}

/* 热门游戏 */
.hot-game-list { display: flex; flex-direction: column; gap: 16px; }
.hot-game-item { display: flex; align-items: center; gap: 12px; cursor: pointer; padding: 8px; border-radius: 12px; transition: 0.3s;}
.hot-game-item:hover { background: #fffafb; }
.game-icon { font-size: 2rem; width: 48px; height: 48px; background: #fdfdfd; border: 1px solid #f5f5f5; border-radius: 12px; display: flex; justify-content: center; align-items: center; }
.game-info h4 { margin: 0 0 4px 0; font-size: 1rem; }
.game-meta { font-size: 0.8rem; color: #bbaaaa; }
.play-arrow-btn { margin-left: auto; background: none; border: none; color: #ff85a1; font-size: 1rem; cursor: pointer; }
.empty-data { text-align: center; color: #bbaaaa; font-size: 0.85rem; }

.home-blog-list { display: flex; flex-direction: column; gap: 14px; }
.home-blog-card {
  display: flex; gap: 16px; padding: 16px; border-radius: 16px;
  cursor: pointer; transition: 0.3s; border: 1px solid #f5f5f5;
}
.home-blog-card:hover { background: #fff5f7; border-color: #ffe0e8; transform: translateY(-2px); box-shadow: 0 6px 16px rgba(255,133,161,0.08); }
.home-blog-cover { width: 160px; height: 110px; border-radius: 12px; overflow: hidden; flex-shrink: 0; }
.home-blog-cover img { width: 100%; height: 100%; object-fit: cover; }
.home-blog-body { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.home-blog-title { font-size: 1rem; color: #5c4b4d; margin: 0 0 8px 0; font-weight: 700; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.home-blog-summary { font-size: 0.85rem; color: #bbaaaa; margin: 0 0 auto 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; line-height: 1.6; }
.home-blog-meta { display: flex; justify-content: space-between; align-items: center; margin-top: 10px; font-size: 0.8rem; color: #bbaaaa; }
.home-blog-author { display: flex; align-items: center; gap: 6px; cursor: pointer; }
.mini-avatar { width: 22px; height: 22px; background: #FFF0F3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 0.7rem; overflow: hidden; }
.home-blog-author .author-name { font-weight: 500; color: #8c7b7d; }
.home-blog-author:hover .author-name { color: #ff85a1; }
.home-blog-stats { display: flex; gap: 10px; }

.home-post-list { display: flex; flex-direction: column; gap: 14px; }
.home-post-item { padding: 14px; border-radius: 14px; border: 1px solid #f5f5f5; transition: 0.2s; }
.home-post-item:hover { background: #fff5f7; border-color: #ffe0e8; }
.home-post-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.home-post-author { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.home-post-author .author-name { font-weight: 600; color: #5c4b4d; font-size: 0.9rem; }
.home-post-author:hover .author-name { color: #ff85a1; }
.home-post-time { font-size: 0.8rem; color: #bbaaaa; }
.home-post-content { font-size: 0.95rem; color: #5c4b4d; line-height: 1.6; margin: 0 0 10px 0; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.home-post-images { margin-bottom: 10px; display: flex; gap: 6px; flex-wrap: wrap; }
.home-post-images img { width: 80px; height: 80px; object-fit: cover; border-radius: 8px; border: 1px solid #f0f0f0; cursor: pointer; transition: 0.2s; }
.home-post-images img:hover { opacity: 0.85; }
.home-post-stats { display: flex; gap: 15px; font-size: 0.85rem; color: #bbaaaa; }
.home-post-action { cursor: pointer; transition: 0.2s; padding: 2px 6px; border-radius: 12px; }
.home-post-action:hover { background: #fff0f3; color: #ff85a1; }
.home-post-action.liked { color: #ff4d6a; font-weight: 600; }

/* 动画 */
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* 评论区 */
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

/* 横幅右侧转盘卡片 */
.wheel-card {
  position: absolute;
  right: 8%;
  top: 50%;
  transform: translateY(-50%);
  background: linear-gradient(145deg, #fffbeb 0%, #fff8dc 100%);
  border-radius: 24px;
  padding: 20px 24px;
  cursor: pointer;
  box-shadow: 0 10px 30px rgba(255, 215, 0, 0.25);
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  animation: float-bounce 3s ease-in-out infinite;
  border: 3px solid rgba(255, 215, 0, 0.3);
  overflow: hidden;
}
.wheel-card::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.4) 0%, transparent 60%);
  animation: shimmer 3s ease-in-out infinite;
}
.wheel-card:hover {
  transform: translateY(-50%) scale(1.08);
  box-shadow: 0 15px 40px rgba(255, 133, 161, 0.35);
  border-color: #ff85a1;
}
.wheel-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  position: relative;
  z-index: 1;
}
.wheel-card-badge {
  background: linear-gradient(135deg, #ff6b8e 0%, #ff85a1 100%);
  color: white;
  font-size: 0.7rem;
  font-weight: bold;
  padding: 4px 10px;
  border-radius: 20px;
  letter-spacing: 1px;
}
.wheel-card-title {
  font-size: 1rem;
  font-weight: 900;
  color: #5c4b4d;
}
.wheel-card-body {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  position: relative;
  z-index: 1;
}
.wheel-card-icon {
  font-size: 3.5rem;
  animation: spin-slow 8s linear infinite;
  filter: drop-shadow(0 4px 8px rgba(255, 133, 161, 0.3));
}
.wheel-card-desc {
  font-size: 0.9rem;
  color: #ff85a1;
  font-weight: bold;
}
.wheel-card-count {
  display: flex;
  align-items: baseline;
  gap: 4px;
}
.count-num {
  font-size: 2rem;
  font-weight: 900;
  color: #ff6b8e;
  line-height: 1;
}
.count-label {
  font-size: 0.85rem;
  color: #bbaaaa;
}
.wheel-card-footer {
  margin-top: 10px;
  text-align: center;
  position: relative;
  z-index: 1;
}
.wheel-card-footer span {
  font-size: 0.85rem;
  color: #ff85a1;
  font-weight: 600;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes float-bounce {
  0%, 100% { transform: translateY(-50%); }
  50% { transform: translateY(-58%); }
}
@keyframes spin-slow {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
@keyframes shimmer {
  0%, 100% { transform: translate(-30%, -30%); }
  50% { transform: translate(30%, 30%); }
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

/* 转盘弹窗遮罩 */
.wheel-dialog-overlay, .prize-result-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(135deg, rgba(255, 182, 193, 0.8) 0%, rgba(255, 209, 220, 0.8) 100%);
  backdrop-filter: blur(10px);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 9999;
  padding: 20px;
}
.wheel-dialog {
  background: linear-gradient(145deg, #ffffff 0%, #fffafb 100%);
  border-radius: 32px;
  padding: 28px;
  max-width: 550px;
  width: 100%;
  max-height: 92vh;
  overflow-y: auto;
  box-shadow: 0 20px 60px rgba(255, 133, 161, 0.3);
  border: 4px solid rgba(255, 133, 161, 0.2);
  position: relative;
}
.wheel-dialog::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, #ff85a1, #ffb6c1, #ff85a1);
  border-radius: 32px 32px 0 0;
}
.wheel-dialog-header {
  display: flex;
  justify-content: center;
  align-items: center;
  margin-bottom: 20px;
  position: relative;
}
.header-decor-left, .header-decor-right {
  font-size: 1.8rem;
  animation: twinkle 2s ease-in-out infinite;
}
.header-decor-right {
  animation-delay: 1s;
}
.wheel-dialog-header h2 {
  margin: 0 15px;
  font-size: 1.6rem;
  font-weight: 900;
  background: linear-gradient(135deg, #ff6b8e 0%, #ff85a1 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}
.wheel-close-btn {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  background: #fff0f3;
  border: none;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  font-size: 1.3rem;
  cursor: pointer;
  color: #ff85a1;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  justify-content: center;
}
.wheel-close-btn:hover {
  background: #ff85a1;
  color: white;
  transform: translateY(-50%) rotate(90deg);
}

@keyframes twinkle {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.5; transform: scale(0.8); }
}

/* 信息栏 */
.wheel-info-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 25px;
  padding: 16px 20px;
  background: linear-gradient(135deg, #fff5f7 0%, #fff0f3 100%);
  border-radius: 20px;
  border: 2px solid #ffe6eb;
}
.info-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  flex: 1;
}
.info-icon-wrapper {
  font-size: 1.4rem;
  filter: drop-shadow(0 2px 4px rgba(0,0,0,0.1));
}
.info-text {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}
.info-label {
  font-size: 0.75rem;
  color: #bbaaaa;
  font-weight: 600;
}
.info-value {
  font-size: 0.95rem;
  color: #5c4b4d;
  font-weight: 800;
}
.info-divider {
  width: 2px;
  height: 40px;
  background: linear-gradient(180deg, transparent, #ffe6eb, transparent);
}

/* 转盘主体 */
.wheel-wrapper {
  position: relative;
  width: 300px;
  height: 300px;
  margin: 0 auto 28px;
}
.wheel-border {
  box-sizing: border-box; /* 🌟 修复居中问题的关键 🌟 */
  width: 100%;
  height: 100%;
  border-radius: 50%;
  padding: 12px;
  background: linear-gradient(145deg, #ff85a1, #ff6b8e, #ff85a1);
  box-shadow: 0 0 30px rgba(255, 133, 161, 0.4), inset 0 0 20px rgba(255, 255, 255, 0.3);
}
.wheel {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  position: relative;
  overflow: visible;
  transition: transform 4.5s cubic-bezier(0.17, 0.67, 0.12, 0.99);
}
.prize-label {
  position: absolute;
  left: 50%;
  top: 50%;
  transform-origin: 0 0;
  text-align: center;
  width: 80px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}
.prize-label-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}
.prize-label .prize-icon {
  font-size: 1.5rem;
  filter: drop-shadow(0 2px 3px rgba(0,0,0,0.15));
}
.prize-label .prize-name {
  font-size: 0.7rem;
  font-weight: 800;
  color: #5c4b4d;
  line-height: 1.2;
  text-shadow: 0 1px 2px rgba(255,255,255,0.9);
  white-space: nowrap;
}
.wheel-pointer {
  position: absolute;
  top: -8px;
  left: 50%;
  transform: translateX(-50%);
  width: 0;
  height: 0;
  border-left: 18px solid transparent;
  border-right: 18px solid transparent;
  border-top: 36px solid #ff6b8e;
  z-index: 20;
  filter: drop-shadow(0 4px 8px rgba(255, 107, 142, 0.4));
}
.wheel-pointer::after {
  content: '';
  position: absolute;
  top: -40px;
  left: 50%;
  transform: translateX(-50%);
  width: 16px;
  height: 16px;
  background: #ff6b8e;
  border-radius: 50%;
  box-shadow: 0 0 15px rgba(255, 107, 142, 0.5);
}
.wheel-center {
  box-sizing: border-box; /* 🌟 确保边框不影响按钮整体宽高 🌟 */
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 70px;
  height: 70px;
  background: linear-gradient(145deg, #ffffff 0%, #fff5f7 100%);
  border-radius: 50%;
  display: flex;
  justify-content: center;
  align-items: center;
  box-shadow: 0 6px 20px rgba(255, 133, 161, 0.3), inset 0 -4px 10px rgba(255, 133, 161, 0.1);
  z-index: 15;
  cursor: pointer;
  border: 4px solid #ff85a1;
  transition: all 0.3s;
}
.wheel-center:hover {
  transform: translate(-50%, -50%) scale(1.1);
  box-shadow: 0 8px 25px rgba(255, 133, 161, 0.4);
}
.wheel-center-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}
.center-icon {
  font-size: 1.8rem;
  line-height: 1;
}
.center-text {
  font-size: 0.75rem;
  font-weight: 800;
  color: #ff85a1;
  line-height: 1;
}

/* 转盘按钮 */
.wheel-controls {
  display: flex;
  gap: 12px;
  justify-content: center;
  margin-bottom: 25px;
  flex-wrap: wrap;
}
.btn-spin, .btn-coin-spin {
  padding: 14px 36px;
  border-radius: 30px;
  border: none;
  font-size: 1rem;
  font-weight: 800;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
  overflow: hidden;
}
.btn-spin::before, .btn-coin-spin::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.4), transparent);
  transition: left 0.5s;
}
.btn-spin:hover::before, .btn-coin-spin:hover::before {
  left: 100%;
}
.btn-spin {
  background: linear-gradient(135deg, #ff6b8e 0%, #ff85a1 100%);
  color: white;
  box-shadow: 0 6px 20px rgba(255, 107, 142, 0.35);
}
.btn-spin:hover:not(:disabled) {
  transform: translateY(-3px);
  box-shadow: 0 10px 30px rgba(255, 107, 142, 0.45);
}
.btn-coin-spin {
  background: linear-gradient(135deg, #ffd700 0%, #ffc107 100%);
  color: white;
  box-shadow: 0 6px 20px rgba(255, 215, 0, 0.35);
}
.btn-coin-spin:hover:not(:disabled) {
  transform: translateY(-3px);
  box-shadow: 0 10px 30px rgba(255, 215, 0, 0.45);
}
.btn-spin:disabled, .btn-coin-spin:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  transform: none !important;
  box-shadow: none !important;
}
.no-spins-left {
  text-align: center;
  padding: 15px 30px;
  background: #fff5f7;
  border-radius: 20px;
  color: #ff85a1;
  font-weight: 700;
  font-size: 0.95rem;
}

/* 奖品列表 */
.prize-list {
  background: linear-gradient(135deg, #fffafb 0%, #fff5f7 100%);
  border-radius: 20px;
  padding: 18px;
  border: 2px solid #ffe6eb;
}
.prize-list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}
.prize-list-title {
  font-size: 1rem;
  font-weight: 800;
  color: #5c4b4d;
}
.prize-list-hint {
  font-size: 0.75rem;
  color: #bbaaaa;
}
.prize-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
}
.prize-item {
  cursor: pointer;
  transition: all 0.3s;
}
.prize-item:hover .prize-item-inner {
  transform: scale(1.05);
  box-shadow: 0 4px 15px rgba(255, 133, 161, 0.25);
}
.prize-item-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 12px 8px;
  background: white;
  border-radius: 16px;
  gap: 6px;
  border: 2px solid #ffe6eb;
  transition: all 0.3s;
}
.prize-item-inner .prize-icon {
  font-size: 1.6rem;
  filter: drop-shadow(0 2px 4px rgba(0,0,0,0.1));
}
.prize-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}
.prize-text {
  font-size: 0.8rem;
  color: #5c4b4d;
  font-weight: 700;
  text-align: center;
  line-height: 1.2;
}
.prize-prob {
  font-size: 0.7rem;
  color: #ff85a1;
  font-weight: 600;
}

/* 中奖弹窗 */
.prize-result-dialog {
  background: linear-gradient(145deg, #ffffff 0%, #fffafb 100%);
  border-radius: 32px;
  padding: 40px 35px;
  text-align: center;
  position: relative;
  max-width: 420px;
  width: 100%;
  box-shadow: 0 20px 60px rgba(255, 133, 161, 0.35);
  border: 4px solid rgba(255, 133, 161, 0.25);
  overflow: hidden;
}
.prize-result-dialog::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(255, 133, 161, 0.1) 0%, transparent 60%);
  animation: rotate-bg 20s linear infinite;
}
.result-header {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  position: relative;
  z-index: 1;
}
.result-star {
  font-size: 2rem;
  animation: star-bounce 1s ease-in-out infinite;
}
.result-star:last-child {
  animation-delay: 0.5s;
}
.prize-result-dialog h2 {
  margin: 0;
  font-size: 1.7rem;
  font-weight: 900;
  background: linear-gradient(135deg, #ff6b8e 0%, #ff85a1 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  position: relative;
  z-index: 1;
}
.prize-icon-bounce {
  position: relative;
  z-index: 1;
  margin-bottom: 15px;
}
.prize-icon-large {
  font-size: 5.5rem;
  display: block;
  animation: prize-bounce 1s ease-in-out infinite;
  filter: drop-shadow(0 6px 12px rgba(255, 133, 161, 0.3));
}
.prize-name-large {
  font-size: 1.6rem;
  font-weight: 900;
  color: #5c4b4d;
  margin-bottom: 8px;
  position: relative;
  z-index: 1;
}
.prize-desc {
  color: #bbaaaa;
  margin-bottom: 28px;
  font-size: 0.95rem;
  position: relative;
  z-index: 1;
}
.btn-collect {
  padding: 14px 45px;
  background: linear-gradient(135deg, #ff6b8e 0%, #ff85a1 100%);
  color: white;
  border: none;
  border-radius: 30px;
  font-size: 1.1rem;
  font-weight: 800;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
  z-index: 1;
  box-shadow: 0 6px 20px rgba(255, 107, 142, 0.35);
}
.btn-collect:hover {
  transform: translateY(-3px) scale(1.05);
  box-shadow: 0 10px 30px rgba(255, 107, 142, 0.45);
}
.btn-collect-text {
  position: relative;
  z-index: 1;
}

@keyframes rotate-bg {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
@keyframes star-bounce {
  0%, 100% { transform: translateY(0) scale(1); }
  50% { transform: translateY(-8px) scale(1.2); }
}
@keyframes prize-bounce {
  0%, 100% { transform: translateY(0) rotate(-5deg); }
  50% { transform: translateY(-10px) rotate(5deg); }
}

/* 彩带效果 */
.confetti {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  pointer-events: none;
  overflow: hidden;
  z-index: 10;
}
.confetti-piece {
  position: absolute;
  font-size: 1.6rem;
  animation: confetti-fall 2.5s ease-out forwards;
}
@keyframes confetti-fall {
  0% {
    opacity: 1;
    transform: translate(-50%, -50%) scale(0) rotate(0deg);
  }
  15% {
    opacity: 1;
    transform: translate(-50%, -50%) scale(1) rotate(180deg);
  }
  100% {
    opacity: 0;
    transform: translate(-50%, -50%) translateY(150px) rotate(1080deg);
  }
}

.image-preview-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.7); display: flex; justify-content: center; align-items: center; z-index: 9999; }
.image-preview-box { position: relative; max-width: 90vw; max-height: 90vh; }
.image-preview-box img { max-width: 90vw; max-height: 85vh; border-radius: 12px; object-fit: contain; }
.image-preview-close { position: absolute; top: -12px; right: -12px; width: 32px; height: 32px; border-radius: 50%; background: rgba(0,0,0,0.6); color: white; border: none; cursor: pointer; font-size: 1rem; display: flex; align-items: center; justify-content: center; }
.image-preview-close:hover { background: rgba(0,0,0,0.8); }
.fade-enter-active, .fade-leave-active { transition: opacity 0.25s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>

<style scoped>
/* ====== HomeView 深色主题适配 ====== */
:root[data-theme="dark"] .home-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .hero-banner-compact { background: linear-gradient(135deg, #2a1a3e 0%, #3a2545 100%); }
:root[data-theme="dark"] .banner-badge { background: rgba(255,133,161,0.2); color: var(--cute-primary-light); }
:root[data-theme="dark"] .banner-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .banner-desc { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-home { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .stat-num { color: var(--cute-text-main); }
:root[data-theme="dark"] .stat-label { color: var(--cute-text-sub); }
:root[data-theme="dark"] .func-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .func-info h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .func-info p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .module-card, :root[data-theme="dark"] .side-widget { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .view-more { color: var(--cute-primary); opacity: 0.8; }
:root[data-theme="dark"] .post-card { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .post-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .post-time { color: var(--cute-text-sub); opacity: 0.7; }
:root[data-theme="dark"] .post-more-btn { color: var(--cute-border); }
:root[data-theme="dark"] .post-content { color: var(--cute-text-sub); }
:root[data-theme="dark"] .post-edit-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .post-images img { border-color: var(--cute-border); }
:root[data-theme="dark"] .post-footer { color: var(--cute-text-sub); }
:root[data-theme="dark"] .comp-group-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .live-card { background: rgba(255,77,79,0.12) !important; border-color: rgba(255,77,79,0.25) !important; }
:root[data-theme="dark"] .upcoming-card { background: rgba(24,144,255,0.08) !important; border-color: rgba(24,144,255,0.2) !important; }
:root[data-theme="dark"] .comp-info h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .comp-info p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .upcoming-btn { background: var(--cute-bg-card); }
:root[data-theme="dark"] .rank-item { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .rank-pill { background: var(--cute-input-bg); color: var(--cute-text-sub); }
:root[data-theme="dark"] .rank-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .score-tabs { background: var(--cute-input-bg); }
:root[data-theme="dark"] .tab-item { color: var(--cute-text-sub); }
:root[data-theme="dark"] .tab-item.active { background: var(--cute-hover-bg); box-shadow: none; }
:root[data-theme="dark"] .hot-game-item:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .game-icon { background: var(--cute-input-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .game-meta { color: var(--cute-text-sub); }
:root[data-theme="dark"] .empty-data { color: var(--cute-text-sub); }
:root[data-theme="dark"] .home-blog-card { background: var(--cute-hover-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .home-blog-card:hover { background: var(--cute-tag-bg); border-color: var(--cute-primary); }
:root[data-theme="dark"] .home-blog-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .home-blog-summary { color: var(--cute-text-sub); }
:root[data-theme="dark"] .home-blog-meta { color: var(--cute-text-sub); }
:root[data-theme="dark"] .home-blog-author .author-name { color: var(--cute-text-sub); }
:root[data-theme="dark"] .mini-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .home-post-item { background: var(--cute-hover-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .home-post-item:hover { background: var(--cute-tag-bg); border-color: var(--cute-primary); }
:root[data-theme="dark"] .home-post-author .author-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .home-post-time { color: var(--cute-text-sub); }
:root[data-theme="dark"] .home-post-content { color: var(--cute-text-main); }
:root[data-theme="dark"] .home-post-stats { color: var(--cute-text-sub); }
:root[data-theme="dark"] .comments-section { border-top-color: var(--cute-border); }
:root[data-theme="dark"] .comment-input-area input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-item { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .comment-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .comment-user { color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-content { color: var(--cute-text-sub); }
:root[data-theme="dark"] .comment-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .no-comments { color: var(--cute-text-sub); }
:root[data-theme="dark"] .no-spins-left { background: rgba(255,133,161,0.1); color: var(--cute-primary); }
:root[data-theme="dark"] .prize-list { background: linear-gradient(135deg, var(--cute-bg-card) 0%, var(--cute-hover-bg) 100%); border-color: var(--cute-border); }
:root[data-theme="dark"] .prize-name-large { color: var(--cute-text-main); }
:root[data-theme="dark"] .prize-desc { color: var(--cute-text-sub); }
:root[data-theme="dark"] .wheel-container { background: linear-gradient(180deg, transparent, var(--cute-border), transparent) !important; }
:root[data-theme="dark"] .wheel-card { background: linear-gradient(145deg, var(--cute-bg-card) 0%, var(--cute-hover-bg) 100%); border-color: rgba(255,133,161,0.15); }
:root[data-theme="dark"] .wheel-card-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .count-label { color: var(--cute-text-sub); }
:root[data-theme="dark"] .wheel-dialog-overlay, :root[data-theme="dark"] .prize-result-overlay { background: linear-gradient(135deg, rgba(20,20,30,0.9) 0%, rgba(30,20,35,0.9) 100%); }
:root[data-theme="dark"] .wheel-dialog { background: linear-gradient(145deg, var(--cute-bg-card) 0%, #1e1a24 100%); }
:root[data-theme="dark"] .prize-result-dialog { background: linear-gradient(145deg, var(--cute-bg-card) 0%, #1e1a24 100%); }
:root[data-theme="dark"] .game-select-mini { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .post-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .rank-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .game-info h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .rank-1 { background: rgba(255,179,0,0.15) !important; color: #ffc107; }
:root[data-theme="dark"] .rank-2 { background: rgba(255,115,115,0.12) !important; color: #ef9a9a; }
:root[data-theme="dark"] .rank-3 { background: rgba(77,182,172,0.12) !important; color: #80cbc4; }
:root[data-theme="dark"] .func-card:hover { box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .tab-item:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .game-select-mini:hover { background: var(--cute-primary); color: #fff; }
:root[data-theme="dark"] .rank-item:hover { background: var(--cute-hover-bg); }

/* ===== 转盘深色模式全面覆盖 ===== */
:root[data-theme="dark"] .wheel-card { background: linear-gradient(145deg, var(--cute-bg-card) 0%, #2a2028 100%); border-color: rgba(255,133,161,0.15); box-shadow: 0 10px 30px rgba(255,133,161,0.15); }
:root[data-theme="dark"] .wheel-card::before { display: none; }
:root[data-theme="dark"] .wheel-card:hover { border-color: rgba(255,133,161,0.4); box-shadow: 0 15px 40px rgba(255,133,161,0.25); }
:root[data-theme="dark"] .wheel-card-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .count-label { color: var(--cute-text-sub); }
:root[data-theme="dark"] .wheel-dialog-overlay, :root[data-theme="dark"] .prize-result-overlay { background: linear-gradient(135deg, rgba(20,20,30,0.92) 0%, rgba(30,20,35,0.92) 100%); }
:root[data-theme="dark"] .wheel-dialog { background: linear-gradient(145deg, var(--cute-bg-card) 0%, #1e1a24 100%); border-color: rgba(255,133,161,0.15); }
:root[data-theme="dark"] .prize-result-dialog { background: linear-gradient(145deg, var(--cute-bg-card) 0%, #1e1a24 100%); }
:root[data-theme="dark"] .wheel-info-bar { background: linear-gradient(135deg, var(--cute-hover-bg) 0%, var(--cute-input-bg) 100%); border-color: var(--cute-border); }
:root[data-theme="dark"] .info-label { color: var(--cute-text-sub); opacity: 0.7; }
:root[data-theme="dark"] .info-value { color: var(--cute-text-main); }
:root[data-theme="dark"] .info-divider { background: linear-gradient(180deg, transparent, var(--cute-border), transparent); }
:root[data-theme="dark"] .prize-label .prize-name { color: var(--cute-text-main); text-shadow: none; }
:root[data-theme="dark"] .wheel-center { background: linear-gradient(145deg, var(--cute-bg-card) 0%, var(--cute-hover-bg) 100%); border-color: rgba(255,133,161,0.3); box-shadow: 0 6px 20px rgba(255,133,161,0.2), inset 0 -4px 10px rgba(255,133,161,0.05); }
:root[data-theme="dark"] .wheel-center:hover { box-shadow: 0 8px 25px rgba(255,133,161,0.3); }
:root[data-theme="dark"] .center-text { color: var(--cute-primary); }
:root[data-theme="dark"] .wheel-close-btn { background: var(--cute-input-bg); color: var(--cute-primary); border: 1px solid var(--cute-border); }
:root[data-theme="dark"] .wheel-close-btn:hover { background: var(--cute-primary); color: #fff; }
:root[data-theme="dark"] .no-spins-left { background: rgba(255,133,161,0.1); color: var(--cute-primary); }
:root[data-theme="dark"] .prize-list { background: linear-gradient(135deg, var(--cute-bg-card) 0%, var(--cute-hover-bg) 100%); border-color: var(--cute-border); }
:root[data-theme="dark"] .prize-list-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .prize-list-hint { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .prize-item-inner { background: var(--cute-input-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .prize-item-inner .prize-icon { filter: drop-shadow(0 2px 4px rgba(0,0,0,0.3)); }
:root[data-theme="dark"] .prize-text { color: var(--cute-text-sub); font-weight: 600; }
:root[data-theme="dark"] .prize-prob { color: var(--cute-text-sub); opacity: 0.5; }
:root[data-theme="dark"] .prize-name-large { color: var(--cute-text-main); }
:root[data-theme="dark"] .prize-desc { color: var(--cute-text-sub); }
:root[data-theme="dark"] .wheel-container { background: linear-gradient(180deg, transparent, var(--cute-border), transparent) !important; }
:root[data-theme="dark"] .wheel-border { background: linear-gradient(145deg, #5a3a48, #4a2a38, #5a3a48); box-shadow: 0 0 30px rgba(255,133,161,0.25), inset 0 0 15px rgba(0,0,0,0.3); }
:root[data-theme="dark"] .wheel-pointer { border-top-color: #ff85a1; filter: drop-shadow(0 4px 8px rgba(255,133,161,0.5)); }
:root[data-theme="dark"] .wheel-pointer::after { background: #ff85a1; box-shadow: 0 0 8px rgba(255,133,161,0.6); }
:root[data-theme="dark"] .prize-label .prize-icon { filter: drop-shadow(0 2px 4px rgba(0,0,0,0.4)); }
:root[data-theme="dark"] .btn-spin, :root[data-theme="dark"] .btn-coin-spin { background: linear-gradient(135deg, var(--cute-primary), #ff6b8e); border: none; color: #fff; }
:root[data-theme="dark"] .btn-spin::before, :root[data-theme="dark"] .btn-coin-spin::before { background: linear-gradient(135deg, transparent, rgba(255,255,255,0.1)); }
:root[data-theme="dark"] .btn-spin:hover:not(:disabled), :root[data-theme="dark"] .btn-coin-spin:hover:not(:disabled) { background: linear-gradient(135deg, #ff6b8e, var(--cute-primary)); transform: translateY(-2px); box-shadow: 0 8px 20px rgba(255,107,142,0.4); }
:root[data-theme="dark"] .btn-spin:disabled, :root[data-theme="dark"] .btn-coin-spin:disabled { background: var(--cute-input-bg); color: var(--cute-text-sub); opacity: 0.5; cursor: not-allowed; }
</style>