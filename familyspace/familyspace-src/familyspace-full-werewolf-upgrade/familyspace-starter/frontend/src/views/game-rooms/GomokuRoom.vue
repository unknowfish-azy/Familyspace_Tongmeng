<template>
  <div class="gomoku-page">
    <section class="gomoku-hero">
      <h1>五子棋对局</h1>
      <p>点击棋盘预览落子位置，再次点击确认落子。悔棋需对方同意。棋子数字为落子顺序。</p>
    </section>

    <section class="game-layout">
      <div class="card board-card">
        <div class="room-title-row">
          <div class="room-meta">
            <h2>{{ state?.room?.roomName || detail.room.roomName }}</h2>
            <p class="meta-line">
              房间号：<strong>{{ state?.room?.roomCode || detail.room.roomCode }}</strong>
              <el-tag :type="statusType(state?.room?.status || detail.room.status)">{{ statusName(state?.room?.status || detail.room.status) }}</el-tag>
              <span>当前：{{ currentActorText }}</span>
            </p>
            <div class="gomoku-tags">
              <el-tag type="success">{{ hasBot ? '人机对局' : '真人对局' }}</el-tag>
              <el-tag :type="myTurn ? 'success' : 'info'">{{ myTurn ? '轮到你了' : '等待对手落子' }}</el-tag>
              <el-tag type="warning" v-if="hasBot">Bot 难度：{{ botLevelName }}</el-tag>
              <el-tag type="info">落子 {{ moveCount }} 手</el-tag>
            </div>
          </div>
          <div class="action-row">
            <el-button @click="loadState">刷新</el-button>
            <el-button type="primary" plain @click="getHint">下棋提示</el-button>
            <el-button
              type="warning" plain
              @click="requestUndo"
              :disabled="!canRequestUndo"
            >请求悔棋</el-button>
            <el-button type="warning" @click="resetGame">重新开始</el-button>
            <el-button type="danger" plain @click="endGame">结束对局</el-button>
            <el-button @click="router.push('/games')">返回大厅</el-button>
          </div>
        </div>

        <el-alert class="mt" :type="alertType" show-icon :closable="false" :title="displayMessage" />
        <el-alert v-if="previewCell" class="mt" type="warning" show-icon :closable="true" :title="`已选择第${previewCell.row + 1}行第${previewCell.col + 1}列，再次点击该位置确认落子`" @close="previewCell = null" />
        <div v-if="botThinking" class="bot-thinking">🤖 Bot 正在思考中...</div>

        <div class="board-wrap">
          <div class="gomoku-board" v-loading="loading">
            <div class="gomoku-lines"></div>
            <div class="gomoku-points">
              <button
                v-for="cell in flatBoard"
                :key="cell.key"
                class="gomoku-cell"
                :class="cellClasses(cell)"
                :style="pointStyle(cell)"
                :disabled="!canMove(cell)"
                @click="onCellClick(cell.row, cell.col)"
                :title="cellTitle(cell)"
              >
                <!-- 棋子（含落子序号） -->
                <span v-if="cell.value" class="stone">
                  <span class="move-num">{{ moveNumberAt(cell.row, cell.col) }}</span>
                </span>
                <!-- 预览标记 -->
                <span v-else-if="isPreviewCell(cell.row, cell.col)" class="preview-dot"></span>
              </button>
            </div>
          </div>
        </div>
      </div>

      <aside class="card info-card">
        <h3>玩家席位</h3>
        <div class="player" v-for="p in state?.players || detail.players || []" :key="p.id">
          <strong>{{ p.nickname }}</strong>
          <span>{{ p.bot ? '🤖 机器人' : '👤 真人玩家' }} / 座位 {{ p.seatNo }} / {{ p.seatNo === 1 ? '⚫ 黑棋先手' : '⚪ 白棋后手' }}</span>
        </div>

        <!-- 人机设置面板 -->
        <h3>🤖 人机设置</h3>
        <div class="bot-setup-panel">
          <div class="bot-setup-row">
            <span>难度</span>
            <el-select v-model="botDifficulty" size="small" :disabled="!canManageBot" style="width:110px">
              <el-option label="简单" value="SIMPLE" />
              <el-option label="中等" value="MEDIUM" />
              <el-option label="困难" value="HARD" />
              <el-option label="大师" value="MASTER" />
            </el-select>
            <el-button size="small" :disabled="!canManageBot || botDifficulty === currentBotLevel" @click="saveBotDifficulty">保存</el-button>
          </div>
          <div class="bot-setup-row">
            <el-button
              type="success" size="small"
              :disabled="!canAddBot"
              @click="addBot"
            >补 Bot</el-button>
            <el-button
              type="danger" size="small" plain
              :disabled="!canRemoveBot"
              @click="removeBot"
            >删 Bot</el-button>
          </div>
          <p class="bot-status-text">
            <template v-if="hasBot">🤖 {{ botPlayerName }} · {{ botLevelDisplay }}</template>
            <template v-else>尚无机器人，点击"补 Bot"添加</template>
          </p>
        </div>

        <h3>操作提示</h3>
        <ul class="tips">
          <li><b>落子确认</b>：点击目标位置预览，再次点击同一位置确认落子。</li>
          <li><b>真人对局</b>：座位 1 执黑先手，系统每 3 秒自动刷新同步。</li>
          <li><b>人机对局</b>：Bot 自动应招，无需等待。</li>
          <li><b>悔棋规则</b>：发送申请给对手，<b>对方同意</b>后才回退一步。</li>
          <li>右下角 💬 按钮可发送快捷消息和表情。</li>
        </ul>

        <h3>落子记录</h3>
        <div class="move-list">
          <div v-for="(m, i) in state?.moves || []" :key="i" class="move-item">
            <b class="move-seq">{{ i + 1 }}</b>
            <span class="stone-dot" :class="m.color === 'BLACK' ? 'black-dot' : 'white-dot'"></span>
            <em>{{ m.nickname }}</em>
            <span>{{ m.color === 'BLACK' ? '黑' : '白' }} · {{ m.row + 1 }}-{{ m.col + 1 }}</span>
          </div>
          <p v-if="!(state?.moves || []).length" class="empty-note">暂无落子</p>
        </div>

        <h3>上一局回放</h3>
        <div class="last-replay" v-if="lastReplay">
          <strong>{{ lastReplay.summary }}</strong>
          <small>{{ lastReplay.updatedAt }}</small>
          <el-button size="small" @click="copyLastReplay">复制上一局 JSON</el-button>
        </div>
        <p v-else class="empty-note">暂无上一局回放</p>
      </aside>
    </section>

    <!-- 聊天面板 -->
    <GameChatPanel :room-id="props.roomId" />
    <!-- 悔棋弹窗 -->
    <UndoRequestDialog ref="undoDialog" :room-id="props.roomId" game-code="GOMOKU" @undo-accepted="onUndoAccepted" />
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { gameApi } from '../../api/modules'
import { useAuthStore } from '../../stores/auth'
import GameChatPanel from '../../components/GameChatPanel.vue'
import UndoRequestDialog from '../../components/UndoRequestDialog.vue'

