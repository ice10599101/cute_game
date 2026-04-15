<template>
  <div class="blog-editor-container">
    <div class="editor-header">
      <h1>{{ isEdit ? '编辑博客' : '写博客' }} ✍️</h1>
      <div class="header-actions">
        <button class="btn-preview" @click="showPreview = true">
          👁️ 预览
        </button>
        <button class="btn-draft" @click="saveBlog(0)" :disabled="isSaving">
          {{ isSaving ? '保存中...' : '保存草稿' }}
        </button>
        <button class="btn-publish" @click="saveBlog(1)" :disabled="isSaving">
          {{ isSaving ? '发布中...' : '发布博客' }}
        </button>
      </div>
    </div>

    <div class="editor-body">
      <div class="editor-main">
        <input
          v-model="form.title"
          class="title-input"
          placeholder="请输入博客标题..."
          maxlength="200"
        />

        <div class="editor-wrapper">
          <Toolbar
            :editor="editorRef"
            :defaultConfig="toolbarConfig"
            mode="default"
            class="editor-toolbar"
          />
          <div class="emoji-bar">
            <button class="emoji-bar-toggle" @click="showEmojiPanel = !showEmojiPanel">{{ showEmojiPanel ? '收起表情 😊' : '更多表情 😊' }}</button>
            <div class="emoji-bar-panel" v-if="showEmojiPanel">
              <div class="emoji-tabs">
                <button class="emoji-tab" :class="{ active: activeEmojiTab === idx }" v-for="(cat, idx) in emojiCategories" :key="idx" @click="activeEmojiTab = idx">{{ cat.name }}</button>
              </div>
              <div class="emoji-grid">
                <button class="emoji-btn" v-for="e in emojiCategories[activeEmojiTab].emojis" :key="e" @click="insertEmojiToEditor(e)">{{ e }}</button>
              </div>
            </div>
          </div>
          <Editor
            v-model="form.content"
            :defaultConfig="editorConfig"
            mode="default"
            class="editor-content"
            @onCreated="handleEditorCreated"
          />
        </div>
      </div>

      <div class="editor-sidebar">
        <div class="side-section">
          <h3>封面图片</h3>
          <div class="cover-upload" @click="handleCoverUpload">
            <img v-if="form.coverImage" :src="getFullUrl(form.coverImage)" alt="封面" class="cover-preview" />
            <div v-else class="cover-placeholder">
              <span>📷</span>
              <p>点击上传封面</p>
            </div>
          </div>
          <button v-if="form.coverImage" class="btn-remove-cover" @click="form.coverImage = ''">移除封面</button>
        </div>

        <div class="side-section">
          <h3>摘要</h3>
          <textarea
            v-model="form.summary"
            class="summary-input"
            placeholder="写一段简短的摘要..."
            rows="3"
            maxlength="500"
            @input="summaryManuallyEdited = true"
          ></textarea>
        </div>

        <div class="side-section">
          <h3>分类</h3>
          <select v-model="form.category" class="category-select">
            <option value="">请选择分类</option>
            <option v-for="cat in categories" :key="cat" :value="cat">{{ cat }}</option>
          </select>
        </div>

        <div class="side-section">
          <h3>标签</h3>
          <div class="tags-input-area">
            <div class="tags-list">
              <span class="tag-item" v-for="(tag, idx) in form.tags" :key="idx">
                {{ tag }}
                <button class="tag-remove" @click="form.tags.splice(idx, 1)">×</button>
              </span>
            </div>
            <div class="tag-input-row">
              <input
                v-model="tagInput"
                class="tag-input"
                placeholder="输入标签后回车"
                @keyup.enter="addTag"
              />
            </div>
          </div>
        </div>
      </div>
    </div>

    <transition name="fade">
      <div class="preview-overlay" v-if="showPreview" @click.self="showPreview = false">
        <div class="preview-dialog">
          <div class="preview-dialog-header">
            <h3>预览 👁️</h3>
            <button class="preview-close-btn" @click="showPreview = false">✕</button>
          </div>
          <div class="preview-dialog-body">
            <h1 class="preview-title">{{ form.title || '未命名博客' }}</h1>
            <div class="preview-content" v-html="form.content"></div>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, shallowRef, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage } from 'element-plus'
