<template>
  <div class="blog-container">
    <div class="blog-header">
      <div class="header-content">
        <h1>博客文章 📝</h1>
        <p>记录你的游戏心得、技术分享与生活感悟</p>
      </div>
      <div class="header-actions">
        <a href="/api/blog/rss" target="_blank" class="btn-rss" title="RSS订阅">📡 RSS</a>
        <button class="btn-write" v-if="userStore.isLoggedIn" @click="$router.push('/blog/write')">
          ✍️ 写博客
        </button>
      </div>
    </div>

    <div class="blog-layout">
      <div class="blog-main">
        <div class="filter-bar">
          <div class="search-box">
            <input v-model="keyword" placeholder="搜索博客..." @keyup.enter="loadBlogs" class="search-input" />
            <button class="search-btn" @click="loadBlogs">🔍</button>
          </div>
          <div class="category-tabs">
            <span class="tab-item" :class="{ active: !selectedCategory }" @click="selectCategory(null)">全部</span>
            <span v-for="cat in categories" :key="cat" class="tab-item" :class="{ active: selectedCategory === cat }" @click="selectCategory(cat)">{{ cat }}</span>
          </div>
        </div>

        <div class="blog-list" v-if="blogs.length > 0">
          <BlogCard v-for="blog in blogs" :key="blog.id" :blog="blog" @navigate="(blog) => $router.push(`/blog/${blog.id}`)" @click-tag="filterByTag" />
        </div>

        <div v-else class="empty-blog">
          <span class="empty-icon">📖</span>
          <p>还没有博客文章，快来写第一篇吧~</p>
        </div>

        <div class="pagination" v-if="totalPages > 1">
          <button class="page-btn" :disabled="currentPage <= 1" @click="changePage(currentPage - 1)">上一页</button>
          <span class="page-info">{{ currentPage }} / {{ totalPages }}</span>
          <button class="page-btn" :disabled="currentPage >= totalPages" @click="changePage(currentPage + 1)">下一页</button>
        </div>
      </div>

      <div class="blog-sidebar">
        <div class="side-widget user-widget" v-if="userStore.isLoggedIn">
          <div class="w-avatar" v-if="userStore.userInfo.avatar">
            <img :src="getFullUrl(userStore.userInfo.avatar)" alt="头像" class="avatar-img" />
          </div>
          <div class="w-avatar" v-else>🐱</div>
          <h3 class="clickable-name" @click="goUserProfile(userStore.userInfo.id)">
            {{ userStore.userInfo.nickname || userStore.userInfo.username }}
          </h3>
          <div class="user-btns">
            <button class="btn-my-blogs" @click="$router.push('/blog/my')">我的博客</button>
            <button class="btn-my-blogs btn-bookmarks" @click="$router.push('/blog/bookmarks')">我的收藏</button>
          </div>
        </div>

        <div class="side-widget hot-widget">
          <h3>🔥 热门博客</h3>
          <div class="hot-list">
            <div class="hot-item" v-for="(blog, idx) in hotBlogs" :key="blog.id" @click="$router.push(`/blog/${blog.id}`)">
              <span class="hot-rank" :class="{ 'top3': idx < 3 }">{{ idx + 1 }}</span>
              <span class="hot-title">{{ blog.title }}</span>
            </div>
          </div>
        </div>

        <div class="side-widget tags-widget" v-if="allTags.length > 0">
          <h3>🏷️ 标签云</h3>
          <div class="tag-cloud">
            <span class="cloud-tag" v-for="tag in allTags" :key="tag" @click="filterByTag(tag)">{{ tag }}</span>
          </div>
        </div>

        <div class="side-widget notice-widget">
          <h3>📋 写作指南</h3>
          <ul>
            <li>✍️ 分享你的游戏攻略与心得</li>
            <li>🎮 记录精彩的游戏瞬间</li>
            <li>💡 技术分享与创意灵感</li>
            <li>🌟 优质内容将获得更多关注</li>
          </ul>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUserStore } from '../stores/user'
