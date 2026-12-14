<template>
  <div class="page">
    <section class="hero">
      <h1>🎮 小游戏大厅</h1>
      <p>创建房间邀请好友一起玩，每个房间都有 6 位房间号。每人最多创建 5 个活跃房间。</p>
      <div class="hero-stats">
        <span>在线房间：{{ rooms.length }}</span>
        <span>我的房间：{{ myRoomCount }}/5</span>
        <span class="auto-refresh-dot">● 自动刷新中</span>
      </div>
    </section>

    <!-- 筛选栏 -->
    <section class="card mt filter-bar">
      <div class="row filter-row">
        <el-radio-group v-model="statusFilter" size="small">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="WAITING">等待中</el-radio-button>
          <el-radio-button label="PLAYING">游戏中</el-radio-button>
        </el-radio-group>
        <el-select v-model="gameFilter" size="small" class="filter-game-select" clearable placeholder="游戏类型">
          <el-option label="全部游戏" value="" />
          <el-option v-for="game in GAME_OPTIONS" :key="game.code" :label="game.label" :value="game.code" />
        </el-select>
        <el-button size="small" @click="load">手动刷新</el-button>
      </div>
    </section>

    <section class="card mt">
      <div class="create-head">
        <h3 class="soft-title">创建房间</h3>
        <el-tooltip content="房间名称会根据所选游戏自动生成，也可以手动改成亲友房、娱乐房等名称。" placement="top">
          <span class="help-dot">?</span>
        </el-tooltip>
        <el-tag v-if="myRoomCount >= 5" type="danger" size="small">已达上限</el-tag>
      </div>

      <div class="row create-row">
        <el-select v-model="form.gameCode" class="create-game-select" @change="handleGameChange">
          <el-option v-for="game in GAME_OPTIONS" :key="game.code" :label="game.label" :value="game.code" />
        </el-select>

        <el-input
          v-model="form.roomName"
          maxlength="30"
          show-word-limit
          placeholder="房间名"
          class="create-name-input"
          @input="onRoomNameInput"
        />

        <el-input-number v-model="form.maxPlayers" :min="2" :max="15" />

        <el-select v-model="form.botLevel" class="create-bot-select">
          <el-option label="简单" value="SIMPLE" />
          <el-option label="中等" value="MEDIUM" />
          <el-option label="困难" value="HARD" />
          <el-option label="大师" value="MASTER" />
        </el-select>

        <el-checkbox v-model="form.isPrivate">私人空间</el-checkbox>

        <el-button type="primary" :loading="creating" :disabled="myRoomCount >= 5" @click="createRoom">创建</el-button>
      </div>

      <div class="row mt">
        <el-input
          v-model="joinCode"
          maxlength="6"
          placeholder="输入好友给你的 6 位房间号"
          class="join-code-input"
          @input="joinCode = joinCode.toUpperCase()"
        />
        <el-button type="success" @click="joinByCode">按房间号加入</el-button>
      </div>
    </section>

    <section class="grid">
      <div class="card room-card" v-for="room in filteredRooms" :key="room.id" :class="{ 'private-room': room.isPrivate }">
        <div class="room-title-line">
          <h3>{{ displayRoomName(room) }}</h3>
          <div class="room-badges">
            <el-tag size="small" :type="gameTagType(room.gameCode)">{{ gameName(room.gameCode) }}</el-tag>
            <el-tag v-if="room.isPrivate" size="small" type="warning">🔒 私人</el-tag>
          </div>
        </div>

        <p>房间号：<strong>{{ room.roomCode || '生成中' }}</strong> <el-button size="small" @click="copy(room.roomCode)">复制</el-button></p>
        <p>人数：{{ room.currentPlayers }}/{{ room.maxPlayers }} · Bot：{{ botName(room.botLevel) }}</p>
        <p>状态：<el-tag :type="statusType(room.status)">{{ statusName(room.status) }}</el-tag></p>

        <div class="bot-panel mt">
          <div class="row">
            <span>Bot 难度</span>
            <el-select v-model="room.botLevel" class="room-bot-select" :disabled="room.status === 'FINISHED'">
              <el-option label="简单" value="SIMPLE" />
              <el-option label="中等" value="MEDIUM" />
              <el-option label="困难" value="HARD" />
              <el-option label="大师" value="MASTER" />
            </el-select>
            <el-button size="small" :disabled="room.status === 'FINISHED'" @click="updateBotLevel(room)">保存难度</el-button>
          </div>

          <div class="row mt mini-row">
            <span>当前 Bot：{{ botCount(room) }}</span>
            <span>可补：{{ Math.max(0, room.maxPlayers - room.currentPlayers) }}</span>
          </div>

          <div v-if="room.status === 'WAITING'" class="row mt">
            <span>补 Bot 数</span>
            <el-input-number v-model="botCounts[room.id]" :min="1" :max="Math.max(1, room.maxPlayers - room.currentPlayers)" />
            <el-button type="success" :disabled="room.currentPlayers >= room.maxPlayers" @click="addBots(room)">补 Bot</el-button>
          </div>

          <div v-if="room.status === 'WAITING'" class="row mt">
            <span>删 Bot 数</span>
            <el-input-number v-model="removeBotCounts[room.id]" :min="1" :max="Math.max(1, botCount(room))" />
            <el-button type="danger" plain :disabled="botCount(room) <= 0" @click="removeBots(room)">删除 Bot</el-button>
          </div>
        </div>

        <div class="row room-actions mt">
          <el-button :disabled="!canJoin(room)" @click="join(room.id)">{{ canJoin(room) ? '加入' : '不可加入' }}</el-button>
          <el-button type="success" :disabled="room.status !== 'WAITING' || room.currentPlayers < 2" @click="start(room)">开始游戏</el-button>
          <el-button type="warning" @click="enterRoom(room)">进入对局</el-button>
          <el-button type="danger" plain @click="deleteRoom(room)">删除房间</el-button>
        </div>
      </div>
      <el-empty v-if="!filteredRooms.length" description="暂无符合条件的房间" />
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { gameApi } from '../api/modules'
import {
  DEFAULT_GAME_CODE,
  GAME_OPTIONS,
  defaultMaxPlayers,
  defaultRoomName,
  displayRoomName,
  gameName,
  looksLikeSystemDefaultRoomName,
  normalizeGameCode
} from '../config/gameConfig'

