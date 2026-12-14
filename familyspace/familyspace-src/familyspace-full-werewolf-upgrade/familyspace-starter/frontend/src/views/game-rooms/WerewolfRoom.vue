<template>
  <div class="page werewolf-pro" :class="{ 'is-night': isNightPhase, 'is-ended': isGameOver }">
    <!-- Top Command Bar -->
    <section class="wolf-command">
      <div class="command-copy">
        <span class="eyebrow">FamilySpace Werewolf</span>
        <h1>{{ phaseTitle }}</h1>
        <p>{{ state.message || '游戏进行中...' }}</p>
      </div>
      <div class="room-panel">
        <span>Room Code</span>
        <strong>{{ detail?.room?.roomCode || '----' }}</strong>
      </div>
    </section>

    <!-- Three-Column Layout -->
    <section class="wolf-pro-layout">
      <!-- Left Panel -->
      <aside class="card wolf-left-panel">
        <div class="room-mini">
          <h2>{{ detail?.room?.roomName || '狼人杀对局' }}</h2>
          <p>Game: Werewolf . {{ players.length }} Players</p>
          <p>第 {{ state.day || 1 }} 天 · <el-tag :type="phaseTagType" size="small">{{ phaseName }}</el-tag></p>
        </div>

        <div class="stats-grid">
          <div><b>{{ alivePlayers.length }}</b><span>Alive</span></div>
          <div><b>{{ aliveWolfCount }}</b><span>Wolves</span></div>
          <div><b>{{ aliveGoodCount }}</b><span>Village</span></div>
        </div>

        <!-- My Role Card -->
        <div class="role-self-card pro-self-card">
          <div class="role-icon" :class="myRole?.camp || 'good'">{{ myRole?.short || '?' }}</div>
          <div>
            <span class="mini-label">My Role</span>
            <h3 :class="myRole?.camp">{{ myRole?.name || 'Not Dealt' }}</h3>
            <p>{{ myRole?.desc || '点击"开始新游戏"发身份牌。' }}</p>
          </div>
        </div>

        <!-- Sheriff Info -->
        <div v-if="state.sheriffId" class="rule-summary pro-rules">
          <div><strong>Sheriff</strong><span>Star {{ sheriffName }} (Seat {{ sheriffSeat }}) . 1.5 votes</span></div>
        </div>

        <!-- Rule Summary -->
        <div class="rule-summary pro-rules">
          <div><strong>Role Setup</strong><span>{{ roleSummary }}</span></div>
          <div><strong>Win Condition</strong><span>Village: eliminate all wolves. Wolves: kill all gods or all villagers.</span></div>
          <div><strong>Speaking Order</strong><span>{{ speakingQueueText }}</span></div>
        </div>

        <!-- 人机设置 -->
        <div class="bot-setup-panel" v-if="roomStatus === 'WAITING'">
          <h4 style="margin:0 0 8px;font-size:0.85rem;color:#8a6a4a">🤖 人机设置</h4>
          <div style="display:flex;align-items:center;gap:8px;margin-bottom:8px">
            <span style="font-size:0.78rem">难度</span>
            <el-select v-model="botDifficulty" size="small" style="width:100px">
              <el-option label="简单" value="SIMPLE" />
              <el-option label="中等" value="MEDIUM" />
              <el-option label="困难" value="HARD" />
              <el-option label="大师" value="MASTER" />
            </el-select>
          </div>
          <div style="display:flex;gap:6px">
            <el-button type="success" size="small" :disabled="botCount >= maxBotSlots" @click="addBots(1)">补 Bot</el-button>
            <el-button type="danger" size="small" plain :disabled="botCount <= 0" @click="removeBots(1)">删 Bot</el-button>
            <el-button size="small" :disabled="botDifficulty === currentBotLevel" @click="updateBotLevel">保存</el-button>
          </div>
          <p style="margin:6px 0 0;font-size:0.75rem;color:#8a6a4a">
            Bot：{{ botCount }} / 需补 {{ neededBots }} 人
          </p>
        </div>

        <!-- Action Buttons -->
        <div class="left-actions">
          <el-button type="primary" :loading="loading" @click="initGame()">开始新游戏</el-button>
          <el-button type="warning" plain @click="saveSnapshot()">保存复盘</el-button>
          <el-button type="danger" plain @click="finishGame">结束游戏</el-button>
          <el-button @click="router.push('/games')">返回大厅</el-button>
        </div>
      </aside>

      <!-- Center Table -->
      <main class="card wolf-table-card">
        <div class="phase-status-bar">
          <div>
            <span class="phase-pill">{{ phaseName }}</span>
            <strong>{{ phaseTitle }}</strong>
          </div>
          <div class="timer-chip">阶段进行中</div>
        </div>

        <div class="round-table" :class="isNightPhase ? 'night-table' : 'day-table'">
          <div class="moon-glow"></div>
          <div class="center-stage">
            <span class="stage-kicker">{{ isNightPhase ? 'Close Your Eyes' : 'Discussion Time' }}</span>
            <h2>{{ phaseName }}</h2>
            <p>{{ selectedTarget ? '已选择: ' + publicName(selectedTarget) : phaseHint }}</p>
          </div>

          <!-- Seat Tokens -->
          <button
            v-for="(p, i) in players"
            :key="p.id"
            class="seat-token"
            :class="seatClass(p)"
            :style="seatStyle(i, players.length)"
            @click="pickPlayer(p)"
          >
            <span v-if="state.sheriffId === p.id" class="sheriff-star">Star</span>
            <div class="seat-head">
              <span class="seat-no">{{ p.seat }}</span>
              <span v-if="!p.alive" class="death-mark">X</span>
              <span v-else-if="state.currentSpeakerId === p.id" class="voice-mark">Mic</span>
            </div>
            <div class="avatar-orb"><span>{{ p.bot ? 'B' : 'Me' }}</span></div>
            <span class="seat-name">{{ p.name }}</span>
            <span v-if="isGameOver || p.id === myPlayer?.id || state.revealRoles || canSeeRole(p)" class="seat-role" :class="p.role?.camp">{{ roleDisplayName(p) }}</span>
            <span v-else class="seat-role">Hidden</span>
          </button>
        </div>

        <!-- Operation Dock -->
        <section class="operation-dock">
          <!-- SETUP -->
          <template v-if="state.phase === 'SETUP'">
            <span class="op-label">Setup</span>
            <div class="target-chips">
              <p>点击"开始新游戏"发身份牌，支持6-15人局。</p>
            </div>
            <div class="op-actions">
              <el-button type="primary" :loading="loading" @click="initGame()">Start Game</el-button>
            </div>
          </template>

          <!-- NIGHT_WOLF -->
          <template v-else-if="state.phase === 'NIGHT_WOLF'">
            <span class="op-label">狼人刀人</span>
            <div class="target-chips">
              <button v-for="t in wolfCandidates" :key="t.id" class="target-chip" :class="{ active: selectedTarget === t.id }" @click="selectedTarget = t.id">Seat {{ t.seat }} {{ t.name }}</button>
            </div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="danger" :disabled="!selectedTarget" @click="submitWolfKill()">确认击杀</el-button>
              <span v-else class="op-label" style="opacity:0.6">等待狼人操作中...</span>
            </div>
          </template>

          <!-- NIGHT_GUARD -->
          <template v-else-if="state.phase === 'NIGHT_GUARD'">
            <span class="op-label">守卫守护</span>
            <div class="target-chips">
              <button v-for="t in guardCandidates" :key="t.id" class="target-chip" :class="{ active: selectedTarget === t.id }" @click="selectedTarget = t.id">Seat {{ t.seat }} {{ t.name }}</button>
            </div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="success" :disabled="!selectedTarget" @click="submitGuardProtect()">确认守护</el-button>
              <span v-else class="op-label" style="opacity:0.6">等待守卫操作中...</span>
            </div>
          </template>

          <!-- NIGHT_SEER -->
          <template v-else-if="state.phase === 'NIGHT_SEER'">
            <span class="op-label">预言家查验</span>
            <div class="target-chips">
              <button v-for="t in seerCandidates" :key="t.id" class="target-chip" :class="{ active: selectedTarget === t.id }" @click="selectedTarget = t.id">Seat {{ t.seat }} {{ t.name }}</button>
            </div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="primary" :disabled="!selectedTarget" @click="submitSeerCheck()">确认查验</el-button>
              <span v-else class="op-label" style="opacity:0.6">等待预言家操作中...</span>
            </div>
          </template>

          <!-- NIGHT_WITCH -->
          <template v-else-if="state.phase === 'NIGHT_WITCH'">
            <span class="op-label">女巫行动</span>
            <div class="target-chips" style="flex-direction:column;align-items:flex-start;gap:4px">
              <p>Tonights victim: <strong>{{ state.night?.wolfTarget ? publicName(state.night.wolfTarget) : 'None' }}</strong></p>
              <p>解药: {{ state.witchSaveUsed ? '已使用' : '可用' }} | 毒药: {{ state.witchPoisonUsed ? '已使用' : '可用' }}</p>
            </div>
            <div class="op-actions">
              <template v-if="canOperate">
                <el-checkbox v-model="witchSave" :disabled="state.witchSaveUsed || !state.night?.wolfTarget">使用解药</el-checkbox>
                <el-button type="warning" size="small" :disabled="!witchSave && !selectedTarget" @click="submitWitchAction()">提交</el-button>
              </template>
              <span v-else class="op-label" style="opacity:0.6">等待女巫操作中...</span>
            </div>
          </template>

          <!-- DAY_OPEN -->
          <template v-else-if="state.phase === 'DAY_OPEN'">
            <span class="op-label">天亮了</span>
            <div class="target-chips"><p>{{ lastNightText }}</p></div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="primary" @click="autoAdvance()">Enter Day Phase</el-button>
              <span v-else class="op-label" style="opacity:0.6">Auto-transitioning...</span>
            </div>
          </template>

          <!-- ELECT_SHERIFF -->
          <template v-else-if="state.phase === 'ELECT_SHERIFF'">
            <span class="op-label">Sheriff Election</span>
            <div class="target-chips">
              <button v-for="t in alivePlayers" :key="t.id" class="target-chip" :class="{ active: selectedTarget === t.id }" @click="selectedTarget = t.id">Seat {{ t.seat }} {{ t.name }}</button>
            </div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="primary" :disabled="!selectedTarget" @click="submitSheriffVote()">Vote for Sheriff</el-button>
              <span v-else class="op-label" style="opacity:0.6">等待投票中...</span>
            </div>
          </template>

          <!-- SPEECH_ROUND -->
          <template v-else-if="state.phase === 'SPEECH_ROUND'">
            <span class="op-label">Speech Round</span>
            <div class="speech-input-area">
              <el-input v-if="canOperate" v-model="speechText" type="textarea" :rows="3" placeholder="Enter your speech..." maxlength="500" show-word-limit />
              <p v-else>Current speaker: {{ currentSpeakerName }}</p>
            </div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="primary" :disabled="!speechText.trim()" @click="submitSpeech()">Submit Speech</el-button>
              <span v-else class="op-label" style="opacity:0.6">等待 {{ currentSpeakerName }} 发言中...</span>
            </div>
          </template>

          <!-- VOTE_ROUND -->
          <template v-else-if="state.phase === 'VOTE_ROUND'">
            <span class="op-label">Exile Vote</span>
            <div class="target-chips">
              <button v-for="t in alivePlayers" :key="t.id" class="target-chip" :class="{ active: selectedTarget === t.id }" @click="selectedTarget = t.id">Seat {{ t.seat }} {{ t.name }}</button>
            </div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="danger" :disabled="!selectedTarget" @click="submitVote()">确认投票</el-button>
              <span v-else class="op-label" style="opacity:0.6">All players voting...</span>
            </div>
          </template>

          <!-- HUNTER_SHOOT -->
          <template v-else-if="state.phase === 'HUNTER_SHOOT'">
            <span class="op-label">猎人开枪</span>
            <div class="target-chips">
              <p>{{ hunterPendingName }} eliminated and may shoot.</p>
              <button v-for="t in hunterCandidates" :key="t.id" class="target-chip" :class="{ active: selectedTarget === t.id }" @click="selectedTarget = t.id">Seat {{ t.seat }} {{ t.name }}</button>
            </div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="danger" :disabled="!selectedTarget" @click="hunterShoot()">开枪</el-button>
              <el-button v-if="canOperate" @click="hunterSkip()">跳过</el-button>
              <span v-else class="op-label" style="opacity:0.6">等待猎人操作中...</span>
            </div>
          </template>

          <!-- LAST_WORDS -->
          <template v-else-if="state.phase === 'LAST_WORDS'">
            <span class="op-label">Last Words</span>
            <div class="speech-input-area">
              <el-input v-if="canOperate" v-model="lastWordsText" type="textarea" :rows="3" placeholder="Give your last words..." maxlength="300" show-word-limit />
              <p v-else>等待 {{ lastWordsPlayerName }} 遗言中...</p>
            </div>
            <div class="op-actions">
              <el-button v-if="canOperate" type="primary" :disabled="!lastWordsText.trim()" @click="submitLastWords()">Submit Last Words</el-button>
              <span v-else class="op-label" style="opacity:0.6">等待中...</span>
            </div>
          </template>

          <!-- GAME_OVER -->
          <template v-else-if="isGameOver">
            <div class="wolf-result">
              <div class="result-title" :class="winnerClass">{{ state.result || state.message }}</div>
              <div class="role-reveal-grid">
                <div v-for="p in players" :key="'rr-'+p.id" class="role-card-mini">
                  <div class="role-icon" :class="p.role?.camp">{{ p.role?.short }}</div>
                  <strong>Seat {{ p.seat }} {{ p.name }}</strong>
                  <small>{{ p.role?.name }}</small>
                  <small v-if="!p.alive">Eliminated ({{ p.deathReason || '-' }})</small>
                  <small v-else>Survived</small>
                </div>
              </div>
            </div>
            <div class="op-actions">
              <el-button type="primary" @click="initGame()">New Game</el-button>
              <el-button @click="router.push('/games')">Back to Lobby</el-button>
            </div>
          </template>
        </section>
      </main>

      <!-- Right Panel -->
      <aside class="card wolf-right-panel">
        <el-tabs v-model="sideTab" stretch>
          <el-tab-pane label="Replay" name="history">
            <div class="history-toolbar" style="display:flex;gap:8px;margin-bottom:10px">
              <el-button size="small" @click="loadSnapshot()">加载存档</el-button>
              <el-button size="small" @click="exportReplay()">Export Text</el-button>
            </div>
            <div class="history-list">
              <div v-for="(h, i) in state.history" :key="i" class="history-item">
                <span class="event-time">{{ h.time || '' }}</span>
                <span class="event-phase" :class="h.phase || 'day'">{{ h.phaseTag || '' }}</span>
                {{ h.text || h }}
              </div>
              <el-empty v-if="!state.history?.length" description="No replay records yet" />
            </div>
          </el-tab-pane>

          <el-tab-pane label="Votes" name="vote">
            <template v-if="state.voteRecords?.length">
              <div v-for="(v, i) in state.voteRecords" :key="i" style="margin-bottom:12px">
                <strong style="display:block;margin-bottom:4px;color:var(--wolf-gold)">Day {{ v.day }}</strong>
                <div v-for="(line, li) in v.lines" :key="li" class="vote-record">
                  <span class="voter">{{ line.voter || line.fromName }}</span>
                  <span class="arrow">-&gt;</span>
                  <span class="target">{{ line.target || line.toName }}</span>
                </div>
              </div>
            </template>
            <el-empty v-else description="No vote records yet" />
          </el-tab-pane>

          <el-tab-pane label="Roles" name="roles">
            <div v-if="isGameOver || state.revealRoles" style="margin-bottom:12px">
              <el-alert title="全部身份已公开" type="success" :closable="false" show-icon />
            </div>
            <table class="role-board-table">
              <thead>
                <tr><th>Seat</th><th>Player</th><th>Role</th><th>Status</th></tr>
              </thead>
              <tbody>
                <tr v-for="p in players" :key="'rb-'+p.id">
                  <td>{{ p.seat }}</td>
                  <td>{{ p.name }}{{ p.bot ? '(Bot)' : '' }}</td>
                  <td>
                    <span v-if="isGameOver || state.revealRoles || p.id === myPlayer?.id">{{ p.role?.name }}</span>
                    <span v-else>???</span>
                  </td>
                  <td>{{ p.alive ? 'Alive' : 'Dead (' + (p.deathReason || '-') + ')' }}</td>
                </tr>
              </tbody>
            </table>
            <div style="margin-top:14px">
              <strong>Preset Role Configs</strong>
              <div v-for="row in roleTable" :key="row.count" class="role-line" style="padding:6px 0;border-bottom:1px dashed rgba(150,120,90,.2)">
                <strong>{{ row.count }} Players</strong>
                <span>{{ row.text }}</span>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </section>

    <GameChatPanel :room-id="props.roomId" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { gameApi } from '../../api/modules'
