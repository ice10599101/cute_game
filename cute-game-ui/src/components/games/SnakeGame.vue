<template>
  <div class="snake-game">
    <audio ref="eatSound" src="/sounds/eat.mp3" preload="auto"></audio>
    <audio ref="missSound" src="/sounds/miss.mp3" preload="auto"></audio> 
    <audio ref="winSound" src="/sounds/win.mp3" preload="auto"></audio> 

    <div class="rules-card">
      <div class="rules-header" @click="showRules = !showRules">
        <h3>📖 贪吃蛇游戏规则说明</h3>
        <span>{{ showRules ? '收起 ▲' : '展开 ▼' }}</span>
      </div>
      <transition name="fade">
        <div v-if="showRules" class="rules-content">
          <ul>
            <li><strong>玩法：</strong>使用方向键 <b>↑ ↓ ← →</b> 控制这条超级可爱的蛇移动，去吃美味的粉色苹果。</li>
            <li><strong>得分与难度：</strong>吃到苹果可以得分并让蛇身变长。随着长度增加，蛇的移动速度会逐渐加快！</li>
            <li><strong>连击得分 (Combo)：</strong>吃到苹果后，快速吃到下一个苹果，你的 Combo 连击数会增加！连击得分有翻倍加成！</li>
            <li><strong>免死金牌 (Undo)：</strong>如果不小心撞墙，在结算界面点击“撤销移动”，游戏会倒退一格并暂停。按下安全的方向键即可复活！（每局限用一次）</li>
            <li><strong>排行榜挑战：</strong>游戏结束或点击“保存分数”时，你的成绩将上传至排行榜。</li>
          </ul>
        </div>
      </transition>
    </div>

    <div class="game-header">
      <div class="title-area">
        <h2>贪吃蛇 🐍</h2>
        <div class="combo-badge" v-if="combo > 1">Combo x{{ combo }}! 🔥</div>
      </div>
      <div class="scores-container">
        <div class="score-box">
          <span class="label">等级/得分</span>
          <span class="value">L{{ level }} / {{ score }}</span>
        </div>
        <div class="score-box">
          <span class="label">最高分</span>
          <span class="value">{{ bestScore }}</span>
        </div>
        <div class="score-box">
          <span class="label">长度</span>
          <span class="value">{{ snake.length }}</span>
        </div>
      </div>
    </div>

    <div class="actions-bar">
      <button class="cute-button secondary" @click="undo" :disabled="!previousState || hasUsedUndo">
        ↩ 撤销移动 {{ hasUsedUndo ? '(已用)' : '(1次)' }}
      </button>
      <button class="cute-button primary" @click="startGame" :disabled="isPlaying">
        {{ isPlaying ? '游戏中 L'+level : '开始游戏' }}
      </button>
      <button class="cute-button success" @click="saveScoreAndQuit">💾 保存并退出</button>
    </div>

    <div class="combo-container" v-show="isPlaying || isPaused">
      <span class="combo-text">Combo 计时:</span>
      <div class="combo-bar-bg">
        <div class="combo-bar-fill" :style="comboBarWidth"></div>
      </div>
    </div>

    <div class="game-board-container">
      <div class="canvas-wrapper">
        <canvas ref="gameCanvas" width="400" height="400"></canvas>
      </div>

      <transition name="fade">
        <div v-if="isGameOver" class="game-over-overlay">
          <h3>游戏结束!</h3>
          <p>最终得分: <strong>{{ score }}</strong></p>
          <p v-if="score >= bestScore && score > 0" class="new-record">🎉 新纪录诞生！ 🎉</p>
          <div class="overlay-actions">
            <button class="cute-button secondary" @click="undo" v-if="previousState && !hasUsedUndo">✨ 立即复活</button>
            <button class="cute-button primary" @click="startGame">再来一局</button>
            <button class="cute-button success" @click="saveScoreAndQuit">上传成绩</button>
          </div>
        </div>
      </transition>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'

const emit = defineEmits(['save-score'])

const gameCanvas = ref(null)
const ctx = ref(null)

const gridSize = 20
const canvasSize = 400
const cellSize = canvasSize / gridSize
const comboBaseTime = 5000; 

const showRules = ref(false)
const snake = ref([])
const food = ref({ x: 0, y: 0 })
const nextDirection = ref('right') 
const direction = ref('right')
const score = ref(0)
const bestScore = ref(0)
const combo = ref(1)
const level = ref(1)