const router = useRouter()
const rooms = ref([])
const creating = ref(false)
const joinCode = ref('')
const botCounts = reactive({})
const removeBotCounts = reactive({})
const roomNameEdited = ref(false)
const lastGameCode = ref(DEFAULT_GAME_CODE)
const statusFilter = ref('')
const gameFilter = ref('')
const myRoomCount = ref(0)
let restoringGameCode = false
let autoRefreshTimer = null

const form = reactive({
  gameCode: DEFAULT_GAME_CODE,
  roomName: defaultRoomName(DEFAULT_GAME_CODE),
  maxPlayers: defaultMaxPlayers(DEFAULT_GAME_CODE),
  botLevel: 'SIMPLE',
  isPrivate: false
})

const filteredRooms = computed(() => {
  let list = rooms.value
  if (statusFilter.value) list = list.filter(r => r.status === statusFilter.value)
  if (gameFilter.value) list = list.filter(r => normalizeGameCode(r.gameCode) === gameFilter.value)
  return list
})

function msg(e, fallback = '操作失败') {
  const d = e?.response?.data
  return (typeof d === 'string' ? d : d?.message) || e?.message || fallback
}

function onRoomNameInput() {
  roomNameEdited.value = form.roomName.trim() !== defaultRoomName(form.gameCode)
}

function applyGameDefaults(code) {
  const fixedCode = normalizeGameCode(code)
  form.gameCode = fixedCode
  form.roomName = defaultRoomName(fixedCode)
  form.maxPlayers = defaultMaxPlayers(fixedCode)
  roomNameEdited.value = false
  lastGameCode.value = fixedCode
}

async function handleGameChange(code) {
  if (restoringGameCode) return

  const newCode = normalizeGameCode(code)
  const oldCode = lastGameCode.value
  const currentName = form.roomName.trim()
  const isCustomName = roomNameEdited.value && currentName && !looksLikeSystemDefaultRoomName(currentName)

  if (isCustomName) {
    try {
      await ElMessageBox.confirm(
        '你已自定义房间名称，切换游戏类型会重置为对应游戏默认名称，是否确认重置？',
        '切换游戏类型',
        { confirmButtonText: '确认重置', cancelButtonText: '保留原名', type: 'warning' }
      )
    } catch (e) {
      restoringGameCode = true
      form.gameCode = oldCode
      setTimeout(() => { restoringGameCode = false })
      return
    }
  }

  applyGameDefaults(newCode)
}

