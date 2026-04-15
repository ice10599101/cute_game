<template>
  <div class="task-container">
    <div class="task-header">
      <div class="header-text">
        <h1>福利大厅 🎁</h1>
        <p>每日签到、完成日常挑战，积累海量金币，成为小镇首富吧！</p>
      </div>
      <div class="header-decor">💰</div>
    </div>

    <section class="top-section">
      <div class="asset-card">
        <div class="user-info">
          <img v-if="userStore.userInfo.avatar" :src="getFullUrl(userStore.userInfo.avatar)" class="avatar-img" />
          <div v-else class="avatar">🐱</div>
          <div class="info-text">
            <h3>{{ userStore.userInfo.nickname || userStore.userInfo.username || '萌友' }}</h3>
            <p>小镇居民</p>
          </div>
        </div>
        <div class="coin-display" @click="goToCoinRecords" style="cursor: pointer;">
          <span class="coin-icon">💰</span>
          <div class="coin-amount">
            <span class="label">我的金币 (点击查看记录)</span>
            <span class="value">{{ userStore.userInfo.coins || 0 }}</span>
          </div>
        </div>
        <button class="btn-shop" @click="$router.push('/game')">去游戏大厅花金币 🎮</button>
      </div>

      <div class="signin-card">
        <div class="signin-header">
          <h3>📅 每日签到</h3>
          <span class="signin-streak">已连续签到 <strong>{{ signinDays }}</strong> 天</span>
        </div>
        <div class="days-grid">
          <div class="day-item" 
               v-for="day in 7" 
               :key="day"
               :class="{ 
                 'signed': day <= signinDays, 
                 'today': day === signinDays + 1,
                 'future': day > signinDays + 1 
               }">
            <div class="day-reward">
              <span class="r-icon">{{ day === 7 ? '🎁' : '🪙' }}</span>
              <span class="r-val">+{{ day === 7 ? 100 : 10 * day }}</span>
            </div>
            <div class="day-label">第{{ day }}天</div>
            <div class="signed-mask" v-if="day <= signinDays">✔️</div>
          </div>
        </div>
        <div class="signin-action">
          <button 
            class="btn-signin" 
            :class="{ disabled: hasSignedInToday }"
            :disabled="hasSignedInToday || isLoading"
            @click="handleSignIn"
          >
            {{ hasSignedInToday ? '今日已签到 (明天再来哦~)' : '✨ 立即签到领金币' }}
          </button>
        </div>
      </div>
    </section>

    <section class="task-section">
      <div class="task-tabs">
        <div class="tab" :class="{ active: currentTab === 'daily' }" @click="currentTab = 'daily'">日常任务</div>
        <div class="tab" :class="{ active: currentTab === 'achievement' }" @click="currentTab = 'achievement'">成就挑战</div>
      </div>

      <div class="task-list">
        <template v-if="currentTab === 'daily'">
          <div class="task-item" v-for="task in dailyTasks" :key="task.id">
            <div class="task-icon">{{ task.icon || '📋' }}</div>
            <div class="task-info">
              <h4>{{ task.title }}</h4>
              <p>{{ task.description }}</p>
            </div>
            <div class="task-reward">
              <span>💰 +{{ task.rewardCoins }}</span>
            </div>
            <div class="task-action">
              <button v-if="!task.isCompleted" class="btn-go" @click="goToTask(task)">去完成</button>
              <button v-else class="btn-done" disabled>已完成</button>
            </div>
          </div>
        </template>

        <template v-else>
          <div v-for="(group, groupName) in groupedAchievements" :key="groupName" class="achievement-group">
            <h4 class="group-title">{{ getGroupTitle(groupName) }}</h4>
            <div class="task-item" v-for="task in group" :key="task.id">
              <div class="task-icon">{{ task.icon || '🏆' }}</div>
              <div class="task-info">
                <h4>{{ task.title }}</h4>
                <p>{{ task.description }}</p>
                <div class="progress-bar">
                  <div class="progress-fill" :style="{ width: `${Math.min(100, (getTaskProgress(task) / (task.targetCount || 1)) * 100)}%` }"></div>
                </div>
                <span class="progress-text">{{ getTaskProgress(task) }} / {{ task.targetCount || '-' }}</span>
              </div>
              <div class="task-reward">
                <span>💰 +{{ task.rewardCoins }}</span>
              </div>
              <div class="task-action">
                <button v-if="task.claimed" class="btn-claimed" disabled>已领取</button>
                <button v-else-if="getTaskProgress(task) >= (task.targetCount || 1)" class="btn-claim" @click="claimReward(task.id)">领取奖励</button>
                <button v-else-if="getTaskProgress(task) >= task.targetCount" class="btn-done" disabled>已达成</button>
                <button v-else class="btn-go" disabled>进行中</button>
              </div>
            </div>
          </div>
        </template>
        
        <div v-if="filteredTasks.length === 0 && currentTab === 'daily'" class="empty-task">
          <span class="empty-icon">🎉</span>
          <p>太棒了！当前分类下的任务已全部清理完毕~</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../stores/user'
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import { getFullUrl } from '../utils/url'

