<template>
  <div class="drafts-container">
    <div class="drafts-header">
      <button class="btn-back" @click="$router.push('/blog')">← 返回博客</button>
      <h1>📝 我的博客</h1>
      <div class="tab-bar">
        <span class="tab-item" :class="{ active: statusFilter === null }" @click="switchStatus(null)">全部</span>
        <span class="tab-item" :class="{ active: statusFilter === 1 }" @click="switchStatus(1)">已发布</span>
        <span class="tab-item" :class="{ active: statusFilter === 0 }" @click="switchStatus(0)">草稿箱</span>
      </div>
    </div>

    <div class="blog-list" v-if="blogs.length > 0">
      <BlogCard v-for="blog in blogs" :key="blog.id" :blog="blog" :show-top-badge="false" :show-status="true" :show-actions="true" @navigate="handleClick" @publish="publishBlog" @delete="deleteBlog" />
    </div>

    <div v-else class="empty-state">
      <span class="empty-icon">{{ statusFilter === 0 ? '📝' : '📖' }}</span>
      <p>{{ statusFilter === 0 ? '暂无草稿' : statusFilter === 1 ? '暂无已发布博客' : '暂无博客' }}</p>
      <button class="btn-write" @click="$router.push('/blog/write')">✍️ 写博客</button>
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
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import BlogCard from '../components/BlogCard.vue'

const router = useRouter()

const blogs = ref([])
const currentPage = ref(1)
const totalPages = ref(1)
const total = ref(0)
const pageSize = 10
const statusFilter = ref(null)

const loadBlogs = async () => {
  try {
    const params = { page: currentPage.value, size: pageSize }
    if (statusFilter.value !== null) params.status = statusFilter.value
    const res = await request.get('/api/blog/my-list', { params })
    blogs.value = res?.records || []
    total.value = res?.total || 0
    totalPages.value = res?.pages || 1
  } catch (err) {
    ElMessage.error(err.message || '加载失败')
  }
}

const switchStatus = (status) => {
  statusFilter.value = status
  currentPage.value = 1
  loadBlogs()
}

const handleClick = (blog) => {
  if (blog.status === 1) {
    router.push(`/blog/${blog.id}`)
  } else {
    router.push(`/blog/edit/${blog.id}`)
  }
}

const publishBlog = async (blog) => {
  try {
    await request.put(`/api/blog/update/${blog.id}`, { status: 1 })
    ElMessage.success('博客已发布')
    await loadBlogs()
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '发布失败'))
  }
}

const deleteBlog = async (blog) => {
  try {
    await ElMessageBox.confirm('确定要删除这篇博客吗？此操作不可恢复', '提示', { type: 'warning' })
    await request.delete(`/api/blog/${blog.id}`)
    ElMessage.success('博客已删除')
    await loadBlogs()
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
    }
  }
}

const changePage = (page) => {
  currentPage.value = page
  loadBlogs()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  loadBlogs()
})
</script>

