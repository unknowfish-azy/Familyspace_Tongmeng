<template>
  <div class="game-chat-panel">
    <!-- 浮动消息显示区 -->
    <transition-group name="float-msg" tag="div" class="float-messages">
      <div v-for="msg in floatingMessages" :key="msg.id" class="float-bubble"
           :class="{ mine: msg.mine }" :style="{ bottom: msg.offset + 'px' }">
        <span class="msg-nick">{{ msg.nickname }}</span>
        <span class="msg-text">{{ msg.text }}</span>
      </div>
    </transition-group>

    <!-- 快捷消息栏 -->
    <div class="quick-bar" v-if="showPanel">
      <div class="quick-section">
        <div class="section-label">快捷消息</div>
        <div class="quick-items">
          <button v-for="msg in quickMessages" :key="msg" class="quick-btn" @click="sendQuick(msg)">{{ msg }}</button>
        </div>
      </div>
      <div class="quick-section">
        <div class="section-label">表情</div>
        <div class="quick-items emoji-row">
          <button v-for="e in emojis" :key="e" class="quick-btn emoji-btn" @click="sendQuick(e)">{{ e }}</button>
        </div>
      </div>
      <div class="custom-input">
        <input v-model="customMsg" @keyup.enter="sendCustom" placeholder="输入消息..." maxlength="50" />
        <button class="send-btn" @click="sendCustom" :disabled="!customMsg.trim()">发送</button>
      </div>
    </div>

    <!-- 切换按钮 -->
    <button class="toggle-btn" @click="showPanel = !showPanel" :title="showPanel ? '收起' : '聊天'">
      <span v-if="!showPanel">💬</span>
      <span v-else>✕</span>
    </button>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { gameApi } from '../api/modules'

const props = defineProps({
  roomId: { type: [Number, String], required: true }
})

const showPanel = ref(false)
const customMsg = ref('')
const floatingMessages = ref([])
let msgIdCounter = 0

const quickMessages = [
  '你好！', '厉害！', '加油！', '等等我',
  '再来一局', 'GG', '不错不错', '哈哈',
  '没问题', '收到', '快点呀', '服了'
]

const emojis = ['👍', '😂', '😭', '🎉', '💪', '🤔', '😎', '🔥', '❤️', '👏', '🤝', '😤']

let pollTimer = null
let lastActionId = 0

async function pollQuickChat() {
  try {
    const res = await gameApi.actions(props.roomId)
    if (!res?.success || !res.data) return
    const chats = res.data.filter(a => a.actionType === 'QUICK_CHAT' && a.id > lastActionId)
    for (const chat of chats) {
      lastActionId = Math.max(lastActionId, chat.id)
      const text = chat.actionPayload || ''
      const nickname = '玩家' + (chat.userId || '?')
      addFloatingMessage(text, nickname, false)
    }
  } catch { /* ignore */ }
}

function addFloatingMessage(text, nickname, mine) {
  const id = ++msgIdCounter
  const offset = floatingMessages.value.length * 50
  floatingMessages.value.push({ id, text, nickname, mine, offset })
  setTimeout(() => {
    floatingMessages.value = floatingMessages.value.filter(m => m.id !== id)
  }, 3500)
}

async function sendQuick(msg) {
  try {
    await gameApi.action(props.roomId, { actionType: 'QUICK_CHAT', payloadJson: msg })
    addFloatingMessage(msg, '我', true)
    customMsg.value = ''
  } catch { /* ignore */ }
}

function sendCustom() {
  const msg = customMsg.value.trim()
  if (!msg) return
  sendQuick(msg)
}

onMounted(() => {
  pollTimer = setInterval(pollQuickChat, 3000)
})

onBeforeUnmount(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.game-chat-panel {
  position: relative;
}

.toggle-btn {
  position: fixed;
  bottom: 80px;
  right: 20px;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: none;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  font-size: 20px;
  cursor: pointer;
  box-shadow: 0 3px 12px rgba(102,126,234,.4);
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform .2s;
}
.toggle-btn:hover { transform: scale(1.1); }

.quick-bar {
  position: fixed;
  bottom: 130px;
  right: 20px;
  width: 320px;
  max-height: 360px;
  background: rgba(255,255,255,.96);
  backdrop-filter: blur(12px);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0,0,0,.15);
  padding: 14px;
  z-index: 99;
  overflow-y: auto;
}

.section-label {
  font-size: 12px;
  color: #999;
  margin-bottom: 6px;
  font-weight: 600;
}

.quick-items {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}

.quick-btn {
  padding: 5px 12px;
  border-radius: 16px;
  border: 1px solid #e8e8e8;
  background: #f8f8f8;
  font-size: 13px;
  cursor: pointer;
  transition: all .15s;
  white-space: nowrap;
}
.quick-btn:hover {
  background: #667eea;
  color: #fff;
  border-color: #667eea;
}

.emoji-btn {
  font-size: 20px;
  padding: 4px 8px;
  border: none;
  background: transparent;
}
.emoji-btn:hover {
  background: #f0f0f0;
  transform: scale(1.2);
}

.custom-input {
  display: flex;
  gap: 8px;
}
.custom-input input {
  flex: 1;
  border: 1px solid #e0e0e0;
  border-radius: 20px;
  padding: 6px 14px;
  font-size: 13px;
  outline: none;
}
.custom-input input:focus { border-color: #667eea; }

.send-btn {
  padding: 6px 16px;
  border-radius: 20px;
  border: none;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  font-size: 13px;
  cursor: pointer;
}
.send-btn:disabled { opacity: .5; cursor: not-allowed; }

/* 浮动消息 */
.float-messages {
  position: fixed;
  bottom: 180px;
  right: 20px;
  z-index: 98;
  pointer-events: none;
}

.float-bubble {
  background: rgba(255,255,255,.92);
  border-radius: 12px;
  padding: 6px 14px;
  margin-bottom: 6px;
  box-shadow: 0 2px 8px rgba(0,0,0,.1);
  animation: floatIn .3s ease;
  max-width: 240px;
}
.float-bubble.mine {
  background: linear-gradient(135deg, #667eea22, #764ba222);
  margin-left: auto;
}

.msg-nick {
  font-size: 11px;
  color: #999;
  margin-right: 6px;
}
.msg-text {
  font-size: 14px;
  color: #333;
}

.float-msg-enter-active { animation: floatIn .3s ease; }
.float-msg-leave-active { animation: floatOut .3s ease; }

@keyframes floatIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes floatOut {
  from { opacity: 1; }
  to { opacity: 0; transform: translateY(-10px); }
}

@media (max-width: 760px) {
  .quick-bar {
    right: 10px;
    left: 10px;
    width: auto;
    bottom: 120px;
  }
  .toggle-btn {
    bottom: 70px;
    right: 10px;
  }
}
</style>
