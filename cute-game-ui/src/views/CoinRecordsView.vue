<template>
  <div class="coin-records-container">
    <div class="header">
      <button class="back-btn" @click="$router.back()">← 返回</button>
      <h1>💰 金币记录</h1>
    </div>

    <div class="summary-card">
      <div class="summary-item">
        <span class="label">当前金币</span>
        <span class="value current">{{ userStore.userInfo.coins || 0 }}</span>
      </div>
      <div class="summary-item">
        <span class="label">累计收入</span>
        <span class="value income">+{{ totalIncome }}</span>
      </div>
      <div class="summary-item">
        <span class="label">累计支出</span>
        <span class="value expense">-{{ Math.abs(totalExpense) }}</span>
      </div>
    </div>

    <div class="records-list">
      <div v-if="records.length === 0" class="empty-state">
        <span class="empty-icon">📝</span>
        <p>暂无金币记录</p>
      </div>
      <div v-else class="record-item" v-for="record in records" :key="record.id">
        <div class="record-icon" :class="record.amount > 0 ? 'income' : 'expense'">
          {{ record.amount > 0 ? '+' : '-' }}
        </div>
        <div class="record-info">
          <div class="record-description">{{ record.description }}</div>
          <div class="record-time">{{ formatTime(record.createdAt) }}</div>
        </div>
        <div class="record-amount" :class="record.amount > 0 ? 'income' : 'expense'">
          {{ record.amount > 0 ? '+' : '' }}{{ record.amount }}
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../stores/user'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import { formatTime } from '../utils/time'

const userStore = useUserStore()
const records = ref([])

const totalIncome = computed(() => {
  return records.value.filter(r => r.amount > 0).reduce((sum, r) => sum + r.amount, 0)
})

const totalExpense = computed(() => {
  return records.value.filter(r => r.amount < 0).reduce((sum, r) => sum + r.amount, 0)
})

const loadRecords = async () => {
  try {
    const res = await request.get('/api/coin/records')
    records.value = res || []
  } catch (err) {
    ElMessage.error('加载金币记录失败')
  }
}

onMounted(async () => {
  if (userStore.isLoggedIn) {
    await userStore.fetchUserInfo()
    loadRecords()
  } else {
    ElMessage.warning('请先登录')
    userStore.logout()
  }
})
</script>

<style scoped>
.coin-records-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 30px;
}

.back-btn {
  background: #f5f5f5;
  border: none;
  padding: 10px 20px;
  border-radius: 10px;
  cursor: pointer;
  font-size: 1rem;
  transition: 0.3s;
}

.back-btn:hover {
  background: #e0e0e0;
}

.header h1 {
  margin: 0;
  color: #5c4b4d;
}

.summary-card {
  background: white;
  border-radius: 20px;
  padding: 30px;
  display: flex;
  justify-content: space-around;
  margin-bottom: 25px;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.02);
}

.summary-item {
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.summary-item .label {
  font-size: 0.9rem;
  color: #8c7b7d;
}

.summary-item .value {
  font-size: 1.8rem;
  font-weight: bold;
}

.summary-item .value.current {
  color: #f5a623;
}

.summary-item .value.income {
  color: #4caf50;
}

.summary-item .value.expense {
  color: #ff4d4f;
}

.records-list {
  background: white;
  border-radius: 20px;
  padding: 20px;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.02);
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #bbaaaa;
}

.empty-icon {
  font-size: 3rem;
  display: block;
  margin-bottom: 15px;
}

.record-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 20px 0;
  border-bottom: 1px solid #f5f5f5;
}

.record-item:last-child {
  border-bottom: none;
}

.record-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  justify-content: center;
  align-items: center;
  font-weight: bold;
  font-size: 1.2rem;
}

.record-icon.income {
  background: #e8f5e9;
  color: #4caf50;
}

.record-icon.expense {
  background: #ffebee;
  color: #ff4d4f;
}

.record-info {
  flex: 1;
}

.record-description {
  font-size: 1rem;
  color: #5c4b4d;
  margin-bottom: 5px;
}

.record-time {
  font-size: 0.85rem;
  color: #bbaaaa;
}

.record-amount {
  font-size: 1.2rem;
  font-weight: bold;
}

.record-amount.income {
  color: #4caf50;
}

.record-amount.expense {
  color: #ff4d4f;
}
</style>

<style scoped>
:root[data-theme="dark"] .coin-records-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .header h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .back-btn { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-sub); }
:root[data-theme="dark"] .back-btn:hover { background: var(--cute-hover-bg); border-color: var(--cute-primary); color: var(--cute-primary); }
:root[data-theme="dark"] .summary-card { background: var(--cute-bg-card) !important; box-shadow: var(--cute-shadow); border: 1px solid var(--cute-border); }
:root[data-theme="dark"] .summary-item .label { color: var(--cute-text-sub); }
:root[data-theme="dark"] .records-list { background: var(--cute-bg-card) !important; box-shadow: var(--cute-shadow); border: 1px solid var(--cute-border); }
:root[data-theme="dark"] .empty-state { color: var(--cute-text-sub); }
:root[data-theme="dark"] .record-item { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .record-item:last-child { border-bottom: none; }
:root[data-theme="dark"] .record-description { color: var(--cute-text-main); }
:root[data-theme="dark"] .record-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .record-icon.income { background: rgba(76,175,80,0.15); }
:root[data-theme="dark"] .record-icon.expense { background: rgba(255,77,79,0.15); }
</style>