const userStore = useUserStore()
const router = useRouter()

const isLoading = ref(false)
const signinDays = ref(0)
const hasSignedInToday = ref(false)
const currentTab = ref('daily')
const taskList = ref([])
const statistics = ref(null)

const dailyTasks = computed(() => {
  return taskList.value.filter(task => task.taskType === 'daily')
})

const achievementTasks = computed(() => {
  return taskList.value.filter(task => task.taskType === 'achievement')
})

const groupedAchievements = computed(() => {
  const groups = {}
  achievementTasks.value.forEach(task => {
    const groupName = task.achievementGroup || 'other'
    if (!groups[groupName]) {
      groups[groupName] = []
    }
    groups[groupName].push(task)
  })
  return groups
})

const filteredTasks = computed(() => {
  return currentTab.value === 'daily' ? dailyTasks.value : achievementTasks.value
})

const getGroupTitle = (groupName) => {
  const titles = {
    'signin': '🏆 签到达人',
    'posts': '⭐ 社交明星',
    'interaction': '❤️ 热心村民',
    'tasks': '✅ 任务完成者'
  }
  return titles[groupName] || '其他成就'
}

const getTaskProgress = (task) => {
  if (!statistics.value) return 0
  if (task.achievementGroup === 'signin') {
    return statistics.value.consecutiveSignInDays || 0
  } else if (task.achievementGroup === 'posts') {
    return statistics.value.totalPosts || 0
  } else if (task.achievementGroup === 'interaction') {
    return statistics.value.totalCommentsLikes || 0
  } else if (task.achievementGroup === 'tasks') {
    return statistics.value.totalTasksCompleted || 0
  }
  return 0
}

const loadTaskData = async () => {
  if (!userStore.isLoggedIn) return;

  try {
    const signinRes = await request.get('/api/task/signin-status')
    signinDays.value = signinRes.days
    hasSignedInToday.value = signinRes.todaySigned

    const taskRes = await request.get('/api/task/list')
    taskList.value = taskRes || []
    
    const progressRes = await request.get('/api/task/progress')
    statistics.value = progressRes.statistics
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const handleSignIn = async () => {
  if (!userStore.isLoggedIn) return ElMessage.warning('请先登录！')
  
  isLoading.value = true
  try {
    const res = await request.post('/api/task/sign-in')
    ElMessage.success(`签到成功！获得 ${res.rewardCoins} 金币 ✨`)
    
    hasSignedInToday.value = true
    signinDays.value = res.days
    await userStore.fetchUserInfo()
    await loadTaskData()
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
} finally {
    isLoading.value = false
  }
}

const claimReward = async (taskId) => {
  try {
    const res = await request.post('/api/task/claim', null, { params: { taskId } })
    ElMessage.success(`🎉 领取成功！获得 ${res.rewardCoins || 0} 金币`)
    await userStore.fetchUserInfo()
    await loadTaskData()
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '领取失败'))
  }
}

const goToTask = (task) => {
  if (task.conditionCode === 'publish_post') {
    router.push('/community')
  } else if (task.conditionCode === 'daily_signin') {
    handleSignIn()
  } else if (task.conditionCode === 'comment_like') {
    router.push('/community')
    ElMessage.info('请在社区页面进行评论或点赞~')
  } else {
    ElMessage.info('去完成相应的操作即可~')
  }
}

const goToCoinRecords = () => {
  router.push('/coin-records')
}

onMounted(async () => {
  if (userStore.isLoggedIn) {
    await userStore.fetchUserInfo()
    loadTaskData()
  } else {
    ElMessage.info('登录后即可查看专属福利任务哦~')
  }
})
</script>