const isPlaying = ref(false)
const isGameOver = ref(false)
const isPaused = ref(false) 

const previousState = ref(null) 
const hasUsedUndo = ref(false) 
const comboTimeRemaining = ref(0)

let gameInterval = null
let comboInterval = null

const eatSound = ref(null)
const winSound = ref(null)

const playSound = (audioRef) => {
  if (audioRef.value) {
    audioRef.value.currentTime = 0
    audioRef.value.play().catch(() => {})
  }
}

const gameSpeedInterval = computed(() => {
  const baseInterval = 200;
  return Math.max(80, baseInterval - (level.value - 1) * 20);
});

const comboBarWidth = computed(() => {
  const currentLevelFactor = level.value * 200; 
  const baseTimeFactor = Math.max(1000, comboBaseTime - currentLevelFactor);
  const percentage = (comboTimeRemaining.value / baseTimeFactor) * 100;
  return { width: `${percentage}%` };
});

const initSnake = () => {
  snake.value = [
    { x: 10, y: 10 },
    { x: 9, y: 10 },
    { x: 8, y: 10 }
  ]
}

const generateFood = () => {
  let newFood
  do {
    newFood = {
      x: Math.floor(Math.random() * gridSize),
      y: Math.floor(Math.random() * gridSize)
    }
  } while (snake.value.some(segment => segment.x === newFood.x && segment.y === newFood.y))
  food.value = newFood
}

const saveState = () => {
  previousState.value = {
    snake: JSON.parse(JSON.stringify(snake.value)),
    score: score.value,
    direction: direction.value,
    nextDirection: nextDirection.value,
    level: level.value,
    combo: combo.value,
    comboTimeRemaining: comboTimeRemaining.value
  };
};

const undo = () => {
  if (previousState.value && !hasUsedUndo.value) {
    snake.value = previousState.value.snake;
    score.value = previousState.value.score;
    direction.value = previousState.value.direction;
    nextDirection.value = previousState.value.nextDirection;
    level.value = previousState.value.level;
    combo.value = previousState.value.combo;
    comboTimeRemaining.value = previousState.value.comboTimeRemaining;

    hasUsedUndo.value = true;
    previousState.value = null; 

    isGameOver.value = false;
    isPlaying.value = false;
    isPaused.value = true;

    if (gameInterval) clearInterval(gameInterval);
    if (comboInterval) clearInterval(comboInterval);

    draw();
  }
};

