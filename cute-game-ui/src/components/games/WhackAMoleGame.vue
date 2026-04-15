<template>
  <div class="whack-a-mole-game">
    <audio ref="hitSound" src="/sounds/hit.mp3" preload="auto"></audio>
    <audio ref="bombSound" src="/sounds/bomb.mp3" preload="auto"></audio>
    <audio ref="missSound" src="/sounds/miss.mp3" preload="auto"></audio>
    <audio ref="winSound" src="/sounds/win.mp3" preload="auto"></audio>

    <div class="rules-card">
      <div class="rules-header" @click="showRules = !showRules">
        <h3>📖 疯狂打地鼠 规则说明</h3>
        <span>{{ showRules ? '收起 ▲' : '展开 ▼' }}</span>
      </div>
      <transition name="fade">
        <div v-if="showRules" class="rules-content">
          <ul>
            <li><strong>基础玩法：</strong>在 30 秒内，点击从草地里冒出来的可爱小动物！</li>
            <li><strong>得分规则：</strong>
              🐹 小仓鼠 = 10 分 | 🐰 稀有白兔 = 50 分 
              <br>💣 <b>注意炸弹！</b> 敲到炸弹会扣 20 分并清空连击！
            </li>
            <li><strong>连击加成 (Combo)：</strong>连续成功敲击小动物，连击数上升，得分翻倍！如果有小动物逃跑，连击会被打断。</li>
            <li><strong>排行榜挑战：</strong>游戏倒计时结束或点击“保存分数”时，你的最高成绩将上传至排行榜。</li>
          </ul>
        </div>
      </transition>
    </div>

    <div class="game-header">
      <div class="title-area">
        <h2>打地鼠 🐹</h2>
        <div class="combo-badge" v-if="combo > 1">Combo x{{ combo }}! 🔥</div>
      </div>
      <div class="scores-container">
        <div class="score-box highlight">
          <span class="label">当前得分</span>
          <span class="value">{{ score }}</span>
        </div>
        <div class="score-box">
          <span class="label">最高分</span>
          <span class="value">{{ bestScore }}</span>
        </div>
        <div class="score-box time-box" :class="{ 'hurry': timeLeft <= 5 }">
          <span class="label">剩余时间</span>
          <span class="value">{{ timeLeft }}s</span>
        </div>
      </div>
    </div>

    <div class="actions-bar">
      <button class="cute-button primary" @click="startGame" :disabled="isPlaying">
        {{ isPlaying ? '疯狂敲击中...' : '▶ 开始游戏' }}
      </button>
      <button class="cute-button success" @click="saveScoreAndQuit">💾 保存并退出</button>
    </div>

    <div class="game-board-container">
      <div class="game-grid">
        <div
          v-for="(hole, index) in holes"
          :key="index"
          class="hole-container"
          @mousedown="whackMole(index)"
          @touchstart.prevent="whackMole(index)"
        >
          <div class="hole-back"></div>
          
          <div class="mole" :class="[hole.type, { active: hole.active, hit: hole.hit }]">
            <span v-if="hole.hit && hole.type !== 'bomb'">😵</span>
            <span v-else-if="hole.hit && hole.type === 'bomb'">💥</span>
            <span v-else-if="hole.type === 'golden'">🐰</span>
            <span v-else-if="hole.type === 'bomb'">💣</span>
            <span v-else>🐹</span>
          </div>

          <div class="hole-front">
            <div class="grass-blade grass-1"></div>
            <div class="grass-blade grass-2"></div>
          </div>
        </div>
      </div>

      <transition name="fade">
        <div v-if="isGameOver" class="game-over-overlay">
          <h3>时间到! ⏰</h3>
          <p>最终得分: <strong>{{ score }}</strong></p>
          <p v-if="score >= bestScore && score > 0" class="new-record">🎉 新纪录诞生！ 🎉</p>
          <div class="overlay-actions">
            <button class="cute-button primary" @click="startGame">再来一局</button>
            <button class="cute-button success" @click="saveScoreAndQuit">上传成绩</button>
          </div>
        </div>
      </transition>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'

const emit = defineEmits(['save-score'])

const showRules = ref(false)

const holesCount = 9
const gameTime = 30
const holes = ref([])

const score = ref(0)
const bestScore = ref(0)
const timeLeft = ref(gameTime)
const combo = ref(1)