import '@wangeditor/editor/dist/css/style.css'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { getFullUrl } from '../utils/url'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => !!route.params.id)
const isSaving = ref(false)
const showPreview = ref(false)
const tagInput = ref('')
const summaryManuallyEdited = ref(false)

const categories = ['游戏攻略', '技术分享', '生活随笔', '创意灵感', '金融股票']

const form = ref({
  title: '',
  content: '',
  coverImage: '',
  summary: '',
  category: '',
  tags: [],
  status: 0
})

// wangEditor 实例
const editorRef = shallowRef(null)
const showEmojiPanel = ref(false)
const activeEmojiTab = ref(0)

const emojiCategories = [
  { name: '😀 笑脸', emojis: '😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😙 🥲 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🫡 🤐 🤨 😐 😑 😶 🫥 😏 😒 🙄 😬 🤥 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🥵 🥶 🥴 😵 🤯 🤠 🥳 🥸 😎 🤓 🧐 😕 🫤 😟 🙁 😮 😯 😲 😳 🥺 🥹 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 ☠️ 💩 🤡 👹 👺 👻 👽 👾 🤖'.split(' ') },
  { name: '❤️ 爱心', emojis: '❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ☮️ ✝️ ☪️ 🕉️ ☸️ ✡️ 🔯 🕎 ☯️ 🛐 ⚛️'.split(' ') },
  { name: '👍 手势', emojis: '👋 🤚 🖐️ ✋ 🖖 👌 🤌 🤏 ✌️ 🤞 🫰 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ 🫵 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 🫶 👐 🤲 🤝 🙏 ✍️ 💅 🤳 💪 🦾'.split(' ') },
  { name: '🐱 动物', emojis: '🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🦆 🦅 🦉 🐺 🐴 🦄 🐝 🐛 🦋 🐌 🐞 🐢 🐍 🦎 🦖 🦕 🐙 🦑 🐬 🐳 🐋 🦈 🐘 🦒 🐇 🦝 🦔'.split(' ') },
  { name: '🌸 自然', emojis: '🌸 🌺 🌻 🌹 🌷 🌱 🌲 🌳 🌴 🌵 🌾 🌿 ☘️ 🍀 🍁 🍂 🍃 🍄 🌙 ⭐ 🌟 💫 ✨ 🔥 💧 🌊 🎵 🎶 🎤 🎧 🎸 🥁 🎹 🎻 🏆 🎯 🏅 ⚽ 🏀 🎮 🎲 🧩 🎨 📸 🎬 🍿 🍕 🍔 🍟 🌮 🍜 🍣 🍱 🍖 🧀 🍳 🥞 🍰 🎂 🍭 🍬 🍫 🍩 🍪 🍯 🍵 🥤 🍺 🍻 🥂 🍷'.split(' ') },
  { name: '🎉 庆祝', emojis: '🎉 🎊 🎈 🎁 🎀 🎃 🎄 🎅 🧨 ✅ ❌ ⭕ ❗ ❓ 💯 🔴 🟠 🟡 🟢 🔵 🟣 ⚫ ⚪ 💢 💥 💦 🌀 🔃 🔄 🆕 🆓 🆙 🆗 🆒 🆘 🆚'.split(' ') },
]

const insertEmojiToEditor = (emoji) => {
  if (editorRef.value) {
    editorRef.value.insertText(emoji)
  }
}

const handleEditorCreated = (editor) => {
  editorRef.value = editor
}

// 工具栏配置
const toolbarConfig = {
  excludeKeys: [
    'group-video',
  ],
}

