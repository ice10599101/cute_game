<template>
  <div class="game-center-container">
    <section class="game-header-card">
      <div class="header-text">
        <h1>游戏大厅 🎮</h1>
        <p>挑选你喜欢的游戏，打破最高纪录，赢取丰厚金币奖励吧！</p>
      </div>
      <div class="search-box">
        <input type="text" v-model="searchQuery" placeholder="搜索游戏名称..." />
        <button class="search-btn">🔍</button>
      </div>
    </section>

    <section class="category-filter">
      <div 
        v-for="cat in categories" 
        :key="cat" 
        class="cat-item" 
        :class="{ active: currentCategory === cat }"
        @click="currentCategory = cat"
      >
        {{ cat }}
      </div>
    </section>

    <div class="main-layout">
      <div class="game-section">
        <section class="game-grid">
          <div class="game-card" v-for="game in filteredGames" :key="game.id" @click="goToDetail(game.id)">
            <div class="game-icon-box">
              <span class="g-icon">{{ game.icon }}</span>
            </div>
            <div class="game-info">
              <h3 class="g-name">{{ game.name }}</h3>
              <p class="g-cat">{{ game.category }}</p>
              <div class="g-meta">
                <span class="rating">⭐ {{ game.rating }}</span>
                <span class="plays">👥 {{ game.playCount }} 次游玩</span>
              </div>
            </div>
            <div class="hover-play-mask">
              <button class="play-btn">立即开始 ▶</button>
            </div>
          </div>
          
          <div v-if="filteredGames.length === 0" class="empty-state">
            <span class="empty-icon">🍃</span>
            <p>没有找到相关游戏哦~</p>
          </div>
        </section>
      </div>

      <div class="hot-section">
        <div class="hot-card">
          <div class="hot-header">
            <h2>🔥 热度榜</h2>
            <div class="hot-tabs">
              <span class="hot-tab" :class="{ active: hotTab === 'total' }" @click="switchHotTab('total')">总榜</span>
              <span class="hot-tab" :class="{ active: hotTab === 'today' }" @click="switchHotTab('today')">今日</span>
              <span class="hot-tab" :class="{ active: hotTab === 'week' }" @click="switchHotTab('week')">本周</span>
            </div>
          </div>
          <div class="hot-list" v-if="hotList.length > 0">
            <div class="hot-item" v-for="game in hotList" :key="game.gameId" @click="goToDetail(game.gameId)">
              <div class="hot-rank" :class="'rank-' + game.rank">{{ game.rank }}</div>
              <div class="hot-icon">{{ game.gameIcon || '🎮' }}</div>
              <div class="hot-info">
                <div class="hot-name">{{ game.gameName }}</div>
                <div class="hot-stats">📊 {{ formatNumber(game.totalPlays) }} 次 · 👥 {{ formatNumber(game.totalPlayers) }} 人</div>
              </div>
            </div>
          </div>
          <div v-else class="hot-empty">
            <span>🎮</span>
            <p>暂无热度数据</p>
          </div>
        </div>

        <div class="overview-card">
          <div class="ov-item">
            <span class="ov-icon">🎮</span>
            <div>
              <div class="ov-value">{{ overview.totalGames || 0 }}</div>
              <div class="ov-label">游戏总数</div>
            </div>
          </div>
          <div class="ov-item">
            <span class="ov-icon">📊</span>
            <div>
              <div class="ov-value">{{ formatNumber(overview.totalPlays) }}</div>
              <div class="ov-label">总游玩次数</div>
            </div>
          </div>
          <div class="ov-item">
            <span class="ov-icon">👥</span>
            <div>
              <div class="ov-value">{{ formatNumber(overview.totalPlayers) }}</div>
              <div class="ov-label">总玩家数</div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '../utils/request'

const router = useRouter()
const gamesList = ref([])
const searchQuery = ref('')
const currentCategory = ref('全部')
const hotTab = ref('total')
const hotList = ref([])
const overview = ref({})

const categories = ['全部', '益智休闲', '经典复刻', '数字逻辑', '休闲竞技']

const formatNumber = (num) => {
  if (!num) return '0'
  if (num >= 10000) return (num / 10000).toFixed(1) + 'w'
  if (num >= 1000) return (num / 1000).toFixed(1) + 'k'
  return num.toString()
}

