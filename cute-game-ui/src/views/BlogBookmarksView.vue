<template>
  <div class="bookmarks-container">
    <div class="bookmarks-header">
      <button class="btn-back" @click="$router.push('/blog')">← 返回博客</button>
      <h1>⭐ 我的收藏</h1>
      <p>共收藏 {{ total }} 篇博客</p>
    </div>

    <div class="blog-list" v-if="blogs.length > 0">
      <BlogCard v-for="blog in blogs" :key="blog.id" :blog="blog" :show-top-badge="false" :show-remove-bookmark="true" @navigate="(blog) => $router.push(`/blog/${blog.id}`)" @remove-bookmark="removeBookmark" />
    </div>

    <div v-else class="empty-state">
      <span class="empty-icon">⭐</span>
      <p>还没有收藏任何博客</p>
      <button class="btn-go-browse" @click="$router.push('/blog')">去浏览博客</button>
    </div>

    <div class="pagination" v-if="totalPages > 1">
      <button class="page-btn" :disabled="currentPage <= 1" @click="changePage(currentPage - 1)">上一页</button>
      <span class="page-info">{{ currentPage }} / {{ totalPages }}</span>
      <button class="page-btn" :disabled="currentPage >= totalPages" @click="changePage(currentPage + 1)">下一页</button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import BlogCard from '../components/BlogCard.vue'

const blogs = ref([])
const currentPage = ref(1)
const totalPages = ref(1)
const total = ref(0)
const pageSize = 10

const loadBookmarks = async () => {
  try {
    const res = await request.get('/api/blog/bookmarks', {
      params: { page: currentPage.value, size: pageSize }
    })
    blogs.value = res?.records || []
    total.value = res?.total || 0
    totalPages.value = res?.pages || 1
  } catch (err) {
    ElMessage.error(err.message || '加载失败')
  }
}

const removeBookmark = async (blog) => {
  try {
    await request.post('/api/blog/bookmark/remove', null, { params: { blogId: blog.id } })
    ElMessage.success('已取消收藏')
    await loadBookmarks()
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
}

const changePage = (page) => {
  currentPage.value = page
  loadBookmarks()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  loadBookmarks()
})
</script>

<style scoped>
.bookmarks-container { max-width: 900px; margin: 0 auto; padding: 20px; color: #5c4b4d; }

.bookmarks-header {
  background: linear-gradient(135deg, #FFD1DC 0%, #FFE4E9 100%);
  border-radius: 20px; padding: 35px 40px; margin-bottom: 30px;
}
.bookmarks-header h1 { font-size: 1.8rem; margin: 10px 0 8px; color: #5c4b4d; font-weight: 900; }
.bookmarks-header p { margin: 0; color: #7d6a6c; font-size: 1rem; }
.btn-back {
  background: rgba(255,255,255,0.7); color: #5c4b4d; border: none; padding: 6px 16px;
  border-radius: 20px; cursor: pointer; font-size: 0.9rem; transition: 0.3s;
}
.btn-back:hover { background: white; }

.blog-list { display: flex; flex-direction: column; gap: 20px; }
.blog-card {
  background: white; border-radius: 20px; overflow: hidden;
  box-shadow: 0 4px 15px rgba(0,0,0,0.02); cursor: pointer; transition: 0.3s;
  display: flex;
}
.blog-card:hover { transform: translateY(-3px); box-shadow: 0 8px 25px rgba(255,133,161,0.12); }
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
.meta-right { display: flex; gap: 12px; align-items: center; }
.meta-item { display: flex; align-items: center; gap: 4px; }
.btn-remove-bookmark {
  background: none; border: 1px solid #ffb6c1; color: #ff85a1; padding: 4px 12px;
  border-radius: 15px; cursor: pointer; font-size: 0.8rem; transition: 0.2s;
}
.btn-remove-bookmark:hover { background: #fff0f3; }

.empty-state { text-align: center; padding: 80px 0; color: #bbaaaa; }
.empty-icon { font-size: 4rem; display: block; margin-bottom: 15px; }
.empty-state p { margin: 0 0 20px; }
.btn-go-browse {
  background: #ff85a1; color: white; border: none; padding: 10px 24px;
  border-radius: 20px; cursor: pointer; font-weight: bold; transition: 0.3s;
}
.btn-go-browse:hover { background: #ff6b8e; }

.pagination { display: flex; justify-content: center; align-items: center; gap: 20px; padding: 20px 0; }
.page-btn {
  background: white; border: 1px solid #f0f0f0; padding: 8px 20px; border-radius: 20px;
  cursor: pointer; color: #5c4b4d; transition: 0.3s;
}
.page-btn:hover:not(:disabled) { border-color: #ff85a1; color: #ff85a1; }
.page-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.page-info { color: #8c7b7d; font-size: 0.95rem; }

:root[data-theme="dark"] .bookmarks-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .bookmarks-header { background: linear-gradient(135deg, #2a1a3e 0%, #3a2545 100%); }
:root[data-theme="dark"] .bookmarks-header h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .bookmarks-header p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-back { background: var(--cute-bg-card); color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .blog-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-summary { color: var(--cute-text-sub); }
:root[data-theme="dark"] .author-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-meta { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-remove-bookmark { border-color: var(--cute-primary); color: var(--cute-primary); }
:root[data-theme="dark"] .btn-remove-bookmark:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .empty-state { color: var(--cute-text-sub); }
:root[data-theme="dark"] .page-btn { background: var(--cute-bg-card); border-color: var(--cute-border); color: var(--cute-text-main); }
</style>
