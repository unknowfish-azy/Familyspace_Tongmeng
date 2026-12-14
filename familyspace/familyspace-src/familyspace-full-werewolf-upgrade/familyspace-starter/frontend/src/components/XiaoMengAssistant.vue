<template>
  <div
    v-if="modelValue"
    class="xiaomeng-assistant"
    :class="deviceClass"
    :style="panelStyle"
  >
    <header class="xm-header" @pointerdown="startDrag">
      <div class="xm-title">
        <span class="xm-avatar">梦</span>
        <div>
          <strong>小梦 AI 助手</strong>
          <small>{{ sceneLabel }} · {{ usageText }}</small>
        </div>
      </div>
      <div class="xm-actions">
        <button class="xm-icon" :title="muted ? '开启播报' : '静音'" @click.stop="muted = !muted">{{ muted ? '🔇' : '🔊' }}</button>
        <button class="xm-icon" title="关闭小梦 (Ctrl+Shift+X)" @click.stop="close">×</button>
      </div>
    </header>

    <div class="xm-tabs">
      <button v-for="tab in tabs" :key="tab.value" :class="{ active: mode === tab.value }" @click="mode = tab.value">{{ tab.label }}</button>
    </div>

    <section class="xm-context">
      <span>设备：{{ deviceName }}</span>
      <span>页面：{{ route.path }}</span>
      <span v-if="gameCode">游戏：{{ gameCodeName }}</span>
    </section>

    <section ref="bodyRef" class="xm-body">
      <div v-for="(m, index) in messages" :key="index" class="xm-msg" :class="m.role">
        <strong>{{ m.role === 'assistant' ? '小梦' : '你' }}</strong>
        <p>{{ m.content }}</p>
        <div v-if="m.quickActions?.length" class="xm-quick">
          <button v-for="q in m.quickActions" :key="q" @click="ask(q)">{{ q }}</button>
        </div>
      </div>
      <div v-if="loading" class="xm-msg assistant"><strong>小梦</strong><p>我正在分析当前页面和对局，请稍等...</p></div>
    </section>

    <section class="xm-quick xm-quick-main">
      <button @click="ask('帮我分析当前页面')">页面帮助</button>
      <button @click="gameHint">游戏提示</button>
      <button @click="ask('总结上一局复盘')">复盘</button>
      <button @click="ask('我该怎么联机或邀请好友')">联机帮助</button>
    </section>

    <footer class="xm-input-row">
      <input v-model="input" :placeholder="placeholder" @keyup.enter="send" />
      <button @click="send">发送</button>
    </footer>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { aiApi } from '../api/modules'

const props = defineProps({ modelValue: Boolean })
const emit = defineEmits(['update:modelValue'])
const route = useRoute()

const input = ref('')
const loading = ref(false)
const bodyRef = ref(null)
const usage = ref(null)
const muted = ref(localStorage.getItem('familyspace_xiaomeng_muted') === '1')
const width = ref(window.innerWidth)
const mode = ref('chat')
const pos = ref(JSON.parse(localStorage.getItem('familyspace_xiaomeng_pos') || '{"right":18,"bottom":18}'))
const dragging = ref(false)
const dragStart = ref({ x: 0, y: 0, right: 18, bottom: 18 })

const tabs = [
  { label: '对话', value: 'chat' },
  { label: '游戏', value: 'game' },
  { label: '复盘', value: 'replay' },
  { label: '群聊', value: 'group' },
  { label: '狼人杀', value: 'werewolf' }
]
// 从 localStorage 恢复对话（保留最近20条）
const savedMessages = (() => {
  try {
    const raw = localStorage.getItem('familyspace_xiaomeng_messages')
    if (raw) {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed) && parsed.length > 0) return parsed.slice(-20)
    }
  } catch { /* ignore */ }
  return null
})()

const messages = ref(savedMessages || [
  { role: 'assistant', content: '我是小梦。你可以问我网站功能、账号注册、联机、游戏提示、复盘、管理员规则。我会根据手机/电脑和当前页面自动调整回答。', quickActions: ['怎么注册邮箱账号', '怎么创建房间', '五子棋提示', '狼人杀法官台词'] }
])

// 持久化对话到 localStorage
watch(messages, (val) => {
  try {
    localStorage.setItem('familyspace_xiaomeng_messages', JSON.stringify(val.slice(-20)))
  } catch { /* ignore */ }
}, { deep: true })

