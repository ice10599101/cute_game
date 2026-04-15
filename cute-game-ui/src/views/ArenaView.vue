<template>
  <div class="arena-container">
    <div class="arena-header">
      <div class="header-text">
        <h1>竞技大厅 ⚔️</h1>
        <p>在这里报名参与限时挑战，或者在全服排行榜上留下你的传说！</p>
      </div>
      <div class="header-decor">🏆</div>
    </div>

    <div class="arena-layout">
      <aside class="arena-sidebar">
        <div class="nav-menu">
          <div class="nav-item" :class="{ active: currentTab === 'competitions' }" @click="currentTab = 'competitions'">
            <span class="icon">🚩</span> 赛事中心
          </div>
          <div class="nav-item" :class="{ active: currentTab === 'leaderboards' }" @click="currentTab = 'leaderboards'">
            <span class="icon">📈</span> 游戏高分榜
          </div>
        </div>

        <div class="my-asset-card" v-if="userStore.isLoggedIn">
          <img v-if="userStore.userInfo.avatar" :src="getFullUrl(userStore.userInfo.avatar)" class="avatar-img" @error="handleAvatarError" />
          <div v-else class="avatar-circle">🐱</div>
          <h4>{{ userStore.userInfo.nickname || userStore.userInfo.username }}</h4>
          <div class="asset-info">
            <span>可用金币:</span>
            <strong class="highlight">💰 {{ userStore.userInfo.coins || 0 }}</strong>
          </div>
        </div>
      </aside>

      <main class="arena-content">
        
        <div v-if="currentTab === 'competitions'" class="tab-pane">
          <h2 class="pane-title">限时挑战赛</h2>
          
          <div class="comp-layout">
            <div class="comp-list-col">
              <div class="comp-card" 
                   v-for="comp in competitions" 
                   :key="comp.id" 
                   :class="{ active: selectedComp?.id === comp.id }"
                   @click="selectCompetition(comp)">
                <div class="comp-status" :class="getStatusClass(comp.status)">
                  {{ getStatusText(comp.status) }}
                </div>
                <h3 class="comp-name">{{ comp.name || comp.title || '萌友挑战赛' }}</h3>
                <div class="comp-meta">
                  <span>💰 奖池: {{ comp.prizePool || 500 }}</span>
                  <span>👥 报名: {{ comp.participantCount || 0 }}</span>
                </div>
              </div>
              <div v-if="competitions.length === 0" class="empty-state">暂无赛事安排</div>
            </div>

            <div class="comp-detail-col" v-if="selectedComp">
              <div class="detail-card">
                <div class="detail-header">
                  <h2>{{ selectedComp.name || selectedComp.title || '萌友挑战赛' }}</h2>
                  <p class="desc">{{ selectedComp.description || '参与比赛，打破记录，赢取丰厚金币奖励！' }}</p>
                </div>
                
                <div class="action-box">
                  <div class="fee-info">报名费: <strong>10 金币</strong></div>
                  <div class="action-buttons">
                    <button class="btn-register" 
                            :disabled="selectedComp.status === 2 || isRegistering" 
                            @click="registerCompetition(selectedComp.id)">
                      {{ selectedComp.status === 2 ? '比赛已结束' : (isRegistering ? '报名中...' : '立即报名参赛') }}
                    </button>
                    <button class="btn-submit-score"
                            v-if="selectedComp.status === 1"
                            @click="submitCompetitionScore(selectedComp.id)">
                      🏆 提交成绩
                    </button>
                  </div>
                </div>

                <div class="comp-leaderboard">
                  <div class="lb-header">
                    <h3>🏆 赛事风云榜</h3>
                    <button class="btn-refresh" @click="loadCompLeaderboard(selectedComp.id)">↻</button>
                  </div>
                  <div class="rank-list">
                    <div class="rank-item" v-for="(user, index) in compLeaderboard" :key="index">
                      <div class="r-idx" :class="'top-' + (index + 1)">{{ index + 1 }}</div>
                      <div class="r-name clickable-name" @click="goUserProfile(user.userId)">{{ user.nickname || user.username }}</div>
                      <div class="r-score">{{ user.score }} 分</div>
                    </div>
                    <div v-if="compLeaderboard.length === 0" class="empty-list">虚位以待，快来报名打榜吧！</div>
                  </div>
                </div>
              </div>
            </div>
            <div v-else class="comp-detail-col empty-detail">
              <p>👈 请在左侧选择一场比赛查看详情</p>
            </div>
          </div>
        </div>

        <div v-if="currentTab === 'leaderboards'" class="tab-pane">
          <div class="pane-header-row">
            <h2 class="pane-title">全服大神榜</h2>
            <div class="game-selector">
              <label>选择游戏：</label>
              <select v-model="selectedGameId" @change="refreshGlobalLeaderboard">
                <option v-for="game in gameList" :key="game.id" :value="game.id">
                  {{ game.name }}
                </option>
              </select>
            </div>
          </div>

          <div class="lb-tabs">
            <button :class="{ active: globalRankType === 'all' }" @click="switchGlobalRankType('all')">总分榜</button>
            <button :class="{ active: globalRankType === 'month' }" @click="switchGlobalRankType('month')">月榜</button>
            <button :class="{ active: globalRankType === 'week' }" @click="switchGlobalRankType('week')">周榜</button>
          </div>

          <div class="global-rank-container">
            <div class="my-rank-banner" v-if="userStore.isLoggedIn">
              <div class="my-info">
                <span class="avatar-mini">🐱</span>
                <span class="name">我的战绩</span>
              </div>
              <div class="my-stats">
                <span>最高分: <strong>{{ myRankData.score || 0 }}</strong></span>
                <span>全服排名: <strong>{{ myRankData.rank ? `第 ${myRankData.rank} 名` : '未上榜' }}</strong></span>
              </div>
            </div>

            <div class="rank-list-large">
              <div class="rank-row" v-for="(user, index) in globalLeaderboard" :key="index">
                <div class="r-medal" v-if="index < 3">{{ ['🥇', '🥈', '🥉'][index] }}</div>
                <div class="r-num" v-else>{{ index + 1 }}</div>
                <img v-if="user.avatar" :src="getFullUrl(user.avatar)" class="r-avatar-mid-img" />
                <div v-else class="r-avatar-mid">🐱</div>
                <div class="r-name-large clickable-name" @click="goUserProfile(user.userId)">{{ user.nickname || user.username }}</div>
                <div class="r-score-large">{{ user.score }} 分</div>
              </div>
              <div v-if="globalLeaderboard.length === 0" class="empty-state">暂无排名记录</div>
            </div>
          </div>
        </div>

      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUserStore } from '../stores/user'
