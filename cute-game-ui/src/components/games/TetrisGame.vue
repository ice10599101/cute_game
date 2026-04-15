<template>
  <div class="tetris-game">
    <audio ref="dropSound" src="/sounds/drop.mp3" preload="auto"></audio>
    <audio ref="clearSound" src="/sounds/clear.mp3" preload="auto"></audio>
    <audio ref="winSound" src="/sounds/win.mp3" preload="auto"></audio>

    <div class="rules-card">
      <div class="rules-header" @click="showRules = !showRules">
        <h3>📖 俄罗斯方块玩法与计分规则</h3>
        <span>{{ showRules ? '收起 ▲' : '展开 ▼' }}</span>
      </div>
      <transition name="fade">
        <div v-if="showRules" class="rules-content">
          <ul>
            <li><strong>操作指南：</strong>使用 <b>← →</b> 左右移动，<b>↑</b> 旋转方块，<b>↓</b> 加速下落。</li>
            <li><strong>灵魂操作：</strong>按下 <b>空格键 (Space)</b> 可以让方块瞬间砸到底部！</li>
            <li><strong>得分与升级：</strong>一次性消除 1、2、3、4 行，分别获得 100, 300, 500, 800 分！每消除 5 行，你的 <b>Level(等级) 会提升</b>，下落速度也会越来越快！</li>
            <li><strong>时光倒流 (Undo)：</strong>如果不小心放错了位置，点击下方的“撤销”按钮，可以倒退回上一步并暂停游戏！（每局限用一次）</li>
            <li><strong>排行榜挑战：</strong>游戏结束或点击“保存分数”时，你的最高成绩将上传至排行榜。</li>
          </ul>
        </div>
      </transition>
    </div>

    <div class="game-header">
      <div class="title-area">
        <h2>俄罗斯方块 🧱</h2>
      </div>
      <div class="scores-container">
        <div class="score-box">
          <span class="label">等级/行数</span>
          <span class="value">L{{ level }} / {{ lines }}</span>
        </div>
        <div class="score-box">
          <span class="label">最高分</span>
          <span class="value">{{ bestScore }}</span>
        </div>
        <div class="score-box highlight">
          <span class="label">得分</span>
          <span class="value">{{ score }}</span>
        </div>
      </div>
    </div>

    <div class="actions-bar">
      <button class="cute-button secondary" @click="undo" :disabled="!previousState || hasUsedUndo">
        ↩ 悔棋 {{ hasUsedUndo ? '(已用)' : '(1次)' }}
      </button>
      <button class="cute-button primary" @click="startGame" :disabled="isPlaying">
        {{ isPlaying ? '游戏中 L'+level : '开始游戏' }}
      </button>
      <button class="cute-button success" @click="saveScoreAndQuit">💾 保存并退出</button>
    </div>

    <div class="game-container">
      <div class="game-board-wrapper">
        <canvas ref="gameCanvas" width="250" height="500"></canvas>
        
        <transition name="fade">
          <div v-if="isGameOver || isPaused" class="game-overlay">
            <template v-if="isGameOver">
              <h3>游戏结束!</h3>
              <p>最终得分: <strong>{{ score }}</strong></p>
              <p v-if="score >= bestScore && score > 0" class="new-record">🎉 新纪录诞生！ 🎉</p>
              <div class="overlay-actions">
                <button class="cute-button secondary" @click="undo" v-if="previousState && !hasUsedUndo">✨ 立即悔棋</button>
                <button class="cute-button primary" @click="startGame">再来一局</button>
                <button class="cute-button success" @click="saveScoreAndQuit">上传成绩</button>
              </div>
            </template>
            <template v-else-if="isPaused">
              <h3>✨ 游戏已暂停 ✨</h3>
              <p>按任意方向键继续下落</p>
            </template>
          </div>
        </transition>
      </div>

      <div class="side-panel">
        <div class="next-piece-panel">
          <h4>下一个精灵</h4>
          <canvas ref="nextCanvas" width="100" height="100"></canvas>
        </div>
        
        <div class="mobile-controls">
          <button class="ctrl-btn" @click="handleAction('up')">↻</button>
          <div class="ctrl-row">
            <button class="ctrl-btn" @click="handleAction('left')">←</button>
            <button class="ctrl-btn" @click="handleAction('down')">↓</button>
            <button class="ctrl-btn" @click="handleAction('right')">→</button>
          </div>
          <button class="ctrl-btn hard-drop" @click="handleAction('space')">⏬ 瞬间落下</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'