const loadGames = async () => {
  try {
    const res = await request.get('/api/game/list')
    gamesList.value = res || []
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadHotList = async () => {
  try {
    const res = await request.get('/api/game-statistics/hot-list', {
      params: { type: hotTab.value }
    })
    hotList.value = res || []
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadOverview = async () => {
  try {
    const res = await request.get('/api/game-statistics/overview')
    overview.value = res || {}
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const switchHotTab = (tab) => {
  hotTab.value = tab
  loadHotList()
}

const filteredGames = computed(() => {
  return gamesList.value.filter(game => {
    const matchCategory = currentCategory.value === '全部' || game.category === currentCategory.value
    const matchSearch = game.name.includes(searchQuery.value)
    return matchCategory && matchSearch
  })
})

const goToDetail = (id) => {
  router.push(`/game/detail/${id}`)
}

onMounted(() => {
  loadGames()
  loadHotList()
  loadOverview()
})
</script>

<style scoped>
.game-center-container { max-width: 1200px; margin: 0 auto; padding: 20px; display: flex; flex-direction: column; gap: 30px; }

.game-header-card { background: linear-gradient(135deg, #a8edea 0%, #fed6e3 100%); border-radius: 24px; padding: 40px 50px; display: flex; justify-content: space-between; align-items: center; box-shadow: 0 10px 30px rgba(168, 237, 234, 0.4); }
.header-text h1 { font-size: 2.5rem; color: #334e68; margin: 0 0 10px 0; }
.header-text p { color: #5a7a96; font-size: 1.1rem; margin: 0; }
.search-box { display: flex; align-items: center; background: white; border-radius: 30px; padding: 5px 5px 5px 20px; box-shadow: 0 4px 15px rgba(0,0,0,0.05); }
.search-box input { border: none; outline: none; width: 250px; font-size: 1rem; color: #5c4b4d; }
.search-btn { background: #ff85a1; border: none; width: 40px; height: 40px; border-radius: 50%; color: white; cursor: pointer; display: flex; justify-content: center; align-items: center; }

.category-filter { display: flex; gap: 15px; flex-wrap: wrap; }
.cat-item { padding: 8px 20px; background: white; border-radius: 20px; color: #7d6a6c; font-weight: bold; cursor: pointer; transition: 0.3s; box-shadow: 0 2px 8px rgba(0,0,0,0.02); }
.cat-item:hover { transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0,0,0,0.05); }
.cat-item.active { background: #ff85a1; color: white; }

.main-layout { display: grid; grid-template-columns: 1fr 340px; gap: 30px; }

.game-section { display: flex; flex-direction: column; }
.game-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 20px; }
.game-card { background: white; border-radius: 20px; padding: 30px 20px; text-align: center; position: relative; overflow: hidden; cursor: pointer; transition: 0.3s; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.game-card:hover { transform: translateY(-8px); box-shadow: 0 12px 30px rgba(0,0,0,0.06); }
.game-icon-box { font-size: 4.5rem; margin-bottom: 15px; transition: 0.3s; }
.game-card:hover .game-icon-box { transform: scale(1.1); }
.g-name { font-size: 1.25rem; color: #5c4b4d; margin: 0 0 8px 0; font-weight: bold; }
.g-cat { font-size: 0.85rem; color: #bbaaaa; margin-bottom: 20px; }
.g-meta { display: flex; justify-content: space-between; border-top: 1px dashed #f0f0f0; padding-top: 15px; font-size: 0.9rem; color: #8c7b7d; }
.rating { color: #f5a623; font-weight: bold; }
.hover-play-mask { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: rgba(255,255,255,0.9); display: flex; justify-content: center; align-items: center; opacity: 0; transition: 0.3s; backdrop-filter: blur(2px); }
.game-card:hover .hover-play-mask { opacity: 1; }
.play-btn { background: #ff85a1; color: white; border: none; padding: 12px 25px; border-radius: 25px; font-weight: bold; font-size: 1.05rem; cursor: pointer; box-shadow: 0 4px 15px rgba(255,133,161,0.4); }
.empty-state { grid-column: 1 / -1; text-align: center; padding: 60px 0; color: #bbaaaa; }
.empty-icon { font-size: 4rem; display: block; margin-bottom: 15px; }

.hot-section { display: flex; flex-direction: column; gap: 20px; }
.hot-card { background: white; border-radius: 20px; padding: 24px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.hot-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; padding-bottom: 12px; border-bottom: 2px solid #fff5f7; }
.hot-header h2 { font-size: 1.1rem; color: #5c4b4d; margin: 0; }
.hot-tabs { display: flex; gap: 6px; }
.hot-tab { padding: 4px 12px; border-radius: 12px; font-size: 0.8rem; cursor: pointer; color: #bbaaaa; transition: 0.3s; }
.hot-tab:hover { color: #ff85a1; }
.hot-tab.active { background: #ff85a1; color: white; }
.hot-list { display: flex; flex-direction: column; gap: 12px; }
.hot-item { display: flex; align-items: center; gap: 12px; padding: 10px; border-radius: 12px; cursor: pointer; transition: 0.2s; }
.hot-item:hover { background: #fff5f7; }
.hot-rank { width: 32px; height: 32px; border-radius: 50%; background: #f0f0f0; display: flex; align-items: center; justify-content: center; font-weight: bold; font-size: 0.9rem; color: #999; flex-shrink: 0; }
.hot-rank.rank-1 { background: linear-gradient(135deg, #ffd700, #ffed4e); color: white; }
.hot-rank.rank-2 { background: linear-gradient(135deg, #c0c0c0, #e0e0e0); color: white; }
.hot-rank.rank-3 { background: linear-gradient(135deg, #cd7f32, #daa06d); color: white; }
.hot-icon { font-size: 1.8rem; flex-shrink: 0; }
.hot-info { flex: 1; min-width: 0; }
.hot-name { font-size: 0.95rem; font-weight: bold; color: #5c4b4d; margin-bottom: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hot-stats { font-size: 0.8rem; color: #bbaaaa; }
.hot-empty { text-align: center; padding: 30px 0; color: #bbaaaa; }
.hot-empty span { font-size: 2rem; display: block; margin-bottom: 8px; }
.hot-empty p { margin: 0; font-size: 0.9rem; }

.overview-card { background: white; border-radius: 20px; padding: 20px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); display: flex; flex-direction: column; gap: 15px; }
.ov-item { display: flex; align-items: center; gap: 12px; }
.ov-icon { font-size: 1.8rem; }
.ov-value { font-size: 1.2rem; font-weight: 900; color: #5c4b4d; }
.ov-label { font-size: 0.8rem; color: #bbaaaa; }

@media (max-width: 900px) {
  .main-layout { grid-template-columns: 1fr; }
  .game-header-card { flex-direction: column; gap: 20px; text-align: center; }
  .search-box input { width: 200px; }
}

</style>

<style>
:root[data-theme="dark"] .search-box { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .search-box input { color: var(--cute-text-main); }
:root[data-theme="dark"] .cat-item { background: var(--cute-bg-card); color: var(--cute-text-sub); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .cat-item:hover { background: var(--cute-hover-bg); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .cat-item.active { background: rgba(255,133,161,0.8) !important; color: #fff; }
:root[data-theme="dark"] .game-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); border-color: var(--cute-border); }
:root[data-theme="dark"] .game-card:hover { background: var(--cute-hover-bg); box-shadow: 0 12px 30px rgba(0,0,0,0.3); }
:root[data-theme="dark"] .hover-play-mask { background: rgba(20,20,30,0.92); }
:root[data-theme="dark"] .play-btn { background: #ff85a1; box-shadow: 0 4px 15px rgba(255,133,161,0.3); }
:root[data-theme="dark"] .g-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .g-cat { color: var(--cute-text-sub); opacity: 0.7; }
:root[data-theme="dark"] .g-meta { color: var(--cute-text-sub); border-top-color: var(--cute-border); }
:root[data-theme="dark"] .empty-state { color: var(--cute-text-sub); }
:root[data-theme="dark"] .hot-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .hot-header { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .hot-header h2 { color: var(--cute-text-main); }
:root[data-theme="dark"] .hot-tab { color: var(--cute-text-sub); }
:root[data-theme="dark"] .hot-tab.active { background: var(--cute-primary); color: white; }
:root[data-theme="dark"] .hot-item:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .hot-rank { background: var(--cute-tag-bg); color: var(--cute-text-sub); }
:root[data-theme="dark"] .hot-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .hot-stats { color: var(--cute-text-sub); }
:root[data-theme="dark"] .hot-empty { color: var(--cute-text-sub); }
:root[data-theme="dark"] .overview-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .ov-value { color: var(--cute-text-main); }
:root[data-theme="dark"] .ov-label { color: var(--cute-text-sub); }
</style>
