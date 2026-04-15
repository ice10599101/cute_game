<template>
  <div class="memory-game">
    <audio ref="flipSound" src="/sounds/flip.mp3" preload="auto"></audio>
    <audio ref="matchSound" src="/sounds/match.mp3" preload="auto"></audio>
    <audio ref="missSound" src="/sounds/miss.mp3" preload="auto"></audio>
    <audio ref="winSound" src="/sounds/win.mp3" preload="auto"></audio>

    <div class="rules-card">
      <div class="rules-header" @click="showRules = !showRules">
        <h3>📖 游戏规则与玩法说明</h3>
        <span>{{ showRules ? '收起 ▲' : '展开 ▼' }}</span>
      </div>
      <transition name="fade">
        <div v-if="showRules" class="rules-content">
          <ul>
            <li><strong>基础玩法：</strong>点击卡片翻面，记住图案。连续翻开两张图案相同的卡片即可配对成功。</li>
            <li><strong>计分规则：</strong>每次成功配对获得基础分 (100分)。</li>
            <li><strong>连击加成 (Combo)：</strong><strong>连续</strong>配对成功会增加连击数，分数翻倍！</li>
            <li><strong>失误惩罚：</strong>配对失败会中断连击，如果连续失误次数过多，会扣除少量分数哦。</li>
            <li><strong>排行榜挑战：</strong>以最高分通关，或点击“保存分数”将你的成绩上传至排行榜。</li>
          </ul>
        </div>
      </transition>
    </div>

    <div class="game-header">
      <div class="title-area">
        <h2>记忆翻牌 🃏</h2>
        <div class="combo-badge" v-if="combo > 1">Combo x{{ combo }}! 🔥</div>
      </div>
      <div class="scores-container">
        <div class="score-box">
          <span class="label">得分</span>
          <span class="value">{{ score }}</span>
        </div>
        <div class="score-box">
          <span class="label">最高分</span>
          <span class="value">{{ bestScore }}</span>
        </div>
        <div class="score-box">
          <span class="label">步数</span>
          <span class="value">{{ flips }}</span>
        </div>
      </div>
    </div>

    <div class="actions-bar">
      <button class="cute-button primary" @click="initGame">↻ 重新开始</button>
      <button class="cute-button success" @click="saveScoreAndQuit">💾 保存并退出</button>
    </div>

    <div class="memory-board-container">
      <div class="memory-grid">
        <div
          v-for="(card, index) in cards"
          :key="index"
          class="memory-card"
          :class="{ 'flipped': card.flipped || card.matched, 'matched': card.matched, 'error-shake': card.isError }"
          @click="onCardClick(index)"
        >
          <div class="card-inner">
            <div class="card-front">?</div>
            <div class="card-back">{{ card.icon }}</div>
          </div>
        </div>
      </div>

      <transition name="fade">
        <div v-if="allMatched" class="win-overlay">
          <div class="confetti">🎉🏆🎉</div>
          <h3>恭喜你，记忆大师！</h3>
          <div class="stats">
            <p>最终得分: <strong>{{ score }}</strong></p>
            <p>总共尝试: <strong>{{ flips }}</strong> 步</p>
          </div>
          <p v-if="score >= bestScore && score > 0" class="new-record">🎉 创造了新纪录！ 🎉</p>
          <div class="overlay-actions">
            <button class="cute-button primary" @click="initGame">再来一局</button>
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

const icons = ['🎮', '🎲', '🎯', '🎨', '🎭', '🎪', '🎢', '🎡']
const baseScore = 100 
const penaltyThreshold = 3 
const penaltyScore = 10 

const cards = ref([])
const flippedCards = ref([])
const flips = ref(0)
const score = ref(0)
const bestScore = ref(0)
const combo = ref(1)
const consecutiveMisses = ref(0) 
const showRules = ref(false)
const isChecking = ref(false) 

const flipSound = ref(null)
const matchSound = ref(null)
const missSound = ref(null)
const winSound = ref(null)

const playSound = (audioRef) => {
  if (audioRef.value) {
    audioRef.value.currentTime = 0
    audioRef.value.play().catch(() => {})
  }
}

const totalPairs = icons.length
const matchedPairsCount = computed(() => cards.value.filter(card => card.matched).length / 2)
const allMatched = computed(() => matchedPairsCount.value === totalPairs)

