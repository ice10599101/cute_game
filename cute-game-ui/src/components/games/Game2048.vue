<template>
  <div class="game-2048">
    <audio ref="mergeSound" src="/sounds/merge.mp3" preload="auto"></audio>
    <audio ref="gameOverSound" src="/sounds/game-over.mp3" preload="auto"></audio>

    <div class="rules-card">
      <div class="rules-header" @click="showRules = !showRules">
        <h3>📖 游戏规则与玩法说明</h3>
        <span>{{ showRules ? '收起 ▲' : '展开 ▼' }}</span>
      </div>
      <transition name="fade">
        <div v-if="showRules" class="rules-content">
          <ul>
            <li><strong>基础玩法：</strong>使用键盘 <b>↑ ↓ ← →</b> 或在屏幕上<b>滑动</b>来移动方块。</li>
            <li><strong>合并得分：</strong>每次滑动，相同的数字相撞时会合并成它们的总和（如 2+2=4）。</li>
            <li><strong>连击加成 (Combo)：</strong>连续滑动且发生合并时，连击数会上升！合并得分将乘以你的连击数，助你快速冲榜！</li>
            <li><strong>排行榜挑战：</strong>游戏结束或点击“保存分数”时，你的成绩将上传至排行榜。</li>
          </ul>
        </div>
      </transition>
    </div>

    <div class="game-header">
      <div class="title-area">
        <h2>2048 🚀</h2>
        <div class="combo-badge" v-if="combo > 1">Combo x{{ combo }}!</div>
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
      </div>
    </div>

    <div class="actions-bar">
      <button class="cute-button secondary" @click="undo" :disabled="!previousState">↩ 撤销一步</button>
      <button class="cute-button primary" @click="initGame">↻ 重新开始</button>
      <button class="cute-button success" @click="saveScoreAndQuit">💾 保存并退出</button>
    </div>

    <div class="game-board" @touchstart="handleTouchStart" @touchend="handleTouchEnd">
      <div class="grid-background">
        <div v-for="i in 16" :key="i" class="grid-cell"></div>
      </div>
      <div class="tile-container">
        <div
          v-for="tile in tiles"
          :key="tile.id"
          class="tile"
          :class="[`tile-${tile.value > 8192 ? 'super' : tile.value}`, { 'tile-spawned': tile.spawned, 'tile-merged': tile.merged }]"
          :style="getTileStyle(tile)"
        >
          {{ tile.value }}
        </div>
      </div>

      <transition name="fade">
        <div v-if="isGameOver" class="game-over-overlay">
          <h3>游戏结束!</h3>
          <p>最终得分: <strong>{{ score }}</strong></p>
          <p v-if="score >= bestScore && score > 0" class="new-record">🎉 新纪录！ 🎉</p>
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
import { ref, onMounted, onUnmounted } from 'vue';

const emit = defineEmits(['save-score']);

const gridSize = 4;
let tileIdCounter = 0;

const showRules = ref(false); 
const tiles = ref([]);
const score = ref(0);
const bestScore = ref(0);
const combo = ref(1); 
const isGameOver = ref(false);
const previousState = ref(null); 

const touchStartX = ref(0);
const touchStartY = ref(0);

const mergeSound = ref(null);
const gameOverSound = ref(null);

const playMergeSound = () => mergeSound.value?.play().catch(()=>{});
const playGameOverSound = () => gameOverSound.value?.play().catch(()=>{});

const initGrid = () => tiles.value = [];

const getTileStyle = (tile) => ({
  left: `calc(${tile.col} * (var(--cell-size) + var(--grid-gap)))`,
  top: `calc(${tile.row} * (var(--cell-size) + var(--grid-gap)))`
});

const getRandomEmptyCell = () => {
  const emptyCells = [];
  const tilePositions = new Set(tiles.value.map(t => `${t.row},${t.col}`));
  for (let i = 0; i < gridSize; i++) {
    for (let j = 0; j < gridSize; j++) {
      if (!tilePositions.has(`${i},${j}`)) emptyCells.push({ row: i, col: j });
    }
  }
  if (emptyCells.length === 0) return null;
  return emptyCells[Math.floor(Math.random() * emptyCells.length)];
};

