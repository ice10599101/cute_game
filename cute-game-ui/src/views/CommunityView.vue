<template>
  <div class="community-container">
    <div class="community-header">
      <div class="header-content">
        <h1>互动社区 💬</h1>
        <p>分享你的游戏日常、拼图高分，或者找个萌友一起玩耍吧！</p>
      </div>
      <div class="header-decor">🌸</div>
    </div>

    <div class="community-layout">
      <div class="feed-section">
        <div class="publish-box" v-if="userStore.isLoggedIn">
          <div class="publish-top">
              <div class="user-avatar" v-if="userStore.userInfo.avatar">
                <img :src="getFullUrl(userStore.userInfo.avatar)" alt="头像" class="avatar-img" />
              </div>
              <div class="user-avatar" v-else>🐱</div>
              <textarea 
                v-model="newPostContent" 
                placeholder="今天在小镇遇到什么好玩的事？输入@可以提及好友哦~" 
                rows="3"
                @input="handlePostInput"
              ></textarea>
              <div class="mention-dropdown" v-if="showMentionList">
                <div class="mention-loading" v-if="isLoadingUsers">
                  <span>加载中...</span>
                </div>
                <template v-else-if="filteredUsers.length > 0">
                  <div class="mention-item" v-for="user in filteredUsers" :key="user.id" @click="selectMention(user)">
                    <img v-if="user.avatar" :src="getFullUrl(user.avatar)" class="mention-avatar" />
                    <span class="mention-avatar-placeholder" v-else>🐱</span>
                    <span class="mention-name">{{ user.nickname || user.username }}</span>
                  </div>
                </template>
                <div class="mention-empty" v-else>
                  <span>未找到匹配的用户</span>
                </div>
              </div>
            </div>
          <div class="publish-bottom">
            <div class="tools">
              <button class="tool-btn" title="插入图片" @click="handleImageUpload" :disabled="isUploadingImage">
                {{ isUploadingImage ? '上传中...' : '🖼️ 图片' }}
              </button>
              <button class="tool-btn" :class="{ active: showEmojiPicker }" title="插入表情" @click="showEmojiPicker = !showEmojiPicker">😊 表情</button>
            </div>
            <button 
              class="btn-publish" 
              :disabled="(!newPostContent.trim() && postImages.length === 0) || isPublishing"
              @click="publishPost"
            >
              {{ isPublishing ? '发送中...' : '发布动态 🚀' }}
            </button>
          </div>
          <div class="emoji-picker-panel" v-if="showEmojiPicker">
            <div class="emoji-tabs">
              <button class="emoji-tab" :class="{ active: activeEmojiTab === idx }" v-for="(cat, idx) in emojiCategories" :key="cat.name" @click="activeEmojiTab = idx">{{ cat.name.split(' ')[0] }}</button>
            </div>
            <div class="emoji-grid">
              <button class="emoji-btn" v-for="e in emojiCategories[activeEmojiTab].emojis" :key="e" @click="insertEmoji(e)">{{ e }}</button>
            </div>
          </div>
          <div class="image-preview-list" v-if="postImages.length > 0">
            <div class="preview-item" v-for="(img, idx) in postImages" :key="idx">
              <img :src="getFullUrl(img)" alt="预览图" />
              <button class="remove-image" @click="postImages.splice(idx, 1)">×</button>
            </div>
          </div>
        </div>
        <div class="publish-box not-logged-in" v-else>
          <p>登录后即可与萌友们分享你的故事哦~</p>
          <button class="btn-primary" @click="$router.push('/login')">去登录</button>
        </div>

        <div class="post-list" v-if="posts.length > 0">
          <PostCard
            v-for="post in posts"
            :key="post.id"
            :post="post"
            :show-edit-delete="userStore.isLoggedIn && post.userId === userStore.userInfo.id"
            :show-favorite="true"
            :editing="editingPostId === post.id"
            :edit-content="editingContent"
            @edit="startEditPost"
            @delete="deletePost"
            @save-edit="saveEditPost"
            @cancel-edit="cancelEditPost"
          />
          <div class="load-more-wrapper" v-if="posts.length > 0">
            <button class="btn-load-more" v-if="hasMorePosts && !isLoadingMore" @click="loadMorePosts">加载更多动态 📜</button>
            <span class="loading-text" v-if="isLoadingMore">加载中...</span>
            <span class="no-more-text" v-if="!hasMorePosts && posts.length > 0">— 已经到底啦 —</span>
          </div>
        </div>

        <div v-else class="empty-feed">
          <span class="empty-icon">🍃</span>
          <p>小镇广场很安静，快来发第一条动态吧~</p>
        </div>
      </div>

      <div class="sidebar-section">
        <div class="side-widget user-widget" v-if="userStore.isLoggedIn">
          <div class="w-avatar" v-if="userStore.userInfo.avatar">
            <img :src="getFullUrl(userStore.userInfo.avatar)" alt="头像" class="avatar-img" />
          </div>
          <div class="w-avatar" v-else>🐱</div>
          <h3 class="clickable-name" @click="goUserProfile(userStore.userInfo.id)">{{ userStore.userInfo.nickname || userStore.userInfo.username }}</h3>
          <p class="w-sig">{{ userStore.userInfo.signature || '这个人很懒，什么都没写~' }}</p>
          <div class="w-stats">
            <div class="s-item">
              <strong>{{ userStore.userInfo.coins || 0 }}</strong>
              <span>金币</span>
            </div>
          </div>
        </div>

        <div class="side-widget notice-widget">
          <h3>📜 小镇公约</h3>
          <ul>
            <li>✨ 分享快乐，传递正能量</li>
            <li>🤝 友善交流，互相尊重</li>
            <li>🚫 严禁发布违规及广告内容</li>
          </ul>
        </div>
      </div>
    </div>

    <transition name="fade">
      <div class="image-preview-overlay" v-if="previewImageUrl" @click="previewImageUrl = ''">
        <div class="image-preview-box" @click.stop>
          <button class="image-preview-close" @click="previewImageUrl = ''">✕</button>
          <img :src="previewImageUrl" alt="预览" />
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useUserStore } from '../stores/user'
import request from '../utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { getFullUrl } from '../utils/url'
import PostCard from '../components/PostCard.vue'
const router = useRouter()