const deviceClass = computed(() => width.value <= 760 ? 'mobile' : width.value <= 1100 ? 'tablet' : 'desktop')
const deviceName = computed(() => deviceClass.value === 'mobile' ? '手机端' : deviceClass.value === 'tablet' ? '平板端' : '电脑端')
const panelStyle = computed(() => {
  if (deviceClass.value === 'mobile') return {}
  return { right: `${pos.value.right}px`, bottom: `${pos.value.bottom}px` }
})
const gameCode = computed(() => {
  const path = route.path.toLowerCase()
  const stored = localStorage.getItem('familyspace_current_game') || ''
  if (path.includes('gomoku')) return 'GOMOKU'
  if (path.includes('mahjong')) return 'MAHJONG'
  if (path.includes('werewolf')) return 'WEREWOLF'
  if (path.includes('chess')) return 'CHINESE_CHESS'
  if (path.includes('doudizhu')) return 'DOUDIZHU'
  if (path.includes('/games/rooms/') && stored) return stored
  if (path.includes('/games')) return 'GAME'
  return ''
})
const gameCodeName = computed(() => ({ GOMOKU: '五子棋', MAHJONG: '麻将', WEREWOLF: '狼人杀', CHINESE_CHESS: '象棋', DOUDIZHU: '斗地主', GAME: '小游戏大厅' }[gameCode.value] || gameCode.value))
const sceneLabel = computed(() => {
  if (mode.value === 'game') return gameCodeName.value || '游戏提示'
  if (mode.value === 'replay') return '上一局复盘'
  if (mode.value === 'group') return '群聊助手'
  if (mode.value === 'werewolf') return '狼人杀法官'
  if (route.path.includes('admin')) return '管理后台'
  return '全站助手'
})
const usageText = computed(() => usage.value ? `今日剩余 ${Math.max(0, usage.value.dailyLimit - usage.value.usedToday)} 次` : '正在读取额度')
const placeholder = computed(() => mode.value === 'game' ? '问小梦当前局怎么走...' : '输入你想问小梦的问题...')

watch(muted, v => localStorage.setItem('familyspace_xiaomeng_muted', v ? '1' : '0'))
watch(() => props.modelValue, v => { if (v) loadUsage() })

function close() {
  localStorage.setItem('familyspace_xiaomeng_visible', '0')
  emit('update:modelValue', false)
}

// Ctrl+Shift+X 快捷键切换
function onKeydown(e) {
  if (e.ctrlKey && e.shiftKey && e.key === 'X') {
    e.preventDefault()
    if (props.modelValue) {
      close()
    } else {
      emit('update:modelValue', true)
      localStorage.setItem('familyspace_xiaomeng_visible', '1')
    }
  }
}
function speak(text) {
  if (muted.value || !window.speechSynthesis || !text) return
  const utter = new SpeechSynthesisUtterance(text.slice(0, 180))
  utter.lang = 'zh-CN'
  utter.rate = 1
  window.speechSynthesis.cancel()
  window.speechSynthesis.speak(utter)
}
function scrollBottom() {
  nextTick(() => { if (bodyRef.value) bodyRef.value.scrollTop = bodyRef.value.scrollHeight })
}
function inferScene() {
  if (mode.value === 'game') return `game:${gameCode.value || 'generic'}`
  if (mode.value === 'replay') return 'replay'
  if (mode.value === 'group') return 'group'
  if (mode.value === 'werewolf') return 'werewolf'
  if (route.path.includes('admin')) return 'admin'
  return 'home'
}
function roomId() { return route.params?.id ? Number(route.params.id) : (localStorage.getItem('familyspace_current_room_id') ? Number(localStorage.getItem('familyspace_current_room_id')) : null) }
async function loadUsage() {
  try { usage.value = (await aiApi.usage()).data } catch { /* ignore */ }
}
async function send() {
  const text = input.value.trim()
  if (!text || loading.value) return
  input.value = ''
  await ask(text)
}
async function ask(text) {
  messages.value.push({ role: 'user', content: text })
  loading.value = true
  scrollBottom()
  try {
    let res
    if (mode.value === 'game') {
      res = await aiApi.gameHint({ gameCode: gameCode.value || 'GENERIC', roomId: roomId(), question: text, publicStateJson: JSON.stringify({ path: route.path, device: deviceName.value }) })
      messages.value.push({ role: 'assistant', content: res.data.reply, quickActions: res.data.quickActions })
    } else if (mode.value === 'replay') {
      res = await aiApi.replay({ gameCode: gameCode.value || 'GENERIC', roomId: roomId(), question: text })
      messages.value.push({ role: 'assistant', content: res.data.reply, quickActions: res.data.quickActions })
    } else if (mode.value === 'group') {
      res = await aiApi.groupSummary({ question: text })
      messages.value.push({ role: 'assistant', content: res.data.reply, quickActions: res.data.quickActions })
    } else if (mode.value === 'werewolf') {
      res = await aiApi.werewolfJudge({ roomId: roomId(), phase: 'DAY_SPEECH', question: text })
      messages.value.push({ role: 'assistant', content: res.data.reply, quickActions: res.data.quickActions })
    } else {
      res = await aiApi.chat({ message: text, page: route.path, scene: inferScene(), roomId: roomId(), gameCode: gameCode.value, mode: mode.value, contextJson: JSON.stringify({ device: deviceName.value }) })
      messages.value.push({ role: 'assistant', content: res.data.reply, quickActions: res.data.quickActions })
    }
    usage.value = usage.value ? { ...usage.value, usedToday: usage.value.usedToday + 1 } : usage.value
    speak(messages.value[messages.value.length - 1].content)
  } catch (e) {
    const d = e?.response?.data
    ElMessage.error((typeof d === 'string' ? d : d?.message) || e.message || '小梦暂时不可用')
  } finally {
    loading.value = false
    scrollBottom()
  }
}
async function gameHint() {
  mode.value = 'game'
  await ask('根据当前游戏和公开局势给我一个提示')
}
function startDrag(e) {
  if (deviceClass.value === 'mobile') return
  dragging.value = true
  dragStart.value = { x: e.clientX, y: e.clientY, right: pos.value.right, bottom: pos.value.bottom }
  window.addEventListener('pointermove', onDrag)
  window.addEventListener('pointerup', endDrag)
}
function onDrag(e) {
  if (!dragging.value) return
  pos.value = {
    right: Math.max(8, dragStart.value.right - (e.clientX - dragStart.value.x)),
    bottom: Math.max(8, dragStart.value.bottom - (e.clientY - dragStart.value.y))
  }
}
function endDrag() {
  dragging.value = false
  localStorage.setItem('familyspace_xiaomeng_pos', JSON.stringify(pos.value))
  window.removeEventListener('pointermove', onDrag)
  window.removeEventListener('pointerup', endDrag)
}
function onResize() { width.value = window.innerWidth }
onMounted(() => { window.addEventListener('resize', onResize); window.addEventListener('keydown', onKeydown); loadUsage() })
onBeforeUnmount(() => { window.removeEventListener('resize', onResize); window.removeEventListener('keydown', onKeydown); endDrag() })
</script>