import request from '../utils/request'
import { useRouter } from 'vue-router'
import { getFullUrl } from '../utils/url'
import { ElMessage } from 'element-plus'
import BlogCard from '../components/BlogCard.vue'

const router = useRouter()
const userStore = useUserStore()

const blogs = ref([])
const keyword = ref('')
const selectedCategory = ref(null)
const currentPage = ref(1)
const totalPages = ref(1)
const total = ref(0)
const pageSize = 10
const hotBlogs = ref([])
const allTags = ref([])

const categories = ['游戏攻略', '技术分享', '生活随笔', '创意灵感', '金融股票']

const goUserProfile = (userId) => {
  if (!userId) return
  router.push(`/user/profile/${userId}`)
}

const loadBlogs = async () => {
  try {
    const params = { page: currentPage.value, size: pageSize }
    if (selectedCategory.value) params.category = selectedCategory.value
    if (keyword.value.trim()) params.keyword = keyword.value.trim()

    const res = await request.get('/api/blog/list', { params })
    blogs.value = res?.records || []
    total.value = res?.total || 0
    totalPages.value = res?.pages || 1
  } catch (err) {
    ElMessage.error(err.message || '加载博客失败')
  }
}

const loadHotBlogs = async () => {
  try {
    const res = await request.get('/api/blog/hot', { params: { limit: 8 } })
    hotBlogs.value = res || []
  } catch (err) { /* hot blogs are non-critical */ }
}

const loadAllTags = async () => {
  try {
    const res = await request.get('/api/blog/tags')
    allTags.value = res || []
  } catch (err) { /* tags are non-critical */ }
}

const selectCategory = (cat) => {
  selectedCategory.value = cat
  currentPage.value = 1
  loadBlogs()
}

const filterByTag = (tag) => {
  router.push(`/blog/tag/${encodeURIComponent(tag)}`)
}

const changePage = (page) => {
  currentPage.value = page
  loadBlogs()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  loadBlogs()
  loadHotBlogs()
  loadAllTags()
})
</script>