const draw = () => {
  if (!ctx.value) return

  ctx.value.fillStyle = '#f5f5f5'; 
  ctx.value.fillRect(0, 0, canvasSize, canvasSize);

  ctx.value.fillStyle = '#eaf7f6';
  for (let y = 0; y < gridSize; y++) {
    for (let x = 0; x < gridSize; x++) {
      if ((x + y) % 2 === 0) {
        ctx.value.fillRect(x * cellSize, y * cellSize, cellSize, cellSize);
      }
    }
  }

  const foodCenterX = food.value.x * cellSize + cellSize / 2;
  const foodCenterY = food.value.y * cellSize + cellSize / 2;
  const foodRadius = cellSize / 2 - 1;

  ctx.value.fillStyle = '#FF6B9D'; 
  ctx.value.beginPath(); ctx.value.arc(foodCenterX, foodCenterY, foodRadius, 0, Math.PI * 2); ctx.value.fill();
  ctx.value.fillStyle = '#d63a6e';
  ctx.value.fillRect(foodCenterX - 1, foodCenterY - foodRadius, 2, 5);
  ctx.value.fillStyle = '#4ECDC4';
  ctx.value.beginPath();
  ctx.value.moveTo(foodCenterX, foodCenterY - foodRadius - 1);
  ctx.value.quadraticCurveTo(foodCenterX + 4, foodCenterY - foodRadius - 5, foodCenterX + 2, foodCenterY - foodRadius + 1);
  ctx.value.fill();

  snake.value.forEach((segment, index) => {
    const x = segment.x * cellSize;
    const y = segment.y * cellSize;
    const w = cellSize;
    const h = cellSize;
    const cornerRadius = 6; 

    if (index === 0) {
      drawRoundedRect(ctx.value, x + 1, y + 1, w - 2, h - 2, cornerRadius + 2);
      ctx.value.fillStyle = '#2ca89f'; 
      ctx.value.fill();

      const centerX = x + cellSize / 2;
      const centerY = y + cellSize / 2;
      const eyeSize = 3; 
      const eyeWhiteRadius = 5; 

      ctx.value.fillStyle = 'white';
      ctx.value.strokeStyle = '#22837b'; 
      ctx.value.lineWidth = 1;

      let eyeLeftX, eyeLeftY, eyeRightX, eyeRightY;
      if (direction.value === 'right') { eyeLeftX = centerX + 4; eyeLeftY = centerY - 4; eyeRightX = centerX + 4; eyeRightY = centerY + 4; } 
      else if (direction.value === 'left') { eyeLeftX = centerX - 4; eyeLeftY = centerY + 4; eyeRightX = centerX - 4; eyeRightY = centerY - 4; } 
      else if (direction.value === 'up') { eyeLeftX = centerX - 4; eyeLeftY = centerY - 4; eyeRightX = centerX + 4; eyeRightY = centerY - 4; } 
      else if (direction.value === 'down') { eyeLeftX = centerX + 4; eyeLeftY = centerY + 4; eyeRightX = centerX - 4; eyeRightY = centerY + 4; }

      ctx.value.beginPath(); ctx.value.arc(eyeLeftX, eyeLeftY, eyeWhiteRadius, 0, Math.PI * 2); ctx.value.fill(); ctx.value.stroke();
      ctx.value.beginPath(); ctx.value.arc(eyeRightX, eyeRightY, eyeWhiteRadius, 0, Math.PI * 2); ctx.value.fill(); ctx.value.stroke();
      ctx.value.fillStyle = 'black';
      ctx.value.beginPath(); ctx.value.arc(eyeLeftX, eyeLeftY, eyeSize, 0, Math.PI * 2); ctx.value.fill();
      ctx.value.beginPath(); ctx.value.arc(eyeRightX, eyeRightY, eyeSize, 0, Math.PI * 2); ctx.value.fill();

    } else {
      const isTail = (index === snake.value.length - 1); 
      const bodyRadius = isTail ? 10 : cornerRadius; 

      drawRoundedRect(ctx.value, x + 2, y + 2, w - 4, h - 4, bodyRadius);
      ctx.value.fillStyle = (index % 2 === 0) ? '#4ECDC4' : '#68e4de';
      ctx.value.fill();
    }
  });

  if (isPaused.value) {
    ctx.value.fillStyle = 'rgba(255, 255, 255, 0.75)';
    ctx.value.fillRect(0, 0, canvasSize, canvasSize);
    ctx.value.fillStyle = '#ec407a';
    ctx.value.font = 'bold 22px Arial, sans-serif';
    ctx.value.textAlign = 'center';
    ctx.value.fillText('✨ 已撤销，死里逃生 ✨', canvasSize / 2, canvasSize / 2 - 15);
    ctx.value.fillStyle = '#776e65';
    ctx.value.font = 'bold 16px Arial, sans-serif';
    ctx.value.fillText('请按下安全的方向键继续游戏', canvasSize / 2, canvasSize / 2 + 15);
  }
}

function drawRoundedRect(ctx, x, y, width, height, radius) {
  ctx.beginPath(); ctx.moveTo(x + radius, y); ctx.lineTo(x + width - radius, y); ctx.quadraticCurveTo(x + width, y, x + width, y + radius); ctx.lineTo(x + width, y + height - radius); ctx.quadraticCurveTo(x + width, y + height, x + width - radius, y + height); ctx.lineTo(x + radius, y + height); ctx.quadraticCurveTo(x, y + height, x, y + height - radius); ctx.lineTo(x, y + radius); ctx.quadraticCurveTo(x, y, x + radius, y); ctx.closePath();
}

const update = () => {
  direction.value = nextDirection.value;
  saveState(); 
  const head = { ...snake.value[0] }

  switch (direction.value) {
    case 'up': head.y -= 1; break
    case 'down': head.y += 1; break
    case 'left': head.x -= 1; break
    case 'right': head.x += 1; break
  }

  if (
    head.x < 0 || head.x >= gridSize || head.y < 0 || head.y >= gridSize ||
    snake.value.some(segment => segment.x === head.x && segment.y === head.y)
  ) {
    endGame();
    return;
  }

  snake.value.unshift(head)

  if (head.x === food.value.x && head.y === food.value.y) {
    playSound(eatSound);
    score.value += 10 + (combo.value * 10);
    combo.value += 1;
    resetComboInterval(); 

    if (snake.value.length % 5 === 0) {
      level.value += 1;
      resetGameInterval(); 
    }
    generateFood()
  } else {
    snake.value.pop()
  }

  draw()
}

