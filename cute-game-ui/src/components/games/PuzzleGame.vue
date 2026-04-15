<template>
  <div class="puzzle-game">
    <audio ref="slideSound" src="/sounds/slide.mp3" preload="auto"></audio>
    <audio ref="winSound" src="/sounds/win.mp3" preload="auto"></audio>

    <div class="rules-card">
      <div class="rules-header" @click="showRules = !showRules">
        <h3>📖 游戏规则与玩法说明</h3>
        <span>{{ showRules ? '收起 ▲' : '展开 ▼' }}</span>
      </div>
      <transition name="fade">
        <div v-if="showRules" class="rules-content">
          <ul>
            <li><strong>基础玩法：</strong>点击空白块旁边的图块，将其滑动到空白处，最终拼出完整的图案！</li>
            <li><strong>百变图案：</strong>包含 10 关不同的超可爱小动物，每次重新开始都会随机切换新图案！</li>
            <li><strong>查看原图：</strong>如果不记得位置了，可以长按/点击下方的“👀 查看原图”按钮获取提示。</li>
            <li><strong>计分规则：</strong>基础分 5000 分。时间拖得越久、移动步数越多，扣除的分数就越多。</li>
            <li><strong>排行榜挑战：</strong>游戏通关或点击“保存分数”时，可将你的最高成绩上传至排行榜。</li>
          </ul>
        </div>
      </transition>
    </div>

    <div class="game-header">
      <div class="title-area">
        <h2>超可爱拼图 🧩</h2>
      </div>
      <div class="scores-container">
        <div class="score-box">
          <span class="label">当前得分</span>
          <span class="value">{{ currentScore }}</span>
        </div>
        <div class="score-box">
          <span class="label">最高分</span>
          <span class="value">{{ bestScore }}</span>
        </div>
        <div class="score-box">
          <span class="label">步数 / 用时</span>
          <span class="value">{{ moves }}步 / {{ formatTime }}</span>
        </div>
      </div>
    </div>

    <div class="actions-bar">
      <button 
        class="cute-button secondary" 
        @mousedown="showHint = true" 
        @mouseup="showHint = false"
        @touchstart.prevent="showHint = true"
        @touchend.prevent="showHint = false"
      >
        👀 查看原图 (长按)
      </button>
      <button class="cute-button primary" @click="shuffle">↻ 换个图案</button>
      <button class="cute-button success" @click="saveScoreAndQuit">💾 保存并退出</button>
    </div>

    <div class="puzzle-wrapper">
      <div class="puzzle-container" :class="{ 'is-solved': isSolved }">
        <transition-group name="tile">
          <div
            v-for="tile in tiles"
            :key="tile.id"
            v-show="tile.id !== 9" 
            class="puzzle-tile"
            :style="getTileStyle(tile)"
            @click="moveTile(tile)"
          >
            <span class="tile-number">{{ tile.id }}</span>
          </div>
        </transition-group>

        <transition name="fade">
          <div v-if="showHint" class="puzzle-hint" :style="{ backgroundImage: `url(${currentImageUrl})` }">
            <div class="hint-text">原图预览</div>
          </div>
        </transition>
      </div>

      <transition name="fade">
        <div v-if="isSolved" class="win-overlay">
          <div class="confetti">🎉🏆🎉</div>
          <h3>恭喜你拼图成功！</h3>
          <div class="stats">
            <p>最终得分: <strong>{{ currentScore }}</strong></p>
            <p>总共移动: <strong>{{ moves }}</strong> 步</p>
            <p>消耗时间: <strong>{{ formatTime }}</strong></p>
          </div>
          <p v-if="currentScore >= bestScore && currentScore > 0" class="new-record">🎉 新纪录诞生！ 🎉</p>
          <div class="overlay-actions">
            <button class="cute-button primary" @click="shuffle">下一关</button>
            <button class="cute-button success" @click="saveScoreAndQuit">上传成绩</button>
          </div>
        </div>
      </transition>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'

const emit = defineEmits(['save-score'])

const gridSize = 3
const showRules = ref(false)
const showHint = ref(false)

const imagePool = [
  'https://q6.itc.cn/q_70/images03/20250306/355fba6a5cb049f5b98c2ed9f03cc5e1.jpeg', 
  'https://images.unsplash.com/photo-1543852786-1cf6624b9987?ixlib=rb-4.0.3&auto=format&fit=crop&w=300&h=300&q=80', 
  'https://images.unsplash.com/photo-1583511655857-d19b40a7a54e?ixlib=rb-4.0.3&auto=format&fit=crop&w=300&h=300&q=80', 
  'https://images.unsplash.com/photo-1526336024174-e58f5cdd8e13?ixlib=rb-4.0.3&auto=format&fit=crop&w=300&h=300&q=80', 
  'https://tupian.qqw21.com/article/UploadPic/2022-3/202231910365523185.jpg', 
  'https://images.unsplash.com/photo-1533738363-b7f9aef128ce?ixlib=rb-4.0.3&auto=format&fit=crop&w=300&h=300&q=80', 
  'https://images.unsplash.com/photo-1560114928-40f1f1eb26a0?ixlib=rb-4.0.3&auto=format&fit=crop&w=300&h=300&q=80', 
  'https://images.unsplash.com/photo-1517849845537-4d257902454a?ixlib=rb-4.0.3&auto=format&fit=crop&w=300&h=300&q=80', 
  'https://images.unsplash.com/photo-1495360010541-f48722b34f7d?ixlib=rb-4.0.3&auto=format&fit=crop&w=300&h=300&q=80', 
  'https://images.unsplash.com/photo-1501820488136-72669149e0d4?ixlib=rb-4.0.3&auto=format&fit=crop&w=300&h=300&q=80'  
]