const props = defineProps({ roomId: [String, Number], detail: Object })
const emit = defineEmits(['reload-detail'])
const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const state = ref(null)
const moving = ref(false)
const botThinking = ref(false)
const previewCell = ref(null)     // 落子确认：首次点击预览位置
const undoDialog = ref(null)
const botDifficulty = ref('SIMPLE') // Bot 难度选择
let autoRefreshTimer = null

// ── 计算属性 ──────────────────────
const players = computed(() => state.value?.players || props.detail?.players || [])
const botPlayer = computed(() => players.value.find(p => p.bot))
const hasBot = computed(() => !!botPlayer.value)
const botPlayerName = computed(() => botPlayer.value?.nickname || 'Bot')
const currentBotLevel = computed(() => state.value?.room?.botLevel || props.detail?.room?.botLevel || 'SIMPLE')
const botLevelDisplay = computed(() => ({ SIMPLE: '🟢 简单', MEDIUM: '🟡 中等', HARD: '🟠 困难', MASTER: '🔴 大师' }[currentBotLevel.value] || '简单'))
const botLevelName = computed(() => ({ SIMPLE: '简单', MEDIUM: '中等', HARD: '困难', MASTER: '大师' }[currentBotLevel.value] || '简单'))
const isRoomWaiting = computed(() => (state.value?.room?.status || props.detail?.room?.status) === 'WAITING')
const isRoomFinished = computed(() => (state.value?.room?.status || props.detail?.room?.status) === 'FINISHED')
const roomMaxPlayers = computed(() => state.value?.room?.maxPlayers || props.detail?.room?.maxPlayers || 2)
const canManageBot = computed(() => isRoomWaiting.value && !isRoomFinished.value)
const canAddBot = computed(() => canManageBot.value && !hasBot.value && players.value.length < roomMaxPlayers.value)
const canRemoveBot = computed(() => canManageBot.value && hasBot.value)
const moveCount = computed(() => (state.value?.moves || []).length)
const canRequestUndo = computed(() => state.value?.room?.status === 'PLAYING' && !state.value?.winner && moveCount.value > 0)