import GameChatPanel from '../../components/GameChatPanel.vue'

// ---- Props ----
const props = defineProps({
  roomId: { type: [String, Number], required: true },
  detail: { type: Object, default: () => ({ room: {}, players: [] }) }
})
const router = useRouter()
const emit = defineEmits(['reload-detail'])

// ---- Role Definitions ----
const ROLE_DEFS = {
  WOLF:     { key: 'WOLF',     short: '狼', name: '狼人',   camp: 'wolf', desc: '夜晚与狼队友协商击杀一名玩家。白天伪装身份，混淆村民视听。' },
  VILLAGER: { key: 'VILLAGER', short: '民', name: '村民',   camp: 'good', desc: '无特殊技能。依靠逻辑推理、发言分析和投票模式找出狼人。' },
  SEER:     { key: 'SEER',     short: '预', name: '预言家', camp: 'god',  desc: '每夜查验一名玩家的身份，得知该玩家是好人还是狼人。' },
  WITCH:    { key: 'WITCH',    short: '女', name: '女巫',   camp: 'god',  desc: '拥有一瓶解药（救人）和一瓶毒药（杀人），每种药全局仅可使用一次。' },
  HUNTER:   { key: 'HUNTER',   short: '猎', name: '猎人',   camp: 'god',  desc: '被杀死或被投票放逐时，可以开枪带走一名玩家（死后技能）。' },
  GUARD:    { key: 'GUARD',    short: '守', name: '守卫',   camp: 'god',  desc: '每夜守护一名玩家免受狼人攻击。不能连续两晚守护同一目标。' },
  IDIOT:    { key: 'IDIOT',    short: '痴', name: '白痴',   camp: 'god',  desc: '被投票放逐时亮明身份，存活一次但失去投票权。' }
}