const currentImageUrl = ref('')

const pickRandomImage = () => {
  let newImage = currentImageUrl.value
  while (newImage === currentImageUrl.value) {
    newImage = imagePool[Math.floor(Math.random() * imagePool.length)]
  }
  currentImageUrl.value = newImage
}

const tiles = ref([])
const moves = ref(0)
const timer = ref(0)
const isSolved = ref(false)
const isStarted = ref(false) 
const bestScore = ref(0)

let timerInterval = null

const slideSound = ref(null)
const winSound = ref(null)

const playSound = (audioRef) => {
  if (audioRef.value) {
    audioRef.value.currentTime = 0
    audioRef.value.play().catch(() => {})
  }
}

const formatTime = computed(() => {
  const m = Math.floor(timer.value / 60)
  const s = timer.value % 60
  return `${m}:${s.toString().padStart(2, '0')}`
})

const currentScore = computed(() => {
  if (moves.value === 0 && timer.value === 0) return 0
  const score = 5000 - (moves.value * 20) - (timer.value * 10)
  return Math.max(0, score) 
})

const getTileStyle = (tile) => {
  const currentRow = Math.floor(tile.pos / gridSize)
  const currentCol = tile.pos % gridSize
  const origRow = Math.floor((tile.id - 1) / gridSize)
  const origCol = (tile.id - 1) % gridSize

  return {
    transform: `translate(${currentCol * 100}%, ${currentRow * 100}%)`,
    backgroundImage: `url(${currentImageUrl.value})`, 
    backgroundSize: `${gridSize * 100}% ${gridSize * 100}%`,
    backgroundPosition: `${origCol * 50}% ${origRow * 50}%`
  }
}

const initTiles = () => {
  tiles.value = Array.from({ length: gridSize * gridSize }, (_, i) => ({
    id: i + 1, pos: i
  }))
}

const getNeighbors = (pos) => {
  const row = Math.floor(pos / gridSize)
  const col = pos % gridSize
  const neighbors = []
  if (row > 0) neighbors.push(pos - gridSize) 
  if (row < gridSize - 1) neighbors.push(pos + gridSize) 
  if (col > 0) neighbors.push(pos - 1) 
  if (col < gridSize - 1) neighbors.push(pos + 1) 
  return neighbors
}

const shuffle = () => {
  pickRandomImage() 
  isSolved.value = false
  isStarted.value = false
  moves.value = 0
  timer.value = 0
  if (timerInterval) clearInterval(timerInterval)

  let tempPosArray = [0, 1, 2, 3, 4, 5, 6, 7, 8] 
  let emptyPos = 8
  let lastMove = -1

  for (let i = 0; i < 150; i++) {
    const neighbors = getNeighbors(emptyPos)
    const validNeighbors = neighbors.filter(n => n !== lastMove)
    const nextPos = validNeighbors[Math.floor(Math.random() * validNeighbors.length)]

    const tileIndex = tempPosArray.findIndex(p => p === nextPos)
    tempPosArray[tileIndex] = emptyPos
    tempPosArray[8] = nextPos 

    lastMove = emptyPos
    emptyPos = nextPos
  }

  tiles.value.forEach((t, index) => { t.pos = tempPosArray[index] })
}

const moveTile = (tile) => {
  if (isSolved.value) return

  const emptyTile = tiles.value.find(t => t.id === 9)
  const neighbors = getNeighbors(emptyTile.pos)

  if (neighbors.includes(tile.pos)) {
    const tempPos = tile.pos
    tile.pos = emptyTile.pos
    emptyTile.pos = tempPos

    playSound(slideSound)
    moves.value++

    if (!isStarted.value) {
      isStarted.value = true
      timerInterval = setInterval(() => { timer.value++ }, 1000)
    }
    checkWin()
  }
}

const checkWin = () => {
  const won = tiles.value.every(t => t.pos === t.id - 1)
  if (won) {
    isSolved.value = true
    if (timerInterval) clearInterval(timerInterval)
    playSound(winSound)
    updateBestScore()
    setTimeout(() => { emit('save-score', { score: currentScore.value, type: 'game-over' }) }, 500)
  }
}

const updateBestScore = () => {
  if (currentScore.value > bestScore.value) {
    bestScore.value = currentScore.value
    localStorage.setItem('puzzle-best-score', bestScore.value)
  }
}