const initGame = () => {
  const shuffledIcons = [...icons, ...icons]
  for (let i = shuffledIcons.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1))
    ;[shuffledIcons[i], shuffledIcons[j]] = [shuffledIcons[j], shuffledIcons[i]]
  }
  cards.value = shuffledIcons.map((icon, index) => ({
    id: index, icon, flipped: false, matched: false, isError: false 
  }))
  flippedCards.value = []
  flips.value = 0
  score.value = 0
  combo.value = 1
  consecutiveMisses.value = 0
  isChecking.value = false
}

const onCardClick = (index) => {
  const card = cards.value[index]
  if (isChecking.value || card.flipped || card.matched) return

  playSound(flipSound)
  card.flipped = true
  flippedCards.value.push(card)

  if (flippedCards.value.length === 2) {
    flips.value++
    checkMatch()
  }
}

const checkMatch = () => {
  isChecking.value = true
  const [card1, card2] = flippedCards.value

  if (card1.icon === card2.icon) {
    playSound(matchSound)
    score.value += baseScore * combo.value
    combo.value++
    consecutiveMisses.value = 0
    card1.matched = true
    card2.matched = true
    flippedCards.value = []
    isChecking.value = false

    if (matchedPairsCount.value === totalPairs) handleWin()
  } else {
    playSound(missSound)
    combo.value = 1
    consecutiveMisses.value++
    if (consecutiveMisses.value >= penaltyThreshold) score.value = Math.max(0, score.value - penaltyScore)

    card1.isError = true
    card2.isError = true

    setTimeout(() => {
      card1.flipped = false
      card2.flipped = false
      card1.isError = false
      card2.isError = false
      flippedCards.value = []
      isChecking.value = false
    }, 800) 
  }
}

const handleWin = () => {
  playSound(winSound)
  updateBestScore()
  setTimeout(() => emit('save-score', { score: score.value, type: 'game-over' }), 500)
}

const updateBestScore = () => {
  if (score.value > bestScore.value) {
    bestScore.value = score.value
    localStorage.setItem('memory-game-best-score', bestScore.value)
  }
}

const saveScoreAndQuit = () => {
  updateBestScore()
  emit('save-score', { score: score.value, type: 'quit' })
}

onMounted(() => {
  const savedBestScore = localStorage.getItem('memory-game-best-score')
  if (savedBestScore) bestScore.value = parseInt(savedBestScore)
  initGame()
})

const timers = []

const originalSetTimeout = window.setTimeout
window.setTimeout = (fn, delay, ...args) => {
  const id = originalSetTimeout(fn, delay, ...args)
  timers.push(id)
  return id
}

onUnmounted(() => {
  timers.forEach(id => clearTimeout(id))
})
</script>

<style scoped>
.memory-game {
  --radius-md: 8px; --radius-lg: 12px; --cute-gray-medium: #bbada0; --cute-gray-dark: #776e65;
  --cute-blue-light: #e0f7fa; --cute-blue-macaron: #b2ebf2; --cute-pink-primary: #f48fb1;
  --cute-pink-dark: #ec407a; --cute-green-light: #e8f5e9; --cute-green-primary: #81c784;
  --cute-green-dark: #4caf50; --shadow-sm: 0 4px 6px rgba(0,0,0,0.1); --shadow-md: 0 6px 12px rgba(0,0,0,0.15);
  max-width: 500px; margin: 0 auto; padding: 20px 10px; font-family: 'Clear Sans', Arial, sans-serif; color: var(--cute-gray-dark);
}