<style scoped>
.xiaomeng-assistant{position:fixed;z-index:9999;width:min(380px,calc(100vw - 28px));height:560px;background:rgba(255,255,255,.96);border:1px solid rgba(83,121,91,.18);border-radius:24px;box-shadow:0 18px 50px rgba(46,71,52,.22);overflow:hidden;display:flex;flex-direction:column;backdrop-filter:blur(14px)}
.xiaomeng-assistant.mobile{left:0;right:0;bottom:0;width:100vw;height:72vh;border-radius:24px 24px 0 0}.xm-header{height:64px;background:linear-gradient(135deg,#65c98b,#ffe19b);display:flex;align-items:center;justify-content:space-between;padding:0 14px;cursor:grab}.xm-title{display:flex;gap:10px;align-items:center}.xm-title small{display:block;color:#3f5d49;font-size:12px}.xm-avatar{width:38px;height:38px;border-radius:50%;display:grid;place-items:center;background:#fff;color:#36a061;font-weight:800;box-shadow:0 4px 14px rgba(0,0,0,.12)}.xm-actions{display:flex;gap:8px}.xm-icon{width:32px;height:32px;border:0;border-radius:50%;background:rgba(255,255,255,.75);font-size:18px;cursor:pointer}.xm-icon:hover{background:rgba(255,255,255,.95)}.xm-tabs{display:flex;gap:6px;padding:8px;background:#fff8e9;overflow-x:auto}.xm-tabs button,.xm-quick button,.xm-input-row button{border:0;border-radius:999px;padding:7px 10px;background:#eef7ed;color:#326346;cursor:pointer}.xm-tabs button.active{background:#54c784;color:#fff}.xm-context{display:flex;gap:8px;flex-wrap:wrap;padding:8px 12px;font-size:12px;color:#6b7c70;border-bottom:1px solid #eef2ed}.xm-body{flex:1;overflow:auto;padding:12px;background:linear-gradient(180deg,#fff,#fffaf0)}.xm-msg{margin-bottom:10px;max-width:86%}.xm-msg p{margin:4px 0 0;padding:10px 12px;border-radius:16px;line-height:1.55;white-space:pre-wrap}.xm-msg.assistant p{background:#f0f8ef;color:#274d32}.xm-msg.user{margin-left:auto;text-align:right}.xm-msg.user p{background:#41cc83;color:#163322}.xm-quick{display:flex;gap:6px;flex-wrap:wrap;margin-top:8px}.xm-quick-main{padding:8px 10px;background:#fff}.xm-input-row{display:flex;gap:8px;padding:10px;background:#fff;border-top:1px solid #eef2ed}.xm-input-row input{flex:1;border:1px solid #d9e8dc;border-radius:999px;padding:0 12px;min-height:38px;outline:none}.xm-input-row button{background:#41cc83;color:#fff;min-width:64px;cursor:pointer}
</style>
