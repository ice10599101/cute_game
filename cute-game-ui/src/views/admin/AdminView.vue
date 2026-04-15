<template>
  <div class="admin-layout">
    <aside class="admin-sidebar">
      <div class="sidebar-header">
        <span class="sidebar-logo">🔧</span>
        <span class="sidebar-title">管理后台</span>
      </div>
      <nav class="sidebar-menu">
        <router-link to="/admin" class="menu-item" :class="{ active: $route.path === '/admin' }" exact>
          <span class="menu-icon">📊</span>
          <span>数据看板</span>
        </router-link>
        <router-link to="/admin/users" class="menu-item" :class="{ active: $route.path === '/admin/users' }">
          <span class="menu-icon">👥</span>
          <span>用户管理</span>
        </router-link>
        <router-link to="/admin/posts" class="menu-item" :class="{ active: $route.path === '/admin/posts' }">
          <span class="menu-icon">📝</span>
          <span>内容管理</span>
        </router-link>
        <router-link to="/admin/blogs" class="menu-item" :class="{ active: $route.path === '/admin/blogs' }">
          <span class="menu-icon">📰</span>
          <span>博客管理</span>
        </router-link>
        <router-link to="/admin/games" class="menu-item" :class="{ active: $route.path === '/admin/games' }">
          <span class="menu-icon">🎮</span>
          <span>游戏管理</span>
        </router-link>
        <router-link to="/admin/competitions" class="menu-item" :class="{ active: $route.path === '/admin/competitions' }">
          <span class="menu-icon">🏆</span>
          <span>赛事管理</span>
        </router-link>
        <router-link to="/admin/announcements" class="menu-item" :class="{ active: $route.path === '/admin/announcements' }">
          <span class="menu-icon">📢</span>
          <span>公告管理</span>
        </router-link>
        <router-link to="/admin/stock-data" class="menu-item" :class="{ active: $route.path === '/admin/stock-data' }">
          <span class="menu-icon">📈</span>
          <span>股票数据</span>
        </router-link>
      </nav>
      <div class="sidebar-footer">
        <router-link to="/" class="back-link">← 返回前台首页</router-link>
      </div>
    </aside>

    <main class="admin-main">
      <header class="admin-topbar">
        <h1 class="topbar-title">{{ currentPageTitle }}</h1>
        <div class="topbar-right">
          <span class="admin-badge">👑 超级管理员</span>
        </div>
      </header>
      <div class="admin-content">
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const currentPageTitle = computed(() => {
  const map = {
    '/admin': '数据看板',
    '/admin/users': '用户管理',
    '/admin/posts': '内容管理',
    '/admin/blogs': '博客管理',
    '/admin/games': '游戏管理',
    '/admin/competitions': '赛事管理',
    '/admin/announcements': '公告管理',
    '/admin/stock-data': '股票数据'
  }
  return map[route.path] || '管理后台'
})
</script>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
  background: #f5f6fa;
  overflow: hidden;
}
.admin-sidebar {
  width: 240px;
  background: linear-gradient(180deg, #2d1b4e 0%, #1a1a2e 100%);
  color: #fff;
  display: flex;
  flex-direction: column;
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  z-index: 200;
  overflow-y: auto;
}
.sidebar-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 24px 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  flex-shrink: 0;
}
.sidebar-logo { font-size: 1.8rem; }
.sidebar-title {
  font-size: 1.2rem;
  font-weight: 900;
  background: linear-gradient(135deg, #ffd1dc, #ff85a1);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}
.sidebar-menu {
  flex: 1;
  padding: 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.menu-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 12px;
  text-decoration: none;
  color: rgba(255, 255, 255, 0.7);
  font-size: 0.95rem;
  font-weight: 500;
  transition: all 0.2s;
}
.menu-item:hover {
  background: rgba(255, 133, 161, 0.15);
  color: #fff;
}
.menu-item.active,
.menu-item.router-link-active {
  background: linear-gradient(135deg, rgba(255, 133, 161, 0.3), rgba(255, 107, 142, 0.2));
  color: #ffd1dc;
  font-weight: bold;
}
.menu-icon { font-size: 1.2rem; }
.sidebar-footer {
  padding: 16px 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  flex-shrink: 0;
}
.back-link {
  display: block;
  padding: 10px 16px;
  border-radius: 12px;
  text-decoration: none;
  color: rgba(255, 255, 255, 0.5);
  font-size: 0.85rem;
  transition: 0.2s;
}
.back-link:hover {
  color: #ffd1dc;
  background: rgba(255, 255, 255, 0.05);
}
.admin-main {
  flex: 1;
  margin-left: 240px;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  width: calc(100% - 240px);
}
.admin-topbar {
  background: #fff;
  padding: 16px 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #eee;
  position: sticky;
  top: 0;
  z-index: 100;
  flex-shrink: 0;
}
.topbar-title {
  font-size: 1.3rem;
  font-weight: bold;
  color: #2d2d3a;
  margin: 0;
}
.admin-badge {
  font-size: 0.85rem;
  color: #ff85a1;
  font-weight: bold;
  background: #fff5f7;
  padding: 6px 14px;
  border-radius: 20px;
}
.admin-content {
  flex: 1;
  padding: 24px 32px;
  overflow-y: auto;
}

@media (max-width: 1200px) {
  .admin-sidebar { width: 200px; }
  .admin-main { margin-left: 200px; }
  .admin-content { padding: 20px; }
}
</style>

<style scoped>
:root[data-theme="dark"] .admin-layout { background: var(--cute-bg-page); }
:root[data-theme="dark"] .admin-topbar { background: var(--cute-bg-card); border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .admin-topbar h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .admin-content { color: var(--cute-text-main); }
</style>