const addRandomTile = () => {
  const cell = getRandomEmptyCell();
  if (cell) {
    tiles.value.push({
      id: tileIdCounter++,
      value: Math.random() < 0.9 ? 2 : 4,
      row: cell.row,
      col: cell.col,
      spawned: true,
      merged: false,
    });
  }
};

const saveState = () => {
  previousState.value = {
    tiles: JSON.parse(JSON.stringify(tiles.value)),
    score: score.value,
    combo: combo.value
  };
};

const undo = () => {
  if (previousState.value) {
    tiles.value = previousState.value.tiles;
    score.value = previousState.value.score;
    combo.value = previousState.value.combo;
    previousState.value = null; 
  }
};

const move = (direction) => {
  let moved = false;
  let hasMergedThisTurn = false;
  saveState();

  tiles.value.forEach(t => { t.spawned = false; t.merged = false; });

  const mergedTiles = new Set();
  const moveVector = { up: { x: 0, y: -1 }, down: { x: 0, y: 1 }, left: { x: -1, y: 0 }, right: { x: 1, y: 0 } };
  const vector = moveVector[direction];
  const traversals = buildTraversals(vector);

  traversals.x.forEach(x => {
    traversals.y.forEach(y => {
      const cell = { row: y, col: x };
      const tile = findTile(cell);

      if (tile) {
        const { farthest, next } = findFarthestPosition(cell, vector);
        const nextTile = findTile(next);

        if (nextTile && nextTile.value === tile.value && !mergedTiles.has(nextTile.id)) {
          const merged = {
            id: tileIdCounter++, value: tile.value * 2,
            row: next.row, col: next.col, spawned: false, merged: true,
          };
          
          tiles.value = tiles.value.filter(t => t.id !== tile.id && t.id !== nextTile.id);
          tiles.value.push(merged);
          score.value += (merged.value * combo.value);
          mergedTiles.add(merged.id);
          hasMergedThisTurn = true; moved = true;
        } else {
          if (tile.row !== farthest.row || tile.col !== farthest.col) {
            tile.row = farthest.row; tile.col = farthest.col; moved = true;
          }
        }
      }
    });
  });

  if (moved) {
    if (hasMergedThisTurn) { combo.value += 1; playMergeSound(); } else { combo.value = 1; }
    addRandomTile();
    if (checkGameOver()) {
      isGameOver.value = true; playGameOverSound(); updateBestScore();
      emit('save-score', { score: score.value, type: 'game-over' });
    }
  } else {
    previousState.value = null; 
  }
  return moved;
};

const findTile = (cell) => tiles.value.find(t => t.row === cell.row && t.col === cell.col);

const buildTraversals = (vector) => {
  const traversals = { x: [], y: [] };
  for (let pos = 0; pos < gridSize; pos++) { traversals.x.push(pos); traversals.y.push(pos); }
  if (vector.x === 1) traversals.x = traversals.x.reverse();
  if (vector.y === 1) traversals.y = traversals.y.reverse();
  return traversals;
};

const findFarthestPosition = (cell, vector) => {
  let previous;
  do {
    previous = cell;
    cell = { row: previous.row + vector.y, col: previous.col + vector.x };
  } while (isInBounds(cell) && !findTile(cell));
  return { farthest: previous, next: cell };
};

const isInBounds = (cell) => cell.row >= 0 && cell.row < gridSize && cell.col >= 0 && cell.col < gridSize;

const checkGameOver = () => {
  if (tiles.value.length < gridSize * gridSize) return false;
  for(const tile of tiles.value) {
    for (const dir of ['up', 'down', 'left', 'right']) {
      const vector = { up: { r: -1, c: 0}, down: { r: 1, c: 0}, left: { r: 0, c: -1}, right: { r: 0, c: 1}}[dir];
      const neighborCell = { row: tile.row + vector.r, col: tile.col + vector.c };
      if(isInBounds(neighborCell)) {
        const neighbor = findTile(neighborCell);
        if (neighbor && neighbor.value === tile.value) return false;
      }
    }
  }
  return true;
};