// ---- Role Preset Configurations ----
function roleKeysFor(n) {
  if (n === 6)  return ['WOLF','WOLF','SEER','WITCH','HUNTER','VILLAGER']
  if (n === 7)  return ['WOLF','WOLF','SEER','WITCH','HUNTER','GUARD','VILLAGER']
  if (n === 8)  return ['WOLF','WOLF','WOLF','SEER','WITCH','HUNTER','GUARD','VILLAGER']
  if (n === 9)  return ['WOLF','WOLF','WOLF','SEER','WITCH','HUNTER','GUARD','IDIOT','VILLAGER']
  if (n === 10) return ['WOLF','WOLF','WOLF','SEER','WITCH','HUNTER','GUARD','IDIOT','VILLAGER','VILLAGER']
  if (n === 11) return ['WOLF','WOLF','WOLF','WOLF','SEER','WITCH','HUNTER','GUARD','IDIOT','VILLAGER','VILLAGER']
  return ['WOLF','WOLF','WOLF','WOLF','SEER','WITCH','HUNTER','GUARD','IDIOT','VILLAGER','VILLAGER','VILLAGER']
}

function summarizeRoles(keys) {
  const map = {}
  keys.forEach(k => { map[k] = (map[k] || 0) + 1 })
  const order = ['WOLF','SEER','WITCH','HUNTER','GUARD','IDIOT','VILLAGER']
  return order.filter(k => map[k]).map(k => ROLE_DEFS[k].name + ' x' + map[k]).join(', ')
}