function actorByTurn(turn) { const index = turn === 'WHITE' ? 1 : 0; return players.value[index] }
const currentActor = computed(() => actorByTurn(state.value?.currentTurn))
const myTurn = computed(() => currentActor.value && !currentActor.value.bot && Number(currentActor.value.userId) === Number(auth.user?.id))
const currentActorText = computed(() => {
  const actor = currentActor.value
  if (state.value?.room?.status === 'FINISHED') return '已结束'
  if (!actor) return '等待对手'
  return `${actor.nickname}${actor.bot ? '（Bot）' : ''} · ${state.value?.currentTurn === 'BLACK' ? '⚫黑棋' : '⚪白棋'}`
})
const displayMessage = computed(() => botThinking.value ? 'Bot 正在思考中...' : (state.value?.message || '加载中'))

const flatBoard = computed(() => {
  const result = []; const board = state.value?.board || []
  for (let row = 0; row < board.length; row++)
    for (let col = 0; col < board[row].length; col++)
      result.push({ row, col, value: board[row][col], key: `${row}-${col}` })
  return result
})

const alertType = computed(() => {
  if (!state.value?.winner && state.value?.room?.status !== 'FINISHED') return myTurn.value ? 'success' : 'info'
  if (state.value?.winner === 'DRAW') return 'info'
  return 'warning'
})

// ── 棋子序号映射 ──────────────────
// 根据 moves 数组构建 row,col -> 序号 的映射
const moveNumberMap = computed(() => {
  const map = {}
  const moves = state.value?.moves || []
  moves.forEach((m, i) => { map[`${m.row}-${m.col}`] = i + 1 })
  return map
})

function moveNumberAt(row, col) {
  return moveNumberMap.value[`${row}-${col}`] || ''
}

// ── 预览确认逻辑 ──────────────────
function isPreviewCell(row, col) {
  return previewCell.value?.row === row && previewCell.value?.col === col
}

function onCellClick(row, col) {
  if (!canMove({ row, col, value: (state.value?.board || [])[row]?.[col] })) return
  // 如果已经预览了这个位置，再次点击 = 确认落子
  if (previewCell.value?.row === row && previewCell.value?.col === col) {
    confirmMove(row, col)
  } else {
    // 第一次点击 = 预览
    previewCell.value = { row, col }
  }
}

async function confirmMove(row, col) {
  previewCell.value = null
  try {
    moving.value = true
    const nextState = (await gameApi.gomokuMove(props.roomId, { row, col })).data
    const thinkingState = cloneStateWithoutLastBotMove(nextState)
    if (thinkingState && !nextState.winner) {
      state.value = thinkingState
      botThinking.value = true
      await new Promise(resolve => setTimeout(resolve, botDelay()))
      botThinking.value = false
    }
    state.value = nextState
    if (state.value?.winner) ElMessage.success(state.value.message || '对局结束')
  } catch (e) {
    botThinking.value = false
    ElMessage.error(msg(e, '落子失败'))
  } finally {
    moving.value = false
  }
}

// ── 棋子 CSS class ────────────────
function cellClasses(cell) {
  return {
    black: cell.value === 'BLACK',
    white: cell.value === 'WHITE',
    win: isWinningCell(cell.row, cell.col),
    last: isLastMoveCell(cell.row, cell.col),
    preview: cell.value && isPreviewCell(cell.row, cell.col)
  }
}

function cellTitle(cell) {
  const num = moveNumberAt(cell.row, cell.col)
  if (num) return `第${num}手 · ${cell.value === 'BLACK' ? '黑棋' : '白棋'} · ${cell.row + 1}-${cell.col + 1}`
  if (isPreviewCell(cell.row, cell.col)) return '再次点击确认落子'
  return `${cell.row + 1}-${cell.col + 1}`
}