const updateBestScore = () => {
  if (score.value > bestScore.value) {
    bestScore.value = score.value;
    localStorage.setItem('game2048-best-score', bestScore.value);
  }
};

const saveScoreAndQuit = () => {
  updateBestScore();
  emit('save-score', { score: score.value, type: 'quit' });
};

const handleKeyDown = (e) => {
  if (isGameOver.value) return;
  const keyMap = { ArrowLeft: 'left', ArrowRight: 'right', ArrowUp: 'up', ArrowDown: 'down' };
  if (keyMap[e.key]) { e.preventDefault(); move(keyMap[e.key]); }
};

const handleTouchStart = (e) => { touchStartX.value = e.touches[0].clientX; touchStartY.value = e.touches[0].clientY; };

const handleTouchEnd = (e) => {
  if (isGameOver.value) return;
  const dx = e.changedTouches[0].clientX - touchStartX.value;
  const dy = e.changedTouches[0].clientY - touchStartY.value;
  if (Math.abs(dx) > 30 || Math.abs(dy) > 30) {
    if (Math.abs(dx) > Math.abs(dy)) move(dx > 0 ? 'right' : 'left');
    else move(dy > 0 ? 'down' : 'up');
  }
};

const initGame = () => {
  isGameOver.value = false; score.value = 0; combo.value = 1; tileIdCounter = 0; previousState.value = null;
  initGrid(); addRandomTile(); addRandomTile();
};

onMounted(() => {
  const savedBestScore = localStorage.getItem('game2048-best-score');
  if (savedBestScore) bestScore.value = parseInt(savedBestScore);
  initGame(); window.addEventListener('keydown', handleKeyDown, { passive: false });
});

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeyDown); updateBestScore();
});
</script>