const emit = defineEmits(['save-score'])

// --- 核心配置 ---
const gameCanvas = ref(null)
const nextCanvas = ref(null)
const ctx = ref(null)
const nextCtx = ref(null)

const COLS = 10
const ROWS = 20
const BLOCK_SIZE = 25 

const SHAPES = [
  [[1, 1, 1, 1]], // I
  [[1, 1], [1, 1]], // O
  [[0, 1, 0], [1, 1, 1]], // T
  [[1, 0, 0], [1, 1, 1]], // L
  [[0, 0, 1], [1, 1, 1]], // J
  [[0, 1, 1], [1, 1, 0]], // S
  [[1, 1, 0], [0, 1, 1]]  // Z
]

const COLORS = [
  '#4ECDC4', '#FFD166', '#B582E5', '#FF9F1C', '#3A86FF', '#06D6A0', '#EF476F' 
]

const showRules = ref(false)
const board = ref([])
const currentPiece = ref(null)
const nextPiece = ref(null)
const score = ref(0)
const bestScore = ref(0)
const lines = ref(0)
const level = ref(1)

const isPlaying = ref(false)
const isGameOver = ref(false)
const isPaused = ref(false)

const previousState = ref(null)
const hasUsedUndo = ref(false)

let gameInterval = null

const dropSound = ref(null)
const clearSound = ref(null)
const winSound = ref(null)

const playSound = (audio) => {
  if (audio.value) {
    audio.value.currentTime = 0;
    audio.value.play().catch(()=>{});
  }
}

const dropSpeed = computed(() => Math.max(150, 800 - (level.value - 1) * 60))

const createBoard = () => Array(ROWS).fill(null).map(() => Array(COLS).fill(0))

const createPiece = () => {
  const shapeIndex = Math.floor(Math.random() * SHAPES.length)
  return {
    shape: SHAPES[shapeIndex],
    color: COLORS[shapeIndex],
    x: Math.floor(COLS / 2) - Math.floor(SHAPES[shapeIndex][0].length / 2),
    y: 0
  }
}

const rotatePiece = (piece) => {
  const rows = piece.shape.length
  const cols = piece.shape[0].length
  const rotated = Array(cols).fill(null).map(() => Array(rows).fill(0))

  for (let y = 0; y < rows; y++) {
    for (let x = 0; x < cols; x++) {
      rotated[x][rows - 1 - y] = piece.shape[y][x]
    }
  }
  return { ...piece, shape: rotated }
}

const isValidPosition = (piece, offsetX = 0, offsetY = 0) => {
  for (let y = 0; y < piece.shape.length; y++) {
    for (let x = 0; x < piece.shape[y].length; x++) {
      if (piece.shape[y][x]) {
        const newX = piece.x + x + offsetX
        const newY = piece.y + y + offsetY

        if (newX < 0 || newX >= COLS || newY >= ROWS) return false
        if (newY >= 0 && board.value[newY][newX]) return false
      }
    }
  }
  return true
}

const saveState = () => {
  previousState.value = {
    board: JSON.parse(JSON.stringify(board.value)),
    score: score.value,
    lines: lines.value,
    level: level.value,
    currentPiece: JSON.parse(JSON.stringify(currentPiece.value)),
    nextPiece: JSON.parse(JSON.stringify(nextPiece.value))
  }
}

