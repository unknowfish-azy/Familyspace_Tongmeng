<template>
  <div class="chat-page">
    <aside class="chat-list card">
      <div class="chat-search-row">
        <el-input v-model="keyword" placeholder="搜索群名 / 群号" clearable />
        <el-button circle type="primary" @click="createDialog = true">＋</el-button>
      </div>
      <div class="group-list">
        <button
          v-for="g in filteredGroups"
          :key="g.id"
          class="group-item"
          :class="{ active: currentGroup?.id === g.id }"
          @click="selectGroup(g)"
        >
          <div class="group-avatar">{{ groupAvatarText(g) }}</div>
          <div class="group-meta">
            <strong>{{ g.groupName }}</strong>
            <span>群号 {{ g.groupCode || g.id }} · {{ g.memberCount || 1 }} 人</span>
          </div>
        </button>
      </div>
    </aside>

    <main class="chat-main card">
      <template v-if="currentGroup">
        <header class="chat-header">
          <div>
            <h2>{{ currentGroup.groupName }}</h2>
            <p>群号：{{ currentGroup.groupCode || currentGroup.id }}　{{ currentGroup.announcement || '暂无群公告' }}</p>
          </div>
          <div class="row">
            <el-button @click="loadCurrent">刷新</el-button>
            <el-button type="warning" plain @click="connectWs">连接实时</el-button>
            <el-button v-if="currentGroup.owner" type="danger" plain @click="dismissGroup">解散</el-button>
            <el-button v-else type="danger" plain @click="leaveGroup">退出</el-button>
          </div>
        </header>

        <section ref="messageBox" class="message-box">
          <div v-for="m in messages" :key="m.id || m.createdAt" class="message-row" :class="{ mine: m.mine }">
            <div class="bubble-avatar">{{ shortName(m.nickname) }}</div>
            <div class="bubble-wrap">
              <div class="bubble-name">{{ m.nickname || ('用户' + m.fromUserId) }} <span>{{ formatTime(m.createdAt) }}</span></div>
              <div class="bubble" :class="m.messageType">
                <template v-if="m.messageType === 'IMAGE'">
                  <img :src="m.mediaUrl" alt="图片消息" />
                  <p v-if="m.content">{{ m.content }}</p>
                </template>
                <template v-else-if="m.messageType === 'FILE'">
                  <a :href="m.mediaUrl" target="_blank">📎 {{ m.content || '查看文件' }}</a>
                </template>
                <template v-else>
                  {{ m.content }}
                </template>
              </div>
            </div>
          </div>
        </section>

        <footer class="composer">
          <div class="tool-row">
            <el-button text @click="appendEmoji('😀')">😀</el-button>
            <el-button text @click="appendEmoji('🌈')">🌈</el-button>
            <el-button text @click="appendEmoji('🎮')">🎮</el-button>
            <input ref="imageInput" type="file" accept="image/png,image/jpeg,image/jpg,image/gif,image/webp,image/bmp" hidden @change="uploadImage" />
            <input ref="fileInput" type="file" hidden @change="uploadFile" />
            <el-button text @click="imageInput?.click()">图片</el-button>
            <el-button text @click="fileInput?.click()">文件</el-button>
          </div>
          <div class="send-row">
            <el-input v-model="text" placeholder="发送消息" @keyup.enter="sendText" />
            <el-button type="primary" @click="sendText">发送</el-button>
          </div>
        </footer>
      </template>

      <div v-else class="empty-chat">
        <h2>选择或创建一个群聊</h2>
        <p>支持文字、表情、图片、文件、历史消息、群成员管理，样式参考 IM 聊天窗口。</p>
        <el-button type="primary" @click="createDialog = true">创建群聊</el-button>
      </div>
    </main>

    <aside class="member-panel card" v-if="currentGroup">
      <h3>群信息</h3>
      <p>群号：<strong>{{ currentGroup.groupCode }}</strong></p>
      <p>人数：{{ members.length }}</p>
      <el-input v-if="currentGroup.owner" v-model="announcementDraft" type="textarea" :rows="3" placeholder="群公告" />
      <el-button v-if="currentGroup.owner" class="mt" size="small" @click="saveAnnouncement">保存公告</el-button>
      <h3 class="mt">邀请成员</h3>
      <div class="row compact-row">
        <el-input v-model="invitePublicId" placeholder="输入 6 位玩家 ID" />
        <el-button @click="inviteMember">邀请</el-button>
      </div>
      <h3 class="mt">成员</h3>
      <div class="member-list">
        <div v-for="m in members" :key="m.userId" class="member-item">
          <div class="bubble-avatar small">{{ shortName(m.nickname) }}</div>
          <div><strong>{{ m.nickname }}</strong><span>ID {{ m.publicId }} · {{ m.owner ? '群主' : m.role }}</span></div>
          <el-button v-if="currentGroup.owner && !m.owner" text type="danger" @click="removeMember(m)">移除</el-button>
        </div>
      </div>
    </aside>

    <el-dialog v-model="createDialog" title="创建群聊" width="min(420px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="群名称">
          <el-input v-model="createForm.groupName" placeholder="例如：FamilySpace 游戏群" />
        </el-form-item>
        <el-form-item label="群公告">
          <el-input v-model="createForm.announcement" type="textarea" :rows="3" placeholder="欢迎语、群规或开黑时间" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" @click="createGroup">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { groupApi, fileApi } from '../api/modules'

