<template>
  <div class="dashboard-page">
    <!-- 统计卡片 -->
    <div class="stats-grid">
      <div class="stat-card card-users">
        <div class="stat-icon-wrap"><span>👥</span></div>
        <div class="stat-body">
          <div class="stat-value">{{ stats.totalUsers || 0 }}</div>
          <div class="stat-label">注册用户</div>
        </div>
      </div>
      <div class="stat-card card-posts">
        <div class="stat-icon-wrap"><span>📝</span></div>
        <div class="stat-body">
          <div class="stat-value">{{ stats.totalPosts || 0 }}</div>
          <div class="stat-label">社区动态</div>
        </div>
      </div>
      <div class="stat-card card-games">
        <div class="stat-icon-wrap"><span>🎮</span></div>
        <div class="stat-body">
          <div class="stat-value">{{ stats.totalGames || 0 }}</div>
          <div class="stat-label">在线游戏</div>
        </div>
      </div>
      <div class="stat-card card-comps">
        <div class="stat-icon-wrap"><span>🏆</span></div>
        <div class="stat-body">
          <div class="stat-value">{{ stats.totalCompetitions || 0 }}</div>
          <div class="stat-label">累计赛事</div>
        </div>
      </div>
      <div class="stat-card card-blogs">
        <div class="stat-icon-wrap"><span>📰</span></div>
        <div class="stat-body">
          <div class="stat-value">{{ stats.totalBlogs || 0 }}</div>
          <div class="stat-label">博客文章</div>
        </div>
      </div>
    </div>

    <!-- 快捷操作 -->
    <div class="quick-actions">
      <h2 class="section-title">⚡ 快捷操作</h2>
      <div class="action-grid">
        <div class="action-card" @click="$router.push('/admin/users')">
          <span class="action-icon">👤</span>
          <span class="action-text">管理用户</span>
        </div>
        <div class="action-card" @click="$router.push('/admin/posts')">
          <span class="action-icon">🚫</span>
          <span class="action-text">内容审核</span>
        </div>
        <div class="action-card" @click="$router.push('/admin/blogs')">
          <span class="action-icon">📰</span>
          <span class="action-text">博客管理</span>
        </div>
        <div class="action-card" @click="$router.push('/admin/games')">
          <span class="action-icon">➕</span>
          <span class="action-text">发布游戏</span>
        </div>
        <div class="action-card" @click="$router.push('/admin/competitions')">
          <span class="action-icon">📢</span>
          <span class="action-text">发布赛事</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '../../utils/request'

const stats = ref({})

const loadDashboard = async () => {
  try {
    stats.value = await request.get('/api/admin/dashboard')
  } catch (e) {
    // 拦截器已处理错误提示
  }
}

onMounted(loadDashboard)
</script>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 30px;
  width: 100%;
  min-width: 0;
}

/* 统计卡片 */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 20px;
}
.stat-card {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  transition: transform 0.2s;
}
.stat-card:hover {
  transform: translateY(-3px);
}
.stat-icon-wrap {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 1.6rem;
  flex-shrink: 0;
}
.card-users .stat-icon-wrap { background: #eef2ff; }
.card-posts .stat-icon-wrap { background: #fff5f7; }
.card-games .stat-icon-wrap { background: #ecfdf5; }
.card-comps .stat-icon-wrap { background: #fffbeb; }
.card-blogs .stat-icon-wrap { background: #f0f5ff; }
.stat-body {
  flex: 1;
  min-width: 0;
}
.stat-value {
  font-size: 1.8rem;
  font-weight: 900;
  color: #2d2d3a;
}
.stat-label {
  font-size: 0.85rem;
  color: #999;
  margin-top: 2px;
}

/* 快捷操作 */
.section-title {
  font-size: 1.1rem;
  color: #2d2d3a;
  margin: 0 0 16px;
}
.action-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
}
.action-card {
  background: #fff;
  border-radius: 14px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.03);
}
.action-card:hover {
  background: linear-gradient(135deg, #ff85a1, #ff6b8e);
  color: #fff;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(255, 133, 161, 0.3);
}
.action-card:hover .action-text {
  color: #fff;
}
.action-icon {
  font-size: 1.5rem;
  flex-shrink: 0;
}
.action-text {
  font-size: 0.95rem;
  font-weight: bold;
  color: #2d2d3a;
  transition: color 0.2s;
}

/* 响应式 */
@media (max-width: 1200px) {
  .stats-grid { grid-template-columns: repeat(2, 1fr); }
  .action-grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 768px) {
  .stats-grid { grid-template-columns: 1fr; }
  .action-grid { grid-template-columns: 1fr 1fr; }
}
</style>

<style scoped>
:root[data-theme="dark"] .dashboard-page { color: var(--cute-text-main); }
:root[data-theme="dark"] .stat-card { background: var(--cute-bg-card) !important; box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .stat-value { color: var(--cute-text-main); }
:root[data-theme="dark"] .card-posts .stat-icon-wrap { background: rgba(255,133,161,0.12) !important; }
:root[data-theme="dark"] .card-comps .stat-icon-wrap { background: rgba(250,173,20,0.12) !important; }
:root[data-theme="dark"] .card-users .stat-icon-wrap { background: rgba(99,102,241,0.12) !important; }
:root[data-theme="dark"] .card-games .stat-icon-wrap { background: rgba(16,185,129,0.12) !important; }
:root[data-theme="dark"] .card-blogs .stat-icon-wrap { background: rgba(59,130,246,0.12) !important; }
:root[data-theme="dark"] .section-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .action-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .action-text { color: var(--cute-text-sub); }
</style>