<style scoped>
.blog-container { max-width: 1100px; margin: 0 auto; padding: 20px; color: #5c4b4d; }
.clickable-name { cursor: pointer; transition: 0.2s; }
.clickable-name:hover { color: #ff85a1; }

.blog-header {
  background: linear-gradient(135deg, #FFB6C1 0%, #FFD1DC 100%);
  border-radius: 20px; padding: 40px 50px;
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px;
}
.header-content h1 { font-size: 2.2rem; margin: 0 0 10px 0; color: #5c4b4d; font-weight: 900; }
.header-content p { margin: 0; color: #7d6a6c; font-size: 1.1rem; }
.header-actions { display: flex; gap: 12px; align-items: center; }
.btn-rss {
  background: white; color: #ff85a1; border: none; padding: 12px 20px;
  border-radius: 25px; font-weight: bold; cursor: pointer; font-size: 0.9rem;
  transition: 0.3s; box-shadow: 0 4px 15px rgba(0,0,0,0.1); text-decoration: none;
}
.btn-rss:hover { transform: translateY(-2px); box-shadow: 0 6px 20px rgba(0,0,0,0.15); }
.btn-write {
  background: white; color: #ff85a1; border: none; padding: 12px 28px;
  border-radius: 25px; font-weight: bold; cursor: pointer; font-size: 1rem;
  transition: 0.3s; box-shadow: 0 4px 15px rgba(0,0,0,0.1);
}
.btn-write:hover { transform: translateY(-2px); box-shadow: 0 6px 20px rgba(0,0,0,0.15); }

.blog-layout { display: grid; grid-template-columns: 1fr 300px; gap: 30px; }
.blog-main { display: flex; flex-direction: column; gap: 20px; }

.filter-bar { background: white; border-radius: 20px; padding: 20px 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.search-box { display: flex; gap: 10px; margin-bottom: 15px; }
.search-input {
  flex: 1; border: 1px solid #f0f0f0; border-radius: 25px; padding: 10px 20px;
  font-size: 0.95rem; outline: none; background: #fafafa; transition: 0.3s;
}
.search-input:focus { border-color: #ffb6c1; background: white; box-shadow: 0 0 0 3px rgba(255,182,193,0.2); }
.search-btn {
  background: #ff85a1; color: white; border: none; width: 44px; height: 44px;
  border-radius: 50%; cursor: pointer; font-size: 1.1rem; transition: 0.3s;
}
.search-btn:hover { background: #ff6b8e; }

.category-tabs { display: flex; gap: 10px; flex-wrap: wrap; }
.tab-item {
  padding: 6px 16px; border-radius: 20px; font-size: 0.9rem; cursor: pointer;
  background: #f5f5f5; color: #8c7b7d; transition: 0.3s;
}
.tab-item:hover { background: #fff0f3; color: #ff85a1; }
.tab-item.active { background: #ff85a1; color: white; }

.blog-list { display: flex; flex-direction: column; gap: 20px; }
.blog-card {
  background: white; border-radius: 20px; overflow: hidden;
  box-shadow: 0 4px 15px rgba(0,0,0,0.02); cursor: pointer; transition: 0.3s;
  display: flex; position: relative;
}
.blog-card:hover { transform: translateY(-3px); box-shadow: 0 8px 25px rgba(255,133,161,0.12); }
.blog-card.is-top { border: 2px solid #ff85a1; }
.top-badge {
  position: absolute; top: 12px; right: 12px; background: #ff85a1; color: white;
  padding: 2px 10px; border-radius: 10px; font-size: 0.75rem; font-weight: bold; z-index: 1;
}
.blog-cover { width: 220px; min-height: 180px; flex-shrink: 0; overflow: hidden; }
.blog-cover img { width: 100%; height: 100%; object-fit: cover; transition: 0.3s; }
.blog-card:hover .blog-cover img { transform: scale(1.05); }
.blog-info { flex: 1; padding: 20px 25px; display: flex; flex-direction: column; }
.blog-info.no-cover { padding: 25px; }
.blog-title {
  font-size: 1.2rem; font-weight: 700; color: #5c4b4d; margin: 0 0 10px 0;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.blog-summary {
  font-size: 0.9rem; color: #8c7b7d; line-height: 1.6; margin: 0 0 12px 0; flex: 1;
  display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden;
}
.blog-tags { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 12px; }
.tag {
  background: #FFF0F3; color: #ff85a1; padding: 3px 10px; border-radius: 12px;
  font-size: 0.8rem; cursor: pointer; transition: 0.2s;
}
.tag:hover { background: #ff85a1; color: white; }
.blog-meta { display: flex; justify-content: space-between; align-items: center; font-size: 0.85rem; color: #bbaaaa; }
.meta-left { display: flex; align-items: center; gap: 15px; }
.author-info { display: flex; align-items: center; gap: 6px; cursor: pointer; }
.author-avatar {
  width: 24px; height: 24px; background: #FFF0F3; border-radius: 50%;
  display: flex; justify-content: center; align-items: center; font-size: 0.8rem; overflow: hidden;
}
.avatar-img { width: 100%; height: 100%; border-radius: 50%; object-fit: cover; }
.author-name { font-weight: 500; color: #5c4b4d; }
.author-info:hover .author-name { color: #ff85a1; }
.meta-right { display: flex; gap: 12px; }
.meta-item { display: flex; align-items: center; gap: 4px; }
.meta-item.time { font-size: 0.8rem; }

.empty-blog { text-align: center; padding: 60px 0; color: #bbaaaa; }
.empty-icon { font-size: 4rem; display: block; margin-bottom: 15px; }

.pagination { display: flex; justify-content: center; align-items: center; gap: 20px; padding: 20px 0; }
.page-btn {
  background: white; border: 1px solid #f0f0f0; padding: 8px 20px; border-radius: 20px;
  cursor: pointer; color: #5c4b4d; transition: 0.3s;
}
.page-btn:hover:not(:disabled) { border-color: #ff85a1; color: #ff85a1; }
.page-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.page-info { color: #8c7b7d; font-size: 0.95rem; }

.blog-sidebar { display: flex; flex-direction: column; gap: 20px; }
.side-widget { background: white; border-radius: 20px; padding: 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.side-widget h3 { margin: 0 0 15px 0; font-size: 1.1rem; color: #5c4b4d; border-bottom: 1px dashed #f0f0f0; padding-bottom: 10px; }
.user-widget { text-align: center; }
.w-avatar {
  width: 70px; height: 70px; background: #FFF0F3; border-radius: 50%;
  display: flex; justify-content: center; align-items: center; font-size: 2rem;
  margin: 0 auto 15px auto; overflow: hidden;
}
.user-btns { display: flex; gap: 8px; justify-content: center; }
.btn-my-blogs {
  background: #ff85a1; color: white; border: none; padding: 8px 16px;
  border-radius: 20px; cursor: pointer; font-weight: bold; transition: 0.3s; font-size: 0.85rem;
}
.btn-my-blogs:hover { background: #ff6b8e; }
.btn-bookmarks { background: #ffb6c1; }

.hot-list { display: flex; flex-direction: column; gap: 10px; }
.hot-item { display: flex; align-items: center; gap: 10px; cursor: pointer; padding: 6px 0; transition: 0.2s; }
.hot-item:hover .hot-title { color: #ff85a1; }
.hot-rank {
  width: 22px; height: 22px; border-radius: 6px; background: #f0f0f0;
  display: flex; justify-content: center; align-items: center; font-size: 0.75rem;
  font-weight: bold; color: #8c7b7d; flex-shrink: 0;
}
.hot-rank.top3 { background: #ff85a1; color: white; }
.hot-title {
  font-size: 0.88rem; color: #5c4b4d; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.tag-cloud { display: flex; flex-wrap: wrap; gap: 8px; }
.cloud-tag {
  background: #FFF0F3; color: #ff85a1; padding: 4px 12px; border-radius: 14px;
  font-size: 0.82rem; cursor: pointer; transition: 0.2s;
}
.cloud-tag:hover { background: #ff85a1; color: white; }

.notice-widget ul { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 12px; font-size: 0.95rem; color: #7d6a6c; }

:root[data-theme="dark"] .blog-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-header { background: linear-gradient(135deg, #2a1a3e 0%, #3a2545 100%); }
:root[data-theme="dark"] .header-content h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .header-content p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-write { background: var(--cute-bg-card); color: var(--cute-primary); }
:root[data-theme="dark"] .btn-rss { background: var(--cute-bg-card); color: var(--cute-primary); }
:root[data-theme="dark"] .filter-bar { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .search-input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .search-input:focus { background: var(--cute-hover-bg); border-color: var(--cute-primary); }
:root[data-theme="dark"] .tab-item { background: var(--cute-hover-bg); color: var(--cute-text-sub); }
:root[data-theme="dark"] .tab-item:hover { background: var(--cute-tag-bg); color: var(--cute-primary); }
:root[data-theme="dark"] .tab-item.active { background: var(--cute-primary); color: white; }
:root[data-theme="dark"] .blog-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .blog-card.is-top { border-color: var(--cute-primary); }
:root[data-theme="dark"] .blog-card:hover { box-shadow: var(--cute-shadow-hover); }
:root[data-theme="dark"] .blog-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-summary { color: var(--cute-text-sub); }
:root[data-theme="dark"] .tag { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .author-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-meta { color: var(--cute-text-sub); }
:root[data-theme="dark"] .empty-blog { color: var(--cute-text-sub); }
:root[data-theme="dark"] .page-btn { background: var(--cute-bg-card); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .side-widget { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .w-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .side-widget h3 { color: var(--cute-text-main); border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .notice-widget ul { color: var(--cute-text-sub); }
:root[data-theme="dark"] .hot-rank { background: var(--cute-hover-bg); color: var(--cute-text-sub); }
:root[data-theme="dark"] .hot-rank.top3 { background: var(--cute-primary); color: white; }
:root[data-theme="dark"] .hot-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .cloud-tag { background: var(--cute-tag-bg); }
</style>