const groups = ref([])
const members = ref([])
const messages = ref([])
const currentGroup = ref(null)
const keyword = ref('')
const text = ref('今晚一起玩游戏吗？')
const invitePublicId = ref('')
const announcementDraft = ref('')
const createDialog = ref(false)
const imageInput = ref(null)
const fileInput = ref(null)
const messageBox = ref(null)
let stompClient = null
let subscription = null

const createForm = reactive({ groupName: 'FamilySpace 游戏群', announcement: '欢迎来到家庭游戏群，文明聊天，快乐开黑。' })

const filteredGroups = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return groups.value
  return groups.value.filter(g => String(g.groupName || '').toLowerCase().includes(k) || String(g.groupCode || '').includes(k))
})

function errorMsg(e, fallback = '操作失败') {
  const data = e?.response?.data
  return (typeof data === 'string' ? data : data?.message) || e?.message || fallback
}

async function loadGroups() {
  try {
    const res = await groupApi.list()
    groups.value = res.data || []
    if (!currentGroup.value && groups.value.length) await selectGroup(groups.value[0])
  } catch (e) {
    ElMessage.error(errorMsg(e, '加载群聊失败'))
  }
}

async function selectGroup(group) {
  currentGroup.value = group
  announcementDraft.value = group.announcement || ''
  await loadCurrent()
  await connectWs(false)
}

async function loadCurrent() {
  if (!currentGroup.value) return
  try {
    const detail = await groupApi.detail(currentGroup.value.id)
    currentGroup.value = detail.data.group
    members.value = detail.data.members || []
    announcementDraft.value = currentGroup.value.announcement || ''
    const msgRes = await groupApi.messages(currentGroup.value.id)
    messages.value = msgRes.data || []
    await scrollBottom()
  } catch (e) {
    ElMessage.error(errorMsg(e, '加载群聊详情失败'))
  }
}

async function createGroup() {
  if (!createForm.groupName.trim()) return ElMessage.warning('请输入群名称')
  try {
    const res = await groupApi.create({ ...createForm })
    ElMessage.success('群聊创建成功')
    createDialog.value = false
    await loadGroups()
    await selectGroup(res.data)
  } catch (e) {
    ElMessage.error(errorMsg(e, '创建群聊失败'))
  }
}

