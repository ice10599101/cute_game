<template>
  <div class="app-wrapper">
    <header v-if="!isAdminPage" class="cute-header">
      <div class="header-content">
        <div class="logo-area" @click="$router.push('/')">
          <span class="logo-icon">🌸</span>
          <span class="logo-text">萌友小镇</span>
        </div>

        <nav class="nav-menu">
          <router-link to="/" class="nav-item">首页</router-link>
          <router-link to="/game" class="nav-item">游戏中心</router-link>
          <router-link to="/community" class="nav-item">动态社区</router-link>
          <router-link to="/blog" class="nav-item">博客</router-link>
          <router-link to="/stock" class="nav-item">📈 股票</router-link>
          <router-link to="/competition" class="nav-item">比赛</router-link>
          <router-link to="/user/home" class="nav-item">个人中心</router-link>
        </nav>

        <div class="action-area">
          <div class="theme-toggle" @click="toggleTheme" :title="themeStore.isDark ? '切换到日间模式' : '切换到夜间模式'">
            {{ themeStore.isDark ? '☀️' : '🌙' }}
          </div>
          <div class="mention-bell" @click="$router.push('/mention')" v-if="userStore.isLoggedIn">
            🔔
            <span class="mention-badge" v-if="mentionUnreadCount > 0">{{ mentionUnreadCount > 99 ? '99+' : mentionUnreadCount }}</span>
          </div>
          
          <template v-if="!userStore.isLoggedIn">
            <el-button type="primary" round class="login-btn" @click="$router.push('/login')">
              登录 / 注册
            </el-button>
          </template>
          
          <template v-else>
            <el-dropdown trigger="click" @command="handleCommand">
              <div class="user-avatar-wrap">
                <img v-if="userStore.userInfo.avatar" :src="getFullUrl(userStore.userInfo.avatar)" class="header-avatar" />
                <span v-else class="avatar-emoji">🐱</span>
                <span class="user-name">{{ userStore.userInfo.nickname || '我的小镇' }}</span>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                <el-dropdown-item command="home">个人主页</el-dropdown-item>
                <el-dropdown-item command="profile">资料修改</el-dropdown-item>
                <el-dropdown-item command="mention" divided>🔔 @我的 <span class="menu-badge" v-if="mentionUnreadCount > 0">{{ mentionUnreadCount }}</span></el-dropdown-item>
                <el-dropdown-item command="message">💬 私信</el-dropdown-item>
                <el-dropdown-item command="blacklist">🚫 黑名单</el-dropdown-item>
                <el-dropdown-item v-if="userStore.userInfo.role === 1" command="admin" divided>🔧 管理后台</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>

              </template>
            </el-dropdown>
          </template>
        </div>
      </div>
    </header>

    <main v-if="!isAdminPage" class="main-container">
      <router-view :key="$route.fullPath" />
    </main>

    <router-view v-else :key="$route.fullPath" />

    <footer v-if="!isAdminPage" class="cute-footer">
      <div class="footer-content">
        <div class="footer-col brand-col">
          <div class="footer-logo">🌸 萌友小镇</div>
          <p>一个充满欢乐和创意的游戏社区，在这里找到志同道合的小伙伴，一起享受游戏的美好时光！</p>
        </div>
        
        <div class="footer-col">
          <h3>快捷链接</h3>
          <ul>
            <li><router-link to="/">首页</router-link></li>
            <li><router-link to="/game">游戏中心</router-link></li>
            <li><router-link to="/community">动态社区</router-link></li>
            <li><router-link to="/blog">博客</router-link></li>
            <li><router-link to="/task">任务福利</router-link></li>
          </ul>
        </div>

        <div class="footer-col">
          <h3>帮助中心</h3>
          <ul>
            <li><a href="#">新手指南</a></li>
            <li><a href="#">常见问题</a></li>
            <li><a href="#">用户协议</a></li>
            <li><a href="#">隐私政策</a></li>
          </ul>
        </div>

        <div class="footer-col contact-col">
          <h3>联系我们</h3>
          <p>✉️ contact@cute-game.com</p>
          <p>📞 400-888-8888</p>
          <div class="social-icons">
            <span>💬</span> <span>❄️</span> <span>👻</span> <span>🎵</span>
          </div>
        </div>
      </div>
      <div class="footer-bottom">
        <p>© 2026 萌友小镇社区. All Rights Reserved. | Made with ❤️ for Gamers</p>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { useUserStore } from './stores/user'
import { useThemeStore } from './stores/theme'
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import request from './utils/request'
import { getFullUrl } from './utils/url'

const userStore = useUserStore()
const themeStore = useThemeStore()
const router = useRouter()
const route = useRoute()
const mentionUnreadCount = ref(0)
let pollInterval = null

const isAdminPage = computed(() => route.path.startsWith('/admin'))

const toggleTheme = () => {
  themeStore.toggleTheme()
}

const fetchMentionUnreadCount = async () => {
  if (!userStore.isLoggedIn) return
  try {
    const count = await request.get('/api/mention/unread-count')
    mentionUnreadCount.value = count || 0
  } catch (err) {
    if (err.response?.status !== 429) {
}
  }
}