// 编辑器配置
const editorConfig = {
  placeholder: '开始写作吧...支持直接粘贴图片和富文本内容',
  MENU_CONF: {
    uploadImage: {
      // 自定义上传（插入图片和粘贴图片都走此配置）
      async customUpload(file, insertFn) {
        try {
          const formData = new FormData()
          formData.append('file', file)
          const imageUrl = await request.post('/api/blog/upload-image', formData, {
            headers: { 'Content-Type': 'multipart/form-data' }
          })
          insertFn(getFullUrl(imageUrl), file.name, '')
        } catch (err) {
          ElMessage.error('图片上传失败')
        }
      },
      maxFileSize: 10 * 1024 * 1024,
      allowedFileTypes: ['image/*'],
    },
    codeSelectLang: {
      codeLangs: [
        { text: 'CSS', value: 'css' },
        { text: 'HTML', value: 'html' },
        { text: 'XML', value: 'xml' },
        { text: 'JavaScript', value: 'javascript' },
        { text: 'TypeScript', value: 'typescript' },
        { text: 'Java', value: 'java' },
        { text: 'Python', value: 'python' },
        { text: 'C', value: 'c' },
        { text: 'C++', value: 'cpp' },
        { text: 'C#', value: 'csharp' },
        { text: 'PHP', value: 'php' },
        { text: 'Go', value: 'go' },
        { text: 'Shell', value: 'shell' },
        { text: 'SQL', value: 'sql' },
        { text: 'JSON', value: 'json' },
      ]
    },
    color: {
      colors: [
        '#000000', '#333333', '#666666', '#999999', '#cccccc',
        '#ff0000', '#ff6b8e', '#ff85a1', '#ffb6c1', '#ffd1dc',
        '#ff8800', '#ffaa00', '#ffcc00', '#ffff00',
        '#00cc00', '#00ff00', '#00cc88', '#00ffcc',
        '#0088ff', '#00ccff', '#00ffff', '#88ccff',
        '#8800ff', '#aa00ff', '#cc88ff', '#ff88ff',
        '#ffffff', '#f5f5f5', '#eeeeee', '#dddddd',
      ]
    },
    bgColor: {
      colors: [
        '#000000', '#333333', '#666666', '#999999',
        '#ff0000', '#ff6b8e', '#ff85a1', '#ffb6c1',
        '#ff8800', '#ffaa00', '#ffcc00', '#ffff00',
        '#00cc00', '#00ff00', '#00cc88', '#00ffcc',
        '#0088ff', '#00ccff', '#00ffff', '#88ccff',
        '#8800ff', '#aa00ff', '#cc88ff', '#ff88ff',
        '#ffffff', '#f5f5f5', '#eeeeee', '#dddddd',
      ]
    },
    fontFamily: {
      fontFamilyList: [
        '黑体', '楷体', '宋体', '仿宋',
        'Arial', 'Tahoma', 'Verdana', 'Times New Roman',
        'Consolas', 'Monaco',
      ]
    },
    fontSize: {
      fontSizeList: [
        '12px', '14px', '16px', '18px', '20px',
        '24px', '28px', '32px', '36px',
      ]
    },
    emotion: {
      emotions: '😀 😂 🤣 😊 😍 🥰 😘 😜 😝 😎 🤗 🤔 😏 😒 🙄 😤 😡 🥺 😢 😭 😱 🤯 🥳 😴 🤮 ❤️ 🔥 ⭐ 🎉 💯 ✅ ❌ 👍 👎 👏 🙌 💪 🙏 🐱 🐶 🌸 🎵 🍕 🎂'.split(' ')
    },
  },
}

const handleContentChange = () => {
  if (!summaryManuallyEdited.value && form.value.content) {
    const div = document.createElement('div')
    div.innerHTML = form.value.content
    const plainText = div.textContent || div.innerText || ''
    const clean = plainText.replace(/\s+/g, ' ').trim()
    form.value.summary = clean.length > 200 ? clean.substring(0, 200) + '...' : clean
  }
}

const addTag = () => {
  const tag = tagInput.value.trim()
  if (!tag) return
  if (form.value.tags.length >= 5) {
    ElMessage.warning('最多添加5个标签')
    return
  }
  if (form.value.tags.includes(tag)) {
    ElMessage.warning('标签已存在')
    return
  }
  form.value.tags.push(tag)
  tagInput.value = ''
}

