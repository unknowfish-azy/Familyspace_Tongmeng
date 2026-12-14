<template>
  <div class="ddz-page" :class="[`phase-${phase.toLowerCase()}`]">
    <section class="ddz-topbar">
      <div class="top-left">
        <el-button class="ghost-btn" @click="router.push('/games')">返回大厅</el-button>
        <div>
          <h1>&#x1F0CF; 斗地主对局</h1>
          <p>
            {{ safeRoomName }}
            <span class="room-code">房间号：{{ detail?.room?.roomCode || '------' }}</span>
          </p>
        </div>
      </div>
      <div class="top-status">
        <div class="status-chip strong">{{ phaseName }}</div>
        <div class="status-chip info">底分 {{ baseScore || '-' }}</div>
        <div class="multiplier-display" :class="{ bumped: bombJustHappened }">
          &#x1F4A3; {{ multiplier }} 倍
        </div>
        <div class="status-chip info">{{ currentTip }}</div>
      </div>
      <div class="top-actions">
        <el-button size="small" @click="newRound">重新发牌</el-button>
        <el-button size="small" type="warning" plain @click="toggleTrusteeship">{{ trusteeship ? '取消托管' : '托管' }}</el-button>
        <el-button size="small" type="danger" plain @click="finishGame">结束对局</el-button>
      </div>
    </section>

    <section class="ddz-table-wrap">
      <main class="ddz-table glass-panel">
        <div class="table-felt">
          <!-- Opponent left (index 2 from the table layout's perspective) -->
          <div class="opponent-area opponent-top-left">
            <PlayerPanel
              :player="players[2]"
              :hand-count="hands[2].length"
              :is-landlord="landlord === 2"
              :is-current="phase !== 'END' && current === 2"
              :last-cards="playerLastCards[2]"
              side="left"
            />
          </div>

          <!-- Opponent right (index 1 from the table layout's perspective) -->
          <div class="opponent-area opponent-top-right">
            <PlayerPanel
              :player="players[1]"
              :hand-count="hands[1].length"
              :is-landlord="landlord === 1"
              :is-current="phase !== 'END' && current === 1"
              :last-cards="playerLastCards[1]"
              side="right"
            />
          </div>

          <div class="center-zone">
            <!-- Bottom cards (底牌) -->
            <div class="bottom-pile" :class="{ revealed: bottomRevealed }">
              <span class="pile-label">底牌</span>
              <PokerCard
                v-for="c in bottomCards"
                :key="c.id"
                :card="bottomRevealed ? c : null"
                mini
              />
            </div>

            <!-- Last played cards board -->
            <div class="last-play-board">
              <div class="last-title">
                <b>公共出牌区</b>
                <span>{{ lastPlay ? `${playerName(lastPlay.player)} · ${typeLabel(lastPlay.parsed.type)}` : '等待首出' }}</span>
              </div>
              <div class="played-cards" v-if="lastPlay">
                <PokerCard
                  v-for="c in lastPlay.cards"
                  :key="c.id"
                  :card="c"
                  small
                />
              </div>
              <div v-else class="empty-center">地主先手，打出第一手牌</div>
            </div>

            <!-- Thinking bubble -->
            <transition name="think-fade">
              <div v-if="thinking" class="thinking-bubble">{{ thinking }}</div>
            </transition>

            <!-- Bomb animation overlay -->
            <transition name="bomb-fade">
              <div
                v-if="bombAnimating"
                class="bomb-animation"
                :style="bombAnimStyle"
              >
                <span>{{ bombAnimText }}</span>
              </div>
            </transition>
          </div>

          <!-- My seat at bottom -->
          <div class="my-seat">
            <div class="my-info-row">
              <div class="avatar-card me" :class="{ current: current === 0 && phase === 'PLAY' }">
                <span class="avatar">我</span>
                <div>
                  <b>{{ players[0].name }}</b>
                  <p>{{ hands[0].length }} 张 · {{ landlord === 0 ? '地主' : landlord === null ? '待定' : '农民' }}</p>
                </div>
                <el-tag v-if="landlord === 0" type="danger">
                  <span class="landlord-crown">&#x1F451;</span> 地主
                </el-tag>
                <el-tag v-else-if="landlord !== null" type="success">农民</el-tag>
              </div>
              <div class="round-message">{{ message }}</div>
            </div>

            <!-- My hand -->
            <div class="my-hand" :class="{ disabled: !canManualOperate }">
              <PokerCard
                v-for="c in hands[0]"
                :key="c.id"
                :card="c"
                selectable
                :selected="selectedIds.includes(c.id)"
                @click="toggleCard(c.id)"
              />
            </div>

            <!-- Action bar (play controls) -->
            <div class="play-action-bar">
              <template v-if="phase === 'CALL'">
                <button class="bid-btn pass" :disabled="current !== 0" @click="callScore(0)">不叫</button>
                <button class="bid-btn bid-1" :disabled="current !== 0 || highestCall >= 1" @click="callScore(1)">1 分</button>
                <button class="bid-btn bid-2" :disabled="current !== 0 || highestCall >= 2" @click="callScore(2)">2 分</button>
                <button class="bid-btn bid-3" :disabled="current !== 0 || highestCall >= 3" @click="callScore(3)">3 分抢地主</button>
              </template>

              <template v-else-if="phase === 'DOUBLE'">
                <el-button :disabled="current !== 0" @click="doubleChoice(1)">不加倍</el-button>
                <el-button type="warning" :disabled="current !== 0" @click="doubleChoice(2)">加倍 x2</el-button>
                <el-button type="danger" :disabled="current !== 0" @click="doubleChoice(4)">超级加倍 x4</el-button>
              </template>

              <template v-else-if="phase === 'PLAY'">
                <el-button type="primary" :disabled="!canManualOperate" @click="playSelected">出牌</el-button>
                <el-button :disabled="!canManualOperate || !lastPlay" @click="pass">不出</el-button>
                <el-button :disabled="!canManualOperate" @click="hint">提示</el-button>
                <el-button type="warning" plain @click="toggleTrusteeship">{{ trusteeship ? '取消托管' : '托管' }}</el-button>
              </template>

              <template v-else>
                <el-button type="success" @click="newRound">再来一局</el-button>
                <el-button @click="router.push('/games')">退出房间</el-button>
              </template>
            </div>
          </div>
        </div>
      </main>

      <!-- Side panel -->
      <aside class="ddz-side glass-panel">
        <el-tabs v-model="sideTab" stretch>
          <el-tab-pane label="日志" name="log">
            <div class="quick-chat">
              <button v-for="q in quickChats" :key="q" @click="sendQuickChat(q)">{{ q }}</button>
            </div>
            <div class="history-list">
              <div v-for="(h, i) in history" :key="i" class="history-item" :class="h.type">
                <span>{{ h.time }}</span>
                <p>{{ h.text }}</p>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="倍数" name="multi">
            <div class="multiplier-display" :class="{ bumped: bombJustHappened }">
              {{ multiplier }}x
            </div>
            <div class="multiplier-card">
              <h3>当前总倍数：{{ multiplier }}x</h3>
              <p>底分：{{ baseScore || '-' }}</p>
              <p>地主：{{ landlord === null ? '未确定' : playerName(landlord) }}</p>
            </div>
            <div class="factor-list">
              <div v-for="(f, i) in multiplierFactors" :key="i">
                <b>{{ f.name }}</b><span>{{ f.value }}</span>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="复盘" name="replay">
            <div class="replay-list">
              <div v-for="(r, i) in replay" :key="i" class="replay-item">
                <b>{{ i + 1 }}.</b> {{ r }}
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </section>

    <!-- Settlement dialog -->
    <el-dialog
      v-model="settlementVisible"
      title="斗地主结算"
      width="560px"
      class="settlement-dialog"
    >
      <div class="settlement-inner">
        <h2 :class="settlement.winner === '地主' ? 'landlord-win' : 'farmer-win'">{{ settlement.title }}</h2>
        <div class="settlement-grid">
          <div><span>地主</span><b>{{ playerName(landlord ?? 0) }}</b></div>
          <div><span>底分</span><b>{{ baseScore }}</b></div>
          <div><span>倍数</span><b>{{ multiplier }}x</b></div>
          <div><span>炸弹/王炸</span><b>{{ bombCount }}</b></div>
        </div>
        <div class="remain-list">
          <h4>剩余手牌</h4>
          <p v-for="(h, idx) in hands" :key="idx">{{ playerName(idx) }}：{{ h.length ? h.map(cardText).join(' ') : '已出完' }}</p>
        </div>
      </div>
      <template #footer>
        <el-button @click="settlementVisible = false">关闭</el-button>
        <el-button type="primary" @click="newRound">再来一局</el-button>
      </template>
    </el-dialog>

    <!-- Chat panel -->
    <GameChatPanel :room-id="props.roomId" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { gameApi } from '../../api/modules'
import GameChatPanel from '../../components/GameChatPanel.vue'
import PokerCard from '../../components/game/PokerCard.vue'
import PlayerPanel from '../../components/game/PlayerPanel.vue'

const props = defineProps({ roomId: [String, Number], detail: Object })
const router = useRouter()

const ranks = ['3', '4', '5', '6', '7', '8', '9', '10', 'J', 'Q', 'K', 'A', '2', 'SJ', 'BJ']
const suits = ['♠', '♥', '♣', '♦']
const quickChats = ['快点呀', '要不起', '管上！', '别压我', '这把稳了', '我只剩几张啦']

const players = ref([
  { id: 0, name: '我', tag: '真人玩家' },
  { id: 1, name: 'Bot-A', tag: '机器人' },
  { id: 2, name: 'Bot-B', tag: '机器人' }
])
const hands = ref([[], [], []])
const bottomCards = ref([])
const selectedIds = ref([])
const phase = ref('CALL')
const current = ref(0)
const landlord = ref(null)
const highestCall = ref(0)
const caller = ref(null)
const callRound = ref(0)
const doubleRound = ref(0)
const lastPlay = ref(null)
const lastWinner = ref(null)
const passCount = ref(0)
const baseScore = ref(0)
const multiplier = ref(1)
const multiplierFactors = ref([])
const bombCount = ref(0)
const trusteeship = ref(false)
const history = ref([])
const replay = ref([])
const message = ref('请选择叫分。')
const thinking = ref('')
const settlementVisible = ref(false)
const settlement = ref({ title: '', winner: '' })
const sideTab = ref('log')
const playerLastCards = ref([[], [], []])
const bottomRevealed = computed(() => landlord.value !== null)

// Bomb animation state
const bombAnimating = ref(false)
const bombAnimText = ref('')
const bombAnimStyle = ref({})
const bombJustHappened = ref(false)

const phaseName = computed(() => ({ CALL: '叫分中', DOUBLE: '加倍中', PLAY: '出牌中', END: '已结算' }[phase.value]))
const currentTip = computed(() => phase.value === 'END' ? '本局结束' : `轮到：${playerName(current.value)}`)
const canManualOperate = computed(() => phase.value === 'PLAY' && current.value === 0 && !trusteeship.value)
const safeRoomName = computed(() => {
  const code = props.detail?.room?.roomCode || '------'
  return `斗地主房间 · ${code}`
})

function rankValue(r) { return ranks.indexOf(r) }
function cardText(c) { return c.rank === 'SJ' ? '小王' : c.rank === 'BJ' ? '大王' : `${c.rank}${c.suit}` }
function playerName(i) { return i === 0 ? players.value[0].name : players.value[i]?.name || `玩家${i + 1}` }
function typeLabel(type) {
  return ({ SINGLE: '单张', PAIR: '对子', TRIPLE: '三张', TRIPLE_ONE: '三带一', TRIPLE_PAIR: '三带对', STRAIGHT: '顺子', PAIR_STRAIGHT: '连对', AIRPLANE: '飞机', FOUR_TWO: '四带二', BOMB: '炸弹', ROCKET: '王炸' }[type] || '未知牌型')
}
function nowTime() { const d = new Date(); return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}` }

function makeDeck() {
  const deck = []
  let id = 1
  for (const r of ranks.slice(0, 13)) for (const s of suits) deck.push({ id: id++, rank: r, suit: s })
  deck.push({ id: id++, rank: 'SJ', suit: '' }, { id: id++, rank: 'BJ', suit: '' })
  return deck.sort(() => Math.random() - 0.5)
}
function sortHand(h) { return h.sort((a, b) => rankValue(b.rank) - rankValue(a.rank) || cardText(a).localeCompare(cardText(b))) }

async function log(text, type = 'normal') {
  history.value.unshift({ text, type, time: nowTime() })
  replay.value.push(text)
  try { await gameApi.action(props.roomId, { actionType: 'DOUDIZHU_ACTION', payloadJson: text }) } catch { /* offline ok */ }
}

// ---- Bomb animation ----
function triggerBombEffect(type) {
  bombAnimating.value = true
  bombAnimText.value = type === 'ROCKET' ? '王炸！' : '炸弹！'
  // Random position in the center zone
  bombAnimStyle.value = {
    left: `${40 + Math.random() * 20}%`,
    top: `${30 + Math.random() * 20}%`
  }
  bombJustHappened.value = true
  setTimeout(() => {
    bombAnimating.value = false
    bombJustHappened.value = false
  }, 900)
}

function newRound() {
  const deck = makeDeck()
  hands.value = [sortHand(deck.slice(0, 17)), sortHand(deck.slice(17, 34)), sortHand(deck.slice(34, 51))]
  bottomCards.value = deck.slice(51)
  selectedIds.value = []
  phase.value = 'CALL'
  current.value = 0
  landlord.value = null
  highestCall.value = 0
  caller.value = null
  callRound.value = 0
  doubleRound.value = 0
  lastPlay.value = null
  lastWinner.value = null
  passCount.value = 0
  baseScore.value = 0
  multiplier.value = 1
  multiplierFactors.value = [{ name: '初始倍数', value: '1x' }]
  bombCount.value = 0
  trusteeship.value = false
  history.value = []
  replay.value = []
  playerLastCards.value = [[], [], []]
  message.value = '发牌完成，请选择叫分。'
  settlementVisible.value = false
  bombAnimating.value = false
  bombJustHappened.value = false
  log('新一局开始：洗牌发牌完成，进入叫分阶段。', 'system')
}

// ---- Calling phase ----
function callScore(score) {
  if (phase.value !== 'CALL' || current.value !== 0) return
  resolveCall(0, score)
}
function resolveCall(player, score) {
  if (phase.value !== 'CALL') return
  if (score > 0 && score <= highestCall.value) score = 0
  if (score > 0) {
    highestCall.value = score
    caller.value = player
    log(`${playerName(player)} 叫 ${score} 分。`, player === 0 ? 'me' : 'bot')
    if (score === 3) return finalizeLandlord()
  } else {
    log(`${playerName(player)} 不叫。`, player === 0 ? 'me' : 'bot')
  }
  callRound.value++
  if (callRound.value >= 3) return caller.value === null ? restartNoCall() : finalizeLandlord()
  current.value = (current.value + 1) % 3
  message.value = `轮到 ${playerName(current.value)} 叫分。`
  if (current.value !== 0) scheduleBot(botCall)
}
function restartNoCall() {
  log('三家均不叫，本局流局，自动重新发牌。', 'system')
  ElMessage.info('无人叫地主，重新发牌')
  setTimeout(newRound, 700)
}
function botCall() {
  const p = current.value
  let score = 0
  const strongCards = hands.value[p].filter(c => rankValue(c.rank) >= 10).length
  const risk = Math.random() + strongCards / 18
  if (highestCall.value < 3 && risk > 0.85) score = highestCall.value + 1
  if (risk > 1.15) score = Math.min(3, Math.max(score, highestCall.value + 1))
  resolveCall(p, score)
}
function finalizeLandlord() {
  landlord.value = caller.value ?? 0
  baseScore.value = Math.max(1, highestCall.value || 1)
  multiplier.value = baseScore.value
  multiplierFactors.value.push({ name: `叫分 ${baseScore.value} 分`, value: `${baseScore.value}x` })
  hands.value[landlord.value] = sortHand([...hands.value[landlord.value], ...bottomCards.value])
  phase.value = 'DOUBLE'
  current.value = 0
  doubleRound.value = 0
  message.value = `${playerName(landlord.value)} 成为地主，进入加倍阶段。`
  log(`${playerName(landlord.value)} 成为地主，底牌归属地主。`, 'system')
}

// ---- Doubling phase ----
function doubleChoice(factor) {
  if (phase.value !== 'DOUBLE' || current.value !== 0) return
  resolveDouble(0, factor)
}
function resolveDouble(player, factor) {
  if (factor > 1) {
    multiplier.value *= factor
    multiplierFactors.value.push({ name: `${playerName(player)} ${factor === 4 ? '超级加倍' : '加倍'}`, value: `×${factor}` })
    log(`${playerName(player)} 选择${factor === 4 ? '超级加倍' : '加倍'}。`, player === 0 ? 'me' : 'bot')
  } else {
    log(`${playerName(player)} 不加倍。`, player === 0 ? 'me' : 'bot')
  }
  doubleRound.value++
  if (doubleRound.value >= 3) return startPlay()
  current.value = (current.value + 1) % 3
  if (current.value !== 0) scheduleBot(botDouble)
}
function botDouble() { resolveDouble(current.value, Math.random() > 0.75 ? 2 : 1) }
function startPlay() {
  phase.value = 'PLAY'
  current.value = landlord.value
  message.value = `${playerName(current.value)} 先手出牌。`
  log('加倍阶段结束，进入出牌阶段。', 'system')
  if (current.value !== 0) scheduleBot(botTurn)
}

// ---- Playing phase ----
function toggleCard(id) {
  if (!canManualOperate.value) return
  selectedIds.value = selectedIds.value.includes(id) ? selectedIds.value.filter(x => x !== id) : [...selectedIds.value, id]
}
function selectedCards() { return hands.value[0].filter(c => selectedIds.value.includes(c.id)) }
function rankCounts(cards) {
  const count = {}
  for (const c of cards) count[rankValue(c.rank)] = (count[rankValue(c.rank)] || 0) + 1
  return count
}
function isContinuous(values) { return values.every((v, i) => i === 0 || v === values[i - 1] + 1) }
function parseType(cards) {
  const len = cards.length
  if (!len) return null
  const vals = cards.map(c => rankValue(c.rank)).sort((a, b) => a - b)
  const count = rankCounts(cards)
  const entries = Object.entries(count).map(([k, v]) => ({ rank: Number(k), count: v })).sort((a, b) => a.rank - b.rank)
  const groups = entries.map(e => e.count).sort((a, b) => b - a)
  if (len === 1) return { type: 'SINGLE', main: vals[0], len }
  if (len === 2 && vals.includes(13) && vals.includes(14)) return { type: 'ROCKET', main: 99, len }
  if (len === 2 && groups[0] === 2) return { type: 'PAIR', main: vals[0], len }
  if (len === 3 && groups[0] === 3) return { type: 'TRIPLE', main: vals[0], len }
  if (len === 4 && groups[0] === 4) return { type: 'BOMB', main: vals[0], len }
  if (len === 4 && groups[0] === 3) return { type: 'TRIPLE_ONE', main: entries.find(e => e.count === 3).rank, len }
  if (len === 5 && groups[0] === 3 && groups[1] === 2) return { type: 'TRIPLE_PAIR', main: entries.find(e => e.count === 3).rank, len }
  if (len >= 5 && groups.every(g => g === 1) && vals.at(-1) <= 11 && isContinuous(vals)) return { type: 'STRAIGHT', main: vals.at(-1), len }
  if (len >= 6 && len % 2 === 0 && groups.every(g => g === 2)) {
    const pairRanks = entries.map(e => e.rank)
    if (pairRanks.at(-1) <= 11 && isContinuous(pairRanks)) return { type: 'PAIR_STRAIGHT', main: pairRanks.at(-1), len }
  }
  const tripleRanks = entries.filter(e => e.count === 3).map(e => e.rank)
  if (tripleRanks.length >= 2 && len === tripleRanks.length * 3 && tripleRanks.at(-1) <= 11 && isContinuous(tripleRanks)) return { type: 'AIRPLANE', main: tripleRanks.at(-1), len }
  if (len === 6 && groups[0] === 4) return { type: 'FOUR_TWO', main: entries.find(e => e.count === 4).rank, len }
  return null
}
function canBeat(cards, lastParsed) {
  const now = parseType(cards)
  if (!now) return false
  if (!lastParsed) return true
  if (now.type === 'ROCKET') return true
  if (lastParsed.type === 'ROCKET') return false
  if (now.type === 'BOMB' && lastParsed.type !== 'BOMB') return true
  if (now.type !== lastParsed.type || now.len !== lastParsed.len) return false
  return now.main > lastParsed.main
}
function playSelected() {
  const cards = selectedCards()
  const type = parseType(cards)
  if (!type) return ElMessage.warning('牌型不合法，请重新选择')
  if (!canBeat(cards, lastPlay.value?.parsed)) return ElMessage.warning('这手牌压不过上一手')
  playCards(0, cards, type)
}
function playCards(player, cards, type) {
  hands.value[player] = hands.value[player].filter(c => !cards.some(x => x.id === c.id))
  lastPlay.value = { player, cards, parsed: type }
  lastWinner.value = player
  passCount.value = 0
  selectedIds.value = []
  playerLastCards.value[player] = cards
  if (type.type === 'BOMB' || type.type === 'ROCKET') {
    bombCount.value++
    multiplier.value *= 2
    multiplierFactors.value.push({ name: type.type === 'ROCKET' ? '王炸' : '炸弹', value: 'x2' })
    ElMessage.success(`${typeLabel(type.type)}！倍数 x2`)
    triggerBombEffect(type.type)
  }
  log(`${playerName(player)} 出牌：${cards.map(cardText).join(' ')}（${typeLabel(type.type)}）`, player === 0 ? 'me' : 'bot')
  if (hands.value[player].length === 0) return endRound(player)
  nextPlayer()
}
function pass() {
  if (!lastPlay.value) return ElMessage.warning('你是新一轮出牌权，不能不出')
  log('我不出。', 'me')
  resolvePass(0)
}
function resolvePass(player) {
  playerLastCards.value[player] = []
  passCount.value++
  if (passCount.value >= 2 && lastWinner.value !== null) {
    current.value = lastWinner.value
    lastPlay.value = null
    passCount.value = 0
    message.value = `一轮结束，${playerName(current.value)} 获得新出牌权。`
    log(`一轮结束，出牌权回到 ${playerName(current.value)}。`, 'system')
    if (current.value !== 0) scheduleBot(botTurn)
    return
  }
  nextPlayer()
}
function nextPlayer() {
  current.value = (current.value + 1) % 3
  message.value = `轮到 ${playerName(current.value)} 操作。`
  if (phase.value === 'PLAY' && current.value !== 0) scheduleBot(botTurn)
  if (phase.value === 'PLAY' && current.value === 0 && trusteeship.value) scheduleBot(() => botTurn(0))
}
function findCandidate(hand, lastParsed = null) {
  const combos = []
  for (const c of hand) combos.push([c])
  const byRank = {}
  for (const c of hand) (byRank[c.rank] ||= []).push(c)
  Object.values(byRank).forEach(group => {
    if (group.length >= 2) combos.push(group.slice(0, 2))
    if (group.length >= 3) combos.push(group.slice(0, 3))
    if (group.length >= 4) combos.push(group.slice(0, 4))
  })
  const sorted = [...combos].sort((a, b) => rankValue(a[0].rank) - rankValue(b[0].rank))
  return sorted.find(cards => canBeat(cards, lastParsed))
}
function botTurn(forcePlayer) {
  if (phase.value !== 'PLAY') return
  const p = typeof forcePlayer === 'number' ? forcePlayer : current.value
  const candidate = findCandidate(hands.value[p], lastPlay.value?.parsed)
  if (candidate) playCards(p, candidate, parseType(candidate))
  else {
    log(`${playerName(p)} 不出。`, 'bot')
    resolvePass(p)
  }
}
function hint() {
  const candidate = findCandidate(hands.value[0], lastPlay.value?.parsed)
  selectedIds.value = candidate ? candidate.map(c => c.id) : []
  if (!candidate) ElMessage.info('暂无可压牌，可以选择不出')
}
function scheduleBot(fn) {
  thinking.value = `${playerName(current.value)} 思考中…`
  const delay = 800 + Math.round(Math.random() * 1400)
  setTimeout(() => { thinking.value = ''; fn() }, delay)
}
function toggleTrusteeship() {
  trusteeship.value = !trusteeship.value
  ElMessage.info(trusteeship.value ? '已开启托管' : '已取消托管')
  if (trusteeship.value && phase.value === 'PLAY' && current.value === 0) scheduleBot(() => botTurn(0))
}
function finishGame() {
  phase.value = 'END'
  message.value = '对局已结束。'
  log('房主结束斗地主对局。', 'system')
}
function endRound(winner) {
  phase.value = 'END'
  const landlordWin = winner === landlord.value
  settlement.value = { winner: landlordWin ? '地主' : '农民', title: landlordWin ? '地主胜利！' : '农民胜利！' }
  message.value = settlement.value.title
  log(`本局结束：${settlement.value.title} 总倍数 ${multiplier.value}x。`, 'system')
  settlementVisible.value = true
}
function sendQuickChat(text) { log(`${playerName(0)}：${text}`, 'chat') }

onMounted(newRound)
</script>

<style scoped>
/* ---- Shared glass panel (base) ---- */
.glass-panel {
  background: rgba(255, 255, 255, 0.76);
  border: 1px solid rgba(255, 255, 255, 0.75);
  border-radius: 26px;
  box-shadow: 0 28px 80px rgba(70, 54, 28, 0.12);
  backdrop-filter: blur(18px);
}

/* ---- Ghost button ---- */
.ghost-btn {
  border-radius: 14px;
}

/* ---- Room code ---- */
.room-code {
  margin-left: 12px;
  font-weight: 800;
  color: #b26b15;
}

/* ---- Quick chat buttons ---- */
.quick-chat {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}
.quick-chat button {
  border: 0;
  border-radius: 999px;
  background: #fff3d7;
  padding: 7px 11px;
  color: #7b5123;
  font-weight: 800;
  cursor: pointer;
}

/* ---- History list ---- */
.history-list,
.replay-list {
  max-height: 610px;
  overflow: auto;
}
.history-item {
  padding: 10px 0;
  border-bottom: 1px dashed rgba(127, 96, 48, 0.22);
}
.history-item span {
  color: #a39484;
  font-size: 12px;
}
.history-item p {
  margin: 4px 0 0;
  line-height: 1.5;
}
.history-item.system p { color: #a0641d; font-weight: 900; }
.history-item.me p { color: #1d70c8; }
.history-item.bot p { color: #7b6054; }
.history-item.chat p { color: #6b58b3; }

/* ---- Multiplier tab ---- */
.multiplier-card {
  border-radius: 18px;
  background: #fff7e8;
  padding: 16px;
  margin-bottom: 12px;
  margin-top: 8px;
}
.multiplier-card h3 {
  margin: 0 0 8px;
  font-size: var(--font-size-md);
}
.multiplier-card p {
  margin: 2px 0;
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}
.factor-list div {
  display: flex;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px dashed rgba(127, 96, 48, 0.25);
}

/* ---- Replay list ---- */
.replay-item {
  padding: 10px 0;
  border-bottom: 1px dashed rgba(127, 96, 48, 0.22);
  line-height: 1.6;
}
.replay-item b {
  margin-right: 4px;
}

/* ---- Settlement dialog inner ---- */
.settlement-inner h2 {
  text-align: center;
  font-size: 30px;
}
.landlord-win { color: #d94b2f; }
.farmer-win { color: #2383c4; }
.settlement-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}
.settlement-grid div {
  border-radius: 16px;
  background: #fff7e8;
  padding: 14px;
}
.settlement-grid span {
  display: block;
  color: #8a786b;
}
.settlement-grid b {
  font-size: 20px;
}
.remain-list {
  margin-top: 14px;
  line-height: 1.8;
}
.remain-list h4 {
  margin: 0 0 4px;
}

/* ---- Bomb animation overlay ---- */
.bomb-animation {
  position: absolute;
  pointer-events: none;
  z-index: 10;
  font-size: 42px;
  font-weight: 900;
  color: #ff4444;
  text-shadow: 0 0 20px rgba(255, 68, 68, 0.8), 0 4px 8px rgba(0, 0, 0, 0.5);
  animation: bombExplode 0.9s ease-out forwards;
}
.bomb-fade-enter-active { transition: all 0.15s ease; }
.bomb-fade-leave-active { transition: all 0.3s ease; }
.bomb-fade-enter-from,
.bomb-fade-leave-to { opacity: 0; transform: scale(0.5); }

/* ---- Phase-specific overrides ---- */
.phase-call .ddz-topbar { border-left: 4px solid var(--color-warning); }
.phase-double .ddz-topbar { border-left: 4px solid var(--color-danger); }
.phase-play .ddz-topbar { border-left: 4px solid var(--color-brand-purple); }
.phase-end .ddz-topbar { border-left: 4px solid var(--color-text-muted); }
</style>