const undo = () => {
  if (previousState.value && !hasUsedUndo.value) {
    board.value = previousState.value.board;
    score.value = previousState.value.score;
    lines.value = previousState.value.lines;
    level.value = previousState.value.level;
    currentPiece.value = previousState.value.currentPiece;
    nextPiece.value = previousState.value.nextPiece;

    hasUsedUndo.value = true;
    previousState.value = null;
    isGameOver.value = false;
    isPlaying.value = false;
    isPaused.value = true;

    if (gameInterval) clearInterval(gameInterval);
    drawBoard();
    drawNextPiece();
  }
}

const mergePiece = () => {
  for (let y = 0; y < currentPiece.value.shape.length; y++) {
    for (let x = 0; x < currentPiece.value.shape[y].length; x++) {
      if (currentPiece.value.shape[y][x]) {
        const boardY = currentPiece.value.y + y
        const boardX = currentPiece.value.x + x
        if (boardY >= 0) {
          board.value[boardY][boardX] = currentPiece.value.color
        }
      }
    }
  }
}

const clearLines = () => {
  let clearedLines = 0
  for (let y = ROWS - 1; y >= 0; y--) {
    if (board.value[y].every(cell => cell !== 0)) {
      board.value.splice(y, 1)
      board.value.unshift(Array(COLS).fill(0))
      clearedLines++
      y++ 
    }
  }

  if (clearedLines > 0) {
    playSound(clearSound)
    lines.value += clearedLines
    const lineScores = [0, 100, 300, 500, 800]; 
    score.value += lineScores[clearedLines] * level.value

    if (Math.floor(lines.value / 5) + 1 > level.value) {
      level.value++
      resetInterval() 
    }
  } else {
    playSound(dropSound) 
  }
}

const spawnPiece = () => {
  currentPiece.value = nextPiece.value
  nextPiece.value = createPiece()
  drawNextPiece()

  if (!isValidPosition(currentPiece.value)) {
    endGame()
  }
}

const dropPiece = () => {
  if (!currentPiece.value) return;

  if (!isValidPosition(currentPiece.value, 0, 1)) {
    saveState();
    mergePiece()
    clearLines()
    spawnPiece()
  } else {
    currentPiece.value.y++
  }
}

const hardDrop = () => {
  if (!currentPiece.value) return;
  while (isValidPosition(currentPiece.value, 0, 1)) {
    currentPiece.value.y++;
  }
  dropPiece(); 
  drawBoard();
}

const drawCuteBlock = (context, x, y, size, color) => {
  const px = x * size;
  const py = y * size;
  const radius = 6; 

  context.fillStyle = color;
  context.beginPath();
  context.moveTo(px + radius, py);
  context.lineTo(px + size - radius, py);
  context.quadraticCurveTo(px + size, py, px + size, py + radius);
  context.lineTo(px + size, py + size - radius);
  context.quadraticCurveTo(px + size, py + size, px + size - radius, py + size);
  context.lineTo(px + radius, py + size);
  context.quadraticCurveTo(px, py + size, px, py + size - radius);
  context.lineTo(px, py + radius);
  context.quadraticCurveTo(px, py, px + radius, py);
  context.fill();

  context.fillStyle = 'rgba(255, 255, 255, 0.35)';
  context.beginPath();
  context.roundRect ? context.roundRect(px + 3, py + 3, size - 12, size - 18, 3) : context.fillRect(px + 3, py + 3, size - 12, size - 18);
  context.fill();

  const cx = px + size / 2;
  const cy = py + size / 2 + 3;

  context.fillStyle = '#4a4a4a';
  context.beginPath(); context.arc(cx - 4, cy, 2.5, 0, Math.PI * 2); context.fill();
  context.beginPath(); context.arc(cx + 4, cy, 2.5, 0, Math.PI * 2); context.fill();

  context.fillStyle = 'rgba(255, 105, 180, 0.6)';
  context.beginPath(); context.arc(cx - 7, cy + 2, 2.5, 0, Math.PI * 2); context.fill();
  context.beginPath(); context.arc(cx + 7, cy + 2, 2.5, 0, Math.PI * 2); context.fill();

  context.strokeStyle = '#4a4a4a';
  context.lineWidth = 1.5;
  context.beginPath();
  context.arc(cx, cy + 1, 3, 0.1 * Math.PI, 0.9 * Math.PI, false);
  context.stroke();
}