import request from '../utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { getFullUrl } from '../utils/url'

const userStore = useUserStore()
const router = useRouter()

const goUserProfile = (userId) => {
  if (!userId) return
  router.push(`/user/profile/${userId}`)
}

// 处理头像加载错误
const handleAvatarError = (event) => {
event.target.style.display = 'none'
}

const currentTab = ref('competitions')

// ======== 比赛状态 ========
const competitions = ref([])
const selectedComp = ref(null)
const compLeaderboard = ref([])
const isRegistering = ref(false)

// ======== 排行榜状态 ========
const gameList = ref([]) // 游戏列表
const selectedGameId = ref(null) // 默认选中第一个游戏
const globalRankType = ref('all')
const globalLeaderboard = ref([])
const myRankData = ref({})

// ======== 工具函数 ========
const getStatusText = (status) => {
  if (status === 0) return '即将开始'
  if (status === 1) return '进行中'
  if (status === 2) return '已结束'
  return '进行中'
}
const getStatusClass = (status) => {
  if (status === 0) return 'status-upcoming'
  if (status === 1) return 'status-live'
  if (status === 2) return 'status-ended'
  return 'status-live'
}

// ======== API 请求 (比赛模块) ========
const loadCompetitions = async () => {
  try {
const res = await request.get('/api/competition/list')
competitions.value = res || []
    if (competitions.value.length > 0) {
selectCompetition(competitions.value[0]) // 默认选中第一个
    } else {
}
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const selectCompetition = (comp) => {
selectedComp.value = comp
  loadCompLeaderboard(comp.id)
}

// 加载游戏列表
const loadGameList = async () => {
  try {
    const res = await request.get('/api/game/list')
    gameList.value = res || []
    // 默认选中第一个游戏
    if (gameList.value.length > 0) {
      selectedGameId.value = gameList.value[0].id
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadCompLeaderboard = async (compId) => {
  try {
    const res = await request.get(`/api/competition/leaderboard?competitionId=${compId}`)
    compLeaderboard.value = res || []
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const registerCompetition = async (compId) => {
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录才能报名参赛哦！')
  
  try {
    await ElMessageBox.confirm('报名需要支付 10 金币，确定报名吗？', '报名确认', { type: 'info' })
    isRegistering.value = true
    await request.post('/api/competition/register', null, { params: { competitionId: compId } })
    ElMessage.success('🎉 报名成功！快去游戏大厅打榜吧！')
    userStore.fetchUserInfo()
  } catch (err) {
  } finally {
    isRegistering.value = false
  }
}

const submitCompetitionScore = async (compId) => {
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录才能提交成绩！')
  try {
    const { value: score } = await ElMessageBox.prompt('请输入你的比赛成绩（分数）', '提交比赛成绩', {
      confirmButtonText: '提交',
      cancelButtonText: '取消',
      inputPattern: /^\d+(\.\d+)?$/,
      inputErrorMessage: '请输入有效的分数'
    })
    await request.post('/api/competition/upload-score', null, {
      params: { competitionId: compId, score: parseFloat(score) }
    })
    ElMessage.success('🎉 成绩提交成功！')
    loadCompLeaderboard(compId)
  } catch (err) {
    if (err !== 'cancel' && err?.message !== 'cancel') {
      ElMessage.error(typeof err === 'string' ? err : (err.message || '提交成绩失败'))
    }
  }
}

// ======== API 请求 (排行榜模块) ========
const refreshGlobalLeaderboard = async () => {
  try {
// 拉取大榜单
    const res = await request.get('/api/game-score/leaderboard', {
      params: { gameId: selectedGameId.value, type: globalRankType.value }
    })
globalLeaderboard.value = res || []

    // 拉取我的专属排名
    if (userStore.isLoggedIn) {
      const myRes = await request.get('/api/game-score/my-rank', {
        params: { gameId: selectedGameId.value, type: globalRankType.value }
      })
      myRankData.value = myRes || {}
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const switchGlobalRankType = (type) => {
  globalRankType.value = type
  refreshGlobalLeaderboard()
}

onMounted(async () => {
  // 加载用户信息
  if (userStore.isLoggedIn) {
    await userStore.fetchUserInfo()
  }
  // 加载游戏列表
  await loadGameList()
  loadCompetitions()
  refreshGlobalLeaderboard()
})
</script>

<style scoped>
.arena-container { max-width: 1100px; margin: 0 auto; padding: 20px; color: #5c4b4d; }

/* 头部 */
.arena-header { background: linear-gradient(135deg, #a8edea 0%, #fed6e3 100%); border-radius: 20px; padding: 35px 45px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px; box-shadow: 0 10px 30px rgba(168, 237, 234, 0.4); }
.header-text h1 { margin: 0 0 10px 0; font-size: 2.2rem; color: #334e68; }
.header-text p { margin: 0; color: #5a7a96; font-size: 1.05rem; }
.header-decor { font-size: 4.5rem; opacity: 0.9; }

/* 布局 */
.arena-layout { display: grid; grid-template-columns: 240px 1fr; gap: 30px; }

/* 左侧导航 */
.arena-sidebar { display: flex; flex-direction: column; gap: 20px; }
.nav-menu { background: white; border-radius: 20px; padding: 15px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.nav-item { padding: 15px 20px; border-radius: 12px; cursor: pointer; transition: 0.3s; font-weight: bold; color: #7d6a6c; display: flex; align-items: center; gap: 10px; margin-bottom: 5px; }
.nav-item:hover { background: #fdfdfd; color: #ff85a1; }
.nav-item.active { background: #fff0f3; color: #ff85a1; }

.my-asset-card { background: white; border-radius: 20px; padding: 25px 20px; text-align: center; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.avatar-circle { width: 60px; height: 60px; background: #f5f7fa; border-radius: 50%; margin: 0 auto 10px; display: flex; align-items: center; justify-content: center; font-size: 1.8rem; }
.avatar-img { width: 60px; height: 60px; border-radius: 50%; margin: 0 auto 10px; object-fit: cover; border: 3px solid #f0f0f0; }
.my-asset-card h4 { margin: 0 0 15px 0; color: #5c4b4d; }
.asset-info { background: #fdfdfd; border: 1px solid #f0f0f0; border-radius: 12px; padding: 10px; font-size: 0.9rem; }
.highlight { color: #f5a623; display: block; font-size: 1.2rem; margin-top: 5px; }

/* 右侧主内容卡片 */
.arena-content { background: white; border-radius: 20px; padding: 30px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); min-height: 500px; }
.pane-title { margin: 0 0 25px 0; font-size: 1.5rem; color: #5c4b4d; border-bottom: 2px solid #fdfdfd; padding-bottom: 15px; }
.pane-header-row { display: flex; justify-content: space-between; align-items: center; border-bottom: 2px solid #fdfdfd; padding-bottom: 15px; margin-bottom: 25px;}
.pane-header-row .pane-title { border: none; padding: 0; margin: 0; }

/* ======== 比赛页面样式 ======== */
.comp-layout { display: grid; grid-template-columns: 1fr 1fr; gap: 25px; }
.comp-list-col { display: flex; flex-direction: column; gap: 15px; height: 500px; overflow-y: auto; padding-right: 10px;}
.comp-card { border: 1px solid #f0f0f0; border-radius: 16px; padding: 20px; cursor: pointer; transition: 0.3s; position: relative; }
.comp-card:hover { transform: translateY(-2px); box-shadow: 0 5px 15px rgba(0,0,0,0.05); }
.comp-card.active { border-color: #ffb6c1; background: #fffafb; }
.comp-status { position: absolute; top: 15px; right: 15px; font-size: 0.75rem; padding: 3px 10px; border-radius: 12px; font-weight: bold; }
.status-live { background: #fff1f0; color: #ff4d4f; }
.status-upcoming { background: #e6f7ff; color: #1890ff; }
.status-ended { background: #f5f5f5; color: #999; }
.comp-name { margin: 0 0 10px 0; font-size: 1.1rem; padding-right: 60px;}
.comp-meta { font-size: 0.85rem; color: #8c7b7d; display: flex; gap: 15px; }

.comp-detail-col { background: #fdfdfd; border-radius: 16px; padding: 25px; border: 1px solid #f5f5f5; }
.empty-detail { display: flex; justify-content: center; align-items: center; color: #bbaaaa; }
.detail-header h2 { margin: 0 0 10px 0; color: #ff85a1; }
.detail-header .desc { color: #7d6a6c; font-size: 0.95rem; line-height: 1.5; margin-bottom: 20px;}
.action-box { background: white; padding: 15px; border-radius: 12px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px; border: 1px dashed #ffd1dc; }
.fee-info strong { color: #f5a623; font-size: 1.2rem; }
.btn-register { background: #ff85a1; color: white; border: none; padding: 10px 25px; border-radius: 20px; font-weight: bold; cursor: pointer; transition: 0.3s; }
.btn-register:disabled { background: #ccc; cursor: not-allowed; }
.btn-submit-score { background: linear-gradient(135deg, #ffd700, #ffaa00); color: #5c4b4d; border: none; padding: 10px 25px; border-radius: 20px; font-weight: bold; cursor: pointer; transition: 0.3s; margin-left: 10px; }
.btn-submit-score:hover { transform: scale(1.05); box-shadow: 0 4px 12px rgba(255, 170, 0, 0.4); }
.action-buttons { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }

.lb-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 15px; }
.lb-header h3 { margin: 0; font-size: 1.1rem; }
.btn-refresh { background: none; border: none; color: #bbaaaa; cursor: pointer; font-size: 1.2rem; transition: 0.3s; }
.btn-refresh:hover { color: #ff85a1; transform: rotate(180deg); }
.rank-list { display: flex; flex-direction: column; gap: 10px; }
.rank-item { display: flex; align-items: center; gap: 12px; padding: 10px; background: white; border-radius: 10px; box-shadow: 0 2px 8px rgba(0,0,0,0.02); }
.r-idx { width: 24px; height: 24px; background: #eee; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 0.8rem; font-weight: bold; color: #888; }
.top-1 { background: #ffe6a1; color: #b08e2f; }
.top-2 { background: #ffd1dc; color: #b05b6f; }
.top-3 { background: #e0f2f1; color: #4db6ac; }
.r-name { flex: 1; font-weight: bold; }
.clickable-name { cursor: pointer; transition: 0.2s; }
.clickable-name:hover { color: #ff85a1; }
.r-score { color: #8e44ad; font-weight: bold; }

/* ======== 高分榜样式 ======== */
.game-selector select { padding: 8px 15px; border-radius: 15px; border: 1px solid #eee; outline: none; background: #fdfdfd; font-family: inherit; color: #5c4b4d;}
.lb-tabs { display: flex; gap: 15px; margin-bottom: 25px; }
.lb-tabs button { background: white; border: 1px solid #f0f0f0; padding: 8px 25px; border-radius: 20px; cursor: pointer; font-weight: bold; color: #7d6a6c; transition: 0.3s; }
.lb-tabs button.active { background: #ff85a1; color: white; border-color: #ff85a1; box-shadow: 0 4px 10px rgba(255,133,161,0.3); }

.my-rank-banner { background: linear-gradient(90deg, #fff0f3 0%, #ffffff 100%); border: 1px solid #ffd1dc; border-radius: 16px; padding: 20px 25px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 25px; }
.my-info { display: flex; align-items: center; gap: 15px; }
.avatar-mini { font-size: 2rem; }
.my-info .name { font-weight: bold; font-size: 1.1rem; }
.my-stats { display: flex; gap: 30px; }
.my-stats span { color: #8c7b7d; }
.my-stats strong { color: #ff85a1; font-size: 1.2rem; margin-left: 5px; }

.rank-list-large { display: flex; flex-direction: column; gap: 12px; }
.rank-row { display: flex; align-items: center; gap: 20px; padding: 15px 25px; background: #fdfdfd; border-radius: 16px; border: 1px solid #f5f5f5; transition: 0.3s; }
.rank-row:hover { transform: translateX(5px); box-shadow: 0 4px 12px rgba(0,0,0,0.03); }
.r-medal { font-size: 1.8rem; width: 30px; text-align: center; }
.r-num { font-size: 1.2rem; font-weight: bold; color: #bbaaaa; width: 30px; text-align: center; }
.r-avatar-mid { font-size: 1.8rem; background: #f0f0f0; border-radius: 50%; width: 45px; height: 45px; display: flex; justify-content: center; align-items: center;}
.r-avatar-mid-img { width: 45px; height: 45px; border-radius: 50%; object-fit: cover; border: 2px solid #f0f0f0; }
.r-name-large { flex: 1; font-size: 1.1rem; font-weight: bold; }
.r-score-large { font-size: 1.2rem; font-weight: 900; color: #8e44ad; }

.empty-state, .empty-list { text-align: center; padding: 40px; color: #bbaaaa; font-size: 0.95rem; }
</style>

<style scoped>
:root[data-theme="dark"] .arena-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .arena-header { background: linear-gradient(135deg, #2a3a4a 0%, #3a2a35 100%); }
:root[data-theme="dark"] .header-text h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .header-text p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .nav-menu { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .nav-item { color: var(--cute-text-sub); }
:root[data-theme="dark"] .nav-item:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .nav-item.active { background: rgba(255,133,161,0.15); }
:root[data-theme="dark"] .my-asset-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .avatar-circle { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .my-asset-card h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .asset-info { background: var(--cute-input-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .arena-content { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .pane-title { color: var(--cute-text-main); border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .pane-header-row { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .comp-card { border-color: var(--cute-border); background: transparent; }
:root[data-theme="dark"] .comp-card.active { background: rgba(255,133,161,0.08) !important; }
:root[data-theme="dark"] .comp-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .comp-meta { color: var(--cute-text-sub); }
:root[data-theme="dark"] .status-live { background: rgba(255,77,79,0.15) !important; }
:root[data-theme="dark"] .status-upcoming { background: rgba(24,144,255,0.12) !important; }
:root[data-theme="dark"] .status-ended { background: var(--cute-hover-bg) !important; color: var(--cute-text-sub) !important; }
:root[data-theme="dark"] .comp-detail-col { background: var(--cute-input-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .empty-detail { color: var(--cute-text-sub); }
:root[data-theme="dark"] .detail-header .desc { color: var(--cute-text-sub); }
:root[data-theme="dark"] .action-box { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .lb-header h3 { color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-refresh { color: var(--cute-text-sub); }
:root[data-theme="dark"] .rank-item { background: var(--cute-bg-card) !important; box-shadow: none; }
:root[data-theme="dark"] .r-idx { background: var(--cute-tag-bg); color: var(--cute-text-sub); }
:root[data-theme="dark"] .rank-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .r-score { color: #b388ff; }
:root[data-theme="dark"] .game-selector select { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .lb-tabs button { background: var(--cute-bg-card); border-color: var(--cute-border); color: var(--cute-text-sub); }
:root[data-theme="dark"] .my-rank-banner { background: linear-gradient(90deg, rgba(255,133,161,0.08) 0%, var(--cute-bg-card) 100%); border-color: var(--cute-border); }
:root[data-theme="dark"] .my-info .name { color: var(--cute-text-main); }
:root[data-theme="dark"] .my-stats span { color: var(--cute-text-sub); }
:root[data-theme="dark"] .rank-row { background: var(--cute-bg-card) !important; border-color: var(--cute-border) !important; }
:root[data-theme="dark"] .r-num { color: var(--cute-text-sub); }
:root[data-theme="dark"] .r-avatar-mid { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .r-name-large { color: var(--cute-text-main); }
:root[data-theme="dark"] .r-score-large { color: #b388ff; }
:root[data-theme="dark"] .empty-state, :root[data-theme="dark"] .empty-list { color: var(--cute-text-sub); }
:root[data-theme="dark"] .lb-tabs button:hover { background: var(--cute-hover-bg); border-color: var(--cute-primary); }
:root[data-theme="dark"] .rank-item:hover { background: var(--cute-hover-bg) !important; }
</style>