<style scoped>
.task-container { max-width: 1000px; margin: 0 auto; padding: 20px; color: #5c4b4d; }

.task-header { background: linear-gradient(135deg, #ffd1dc 0%, #ffe6a1 100%); border-radius: 20px; padding: 35px 45px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px; box-shadow: 0 10px 30px rgba(255, 209, 220, 0.4); }
.header-text h1 { margin: 0 0 10px 0; font-size: 2.2rem; color: #c75c74; }
.header-text p { margin: 0; color: #a07a82; font-size: 1.05rem; }
.header-decor { font-size: 4.5rem; opacity: 0.9; }

.top-section { display: grid; grid-template-columns: 300px 1fr; gap: 25px; margin-bottom: 30px; }

.asset-card { background: white; border-radius: 20px; padding: 30px 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); display: flex; flex-direction: column; justify-content: space-between; }
.user-info { display: flex; align-items: center; gap: 15px; margin-bottom: 25px; }
.avatar { width: 55px; height: 55px; background: #fff0f3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 1.8rem; }
.avatar-img { width: 55px; height: 55px; border-radius: 50%; object-fit: cover; }
.info-text h3 { margin: 0 0 5px 0; font-size: 1.1rem; }
.info-text p { margin: 0; font-size: 0.85rem; color: #bbaaaa; }
.coin-display { background: #fdfdfd; border: 1px solid #f5f5f5; border-radius: 16px; padding: 20px; display: flex; align-items: center; gap: 15px; margin-bottom: 25px; }
.coin-icon { font-size: 2.5rem; }
.coin-amount { display: flex; flex-direction: column; }
.coin-amount .label { font-size: 0.85rem; color: #8c7b7d; margin-bottom: 5px; }
.coin-amount .value { font-size: 1.8rem; font-weight: 900; color: #f5a623; }
.btn-shop { background: #fff0f3; color: #ff85a1; border: none; padding: 12px; border-radius: 12px; font-weight: bold; cursor: pointer; transition: 0.3s; }
.btn-shop:hover { background: #ff85a1; color: white; }

.signin-card { background: white; border-radius: 20px; padding: 30px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.signin-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.signin-header h3 { margin: 0; font-size: 1.2rem; }
.signin-streak { font-size: 0.9rem; color: #8c7b7d; }
.signin-streak strong { color: #ff85a1; font-size: 1.2rem; }

.days-grid { display: grid; grid-template-columns: repeat(7, 1fr); gap: 10px; margin-bottom: 25px; }
.day-item { background: #fdfdfd; border: 1px solid #f0f0f0; border-radius: 12px; padding: 15px 5px; text-align: center; position: relative; transition: 0.3s; }
.day-item.future { opacity: 0.6; }
.day-item.today { border-color: #ffb6c1; background: #fffafb; transform: translateY(-3px); box-shadow: 0 5px 15px rgba(255, 182, 193, 0.2); }
.day-item.signed { border-color: #e8f5e9; background: #f1f8e9; }
.day-reward { display: flex; flex-direction: column; align-items: center; margin-bottom: 8px; }
.r-icon { font-size: 1.5rem; margin-bottom: 5px; }
.r-val { font-size: 0.85rem; font-weight: bold; color: #f5a623; }
.day-label { font-size: 0.8rem; color: #bbaaaa; }
.signed-mask { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: rgba(255,255,255,0.7); border-radius: 12px; display: flex; justify-content: center; align-items: center; font-size: 1.5rem; color: #4caf50; font-weight: bold; backdrop-filter: blur(1px); }

.signin-action { text-align: center; }
.btn-signin { background: #ff85a1; color: white; border: none; padding: 12px 40px; border-radius: 30px; font-size: 1.1rem; font-weight: bold; cursor: pointer; box-shadow: 0 4px 15px rgba(255,133,161,0.4); transition: 0.3s; }
.btn-signin:hover:not(.disabled) { transform: scale(1.05); }
.btn-signin.disabled { background: #e0e0e0; color: #999; box-shadow: none; cursor: not-allowed; }

.task-section { background: white; border-radius: 20px; padding: 30px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.task-tabs { display: flex; gap: 30px; border-bottom: 2px solid #f5f7fa; margin-bottom: 20px; }
.tab { padding: 10px 0; font-size: 1.1rem; font-weight: bold; color: #bbaaaa; cursor: pointer; position: relative; }
.tab.active { color: #5c4b4d; }
.tab.active::after { content: ''; position: absolute; bottom: -2px; left: 0; width: 100%; height: 3px; background: #ff85a1; border-radius: 3px; }

.task-list { display: flex; flex-direction: column; gap: 15px; }
.achievement-group { margin-bottom: 25px; }
.group-title { margin: 0 0 15px 0; font-size: 1.15rem; color: #5c4b4d; border-left: 4px solid #ff85a1; padding-left: 12px; }
.task-item { display: flex; align-items: center; gap: 20px; padding: 20px; border: 1px solid #f5f5f5; border-radius: 16px; transition: 0.3s; }
.task-item:hover { border-color: #ffe6a1; background: #fffdf8; }
.task-icon { font-size: 2.5rem; width: 60px; height: 60px; background: #fdfdfd; border-radius: 16px; display: flex; justify-content: center; align-items: center; box-shadow: 0 2px 8px rgba(0,0,0,0.02); }
.task-info { flex: 1; }
.task-info h4 { margin: 0 0 5px 0; font-size: 1.1rem; }
.task-info p { margin: 0 0 10px 0; font-size: 0.85rem; color: #8c7b7d; }
.progress-bar { width: 100%; height: 6px; background: #f0f0f0; border-radius: 3px; overflow: hidden; margin-bottom: 5px; }
.progress-fill { height: 100%; background: linear-gradient(90deg, #ff85a1 0%, #f5a623 100%); transition: width 0.5s ease; }
.progress-text { font-size: 0.75rem; color: #bbaaaa; }

.task-reward { font-weight: bold; color: #f5a623; font-size: 1.1rem; width: 80px; text-align: center; }
.task-action { width: 100px; }
.task-action button { width: 100%; padding: 8px 0; border-radius: 20px; font-weight: bold; cursor: pointer; border: none; transition: 0.3s; }
.btn-go { background: #fff0f3; color: #ff85a1; }
.btn-go:hover { background: #ff85a1; color: white; }
.btn-done { background: #f5f5f5; color: #ccc; cursor: not-allowed !important; }
.btn-claim { background: linear-gradient(135deg, #ffd700, #ffaa00); color: #5c4b4d; font-weight: bold; cursor: pointer; transition: 0.3s; }
.btn-claim:hover { transform: scale(1.05); box-shadow: 0 2px 8px rgba(255, 170, 0, 0.4); }
.btn-claimed { background: #e8e8e8; color: #999; cursor: not-allowed !important; }

.empty-task { text-align: center; padding: 40px; color: #bbaaaa; }
.empty-task .empty-icon { font-size: 3rem; display: block; margin-bottom: 10px; }
</style>

<style scoped>
</style>

<style>
:root[data-theme="dark"] .task-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .asset-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .btn-shop { background: rgba(255,133,161,0.15); }
:root[data-theme="dark"] .signin-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .day-item.today { background: rgba(255,133,161,0.1) !important; }
:root[data-theme="dark"] .task-section { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .tab.active { color: var(--cute-text-main); }
:root[data-theme="dark"] .group-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .task-item:hover { background: var(--cute-hover-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .task-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-go { background: rgba(255,133,161,0.15); }
:root[data-theme="dark"] .task-header { background: linear-gradient(135deg, #3a2545 0%, #3a3020 100%); }
:root[data-theme="dark"] .header-text h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .header-text p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .info-text h3 { color: var(--cute-text-main); }
:root[data-theme="dark"] .info-text p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .coin-display { background: var(--cute-input-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .coin-amount .label { color: var(--cute-text-sub); }
:root[data-theme="dark"] .signin-header h3 { color: var(--cute-text-main); }
:root[data-theme="dark"] .signin-streak { color: var(--cute-text-sub); }
:root[data-theme="dark"] .day-item { background: var(--cute-input-bg); border-color: var(--cute-border); }
:root[data-theme="dark"] .day-item.signed { background: rgba(76,175,80,0.1); border-color: rgba(76,175,80,0.2); }
:root[data-theme="dark"] .day-label { color: var(--cute-text-sub); }
:root[data-theme="dark"] .signed-mask { background: rgba(0,0,0,0.5); }
:root[data-theme="dark"] .task-tabs { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .tab { color: var(--cute-text-sub); }
</style>