const drawBoard = () => {
  if (!ctx.value) return

  ctx.value.fillStyle = '#f0f4f8'
  ctx.value.fillRect(0, 0, COLS * BLOCK_SIZE, ROWS * BLOCK_SIZE)

  ctx.value.strokeStyle = 'rgba(0, 0, 0, 0.05)'
  ctx.value.lineWidth = 1
  for (let x = 0; x <= COLS; x++) {
    ctx.value.beginPath(); ctx.value.moveTo(x * BLOCK_SIZE, 0); ctx.value.lineTo(x * BLOCK_SIZE, ROWS * BLOCK_SIZE); ctx.value.stroke();
  }
  for (let y = 0; y <= ROWS; y++) {
    ctx.value.beginPath(); ctx.value.moveTo(0, y * BLOCK_SIZE); ctx.value.lineTo(COLS * BLOCK_SIZE, y * BLOCK_SIZE); ctx.value.stroke();
  }

  for (let y = 0; y < ROWS; y++) {
    for (let x = 0; x < COLS; x++) {
      if (board.value[y][x]) {
        drawCuteBlock(ctx.value, x, y, BLOCK_SIZE, board.value[y][x])
      }
    }
  }

  if (currentPiece.value) {
    for (let y = 0; y < currentPiece.value.shape.length; y++) {
      for (let x = 0; x < currentPiece.value.shape[y].length; x++) {
        if (currentPiece.value.shape[y][x]) {
          const boardX = currentPiece.value.x + x
          const boardY = currentPiece.value.y + y
          if (boardY >= 0) {
            drawCuteBlock(ctx.value, boardX, boardY, BLOCK_SIZE, currentPiece.value.color)
          }
        }
      }
    }
  }
}

const drawNextPiece = () => {
  if (!nextCtx.value || !nextPiece.value) return

  nextCtx.value.fillStyle = '#f0f4f8'
  nextCtx.value.fillRect(0, 0, 100, 100)

  const shape = nextPiece.value.shape
  const shapeWidth = shape[0].length * BLOCK_SIZE;
  const shapeHeight = shape.length * BLOCK_SIZE;
  const offsetX = (100 - shapeWidth) / 2;
  const offsetY = (100 - shapeHeight) / 2;

  for (let y = 0; y < shape.length; y++) {
    for (let x = 0; x < shape[y].length; x++) {
      if (shape[y][x]) {
        const px = offsetX + x * BLOCK_SIZE;
        const py = offsetY + y * BLOCK_SIZE;
        nextCtx.value.save();
        nextCtx.value.translate(px, py);
        drawCuteBlock(nextCtx.value, 0, 0, BLOCK_SIZE, nextPiece.value.color);
        nextCtx.value.restore();
      }
    }
  }
}

const gameLoop = () => {
  dropPiece()
  drawBoard()
}

const resetInterval = () => {
  if (gameInterval) clearInterval(gameInterval)
  gameInterval = setInterval(gameLoop, dropSpeed.value)
}

const startGame = () => {
  isGameOver.value = false
  isPlaying.value = true
  isPaused.value = false
  score.value = 0
  lines.value = 0
  level.value = 1
  hasUsedUndo.value = false
  previousState.value = null
  
  board.value = createBoard()
  nextPiece.value = createPiece()
  spawnPiece()
  drawBoard()

  resetInterval()
}