<style scoped>
.game-2048 {
  --radius-md: 8px; --radius-lg: 12px; --cute-gray-medium: #bbada0; --cute-gray-light: #cdc1b4;
  --cute-gray-dark: #776e65; --cute-blue-light: #e0f7fa; --cute-pink-light: #fce4ec; --cute-pink-dark: #c2185b;
  max-width: 500px; margin: 0 auto; padding: 20px 10px; font-family: 'Clear Sans', sans-serif; color: var(--cute-gray-dark);
}
.rules-card { background: var(--cute-blue-light); border-radius: var(--radius-md); margin-bottom: 20px; overflow: hidden; }
.rules-header { padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; cursor: pointer; background: rgba(0,0,0,0.05); }
.rules-header h3 { margin: 0; font-size: 16px; }
.rules-content { padding: 10px 20px; font-size: 14px; line-height: 1.6; }
.rules-content ul { margin: 0; padding-left: 20px; }
.game-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.title-area h2 { margin: 0; font-size: 32px; color: #776e65; }
.combo-badge { background: #ff9800; color: white; padding: 2px 8px; border-radius: 12px; font-size: 12px; font-weight: bold; animation: merge-pulse 0.3s ease; display: inline-block; margin-top: 5px; }
.scores-container { display: flex; gap: 10px; }
.score-box { background: var(--cute-gray-medium); color: white; padding: 5px 15px; border-radius: var(--radius-md); display: flex; flex-direction: column; align-items: center; min-width: 60px; }
.score-box .label { font-size: 12px; color: #eee4da; text-transform: uppercase; }
.score-box .value { font-size: 20px; font-weight: bold; }
.actions-bar { display: flex; justify-content: space-between; gap: 10px; margin-bottom: 20px; }
.cute-button { border: none; border-radius: var(--radius-md); padding: 10px 15px; font-weight: bold; cursor: pointer; transition: opacity 0.2s, transform 0.1s; flex: 1; color: white; font-size: 14px; }
.cute-button:active { transform: scale(0.95); }
.cute-button:disabled { opacity: 0.5; cursor: not-allowed; }
.primary { background: #8f7a66; } .secondary { background: #a39587; } .success { background: #4caf50; }

.game-board {
  --grid-gap: 12px; --cell-size: calc((100% - 3 * var(--grid-gap)) / 4);
  position: relative; background: var(--cute-gray-medium); border-radius: var(--radius-lg); padding: var(--grid-gap); aspect-ratio: 1; touch-action: none; 
}
.grid-background { display: grid; grid-template-columns: repeat(4, 1fr); gap: var(--grid-gap); width: 100%; height: 100%; }
.grid-cell { background: var(--cute-gray-light); border-radius: var(--radius-md); }
.tile-container { position: absolute; top: var(--grid-gap); left: var(--grid-gap); right: var(--grid-gap); bottom: var(--grid-gap); z-index: 2;}
.tile {
  position: absolute; width: var(--cell-size); height: var(--cell-size); display: flex; align-items: center; justify-content: center;
  border-radius: var(--radius-md); font-weight: bold; font-size: 28px; transition: top 0.15s ease-in-out, left 0.15s ease-in-out;
}
.tile-spawned { animation: spawn-in 0.2s ease forwards; }
.tile-merged { animation: merge-pulse 0.2s ease forwards; z-index: 10; }
@keyframes spawn-in { 0% { transform: scale(0); opacity: 0; } 100% { transform: scale(1); opacity: 1; } }
@keyframes merge-pulse { 0% { transform: scale(1); } 50% { transform: scale(1.15); } 100% { transform: scale(1); } }

.tile-2 { background: #eee4da; color: #776e65; } .tile-4 { background: #ede0c8; color: #776e65; }
.tile-8 { background: #f2b179; color: #f9f6f2; } .tile-16 { background: #f59563; color: #f9f6f2; }
.tile-32 { background: #f67c5f; color: #f9f6f2; } .tile-64 { background: #f65e3b; color: #f9f6f2; }
.tile-128 { background: #edcf72; color: #f9f6f2; font-size: 24px; box-shadow: 0 0 30px 10px rgba(243, 215, 116, 0.23), inset 0 0 0 1px rgba(255, 255, 255, 0.14); }
.tile-256 { background: #edcc61; color: #f9f6f2; font-size: 24px; box-shadow: 0 0 30px 10px rgba(243, 215, 116, 0.31), inset 0 0 0 1px rgba(255, 255, 255, 0.19); }
.tile-512 { background: #edc850; color: #f9f6f2; font-size: 24px; box-shadow: 0 0 30px 10px rgba(243, 215, 116, 0.39), inset 0 0 0 1px rgba(255, 255, 255, 0.24); }
.tile-1024 { background: #edc53f; color: #f9f6f2; font-size: 20px; box-shadow: 0 0 30px 10px rgba(243, 215, 116, 0.47), inset 0 0 0 1px rgba(255, 255, 255, 0.29); }
.tile-2048 { background: #edc22e; color: #f9f6f2; font-size: 20px; box-shadow: 0 0 30px 10px rgba(243, 215, 116, 0.55), inset 0 0 0 1px rgba(255, 255, 255, 0.33); }
.tile-super { background: #3c3a32; color: #f9f6f2; font-size: 16px; } 

.game-over-overlay { position: absolute; top: 0; left: 0; width: 100%; height: 100%; background: rgba(238, 228, 218, 0.85); z-index: 100; display: flex; flex-direction: column; align-items: center; justify-content: center; border-radius: var(--radius-lg); }
.game-over-overlay h3 { font-size: 40px; color: #776e65; margin: 0 0 10px; }
.game-over-overlay p { font-size: 20px; margin: 5px 0; }
.new-record { color: #f65e3b; font-weight: bold; animation: merge-pulse 1s infinite; }
.overlay-actions { margin-top: 20px; display: flex; gap: 15px; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; } .fade-enter-from, .fade-leave-to { opacity: 0; }
@media (max-width: 480px) {
  .tile { font-size: 22px; } .tile-128, .tile-256, .tile-512 { font-size: 18px; } .tile-1024, .tile-2048 { font-size: 14px; }
  .title-area h2 { font-size: 24px; } .actions-bar { flex-direction: column; }
}
</style>