const goUserProfile = (userId) => {
  if (!userId) return
  router.push(`/user/profile/${userId}`)
}


const userStore = useUserStore()

// 数据状态
const posts = ref([])
const newPostContent = ref('')
const isPublishing = ref(false)
const showEmojiPicker = ref(false)
const activeEmojiTab = ref(0)
const editingPostId = ref(null)
const editingContent = ref('')
const postImages = ref([])
const isUploadingImage = ref(false)
const currentPage = ref(1)
const pageSize = 10
const hasMorePosts = ref(true)
const isLoadingMore = ref(false)

const showMentionList = ref(false)
const isLoadingUsers = ref(false)
const filteredUsers = ref([])
const allUsers = ref([])
const mentionSearchTerm = ref('')
const cursorPosition = ref(0)

const loadAllUsers = async () => {
  if (isLoadingUsers.value) return
  isLoadingUsers.value = true
  try {
    const res = await request.get('/api/user/list', { params: { page: 1, size: 100 } })
    allUsers.value = (res && res.records) ? res.records : []
  } catch (e) {
    console.error('加载用户列表失败:', e)
  } finally {
    isLoadingUsers.value = false
  }
}

const filterUsers = (searchTerm) => {
  if (!searchTerm) {
    filteredUsers.value = allUsers.value.slice(0, 5)
  } else {
    filteredUsers.value = allUsers.value
      .filter(u => (u.nickname || u.username || '').toLowerCase().includes(searchTerm.toLowerCase()))
      .slice(0, 5)
  }
}

const handlePostInput = (event) => {
  const value = event.target.value
  const pos = event.target.selectionStart
  cursorPosition.value = pos

  const beforeCursor = value.substring(0, pos)
  const lastAtIndex = beforeCursor.lastIndexOf('@')

  if (lastAtIndex !== -1) {
    const searchTerm = beforeCursor.substring(lastAtIndex + 1)
    if (!searchTerm.includes(' ') && searchTerm.length <= 20) {
      mentionSearchTerm.value = searchTerm
      filterUsers(searchTerm)
      showMentionList.value = true
      return
    }
  }
  showMentionList.value = false
}