const endGame = () => {
  isPlaying.value = false
  isGameOver.value = true
  if (gameInterval) clearInterval(gameInterval)
  updateBestScore()
  emit('save-score', { score: score.value, type: 'game-over' })
}

const updateBestScore = () => {
  if (score.value > bestScore.value) {
    bestScore.value = score.value
    localStorage.setItem('tetris-best-score', bestScore.value)
    playSound(winSound)
  }
}

const saveScoreAndQuit = () => {
  updateBestScore()
  emit('save-score', { score: score.value, type: 'quit' })
}

const handleAction = (action) => {
  if (isPaused.value) {
    isPaused.value = false;
    isPlaying.value = true;
    resetInterval();
  }
  
  if (!isPlaying.value || !currentPiece.value) return

  switch (action) {
    case 'left':
      if (isValidPosition(currentPiece.value, -1, 0)) currentPiece.value.x--;
      break;
    case 'right':
      if (isValidPosition(currentPiece.value, 1, 0)) currentPiece.value.x++;
      break;
    case 'down':
      if (isValidPosition(currentPiece.value, 0, 1)) {
        currentPiece.value.y++;
        score.value += 1; 
      }
      break;
    case 'up':
      const rotated = rotatePiece(currentPiece.value);
      if (isValidPosition(rotated)) currentPiece.value = rotated;
      break;
    case 'space':
      hardDrop();
      break;
  }
  drawBoard();
}

const handleKeyDown = (e) => {
  const keys = ['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', ' '];
  if (keys.includes(e.key)) e.preventDefault();

  switch (e.key) {
    case 'ArrowLeft': handleAction('left'); break;
    case 'ArrowRight': handleAction('right'); break;
    case 'ArrowDown': handleAction('down'); break;
    case 'ArrowUp': handleAction('up'); break;
    case ' ': handleAction('space'); break;
  }
}

onMounted(() => {
  const savedBest = localStorage.getItem('tetris-best-score')
  if (savedBest) bestScore.value = parseInt(savedBest)

  ctx.value = gameCanvas.value.getContext('2d')
  nextCtx.value = nextCanvas.value.getContext('2d')
  board.value = createBoard()
  drawBoard()
  window.addEventListener('keydown', handleKeyDown, { passive: false })
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeyDown)
  if (gameInterval) clearInterval(gameInterval)
  updateBestScore()
})
</script>

<style scoped>
.tetris-game {
  --radius-md: 8px;
  --radius-lg: 12px;
  --cute-gray-medium: #bbada0;
  --cute-gray-light: #f0f4f8;
  --cute-gray-dark: #776e65;
  --cute-blue-light: #e0f7fa;
  --cute-pink-primary: #f48fb1;
  --cute-pink-dark: #ec407a;
  --cute-pink-light: #fce4ec;
  --cute-green-primary: #81c784;
  --cute-green-dark: #4caf50;
  --shadow-sm: 0 4px 6px rgba(0,0,0,0.1);
  --shadow-md: 0 6px 12px rgba(0,0,0,0.15);
  
  max-width: 500px; margin: 0 auto; padding: 20px 10px;
  font-family: 'Clear Sans', 'Helvetica Neue', Arial, sans-serif;
  color: var(--cute-gray-dark);
}

.rules-card { background: var(--cute-blue-light); border-radius: var(--radius-md); margin-bottom: 20px; overflow: hidden; }
.rules-header { padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; cursor: pointer; background: rgba(0,0,0,0.05); }
.rules-header h3 { margin: 0; font-size: 16px; }
.rules-content { padding: 10px 20px; font-size: 14px; line-height: 1.6; }
.rules-content ul { margin: 0; padding-left: 20px; }