const isPlaying = ref(false)
const isGameOver = ref(false)

let gameTimer = null
let spawnTimer = null

const hitSound = ref(null)
const bombSound = ref(null)
const missSound = ref(null)
const winSound = ref(null)

const playSound = (audio) => {
  if (audio.value) {
    audio.value.currentTime = 0;
    audio.value.play().catch(()=>{});
  }
}

const initHoles = () => {
  holes.value = Array(holesCount).fill(null).map(() => ({
    active: false, hit: false, type: 'normal', timeoutId: null
  }))
}

const spawnRandomMoles = () => {
  if (!isPlaying.value) return

  const availableHoles = holes.value
    .map((hole, index) => ({ hole, index }))
    .filter(({ hole }) => !hole.active && !hole.hit)

  if (availableHoles.length > 0) {
    const spawnCount = Math.random() < 0.2 && availableHoles.length >= 2 ? 2 : 1;
    const shuffled = availableHoles.sort(() => 0.5 - Math.random()).slice(0, spawnCount);

    shuffled.forEach(({ index }) => {
      const hole = holes.value[index]
      const rand = Math.random()
      if (rand < 0.15) hole.type = 'bomb'
      else if (rand < 0.3) hole.type = 'golden'
      else hole.type = 'normal'

      hole.active = true
      hole.hit = false

      const stayTime = hole.type === 'golden' ? 700 : (hole.type === 'bomb' ? 1200 : 900)

      hole.timeoutId = setTimeout(() => {
        if (hole.active && !hole.hit) {
          hole.active = false
          if (hole.type !== 'bomb') combo.value = 1
        }
      }, stayTime)
    })
  }

  const nextSpawnTime = Math.random() * 500 + 500
  spawnTimer = setTimeout(spawnRandomMoles, nextSpawnTime)
}

const whackMole = (index) => {
  const hole = holes.value[index]
  if (!hole.active || hole.hit || !isPlaying.value) return

  hole.hit = true
  clearTimeout(hole.timeoutId) 

  if (hole.type === 'bomb') {
    playSound(bombSound)
    score.value = Math.max(0, score.value - 20)
    combo.value = 1 
  } else {
    playSound(hitSound)
    const points = hole.type === 'golden' ? 50 : 10
    score.value += points * combo.value
    combo.value++ 
  }

  setTimeout(() => {
    hole.active = false
    setTimeout(() => { hole.hit = false }, 200)
  }, 400)
}

const startGame = () => {
  isGameOver.value = false
  isPlaying.value = true
  score.value = 0
  combo.value = 1
  timeLeft.value = gameTime
  
  initHoles()

  if (gameTimer) clearInterval(gameTimer)
  if (spawnTimer) clearTimeout(spawnTimer)

  gameTimer = setInterval(() => {
    timeLeft.value--
    if (timeLeft.value <= 0) endGame()
  }, 1000)

  spawnRandomMoles()
}

const endGame = () => {
  isPlaying.value = false
  isGameOver.value = true
  
  if (gameTimer) clearInterval(gameTimer)
  if (spawnTimer) clearTimeout(spawnTimer)
  
  holes.value.forEach(hole => {
    if (hole.timeoutId) clearTimeout(hole.timeoutId)
    hole.active = false
  })

  updateBestScore()
  emit('save-score', { score: score.value, type: 'game-over' })
}

const updateBestScore = () => {
  if (score.value > bestScore.value) {
    bestScore.value = score.value
    localStorage.setItem('whack-best-score', bestScore.value)
    playSound(winSound)
  }
}

const saveScoreAndQuit = () => {
  updateBestScore()
  emit('save-score', { score: score.value, type: 'quit' })
}

onMounted(() => {
  const savedBestScore = localStorage.getItem('whack-best-score')
  if (savedBestScore) bestScore.value = parseInt(savedBestScore)
  initHoles()
})

onUnmounted(() => {
  if (gameTimer) clearInterval(gameTimer)
  if (spawnTimer) clearTimeout(spawnTimer)
  holes.value.forEach(h => { if(h.timeoutId) clearTimeout(h.timeoutId) })
})
</script>