const selectMention = (user) => {
  const name = user.nickname || user.username
  const beforeAt = newPostContent.value.substring(0, cursorPosition.value - mentionSearchTerm.value.length - 1)
  const after = newPostContent.value.substring(cursorPosition.value)
  newPostContent.value = beforeAt + '@' + name + ' ' + after
  showMentionList.value = false
}

const loadPosts = async (isLoadMore = false) => {
  if (isLoadMore) {
    isLoadingMore.value = true
  }
  try {
    const res = await request.get('/api/post/all-list', {
      params: { page: currentPage.value, size: pageSize }
    })
    const postRecords = res?.records || res || []
    const newPosts = postRecords.map(item => {
      const post = item.post || item
      return {
        id: post.id,
        userId: post.userId,
        content: post.content,
        images: post.images,
        likeCount: post.likeCount,
        createTime: post.createdAt || post.createTime,
        updateTime: post.updatedAt || post.updateTime,
        nickname: item.authorName || post.nickname || post.username,
        username: item.authorName || post.nickname || post.username,
        avatar: item.authorAvatar || post.avatar,
        hasLiked: item.hasLiked || false,
        isFavorited: false,
        commentCount: post.commentCount || 0
      }
    })

    if (isLoadMore) {
      posts.value = [...posts.value, ...newPosts]
    } else {
      posts.value = newPosts
    }

    const total = res?.total || 0
    hasMorePosts.value = posts.value.length < total

    if (userStore.isLoggedIn) {
      await loadFavoriteStatus()
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
} finally {
    isLoadingMore.value = false
  }
}

const loadMorePosts = () => {
  currentPage.value++
  loadPosts(true)
}

const loadFavoriteStatus = async () => {
  try {
    const favList = await request.get('/api/favorite/my-list?type=post')
    if (favList && favList.length > 0) {
      const favIds = new Set(favList.map(f => f.targetId))
      posts.value.forEach(post => {
        post.isFavorited = favIds.has(post.id)
      })
    }
  } catch (err) {
    ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
  }
}

const publishPost = async () => {
  if (!newPostContent.value.trim() && postImages.value.length === 0) return
  
  isPublishing.value = true
  try {
    // 1. 调用发布接口
    await request.post('/api/post/create', {
      content: newPostContent.value,
      images: postImages.value.join(',') // 图片用逗号分隔
    })
    
    ElMessage.success('发布成功！')
    newPostContent.value = ''
    postImages.value = []
    
    currentPage.value = 1
    hasMorePosts.value = true
    await loadPosts()

    // 3. 🌟 核心埋点：异步触发“发布动态”任务 (对应指南中的 业务流3)
    request.post('/api/task/trigger?conditionCode=publish_post')
      .then(res => {
        if (res && res.rewardCoins) {
           ElMessage.success(`🎉 完成发帖任务，金币 +${res.rewardCoins}！`)
           userStore.fetchUserInfo() // 刷新金币余额
        }
      }).catch(e => { /* 静默失败，不打扰用户 */ })

  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
} finally {
    isPublishing.value = false
  }
}

// 删除动态
const deletePost = async (postId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条动态吗？', '提示', { type: 'warning' })
    await request.delete(`/api/post/${postId}`)
    ElMessage.success('已删除')
    loadPosts()
  } catch (err) {
    // 取消删除
  }
}

// 开始编辑动态
const startEditPost = (post) => {
  editingPostId.value = post.id
  editingContent.value = post.content
}

// 取消编辑动态
const cancelEditPost = () => {
  editingPostId.value = null
  editingContent.value = ''
}

// 保存编辑后的动态
const saveEditPost = async (post, content) => {
  if (!content || !content.trim()) {
    ElMessage.warning('内容不能为空')
    return
  }
  
  try {
    await request.post(`/api/post/update/${post.id}`, { content: content.trim() })
    ElMessage.success('动态已更新')
    editingPostId.value = null
    editingContent.value = ''
    loadPosts()
  } catch (err) {
    ElMessage.error('更新失败')
  }
}