.game-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.title-area h2 { margin: 0; font-size: 28px; color: #776e65; }
.scores-container { display: flex; gap: 8px; }
.score-box { background: var(--cute-gray-medium); color: white; padding: 5px 10px; border-radius: var(--radius-md); display: flex; flex-direction: column; align-items: center; min-width: 60px; }
.score-box.highlight { background: #ff9800; }
.score-box .label { font-size: 11px; color: #eee4da; text-transform: uppercase; }
.score-box .value { font-size: 16px; font-weight: bold; }

.actions-bar { display: flex; justify-content: space-between; gap: 10px; margin-bottom: 20px; }
.cute-button { border: none; border-radius: var(--radius-md); padding: 10px 15px; font-weight: bold; cursor: pointer; transition: all 0.2s; flex: 1; color: white; font-size: 14px; box-shadow: var(--shadow-sm);}
.cute-button:active { transform: scale(0.95); }
.cute-button:disabled { opacity: 0.5; cursor: not-allowed; }
.primary { background: #8f7a66; }
.secondary { background: #a39587; }
.success { background: var(--cute-green-dark); }

.game-container { display: flex; justify-content: center; gap: 20px; margin-bottom: 20px; align-items: flex-start;}
.game-board-wrapper { position: relative; }
canvas { border-radius: var(--radius-md); box-shadow: var(--shadow-md); background: #fff;}

.side-panel { display: flex; flex-direction: column; gap: 20px; }
.next-piece-panel { text-align: center; padding: 15px; background: var(--cute-gray-light); border-radius: var(--radius-lg); box-shadow: var(--shadow-sm); }
.next-piece-panel h4 { margin: 0 0 10px 0; font-size: 14px; color: var(--cute-gray-dark); }

.mobile-controls { display: flex; flex-direction: column; align-items: center; gap: 10px; background: var(--cute-gray-light); padding: 15px; border-radius: var(--radius-lg); box-shadow: var(--shadow-sm);}
.ctrl-row { display: flex; gap: 10px; }
.ctrl-btn { 
  width: 45px; height: 45px; border: none; border-radius: 50%; background: #bbada0; color: white; 
  font-size: 20px; font-weight: bold; cursor: pointer; box-shadow: 0 4px 0 #a39587; transition: transform 0.1s, box-shadow 0.1s;
  display: flex; align-items: center; justify-content: center;
}
.ctrl-btn:active { transform: translateY(4px); box-shadow: 0 0 0 #a39587; }
.ctrl-btn.hard-drop { width: 100%; border-radius: 20px; font-size: 14px; background: #EF476F; box-shadow: 0 4px 0 #d63a6e;}
.ctrl-btn.hard-drop:active { box-shadow: 0 0 0 #d63a6e; }

.game-overlay {
  position: absolute; top: 0; left: 0; width: 100%; height: 100%; 
  background: rgba(255, 255, 255, 0.9); z-index: 100; 
  display: flex; flex-direction: column; align-items: center; justify-content: center; 
  border-radius: var(--radius-md); 
}
.game-overlay h3 { font-size: 32px; color: var(--cute-pink-dark); margin: 0 0 10px; }
.game-overlay p { font-size: 16px; margin: 5px 0; color: #555; }
.new-record { color: var(--cute-pink-dark); font-weight: bold; margin-top: 10px;}
.overlay-actions { margin-top: 20px; display: flex; flex-direction: column; gap: 10px; width: 80%; }

.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

@media (max-width: 480px) {
  .title-area h2 { font-size: 24px; }
  .game-container { flex-direction: column; align-items: center; gap: 15px;}
  .side-panel { flex-direction: row; width: 100%; justify-content: space-between; align-items: stretch;}
  .next-piece-panel { flex: 1; }
  .mobile-controls { flex: 2; padding: 10px;}
}
</style>

<style scoped>
:root[data-theme="dark"] canvas { background: var(--cute-bg-card); }
:root[data-theme="dark"] .next-piece-panel { background: var(--cute-input-bg); }
:root[data-theme="dark"] .next-piece-panel h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .game-overlay { background: rgba(20, 20, 30, 0.9); }
:root[data-theme="dark"] .game-overlay p { color: var(--cute-text-sub); }
</style>