// ---- Reactive State ----
const state = ref(emptyState())
const selectedTarget = ref(null)
const speechText = ref('')
const lastWordsText = ref('')
const witchSave = ref(false)
const sideTab = ref('history')
const loading = ref(false)

const autoRefreshTimer = ref(null)
let autoActTimer = null
let lastAutoActPhase = ''

// ── Bot 管理 ──────────────────────
const botDifficulty = ref('SIMPLE')
const roomStatus = computed(() => props.detail?.room?.status || 'WAITING')
const currentBotLevel = computed(() => props.detail?.room?.botLevel || 'SIMPLE')
const botCount = computed(() => (props.detail?.players || []).filter(p => p.bot).length)
const maxBotSlots = computed(() => Math.max(0, (props.detail?.room?.maxPlayers || 8) - (props.detail?.players || []).length))
const neededBots = computed(() => Math.max(0, (props.detail?.room?.maxPlayers || 8) - (props.detail?.players || []).length))

async function addBots(n) {
  try { await gameApi.addBots(props.roomId, { botCount: n }); emit('reload-detail'); ElMessage.success(`已补 ${n} 个 Bot`) } catch (e) { ElMessage.error(msg(e, '补Bot失败')) }
}
async function removeBots(n) {
  try { await gameApi.removeBots(props.roomId, { botCount: n }); emit('reload-detail'); ElMessage.success(`已删 ${n} 个 Bot`) } catch (e) { ElMessage.error(msg(e, '删Bot失败')) }
}
async function updateBotLevel() {
  try { await gameApi.updateBotLevel(props.roomId, { botLevel: botDifficulty.value }); emit('reload-detail'); ElMessage.success('Bot难度已更新') } catch (e) { ElMessage.error(msg(e, '更新失败')) }
}
function msg(e, fb) { return e?.response?.data?.message || e?.message || fb || '操作失败' }