// ── 原有逻辑（保持不变）───────────
function msg(e, fallback = '操作失败') { const d = e?.response?.data; return (typeof d === 'string' ? d : d?.message) || e?.message || fallback }

async function loadState() {
  try { loading.value = true; state.value = (await gameApi.gomokuState(props.roomId)).data; botDifficulty.value = currentBotLevel.value } catch (e) {
    ElMessage.error(msg(e, '加载对局失败'))
  } finally { loading.value = false }
}

function botDelay() { return 500 + Math.floor(Math.random() * 400) }

function cloneStateWithoutLastBotMove(nextState) {
  const last = nextState?.moves?.[nextState.moves.length - 1]
  if (!last?.bot) return null
  const temp = JSON.parse(JSON.stringify(nextState))
  temp.moves.pop()
  if (temp.board?.[last.row]) temp.board[last.row][last.col] = ''
  temp.currentTurn = last.color
  temp.message = 'Bot 正在思考中...'
  temp.winner = null; temp.winningCells = []
  return temp
}

function startAutoRefresh() {
  stopAutoRefresh()
  autoRefreshTimer = setInterval(async () => {
    if (moving.value || botThinking.value || loading.value) return
    if (state.value?.room?.status !== 'PLAYING' || state.value?.winner) return
    if (hasBot.value && myTurn.value) return
    try {
      const newState = (await gameApi.gomokuState(props.roomId)).data
      if (JSON.stringify(newState?.board) !== JSON.stringify(state.value?.board)) state.value = newState
    } catch { /* ignore */ }
  }, 3000)
}
function stopAutoRefresh() { if (autoRefreshTimer) { clearInterval(autoRefreshTimer); autoRefreshTimer = null } }

function canMove(cell) {
  return !moving.value && myTurn.value && state.value?.room?.status === 'PLAYING' && !state.value?.winner && !cell.value
}

function pointStyle(cell) { return { left: `${(cell.col / 14) * 100}%`, top: `${(cell.row / 14) * 100}%` } }

// 悔棋：发申请给对手
function requestUndo() {
  if (!undoDialog.value) return
  const opponent = players.value.find(p => !p.bot && Number(p.userId) !== Number(auth.user?.id))
  if (!opponent) { ElMessage.warning('没有可请求悔棋的对手（人机对局请直接重新开始）'); return }
  undoDialog.value.openRequest(opponent.userId)
}
function onUndoAccepted() { loadState(); ElMessage.success('对方同意悔棋，棋盘已回退') }

// ── 人机 Bot 管理 ──────────────────
async function addBot() {
  try {
    await gameApi.addBots(props.roomId, { botCount: 1 })
    await loadState()
    emit('reload-detail')
    ElMessage.success(`已添加 Bot（${botLevelDisplay.value}）`)
  } catch (e) { ElMessage.error(msg(e, '添加 Bot 失败')) }
}

