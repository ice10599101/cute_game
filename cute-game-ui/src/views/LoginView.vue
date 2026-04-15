<template>
  <div class="login-container">
    <div class="login-box">
      <div class="illustration-area">
        <h2 class="welcome-text">{{ isLogin ? '欢迎回来！' : '加入小镇！' }}</h2>
        <p class="sub-text">{{ isLogin ? '你的萌友们都在等你哦 🐾' : '完善资料，开启游戏之旅 ✨' }}</p>
        <div class="mascot">{{ isLogin ? '🐱' : '🐰' }}</div>
      </div>

      <div class="form-area">
        <h3 class="form-title">{{ isLogin ? '登录账号' : '注册新账号' }}</h3>
        
        <div class="form-scroll-wrap">
          <div class="input-group">
            <label>用户名 <span class="required">*</span></label>
            <input type="text" v-model="form.username" placeholder="用于登录的唯一账号" />
          </div>

          <div class="input-group">
            <label>密码 <span class="required">*</span></label>
            <input type="password" v-model="form.password" placeholder="请输入密码" @keyup.enter="handleSubmit" />
          </div>

          <template v-if="!isLogin">
            <div class="input-group">
              <label>昵称</label>
              <input type="text" v-model="form.nickname" placeholder="小镇里大家怎么称呼你？(选填)" />
            </div>

            <div class="input-group">
              <label>邮箱</label>
              <input type="email" v-model="form.email" placeholder="你的安全邮箱 (选填)" />
            </div>

            <div class="row-group">
              <div class="input-group half">
                <label>性别</label>
                <select v-model="form.gender">
                  <option :value="0">保密</option>
                  <option :value="1">男生</option>
                  <option :value="2">女生</option>
                </select>
              </div>
              <div class="input-group half">
                <label>生日</label>
                <input type="date" v-model="form.birthday" />
              </div>
            </div>

            <div class="row-group">
              <div class="input-group half">
                <label>地区</label>
                <input type="text" v-model="form.region" placeholder="如：北京" />
              </div>
              <div class="input-group half">
                <label>职业</label>
                <input type="text" v-model="form.job" placeholder="如：学生/开发" />
              </div>
            </div>

            <div class="input-group">
              <label>个性签名</label>
              <textarea v-model="form.signature" rows="2" placeholder="写一句可爱的话介绍自己吧~"></textarea>
            </div>
          </template>

          <button class="submit-btn" @click="handleSubmit">
            {{ isLogin ? '进入小镇 🚀' : '立即注册 🎉' }}
          </button>

          <div class="switch-mode">
            <span class="text">{{ isLogin ? '还没有账号？' : '已经有账号了？' }}</span>
            <span class="link" @click="toggleMode">
              {{ isLogin ? '去注册' : '去登录' }}
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '../utils/request'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const isLogin = ref(true)

// 完全对标后端 RegisterDTO
const form = reactive({
  username: '',
  password: '',
  nickname: '',
  email: '',
  gender: 0,
  birthday: '',
  region: '',
  job: '',
  signature: ''
})

const toggleMode = () => {
  isLogin.value = !isLogin.value;
  // 保留账号密码，清空其他选填字段
  form.nickname = ''; form.email = ''; form.gender = 0;
  form.birthday = ''; form.region = ''; form.job = ''; form.signature = '';
}

const handleSubmit = async () => {
  if (!form.username || !form.password) {
    ElMessage.warning('用户名和密码是必填的哦！')
    return
  }

  try {
    if (isLogin.value) {
      const response = await request.post('/api/auth/login', {
        username: form.username,
        password: form.password
      })
      
      userStore.setTokens(response.accessToken, response.refreshToken)
      ElMessage.success('欢迎回到萌友小镇！🎉')
      router.push('/')
      
    } else {
      await request.post('/api/auth/register', form)
      ElMessage.success('注册成功！快去登录吧~')
      isLogin.value = true
    }
  } catch (error) {
  ElMessage.error(typeof error === 'string' ? error : (error.message || '操作失败'))
}
}
</script>

<style scoped>
.login-container { display: flex; justify-content: center; align-items: center; min-height: calc(100vh - 120px); }
.login-box { display: flex; width: 850px; height: 500px; background: white; border-radius: var(--cute-radius); box-shadow: var(--cute-shadow); overflow: hidden; }

/* 左侧插画区 */
.illustration-area { width: 350px; background: linear-gradient(135deg, #ffc2d1 0%, #ff9a9e 100%); color: white; padding: 40px; display: flex; flex-direction: column; justify-content: center; align-items: center; text-align: center; }
.welcome-text { font-size: 2.2rem; margin: 0 0 10px 0; }
.sub-text { font-size: 1.1rem; opacity: 0.9; margin-bottom: 30px; }
.mascot { font-size: 8rem; animation: bounce 2s infinite ease-in-out; }
@keyframes bounce { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-15px); } }

/* 右侧表单区 */
.form-area { flex: 1; display: flex; flex-direction: column; overflow: hidden; background: #fffcf8;}
.form-title { font-size: 1.5rem; color: var(--cute-text-main); margin: 30px 0 20px 0; text-align: center; }

/* 核心：添加滚动条 */
.form-scroll-wrap { flex: 1; padding: 0 40px 30px 40px; overflow-y: auto; }
.form-scroll-wrap::-webkit-scrollbar { width: 6px; }
.form-scroll-wrap::-webkit-scrollbar-thumb { background: #ffd0db; border-radius: 4px; }

.input-group { margin-bottom: 15px; }
.row-group { display: flex; gap: 15px; }
.half { flex: 1; }

.input-group label { display: block; font-size: 0.9rem; color: var(--cute-text-sub); margin-bottom: 6px; font-weight: bold; }
.required { color: var(--cute-primary); }

.input-group input, .input-group select, .input-group textarea { width: 100%; box-sizing: border-box; padding: 10px 15px; border: 2px solid #f0e6e6; border-radius: var(--cute-radius-sm); font-size: 0.95rem; color: var(--cute-text-main); background: white; transition: all 0.3s; outline: none; font-family: inherit; }
.input-group input:focus, .input-group select:focus, .input-group textarea:focus { border-color: var(--cute-primary); box-shadow: 0 0 8px rgba(255, 133, 161, 0.2); }
.input-group textarea { resize: none; }

.submit-btn { width: 100%; padding: 12px; background: var(--cute-primary); color: white; border: none; border-radius: var(--cute-radius-sm); font-size: 1.1rem; font-weight: bold; cursor: pointer; transition: all 0.3s; margin-top: 15px; }
.submit-btn:hover { background: #ff7091; transform: translateY(-2px); box-shadow: var(--cute-shadow-hover); }

.switch-mode { margin-top: 15px; text-align: center; font-size: 0.95rem; padding-bottom: 20px;}
.switch-mode .text { color: var(--cute-text-sub); }
.switch-mode .link { color: var(--cute-primary); font-weight: bold; cursor: pointer; margin-left: 5px; transition: color 0.3s; }
.switch-mode .link:hover { color: #ff7091; text-decoration: underline; }
</style>

<style scoped>
:root[data-theme="dark"] .login-box { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .form-area { background: var(--cute-bg-card) !important; }
:root[data-theme="dark"] .input-group input, :root[data-theme="dark"] .input-group select, :root[data-theme="dark"] .input-group textarea { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .switch-mode .text { color: var(--cute-text-sub); }
:root[data-theme="dark"] .illustration-area { background: linear-gradient(135deg, #3a2545 0%, #4a2530 100%); }
</style>