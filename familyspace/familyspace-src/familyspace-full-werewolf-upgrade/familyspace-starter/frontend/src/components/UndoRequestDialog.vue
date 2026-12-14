<template>
  <!-- 收到悔棋请求弹窗 -->
  <el-dialog v-model="visible" title="悔棋请求" width="340px" :close-on-click-modal="false" :show-close="false" center>
    <div class="undo-content">
      <div class="undo-icon">♟️</div>
      <div class="undo-text">
        <strong>{{ fromNickname }}</strong> 请求悔棋 {{ steps }} 步
      </div>
      <div class="undo-hint">是否同意对方悔棋？</div>
    </div>
    <template #footer>
      <el-button @click="respond(false)" :disabled="responding">拒绝</el-button>
      <el-button type="primary" @click="respond(true)" :loading="responding">同意</el-button>
    </template>
  </el-dialog>

  <!-- 发起悔棋请求弹窗 -->
  <el-dialog v-model="showRequest" title="请求悔棋" width="320px" center>
    <div class="undo-content">
      <div class="undo-icon">🤔</div>
      <div class="undo-hint">确定要向对方请求悔棋吗？</div>
    </div>
    <template #footer>
      <el-button @click="showRequest = false">取消</el-button>
      <el-button type="primary" @click="sendRequest" :loading="sending">确定请求</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { gameApi } from '../api/modules'
import { ElMessage } from 'element-plus'

const props = defineProps({
  roomId: { type: [Number, String], required: true },
  gameCode: { type: String, default: '' }
})

const emit = defineEmits(['undo-accepted', 'undo-rejected'])

// 收到请求
const visible = ref(false)
const fromNickname = ref('')
const fromUserId = ref(null)
const steps = ref(1)
const responding = ref(false)

// 发起请求
const showRequest = ref(false)
const sending = ref(false)
const targetUserId = ref(null)

let pollTimer = null
let lastActionId = 0

async function pollUndoRequests() {
  try {
    const res = await gameApi.actions(props.roomId)
    if (!res?.success || !res.data) return
    const undos = res.data.filter(a =>
      (a.actionType === 'UNDO_REQUEST') && a.id > lastActionId
    )
    for (const u of undos) {
      lastActionId = Math.max(lastActionId, u.id)
      // payload格式: fromUserId:targetUserId:steps
      const parts = (u.actionPayload || '').split(':')
      const fromId = parseInt(parts[0])
      const toId = parseInt(parts[1])
      const s = parseInt(parts[2]) || 1
      // 只处理发给当前用户的请求
      // 需要通过auth store获取当前用户ID
      fromUserId.value = fromId
      fromNickname.value = '玩家' + fromId
      steps.value = s
      visible.value = true
    }
    // 处理同意/拒绝结果
    const responses = res.data.filter(a =>
      (a.actionType === 'UNDO_ACCEPT' || a.actionType === 'UNDO_REJECT') && a.id > lastActionId
    )
    for (const r of responses) {
      lastActionId = Math.max(lastActionId, r.id)
      if (r.actionType === 'UNDO_ACCEPT') {
        ElMessage.success('对方同意了悔棋')
        emit('undo-accepted')
      } else {
        ElMessage.warning('对方拒绝了悔棋')
        emit('undo-rejected')
      }
    }
  } catch { /* ignore */ }
}

async function respond(accept) {
  responding.value = true
  try {
    await gameApi.undoRespond(props.roomId, { requestId: fromUserId.value, accept })
    visible.value = false
    if (accept) {
      ElMessage.success('已同意悔棋')
      emit('undo-accepted')
    } else {
      ElMessage.info('已拒绝悔棋')
    }
  } catch (e) {
    ElMessage.error('操作失败')
  } finally {
    responding.value = false
  }
}

function openRequest(targetId) {
  targetUserId.value = targetId
  showRequest.value = true
}

async function sendRequest() {
  sending.value = true
  try {
    await gameApi.undoRequest(props.roomId, { targetUserId: targetUserId.value, steps: 1 })
    showRequest.value = false
    ElMessage.success('悔棋请求已发送，等待对方回应...')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '请求失败')
  } finally {
    sending.value = false
  }
}

defineExpose({ openRequest })

onMounted(() => {
  pollTimer = setInterval(pollUndoRequests, 2000)
})

onBeforeUnmount(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.undo-content {
  text-align: center;
  padding: 10px 0;
}
.undo-icon {
  font-size: 48px;
  margin-bottom: 12px;
}
.undo-text {
  font-size: 16px;
  margin-bottom: 8px;
}
.undo-hint {
  font-size: 13px;
  color: #999;
}
</style>
