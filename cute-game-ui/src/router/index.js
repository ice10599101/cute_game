import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import ProfileView from '../views/ProfileView.vue'
import { useUserStore } from '../stores/user'

const routes = [
  { path: '/', name: 'home', component: HomeView },
  { path: '/profile', name: 'profile', component: ProfileView },
  { path: '/user/list', name: 'userList', component: () => import('../views/UserListView.vue') },
  { path: '/user/home', name: 'userHome', component: () => import('../views/UserHomeView.vue') },
  { path: '/user/profile/:userId', name: 'userPublicProfile', component: () => import('../views/UserPublicProfileView.vue') },
  { path: '/user/following/:userId', name: 'followingList', component: () => import('../views/FollowingList.vue') },
  { path: '/user/followers/:userId', name: 'followerList', component: () => import('../views/FollowerList.vue') },
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue') },

  { path: '/game', name: 'game', component: () => import('../views/GameCenterView.vue') },
  { path: '/game/detail/:id', name: 'gameDetail', component: () => import('../views/GameDetailView.vue') },
  { path: '/community', name: 'community', component: () => import('../views/CommunityView.vue') },
  { path: '/blog', name: 'blog', component: () => import('../views/BlogListView.vue') },
  { path: '/blog/write', name: 'blogWrite', component: () => import('../views/BlogEditorView.vue') },
  { path: '/blog/edit/:id', name: 'blogEdit', component: () => import('../views/BlogEditorView.vue') },
  { path: '/blog/tag/:tag', name: 'blogTag', component: () => import('../views/BlogTagView.vue') },
  { path: '/blog/bookmarks', name: 'blogBookmarks', component: () => import('../views/BlogBookmarksView.vue') },
  { path: '/blog/my', name: 'blogMy', component: () => import('../views/BlogDraftsView.vue') },
  { path: '/blog/:id', name: 'blogDetail', component: () => import('../views/BlogDetailView.vue') },
  { path: '/stock', name: 'stock', component: () => import('../views/StockView.vue') },
  { path: '/competition', name: 'competition', component: () => import('../views/ArenaView.vue') },
  { path: '/task', name: 'task', component: () => import('../views/TaskView.vue') },
  { path: '/coin-records', name: 'coinRecords', component: () => import('../views/CoinRecordsView.vue') },
  { path: '/announcement', name: 'announcement', component: () => import('../views/AnnouncementView.vue') },
  
  { path: '/message', name: 'message', component: () => import('../views/MessageView.vue') },
  { path: '/blacklist', name: 'blacklist', component: () => import('../views/BlacklistView.vue') },
  { path: '/mention', name: 'mention', component: () => import('../views/MentionView.vue') },

  // 管理后台
  {
    path: '/admin',
    component: () => import('../views/admin/AdminView.vue'),
    children: [
      { path: '', name: 'adminDashboard', component: () => import('../views/admin/AdminDashboard.vue') },
      { path: 'users', name: 'adminUsers', component: () => import('../views/admin/AdminPages.vue') },
      { path: 'posts', name: 'adminPosts', component: () => import('../views/admin/AdminPages.vue') },
      { path: 'blogs', name: 'adminBlogs', component: () => import('../views/admin/AdminPages.vue') },
      { path: 'games', name: 'adminGames', component: () => import('../views/admin/AdminPages.vue') },
      { path: 'competitions', name: 'adminCompetitions', component: () => import('../views/admin/AdminPages.vue') },
      { path: 'announcements', name: 'adminAnnouncements', component: () => import('../views/admin/AdminPages.vue') },
      { path: 'stock-data', name: 'adminStockData', component: () => import('../views/admin/StockDataManage.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    return { top: 0 }
  }
})

router.beforeEach((to, from) => {
  const token = localStorage.getItem('cute_token') || localStorage.getItem('token')
  const authRequiredPaths = ['/profile', '/user/home', '/user/list', '/coin-records', '/message', '/blacklist', '/mention', '/blog/write', '/blog/edit', '/blog/bookmarks', '/blog/my', '/task']
  
  if (authRequiredPaths.some(path => to.path.startsWith(path)) && !token) {
    return '/login'
  }
  if (to.path.startsWith('/admin') && !token) {
    return '/login'
  }
  if (to.path.startsWith('/admin') && token) {
    const userStore = useUserStore()
    if (!userStore.isLoggedIn || userStore.userInfo?.role !== 1) {
      return '/'
    }
  }
  return true
})

export default router
