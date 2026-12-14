<template>
  <div class="xiangqi-page">
    <section class="xiangqi-hero">
      <div>
        <h1>中国象棋对局</h1>
        <p>自由选红黑、胜者下局执红、走棋校验、被吃棋子、棋谱复盘、悔棋求和与 Bot 思考延时。</p>
      </div>
      <div class="hero-stars">☁️ ✨ 🌈 ⭐</div>
    </section>

    <section class="top-bar">
      <div class="top-left">
        <el-button @click="router.push('/games')">返回大厅</el-button>
        <div>
          <h2>{{ roomTitle }}</h2>
          <p>房间号：<b>{{ roomCode }}</b> · {{ sideText }} · 第 {{ gameNo }} 局</p>
        </div>
      </div>
      <div class="top-status" :class="{ danger: inCheck, ended: finished }">
        <strong>{{ statusTitle }}</strong>
        <span>{{ message }}</span>
      </div>
      <div class="top-actions">
        <el-button @click="openSideDialog" :disabled="started && !finished">选边</el-button>
        <el-button type="primary" plain @click="restartByRule">再来一局</el-button>
        <el-button type="danger" plain @click="finish('房主结束中国象棋对局')">结束</el-button>
      </div>
    </section>

    <section class="xiangqi-shell">
      <aside class="panel left-panel">
        <div class="player-card" :class="{ active: turn === 'BLACK' && !finished }">
          <div class="avatar black-avatar">黑</div>
          <div>
            <h3>{{ blackPlayer.name }}</h3>
            <p>{{ blackPlayer.meta }} · 黑方后手</p>
            <el-tag size="small" :type="turn === 'BLACK' && !finished ? 'success' : 'info'">{{ turn === 'BLACK' && !finished ? '走棋中' : '等待' }}</el-tag>
          </div>
        </div>

        <div class="captured-box black-box">
          <b>黑方阵亡棋子</b>
          <div class="captured-list">
            <span v-for="(p,i) in capturedBlack" :key="'b'+i" class="mini-piece black">{{ p.label }}</span>
            <em v-if="!capturedBlack.length">暂无</em>
          </div>
        </div>

        <div class="control-box">
          <h3>对局操作</h3>
          <div class="control-grid">
            <el-button @click="restartByRule">重新开局</el-button>
            <el-button @click="hasOpponent ? requestUndo() : undoMove()" :disabled="snapshots.length < 2 || finished">悔棋</el-button>
            <el-button @click="requestDraw" :disabled="finished">求和</el-button>
            <el-button type="warning" plain @click="resign" :disabled="finished">认输</el-button>
            <el-button @click="togglePause" :disabled="finished">{{ paused ? '继续' : '暂停' }}</el-button>
            <el-button @click="copyNotation">复制棋谱</el-button>
          </div>
          <p class="tip">悔棋会回到你上一手走棋前；人机房求和由系统模拟确认。</p>
        </div>

        <div class="captured-box red-box">
          <b>红方阵亡棋子</b>
          <div class="captured-list">
            <span v-for="(p,i) in capturedRed" :key="'r'+i" class="mini-piece red">{{ p.label }}</span>
            <em v-if="!capturedRed.length">暂无</em>
          </div>
        </div>

        <div class="player-card" :class="{ active: turn === 'RED' && !finished }">
          <div class="avatar red-avatar">红</div>
          <div>
            <h3>{{ redPlayer.name }}</h3>
            <p>{{ redPlayer.meta }} · 红方先手</p>
            <el-tag size="small" :type="turn === 'RED' && !finished ? 'success' : 'info'">{{ turn === 'RED' && !finished ? '走棋中' : '等待' }}</el-tag>
          </div>
        </div>
      </aside>

      <main class="panel board-panel">
        <div class="board-toolbar">
          <div>
            <h2>国风棋盘</h2>
            <p>点击己方棋子，高亮可落点；点击目标点完成走棋。</p>
          </div>
          <div class="clock-display">
            <span class="clock-side" :class="{ running: turn === 'RED' && !finished }">红方 {{ redTimer }}s</span>
            <span class="clock-divider">|</span>
            <span class="clock-side" :class="{ running: turn === 'BLACK' && !finished }">黑方 {{ blackTimer }}s</span>
          </div>
        </div>

        <el-alert class="state-alert" :type="alertType" :title="message" :closable="false" show-icon />

        <div class="chess-board-wrap">
          <div class="file-labels top-labels">
            <span v-for="n in 9" :key="'t'+n">{{ n }}</span>
          </div>
          <div class="chess-board" :class="{ check: inCheck, disabled: paused || thinking }">
            <div class="chess-grid"></div>
            <div class="chess-river">楚 河　　汉 界</div>
            <div class="chess-points">
              <button
                v-for="point in boardPoints"
                :key="point.key"
                class="chess-point"
                :class="pointClass(point)"
                :style="pointStyle(point)"
                @click="selectPoint(point.row, point.col)"
              >
                <span v-if="pieceAt(point.row, point.col)" class="chess-piece" :class="pieceClasses(point.row, point.col)">
                  {{ pieceAt(point.row, point.col).label }}
                </span>
              </button>
            </div>
          </div>
          <div class="file-labels bottom-labels">
            <span v-for="n in 9" :key="'b'+n">{{ n }}</span>
          </div>
        </div>

        <div class="action-hint">
          <b>{{ currentPlayerName }}</b>
          <span v-if="thinking">正在思考中……</span>
          <span v-else-if="paused">对局已暂停</span>
          <span v-else>{{ turn === humanColor ? '轮到你走棋' : '等待 Bot 落子' }}</span>
        </div>
      </main>

      <aside class="panel right-panel">
        <el-tabs v-model="rightTab" stretch>
          <el-tab-pane label="棋谱" name="notation">
            <div class="notation-list">
              <div class="notation-row header">
                <b class="move-no">回合</b><b>红方</b><b>黑方</b>
              </div>
              <div v-for="row in notationRows" :key="row.no" class="notation-row" @click="previewStep(row)">
                <span class="move-no">{{ row.no }}</span>
                <span class="red-move" :class="{ check: row.red?.check }">{{ row.red?.text || '—' }}</span>
                <span class="black-move" :class="{ check: row.black?.check }">{{ row.black?.text || '—' }}</span>
              </div>
              <el-empty v-if="!notationRows.length" description="暂无走棋记录" />
            </div>
          </el-tab-pane>
          <el-tab-pane label="规则" name="rules">
            <div class="rule-list">
              <h3>本局规则</h3>
              <p>红方先手；车、马、炮、将帅、士象兵卒走法均做基础校验。</p>
              <p>马蹩腿、象塞眼、炮架、将帅照面、走后自陷将军均会被拦截。</p>
              <p>胜方下一局自动执红；和棋则双方自动交换红黑。</p>
              <p>单步限时默认 60 秒，当前版本先提供显示，后续可接入后端超时判负。</p>
            </div>
          </el-tab-pane>
          <el-tab-pane label="统计" name="stats">
            <div class="stats-panel">
              <div class="stat-item"><span class="stat-value">{{ history.length }}</span><span class="stat-label">总步数</span></div>
              <div class="stat-item"><span class="stat-value">{{ capturedRed.length }}</span><span class="stat-label">红方损子</span></div>
              <div class="stat-item"><span class="stat-value">{{ capturedBlack.length }}</span><span class="stat-label">黑方损子</span></div>
              <div class="stat-item"><span class="stat-value">{{ materialScore.RED }}</span><span class="stat-label">红方子力</span></div>
              <div class="stat-item"><span class="stat-value">{{ materialScore.BLACK }}</span><span class="stat-label">黑方子力</span></div>
              <div class="stat-item"><span class="stat-value">{{ finished ? '结束' : '进行中' }}</span><span class="stat-label">对局状态</span></div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </section>

    <el-dialog v-model="sideDialog" title="选择开局阵营" width="420px" align-center>
      <p class="dialog-tip">首次开局可以自由选择红黑；两人冲突时正式版可接入协商/随机，本人机房当前可直接选择。</p>
      <div class="side-choose">
        <el-button type="danger" size="large" @click="chooseSide('RED')">我要红棋 · 先手</el-button>
        <el-button type="info" size="large" @click="chooseSide('BLACK')">我要黑棋 · 后手</el-button>
        <el-button size="large" @click="chooseSide(Math.random() > 0.5 ? 'RED' : 'BLACK')">随机分配</el-button>
      </div>
    </el-dialog>

    <el-dialog v-model="resultDialog" title="本局结算" width="480px" align-center>
      <div class="result-box" :class="winnerOwner">
        <h2>{{ resultTitle }}</h2>
        <p>{{ resultSummary }}</p>
        <p v-if="winnerOwner === 'HUMAN'">根据规则：你获胜，下一局自动执红先行。</p>
        <p v-else-if="winnerOwner === 'BOT'">根据规则：Bot 获胜，下一局 Bot 自动执红，你执黑后手。</p>
        <p v-else>本局和棋，下一局双方红黑互换。</p>
      </div>
      <template #footer>
        <el-button @click="router.push('/games')">返回大厅</el-button>
        <el-button type="primary" @click="restartByRule">按规则再来一局</el-button>
      </template>
    </el-dialog>

    <!-- 聊天面板 -->
    <GameChatPanel :room-id="props.roomId" />
    <!-- 悔棋弹窗 -->
    <UndoRequestDialog ref="undoDialog" :room-id="props.roomId" game-code="CHINESE_CHESS" @undo-accepted="onUndoAccepted" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { gameApi } from '../../api/modules'