const saveScoreAndQuit = async () => {
  updateBestScore()
  emit('save-score', { score: currentScore.value, type: 'quit' })
}

onMounted(() => {
  const savedBestScore = localStorage.getItem('puzzle-best-score')
  if (savedBestScore) bestScore.value = parseInt(savedBestScore)
  initTiles()
  shuffle() 
})

onUnmounted(() => {
  if (timerInterval) clearInterval(timerInterval)
})
</script>

<style scoped>
.puzzle-game {
  --radius-md: 8px; --radius-lg: 12px; --cute-gray-medium: #bbada0; --cute-gray-dark: #776e65;
  --cute-blue-light: #e0f7fa; --cute-pink-dark: #ec407a; --cute-green-light: #e8f5e9;
  --cute-green-primary: #81c784; --cute-green-dark: #4caf50; --shadow-sm: 0 4px 6px rgba(0,0,0,0.1);
  --shadow-md: 0 6px 12px rgba(0,0,0,0.15);
  max-width: 500px; margin: 0 auto; padding: 20px 10px; font-family: 'Clear Sans', Arial, sans-serif; color: var(--cute-gray-dark);
}

.rules-card { background: var(--cute-blue-light); border-radius: var(--radius-md); margin-bottom: 20px; overflow: hidden; }
.rules-header { padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; cursor: pointer; background: rgba(0,0,0,0.05); }
.rules-header h3 { margin: 0; font-size: 16px; }
.rules-content { padding: 10px 20px; font-size: 14px; line-height: 1.6; }
.rules-content ul { margin: 0; padding-left: 20px; }

.game-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; flex-wrap: wrap;}
.title-area h2 { margin: 0; font-size: 28px; color: #776e65; }
.scores-container { display: flex; gap: 8px; margin-top: 10px; }
.score-box { background: var(--cute-gray-medium); color: white; padding: 5px 12px; border-radius: var(--radius-md); display: flex; flex-direction: column; align-items: center; min-width: 60px; }
.score-box .label { font-size: 11px; color: #eee4da; text-transform: uppercase; }
.score-box .value { font-size: 16px; font-weight: bold; }

.actions-bar { display: flex; justify-content: space-between; gap: 10px; margin-bottom: 20px; flex-wrap: wrap;}
.cute-button { border: none; border-radius: var(--radius-md); padding: 10px 15px; font-weight: bold; cursor: pointer; transition: all 0.2s; flex: 1; color: white; font-size: 14px; box-shadow: var(--shadow-sm); user-select: none;}
.cute-button:active { transform: scale(0.95); }
.primary { background: #8f7a66; } .secondary { background: #a39587; } .success { background: var(--cute-green-dark); }

.puzzle-wrapper {
  position: relative; display: flex; justify-content: center; align-items: center;
  background: var(--cute-gray-medium); padding: 12px; border-radius: var(--radius-lg); max-width: 324px; margin: 0 auto;
}

.puzzle-container {
  position: relative; width: 300px; height: 300px; background: #a39587; overflow: hidden; border-radius: var(--radius-md);
}

.puzzle-tile {
  position: absolute; top: 0; left: 0; width: calc(100% / 3); height: calc(100% / 3);
  border: 2px solid #a39587; box-sizing: border-box; cursor: pointer;
  transition: transform 0.2s cubic-bezier(0.25, 0.46, 0.45, 0.94); will-change: transform;
}

.tile-number {
  position: absolute; top: 2px; left: 2px; background: rgba(255, 255, 255, 0.8); color: #333; font-size: 12px; font-weight: bold; padding: 2px 6px; border-radius: 4px; pointer-events: none;
}

.puzzle-tile:hover { filter: brightness(1.1); z-index: 5; }

.puzzle-hint { position: absolute; top: 0; left: 0; right: 0; bottom: 0; background-size: cover; background-position: center; z-index: 10; display: flex; align-items: flex-end; justify-content: center; }
.hint-text { background: rgba(0,0,0,0.6); color: white; padding: 5px 15px; border-radius: 15px; margin-bottom: 20px; font-size: 14px; }

.win-overlay { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: rgba(255, 255, 255, 0.95); z-index: 100; display: flex; flex-direction: column; align-items: center; justify-content: center; border-radius: var(--radius-lg); }
.win-overlay .confetti { font-size: 50px; margin-bottom: 10px; }
.win-overlay h3 { font-size: 24px; color: var(--cute-green-dark); margin: 0 0 15px; }
.win-overlay .stats p { font-size: 16px; margin: 5px 0; color: #555; text-align: center; }
.win-overlay .stats strong { font-size: 20px; color: #333; }
.new-record { color: var(--cute-pink-dark); font-weight: bold; margin-top: 10px;}
.overlay-actions { margin-top: 20px; display: flex; gap: 10px; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; } .fade-enter-from, .fade-leave-to { opacity: 0; }

@media (max-width: 480px) {
  .title-area h2 { font-size: 24px; }
  .puzzle-wrapper { max-width: 284px; }
  .puzzle-container { width: 260px; height: 260px; }
}
</style>