const handleCommand = (command) => {
  if (command === 'logout') {
    userStore.logout()
    router.push('/login')
  } else if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'home') {
    router.push('/user/home')
  } else if (command === 'message') {
    router.push('/message')
  } else if (command === 'blacklist') {
    router.push('/blacklist')
  } else if (command === 'admin') {
    router.push('/admin')
  } else if (command === 'mention') {
    router.push('/mention')
  }
}

onMounted(() => {
  if (userStore.isLoggedIn) {
    fetchMentionUnreadCount()
    pollInterval = setInterval(fetchMentionUnreadCount, 30000)
  }
})

onUnmounted(() => {
  if (pollInterval) {
    clearInterval(pollInterval)
  }
})
</script>

<style scoped>
.app-wrapper { min-height: 100vh; display: flex; flex-direction: column; }
.cute-header { height: 70px; background-color: var(--cute-bg-card); backdrop-filter: blur(10px); position: sticky; top: 0; z-index: 100; box-shadow: 0 2px 12px rgba(0, 0, 0, 0.03); border-bottom: 1px solid var(--cute-border); transition: background-color 0.3s, border-color 0.3s; }
.header-content { max-width: 1200px; margin: 0 auto; height: 100%; display: flex; justify-content: space-between; align-items: center; padding: 0 20px; }
.logo-area { display: flex; align-items: center; gap: 8px; font-size: 22px; font-weight: bold; color: var(--cute-primary); cursor: pointer; }
.nav-menu { display: flex; gap: 30px; }
.nav-item { font-size: 16px; font-weight: 500; color: var(--cute-text-main); transition: all 0.3s; padding: 5px 10px; border-radius: var(--cute-radius-sm); text-decoration: none; }
.nav-item:hover, .router-link-active { color: var(--cute-primary); background-color: rgba(255, 133, 161, 0.1); }
.action-area { display: flex; align-items: center; gap: 20px; }
.theme-toggle { font-size: 20px; cursor: pointer; transition: transform 0.3s; padding: 5px; }
.theme-toggle:hover { transform: scale(1.1); }
.mention-bell { font-size: 20px; cursor: pointer; transition: transform 0.3s; position: relative; }
.mention-bell:hover { transform: scale(1.1) rotate(10deg); }
.mention-badge { position: absolute; top: -8px; right: -8px; background: #ff4757; color: white; font-size: 11px; min-width: 18px; height: 18px; border-radius: 9px; display: flex; align-items: center; justify-content: center; font-weight: bold; }
.menu-badge { background: #ff4757; color: white; font-size: 11px; padding: 2px 6px; border-radius: 10px; margin-left: 5px; }
.login-btn { font-weight: bold; padding: 8px 24px; background: linear-gradient(135deg, #ffb6c1, #ff85a1); border: none; }

.user-avatar-wrap { display: flex; align-items: center; gap: 8px; cursor: pointer; padding: 5px 12px; background: rgba(255, 133, 161, 0.1); border-radius: 20px; transition: all 0.3s; }
.user-avatar-wrap:hover { background: rgba(255, 133, 161, 0.2); }
.header-avatar { width: 28px; height: 28px; border-radius: 50%; object-fit: cover; border: 2px solid var(--cute-bg-card); }
.avatar-emoji { font-size: 20px; }
.user-name { font-weight: bold; color: var(--cute-primary); font-size: 0.95rem; }

.main-container { flex: 1; max-width: 1200px; margin: 0 auto; width: 100%; padding: 20px; }

.cute-footer { background-color: var(--cute-bg-card); border-top: 1px solid var(--cute-border); padding: 60px 0 20px 0; margin-top: 40px; transition: background-color 0.3s, border-color 0.3s; }
.footer-content { max-width: 1200px; margin: 0 auto; display: flex; justify-content: space-between; padding: 0 20px; margin-bottom: 40px; }
.footer-col { flex: 1; }
.brand-col { flex: 1.5; padding-right: 40px; }
.footer-logo { font-size: 1.5rem; font-weight: bold; color: var(--cute-primary); margin-bottom: 15px; }
.footer-col p { color: var(--cute-text-sub); line-height: 1.6; font-size: 0.9rem; }
.footer-col h3 { font-size: 1.1rem; color: var(--cute-text-main); margin-bottom: 20px; }
.footer-col ul { list-style: none; padding: 0; margin: 0; }
.footer-col ul li { margin-bottom: 12px; }
.footer-col ul li a, .footer-col ul li .router-link { color: var(--cute-text-sub); font-size: 0.9rem; transition: color 0.3s; text-decoration: none; }
.footer-col ul li a:hover { color: var(--cute-primary); }
.contact-col p { margin-bottom: 10px; font-weight: bold; color: var(--cute-text-sub);}
.social-icons { display: flex; gap: 15px; margin-top: 20px; font-size: 1.2rem; cursor: pointer; }
.footer-bottom { border-top: 1px solid var(--cute-border); padding-top: 20px; text-align: center; color: var(--cute-text-sub); font-size: 0.85rem; }
</style>