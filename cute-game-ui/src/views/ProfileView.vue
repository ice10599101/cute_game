<template>
  <div class="profile-page-container">
    <div class="profile-bg-banner" :style="bannerStyle"></div>

    <el-card class="profile-main-card" shadow="hover">
      <template #header>
        <div class="card-custom-header">
          <div class="header-left">
            <el-icon><UserFilled /></el-icon>
            <span class="header-title">个人资料设置</span>
          </div>
          <div class="header-right">
            <el-tag type="info" effect="plain" round>UID: {{ userStore.userInfo.id }}</el-tag>
          </div>
        </div>
      </template>

      <div class="profile-layout">
        <aside class="profile-aside">
          <div class="avatar-upload-wrapper">
            <el-upload
              class="avatar-circle-uploader"
              action=""
              :http-request="customAvatarUpload"
              :show-file-list="false"
              :before-upload="beforeAvatarUpload"
              name="file"
            >
              <img v-if="userStore.userInfo.avatar" :src="getFullUrl(userStore.userInfo.avatar)" class="user-avatar-img" />
              <div v-else class="avatar-default-slot">
                <el-icon class="upload-icon"><CameraFilled /></el-icon>
                <span class="upload-text">更换头像</span>
              </div>
              <div class="avatar-mask">
                <el-icon><EditPen /></el-icon>
              </div>
            </el-upload>
          </div>
          
          <div class="user-id-card">
            <h3 class="display-name">{{ userStore.userInfo.nickname || '未设置昵称' }}</h3>
            <p class="display-username">@{{ userStore.userInfo.username }}</p>
          </div>

          <div class="stats-panel">
            <div class="stat-item coin-item" @click="goToCoinRecords">
              <div class="stat-label">账户金币 (点击查看记录)</div>
              <div class="stat-value gold">💰 {{ userStore.userInfo.coins || 0 }}</div>
            </div>
            <div class="stat-divider"></div>
            <div class="stat-item coin-item" @click="goToTask">
              <div class="stat-label">连续签到 (点击去签到)</div>
              <div class="stat-value">📅 {{ userStore.userInfo.signInDays || 0 }} 天</div>
            </div>
          </div>
        </aside>

        <main class="profile-form-main">
          <el-form :model="form" label-width="100px" label-position="top" class="custom-form">
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="我的昵称">
                  <el-input v-model="form.nickname" placeholder="请输入你的个性昵称" clearable />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="性别">
                  <el-select v-model="form.gender" placeholder="请选择" style="width: 100%" :teleported="false">
                    <el-option label="秘密" :value="0" />
                    <el-option label="小哥哥" :value="1" />
                    <el-option label="小姐姐" :value="2" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item label="出生日期">
              <el-date-picker
                v-model="form.birthday"
                type="date"
                placeholder="选择生日"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                :teleported="false"
              />
            </el-form-item>

            <el-form-item label="电子邮箱">
              <el-input v-model="form.email" placeholder="example@ice_game.com">
                <template #prefix><el-icon><Message /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="所在地区">
              <el-input v-model="form.region" placeholder="如：广东·广州">
                <template #prefix><el-icon><Location /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="职业">
              <el-input v-model="form.job" placeholder="如：全栈工程师">
                <template #prefix><el-icon><Briefcase /></el-icon></template>
              </el-input>
            </el-form-item>

            <el-form-item label="个性签名">
              <el-input 
                v-model="form.signature" 
                type="textarea" 
                placeholder="这家伙很懒，什么都没留下..." 
                :rows="4"
                maxlength="100"
                show-word-limit
              />
            </el-form-item>

            <div class="form-footer-actions">
              <el-button type="primary" size="large" @click="saveProfile" :loading="isSaving" class="submit-btn">
                确认修改并保存
              </el-button>
              <el-button size="large" @click="initFormData" class="reset-btn">重置表单</el-button>
            </div>
          </el-form>
          
          <div class="privacy-section">
            <h3 class="privacy-title">
              <el-icon><Lock /></el-icon>
              隐私设置
            </h3>
            <p class="privacy-desc">控制其他用户查看你资料时能看到哪些信息</p>
            <div class="privacy-grid">
              <div class="privacy-item" v-for="(label, key) in privacyLabels" :key="key">
                <span class="privacy-label">{{ label }}</span>
                <el-switch v-model="privacy[key]" :active-value="1" :inactive-value="0" />
              </div>
            </div>
            <el-button type="primary" round @click="savePrivacy" class="privacy-save-btn">保存隐私设置</el-button>
          </div>

          <div class="password-section">
            <h3 class="privacy-title">
              <el-icon><Lock /></el-icon>
              修改密码
            </h3>
            <p class="privacy-desc">修改密码后需要重新登录</p>
            <form class="password-form" @submit.prevent="changePassword">
              <div class="password-field">
                <label>当前密码</label>
                <el-input v-model="passwordForm.oldPassword" type="password" placeholder="请输入当前密码" show-password :autocomplete="'current-password'" />
              </div>
              <div class="password-field">
                <label>新密码</label>
                <el-input v-model="passwordForm.newPassword" type="password" placeholder="请输入新密码（6-20位）" show-password :autocomplete="'new-password'" />
              </div>
              <div class="password-field">
                <label>确认新密码</label>
                <el-input v-model="passwordForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password :autocomplete="'new-password'" />
              </div>
              <el-button type="primary" round @click="changePassword" :loading="isChangingPassword" class="privacy-save-btn">修改密码</el-button>
            </form>
          </div>

        </main>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { UserFilled, CameraFilled, EditPen, Message, Lock, Location, Briefcase } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'