function emptyState() {
  return {
    phase: 'SETUP', day: 1, roundNo: 1, players: [], history: [], voteRecords: [],
    night: { wolfTarget: null, guardTarget: null, seerTarget: null, poisonTarget: null, saved: false },
    lastGuardTarget: null, lastNightDeaths: [], witchSaveUsed: false, witchPoisonUsed: false,
    hunterPendingId: null, currentSpeakerId: null, sheriffId: null, lastWordsPlayerId: null,
    myPlayerId: null, revealRoles: false, result: '',
    message: '游戏就绪，点击"重新发身份"开始新一局。'
  }
}

// ---- Computed Properties ----
const players = computed(() => state.value.players || [])
const myPlayer = computed(() => players.value.find(p => !p.bot) || players.value.find(p => p.id === state.value.myPlayerId) || players.value[0])
const myRole = computed(() => {
  const mp = myPlayer.value
  if (!mp || !mp.role) return null
  if (typeof mp.role === 'string') return ROLE_DEFS[mp.role] || null
  return mp.role?.key ? (ROLE_DEFS[mp.role.key] || mp.role) : mp.role
})
const alivePlayers = computed(() => players.value.filter(p => p.alive))
const aliveWolfCount = computed(() => alivePlayers.value.filter(p => { const key = typeof p.role === 'string' ? p.role : p.role?.key; return key === 'WOLF' }).length)
const aliveGoodCount = computed(() => alivePlayers.value.length - aliveWolfCount.value)
const isNightPhase = computed(() => (state.value.phase || '').startsWith('NIGHT_'))
const isGameOver = computed(() => state.value.phase === 'GAME_OVER')
const wolfCandidates = computed(() => alivePlayers.value.filter(p => { const key = typeof p.role === 'string' ? p.role : p.role?.key; return key !== 'WOLF' }))
const guardCandidates = computed(() => alivePlayers.value.filter(p => p.id !== state.value.lastGuardTarget))
const seerCandidates = computed(() => alivePlayers.value)
const hunterCandidates = computed(() => alivePlayers.value.filter(p => p.id !== state.value.hunterPendingId))
const sheriffName = computed(() => { const p = players.value.find(x => x.id === state.value.sheriffId); return p ? p.name : '-' })
const sheriffSeat = computed(() => { const p = players.value.find(x => x.id === state.value.sheriffId); return p ? p.seat : '-' })
const currentSpeakerName = computed(() => { const p = players.value.find(x => x.id === state.value.currentSpeakerId); return p ? 'Seat ' + p.seat + ' ' + p.name : '-' })
const hunterPendingName = computed(() => { const p = players.value.find(x => x.id === state.value.hunterPendingId); return p ? 'Seat ' + p.seat + ' ' + p.name : '-' })
const lastWordsPlayerName = computed(() => { const p = players.value.find(x => x.id === state.value.lastWordsPlayerId); return p ? 'Seat ' + p.seat + ' ' + p.name : '-' })