import GameChatPanel from '../../components/GameChatPanel.vue'
import UndoRequestDialog from '../../components/UndoRequestDialog.vue'

const props = defineProps({ roomId: [String, Number], detail: Object })
const router = useRouter()

const board = ref([])
const turn = ref('RED')
const humanColor = ref('RED')
const selected = ref(null)
const history = ref([])
const capturedRed = ref([])
const capturedBlack = ref([])
const snapshots = ref([])
const winnerOwner = ref('')
const finished = ref(false)
const started = ref(false)
const paused = ref(false)
const thinking = ref(false)
const message = ref('请选择红黑阵营后开局。')
const sideDialog = ref(false)
const resultDialog = ref(false)
const rightTab = ref('notation')
const gameNo = ref(1)
const lastResult = ref(null)
const redTimer = ref(60)
const blackTimer = ref(60)
const undoDialog = ref(null)
let timer = null

const roomCode = computed(() => props.detail?.room?.roomCode || props.roomId)
const roomTitle = computed(() => `象棋房间 · ${roomCode.value}`)
const roomPlayers = computed(() => props.detail?.players || [])
const humanPlayer = computed(() => roomPlayers.value.find(p => !p.bot) || { nickname: '玩家1' })
const botPlayer = computed(() => roomPlayers.value.find(p => p.bot) || { nickname: 'Bot-SIMPLE-2' })
const hasOpponent = computed(() => roomPlayers.value.some(p => !p.bot && Number(p.userId) !== Number(humanPlayer.value?.userId)))
const redPlayer = computed(() => playerForColor('RED'))
const blackPlayer = computed(() => playerForColor('BLACK'))
const currentPlayerName = computed(() => playerForColor(turn.value).name)
const inCheck = computed(() => !finished.value && board.value.length && isInCheck(turn.value, board.value))
const alertType = computed(() => finished.value ? 'warning' : inCheck.value ? 'error' : thinking.value ? 'info' : 'success')
const sideText = computed(() => humanColor.value === 'RED' ? '你执红棋先手' : '你执黑棋后手')
const statusTitle = computed(() => {
  if (finished.value) return '对局已结束'
  if (paused.value) return '对局暂停'
  if (inCheck.value) return '将军！'
  return turn.value === 'RED' ? '红方回合' : '黑方回合'
})
const resultTitle = computed(() => winnerOwner.value === 'HUMAN' ? '你获胜！' : winnerOwner.value === 'BOT' ? 'Bot 获胜' : '本局和棋')
const resultSummary = computed(() => history.value.length ? `本局共 ${history.value.length} 步，红方损子 ${capturedRed.value.length} 枚，黑方损子 ${capturedBlack.value.length} 枚。` : '本局尚未产生走棋。')
const boardPoints = computed(() => {
  const list = []
  for (let row = 0; row < 10; row++) for (let col = 0; col < 9; col++) list.push({ row, col, key: `${row}-${col}` })
  return list
})
const legalTargetSet = computed(() => {
  const set = new Set()
  const s = selected.value
  if (!s) return set
  for (let tr = 0; tr < 10; tr++) for (let tc = 0; tc < 9; tc++) {
    if (legalMove(s.row, s.col, tr, tc, board.value)) set.add(`${tr}-${tc}`)
  }
  return set
})
const notationRows = computed(() => {
  const rows = []
  for (let i = 0; i < history.value.length; i += 2) {
    rows.push({ no: Math.floor(i / 2) + 1, red: history.value[i]?.color === 'RED' ? history.value[i] : null, black: history.value[i + 1]?.color === 'BLACK' ? history.value[i + 1] : null })
  }
  return rows
})
const materialScore = computed(() => {
  const score = { RED: 0, BLACK: 0 }
  for (const row of board.value) for (const p of row) if (p) score[p.color] += pieceValue(p.type)
  return score
})

