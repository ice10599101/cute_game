<template>
  <div class="message-container">
    <div class="message-sidebar">
      <div class="sidebar-header">
        <h2>💬 私信</h2>
        <span class="unread-badge" v-if="totalUnread > 0">{{ totalUnread }}</span>
      </div>
      <div class="conversation-list">
        <div 
          v-for="conv in conversations" 
          :key="conv.userId"
          class="conversation-item"
          :class="{ active: selectedUserId === conv.userId }"
          @click="selectConversation(conv)"
        >
          <div class="conv-avatar">
            <img v-if="conv.avatar" :src="getFullUrl(conv.avatar)" alt="头像" />
            <span v-else>🐱</span>
          </div>
          <div class="conv-info">
            <div class="conv-name">{{ conv.nickname || '萌友' }}</div>
            <div class="conv-last-msg">{{ conv.lastMessage }}</div>
          </div>
          <div class="conv-meta">
            <div class="conv-time">{{ formatTime(conv.lastMessageTime) }}</div>
            <div class="conv-unread" v-if="conv.unreadCount > 0">{{ conv.unreadCount }}</div>
          </div>
        </div>
        <div v-if="conversations.length === 0" class="empty-tip">
          暂无私信，快去和其他萌友聊天吧~
        </div>
      </div>
    </div>

    <div class="message-main">
      <div v-if="selectedUserId" class="chat-area">
        <div class="chat-header">
          <div class="chat-user-info">
            <span class="chat-avatar">{{ selectedUser.avatar ? '👤' : '🐱' }}</span>
            <span class="chat-name">{{ selectedUser.nickname || '萌友' }}</span>
          </div>
          <button class="btn-block" @click="handleBlock" v-if="!isBlocked">
            🚫 拉黑
          </button>
          <button class="btn-unblock" @click="handleUnblock" v-else>
            ✅ 解除拉黑
          </button>
        </div>

        <div class="chat-messages" ref="messageList">
          <div 
            v-for="msg in messages" 
            :key="msg.id"
            class="message-item"
            :class="{ mine: msg.senderId === currentUserId }"
          >
            <div class="msg-avatar">
              <img v-if="msg.senderAvatar" :src="getFullUrl(msg.senderAvatar)" alt="头像" />
              <span v-else>🐱</span>
            </div>
            <div class="msg-content">
              <div class="msg-text">
                <template v-if="msg.content.startsWith('[图片]')">
                  <img :src="getFullUrl(msg.content.substring(4))" alt="图片消息" class="message-image" @click="previewImage(msg.content.substring(4))" />
                </template>
                <template v-else>{{ msg.content }}</template>
              </div>
              <div class="msg-time">{{ formatTime(msg.createdAt) }}</div>
            </div>
          </div>
        </div>

        <div class="chat-input">
          <button class="image-btn" @click="handleImageUpload" :disabled="isBlocked" title="发送图片">
            🖼️
          </button>
          <input 
            v-model="newMessage" 
            @keyup.enter="sendMessage"
            placeholder="输入消息..."
            :disabled="isBlocked"
          />
          <button @click="sendMessage" :disabled="!newMessage.trim() || isBlocked">
            发送
          </button>
        </div>
      </div>

      <div v-else class="no-chat-selected">
        <div class="empty-icon">💬</div>
        <p>选择一个会话开始聊天</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import { getFullUrl } from '../utils/url'
import { formatTime } from '../utils/time'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const currentUserId = ref(null)
const conversations = ref([])
const selectedUserId = ref(null)
const selectedUser = ref({})
const messages = ref([])
const newMessage = ref('')
const totalUnread = ref(0)
const isBlocked = ref(false)
const messageList = ref(null)
const isUploadingImage = ref(false)