async function load() {
  try {
    rooms.value = (await gameApi.rooms()).data || []
    rooms.value.forEach(room => {
      if (botCounts[room.id] === undefined) {
        botCounts[room.id] = Math.max(1, room.maxPlayers - room.currentPlayers)
      }
      if (removeBotCounts[room.id] === undefined) {
        removeBotCounts[room.id] = 1
      }
    })
    // 更新我的房间数
    try {
      const countRes = await gameApi.myRoomCount()
      myRoomCount.value = countRes?.data || 0
    } catch { /* ignore */ }
  } catch (e) {
    ElMessage.error(msg(e, '加载房间失败'))
  }
}

function startAutoRefresh() {
  stopAutoRefresh()
  autoRefreshTimer = setInterval(load, 10000)
}

function stopAutoRefresh() {
  if (autoRefreshTimer) { clearInterval(autoRefreshTimer); autoRefreshTimer = null }
}

function validateCreateForm() {
  form.gameCode = normalizeGameCode(form.gameCode)
  form.roomName = form.roomName.trim()
  if (!form.roomName) {
    ElMessage.warning('请输入房间名')
    return false
  }
  if (form.roomName.length > 30) {
    ElMessage.warning('房间名最多 30 个字符')
    return false
  }
  if (!form.maxPlayers || form.maxPlayers < 2 || form.maxPlayers > 15) {
    ElMessage.warning('人数必须在 2 到 15 之间')
    return false
  }
  return true
}

async function createRoom() {
  if (!validateCreateForm()) return
  try {
    creating.value = true
    const detail = (await gameApi.createRoom({ ...form })).data
    ElMessage.success(`创建成功，真实房间号：${detail?.room?.roomCode || '生成中'}`)
    roomNameEdited.value = false
    await load()
    if (detail?.room?.id) router.push(`/games/rooms/${detail.room.id}`)
  } catch (e) {
    ElMessage.error(msg(e, '创建失败'))
  } finally {
    creating.value = false
  }
}

async function join(id) {
  try {
    const detail = (await gameApi.join(id)).data
    ElMessage.success('加入成功')
    await load()
    if (detail?.room?.id) router.push(`/games/rooms/${detail.room.id}`)
  } catch (e) {
    ElMessage.error(msg(e, '加入失败'))
  }
}

async function joinByCode() {
  const code = joinCode.value.trim().toUpperCase()
  if (!/^[A-Z0-9]{6}$/.test(code)) {
    ElMessage.warning('请输入 6 位房间号')
    return
  }
  try {
    const detail = (await gameApi.joinByCode(code)).data
    ElMessage.success(`已加入：${displayRoomName(detail.room)}，即将进入${gameName(detail.room.gameCode)}对局`)
    if (detail?.room?.id) router.push(`/games/rooms/${detail.room.id}`)
  } catch (e) {
    ElMessage.error(msg(e, '加入失败'))
  }
}

async function start(room) {
  try {
    await gameApi.start(room.id, { botCount: 0 })
    ElMessage.success('游戏已开始：真人可联机对战；人数不够时可先补 Bot 后开始')
    await load()
  } catch (e) {
    ElMessage.error(msg(e, '开始失败'))
  }
}

async function addBots(room) {
  try {
    const count = botCounts[room.id] || 1
    await gameApi.addBots(room.id, { botCount: count })
    ElMessage.success(`已补充 Bot × ${count}`)
    await load()
  } catch (e) {
    ElMessage.error(msg(e, '补 Bot 失败'))
  }
}

async function removeBots(room) {
  try {
    const count = removeBotCounts[room.id] || 1
    await gameApi.removeBots(room.id, { botCount: count })
    ElMessage.success(`已删除 Bot × ${count}`)
    await load()
  } catch (e) {
    ElMessage.error(msg(e, '删除 Bot 失败'))
  }
}

async function updateBotLevel(room) {
  try {
    await gameApi.updateBotLevel(room.id, { botLevel: room.botLevel })
    ElMessage.success('Bot 难度已更新')
    await load()
  } catch (e) {
    ElMessage.error(msg(e, '修改失败'))
  }
}