function playerForColor(color) {
  const isHuman = color === humanColor.value
  const p = isHuman ? humanPlayer.value : botPlayer.value
  return {
    name: p.nickname || (isHuman ? '玩家1' : 'Bot-SIMPLE'),
    meta: isHuman ? '真人玩家' : '机器人'
  }
}
function makePiece(color, type, label) { return { color, type, label } }
function emptyBoard() { return Array.from({ length: 10 }, () => Array.from({ length: 9 }, () => null)) }
function cloneBoard(src = board.value) { return src.map(row => row.map(p => p ? { ...p } : null)) }
function initBoard() {
  const b = emptyBoard()
  b[0] = [makePiece('BLACK','ROOK','車'), makePiece('BLACK','HORSE','馬'), makePiece('BLACK','ELEPHANT','象'), makePiece('BLACK','ADVISOR','士'), makePiece('BLACK','GENERAL','將'), makePiece('BLACK','ADVISOR','士'), makePiece('BLACK','ELEPHANT','象'), makePiece('BLACK','HORSE','馬'), makePiece('BLACK','ROOK','車')]
  b[2][1] = makePiece('BLACK','CANNON','砲'); b[2][7] = makePiece('BLACK','CANNON','砲')
  ;[0,2,4,6,8].forEach(c => b[3][c] = makePiece('BLACK','SOLDIER','卒'))
  b[9] = [makePiece('RED','ROOK','車'), makePiece('RED','HORSE','馬'), makePiece('RED','ELEPHANT','相'), makePiece('RED','ADVISOR','仕'), makePiece('RED','GENERAL','帥'), makePiece('RED','ADVISOR','仕'), makePiece('RED','ELEPHANT','相'), makePiece('RED','HORSE','馬'), makePiece('RED','ROOK','車')]
  b[7][1] = makePiece('RED','CANNON','炮'); b[7][7] = makePiece('RED','CANNON','炮')
  ;[0,2,4,6,8].forEach(c => b[6][c] = makePiece('RED','SOLDIER','兵'))
  board.value = b
}
function pieceAt(r,c,b = board.value){ return b?.[r]?.[c] || null }
function pointStyle(p){ return { left:`${6 + (p.col / 8) * 88}%`, top:`${7 + (p.row / 9) * 86}%` } }
function pointClass(p){
  const isTarget = isLegalTarget(p.row, p.col)
  const targetPiece = pieceAt(p.row, p.col)
  const s = selected.value
  return {
    'legal-target': isTarget && !targetPiece,
    'capture-target': isTarget && targetPiece && s && targetPiece.color !== pieceAt(s.row, s.col)?.color
  }
}
function pieceClasses(row, col) {
  const p = pieceAt(row, col)
  if (!p) return {}
  const s = selected.value
  const isSelected = s?.row === row && s?.col === col
  return {
    'red-piece': p.color === 'RED',
    'black-piece': p.color === 'BLACK',
    selected: isSelected,
    'in-check': inCheck.value && p.type === 'GENERAL' && p.color === turn.value
  }
}
function isLegalTarget(row, col) { return legalTargetSet.value.has(`${row}-${col}`) }
function inside(r,c){ return r >= 0 && r < 10 && c >= 0 && c < 9 }
function sameColor(a,b){ return a && b && a.color === b.color }
function palace(color,r,c){ return c >= 3 && c <= 5 && (color === 'RED' ? r >= 7 && r <= 9 : r >= 0 && r <= 2) }
function betweenCount(sr,sc,tr,tc,b = board.value){
  let count = 0
  if (sr === tr) {
    const min = Math.min(sc,tc) + 1, max = Math.max(sc,tc)
    for (let c = min; c < max; c++) if (b[sr][c]) count++
  } else if (sc === tc) {
    const min = Math.min(sr,tr) + 1, max = Math.max(sr,tr)
    for (let r = min; r < max; r++) if (b[r][sc]) count++
  }
  return count
}
function findGeneral(color,b = board.value){
  for (let r = 0; r < 10; r++) for (let c = 0; c < 9; c++) if (b[r][c]?.color === color && b[r][c]?.type === 'GENERAL') return { row:r, col:c }
  return null
}
function generalsFace(b = board.value){
  const red = findGeneral('RED', b), black = findGeneral('BLACK', b)
  return red && black && red.col === black.col && betweenCount(red.row, red.col, black.row, black.col, b) === 0
}
function basicValidMove(sr,sc,tr,tc,b = board.value){
  if (!inside(sr,sc) || !inside(tr,tc)) return false
  const p = b[sr][sc], target = b[tr][tc]
  if (!p || sameColor(p,target)) return false
  const dr = tr - sr, dc = tc - sc, adr = Math.abs(dr), adc = Math.abs(dc)
  if (p.type === 'GENERAL') {
    if (target?.type === 'GENERAL' && sc === tc && betweenCount(sr,sc,tr,tc,b) === 0) return true
    return palace(p.color,tr,tc) && adr + adc === 1
  }
  if (p.type === 'ADVISOR') return palace(p.color,tr,tc) && adr === 1 && adc === 1
  if (p.type === 'ELEPHANT') {
    const eyeR = (sr + tr) / 2, eyeC = (sc + tc) / 2
    const ownSide = p.color === 'RED' ? tr >= 5 : tr <= 4
    return ownSide && adr === 2 && adc === 2 && !b[eyeR][eyeC]
  }
  if (p.type === 'HORSE') {
    if (!((adr === 2 && adc === 1) || (adr === 1 && adc === 2))) return false
    const legR = sr + (adr === 2 ? dr / 2 : 0)
    const legC = sc + (adc === 2 ? dc / 2 : 0)
    return !b[legR][legC]
  }
  if (p.type === 'ROOK') return (sr === tr || sc === tc) && betweenCount(sr,sc,tr,tc,b) === 0
  if (p.type === 'CANNON') {
    if (!(sr === tr || sc === tc)) return false
    const screens = betweenCount(sr,sc,tr,tc,b)
    return target ? screens === 1 : screens === 0
  }
  if (p.type === 'SOLDIER') {
    const forward = p.color === 'RED' ? -1 : 1
    const crossed = p.color === 'RED' ? sr <= 4 : sr >= 5
    if (dr === forward && dc === 0) return true
    return crossed && dr === 0 && adc === 1
  }
  return false
}
function applyMoveToClone(sr,sc,tr,tc,b = board.value) {
  const clone = cloneBoard(b)
  clone[tr][tc] = clone[sr][sc]
  clone[sr][sc] = null
  return clone
}
function legalMove(sr,sc,tr,tc,b = board.value) {
  if (!basicValidMove(sr,sc,tr,tc,b)) return false
  const p = b[sr][sc]
  const clone = applyMoveToClone(sr,sc,tr,tc,b)
  if (generalsFace(clone)) return false
  return !isInCheck(p.color, clone)
}
function isInCheck(color,b = board.value) {
  const general = findGeneral(color,b)
  if (!general) return true
  const enemy = color === 'RED' ? 'BLACK' : 'RED'
  for (let r = 0; r < 10; r++) for (let c = 0; c < 9; c++) {
    const p = b[r][c]
    if (p?.color === enemy && basicValidMove(r,c,general.row,general.col,b)) return true
  }
  return generalsFace(b)
}
function allLegalMoves(color,b = board.value) {
  const moves = []
  for (let sr = 0; sr < 10; sr++) for (let sc = 0; sc < 9; sc++) {
    const p = pieceAt(sr,sc,b)
    if (p?.color !== color) continue
    for (let tr = 0; tr < 10; tr++) for (let tc = 0; tc < 9; tc++) if (legalMove(sr,sc,tr,tc,b)) moves.push({ sr, sc, tr, tc })
  }
  return moves
}
function selectPoint(row,col) {
  if (!started.value) { sideDialog.value = true; return }
  if (finished.value || paused.value || thinking.value) return
  if (turn.value !== humanColor.value) { ElMessage.warning('请等待对手走棋'); return }
  const p = pieceAt(row,col)
  if (!selected.value) {
    if (p?.color === humanColor.value) selected.value = { row, col }
    return
  }
  const s = selected.value
  if (s.row === row && s.col === col) { selected.value = null; return }
  if (p?.color === humanColor.value) { selected.value = { row, col }; return }
  playMove(s.row, s.col, row, col, 'HUMAN')
}
function ownerForColor(color) { return color === humanColor.value ? 'HUMAN' : 'BOT' }
async function playMove(sr,sc,tr,tc,owner) {
  if (finished.value) return false
  if (!legalMove(sr,sc,tr,tc,board.value)) { ElMessage.warning('此步不允许：走法违规或会导致己方被将军'); return false }
  pushSnapshot()
  const moving = pieceAt(sr,sc)
  const target = pieceAt(tr,tc)
  if (target) {
    if (target.color === 'RED') capturedRed.value.push(target)
    else capturedBlack.value.push(target)
  }
  board.value[tr][tc] = moving
  board.value[sr][sc] = null
  selected.value = null

  const enemy = moving.color === 'RED' ? 'BLACK' : 'RED'
  const check = isInCheck(enemy, board.value)
  const enemyMoves = allLegalMoves(enemy, board.value)
  const text = moveText(moving, sr, sc, tr, tc, target, check)
  history.value.push({ color: moving.color, owner, text, piece: moving.label, from: coord(sr,sc), to: coord(tr,tc), captured: target?.label || '', check })
  saveAction(text)

  if (target?.type === 'GENERAL' || (check && enemyMoves.length === 0) || (!check && enemyMoves.length === 0)) {
    finishByWinner(owner, check ? `${moving.color === 'RED' ? '红方' : '黑方'}将死对方` : '困毙获胜')
    return true
  }
  turn.value = enemy
  resetTurnTimer()
  message.value = check ? `将军！轮到${enemy === 'RED' ? '红方' : '黑方'}应将` : `轮到${enemy === 'RED' ? '红方' : '黑方'}走棋`
  if (turn.value !== humanColor.value) runBotAfterDelay()
  return true
}
function pushSnapshot() {
  snapshots.value.push({ board: cloneBoard(), capturedRed: capturedRed.value.map(p => ({...p})), capturedBlack: capturedBlack.value.map(p => ({...p})), history: history.value.map(h => ({...h})), turn: turn.value, message: message.value })
}
function restoreSnapshot(s) {
  board.value = s.board.map(row => row.map(p => p ? { ...p } : null))
  capturedRed.value = s.capturedRed.map(p => ({...p}))
  capturedBlack.value = s.capturedBlack.map(p => ({...p}))
  history.value = s.history.map(h => ({...h}))
  turn.value = s.turn
  message.value = s.message || '已悔棋，继续对局。'
  selected.value = null
  finished.value = false
  winnerOwner.value = ''
  resultDialog.value = false
}
function moveText(p, sr, sc, tr, tc, target, check) {
  const side = p.color === 'RED' ? '红' : '黑'
  return `${side}：${p.label}${coord(sr,sc)} → ${coord(tr,tc)}${target ? ' 吃' + target.label : ''}${check ? ' 将军' : ''}`
}
function coord(r,c){ return `${r + 1}路${c + 1}线` }
function pieceValue(type) { return { GENERAL: 1000, ROOK: 90, CANNON: 45, HORSE: 40, ELEPHANT: 20, ADVISOR: 20, SOLDIER: 10 }[type] || 0 }
function runBotAfterDelay() {
  thinking.value = true
  const delay = 900 + Math.floor(Math.random() * 1401)
  message.value = `Bot 正在思考中……约 ${(delay / 1000).toFixed(1)} 秒`
  setTimeout(() => {
    thinking.value = false
    botMove()
  }, delay)
}
function botMove() {
  if (finished.value || paused.value || turn.value === humanColor.value) return
  const moves = allLegalMoves(turn.value, board.value)
  if (!moves.length) {
    finishByWinner('HUMAN', isInCheck(turn.value, board.value) ? '将死获胜' : '困毙获胜')
    return
  }
  const scored = moves.map(m => {
    const target = pieceAt(m.tr, m.tc)
    let score = target ? pieceValue(target.type) * 10 : 0
    const clone = applyMoveToClone(m.sr,m.sc,m.tr,m.tc,board.value)
    if (isInCheck(humanColor.value, clone)) score += 120
    score += Math.random() * 30
    return { ...m, score }
  }).sort((a,b) => b.score - a.score)
  const chosen = scored[0]
  playMove(chosen.sr, chosen.sc, chosen.tr, chosen.tc, 'BOT')
}
function finishByWinner(owner, reason) {
  winnerOwner.value = owner
  finished.value = true
  resultDialog.value = true
  message.value = owner === 'HUMAN' ? `你获胜：${reason}` : `Bot 获胜：${reason}`
  lastResult.value = { winnerOwner: owner, humanColor: humanColor.value }
  saveAction(message.value)
}
function finishAsDraw(reason = '双方同意和棋') {
  winnerOwner.value = 'DRAW'
  finished.value = true
  resultDialog.value = true
  message.value = reason
  lastResult.value = { winnerOwner: 'DRAW', humanColor: humanColor.value }
  saveAction(reason)
}
function chooseSide(color) {
  humanColor.value = color
  sideDialog.value = false
  startFreshGame(`你选择了${color === 'RED' ? '红棋先手' : '黑棋后手'}`)
}
function openSideDialog() { if (!started.value || finished.value) sideDialog.value = true }
function startFreshGame(startMsg = '新局开始') {
  initBoard()
  started.value = true
  finished.value = false
  paused.value = false
  thinking.value = false
  selected.value = null
  history.value = []
  capturedRed.value = []
  capturedBlack.value = []
  snapshots.value = []
  winnerOwner.value = ''
  resultDialog.value = false
  turn.value = 'RED'
  resetTurnTimer()
  message.value = `${startMsg}，红方先手。`
  saveAction(`中国象棋开局：${sideText.value}`)
  if (humanColor.value !== 'RED') runBotAfterDelay()
}
function restartByRule() {
  gameNo.value += 1
  if (lastResult.value?.winnerOwner === 'HUMAN') humanColor.value = 'RED'
  else if (lastResult.value?.winnerOwner === 'BOT') humanColor.value = 'BLACK'
  else if (lastResult.value?.winnerOwner === 'DRAW') humanColor.value = humanColor.value === 'RED' ? 'BLACK' : 'RED'
  startFreshGame(lastResult.value ? '已按胜者执红规则开局' : '新局开始')
}
function undoMove() {
  if (snapshots.value.length < 1) return
  const steps = history.value.length >= 2 ? 2 : 1
  const targetIndex = Math.max(0, snapshots.value.length - steps)
  const s = snapshots.value[targetIndex]
  restoreSnapshot(s)
  snapshots.value = snapshots.value.slice(0, targetIndex)
  ElMessage.success('已悔棋')
  saveAction('悔棋，恢复到上一轮')
}