const loadConversations = async () => {
  try {
    const res = await request.get('/api/message/conversations')
    conversations.value = res || []
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const loadUnreadCount = async () => {
  try {
    const res = await request.get('/api/message/unread-count')
    totalUnread.value = res || 0
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const selectConversation = async (conv) => {
  selectedUserId.value = conv.userId
  selectedUser.value = conv
  
  await loadMessages()
  await markAsRead()
  
  if (conv.unreadCount > 0) {
    conv.unreadCount = 0
    await loadUnreadCount()
  }
}

const loadMessages = async () => {
  if (!selectedUserId.value) return
  
  try {
    const res = await request.get('/api/message/conversation', {
      params: { otherUserId: selectedUserId.value, page: 1, size: 50 }
    })
    messages.value = (res || []).reverse()
    
    await nextTick()
    if (messageList.value) {
      messageList.value.scrollTop = messageList.value.scrollHeight
    }
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const markAsRead = async () => {
  if (!selectedUserId.value) return
  
  try {
    await request.post('/api/message/mark-read', null, {
      params: { otherUserId: selectedUserId.value }
    })
  } catch (err) {
  ElMessage.error(typeof err === 'string' ? err : (err.message || '操作失败'))
}
}

const sendMessage = async () => {
  if (!newMessage.value.trim() || !selectedUserId.value) return
  
  try {
    await request.post('/api/message/send', null, {
      params: { 
        receiverId: selectedUserId.value, 
        content: newMessage.value.trim() 
      }
    })
    
    newMessage.value = ''
    await loadMessages()
    await loadConversations()
  } catch (err) {
    ElMessage.error(err.message || '发送失败')
  }
}

const handleImageUpload = () => {
  if (!selectedUserId.value) return
  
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
      await request.post('/api/message/send-image', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
        params: { receiverId: selectedUserId.value }
      })
      
      ElMessage.success('图片发送成功！')
      await loadMessages()
      await loadConversations()
    } catch (err) {
      ElMessage.error(err.message || '图片发送失败')
    } finally {
      isUploadingImage.value = false
    }
  }
  input.click()
}

const previewImage = (url) => {
  window.open(getFullUrl(url), '_blank')
}

const handleBlock = async () => {
  try {
    await request.post('/api/blacklist/add', null, {
      params: { blockedUserId: selectedUserId.value }
    })
    isBlocked.value = true
    ElMessage.success('已拉黑该用户')
  } catch (err) {
    ElMessage.error(err.message || '拉黑失败')
  }
}

const handleUnblock = async () => {
  try {
    await request.post('/api/blacklist/remove', null, {
      params: { blockedUserId: selectedUserId.value }
    })
    isBlocked.value = false
    ElMessage.success('已解除拉黑')
  } catch (err) {
    ElMessage.error(err.message || '解除拉黑失败')
  }
}

onMounted(async () => {
  if (!userStore.userInfo) await userStore.fetchUserInfo()
  currentUserId.value = userStore.userInfo?.id
  await loadConversations()
  await loadUnreadCount()
  
  // 如果 URL 中有 userId 参数，自动打开与该用户的会话
  const userIdFromUrl = route.query.userId
  if (userIdFromUrl) {
    // 检查是否已在会话列表中
    const existingConv = conversations.value.find(c => c.userId === parseInt(userIdFromUrl))
    if (existingConv) {
      await selectConversation(existingConv)
    } else {
      // 如果不在会话列表中，创建新会话
      selectedUserId.value = parseInt(userIdFromUrl)
      // 加载用户信息
      try {
        const res = await request.get(`/api/user/public-profile?userId=${userIdFromUrl}`)
        if (res) {
          selectedUser.value = {
            userId: res.id,
            nickname: res.nickname || res.username,
            avatar: res.avatar
          }
          // 加载聊天记录（可能为空）
          await loadMessages()
        }
      } catch (err) {
        ElMessage.error('用户不存在')
      }
    }
  }
})
</script>

<style scoped>
.message-container {
  display: flex;
  height: calc(100vh - 80px);
  background: #f5f5f5;
  max-width: 1200px;
  margin: 0 auto;
}

.message-sidebar {
  width: 300px;
  background: white;
  border-right: 1px solid #e0e0e0;
  display: flex;
  flex-direction: column;
}

.sidebar-header {
  padding: 20px;
  border-bottom: 1px solid #e0e0e0;
  display: flex;
  align-items: center;
  gap: 10px;
}

.sidebar-header h2 {
  margin: 0;
  font-size: 1.2rem;
  color: #333;
}

.unread-badge {
  background: #ff4d4f;
  color: white;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 0.8rem;
}

.conversation-list {
  flex: 1;
  overflow-y: auto;
}

.conversation-item {
  display: flex;
  align-items: center;
  padding: 15px 20px;
  cursor: pointer;
  transition: background 0.3s;
  border-bottom: 1px solid #f0f0f0;
}

.conversation-item:hover {
  background: #f5f5f5;
}

.conversation-item.active {
  background: #e6f7ff;
}

.conv-avatar {
  width: 45px;
  height: 45px;
  border-radius: 50%;
  background: #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.5rem;
  overflow: hidden;
  margin-right: 12px;
}

.conv-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.conv-info {
  flex: 1;
  overflow: hidden;
}

.conv-name {
  font-weight: bold;
  color: #333;
  margin-bottom: 4px;
}

.conv-last-msg {
  font-size: 0.85rem;
  color: #999;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.conv-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
}

.conv-time {
  font-size: 0.75rem;
  color: #999;
}

.conv-unread {
  background: #ff4d4f;
  color: white;
  padding: 2px 6px;
  border-radius: 10px;
  font-size: 0.75rem;
}

.empty-tip {
  padding: 40px 20px;
  text-align: center;
  color: #999;
}

.message-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: white;
}

.chat-area {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.chat-header {
  padding: 15px 20px;
  border-bottom: 1px solid #e0e0e0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chat-user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.chat-avatar {
  font-size: 1.5rem;
}

.chat-name {
  font-weight: bold;
  font-size: 1.1rem;
}

.btn-block, .btn-unblock {
  padding: 6px 12px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 0.85rem;
}

.btn-block {
  background: #fff1f0;
  color: #ff4d4f;
}

.btn-unblock {
  background: #f6ffed;
  color: #52c41a;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #fafafa;
}

.message-item {
  display: flex;
  margin-bottom: 20px;
}

.message-item.mine {
  flex-direction: row-reverse;
}

.msg-avatar {
  width: 35px;
  height: 35px;
  border-radius: 50%;
  background: #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.2rem;
  overflow: hidden;
  flex-shrink: 0;
}

.msg-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.msg-content {
  max-width: 60%;
  margin: 0 10px;
}

.msg-text {
  padding: 10px 15px;
  border-radius: 8px;
  background: white;
  word-wrap: break-word;
}

.message-item.mine .msg-text {
  background: #1890ff;
  color: white;
}

.message-image {
  max-width: 200px;
  max-height: 200px;
  border-radius: 8px;
  cursor: pointer;
  transition: transform 0.2s;
}

.message-image:hover {
  transform: scale(1.05);
}

.msg-time {
  font-size: 0.75rem;
  color: #999;
  margin-top: 5px;
  text-align: right;
}

.message-item.mine .msg-time {
  text-align: left;
}

.chat-input {
  padding: 15px 20px;
  border-top: 1px solid #e0e0e0;
  display: flex;
  gap: 10px;
}

.chat-input .image-btn {
  padding: 10px 12px;
  background: #f5f5f5;
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  cursor: pointer;
  font-size: 1.2rem;
}

.chat-input .image-btn:hover {
  background: #e6f7ff;
  border-color: #1890ff;
}

.chat-input .image-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.chat-input input {
  flex: 1;
  padding: 10px 15px;
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  outline: none;
}

.chat-input input:focus {
  border-color: #40a9ff;
}

.chat-input button {
  padding: 10px 20px;
  background: #1890ff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.chat-input button:disabled {
  background: #d9d9d9;
  cursor: not-allowed;
}

.no-chat-selected {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #999;
}

.empty-icon {
  font-size: 4rem;
  margin-bottom: 20px;
}
</style>

<style scoped>
/* ====== MessageView 深色主题适配 ====== */
</style>

<style>
:root[data-theme="dark"] .message-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .chat-sidebar { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .sidebar-header { border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .search-input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .search-input::placeholder { color: var(--cute-text-sub); }
:root[data-theme="dark"] .user-item:hover, :root[data-theme="dark"] .user-item.active { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .user-name { color: var(--cute-text-main); }
:root[data-theme="dark"] .last-msg { color: var(--cute-text-sub); }
:root[data-theme="dark"] .msg-time { color: var(--cute-text-sub); opacity: 0.6; }
:root[data-theme="dark"] .unread-badge { background: var(--cute-primary); }
:root[data-theme="dark"] .chat-main { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .chat-header-info h3 { color: var(--cute-text-main); }
:root[data-theme="dark"] .chat-header-info p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .messages-area { background: var(--cute-bg); }
:root[data-theme="dark"] .message-bubble.sent { background: linear-gradient(135deg, #ff85a1, #ff6b8e) !important; color: white !important; }
:root[data-theme="dark"] .message-bubble.received { background: var(--cute-hover-bg) !important; color: var(--cute-text-main) !important; }
:root[data-theme="dark"] .message-time { color: var(--cute-text-sub); }
:root[data-theme="dark"] .input-area { background: var(--cute-bg-card); border-top-color: var(--cute-border); }
:root[data-theme="dark"] .msg-input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
:root[data-theme="dark"] .empty-chat p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .conversation-item:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .send-btn { background: var(--cute-primary); }
:root[data-theme="dark"] .image-btn:hover, :root[data-theme="dark"] .emoji-btn:hover { background: var(--cute-hover-bg); }
</style>