async function deleteRoom(room) {
  try {
    await ElMessageBox.confirm(
      `确定删除房间「${displayRoomName(room)}」吗？删除后会清除玩家和对局记录。只有房主能删除。`,
      '删除房间',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
    await gameApi.deleteRoom(room.id)
    ElMessage.success('房间已删除')
    await load()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    ElMessage.error(msg(e, '删除失败'))
  }
}

async function enterRoom(room) {
  try {
    const detail = (await gameApi.room(room.id)).data
    const fixedCode = normalizeGameCode(detail?.room?.gameCode)
    ElMessage.success(`进入${gameName(fixedCode)}对局：${displayRoomName(detail.room)}`)
    router.push(`/games/rooms/${detail.room.id}`)
  } catch (e) {
    ElMessage.error(msg(e, '进入对局失败'))
  }
}

function copy(code) {
  if (!code) {
    ElMessage.warning('房间号还没有生成，请刷新房间列表')
    return
  }
  const text = String(code).toUpperCase()
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(text).then(() => ElMessage.success(`房间号已复制：${text}`)).catch(() => fallbackCopy(text))
  } else {
    fallbackCopy(text)
  }
}

function fallbackCopy(text) {
  const input = document.createElement('textarea')
  input.value = text
  input.setAttribute('readonly', 'readonly')
  input.style.position = 'fixed'
  input.style.left = '-9999px'
  document.body.appendChild(input)
  input.select()
  const ok = document.execCommand('copy')
  document.body.removeChild(input)
  if (ok) ElMessage.success(`房间号已复制：${text}`)
  else ElMessageBox.alert(text, '请手动复制房间号')
}

function canJoin(room) {
  return room.status !== 'FINISHED' && room.currentPlayers < room.maxPlayers
}

function botCount(room) {
  if (typeof room?.botCount === 'number') return room.botCount
  return (room?.players || []).filter(p => p.bot).length
}

function botName(level) {
  return { SIMPLE: '简单', MEDIUM: '中等', HARD: '困难', MASTER: '大师' }[level] || level
}

function statusName(status) {
  return { WAITING: '等待中', PLAYING: '游戏中', FINISHED: '已结束' }[status] || status
}

function statusType(status) {
  return { WAITING: 'info', PLAYING: 'success', FINISHED: 'warning' }[status] || 'info'
}

function gameTagType(code) {
  return {
    GOMOKU: 'success',
    CHINESE_CHESS: 'warning',
    DOUDIZHU: 'danger',
    MAHJONG: '',
    WEREWOLF: 'info'
  }[normalizeGameCode(code)] || 'info'
}

onMounted(async () => {
  await load()
  startAutoRefresh()
})

onBeforeUnmount(() => {
  stopAutoRefresh()
})
</script>

<style scoped>
.create-head { display:flex; align-items:center; gap:10px; }
.help-dot { display:inline-flex; align-items:center; justify-content:center; width:20px; height:20px; border-radius:50%; background:#fff3c4; color:#9a6a13; cursor:help; font-weight:700; }
.create-row { align-items:flex-start; flex-wrap:wrap; }
.room-card { position: relative; transition: transform .2s, box-shadow .2s; }
.room-card:hover { transform: translateY(-4px); box-shadow: 0 12px 32px rgba(0,0,0,.12); }
.room-card.private-room { border-left: 3px solid #e6a23c; }
.room-title-line { display:flex; align-items:center; justify-content:space-between; gap:10px; }
.room-title-line h3 { margin:0; }
.room-badges { display:flex; gap:6px; }
.room-actions { gap:12px; flex-wrap:wrap; }
.bot-panel { padding:12px; border-radius:18px; background:rgba(255,250,240,.72); border:1px solid rgba(200,170,130,.18); }
.mini-row { font-size:13px; color:#8d7260; gap:16px; }
.hero-stats { display:flex; gap:20px; margin-top:10px; font-size:14px; color:#8d7260; }
.auto-refresh-dot { color:#67c23a; animation: pulse 2s infinite; }
@keyframes pulse { 0%,100% { opacity:1; } 50% { opacity:.4; } }
.filter-bar { padding:12px 18px; }
.filter-row { gap:12px; flex-wrap:wrap; align-items:center; }

/* 新增 class 替代内联 style */
.filter-game-select { width: 140px; }
.create-game-select { width: 180px; }
.create-name-input { width: 260px; }
.create-bot-select { width: 140px; }
.join-code-input { width: 260px; }
.room-bot-select { width: 120px; }

@media (max-width: 760px) {
  .create-row { align-items:stretch; }
  .create-row :deep(.el-select),
  .create-row :deep(.el-input),
  .create-row :deep(.el-input-number),
  .filter-game-select,
  .create-game-select,
  .create-name-input,
  .create-bot-select,
  .join-code-input,
  .room-bot-select { width:100% !important; }
  .room-title-line { align-items:flex-start; flex-direction:column; }
  .hero-stats { flex-direction:column; gap:4px; }
  .room-actions { flex-direction:column; }
  .room-actions .el-button { width: 100%; }
}
</style>