async function saveAnnouncement() {
  try {
    const res = await groupApi.update(currentGroup.value.id, { announcement: announcementDraft.value })
    currentGroup.value = res.data.group
    ElMessage.success('群公告已保存')
    await loadGroups()
  } catch (e) {
    ElMessage.error(errorMsg(e, '保存失败'))
  }
}

async function inviteMember() {
  if (!invitePublicId.value.trim()) return ElMessage.warning('请输入玩家 ID')
  try {
    const res = await groupApi.addMemberByPublicId(currentGroup.value.id, invitePublicId.value.trim())
    members.value = res.data.members || []
    invitePublicId.value = ''
    ElMessage.success('已邀请进群')
    await loadGroups()
  } catch (e) {
    ElMessage.error(errorMsg(e, '邀请失败'))
  }
}

async function removeMember(m) {
  try {
    await ElMessageBox.confirm(`确定将 ${m.nickname} 移出群聊吗？`, '移除成员', { type: 'warning' })
    await groupApi.removeMember(currentGroup.value.id, m.userId)
    ElMessage.success('已移除')
    await loadCurrent()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    ElMessage.error(errorMsg(e, '移除失败'))
  }
}

async function leaveGroup() {
  try {
    await ElMessageBox.confirm('确定退出该群聊吗？', '退出群聊', { type: 'warning' })
    await groupApi.leave(currentGroup.value.id)
    currentGroup.value = null
    await loadGroups()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    ElMessage.error(errorMsg(e, '退出失败'))
  }
}

async function dismissGroup() {
  try {
    await ElMessageBox.confirm('确定解散该群聊吗？所有成员将不可再进入。', '解散群聊', { type: 'warning' })
    await groupApi.dismiss(currentGroup.value.id)
    ElMessage.success('群聊已解散')
    currentGroup.value = null
    await loadGroups()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    ElMessage.error(errorMsg(e, '解散失败'))
  }
}

async function sendText() {
  const content = text.value.trim()
  if (!content) return
  await sendMessage({ messageType: 'TEXT', content })
  text.value = ''
}

async function sendMessage(payload) {
  try {
    const res = await groupApi.sendMessage(currentGroup.value.id, payload)
    messages.value.push(res.data)
    await scrollBottom()
  } catch (e) {
    ElMessage.error(errorMsg(e, '发送失败'))
  }
}

async function uploadImage(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (!/^image\/(png|jpe?g|gif|webp|bmp)$/i.test(file.type)) return ElMessage.warning('请选择 png、jpg、jpeg、gif、webp、bmp 图片')
  try {
    const res = await fileApi.upload(file)
    await sendMessage({ messageType: 'IMAGE', content: file.name, mediaUrl: res.data.url })
  } catch (err) {
    ElMessage.error(errorMsg(err, '图片上传失败'))
  }
}

async function uploadFile(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  try {
    const res = await fileApi.upload(file)
    await sendMessage({ messageType: 'FILE', content: file.name, mediaUrl: res.data.url })
  } catch (err) {
    ElMessage.error(errorMsg(err, '文件上传失败'))
  }
}

async function connectWs(showSuccess = true) {
  if (!currentGroup.value) return
  try {
    const SockJSModule = await import('sockjs-client')
    const StompModule = await import('@stomp/stompjs')
    const SockJS = SockJSModule.default
    const Client = StompModule.Client
    if (subscription) subscription.unsubscribe()
    if (!stompClient) {
      stompClient = new Client({ webSocketFactory: () => new SockJS('/ws'), reconnectDelay: 3000 })
      stompClient.activate()
    }
    const doSubscribe = () => {
      subscription = stompClient.subscribe(`/topic/groups/${currentGroup.value.id}`, async () => {
        await loadCurrent()
      })
      if (showSuccess) ElMessage.success('实时群聊已连接')
    }
    if (stompClient.connected) doSubscribe()
    else stompClient.onConnect = doSubscribe
  } catch (e) {
    if (showSuccess) ElMessage.warning('实时连接失败，当前仍可使用普通发送/刷新')
  }
}