const phaseName = computed(() => {
  const map = {
    SETUP: 'Setup', NIGHT_WOLF: 'Night - Wolves', NIGHT_GUARD: 'Night - Guard',
    NIGHT_SEER: '夜晚 - 预言家', NIGHT_WITCH: '夜晚 - 女巫', DAY_OPEN: '天亮了',
    ELECT_SHERIFF: 'Sheriff Election', SPEECH_ROUND: 'Speech Round',
    VOTE_ROUND: '放逐投票', HUNTER_SHOOT: '猎人开枪', LAST_WORDS: '遗言', GAME_OVER: '游戏结束'
  }
  return map[state.value.phase] || state.value.phase || '-'
})
const phaseTagType = computed(() => {
  const ph = state.value.phase || ''
  if (ph === 'GAME_OVER') return 'warning'
  if (ph.startsWith('NIGHT_') || ph === 'VOTE_ROUND' || ph === 'HUNTER_SHOOT') return 'danger'
  return 'success'
})
const phaseTitle = computed(() => {
  const d = state.value.day || 1; const ph = state.value.phase || ''
  if (ph === 'SETUP') return 'Game Setup'
  if (ph.startsWith('NIGHT_')) return '第' + d + '夜 - ' + phaseName.value
  if (ph === 'DAY_OPEN') return '第' + d + '天 - 天亮了'
  if (ph === 'ELECT_SHERIFF') return 'Sheriff Election'
  if (ph === 'SPEECH_ROUND') return 'Day ' + d + ' - Speech Round'
  if (ph === 'VOTE_ROUND') return '第' + d + '天 - 放逐投票'
  if (ph === 'HUNTER_SHOOT') return '猎人开枪阶段'
  if (ph === 'LAST_WORDS') return '遗言阶段'
  if (ph === 'GAME_OVER') return '游戏结束'
  return '狼人杀对局'
})
const phaseHint = computed(() => {
  const map = {
    NIGHT_WOLF: '请选择目标 for the wolf kill.',
    NIGHT_GUARD: 'Select a player to protect. Cannot protect same target consecutively.',
    NIGHT_SEER: 'Select a player to check their alignment.',
    NIGHT_WITCH: 'Choose whether to use antidote (save) and/or poison (kill).',
    DAY_OPEN: 'Night results revealed. Transitioning to day phase.',
    ELECT_SHERIFF: 'Vote for a player to become Sheriff (1.5 votes).',
    SPEECH_ROUND: 'Players take turns speaking in order.',
    VOTE_ROUND: '投票放逐嫌疑狼人，警长投票权重为1.5票。',
    HUNTER_SHOOT: '猎人可以开枪带走一名玩家或选择跳过。',
    LAST_WORDS: '被放逐的玩家可以发表最终遗言。'
  }
  return map[state.value.phase] || '通过圆桌交互操作，系统自动刷新状态。'
})
const lastNightText = computed(() => {
  const deaths = state.value.lastNightDeaths || []
  return deaths.length ? 'Last night deaths: ' + deaths.map(publicName).join(', ') : 'Last night was peaceful. No one died.'
})
const roleSummary = computed(() => {
  const keys = players.value.map(p => typeof p.role === 'string' ? p.role : p.role?.key || 'VILLAGER')
  return keys.length ? summarizeRoles(keys) : 'Not dealt'
})
const speakingQueueText = computed(() => alivePlayers.value.map(p => 'Seat ' + p.seat).join(' -> ') || 'None')
const roleTable = computed(() => [6,7,8,9,10,11,12,13,14,15].map(count => ({ count, text: summarizeRoles(roleKeysFor(count)) })))
const winnerClass = computed(() => {
  const r = state.value.result || ''
  if (r.includes('village') || r.includes('good')) return 'village-win'
  if (r.includes('wolf')) return 'wolves-win'
  return ''
})
const canOperate = computed(() => {
  const mp = myPlayer.value; const ph = state.value.phase || ''
  if (!mp) return false
  switch (ph) {
    case 'SETUP': case 'DAY_OPEN': case 'GAME_OVER': return true
    case 'NIGHT_WOLF': return myRole.value?.key === 'WOLF'
    case 'NIGHT_GUARD': return myRole.value?.key === 'GUARD'
    case 'NIGHT_SEER': return myRole.value?.key === 'SEER'
    case 'NIGHT_WITCH': return myRole.value?.key === 'WITCH'
    case 'ELECT_SHERIFF': return mp.alive
    case 'SPEECH_ROUND': return state.value.currentSpeakerId === mp.id
    case 'VOTE_ROUND': return mp.alive
    case 'HUNTER_SHOOT': return state.value.hunterPendingId === mp.id
    case 'LAST_WORDS': return state.value.lastWordsPlayerId === mp.id || !mp.alive
    default: return false
  }
})

// ---- Utilities ----
function publicName(id) { const p = players.value.find(x => x.id === id); return p ? 'Seat ' + p.seat + ' ' + p.name : 'Unknown' }
function roleDisplayName(p) { if (!p || !p.role) return '?'; if (typeof p.role === 'string') return ROLE_DEFS[p.role]?.name || p.role; return p.role.name || p.role.key || '?' }
function seatStyle(index, total) { const n = Math.max(total || 1, 1); const angle = -90 + (360 / n) * index; return { '--seat-angle': angle + 'deg', '--seat-radius': n <= 8 ? '180px' : n <= 12 ? '220px' : '250px' } }
function seatClass(p) { return { dead: !p.alive, selectable: isSelectable(p), selected: selectedTarget.value === p.id, speaking: state.value.currentSpeakerId === p.id, sheriff: state.value.sheriffId === p.id } }
function isSelectable(p) {
  if (!p || !p.alive) return false
  const ph = state.value.phase || ''
  if (!['NIGHT_WOLF','NIGHT_GUARD','NIGHT_SEER','NIGHT_WITCH','ELECT_SHERIFF','VOTE_ROUND','HUNTER_SHOOT'].includes(ph)) return false
  if (ph === 'NIGHT_WOLF') { const key = typeof p.role === 'string' ? p.role : p.role?.key; return key !== 'WOLF' }
  if (ph === 'NIGHT_GUARD' && p.id === state.value.lastGuardTarget) return false
  if (ph === 'HUNTER_SHOOT' && p.id === state.value.hunterPendingId) return false
  return true
}
function canSeeRole(p) { if (!myRole.value || !isNightPhase.value) return false; const pKey = typeof p.role === 'string' ? p.role : p.role?.key; return myRole.value.key === 'WOLF' && pKey === 'WOLF' }

// ---- Backend API Integration ----
async function initGame() {
  loading.value = true
  try { await gameApi.werewolfInit(props.roomId); ElMessage.success('Game initialized.'); await loadState() }
  catch (e) { ElMessage.error('Init failed: ' + (e?.response?.data?.message || e?.message || '')) }
  finally { loading.value = false }
}

async function loadState() {
  try { const res = await gameApi.werewolfState(props.roomId); state.value = normalizeState(res?.data || res || {}); scheduleAutoAct() }
  catch (e) {}
}