<style scoped>
.whack-a-mole-game {
  --radius-md: 8px; --radius-lg: 12px; --cute-gray-medium: #bbada0; --cute-gray-dark: #776e65;
  --cute-blue-light: #e0f7fa; --cute-pink-dark: #ec407a; --cute-pink-light: #fce4ec;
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
.combo-badge { background: #ff9800; color: white; padding: 2px 8px; border-radius: 12px; font-size: 12px; font-weight: bold; animation: pop 0.3s; display: inline-block; margin-top: 5px; }
.scores-container { display: flex; gap: 8px; margin-top: 10px;}
.score-box { background: var(--cute-gray-medium); color: white; padding: 5px 12px; border-radius: var(--radius-md); display: flex; flex-direction: column; align-items: center; min-width: 60px; }
.score-box.highlight { background: #ff9800; }
.score-box.time-box.hurry { background: #EF476F; animation: pop 1s infinite; }
.score-box .label { font-size: 11px; color: #eee4da; text-transform: uppercase; }
.score-box .value { font-size: 16px; font-weight: bold; }

.actions-bar { display: flex; justify-content: space-between; gap: 10px; margin-bottom: 20px; }
.cute-button { border: none; border-radius: var(--radius-md); padding: 10px 15px; font-weight: bold; cursor: pointer; transition: all 0.2s; flex: 1; color: white; font-size: 14px; box-shadow: var(--shadow-sm); user-select: none;}
.cute-button:active { transform: scale(0.95); }
.primary { background: #8f7a66; } .success { background: var(--cute-green-dark); }

.game-board-container { position: relative; background: #aed581; padding: 20px; border-radius: var(--radius-lg); box-shadow: inset 0 0 20px rgba(0,0,0,0.1); }
.game-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; max-width: 400px; margin: 0 auto; }

.hole-container { position: relative; aspect-ratio: 1; cursor: pointer; touch-action: manipulation; }
.hole-back { position: absolute; width: 80%; height: 35%; background: #3e2723; border-radius: 50%; bottom: 15%; left: 10%; box-shadow: inset 0 5px 10px rgba(0,0,0,0.5); }
.mole { position: absolute; width: 70%; height: 70%; bottom: 20%; left: 15%; font-size: 55px; display: flex; align-items: flex-end; justify-content: center; z-index: 2; transform: translateY(100%) scale(0.8); opacity: 0; transition: transform 0.15s cubic-bezier(0.25, 0.46, 0.45, 0.94), opacity 0.1s; user-select: none; }
.mole.active { transform: translateY(0) scale(1); opacity: 1; }
.mole.hit { transform: translateY(0) scale(0.9); animation: shake 0.2s; }

.hole-front { position: absolute; width: 100%; height: 45%; background: linear-gradient(180deg, #81c784 0%, #66bb6a 100%); border-radius: 45% 45% 20% 20%; bottom: 0; left: 0; z-index: 3; border-top: 4px solid #558b2f; box-shadow: 0 4px 0 rgba(0,0,0,0.1); }
.grass-blade { position: absolute; width: 6px; height: 12px; background: #558b2f; border-radius: 5px 5px 0 0; top: -8px; }
.grass-1 { left: 20%; transform: rotate(-15deg); } .grass-2 { right: 25%; transform: rotate(20deg); height: 16px; top: -12px;}

.game-over-overlay { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: rgba(255, 255, 255, 0.9); z-index: 100; display: flex; flex-direction: column; align-items: center; justify-content: center; border-radius: var(--radius-lg); }
.game-over-overlay h3 { font-size: 32px; color: var(--cute-pink-dark); margin: 0 0 10px; }
.game-over-overlay p { font-size: 20px; margin: 5px 0; color: #555; }
.new-record { color: var(--cute-pink-dark); font-weight: bold; animation: pop 1s infinite; margin-top: 10px;}
.overlay-actions { margin-top: 20px; display: flex; gap: 10px; }

@keyframes pop { 0% { transform: scale(0.8); } 50% { transform: scale(1.1); } 100% { transform: scale(1); } }
@keyframes shake { 0%, 100% { transform: translateX(0) scale(0.9); } 25% { transform: translateX(-5px) scale(0.9); } 75% { transform: translateX(5px) scale(0.9); } }

.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; } .fade-enter-from, .fade-leave-to { opacity: 0; }

@media (max-width: 480px) {
  .title-area h2 { font-size: 24px; } .game-grid { gap: 10px; } .mole { font-size: 45px; }
  .hole-front { border-top: 2px solid #558b2f; } .overlay-actions { flex-direction: column; width: 80%; }
}
</style>