function appendEmoji(emoji) { text.value += emoji }
function groupAvatarText(g) { return (g.groupName || '群').slice(0, 1) }
function shortName(name) { return (name || '用户').slice(0, 1) }
function formatTime(t) { return t ? String(t).replace('T', ' ').slice(5, 16) : '' }
async function scrollBottom() { await nextTick(); if (messageBox.value) messageBox.value.scrollTop = messageBox.value.scrollHeight }

onMounted(loadGroups)
</script>

<style scoped>
.chat-page{height:calc(100vh - 56px);display:grid;grid-template-columns:310px minmax(480px,1fr) 300px;gap:16px;max-width:1400px;margin:0 auto}.chat-list,.chat-main,.member-panel{height:100%;min-height:0}.chat-search-row{display:flex;gap:10px}.group-list{margin-top:16px;display:flex;flex-direction:column;gap:10px;overflow:auto;max-height:calc(100% - 64px)}.group-item{border:0;background:rgba(255,255,255,.65);border-radius:20px;padding:12px;display:flex;align-items:center;gap:12px;text-align:left;cursor:pointer}.group-item.active{background:#fff0c2;box-shadow:0 8px 18px rgba(180,130,70,.14)}.group-avatar,.bubble-avatar{width:46px;height:46px;border-radius:16px;background:linear-gradient(135deg,#ffd66b,#ff9f9f);display:grid;place-items:center;font-weight:800;color:#6a3f2d;flex:0 0 auto}.group-meta strong{display:block}.group-meta span{font-size:12px;color:#8d7260}.chat-main{display:flex;flex-direction:column;padding:0;overflow:hidden}.chat-header{padding:20px 22px;border-bottom:1px solid rgba(150,130,110,.14);display:flex;justify-content:space-between;gap:14px;align-items:flex-start}.chat-header h2{margin:0 0 6px}.chat-header p{margin:0;color:#8d7260}.message-box{flex:1;overflow:auto;padding:22px;background:linear-gradient(180deg,rgba(255,255,255,.42),rgba(255,245,235,.34))}.message-row{display:flex;gap:10px;margin-bottom:18px;max-width:78%}.message-row.mine{margin-left:auto;flex-direction:row-reverse}.bubble-wrap{min-width:0}.bubble-name{font-size:12px;color:#8d7260;margin:0 0 5px 4px}.bubble-name span{margin-left:8px;color:#b7a59a}.bubble{padding:12px 14px;border-radius:18px;background:#fff;box-shadow:0 8px 18px rgba(150,120,90,.1);line-height:1.55;word-break:break-word}.mine .bubble{background:#95ec69}.bubble.IMAGE{background:#fff}.bubble img{display:block;max-width:260px;max-height:220px;border-radius:14px;object-fit:cover}.bubble.FILE a{color:#3b82f6}.composer{border-top:1px solid rgba(150,130,110,.14);padding:12px 16px 16px}.tool-row{display:flex;gap:6px;margin-bottom:8px}.send-row{display:flex;gap:10px}.empty-chat{height:100%;display:grid;place-items:center;text-align:center;color:#8d7260;padding:30px}.member-panel{overflow:auto}.member-list{display:flex;flex-direction:column;gap:10px}.member-item{display:grid;grid-template-columns:36px 1fr auto;align-items:center;gap:10px;padding:10px;border-radius:16px;background:rgba(255,250,240,.9)}.member-item span{display:block;font-size:12px;color:#8d7260}.bubble-avatar.small{width:36px;height:36px;border-radius:12px}.compact-row{gap:8px}.compact-row .el-input{flex:1}@media(max-width:1100px){.chat-page{height:auto;grid-template-columns:1fr}.chat-list,.chat-main,.member-panel{height:auto}.message-box{min-height:420px}.message-row{max-width:92%}.bubble img{max-width:100%}}
</style>