function normalizeState(raw) {
  const base = emptyState(); const merged = { ...base, ...(raw || {}) }
  merged.players = (merged.players || []).map(p => ({ ...p, role: normalizeRole(p.role), alive: p.alive !== false, bot: p.bot !== false }))
  merged.history = (merged.history || []).map(h => typeof h === 'string' ? { text: h, phase: '', time: '' } : h)
  return merged
}
function normalizeRole(r) {
  if (!r) return ROLE_DEFS.VILLAGER
  if (typeof r === 'string') return ROLE_DEFS[r] || { key: r, short: r[0], name: r, camp: 'good', desc: '' }
  if (r.key && ROLE_DEFS[r.key]) return ROLE_DEFS[r.key]
  return r
}

async function getMyRole() { try { const res = await gameApi.werewolfMyRole(props.roomId); const d = res?.data || res || {}; if (d.playerId) state.value.myPlayerId = d.playerId } catch {} }
async function getWolfTeammates() { try { return (await gameApi.werewolfWolfTeammates(props.roomId))?.data || [] } catch { return [] } }

// ---- Phase Action Methods ----
function pickPlayer(p) { if (!isSelectable(p)) { if (!p?.alive) ElMessage.info('Player already eliminated.'); return }; selectedTarget.value = p.id; ElMessage.success('Selected ' + publicName(p.id)) }