const handleImageUpload = () => {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/jpeg,image/png,image/gif,image/webp'
  input.onchange = async (e) => {
    const file = e.target.files[0]
    if (!file) return
    
    if (file.size > 10 * 1024 * 1024) {
      ElMessage.error('图片大小不能超过10MB！')
      return
    }
    
    isUploadingImage.value = true
    try {
      const formData = new FormData()
      formData.append('file', file)
      const imageUrl = await request.post('/api/post/upload-image', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      
      postImages.value.push(imageUrl)
      ElMessage.success('图片上传成功！')
    } catch (err) {
      ElMessage.error('图片上传失败')
    } finally {
      isUploadingImage.value = false
    }
  }
  input.click()
}

const emojiCategories = [
  { name: '😀 笑脸', emojis: '😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😙 🥲 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🫡 🤐 🤨 😐 😑 😶 🫥 😏 😒 🙄 😬 🤥 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🥵 🥶 🥴 😵 🤯 🤠 🥳 🥸 😎 🤓 🧐 😕 🫤 😟 🙁 😮 😯 😲 😳 🥺 🥹 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 ☠️ 💩 🤡 👹 👺 👻 👽 👾 🤖'.split(' ') },
  { name: '❤️ 爱心', emojis: '❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ☮️ ✝️ ☪️ 🕉️ ☸️ ✡️ 🔯 🕎 ☯️ 🕉️ ✝️ 🛐 ⚛️ 🕴️'.split(' ') },
  { name: '👍 手势', emojis: '👋 🤚 🖐️ ✋ 🖖 👌 🤌 🤏 ✌️ 🤞 🫰 🤟 🤘 🤙 👈 👉 👆 🖕 👇 ☝️ 🫵 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 🫶 👐 🤲 🤝 🙏 ✍️ 💅 🤳 💪 🦾 🦿 🦵 🦶 👂 🦻 👃 🧠 🫀 🫁 🦷 🦴 👀 👁️ 👅 👄 🫦'.split(' ') },
  { name: '🐱 动物', emojis: '🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐽 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🐤 🐣 🐥 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🐛 🦋 🐌 🐞 🐜 🦟 🦗 🕷️ 🕸️ 🦂 🐢 🐍 🦎 🦖 🦕 🐙 🦑 🦐 🦞 🦀 🐡 🐠 🐟 🐬 🐳 🐋 🦈 🐊 🐅 🐆 🦓 🦍 🦧 🐘 🦛 🦏 🐪 🐫 🦒 🦘 🐃 🐂 🐄 🐎 🐖 🐏 🐑 🦙 🐐 🦌 🐕 🐩 🦮 🐕‍🦺 🐈 🐈‍⬛ 🐓 🦃 🦚 🦜 🦢 🦩 🕊️ 🐇 🦝 🦨 🦡 🦦 🦥 🐁 🐀 🐿️ 🦔'.split(' ') },
  { name: '🌸 自然', emojis: '🌸 🌺 🌻 🌹 🌷 🌱 🌲 🌳 🌴 🌵 🌾 🌿 ☘️ 🍀 🍁 🍂 🍃 🍄 🌎 🌍 🌏 🌙 🌛 🌜 🌞 🌟 ⭐ 🌠 ☄️ 🌌 🔥 💧 🌊 🎵 🎶 🎤 🎧 🎺 🎸 🥁 🎹 🎻 🏆 🎯 🏅 🥇 🥈 🥉 ⚽ 🏀 🎳 🎱 🏈 🎮 🕹️ 🎲 🧩 🎪 🎭 🎨 🖌️ 🖍️ 📸 🎬 🎥 📽️ 🍿 🍕 🍔 🍟 🌭 🌮 🌯 🥗 🥘 🍜 🍝 🍣 🍱 🍖 🍗 🥩 🥓 🧀 🥚 🍳 🥞 🧇 🥯 🍞 🥐 🥨 🧁 🍰 🎂 🍮 🍭 🍬 🍫 🍿 🍩 🍪 🌰 🥜 🍯 🥛 🍵 🧃 🥤 🍺 🍻 🥂 🍷 🍸 🍹 🧊'.split(' ') },
  { name: '🎉 庆祝', emojis: '🎉 🎊 🎈 🎁 🎀 🎃 🎄 🎅 🤶 🧑‍🎄 🎋 🎍 🎎 🎏 🎐 🎑 🧧 🎀 🪅 🪆 🪄 🧨 ✨ 🌟 💫 ⭐ 🌠 🔮 🧿 💯 ✅ ❌ ⭕ ❗ ❓ ‼️ ⁉️ 🔴 🟠 🟡 🟢 🔵 🟣 ⚫ ⚪ 🟤 🔺 🔻 🔸 🔹 🔶 🔷 💠 💢 💥 💦 💫 🌀 🔃 🔄 🔙 🔚 🔛 🔝 🔜 🆕 🆓 🆙 🆗 🆒 🆖 🆘 🆚'.split(' ') },
]

const insertEmoji = (emoji) => {
  newPostContent.value += emoji
}

const previewImageUrl = ref('')

onMounted(async () => {
  await loadPosts()
  if (userStore.isLoggedIn) {
    await loadAllUsers()
    await userStore.fetchUserInfo()
  }
})

onUnmounted(() => {
  showMentionList.value = false
})
</script>

<style scoped>
.community-container { max-width: 1100px; margin: 0 auto; padding: 20px; color: #5c4b4d; }
.clickable-name { cursor: pointer; transition: 0.2s; }
.clickable-name:hover { color: #ff85a1; }

/* 头部横幅 */
.community-header { background: linear-gradient(135deg, #FFB6C1 0%, #FFD1DC 100%); border-radius: 20px; padding: 40px 50px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px; }
.header-content h1 { font-size: 2.2rem; margin: 0 0 10px 0; color: #5c4b4d; font-weight: 900; }
.header-content p { margin: 0; color: #7d6a6c; font-size: 1.1rem; }
.header-decor { font-size: 5rem; opacity: 0.8; }

/* 两栏布局 */
.community-layout { display: grid; grid-template-columns: 1fr 300px; gap: 30px; }

/* ======== 左侧：动态流 ======== */
.feed-section { display: flex; flex-direction: column; gap: 20px; }

/* 发布框 */
.publish-box { background: white; border-radius: 20px; padding: 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.publish-top { display: flex; gap: 15px; margin-bottom: 15px; }
.user-avatar { width: 45px; height: 45px; background: #FFF0F3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 1.5rem; flex-shrink: 0;}
.avatar-img { width: 100%; height: 100%; border-radius: 50%; object-fit: cover; }
.publish-box textarea { flex: 1; border: 1px solid #f0f0f0; border-radius: 12px; padding: 15px; font-size: 1rem; resize: none; outline: none; background: #fafafa; transition: 0.3s; font-family: inherit; }
.publish-box textarea:focus { border-color: #ffb6c1; background: white; box-shadow: 0 0 0 3px rgba(255,182,193,0.2); }
.publish-bottom { display: flex; justify-content: space-between; align-items: center; padding-left: 60px; }
.tool-btn { background: none; border: none; color: #8c7b7d; cursor: pointer; padding: 5px 10px; border-radius: 8px; transition: 0.3s; }
.tool-btn:hover { background: #f0f0f0; }
.tool-btn.active { background: #fff0f3; color: #ff85a1; }

.emoji-picker-panel {
  padding: 10px; border-top: 1px solid #f0f0f0;
  background: #fafafa; border-radius: 0 0 16px 16px;
}
.emoji-tabs { display: flex; gap: 4px; margin-bottom: 8px; flex-wrap: wrap; }
.emoji-tab {
  background: none; border: 1px solid #f0f0f0; cursor: pointer; font-size: 1rem;
  padding: 3px 8px; border-radius: 8px; transition: 0.2s;
}
.emoji-tab:hover { background: #fff0f3; }
.emoji-tab.active { background: #ff85a1; color: white; border-color: #ff85a1; }
.emoji-grid { display: flex; flex-wrap: wrap; gap: 2px; max-height: 150px; overflow-y: auto; }
.emoji-btn {
  background: none; border: none; cursor: pointer; font-size: 1.2rem;
  padding: 3px 4px; border-radius: 6px; transition: 0.15s; line-height: 1.3;
}
.emoji-btn:hover { background: #fff0f3; transform: scale(1.2); }
.btn-publish { background: #ff85a1; color: white; border: none; padding: 10px 25px; border-radius: 20px; font-weight: bold; cursor: pointer; transition: 0.3s; }
.btn-publish:disabled { background: #f5c6cb; cursor: not-allowed; }
.not-logged-in { text-align: center; color: #bbaaaa; padding: 40px; }
.btn-primary { background: #ff85a1; color: white; border: none; padding: 10px 30px; border-radius: 20px; margin-top: 15px; cursor: pointer; font-weight: bold; }

/* 动态列表 */
.post-list { display: flex; flex-direction: column; gap: 20px; }
.post-card { background: white; border-radius: 20px; padding: 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.post-header { display: flex; align-items: center; gap: 12px; margin-bottom: 15px; }
.post-avatar-mini { width: 40px; height: 40px; background: #FFF0F3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 1.2rem; overflow: hidden; }
.post-meta { flex: 1; display: flex; flex-direction: column; }
.post-author { font-weight: bold; font-size: 1rem; }
.post-time { font-size: 0.8rem; color: #bbaaaa; }
.post-actions-buttons { display: flex; gap: 8px; }
.btn-edit, .btn-delete { background: none; border: none; color: #ccc; cursor: pointer; font-size: 1rem; opacity: 0.5; transition: 0.3s; }
.btn-edit:hover, .btn-delete:hover { opacity: 1; color: #ff85a1; }
.post-edit-time { font-size: 0.75rem; color: #999; }
.edit-textarea { width: 100%; border: 1px solid #ffb6c1; border-radius: 12px; padding: 15px; font-size: 1rem; resize: none; outline: none; background: #fffafb; font-family: inherit; }
.edit-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 10px; }
.btn-cancel-edit { background: #f5f5f5; color: #666; border: none; padding: 8px 20px; border-radius: 20px; cursor: pointer; transition: 0.3s; }
.btn-cancel-edit:hover { background: #e0e0e0; }
.btn-save-edit { background: #ff85a1; color: white; border: none; padding: 8px 20px; border-radius: 20px; cursor: pointer; font-weight: bold; transition: 0.3s; }
.btn-save-edit:hover { background: #ff6b8e; }

.post-body { margin-bottom: 15px; padding-left: 52px; }
.post-text { line-height: 1.6; color: #4a4a4a; margin: 0 0 10px 0; white-space: pre-wrap; word-break: break-word;}
.post-text :deep(img) { max-width: 120px !important; max-height: 120px !important; border-radius: 8px; object-fit: cover; vertical-align: middle; display: inline-block; }
.post-images { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 8px; }
.post-images img { width: 80px; height: 80px; border-radius: 8px; object-fit: cover; border: 1px solid #f0f0f0; cursor: pointer; transition: 0.2s; }
.post-images img:hover { opacity: 0.85; }

.image-preview-list { display: flex; gap: 10px; padding: 10px; flex-wrap: wrap; }
.preview-item { position: relative; width: 80px; height: 80px; border-radius: 8px; overflow: hidden; border: 1px solid #f0f0f0; }
.preview-item img { width: 100%; height: 100%; object-fit: cover; }
.remove-image { position: absolute; top: 2px; right: 2px; width: 20px; height: 20px; border-radius: 50%; background: rgba(0,0,0,0.6); color: white; border: none; cursor: pointer; font-size: 14px; line-height: 1; display: flex; align-items: center; justify-content: center; }

.post-actions { display: flex; gap: 30px; padding-left: 52px; color: #8c7b7d; }
.action-item { display: flex; align-items: center; gap: 6px; cursor: pointer; transition: 0.3s; font-size: 0.95rem; }
.action-item:hover, .action-item.active { color: #ff85a1; }
.action-item.active .icon { transform: scale(1.1); }

/* 评论区 */
.comments-section { margin-top: 20px; padding-left: 52px; border-top: 1px dashed #f0f0f0; padding-top: 15px; }
.comment-input-area { display: flex; gap: 10px; margin-bottom: 15px; }
.comment-input-area input { flex: 1; border: 1px solid #f0f0f0; border-radius: 20px; padding: 8px 15px; outline: none; background: #fafafa; }
.comment-input-area input:focus { border-color: #ffb6c1; }
.btn-send-comment { background: #ff85a1; color: white; border: none; border-radius: 20px; padding: 0 20px; cursor: pointer; font-weight: bold; }

.comment-list { display: flex; flex-direction: column; gap: 12px; font-size: 0.9rem; }
.comment-item { background: #fdfdfd; padding: 10px 15px; border-radius: 12px; display: flex; gap: 10px; align-items: flex-start; }
.comment-avatar { width: 24px; height: 24px; background: #FFF0F3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 0.8rem; overflow: hidden; flex-shrink: 0; }
.comment-body { flex: 1; }
.comment-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.comment-user { font-weight: bold; color: #5c4b4d; }
.comment-content { color: #555; }
.comment-time { font-size: 0.75rem; color: #ccc; }
.no-comments { text-align: center; color: #ccc; font-size: 0.85rem; padding: 10px 0; }

.empty-feed { text-align: center; padding: 60px 0; color: #bbaaaa; }
.empty-icon { font-size: 4rem; display: block; margin-bottom: 15px; }

.load-more-wrapper { text-align: center; padding: 20px 0; }
.btn-load-more { background: #fff0f3; color: #ff85a1; border: 1px solid #ffe0e8; padding: 10px 30px; border-radius: 20px; font-weight: bold; cursor: pointer; transition: 0.3s; }
.btn-load-more:hover { background: #ff85a1; color: white; border-color: #ff85a1; }
.loading-text, .no-more-text { color: #bbaaaa; font-size: 0.9rem; }

/* ======== 右侧：边栏 ======== */
.sidebar-section { display: flex; flex-direction: column; gap: 20px; }
.side-widget { background: white; border-radius: 20px; padding: 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.user-widget { text-align: center; }
.w-avatar { width: 70px; height: 70px; background: #FFF0F3; border-radius: 50%; display: flex; justify-content: center; align-items: center; font-size: 2rem; margin: 0 auto 15px auto; }
.user-widget h3 { margin: 0 0 5px 0; }
.w-sig { font-size: 0.85rem; color: #bbaaaa; margin-bottom: 20px; }
.w-stats { display: flex; justify-content: center; border-top: 1px solid #f0f0f0; padding-top: 15px; }
.s-item { display: flex; flex-direction: column; align-items: center; }
.s-item strong { font-size: 1.2rem; color: #ff85a1; }
.s-item span { font-size: 0.8rem; color: #8c7b7d; }

.notice-widget h3 { margin: 0 0 15px 0; font-size: 1.1rem; color: #5c4b4d; border-bottom: 1px dashed #f0f0f0; padding-bottom: 10px; }
.notice-widget ul { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 12px; font-size: 0.95rem; color: #7d6a6c; }

/* 动画 */
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* @提及功能样式 */
.mention-highlight { color: #ff85a1; font-weight: 600; background: rgba(255, 133, 161, 0.1); padding: 0 4px; border-radius: 4px; cursor: pointer; }
.mention-highlight:hover { background: rgba(255, 133, 161, 0.2); }

.mention-dropdown { position: absolute; top: 100%; left: 60px; background: white; border: 1px solid #f0f0f0; border-radius: 12px; box-shadow: 0 4px 20px rgba(0,0,0,0.1); z-index: 100; max-height: 200px; overflow-y: auto; min-width: 180px; }
.mention-item { display: flex; align-items: center; gap: 10px; padding: 10px 15px; cursor: pointer; transition: 0.2s; }
.mention-item:hover { background: #FFF0F3; }
.mention-avatar { width: 28px; height: 28px; border-radius: 50%; object-fit: cover; }
.mention-avatar-placeholder { width: 28px; height: 28px; background: #FFF0F3; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 14px; }
.mention-name { font-size: 0.9rem; color: #5c4b4d; }
.mention-loading { padding: 15px; text-align: center; color: #bbaaaa; font-size: 0.85rem; }
.mention-empty { padding: 12px 15px; text-align: center; color: #bbaaaa; font-size: 0.85rem; }

.comment-input-wrapper { position: relative; flex: 1; }
.comment-mention { left: 0; top: 100%; }

.publish-top { position: relative; }

/* ====== 深色主题适配 ====== */

</style>

<style>
.post-text img { max-width: 120px !important; max-height: 120px !important; border-radius: 8px !important; object-fit: cover !important; vertical-align: middle; display: inline-block; cursor: pointer; }
.post-text img:hover { opacity: 0.85; }

.image-preview-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.7); display: flex; justify-content: center; align-items: center; z-index: 9999; }
.image-preview-box { position: relative; max-width: 90vw; max-height: 90vh; }
.image-preview-box img { max-width: 90vw; max-height: 85vh; border-radius: 12px; object-fit: contain; }
.image-preview-close { position: absolute; top: -12px; right: -12px; width: 32px; height: 32px; border-radius: 50%; background: rgba(0,0,0,0.6); color: white; border: none; cursor: pointer; font-size: 1rem; display: flex; align-items: center; justify-content: center; }
.image-preview-close:hover { background: rgba(0,0,0,0.8); }
.fade-enter-active, .fade-leave-active { transition: opacity 0.25s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>

<style>
:root[data-theme="dark"] .community-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .community-header { background: linear-gradient(135deg, #2a1a3e 0%, #3a2545 100%); }
:root[data-theme="dark"] .header-content h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .header-content p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .publish-box { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .user-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .publish-box textarea { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .publish-box textarea:focus { background: var(--cute-hover-bg); border-color: var(--cute-primary); box-shadow: 0 0 0 3px rgba(255,133,161,0.15); }
:root[data-theme="dark"] .tool-btn { color: var(--cute-text-sub); }
:root[data-theme="dark"] .tool-btn:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .tool-btn.active { background: var(--cute-tag-bg); color: var(--cute-primary); }
:root[data-theme="dark"] .emoji-picker-panel { background: var(--cute-input-bg); border-top-color: var(--cute-border); }
:root[data-theme="dark"] .emoji-tab { border-color: var(--cute-border); color: var(--cute-text-sub); }
:root[data-theme="dark"] .emoji-tab:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .emoji-tab.active { background: var(--cute-primary); color: white; border-color: var(--cute-primary); }
:root[data-theme="dark"] .emoji-btn:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .not-logged-in { color: var(--cute-text-sub); }
:root[data-theme="dark"] .post-card { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .post-avatar-mini { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .post-time { color: var(--cute-text-sub); }
:root[data-theme="dark"] .btn-edit, :root[data-theme="dark"] .btn-delete { color: var(--cute-border); }
:root[data-theme="dark"] .post-edit-time { color: var(--cute-text-sub); }
:root[data-theme="dark"] .edit-textarea { background: var(--cute-input-bg); color: var(--cute-text-main); border-color: var(--cute-primary); }
:root[data-theme="dark"] .btn-cancel-edit { background: var(--cute-input-bg); color: var(--cute-text-main); }
:root[data-theme="dark"] .btn-cancel-edit:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .post-text { color: var(--cute-text-main); }
:root[data-theme="dark"] .post-images img { border-color: var(--cute-border); }
:root[data-theme="dark"] .preview-item { border-color: var(--cute-border); }
:root[data-theme="dark"] .post-actions { color: var(--cute-text-sub); }
:root[data-theme="dark"] .comments-section { border-top-color: var(--cute-border); }
:root[data-theme="dark"] .comment-input-area input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-item { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .comment-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .comment-user { color: var(--cute-text-main); }
:root[data-theme="dark"] .comment-content { color: var(--cute-text-sub); }
:root[data-theme="dark"] .comment-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .no-comments { color: var(--cute-text-sub); }
:root[data-theme="dark"] .empty-feed { color: var(--cute-text-sub); }
:root[data-theme="dark"] .side-widget { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .w-avatar { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .w-sig { color: var(--cute-text-sub); }
:root[data-theme="dark"] .w-stats { border-top-color: var(--cute-border); }
:root[data-theme="dark"] .s-item span { color: var(--cute-text-sub); }
:root[data-theme="dark"] .notice-widget h3 { color: var(--cute-text-main); border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .notice-widget ul { color: var(--cute-text-sub); }
:root[data-theme="dark"] .mention-dropdown { background: var(--cute-bg-card); border-color: var(--cute-border); box-shadow: var(--cute-shadow); }
:root[data-theme="dark"] .mention-item:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .mention-avatar-placeholder { background: var(--cute-tag-bg); }
:root[data-theme="dark"] .mention-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .mention-loading { color: var(--cute-text-sub); }
:root[data-theme="dark"] .mention-empty { color: var(--cute-text-sub); }
:root[data-theme="dark"] .mention-highlight { background: rgba(255, 133, 161, 0.2); }
:root[data-theme="dark"] .mention-highlight:hover { background: rgba(255, 133, 161, 0.35); }
</style>