import { useThemeStore } from '../stores/theme'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import { getFullUrl } from '../utils/url'

const userStore = useUserStore()
const themeStore = useThemeStore()
const router = useRouter()
const isSaving = ref(false)

const bannerStyle = computed(() => {
  if (themeStore.isDark) {
    return { background: 'linear-gradient(135deg, #2a1838 0%, #382818 50%, #1a2838 100%)' }
  }
  return { background: 'linear-gradient(135deg, #ffd1dc 0%, #ffe6a1 100%)' }
})

const form = reactive({
  nickname: '',
  gender: 0,
  birthday: '',
  email: '',
  region: '',
  job: '',
  signature: ''
})

const initFormData = () => {
  const info = userStore.userInfo
  form.nickname = info.nickname || ''
  form.gender = info.gender || 0
  form.birthday = info.birthday || ''
  form.email = info.email || ''
  form.region = info.region || ''
  form.job = info.job || ''
  form.signature = info.signature || ''
}

const goToCoinRecords = () => {
  router.push('/coin-records')
}

const goToTask = () => {
  router.push('/task')
}

const beforeAvatarUpload = (file) => {
  const isImg = ['image/jpeg', 'image/png', 'image/gif'].includes(file.type)
  if (!isImg) ElMessage.error('仅支持图片文件!')
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isLt2M) ElMessage.error('图片大小不能超过 2MB!')
  return isImg && isLt2M
}

const customAvatarUpload = async (options) => {
  const formData = new FormData()
  formData.append('file', options.file)
  try {
    const res = await request.post('/api/user/upload-avatar', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    const avatarUrl = res
    userStore.userInfo.avatar = avatarUrl
    await userStore.fetchUserInfo()
    ElMessage.success('头像更新成功')
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '头像上传失败，请稍后重试'))
  }
}

const saveProfile = async () => {
  isSaving.value = true
  try {
    const payload = { id: userStore.userInfo.id, ...form }
    await request.post('/api/user/update', payload)
    await userStore.fetchUserInfo() 
    ElMessage.success('个人资料已更新 ✨')
    router.push('/user/home') 
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
} finally {
    isSaving.value = false
  }
}

// ====== 隐私设置 ======
const privacy = reactive({
  showBirthday: 1,
  showEmail: 0,
  showPhone: 0,
  showRegion: 1,
  showJob: 1,
  showSignature: 1,
  showGameScore: 1,
  showPosts: 1,
  showAchievements: 1,
  showBoard: 1
})

const privacyLabels = {
  showBirthday: '生日',
  showEmail: '邮箱',
  showPhone: '手机号',
  showRegion: '地区',
  showJob: '职业',
  showSignature: '个性签名',
  showGameScore: '游戏战绩',
  showPosts: '动态',
  showAchievements: '成就墙',
  showBoard: '留言板'
}