async function submitWolfKill() { if (!selectedTarget.value) return ElMessage.warning('请选择目标'); loading.value = true; try { await gameApi.werewolfWolfKill(props.roomId, selectedTarget.value); selectedTarget.value = null; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function submitGuardProtect() { if (!selectedTarget.value) return ElMessage.warning('请选择目标'); loading.value = true; try { await gameApi.werewolfGuardProtect(props.roomId, selectedTarget.value); selectedTarget.value = null; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function submitSeerCheck() {
  if (!selectedTarget.value) return ElMessage.warning('请选择目标'); loading.value = true
  try { await gameApi.werewolfSeerCheck(props.roomId, selectedTarget.value); const t = players.value.find(p => p.id === selectedTarget.value); if (t) { const tk = typeof t.role === 'string' ? t.role : t.role?.key; ElMessageBox.alert(publicName(selectedTarget.value) + ' 的身份是 ' + (tk === 'WOLF' ? '狼人' : '好人'), '预言家查验结果') }; selectedTarget.value = null; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false }
}
async function submitWitchAction() { loading.value = true; try { await gameApi.werewolfWitchAction(props.roomId, { save: witchSave.value && !state.value.witchSaveUsed, poisonTargetId: !witchSave.value ? selectedTarget.value : null }); witchSave.value = false; selectedTarget.value = null; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function submitSheriffVote() { if (!selectedTarget.value) return ElMessage.warning('请选择候选人'); loading.value = true; try { await gameApi.werewolfSheriffVote(props.roomId, selectedTarget.value); selectedTarget.value = null; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function submitSpeech() { if (!speechText.value.trim()) return ElMessage.warning('请输入发言'); loading.value = true; try { await gameApi.werewolfSpeech(props.roomId); speechText.value = ''; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function submitVote() { if (!selectedTarget.value) return ElMessage.warning('请选择目标'); loading.value = true; try { await gameApi.werewolfVote(props.roomId, selectedTarget.value); selectedTarget.value = null; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function selfExplode() { loading.value = true; try { await gameApi.werewolfSelfExplode(props.roomId); await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function hunterShoot() { if (!selectedTarget.value) return ElMessage.warning('请选择目标'); loading.value = true; try { await gameApi.werewolfHunterShoot(props.roomId, selectedTarget.value); selectedTarget.value = null; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function hunterSkip() { loading.value = true; try { await gameApi.werewolfHunterSkip(props.roomId); await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function submitLastWords() { if (!lastWordsText.value.trim()) return ElMessage.warning('请输入遗言'); loading.value = true; try { await gameApi.werewolfLastWords(props.roomId); lastWordsText.value = ''; await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }
async function autoAdvance() { loading.value = true; try { await gameApi.werewolfSpeech(props.roomId); await loadState() } catch (e) { ElMessage.error('操作失败:' + (e?.response?.data?.message || e?.message || '')) } finally { loading.value = false } }

// ---- Bot Auto-Act (setTimeout 1-3s for "thinking") ----
function scheduleAutoAct() {
  clearTimeout(autoActTimer)
  if (canOperate.value) return
  const ph = state.value.phase || ''
  if (['SETUP','DAY_OPEN','GAME_OVER'].includes(ph)) return
  if (ph === lastAutoActPhase) return
  autoActTimer = setTimeout(async () => { await performAutoAct(); lastAutoActPhase = ''; await loadState() }, 1500 + Math.random() * 2000)
  lastAutoActPhase = ph
}

async function performAutoAct() {
  const ph = state.value.phase || ''; const rid = props.roomId
  try {
    switch (ph) {
      case 'NIGHT_WOLF': { const c = wolfCandidates.value; const t = c[Math.floor(Math.random() * c.length)]; if (t) await gameApi.werewolfWolfKill(rid, t.id); break }
      case 'NIGHT_GUARD': { const c = guardCandidates.value; const t = c[Math.floor(Math.random() * c.length)]; if (t) await gameApi.werewolfGuardProtect(rid, t.id); break }
      case 'NIGHT_SEER': { const c = seerCandidates.value.filter(p => p.id !== myPlayer.value?.id); const t = c[Math.floor(Math.random() * c.length)]; if (t) await gameApi.werewolfSeerCheck(rid, t.id); break }
      case 'NIGHT_WITCH': {
        const hasWolf = !!state.value.night?.wolfTarget; const su = state.value.witchSaveUsed; const pu = state.value.witchPoisonUsed
        await gameApi.werewolfWitchAction(rid, { save: hasWolf && !su && Math.random() < 0.5, poisonTargetId: !pu && Math.random() < 0.3 ? (alivePlayers.value.find(p => { const k = typeof p.role === 'string' ? p.role : p.role?.key; return k === 'WOLF' && p.id !== myPlayer.value?.id })?.id || null) : null })
        break
      }
      case 'ELECT_SHERIFF': { const c = alivePlayers.value; const t = c[Math.floor(Math.random() * c.length)]; if (t) await gameApi.werewolfSheriffVote(rid, t.id); break }
      case 'SPEECH_ROUND': { await gameApi.werewolfSpeech(rid); break }
      case 'VOTE_ROUND': { const c = alivePlayers.value; const t = c[Math.floor(Math.random() * c.length)]; if (t) await gameApi.werewolfVote(rid, t.id); break }
      case 'HUNTER_SHOOT': { if (Math.random() < 0.7) { const c = hunterCandidates.value; const t = c[Math.floor(Math.random() * c.length)]; if (t) await gameApi.werewolfHunterShoot(rid, t.id) } else await gameApi.werewolfHunterSkip(rid); break }
      case 'LAST_WORDS': { await gameApi.werewolfLastWords(rid); break }
    }
  } catch {}
}

// ---- Auto Refresh (3s poll) ----
function startAutoRefresh() { stopAutoRefresh(); autoRefreshTimer.value = setInterval(() => { loadState() }, 3000) }
function stopAutoRefresh() { if (autoRefreshTimer.value) { clearInterval(autoRefreshTimer.value); autoRefreshTimer.value = null }; clearTimeout(autoActTimer) }

// ---- Save / Load / Export ----
async function saveSnapshot(label) { try { const s = JSON.stringify({ savedAt: new Date().toISOString(), reason: label || '手动保存', state: state.value }); localStorage.setItem(storageKey(), s); await gameApi.action(props.roomId, { actionType: 'WEREWOLF_STATE', payloadJson: s }); ElMessage.success('已保存') } catch {} }
async function loadSnapshot() {
  try { const res = await gameApi.actions(props.roomId); const logs = (res?.data || []).filter(x => x.actionType === 'WEREWOLF_STATE'); const last = logs[logs.length - 1]; if (last?.actionPayload) { state.value = normalizeState(JSON.parse(last.actionPayload).state || JSON.parse(last.actionPayload)); ElMessage.success('Restored from server'); return } } catch {}
  const local = localStorage.getItem(storageKey())
  if (local) { try { state.value = normalizeState(JSON.parse(local).state || JSON.parse(local)); ElMessage.success('Restored from local cache') } catch { ElMessage.info('Cache format error') } }
  else { ElMessage.info('No saved game found') }
}
function exportReplay() { const h = state.value.history || []; const t = [...h].reverse().map(x => { const tx = typeof x === 'string' ? x : (x.text || ''); const tm = typeof x === 'object' ? (x.time || '') : ''; return tm ? '[' + tm + '] ' + tx : tx }).join('\n') || 'No records'; navigator.clipboard?.writeText(t); ElMessage.success('Copied') }
async function finishGame() { try { await ElMessageBox.confirm('确定要结束本局狼人杀吗？', '结束游戏', { type: 'warning', confirmButtonText: '结束', cancelButtonText: '取消' }); try { await gameApi.finishRoom(props.roomId) } catch {}; state.value.phase = 'GAME_OVER'; state.value.revealRoles = true; state.value.message = '房主已结束游戏。' } catch {} }
function storageKey() { return 'familyspace-werewolf-room-' + props.roomId }

// ---- Lifecycle ----
onMounted(async () => { await getMyRole(); await getWolfTeammates(); await loadSnapshot(); if (!state.value.players?.length) state.value = emptyState(); startAutoRefresh() })
onBeforeUnmount(() => { stopAutoRefresh() })
</script>

<style>
@import '../../styles/games/werewolf.css';
</style>

<style scoped>
@keyframes pulseGlow { 0%,100% { box-shadow: 0 0 6px rgba(77,212,134,0.3) } 50% { box-shadow: 0 0 20px rgba(77,212,134,0.7) } }
@keyframes pulse { 0%,100% { opacity: 1; transform: scale(1) } 50% { opacity: 0.7; transform: scale(1.15) } }
@keyframes fadeIn { from { opacity: 0; transform: translateY(-6px) } to { opacity: 1; transform: translateY(0) } }
.role-icon.god { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; }
.seat-token .seat-role.god { background: #ede9fe; color: #5b21b6; }
.operation-dock { flex-wrap: wrap; }
.operation-dock p { margin: 0; font-size: 13px; color: var(--color-text-secondary, #6b5a4c); }
@media (max-width: 1260px) { .round-table { min-height: 200px; } }
@media (max-width: 760px) {
  .wolf-pro-layout { gap: 12px; }
  .wolf-command { padding: 18px 16px; }
  .stats-grid { grid-template-columns: repeat(3, 1fr); }
  .operation-dock { flex-direction: column; align-items: stretch; }
  .operation-dock .op-actions { margin-left: 0; justify-content: flex-end; }
}
</style>