const handleCoverUpload = () => {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/jpeg,image/png,image/gif,image/webp'
  input.onchange = async (e) => {
    const file = e.target.files[0]
    if (!file) return
    if (file.size > 10 * 1024 * 1024) {
      ElMessage.error('图片大小不能超过10MB')
      return
    }

    try {
      const formData = new FormData()
      formData.append('file', file)
      const imageUrl = await request.post('/api/blog/upload-image', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      form.value.coverImage = imageUrl
      ElMessage.success('封面上传成功')
    } catch (err) {
      ElMessage.error('封面上传失败')
    }
  }
  input.click()
}

const saveBlog = async (status) => {
  if (!form.value.title.trim()) {
    ElMessage.warning('请输入博客标题')
    return
  }
  if (!form.value.content || !form.value.content.trim()) {
    ElMessage.warning('请输入博客内容')
    return
  }

  isSaving.value = true
  try {
    const payload = {
      title: form.value.title.trim(),
      content: form.value.content.trim(),
      coverImage: form.value.coverImage,
      summary: form.value.summary.trim(),
      category: form.value.category,
      tags: form.value.tags.join(','),
      status
    }

    if (isEdit.value) {
      await request.put(`/api/blog/update/${route.params.id}`, payload)
      ElMessage.success(status === 1 ? '博客已发布' : '草稿已保存')
    } else {
      await request.post('/api/blog/create', payload)
      ElMessage.success(status === 1 ? '博客已发布' : '草稿已保存')
    }
    router.push('/blog')
  } catch (err) {
    ElMessage.error('保存失败')
  } finally {
    isSaving.value = false
  }
}

const loadBlogDetail = async () => {
  if (!isEdit.value) return
  try {
    const res = await request.get(`/api/blog/detail/${route.params.id}`)
    if (res) {
      form.value.title = res.title || ''
      form.value.content = res.content || ''
      form.value.coverImage = res.coverImage || ''
      form.value.summary = res.summary || ''
      form.value.category = res.category || ''
      form.value.tags = Array.isArray(res.tags) ? res.tags : (res.tags ? res.tags.split(',').filter(t => t) : [])
      form.value.status = res.status || 0
    }
  } catch (err) {
    ElMessage.error('加载博客失败')
    router.push('/blog')
  }
}

// 监听内容变化自动更新摘要
let contentWatcher = null

onMounted(() => {
  loadBlogDetail()
  // 延迟设置内容监听，避免编辑器初始化时触发
  setTimeout(() => {
    contentWatcher = watch(() => form.value.content, () => {
      handleContentChange()
    })
  }, 500)
})

onBeforeUnmount(() => {
  if (contentWatcher) contentWatcher()
  // 销毁编辑器
  if (editorRef.value) {
    editorRef.value.destroy()
  }
})
</script>

<style scoped>
.blog-editor-container { max-width: 1200px; margin: 0 auto; padding: 20px; color: #5c4b4d; }

.editor-header {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 25px; padding: 20px 30px;
  background: white; border-radius: 20px; box-shadow: 0 4px 15px rgba(0,0,0,0.02);
}
.editor-header h1 { font-size: 1.5rem; margin: 0; }
.header-actions { display: flex; gap: 12px; }
.btn-draft {
  background: #f5f5f5; color: #5c4b4d; border: 1px solid #e0e0e0;
  padding: 10px 24px; border-radius: 20px; cursor: pointer; font-weight: 500; transition: 0.3s;
}
.btn-draft:hover { background: #eee; }
.btn-preview {
  background: #fff0f3; color: #ff85a1; border: 1px solid #ffe0e8;
  padding: 10px 24px; border-radius: 20px; cursor: pointer; font-weight: 600; transition: 0.3s;
}
.btn-preview:hover { background: #ff85a1; color: white; border-color: #ff85a1; }
.btn-publish {
  background: #ff85a1; color: white; border: none;
  padding: 10px 24px; border-radius: 20px; cursor: pointer; font-weight: bold; transition: 0.3s;
}
.btn-publish:hover { background: #ff6b8e; }
.btn-draft:disabled, .btn-publish:disabled { opacity: 0.6; cursor: not-allowed; }

.editor-body { display: grid; grid-template-columns: 1fr 300px; gap: 25px; }

.editor-main { display: flex; flex-direction: column; gap: 0; background: white; border-radius: 20px; overflow: hidden; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }

.title-input {
  border: none; border-bottom: 1px solid #f0f0f0; padding: 20px 25px;
  font-size: 1.5rem; font-weight: 700; outline: none; color: #5c4b4d;
}
.title-input::placeholder { color: #ccc; }

.editor-wrapper {
  display: flex; flex-direction: column; min-height: 600px;
}
.editor-toolbar {
  border-bottom: 1px solid #f0f0f0 !important;
  background: #fafafa !important;
  position: sticky; top: 0; z-index: 10;
}
.emoji-bar { border-bottom: 1px solid #f0f0f0; background: #fff; padding: 4px 10px; }
.emoji-bar-toggle {
  background: none; border: 1px solid #f0f0f0; cursor: pointer; font-size: 0.85rem;
  padding: 3px 12px; border-radius: 12px; color: #8c7b7d; transition: 0.2s;
}
.emoji-bar-toggle:hover { background: #fff0f3; color: #ff85a1; border-color: #ffb6c1; }
.emoji-bar-panel { margin-top: 8px; }
.emoji-tabs { display: flex; gap: 4px; margin-bottom: 6px; flex-wrap: wrap; }
.emoji-tab {
  background: none; border: 1px solid #f0f0f0; cursor: pointer; font-size: 0.9rem;
  padding: 2px 8px; border-radius: 8px; transition: 0.2s;
}
.emoji-tab:hover { background: #fff0f3; }
.emoji-tab.active { background: #ff85a1; color: white; border-color: #ff85a1; }
.emoji-grid { display: flex; flex-wrap: wrap; gap: 2px; max-height: 140px; overflow-y: auto; }
.emoji-btn {
  background: none; border: none; cursor: pointer; font-size: 1.15rem;
  padding: 2px 3px; border-radius: 4px; transition: 0.15s; line-height: 1.3;
}
.emoji-btn:hover { background: #fff0f3; transform: scale(1.2); }
.editor-content {
  flex: 1; min-height: 500px; overflow-y: auto;
  padding: 0 !important;
}

/* wangEditor 内容样式覆盖 */
.editor-content :deep(.w-e-text-container) {
  background: white !important;
}
.editor-content :deep(.w-e-text-placeholder) {
  color: #ccc !important;
  font-style: normal !important;
}
.editor-content :deep(.w-e-text-container [data-slate-editor]) {
  padding: 16px 20px !important;
  min-height: 500px !important;
}

/* 预览弹窗 */
.preview-overlay {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.4); display: flex; justify-content: center; align-items: center;
  z-index: 200;
}
.preview-dialog {
  background: white; border-radius: 20px; width: 800px; max-width: 90vw;
  max-height: 85vh; display: flex; flex-direction: column;
  box-shadow: 0 8px 30px rgba(0,0,0,0.15);
}
.preview-dialog-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 20px 25px; border-bottom: 1px solid #f0f0f0;
}
.preview-dialog-header h3 { margin: 0; font-size: 1.1rem; color: #5c4b4d; }
.preview-close-btn {
  background: #f5f5f5; border: none; width: 32px; height: 32px;
  border-radius: 50%; cursor: pointer; color: #8c7b7d; font-size: 1rem;
  display: flex; align-items: center; justify-content: center; transition: 0.2s;
}
.preview-close-btn:hover { background: #ff85a1; color: white; }
.preview-dialog-body { padding: 25px 30px; overflow-y: auto; flex: 1; }
.preview-title { font-size: 1.8rem; font-weight: 900; color: #5c4b4d; margin: 0 0 20px 0; line-height: 1.4; }
.preview-content { line-height: 1.9; font-size: 1rem; color: #4a4a4a; word-break: break-word; }
.preview-content :deep(h1) { font-size: 1.6rem; margin: 30px 0 15px; border-bottom: 2px solid #f0f0f0; padding-bottom: 10px; color: #5c4b4d; }
.preview-content :deep(h2) { font-size: 1.4rem; margin: 25px 0 12px; color: #5c4b4d; }
.preview-content :deep(h3) { font-size: 1.2rem; margin: 20px 0 10px; color: #5c4b4d; }
.preview-content :deep(strong) { color: #5c4b4d; }
.preview-content :deep(code) { background: #f5f5f5; padding: 2px 8px; border-radius: 4px; font-size: 0.9em; color: #ff85a1; }
.preview-content :deep(pre) { background: #f8f8f8; padding: 20px; border-radius: 12px; overflow-x: auto; margin: 15px 0; }
.preview-content :deep(pre code) { background: none; padding: 0; color: #5c4b4d; font-size: 0.9rem; }
.preview-content :deep(blockquote) { border-left: 4px solid #ffb6c1; padding: 12px 20px; margin: 15px 0; background: #fff8f9; border-radius: 0 12px 12px 0; color: #7d6a6c; }
.preview-content :deep(hr) { border: none; border-top: 1px solid #f0f0f0; margin: 30px 0; }
.preview-content :deep(img) { max-width: 100%; border-radius: 10px; margin: 15px 0; }
.preview-content :deep(a) { color: #ff85a1; text-decoration: none; }
.preview-content :deep(a:hover) { text-decoration: underline; }
.preview-content :deep(li) { margin-left: 20px; margin-bottom: 5px; }
.preview-content :deep(table) { border-collapse: collapse; margin: 10px 0; width: 100%; }
.preview-content :deep(th), .preview-content :deep(td) { border: 1px solid #e0e0e0; padding: 8px 12px; text-align: left; }
.preview-content :deep(th) { background: #fafafa; font-weight: bold; }

.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

.editor-sidebar { display: flex; flex-direction: column; gap: 20px; }
.side-section { background: white; border-radius: 20px; padding: 20px; box-shadow: 0 4px 15px rgba(0,0,0,0.02); }
.side-section h3 { font-size: 1rem; margin: 0 0 12px 0; color: #5c4b4d; }

.cover-upload { cursor: pointer; border: 2px dashed #f0f0f0; border-radius: 12px; overflow: hidden; transition: 0.3s; }
.cover-upload:hover { border-color: #ffb6c1; }
.cover-preview { width: 100%; height: 150px; object-fit: cover; display: block; }
.cover-placeholder { text-align: center; padding: 30px; color: #bbaaaa; }
.cover-placeholder span { font-size: 2rem; display: block; margin-bottom: 8px; }
.cover-placeholder p { margin: 0; font-size: 0.9rem; }
.btn-remove-cover {
  background: none; border: none; color: #ff6b8e; cursor: pointer;
  font-size: 0.85rem; margin-top: 8px; padding: 0;
}
.btn-remove-cover:hover { text-decoration: underline; }

.summary-input {
  width: 100%; border: 1px solid #f0f0f0; border-radius: 12px; padding: 12px;
  font-size: 0.9rem; outline: none; resize: none; background: #fafafa; font-family: inherit;
}
.summary-input:focus { border-color: #ffb6c1; background: white; }

.category-select {
  width: 100%; border: 1px solid #f0f0f0; border-radius: 12px; padding: 10px 12px;
  font-size: 0.9rem; outline: none; background: #fafafa; color: #5c4b4d;
  appearance: none; cursor: pointer;
}
.category-select:focus { border-color: #ffb6c1; }

.tags-input-area { display: flex; flex-direction: column; gap: 8px; }
.tags-list { display: flex; flex-wrap: wrap; gap: 6px; }
.tag-item {
  background: #FFF0F3; color: #ff85a1; padding: 4px 10px; border-radius: 12px;
  font-size: 0.85rem; display: flex; align-items: center; gap: 4px;
}
.tag-remove {
  background: none; border: none; color: #ff85a1; cursor: pointer;
  font-size: 1rem; padding: 0; line-height: 1;
}
.tag-input {
  width: 100%; border: 1px solid #f0f0f0; border-radius: 12px; padding: 8px 12px;
  font-size: 0.9rem; outline: none; background: #fafafa;
}
.tag-input:focus { border-color: #ffb6c1; }

::root[data-theme="dark"] .blog-editor-container { color: var(--cute-text-main); }
::root[data-theme="dark"] .editor-header { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
::root[data-theme="dark"] .editor-main { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
::root[data-theme="dark"] .title-input { background: var(--cute-bg-card); color: var(--cute-text-main); border-bottom-color: var(--cute-border); }
::root[data-theme="dark"] .editor-toolbar { background: var(--cute-input-bg) !important; border-bottom-color: var(--cute-border) !important; }
:root[data-theme="dark"] .emoji-bar { background: var(--cute-bg-card); border-bottom-color: var(--cute-border); }
:root[data-theme="dark"] .emoji-bar-toggle { border-color: var(--cute-border); color: var(--cute-text-sub); }
:root[data-theme="dark"] .emoji-bar-toggle:hover { background: var(--cute-hover-bg); color: var(--cute-primary); }
:root[data-theme="dark"] .emoji-tab { border-color: var(--cute-border); color: var(--cute-text-sub); }
:root[data-theme="dark"] .emoji-tab:hover { background: var(--cute-hover-bg); }
:root[data-theme="dark"] .emoji-tab.active { background: var(--cute-primary); color: white; border-color: var(--cute-primary); }
:root[data-theme="dark"] .emoji-btn:hover { background: var(--cute-hover-bg); }
::root[data-theme="dark"] .editor-content :deep(.w-e-text-container) { background: var(--cute-bg-card) !important; }
::root[data-theme="dark"] .editor-content :deep(.w-e-text-container [data-slate-editor]) { color: var(--cute-text-main); }
::root[data-theme="dark"] .preview-btn { background: var(--cute-tag-bg); color: var(--cute-primary); border-color: var(--cute-border); }
::root[data-theme="dark"] .preview-btn:hover { background: var(--cute-primary); color: #fff; border-color: var(--cute-primary); }
::root[data-theme="dark"] .preview-dialog { background: var(--cute-bg-card); }
::root[data-theme="dark"] .preview-dialog-header { border-bottom-color: var(--cute-border); }
::root[data-theme="dark"] .preview-dialog-header h3 { color: var(--cute-text-main); }
::root[data-theme="dark"] .preview-close-btn { background: var(--cute-input-bg); color: var(--cute-text-sub); }
::root[data-theme="dark"] .preview-close-btn:hover { background: var(--cute-primary); color: #fff; }
::root[data-theme="dark"] .preview-title { color: var(--cute-text-main); }
::root[data-theme="dark"] .preview-content { color: var(--cute-text-main); }
::root[data-theme="dark"] .preview-content :deep(h1), :root[data-theme="dark"] .preview-content :deep(h2), :root[data-theme="dark"] .preview-content :deep(h3) { color: var(--cute-text-main); }
::root[data-theme="dark"] .preview-content :deep(h1) { border-bottom-color: var(--cute-border); }
::root[data-theme="dark"] .preview-content :deep(code) { background: var(--cute-code-bg); }
::root[data-theme="dark"] .preview-content :deep(pre) { background: var(--cute-code-bg); }
::root[data-theme="dark"] .preview-content :deep(pre code) { color: var(--cute-text-main); }
::root[data-theme="dark"] .preview-content :deep(blockquote) { background: var(--cute-hover-bg); border-left-color: var(--cute-primary); color: var(--cute-text-sub); }
::root[data-theme="dark"] .preview-content :deep(hr) { border-top-color: var(--cute-border); }
::root[data-theme="dark"] .side-section { background: var(--cute-bg-card); box-shadow: var(--cute-shadow); }
::root[data-theme="dark"] .side-section h3 { color: var(--cute-text-main); }
::root[data-theme="dark"] .cover-upload { border-color: var(--cute-border); }
::root[data-theme="dark"] .cover-placeholder { color: var(--cute-text-sub); }
::root[data-theme="dark"] .summary-input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
::root[data-theme="dark"] .category-select { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
::root[data-theme="dark"] .tag-input { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
::root[data-theme="dark"] .tag-item { background: var(--cute-tag-bg); }
::root[data-theme="dark"] .btn-draft { background: var(--cute-input-bg); border-color: var(--cute-border); color: var(--cute-text-main); }
::root[data-theme="dark"] .btn-preview { background: var(--cute-tag-bg); color: var(--cute-primary); border-color: var(--cute-border); }
::root[data-theme="dark"] .btn-preview:hover { background: var(--cute-primary); color: #fff; border-color: var(--cute-primary); }
::root[data-theme="dark"] .preview-content :deep(table) { }
::root[data-theme="dark"] .preview-content :deep(th) { background: var(--cute-input-bg); color: var(--cute-text-main); }
::root[data-theme="dark"] .preview-content :deep(td) { border-color: var(--cute-border); }
::root[data-theme="dark"] .preview-content :deep(mark) { background: #3a3520; color: #f0e68c; }
</style>
