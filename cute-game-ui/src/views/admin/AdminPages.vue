<template>
  <div class="admin-pages">
    <!-- ==================== 用户管理 ==================== -->
    <div v-if="activeTab === 'users'" class="panel">
      <div class="panel-toolbar">
        <el-input v-model="userSearch" placeholder="搜索用户名 / 昵称" prefix-icon="Search" clearable style="width: 280px;" @clear="loadUsers" @keyup.enter="loadUsers" />
        <el-button type="primary" @click="loadUsers">搜索</el-button>
      </div>
      <el-table :data="userList" stripe border style="width: 100%;" v-loading="loading" empty-text="暂无用户数据">
        <el-table-column prop="id" label="UID" width="80" align="center" />
        <el-table-column label="头像" width="70" align="center">
          <template #default="{ row }">
            <img v-if="row.avatar" :src="getFullUrl(row.avatar)" style="width: 36px; height: 36px; border-radius: 50%; object-fit: cover;" />
            <span v-else style="font-size: 1.4rem;">🐱</span>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="用户名" width="130" />
        <el-table-column prop="nickname" label="昵称" width="130">
          <template #default="{ row }">{{ row.nickname || '未设置' }}</template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180">
          <template #default="{ row }">{{ row.email || '-' }}</template>
        </el-table-column>
        <el-table-column prop="coins" label="金币" width="90" align="center">
          <template #default="{ row }">
            <span style="color: #f5a623; font-weight: bold;">{{ row.coins || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.role === 1" type="danger" size="small">管理员</el-tag>
            <el-tag v-else type="info" size="small">用户</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small" effect="dark">
              {{ row.status === 1 ? '正常' : '封禁' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="170">
          <template #default="{ row }">{{ row.createdAt }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" round @click="openUserEditDialog(row)">编辑</el-button>
            <el-button
              v-if="row.role !== 1"
              :type="row.status === 1 ? 'danger' : 'success'"
              size="small"
              round
              @click="toggleUserStatus(row)"
            >
              {{ row.status === 1 ? '封禁' : '解封' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-wrap">
        <el-pagination v-model:current-page="userPage" :page-size="userPageSize" :total="userTotal" layout="total, prev, pager, next" @current-change="loadUsers" />
      </div>

      <!-- 编辑用户弹窗 -->
      <el-dialog v-model="userEditVisible" title="编辑用户资料" width="520px" destroy-on-close>
        <el-form :model="userEditForm" label-width="80px" label-position="top">
          <el-form-item label="UID"><el-input :value="userEditForm.id" disabled /></el-form-item>
          <el-form-item label="用户名"><el-input :value="userEditForm.username" disabled /></el-form-item>
          <el-form-item label="昵称"><el-input v-model="userEditForm.nickname" placeholder="修改昵称" /></el-form-item>
          <el-form-item label="邮箱"><el-input v-model="userEditForm.email" placeholder="修改邮箱" /></el-form-item>
          <el-form-item label="金币"><el-input-number v-model="userEditForm.coins" :min="0" :max="999999" /></el-form-item>
          <el-form-item label="角色">
            <el-radio-group v-model="userEditForm.role">
              <el-radio :value="0">普通用户</el-radio>
              <el-radio :value="1">管理员</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="userEditForm.status">
              <el-radio :value="1">正常</el-radio>
              <el-radio :value="0">封禁</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="userEditVisible = false">取消</el-button>
          <el-button type="primary" @click="saveUserEdit" :loading="submitting">保存修改</el-button>
        </template>
      </el-dialog>
    </div>

    <!-- ==================== 内容管理 ==================== -->
    <div v-if="activeTab === 'posts'" class="panel">
      <div class="panel-toolbar">
        <el-input v-model="postSearch" placeholder="搜索动态内容" clearable style="width: 280px;" @clear="loadPosts" @keyup.enter="loadPosts" />
        <el-button type="primary" @click="loadPosts">搜索</el-button>
      </div>
      <el-table :data="postList" stripe border style="width: 100%;" v-loading="loading" empty-text="暂无动态数据">
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="userId" label="用户ID" width="80" align="center" />
        <el-table-column prop="title" label="标题" width="160">
          <template #default="{ row }">{{ row.title || '无标题' }}</template>
        </el-table-column>
        <el-table-column prop="content" label="内容" min-width="280" show-overflow-tooltip />
        <el-table-column prop="likeCount" label="点赞" width="80" align="center">
          <template #default="{ row }">{{ row.likeCount || 0 }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="发布时间" width="170" />
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-popconfirm title="确定删除这条违规动态吗？" @confirm="deletePost(row.id)">
              <template #reference>
                <el-button type="danger" size="small" round>删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-wrap">
        <el-pagination v-model:current-page="postPage" :page-size="postPageSize" :total="postTotal" layout="total, prev, pager, next" @current-change="loadPosts" />
      </div>
    </div>

    <!-- ==================== 博客管理 ==================== -->
    <div v-if="activeTab === 'blogs'" class="panel">
      <div class="panel-toolbar">
        <el-input v-model="blogSearch" placeholder="搜索博客标题" clearable style="width: 280px;" @clear="loadBlogs" @keyup.enter="loadBlogs" />
        <el-select v-model="blogStatusFilter" placeholder="状态筛选" clearable style="width: 140px;" @change="loadBlogs">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
        </el-select>
        <el-button type="primary" @click="loadBlogs">搜索</el-button>
      </div>
      <el-table :data="blogList" stripe border style="width: 100%;" v-loading="loading" empty-text="暂无博客数据">
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="userId" label="作者ID" width="80" align="center" />
        <el-table-column prop="title" label="标题" width="200" show-overflow-tooltip />
        <el-table-column prop="category" label="分类" width="100">
          <template #default="{ row }">{{ row.category || '-' }}</template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览" width="80" align="center">
          <template #default="{ row }">{{ row.viewCount || 0 }}</template>
        </el-table-column>
        <el-table-column prop="likeCount" label="点赞" width="80" align="center">
          <template #default="{ row }">{{ row.likeCount || 0 }}</template>
        </el-table-column>
        <el-table-column prop="shareCount" label="分享" width="80" align="center">
          <template #default="{ row }">{{ row.shareCount || 0 }}</template>
        </el-table-column>
        <el-table-column prop="bookmarkCount" label="收藏" width="80" align="center">
          <template #default="{ row }">{{ row.bookmarkCount || 0 }}</template>
        </el-table-column>
        <el-table-column label="置顶" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isTop ? 'danger' : 'info'" size="small">{{ row.isTop ? '置顶' : '普通' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'warning'" size="small">
              {{ row.status === 1 ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="260" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              :type="row.isTop ? 'info' : 'danger'"
              size="small"
              round
              @click="toggleBlogTop(row)"
            >
              {{ row.isTop ? '取消置顶' : '置顶' }}
            </el-button>
            <el-button
              :type="row.status === 1 ? 'warning' : 'success'"
              size="small"
              round
              @click="toggleBlogStatus(row)"
            >
              {{ row.status === 1 ? '下架' : '上架' }}
            </el-button>
            <el-popconfirm title="确定强制删除这篇博客吗？" @confirm="deleteBlog(row.id)">
              <template #reference>
                <el-button type="danger" size="small" round>删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-wrap">
        <el-pagination v-model:current-page="blogPage" :page-size="blogPageSize" :total="blogTotal" layout="total, prev, pager, next" @current-change="loadBlogs" />
      </div>
    </div>

    <!-- ==================== 游戏管理 ==================== -->
    <div v-if="activeTab === 'games'" class="panel">
      <div class="panel-header-row">
        <h2 class="panel-title">游戏列表</h2>
        <el-button type="primary" @click="openGameDialog()">+ 发布新游戏</el-button>
      </div>
      <el-table :data="gameList" stripe border style="width: 100%;" v-loading="loading" empty-text="暂无游戏">
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column label="图标" width="70" align="center">
          <template #default="{ row }">
            <span style="font-size: 1.6rem;">{{ row.icon || '🎮' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="游戏名称" width="150" />
        <el-table-column prop="category" label="分类" width="100">
          <template #default="{ row }">{{ row.category || '-' }}</template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
        <el-table-column prop="playCount" label="游玩次数" width="100" align="center">
          <template #default="{ row }">{{ row.playCount || 0 }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="220" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" round @click="openGameDialog(row)">编辑</el-button>
            <el-popconfirm title="确定删除这个游戏吗？" @confirm="deleteGame(row.id)">
              <template #reference>
                <el-button type="danger" size="small" round>删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <!-- 发布/编辑游戏弹窗 -->
      <el-dialog v-model="gameDialogVisible" :title="gameForm.id ? '编辑游戏' : '发布新游戏'" width="520px" destroy-on-close>
        <el-form :model="gameForm" label-width="80px" label-position="top">
          <el-form-item label="游戏名称"><el-input v-model="gameForm.name" placeholder="如：2048 经典版" /></el-form-item>
          <el-form-item label="游戏图标 (emoji)"><el-input v-model="gameForm.icon" placeholder="如：🎮" /></el-form-item>
          <el-form-item label="游戏分类"><el-input v-model="gameForm.category" placeholder="如：益智、休闲、竞技" /></el-form-item>
          <el-form-item label="游戏描述">
            <el-input v-model="gameForm.description" type="textarea" :rows="3" placeholder="简要描述玩法..." />
          </el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="gameForm.status">
              <el-radio :value="1">上架</el-radio>
              <el-radio :value="0">下架</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="gameDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="saveGame" :loading="submitting">{{ gameForm.id ? '保存修改' : '确认发布' }}</el-button>
        </template>
      </el-dialog>
    </div>

    <!-- ==================== 赛事管理 ==================== -->
    <div v-if="activeTab === 'competitions'" class="panel">
      <div class="panel-header-row">
        <h2 class="panel-title">赛事列表</h2>
        <el-button type="primary" @click="openCompDialog()">+ 发布新赛事</el-button>
      </div>
      <el-table :data="compList" stripe border style="width: 100%;" v-loading="loading" empty-text="暂无赛事">
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="title" label="赛事名称" width="180" />
        <el-table-column prop="description" label="规则描述" min-width="220" show-overflow-tooltip />
        <el-table-column prop="startTime" label="开始时间" width="170" />
        <el-table-column prop="endTime" label="结束时间" width="170" />
        <el-table-column prop="rewardCoins" label="冠军奖励" width="100" align="center">
          <template #default="{ row }">
            <span style="color: #f5a623; font-weight: bold;">💰 {{ row.rewardCoins || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.status === 0" type="info" size="small">未开始</el-tag>
            <el-tag v-else-if="row.status === 1" type="success" size="small">进行中</el-tag>
            <el-tag v-else type="warning" size="small">已结算</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="220" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" round @click="openCompDialog(row)">编辑</el-button>
            <el-popconfirm title="确定删除这个赛事吗？" @confirm="deleteCompetition(row.id)">
              <template #reference>
                <el-button type="danger" size="small" round>删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <!-- 发布/编辑赛事弹窗 -->
      <el-dialog v-model="compDialogVisible" :title="compForm.id ? '编辑赛事' : '发布新赛事'" width="520px" destroy-on-close>
        <el-form :model="compForm" label-width="100px" label-position="top">
          <el-form-item label="赛事名称"><el-input v-model="compForm.title" placeholder="如：新春限时挑战赛" /></el-form-item>
          <el-form-item label="规则描述">
            <el-input v-model="compForm.description" type="textarea" :rows="3" placeholder="描述比赛规则和玩法..." />
          </el-form-item>
          <el-form-item label="开始时间">
            <el-date-picker v-model="compForm.startTime" type="datetime" placeholder="选择开始时间" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="结束时间">
            <el-date-picker v-model="compForm.endTime" type="datetime" placeholder="选择结束时间" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="冠军奖励 (金币)"><el-input-number v-model="compForm.rewardCoins" :min="0" :max="99999" /></el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="compForm.status">
              <el-radio :value="0">未开始</el-radio>
              <el-radio :value="1">进行中</el-radio>
              <el-radio :value="2">已结算</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="compDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="saveCompetition" :loading="submitting">{{ compForm.id ? '保存修改' : '确认发布' }}</el-button>
        </template>
      </el-dialog>
    </div>

    <!-- ==================== 公告管理 ==================== -->
    <div v-if="activeTab === 'announcements'" class="panel">
      <div class="panel-header-row">
        <h2 class="panel-title">公告列表</h2>
        <el-button type="primary" @click="openAnnouncementDialog()">+ 发布公告</el-button>
      </div>
      <el-table :data="announcementList" stripe border style="width: 100%;" v-loading="loading" empty-text="暂无公告">
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="title" label="标题" width="200" />
        <el-table-column prop="content" label="内容" min-width="280" show-overflow-tooltip />
        <el-table-column label="类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.type === 'urgent'" type="danger" size="small">🚨 紧急</el-tag>
            <el-tag v-else-if="row.type === 'event'" type="warning" size="small">🎉 活动</el-tag>
            <el-tag v-else size="small">📢 通知</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="置顶" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.pinned === 1 ? 'success' : 'info'" size="small">
              {{ row.pinned === 1 ? '置顶' : '普通' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="发布时间" width="170" />
        <el-table-column label="操作" width="240" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" round @click="openAnnouncementDialog(row)">编辑</el-button>
            <el-button size="small" round @click="togglePin(row)">{{ row.pinned === 1 ? '取消置顶' : '置顶' }}</el-button>
            <el-popconfirm title="确定删除这条公告吗？" @confirm="deleteAnnouncement(row.id)">
              <template #reference>
                <el-button type="danger" size="small" round>删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <!-- 发布/编辑公告弹窗 -->
      <el-dialog v-model="announcementDialogVisible" :title="announcementForm.id ? '编辑公告' : '发布公告'" width="580px" destroy-on-close>
        <el-form :model="announcementForm" label-width="80px" label-position="top">
          <el-form-item label="公告标题"><el-input v-model="announcementForm.title" placeholder="输入公告标题" /></el-form-item>
          <el-form-item label="公告类型">
            <el-radio-group v-model="announcementForm.type">
              <el-radio value="notice">📢 普通通知</el-radio>
              <el-radio value="urgent">🚨 紧急公告</el-radio>
              <el-radio value="event">🎉 活动公告</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="公告内容">
            <el-input v-model="announcementForm.content" type="textarea" :rows="6" placeholder="输入公告内容，支持换行..." />
          </el-form-item>
          <el-form-item label="是否置顶">
            <el-switch v-model="announcementForm.pinned" :active-value="1" :inactive-value="0" active-text="置顶" inactive-text="普通" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="announcementDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="saveAnnouncement" :loading="submitting">{{ announcementForm.id ? '保存修改' : '确认发布' }}</el-button>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import request from '../../utils/request'
import { ElMessage } from 'element-plus'
import { getFullUrl } from '../../utils/url'

const route = useRoute()
const loading = ref(false)
const submitting = ref(false)

const activeTab = computed(() => {
  const path = route.path
  if (path === '/admin/users') return 'users'
  if (path === '/admin/posts') return 'posts'
  if (path === '/admin/blogs') return 'blogs'
  if (path === '/admin/games') return 'games'
  if (path === '/admin/competitions') return 'competitions'
  if (path === '/admin/announcements') return 'announcements'
  return 'users'
})

// ==================== 用户管理 ====================
const userList = ref([])
const userSearch = ref('')
const userPage = ref(1)
const userPageSize = ref(10)
const userTotal = ref(0)
const userEditVisible = ref(false)
const userEditForm = reactive({ id: null, username: '', nickname: '', email: '', coins: 0, role: 0, status: 1 })

const loadUsers = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/admin/users', { params: { current: userPage.value, size: userPageSize.value } })
    userList.value = res?.records || []
    userTotal.value = res?.total || 0
  } catch (e) { /* 已拦截 */ }
  loading.value = false
}

const openUserEditDialog = (row) => {
  Object.assign(userEditForm, { id: row.id, username: row.username, nickname: row.nickname || '', email: row.email || '', coins: row.coins || 0, role: row.role ?? 0, status: row.status ?? 1 })
  userEditVisible.value = true
}

const saveUserEdit = async () => {
  submitting.value = true
  try {
    const msg = await request.put('/api/admin/user/update', { id: userEditForm.id, nickname: userEditForm.nickname, email: userEditForm.email, coins: userEditForm.coins, role: userEditForm.role, status: userEditForm.status })
    ElMessage.success(msg || '用户信息更新成功')
    userEditVisible.value = false
    loadUsers()
  } catch (e) { /* 已拦截 */ }
  submitting.value = false
}

const toggleUserStatus = async (user) => {
  try {
    const msg = await request.post('/api/admin/user/toggle-status', null, { params: { targetUserId: user.id } })
    ElMessage.success(msg || '操作成功')
    loadUsers()
  } catch (e) { /* 已拦截 */ }
}

// ==================== 内容管理 ====================
const postList = ref([])
const postSearch = ref('')
const postPage = ref(1)
const postPageSize = ref(10)
const postTotal = ref(0)

const loadPosts = async () => {
  loading.value = true
  try {
    const params = { page: postPage.value, size: postPageSize.value }
    if (postSearch.value.trim()) params.keyword = postSearch.value.trim()
    const res = await request.get('/api/post/all-list', { params })
    let rawList = []
    if (res && typeof res === 'object' && res.records) {
      rawList = res.records
      postTotal.value = res.total || 0
    } else if (Array.isArray(res)) {
      rawList = res
      postTotal.value = res.length
    }
    postList.value = rawList.map(item => {
      const p = item.post || item
      return {
        id: p.id,
        userId: p.userId,
        title: p.title || '',
        content: p.content || '',
        likeCount: p.likeCount || 0,
        createdAt: p.createdAt || ''
      }
    })
  } catch (e) { /* 已拦截 */ }
  loading.value = false
}

const deletePost = async (postId) => {
  try {
    const msg = await request.delete(`/api/admin/post/${postId}`)
    ElMessage.success(msg || '删除成功')
    loadPosts()
  } catch (e) { /* 已拦截 */ }
}

// ==================== 博客管理 ====================
const blogList = ref([])
const blogSearch = ref('')
const blogStatusFilter = ref(null)
const blogPage = ref(1)
const blogPageSize = ref(10)
const blogTotal = ref(0)

const loadBlogs = async () => {
  loading.value = true
  try {
    const params = { current: blogPage.value, size: blogPageSize.value }
    if (blogSearch.value.trim()) params.keyword = blogSearch.value.trim()
    if (blogStatusFilter.value !== null && blogStatusFilter.value !== undefined) params.status = blogStatusFilter.value
    const res = await request.get('/api/admin/blogs', { params })
    blogList.value = res?.records || []
    blogTotal.value = res?.total || 0
  } catch (e) { /* 已拦截 */ }
  loading.value = false
}

const toggleBlogStatus = async (blog) => {
  try {
    const newStatus = blog.status === 1 ? 0 : 1
    const msg = await request.post('/api/admin/blog/toggle-status', null, { params: { blogId: blog.id, status: newStatus } })
    ElMessage.success(msg || '操作成功')
    loadBlogs()
  } catch (e) { /* 已拦截 */ }
}

const deleteBlog = async (blogId) => {
  try {
    const msg = await request.delete(`/api/admin/blog/${blogId}`)
    ElMessage.success(msg || '删除成功')
    loadBlogs()
  } catch (e) { /* 已拦截 */ }
}

const toggleBlogTop = async (blog) => {
  try {
    const msg = await request.post('/api/blog/toggle-top', null, { params: { blogId: blog.id } })
    ElMessage.success(msg || '操作成功')
    loadBlogs()
  } catch (e) { /* 已拦截 */ }
}

// ==================== 游戏管理 ====================
const gameList = ref([])
const gameDialogVisible = ref(false)
const gameForm = reactive({ id: null, name: '', icon: '', category: '', description: '', rating: 5.0, status: 1 })

const loadGames = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/game/list')
    gameList.value = Array.isArray(res) ? res : []
  } catch (e) { /* 已拦截 */ }
  loading.value = false
}

const openGameDialog = (row) => {
  if (row) {
    Object.assign(gameForm, { id: row.id, name: row.name || '', icon: row.icon || '', category: row.category || '', description: row.description || '', rating: row.rating || 5.0, status: row.status ?? 1 })
  } else {
    Object.assign(gameForm, { id: null, name: '', icon: '', category: '', description: '', rating: 5.0, status: 1 })
  }
  gameDialogVisible.value = true
}

const saveGame = async () => {
  if (!gameForm.name) { ElMessage.warning('请输入游戏名称'); return }
  submitting.value = true
  try {
    if (gameForm.id) {
      const msg = await request.put('/api/admin/game/update', gameForm)
      ElMessage.success(msg || '更新成功')
    } else {
      const msg = await request.post('/api/admin/game/publish', gameForm)
      ElMessage.success(msg || '发布成功')
    }
    gameDialogVisible.value = false
    loadGames()
  } catch (e) { /* 已拦截 */ }
  submitting.value = false
}

const deleteGame = async (gameId) => {
  try {
    const msg = await request.delete(`/api/admin/game/${gameId}`)
    ElMessage.success(msg || '删除成功')
    loadGames()
  } catch (e) { /* 已拦截 */ }
}

// ==================== 赛事管理 ====================
const compList = ref([])
const compDialogVisible = ref(false)
const compForm = reactive({ id: null, title: '', description: '', startTime: '', endTime: '', rewardCoins: 100, status: 0 })

const loadCompetitions = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/competition/list')
    compList.value = Array.isArray(res) ? res : []
  } catch (e) { /* 已拦截 */ }
  loading.value = false
}

const openCompDialog = (row) => {
  if (row) {
    Object.assign(compForm, { id: row.id, title: row.title || '', description: row.description || '', startTime: row.startTime || '', endTime: row.endTime || '', rewardCoins: row.rewardCoins ?? 100, status: row.status ?? 0 })
  } else {
    Object.assign(compForm, { id: null, title: '', description: '', startTime: '', endTime: '', rewardCoins: 100, status: 0 })
  }
  compDialogVisible.value = true
}

const saveCompetition = async () => {
  if (!compForm.title) { ElMessage.warning('请输入赛事名称'); return }
  submitting.value = true
  try {
    if (compForm.id) {
      const msg = await request.put('/api/admin/competition/update', compForm)
      ElMessage.success(msg || '更新成功')
    } else {
      const msg = await request.post('/api/admin/competition/publish', compForm)
      ElMessage.success(msg || '发布成功')
    }
    compDialogVisible.value = false
    loadCompetitions()
  } catch (e) { /* 已拦截 */ }
  submitting.value = false
}

const deleteCompetition = async (id) => {
  try {
    const msg = await request.delete(`/api/admin/competition/${id}`)
    ElMessage.success(msg || '删除成功')
    loadCompetitions()
  } catch (e) { /* 已拦截 */ }
}

// ==================== 公告管理 ====================
const announcementList = ref([])
const announcementDialogVisible = ref(false)
const announcementForm = reactive({ id: null, title: '', content: '', type: 'notice', pinned: 0 })

const loadAnnouncements = async () => {
  loading.value = true
  try {
    announcementList.value = (await request.get('/api/announcement/list')) || []
  } catch (e) { /* 已拦截 */ }
  loading.value = false
}

const openAnnouncementDialog = (row) => {
  if (row) {
    Object.assign(announcementForm, { id: row.id, title: row.title || '', content: row.content || '', type: row.type || 'notice', pinned: row.pinned ?? 0 })
  } else {
    Object.assign(announcementForm, { id: null, title: '', content: '', type: 'notice', pinned: 0 })
  }
  announcementDialogVisible.value = true
}

const saveAnnouncement = async () => {
  if (!announcementForm.title.trim()) { ElMessage.warning('请输入公告标题'); return }
  if (!announcementForm.content.trim()) { ElMessage.warning('请输入公告内容'); return }
  submitting.value = true
  try {
    if (announcementForm.id) {
      await request.put('/api/announcement/publish', announcementForm)
      ElMessage.success('公告更新成功')
    } else {
      const msg = await request.post('/api/announcement/publish', announcementForm)
      ElMessage.success(msg || '发布公告成功')
    }
    announcementDialogVisible.value = false
    loadAnnouncements()
  } catch (e) { /* 已拦截 */ }
  submitting.value = false
}

const deleteAnnouncement = async (id) => {
  try {
    const msg = await request.delete(`/api/announcement/${id}`)
    ElMessage.success(msg || '删除成功')
    loadAnnouncements()
  } catch (e) { /* 已拦截 */ }
}

const togglePin = async (row) => {
  try {
    const msg = await request.post('/api/announcement/toggle-pin', null, { params: { id: row.id } })
    ElMessage.success(msg || '操作成功')
    loadAnnouncements()
  } catch (e) { /* 已拦截 */ }
}

// ==================== 路由切换时加载对应数据 ====================
watch(activeTab, (tab) => {
  if (tab === 'users') loadUsers()
  else if (tab === 'posts') loadPosts()
  else if (tab === 'blogs') loadBlogs()
  else if (tab === 'games') loadGames()
  else if (tab === 'competitions') loadCompetitions()
  else if (tab === 'announcements') loadAnnouncements()
}, { immediate: true })
</script>

<style scoped>
.admin-pages { width: 100%; }
.panel { background: #fff; border-radius: 16px; padding: 24px; box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04); }
.panel-toolbar { display: flex; gap: 12px; margin-bottom: 20px; flex-wrap: wrap; }
.panel-header-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; flex-wrap: wrap; gap: 12px; }
.panel-title { font-size: 1.1rem; color: #2d2d3a; margin: 0; }
.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }

:deep(.el-table) { width: 100% !important; }
:deep(.el-table .el-table__header-wrapper),
:deep(.el-table .el-table__body-wrapper) { overflow-x: auto; }
</style>

<style scoped>
:root[data-theme="dark"] .panel { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .panel-title { color: var(--cute-text-main); }
</style>