const resetComboInterval = () => {
  if (comboInterval) clearInterval(comboInterval);
  const baseTimeFactor = Math.max(1000, comboBaseTime - (level.value * 200));
  comboTimeRemaining.value = baseTimeFactor;
  
  comboInterval = setInterval(() => {
    comboTimeRemaining.value -= 50;
    if (comboTimeRemaining.value <= 0) {
      combo.value = 1; 
      if (comboInterval) clearInterval(comboInterval);
    }
  }, 50);
};

const resumeComboInterval = () => {
  if (comboInterval) clearInterval(comboInterval);
  comboInterval = setInterval(() => {
    comboTimeRemaining.value -= 50;
    if (comboTimeRemaining.value <= 0) {
      combo.value = 1; 
      if (comboInterval) clearInterval(comboInterval);
    }
  }, 50);
}

const resetGameInterval = () => {
  if (gameInterval) clearInterval(gameInterval)
  gameInterval = setInterval(update, gameSpeedInterval.value);
};

const startGame = () => {
  isGameOver.value = false;
  isPlaying.value = true;
  isPaused.value = false;
  score.value = 0;
  direction.value = 'right';
  nextDirection.value = 'right';
  level.value = 1;
  combo.value = 1;
  comboTimeRemaining.value = 0;
  hasUsedUndo.value = false;
  previousState.value = null;

  initSnake();
  generateFood();
  draw();
  resetGameInterval(); 
}

const endGame = () => {
  isPlaying.value = false;
  isGameOver.value = true;
  if (gameInterval) clearInterval(gameInterval)
  if (comboInterval) clearInterval(comboInterval)
  
  updateBestScore();
  emit('save-score', { score: score.value, type: 'game-over' });
}

const updateBestScore = () => {
  if (score.value > bestScore.value) {
    bestScore.value = score.value;
    localStorage.setItem('snake-best-score', bestScore.value);
    playSound(winSound);
  }
};

const saveScoreAndQuit = () => {
  updateBestScore();
  emit('save-score', { score: score.value, type: 'quit' });
};

const handleKeyDown = (e) => {
  const validKeys = ['ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight'];
  if (!validKeys.includes(e.key)) return;
  e.preventDefault(); 

  if (isPaused.value) {
    isPaused.value = false;
    isPlaying.value = true;

    if (e.key === 'ArrowUp' && direction.value !== 'down') nextDirection.value = 'up';
    if (e.key === 'ArrowDown' && direction.value !== 'up') nextDirection.value = 'down';
    if (e.key === 'ArrowLeft' && direction.value !== 'right') nextDirection.value = 'left';
    if (e.key === 'ArrowRight' && direction.value !== 'left') nextDirection.value = 'right';

    resetGameInterval();
    if (combo.value > 1 && comboTimeRemaining.value > 0) resumeComboInterval();
    return; 
  }

  if (!isPlaying.value) return;

  switch (e.key) {
    case 'ArrowUp': if (direction.value !== 'down') nextDirection.value = 'up'; break;
    case 'ArrowDown': if (direction.value !== 'up') nextDirection.value = 'down'; break;
    case 'ArrowLeft': if (direction.value !== 'right') nextDirection.value = 'left'; break;
    case 'ArrowRight': if (direction.value !== 'left') nextDirection.value = 'right'; break;
  }
}

onMounted(() => {
  const savedBestScore = localStorage.getItem('snake-best-score');
  if (savedBestScore) bestScore.value = parseInt(savedBestScore);

  ctx.value = gameCanvas.value.getContext('2d')
  window.addEventListener('keydown', handleKeyDown)
  
  initSnake();
  generateFood();
  draw();
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeyDown)
  if (gameInterval) clearInterval(gameInterval)
  if (comboInterval) clearInterval(comboInterval)
  updateBestScore();
})
</script>