.rules-card { background: var(--cute-blue-light); border-radius: var(--radius-md); margin-bottom: 20px; overflow: hidden; }
.rules-header { padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; cursor: pointer; background: rgba(0,0,0,0.05); }
.rules-header h3 { margin: 0; font-size: 16px; }
.rules-content { padding: 10px 20px; font-size: 14px; line-height: 1.6; }
.rules-content ul { margin: 0; padding-left: 20px; }
.game-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.title-area h2 { margin: 0; font-size: 28px; color: #776e65; }
.combo-badge { background: #ff9800; color: white; padding: 2px 8px; border-radius: 12px; font-size: 12px; font-weight: bold; display: inline-block; margin-top: 5px; animation: pop 0.3s; }
.scores-container { display: flex; gap: 8px; }
.score-box { background: var(--cute-gray-medium); color: white; padding: 5px 12px; border-radius: var(--radius-md); display: flex; flex-direction: column; align-items: center; min-width: 50px; }
.score-box .label { font-size: 11px; color: #eee4da; text-transform: uppercase; }
.score-box .value { font-size: 18px; font-weight: bold; }

.actions-bar { display: flex; justify-content: space-between; gap: 10px; margin-bottom: 20px; }
.cute-button { border: none; border-radius: var(--radius-md); padding: 10px 15px; font-weight: bold; cursor: pointer; transition: all 0.2s; flex: 1; color: white; font-size: 14px; box-shadow: var(--shadow-sm); }
.cute-button:active { transform: scale(0.95); }
.primary { background: #8f7a66; } .primary:hover { background: #9c8772; }
.success { background: var(--cute-green-dark); } .success:hover { background: #43a047; }

.memory-board-container { position: relative; background: rgba(187, 173, 160, 0.3); padding: 15px; border-radius: var(--radius-lg); }
.memory-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; width: 100%; }
.memory-card { aspect-ratio: 1; perspective: 1000px; cursor: pointer; touch-action: manipulation; }
.card-inner { width: 100%; height: 100%; position: relative; transform-style: preserve-3d; transition: transform 0.5s; border-radius: var(--radius-md); box-shadow: var(--shadow-sm); }
.memory-card.flipped .card-inner { transform: rotateY(180deg); }
.memory-card:not(.flipped):hover .card-inner { transform: translateY(-3px); box-shadow: var(--shadow-md); }
.card-front, .card-back { position: absolute; width: 100%; height: 100%; backface-visibility: hidden; display: flex; align-items: center; justify-content: center; font-size: 36px; border-radius: var(--radius-md); }
.card-front { background: linear-gradient(135deg, var(--cute-pink-primary) 0%, var(--cute-pink-dark) 100%); color: rgba(255,255,255,0.8); font-weight: bold; }
.card-back { background: linear-gradient(135deg, #ffffff 0%, var(--cute-blue-light) 100%); transform: rotateY(180deg); border: 2px solid var(--cute-blue-macaron); }
.memory-card.matched .card-inner { animation: pulse-match 0.5s ease; }
.memory-card.matched .card-back { background: linear-gradient(135deg, var(--cute-green-light) 0%, #c8e6c9 100%); border-color: var(--cute-green-primary); opacity: 0.8; }
.error-shake .card-inner { animation: shake 0.4s both; }

@keyframes pop { 0% { transform: scale(0.8); } 50% { transform: scale(1.1); } 100% { transform: scale(1); } }
@keyframes pulse-match { 0% { transform: rotateY(180deg) scale(1); } 50% { transform: rotateY(180deg) scale(1.1); } 100% { transform: rotateY(180deg) scale(1); } }
@keyframes shake { 10%, 90% { transform: rotateY(180deg) translate3d(-1px, 0, 0); } 20%, 80% { transform: rotateY(180deg) translate3d(2px, 0, 0); } 30%, 50%, 70% { transform: rotateY(180deg) translate3d(-4px, 0, 0); } 40%, 60% { transform: rotateY(180deg) translate3d(4px, 0, 0); } }

.win-overlay { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: rgba(255, 255, 255, 0.9); z-index: 100; display: flex; flex-direction: column; align-items: center; justify-content: center; border-radius: var(--radius-lg); }
.win-overlay .confetti { font-size: 50px; margin-bottom: 10px; }
.win-overlay h3 { font-size: 28px; color: var(--cute-green-dark); margin: 0 0 15px; }
.win-overlay .stats p { font-size: 16px; margin: 5px 0; color: #555; text-align: center; }
.win-overlay .stats strong { font-size: 20px; color: #333; }
.new-record { color: var(--cute-pink-dark); font-weight: bold; animation: pop 1s infinite; margin-top: 10px;}
.overlay-actions { margin-top: 25px; display: flex; gap: 15px; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; } .fade-enter-from, .fade-leave-to { opacity: 0; }

@media (max-width: 480px) {
  .memory-grid { gap: 8px; } .card-front, .card-back { font-size: 28px; } .title-area h2 { font-size: 24px; }
  .score-box { padding: 5px 8px; min-width: 45px; } .score-box .value { font-size: 16px; }
  .overlay-actions { flex-direction: column; width: 80%; }
}
</style>

<style scoped>
:root[data-theme="dark"] .win-overlay { background: rgba(20, 20, 30, 0.92); }
:root[data-theme="dark"] .win-overlay .stats p { color: var(--cute-text-sub); }
:root[data-theme="dark"] .win-overlay .stats strong { color: var(--cute-text-main); }
</style>