const loadPrivacy = async () => {
  try {
    if (!userStore.userInfo || !userStore.userInfo.id) return;
    const res = await request.get('/api/user/privacy')
    if (res) Object.assign(privacy, res)
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const savePrivacy = async () => {
  try {
    if (!userStore.userInfo || !userStore.userInfo.id) return;
    await request.post('/api/user/privacy/update', { ...privacy })
    ElMessage.success('隐私设置已保存')
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})
const isChangingPassword = ref(false)

const changePassword = async () => {
  if (!passwordForm.oldPassword) {
    ElMessage.warning('请输入当前密码')
    return
  }
  if (!passwordForm.newPassword || passwordForm.newPassword.length < 6 || passwordForm.newPassword.length > 20) {
    ElMessage.warning('新密码长度需在6-20位之间')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  isChangingPassword.value = true
  try {
    await request.post('/api/user/update-password', {
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码修改成功，请重新登录')
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    userStore.logout()
    router.push('/login')
  } catch (e) {
    ElMessage.error(typeof e === 'string' ? e : (e.message || '密码修改失败'))
  } finally {
    isChangingPassword.value = false
  }
}

onMounted(async () => {
  if (userStore.isLoggedIn) {
    await userStore.fetchUserInfo() 
    initFormData()
    await loadPrivacy() 
  }
})
</script>

<!-- =====================================================
  scoped：只写亮色模式下的组件私有样式
  深色模式覆盖全部移到下方非 scoped 块，避免 Vue hash 干扰
====================================================== -->
<style scoped>
.privacy-section { margin-top: 40px; padding-top: 30px; border-top: 2px dashed #f0f0f0; }
.privacy-title { display: flex; align-items: center; gap: 8px; color: #5c4b4d; font-size: 1.1rem; margin: 0 0 6px; }
.privacy-desc { color: #bbaaaa; font-size: 0.85rem; margin: 0 0 20px; }
.privacy-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; margin-bottom: 20px; }
.privacy-item { display: flex; justify-content: space-between; align-items: center; padding: 12px 16px; background: #fafafa; border-radius: 12px; }
.privacy-label { font-size: 0.95rem; color: #5c4b4d; font-weight: 500; }
.privacy-save-btn { background: #ff85a1; border-color: #ff85a1; width: 100%; font-weight: bold; }
.privacy-save-btn:hover { background: #ff6b8e; }
.password-section { margin-top: 30px; padding-top: 30px; border-top: 1px dashed #f0f0f0; }
.password-form { display: flex; flex-direction: column; gap: 16px; }
.password-field { display: flex; flex-direction: column; gap: 6px; }
.password-field label { font-size: 0.9rem; color: #5c4b4d; font-weight: 500; }
@media (max-width: 850px) { .privacy-grid { grid-template-columns: 1fr; } }

.profile-page-container { min-height: 90vh; position: relative; padding-bottom: 50px; }
.profile-bg-banner { height: 180px; position: absolute; top: 0; left: 0; right: 0; z-index: 0; }
.profile-main-card { position: relative; z-index: 1; max-width: 1000px; margin: 100px auto 0; border-radius: 20px; border: none; }
.card-custom-header { display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 10px; color: #5c4b4d; font-weight: bold; }
.profile-layout { display: flex; padding: 20px; gap: 40px; }
.profile-aside { width: 280px; display: flex; flex-direction: column; align-items: center; border-right: 1px solid #f0f0f0; padding-right: 40px; }
.avatar-upload-wrapper { position: relative; margin-bottom: 20px; }
.avatar-circle-uploader { width: 160px; height: 160px; border-radius: 50%; border: 4px solid #fff; box-shadow: 0 4px 20px rgba(0,0,0,0.1); overflow: hidden; cursor: pointer; }
.user-avatar-img { width: 100%; height: 100%; object-fit: cover; }
.avatar-mask { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: rgba(0,0,0,0.3); display: flex; justify-content: center; align-items: center; color: white; font-size: 24px; opacity: 0; transition: 0.3s; border-radius: 50%; }
.avatar-upload-wrapper:hover .avatar-mask { opacity: 1; }
.stats-panel { width: 100%; margin-top: 30px; background: #f9f9f9; border-radius: 15px; padding: 20px; display: flex; justify-content: space-around; }
.stat-item { text-align: center; }
.stat-item.coin-item { cursor: pointer; transition: 0.3s; }
.stat-item.coin-item:hover { transform: scale(1.05); }
.stat-label { font-size: 12px; color: #999; margin-bottom: 5px; }
.stat-value { font-weight: bold; font-size: 14px; }
.stat-value.gold { color: #f5a623; }
.stat-divider { width: 1px; background: #e0e0e0; }
.profile-form-main { flex: 1; }
.form-footer-actions { margin-top: 40px; display: flex; gap: 20px; }
.submit-btn { flex: 2; background: #ff85a1; border-color: #ff85a1; }
.submit-btn:hover { background: #ff6b8e; }
.reset-btn { flex: 1; }
.display-name { text-align: center; font-size: 1.3rem; font-weight: bold; margin: 8px 0 4px; color: #3d2b2e; }
.display-username { text-align: center; font-size: 0.9rem; margin: 0; color: #999; }
.avatar-default-slot { display: flex; flex-direction: column; align-items: center; justify-content: center; width: 100%; height: 100%; background: #f5f5f5; color: #bbb; gap: 8px; }
@media (max-width: 850px) { .profile-layout { flex-direction: column; } .profile-aside { width: 100%; border-right: none; padding-right: 0; margin-bottom: 40px; } }
</style>

<!-- =====================================================
  非 scoped：深色模式覆盖
  
  关键原理：
  1. scoped 样式会给选择器附加 [data-v-xxxx] hash，
     导致 :root[data-theme="dark"] .xxx 被编译成
     :root[data-theme="dark"] .xxx[data-v-xxxx]，
     权重和匹配都可能出问题。
  2. 深色覆盖放在非 scoped 块，选择器保持原样，
     可以精准匹配到组件内的 DOM 元素。
  3. Element Plus 内部结构（.el-card__header 等）
     必须在非 scoped 块中才能被覆盖。
  4. Element Plus CSS 变量覆盖让 input/select/
     datepicker 等原生组件自动适配深色，无需逐一
     用 :deep() 单独处理。
====================================================== -->
<style>
/* --------------------------------------------------
   1. 覆盖 Element Plus 全局 CSS 变量
      解决：el-input / el-select / el-date-picker /
      el-card 等所有原生组件的底色和文字色问题
-------------------------------------------------- */
:root[data-theme="dark"] {
  /* 背景色系 */
  --el-bg-color: var(--cute-bg-card, #1e1e2e);
  --el-bg-color-page: var(--cute-bg-main, #16161e);
  --el-bg-color-overlay: var(--cute-bg-card, #252535);   /* 下拉弹层背景 */

  /* 填充色（input、select 内部背景） */
  --el-fill-color: var(--cute-input-bg, #2a2a3e);
  --el-fill-color-blank: var(--cute-input-bg, #2a2a3e);  /* input 空白背景 */
  --el-fill-color-light: var(--cute-hover-bg, #2f2f42);
  --el-fill-color-lighter: var(--cute-hover-bg, #2f2f42);
  --el-fill-color-extra-light: var(--cute-hover-bg, #2f2f42);
  --el-fill-color-dark: var(--cute-hover-bg, #35354a);

  /* 文字色 */
  --el-text-color-primary: var(--cute-text-main, #e5e0f0);
  --el-text-color-regular: var(--cute-text-main, #ccc8d8);
  --el-text-color-secondary: var(--cute-text-sub, #9990aa);
  --el-text-color-placeholder: var(--cute-text-sub, #6d6880);

  /* 边框色 */
  --el-border-color: var(--cute-border, #3e3a50);
  --el-border-color-light: var(--cute-border, #35314a);
  --el-border-color-lighter: var(--cute-border, #2e2a42);
  --el-border-color-extra-light: var(--cute-border, #2a2640);

  /* 遮罩、阴影 */
  --el-box-shadow: 0 4px 20px rgba(0, 0, 0, 0.4);
  --el-box-shadow-light: 0 2px 12px rgba(0, 0, 0, 0.3);

  /* 覆盖 white，避免部分组件硬编码白色背景 */
  --el-color-white: var(--cute-bg-card, #1e1e2e);
}

/* --------------------------------------------------
   2. el-card 内部结构
      解决：卡片 header / body 依然白色的问题
      （scoped 的 :deep() 无法穿透到这里）
-------------------------------------------------- */
:root[data-theme="dark"] .profile-main-card {
  background: var(--cute-bg-card) !important;
  border: 1px solid var(--cute-border) !important;
}
:root[data-theme="dark"] .profile-main-card .el-card__header {
  background: var(--cute-bg-card);
  border-bottom-color: var(--cute-border);
}
:root[data-theme="dark"] .profile-main-card .el-card__body {
  background: var(--cute-bg-card);
}

/* --------------------------------------------------
   3. 页面自定义元素深色适配
      这些类名带有 scoped hash，所以必须在非 scoped
      块里写，才能不被 hash 干扰
-------------------------------------------------- */

/* 卡片头部标题 */
:root[data-theme="dark"] .header-left {
  color: var(--cute-text-main);
}

/* 侧边栏分割线 */
:root[data-theme="dark"] .profile-aside {
  border-right-color: var(--cute-border);
}

/* 整体布局背景（给 layout 区域加卡片感） */
:root[data-theme="dark"] .profile-layout {
  background: var(--cute-bg-card);
  border-radius: 20px;
}

/* 头像上传区域 */
:root[data-theme="dark"] .avatar-circle-uploader {
  border-color: var(--cute-border);
  box-shadow: var(--cute-shadow, 0 4px 20px rgba(0,0,0,0.3));
}
:root[data-theme="dark"] .avatar-circle-uploader:hover {
  border-color: var(--cute-primary, #ff85a1);
  box-shadow: 0 4px 20px rgba(255, 133, 161, 0.3);
}
:root[data-theme="dark"] .avatar-upload-wrapper:hover .avatar-mask {
  background: rgba(0, 0, 0, 0.55);
}
:root[data-theme="dark"] .avatar-default-slot {
  background: var(--cute-tag-bg, #2a2a3e);
  color: var(--cute-text-sub);
}

/* 用户名片区域 */
:root[data-theme="dark"] .display-name {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .display-username {
  color: var(--cute-text-sub);
}

/* 数据统计面板 */
:root[data-theme="dark"] .stats-panel {
  background: var(--cute-hover-bg);
}
:root[data-theme="dark"] .stat-label {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .stat-divider {
  background: var(--cute-border);
}
:root[data-theme="dark"] .stat-item.coin-item:hover {
  transform: scale(1.05);
  background: var(--cute-input-bg);
  border-radius: 8px;
  padding: 6px;
  margin: -6px;
}

/* 按钮：重置 */
:root[data-theme="dark"] .reset-btn {
  background: var(--cute-input-bg);
  border-color: var(--cute-border);
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .reset-btn:hover {
  background: var(--cute-hover-bg);
  border-color: var(--cute-primary, #ff85a1);
  color: var(--cute-primary, #ff85a1);
}

/* 隐私设置区域 */
:root[data-theme="dark"] .privacy-section {
  border-top-color: var(--cute-border);
}
:root[data-theme="dark"] .privacy-title {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .privacy-desc {
  color: var(--cute-text-sub);
}
:root[data-theme="dark"] .privacy-item {
  background: var(--cute-hover-bg);
}
:root[data-theme="dark"] .privacy-item:hover {
  background: rgba(255, 133, 161, 0.08);
}
:root[data-theme="dark"] .privacy-label {
  color: var(--cute-text-main);
}

/* --------------------------------------------------
   4. el-select 下拉选项 hover / 选中态
      teleported=false 时弹层在组件内，但 Element Plus
      自身的 hover 背景也需要跟着 CSS 变量走
-------------------------------------------------- */
:root[data-theme="dark"] .el-select-dropdown__item:hover,
:root[data-theme="dark"] .el-select-dropdown__item.hover {
  background: var(--cute-hover-bg, #2f2f42);
}
:root[data-theme="dark"] .el-select-dropdown__item.selected {
  color: var(--cute-primary, #ff85a1);
}

/* --------------------------------------------------
   5. el-date-picker 日历弹层
      teleported=false 时弹层在组件内
-------------------------------------------------- */
:root[data-theme="dark"] .el-date-picker {
  background: var(--cute-bg-card);
  border-color: var(--cute-border);
}
:root[data-theme="dark"] .el-date-picker .el-date-picker__header {
  color: var(--cute-text-main);
}
:root[data-theme="dark"] .el-date-table td.available:hover .el-date-table-cell {
  background: var(--cute-hover-bg);
}
:root[data-theme="dark"] .el-date-table td.today .el-date-table-cell__text {
  color: var(--cute-primary, #ff85a1);
}

/* --------------------------------------------------
   6. el-form-item label 文字色
-------------------------------------------------- */
:root[data-theme="dark"] .el-form-item__label {
  color: var(--cute-text-main);
}
</style>