function requestUndo() {
  if (!undoDialog.value) return
  const opponent = roomPlayers.value.find(p => !p.bot && Number(p.userId) !== Number(humanPlayer.value?.userId))
  if (!opponent) { ElMessage.warning('没有可请求悔棋的对手'); return }
  undoDialog.value.openRequest(opponent.userId)
}

function onUndoAccepted() {
  undoMove()
}
async function requestDraw() {
  try {
    await ElMessageBox.confirm('确定向对手发起求和吗？人机房将由系统模拟确认。', '求和', { type: 'info' })
    const accept = Math.random() > 0.35
    if (accept) finishAsDraw('Bot 同意求和，本局和棋')
    else { message.value = 'Bot 拒绝求和，请继续对局'; ElMessage.warning('Bot 拒绝求和') }
  } catch {}
}
async function resign() {
  try {
    await ElMessageBox.confirm('认输后本局直接判负，确定认输吗？', '认输', { type: 'warning' })
    finishByWinner('BOT', '你主动认输')
  } catch {}
}
function togglePause() { paused.value = !paused.value; message.value = paused.value ? '对局已暂停' : '对局继续' }
async function finish(reason) {
  try {
    await ElMessageBox.confirm('确定结束中国象棋对局吗？', '结束对局', { type:'warning' })
    finished.value = true
    winnerOwner.value = 'DRAW'
    message.value = reason
    saveAction(reason)
  } catch {}
}
function copyNotation() {
  const text = notationRows.value.map(r => `${r.no}. ${r.red?.text || '—'} ｜ ${r.black?.text || '—'}`).join('\n') || '暂无棋谱'
  navigator.clipboard?.writeText(text)
  ElMessage.success('棋谱已复制')
}
function previewStep(row) { ElMessage.info(`第 ${row.no} 回合：${row.red?.text || ''} ${row.black?.text || ''}`) }
async function saveAction(payload){ try{ await gameApi.action(props.roomId,{actionType:'CHINESE_CHESS_PRO',payloadJson:payload}) }catch{} }
function resetTurnTimer() { redTimer.value = 60; blackTimer.value = 60 }
function tickTimer() {
  if (!started.value || finished.value || paused.value || thinking.value) return
  if (turn.value === 'RED') redTimer.value = Math.max(0, redTimer.value - 1)
  else blackTimer.value = Math.max(0, blackTimer.value - 1)
}

onMounted(() => {
  initBoard()
  sideDialog.value = true
  timer = setInterval(tickTimer, 1000)
})
onBeforeUnmount(() => { if (timer) clearInterval(timer) })
</script>

<style scoped>
/* Styles are now provided by src/styles/games/chinese-chess.css */
/* Component-level overrides or scoped additions go here */
</style>