async function removeBot() {
  try {
    await ElMessageBox.confirm('确定删除 Bot 吗？', '删除 Bot', { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' })
    await gameApi.removeBots(props.roomId, { botCount: 1 })
    await loadState()
    emit('reload-detail')
    ElMessage.success('Bot 已删除')
  } catch (e) { if (e === 'cancel' || e === 'close') return; ElMessage.error(msg(e, '删除 Bot 失败')) }
}

async function saveBotDifficulty() {
  try {
    await gameApi.updateBotLevel(props.roomId, { botLevel: botDifficulty.value })
    await loadState()
    emit('reload-detail')
    ElMessage.success(`Bot 难度已更新为 ${botLevelDisplay.value}`)
  } catch (e) { ElMessage.error(msg(e, '更新难度失败')) }
}

async function getHint() {
  try {
    const hint = (await gameApi.gomokuHint(props.roomId)).data
    previewCell.value = hint.row !== null && hint.row !== undefined ? { row: hint.row, col: hint.col } : null
    ElMessage.success(hint.message || '根据提示位置预览')
  } catch (e) { ElMessage.error(msg(e, '获取提示失败')) }
}

async function endGame() {
  try {
    await ElMessageBox.confirm('确定结束当前对局吗？', '结束对局', { confirmButtonText: '结束对局', cancelButtonText: '取消', type: 'warning' })
    state.value = (await gameApi.gomokuEnd(props.roomId)).data; ElMessage.success('对局已结束')
  } catch (e) { if (e === 'cancel' || e === 'close') return; ElMessage.error(msg(e, '结束对局失败')) }
}

async function resetGame() {
  try {
    await ElMessageBox.confirm('重新开始将清空当前棋盘。', '重新开始', { confirmButtonText: '重新开始', cancelButtonText: '取消', type: 'warning' })
    state.value = (await gameApi.gomokuReset(props.roomId)).data; previewCell.value = null; ElMessage.success('新的一局开始了')
  } catch (e) { if (e === 'cancel' || e === 'close') return; ElMessage.error(msg(e, '重新开始失败')) }
}

function isWinningCell(row, col) { return (state.value?.winningCells || []).some(c => c.row === row && c.col === col) }
function isLastMoveCell(row, col) { const m = state.value?.moves?.[state.value.moves.length - 1]; return m && m.row === row && m.col === col }

async function copyLastReplay() {
  const text = lastReplay.value?.replayJson || ''
  if (!text) return ElMessage.info('暂无上一局回放')
  try { await navigator.clipboard.writeText(text); ElMessage.success('上一局回放 JSON 已复制') }
  catch { ElMessageBox.alert(text, '上一局回放 JSON') }
}

function statusName(status) { return { WAITING: '等待中', PLAYING: '游戏中', FINISHED: '已结束' }[status] || status }
function statusType(status) { return { WAITING: 'info', PLAYING: 'success', FINISHED: 'warning' }[status] || 'info' }

onMounted(async () => { await loadState(); startAutoRefresh() })
onBeforeUnmount(() => { stopAutoRefresh() })
</script>

<style scoped>
/* 棋子数字序号 */
.stone {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}
.move-num {
  font-size: clamp(8px, 1.2vw, 13px);
  font-weight: 900;
  z-index: 2;
  pointer-events: none;
  line-height: 1;
  /* 黑棋白字，白棋黑字 */
}
.gomoku-cell.black .move-num { color: #f0f0e8; text-shadow: 0 1px 2px rgba(0,0,0,0.3); }
.gomoku-cell.white .move-num { color: #1a1a1a; text-shadow: 0 1px 1px rgba(255,255,255,0.3); }

/* 预览标记 */
.preview-dot {
  width: 60%;
  height: 60%;
  border-radius: 50%;
  background: rgba(240,192,64,0.55);
  border: 2px dashed rgba(200,130,30,0.7);
  animation: previewPulse 1.2s ease-in-out infinite;
}
@keyframes previewPulse {
  0%, 100% { transform: scale(0.85); opacity: 0.7; }
  50% { transform: scale(1.0); opacity: 1; }
}

/* 当前预览的已落棋子高亮 */
.gomoku-cell.preview .stone {
  box-shadow: 0 0 12px rgba(240,192,64,0.7);
}

/* 落子记录小圆点 */
.stone-dot {
  display: inline-block;
  width: 12px; height: 12px;
  border-radius: 50%;
  flex-shrink: 0;
}
.black-dot { background: radial-gradient(circle at 35% 30%, #555, #1a1a1a 60%, #0a0a0a); }
.white-dot { background: radial-gradient(circle at 35% 30%, #fff, #e8e8e0 60%, #c8c8c0); }
.move-seq { min-width: 22px; color: #8a6a4a; font-weight: 700; }

/* 人机设置面板 */
.bot-setup-panel {
  background: linear-gradient(135deg, rgba(240,200,80,0.08), rgba(240,180,60,0.04));
  border: 1px solid rgba(200,150,50,0.2);
  border-radius: 12px;
  padding: 12px;
  margin-bottom: 8px;
}
.bot-setup-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.bot-setup-row:last-child { margin-bottom: 0; }
.bot-status-text {
  margin: 6px 0 0;
  font-size: 0.8rem;
  color: #8a6a4a;
}

.mt { margin-top: 12px; }
.row { display: flex; gap: 8px; flex-wrap: wrap; }
.small-log { font-size: 12px; word-break: break-word; }
.post { padding: 9px 0; border-bottom: 1px dashed rgba(150,120,90,.25); }
.room-meta { min-width: 0; }
</style>