<style scoped>
.drafts-container { max-width: 900px; margin: 0 auto; padding: 20px; color: #5c4b4d; }

.drafts-header {
  background: linear-gradient(135deg, #E8D5F5 0%, #F0E0F8 100%);
  border-radius: 20px; padding: 35px 40px; margin-bottom: 30px;
}
.drafts-header h1 { font-size: 1.8rem; margin: 10px 0 15px; color: #5c4b4d; font-weight: 900; }
.btn-back {
  background: rgba(255,255,255,0.7); color: #5c4b4d; border: none; padding: 6px 16px;
  border-radius: 20px; cursor: pointer; font-size: 0.9rem; transition: 0.3s;
}
.btn-back:hover { background: white; }

.tab-bar { display: flex; gap: 10px; }
.tab-item {
  padding: 6px 18px; border-radius: 20px; font-size: 0.9rem; cursor: pointer;
  background: rgba(255,255,255,0.5); color: #7d6a6c; transition: 0.3s;
}
.tab-item:hover { background: rgba(255,255,255,0.8); }
.tab-item.active { background: white; color: #5c4b4d; font-weight: 600; box-shadow: 0 2px 8px rgba(0,0,0,0.08); }

.blog-list { display: flex; flex-direction: column; gap: 20px; }
.blog-card {
  background: white; border-radius: 20px; overflow: hidden;
  box-shadow: 0 4px 15px rgba(0,0,0,0.02); cursor: pointer; transition: 0.3s;
  display: flex; position: relative;
}
.blog-card:hover { transform: translateY(-3px); box-shadow: 0 8px 25px rgba(255,133,161,0.12); }
.status-badge {
  position: absolute; top: 12px; right: 12px; padding: 3px 10px;
  border-radius: 10px; font-size: 0.75rem; font-weight: bold; z-index: 1;
}
.status-badge.published { background: #e8f5e9; color: #4caf50; }
.status-badge.draft { background: #fff3e0; color: #ff9800; }
.blog-cover { width: 180px; min-height: 160px; flex-shrink: 0; overflow: hidden; }
.blog-cover img { width: 100%; height: 100%; object-fit: cover; }
.blog-info { flex: 1; padding: 20px 25px; display: flex; flex-direction: column; }
.blog-info.no-cover { padding: 25px; }
.blog-title {
  font-size: 1.15rem; font-weight: 700; color: #5c4b4d; margin: 0 0 8px 0;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  padding-right: 80px;
}
.blog-summary {
  font-size: 0.88rem; color: #8c7b7d; line-height: 1.6; margin: 0 0 12px 0; flex: 1;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.blog-meta { display: flex; justify-content: space-between; align-items: center; font-size: 0.82rem; color: #bbaaaa; margin-bottom: 10px; }
.meta-left { display: flex; gap: 12px; }
.meta-right { display: flex; gap: 8px; }
.meta-item { display: flex; align-items: center; gap: 4px; }

.blog-actions-row { display: flex; gap: 8px; }
.btn-action {
  border: none; padding: 5px 14px; border-radius: 15px; cursor: pointer;
  font-size: 0.8rem; transition: 0.2s;
}
.btn-edit { background: #f5f5f5; color: #5c4b4d; }
.btn-edit:hover { background: #eee; }
.btn-publish { background: #e8f5e9; color: #4caf50; }
.btn-publish:hover { background: #c8e6c9; }
.btn-delete { background: none; color: #ff6b8e; border: 1px solid #ffcdd2; }
.btn-delete:hover { background: #fff0f3; }

.empty-state { text-align: center; padding: 80px 0; color: #bbaaaa; }
.empty-icon { font-size: 4rem; display: block; margin-bottom: 15px; }
.empty-state p { margin: 0 0 20px; }
.btn-write {
  background: #ff85a1; color: white; border: none; padding: 10px 24px;
  border-radius: 20px; cursor: pointer; font-weight: bold; transition: 0.3s;
}
.btn-write:hover { background: #ff6b8e; }

.pagination { display: flex; justify-content: center; align-items: center; gap: 20px; padding: 20px 0; }
.page-btn {
  background: white; border: 1px solid #f0f0f0; padding: 8px 20px; border-radius: 20px;
  cursor: pointer; color: #5c4b4d; transition: 0.3s;
}
.page-btn:hover:not(:disabled) { border-color: #ff85a1; color: #ff85a1; }
.page-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.page-info { color: #8c7b7d; font-size: 0.95rem; }

:root[data-theme="dark"] .drafts-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .drafts-header { background: linear-gradient(135deg, #2a1a3e 0%, #3a2545 100%); }
:root[data-theme="dark"] .drafts-header h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-back { background: var(--cute-bg-card); color: var(--cute-text-main); }
:root[data-theme="dark"] .tab-item { background: var(--cute-hover-bg); color: var(--cute-text-sub); }
:root[data-theme="dark"] .tab-item.active { background: var(--cute-bg-card); color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .blog-title { color: var(--cute-text-main); }
:root[data-theme="dark"] .blog-summary { color: var(--cute-text-sub); }
:root[data-theme="dark"] .blog-meta { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-edit { background: var(--cute-input-bg); color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-delete { border-color: var(--cute-primary); color: var(--cute-primary); }
:root[data-theme="dark"] .btn-delete:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .empty-state { color: var(--cute-text-sub); }
:root[data-theme="dark"] .page-btn { background: var(--cute-bg-card); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .status-badge.published { background: #1a3a1a; color: #81c784; }
:root[data-theme="dark"] .status-badge.draft { background: #3a2a1a; color: #ffb74d; }
</style>