<style scoped>
.snake-game {
  --radius-md: 8px; --radius-lg: 12px; --cute-gray-medium: #bbada0; --cute-gray-light: #cdc1b4;
  --cute-gray-dark: #776e65; --cute-blue-light: #e0f7fa; --cute-pink-primary: #f48fb1;
  --cute-pink-dark: #ec407a; --cute-pink-light: #fce4ec; --cute-green-primary: #81c784;
  --cute-green-dark: #4caf50; --shadow-md: 0 6px 12px rgba(0,0,0,0.15);
  max-width: 500px; margin: 0 auto; padding: 20px 10px; font-family: 'Clear Sans', 'Helvetica Neue', Arial, sans-serif; color: var(--cute-gray-dark);
}
.rules-card { background: var(--cute-blue-light); border-radius: var(--radius-md); margin-bottom: 20px; overflow: hidden; }
.rules-header { padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; cursor: pointer; background: rgba(0,0,0,0.05); }
.rules-header h3 { margin: 0; font-size: 16px; }
.rules-content { padding: 10px 20px; font-size: 14px; line-height: 1.6; }
.rules-content ul { margin: 0; padding-left: 20px; }
.game-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.title-area h2 { margin: 0; font-size: 28px; color: #776e65; }
.combo-badge { background: #ff9800; color: white; padding: 2px 8px; border-radius: 12px; font-size: 12px; font-weight: bold; animation: pop 0.3s cubic-bezier(0.175, 0.885, 0.32, 1.275); display: inline-block; margin-top: 5px; }
.scores-container { display: flex; gap: 8px; }
.score-box { background: var(--cute-gray-medium); color: white; padding: 5px 12px; border-radius: var(--radius-md); display: flex; flex-direction: column; align-items: center; min-width: 50px; }
.score-box .label { font-size: 11px; color: #eee4da; text-transform: uppercase; }
.score-box .value { font-size: 18px; font-weight: bold; }
.actions-bar { display: flex; justify-content: space-between; gap: 10px; margin-bottom: 20px; }
.cute-button { border: none; border-radius: var(--radius-md); padding: 10px 15px; font-weight: bold; cursor: pointer; transition: opacity 0.2s, transform 0.1s; flex: 1; color: white; font-size: 14px; box-shadow: 0 4px 6px rgba(0,0,0,0.1);}
.cute-button:active { transform: scale(0.95); }
.cute-button:disabled { opacity: 0.5; cursor: not-allowed; }
.primary { background: #8f7a66; }
.primary:hover { background: #9c8772; }
.secondary { background: #a39587; }
.success { background: var(--cute-green-dark); }
.success:hover { background: #43a047; }
.combo-container { display: flex; align-items: center; gap: 10px; margin-bottom: 20px; padding: 0 5px; }
.combo-text { font-size: 13px; color: #776e65; }
.combo-bar-bg { flex: 1; height: 10px; background: rgba(0,0,0,0.1); border-radius: 5px; overflow: hidden;}
.combo-bar-fill { height: 100%; background: #ff9800; border-radius: 5px; transition: width 0.05s linear; }
.game-board-container { position: relative; display: flex; justify-content: center; margin-bottom: 20px; }
.canvas-wrapper { border: 4px solid var(--cute-pink-primary); border-radius: var(--radius-lg); box-shadow: var(--shadow-md); overflow: hidden; background: #fff; }
.game-over-overlay { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: rgba(238, 228, 218, 0.85); z-index: 100; display: flex; flex-direction: column; align-items: center; justify-content: center; border-radius: var(--radius-lg); }
.game-over-overlay h3 { font-size: 40px; color: var(--cute-pink-dark); margin: 0 0 10px; }
.game-over-overlay p { font-size: 20px; margin: 5px 0; color: #555;}
.new-record { color: var(--cute-pink-dark); font-weight: bold; animation: pop 1s infinite; }
.overlay-actions { margin-top: 20px; display: flex; gap: 10px; flex-wrap: wrap; justify-content: center;}
@keyframes pop { 0% { transform: scale(0.8); } 50% { transform: scale(1.1); } 100% { transform: scale(1); } }
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
@media (max-width: 480px) {
  .title-area h2 { font-size: 24px; }
  .scores-container { gap: 4px; }
  .score-box { min-width: 40px; padding: 5px 8px; }
  .game-header, .actions-bar { flex-direction: column; align-items: stretch; gap: 10px;}
  .canvas-wrapper canvas { width: 300px; height: 300px; }
  .game-over-overlay h3 { font-size: 32px; }
  .overlay-actions { flex-direction: column; width: 80%; }
}
</style>

<style scoped>
:root[data-theme="dark"] .canvas-wrapper { background: var(--cute-bg-card); }
:root[data-theme="dark"] .game-over-overlay { background: rgba(20, 20, 30, 0.9); }
:root[data-theme="dark"] .game-over-overlay p { color: var(--cute-text-sub); }
</style>