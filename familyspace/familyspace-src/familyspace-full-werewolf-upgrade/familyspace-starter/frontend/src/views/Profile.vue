<template>
  <div class="page">
    <section class="hero">
      <h1>👤 个人中心</h1>
      <p>管理你的个人资料、装扮和游戏空间。修改后点击保存，永久生效。</p>
    </section>

    <section class="card mt">
      <el-alert class="mb" type="success" :closable="false" show-icon :title="`你的玩家 ID：${auth.user?.publicId || '加载中'}，其他玩家可用此 ID 搜索并添加你。`" />

      <el-tabs v-model="activeTab">
        <!-- 基本资料 -->
        <el-tab-pane label="基本资料" name="basic">
          <el-form label-position="top">
            <el-form-item label="头像上传">
              <div class="row">
                <el-avatar :size="72" :src="form.avatarUrl" :style="frameStyle">{{ form.nickname?.[0] || 'F' }}</el-avatar>
                <input type="file" accept="image/png,image/jpeg,image/jpg,image/gif,image/webp,image/bmp" @change="onFileChange" />
              </div>
              <small>支持 png、jpg、jpeg、gif、webp、bmp，建议小于 2MB。</small>
            </el-form-item>
            <el-form-item label="昵称"><el-input v-model="form.nickname" maxlength="80" show-word-limit placeholder="例如：𝓓𝓻𝓮𝓪𝓶✨" /></el-form-item>
            <el-form-item label="头像 URL"><el-input v-model="form.avatarUrl" /></el-form-item>
            <el-form-item label="性别"><el-radio-group v-model="form.gender"><el-radio label="男">男</el-radio><el-radio label="女">女</el-radio><el-radio label="保密">保密</el-radio></el-radio-group></el-form-item>
            <el-form-item label="生日"><el-date-picker v-model="form.birthday" value-format="YYYY-MM-DD" /></el-form-item>
            <el-form-item label="家庭角色"><el-select v-model="form.familyRole" class="role-select"><el-option label="爸爸" value="爸爸" /><el-option label="妈妈" value="妈妈" /><el-option label="孩子" value="孩子" /><el-option label="爷爷" value="爷爷" /><el-option label="奶奶" value="奶奶" /><el-option label="朋友" value="朋友" /></el-select></el-form-item>
            <el-form-item label="个人简介"><el-input v-model="form.bio" type="textarea" :rows="4" maxlength="500" show-word-limit /></el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 装扮中心 -->
        <el-tab-pane label="🎨 装扮中心" name="decoration">
          <div class="deco-section">
            <h3>主题色</h3>
            <div class="color-options">
              <div v-for="c in themeColors" :key="c.value" class="color-item" :class="{ active: form.themeColor === c.value }" :style="{ background: c.color }" @click="form.themeColor = c.value">
                <span v-if="form.themeColor === c.value">✓</span>
              </div>
            </div>
          </div>

          <div class="deco-section">
            <h3>头像框</h3>
            <div class="frame-options">
              <div v-for="f in frameStyles" :key="f.value" class="frame-item" :class="{ active: form.frameStyle === f.value }" @click="form.frameStyle = f.value">
                <el-avatar :size="56" :src="form.avatarUrl" :style="f.preview">{{ form.nickname?.[0] || 'F' }}</el-avatar>
                <span>{{ f.label }}</span>
              </div>
            </div>
          </div>

          <div class="deco-section">
            <h3>徽章</h3>
            <div class="badge-options">
              <div v-for="b in badgeOptions" :key="b.value" class="badge-item" :class="{ active: form.badge === b.value }" @click="form.badge = b.value">
                <span class="badge-icon">{{ b.icon }}</span>
                <span>{{ b.label }}</span>
              </div>
            </div>
          </div>

          <div class="preview-section">
            <h3>预览效果</h3>
            <div class="preview-card" :style="{ borderColor: currentThemeColor }">
              <el-avatar :size="80" :src="form.avatarUrl" :style="frameStyle">{{ form.nickname?.[0] || 'F' }}</el-avatar>
              <div>
                <strong>{{ form.nickname || '未设置昵称' }}</strong>
                <span v-if="form.badge" class="preview-badge">{{ currentBadgeIcon }}</span>
                <p>{{ form.bio || '这个人很懒，什么都没写~' }}</p>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <!-- 游戏空间 -->
        <el-tab-pane label="🎮 我的游戏空间" name="space">
          <div class="space-info">
            <p>你的私人游戏空间：只有你自己可以看到和进入。创建房间时勾选"私人空间"即可。</p>
            <p>活跃房间数：<strong>{{ myRoomCount }}</strong> / 5</p>
          </div>
          <div class="space-rooms">
            <div v-for="room in myRooms" :key="room.id" class="space-room-card">
              <div>
                <strong>{{ displayRoomName(room) }}</strong>
                <el-tag size="small" :type="statusType(room.status)">{{ statusName(room.status) }}</el-tag>
                <el-tag v-if="room.isPrivate" size="small" type="warning">🔒 私人</el-tag>
              </div>
              <small>房间号：{{ room.roomCode }} · {{ gameName(room.gameCode) }}</small>
            </div>
            <el-empty v-if="!myRooms.length" description="暂无游戏房间" />
          </div>
        </el-tab-pane>
      </el-tabs>

      <div class="save-bar mt">
        <el-button type="primary" size="large" :loading="saving" @click="save">💾 保存所有修改</el-button>
        <el-tag v-if="saved" type="success">已保存 ✓</el-tag>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { userApi, gameApi, fileApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'
import { displayRoomName, gameName, normalizeGameCode } from '../config/gameConfig'

const auth = useAuthStore()
const activeTab = ref('basic')
const saving = ref(false)
const saved = ref(false)
const myRooms = ref([])
const myRoomCount = ref(0)

const form = reactive({
  nickname: '', avatarUrl: '', gender: '', birthday: '', bio: '', familyRole: '朋友',
  themeColor: '', frameStyle: '', badge: ''
})

const themeColors = [
  { value: 'pink', color: '#ff6b9d', label: '粉色' },
  { value: 'blue', color: '#667eea', label: '蓝色' },
  { value: 'green', color: '#51cf66', label: '绿色' },
  { value: 'purple', color: '#9775fa', label: '紫色' },
  { value: 'orange', color: '#ff922b', label: '橙色' },
  { value: 'red', color: '#ff6b6b', label: '红色' }
]

const frameStyles = [
  { value: '', label: '无边框', preview: {} },
  { value: 'gold', label: '金色', preview: { border: '3px solid #ffd700', borderRadius: '50%' } },
  { value: 'silver', label: '银色', preview: { border: '3px solid #c0c0c0', borderRadius: '50%' } },
  { value: 'rainbow', label: '彩虹', preview: { border: '3px solid transparent', borderRadius: '50%', background: 'linear-gradient(#fff,#fff) padding-box, linear-gradient(135deg,#ff6b6b,#ffd700,#51cf66,#667eea,#9775fa) border-box' } }
]

const badgeOptions = [
  { value: '', icon: '', label: '无徽章' },
  { value: 'star', icon: '⭐', label: '星星' },
  { value: 'crown', icon: '👑', label: '皇冠' },
  { value: 'fire', icon: '🔥', label: '火焰' },
  { value: 'heart', icon: '❤️', label: '爱心' },
  { value: 'trophy', icon: '🏆', label: '奖杯' }
]

const currentThemeColor = computed(() => themeColors.find(c => c.value === form.themeColor)?.color || '#667eea')
const currentBadgeIcon = computed(() => badgeOptions.find(b => b.value === form.badge)?.icon || '')
const frameStyle = computed(() => {
  const f = frameStyles.find(s => s.value === form.frameStyle)
  return f?.preview || {}
})

async function load() {
  await auth.loadMe()
  Object.assign(form, auth.user?.profile || {})
  // 加载我的房间
  try {
    const roomsRes = await gameApi.myRooms()
    myRooms.value = roomsRes?.data || []
    const countRes = await gameApi.myRoomCount()
    myRoomCount.value = countRes?.data || 0
  } catch { /* ignore */ }
}

async function onFileChange(e) {
  const file = e.target.files?.[0]
  if (!file) return
  if (!/^image\/(png|jpe?g|gif|webp|bmp)$/i.test(file.type)) { ElMessage.error('只能上传图片格式'); return }
  if (file.size > 2 * 1024 * 1024) { ElMessage.error('头像建议小于 2MB'); return }
  try {
    const res = await fileApi.upload(file)
    form.avatarUrl = res.data.url
    ElMessage.success('头像已上传，点击保存后生效')
  } catch { ElMessage.error('头像上传失败') }
}

async function save() {
  saving.value = true
  try {
    await userApi.updateProfile({
      nickname: form.nickname,
      avatarUrl: form.avatarUrl,
      gender: form.gender,
      birthday: form.birthday,
      bio: form.bio,
      familyRole: form.familyRole,
      themeColor: form.themeColor,
      frameStyle: form.frameStyle,
      badge: form.badge
    })
    await auth.loadMe()
    saved.value = true
    ElMessage.success('✨ 所有修改已保存，永久生效！')
    setTimeout(() => { saved.value = false }, 3000)
  } catch (e) {
    ElMessage.error('保存失败，请重试')
  } finally {
    saving.value = false
  }
}

function statusName(s) { return { WAITING: '等待中', PLAYING: '游戏中', FINISHED: '已结束' }[s] || s }
function statusType(s) { return { WAITING: 'info', PLAYING: 'success', FINISHED: 'warning' }[s] || 'info' }

onMounted(load)
</script>

<style scoped>
.deco-section { margin-bottom: 24px; }
.deco-section h3 { margin-bottom: 12px; font-size: 16px; }
.color-options { display: flex; gap: 12px; flex-wrap: wrap; }
.color-item {
  width: 44px; height: 44px; border-radius: 50%; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-weight: bold; font-size: 18px;
  border: 3px solid transparent; transition: all .2s;
}
.color-item.active { border-color: #333; transform: scale(1.15); }

.frame-options { display: flex; gap: 16px; flex-wrap: wrap; }
.frame-item {
  display: flex; flex-direction: column; align-items: center; gap: 6px;
  padding: 12px; border-radius: 12px; cursor: pointer; transition: all .2s;
  border: 2px solid transparent;
}
.frame-item.active { border-color: #667eea; background: #f0f2ff; }
.frame-item span { font-size: 13px; color: #666; }

.badge-options { display: flex; gap: 12px; flex-wrap: wrap; }
.badge-item {
  display: flex; align-items: center; gap: 6px; padding: 8px 16px;
  border-radius: 20px; cursor: pointer; transition: all .2s;
  border: 1px solid #e8e8e8; background: #fafafa;
}
.badge-item.active { border-color: #667eea; background: #f0f2ff; }
.badge-icon { font-size: 20px; }

.preview-section { margin-top: 24px; }
.preview-card {
  display: flex; gap: 16px; align-items: center;
  padding: 20px; border-radius: 16px; border: 2px solid #667eea;
  background: linear-gradient(135deg, #fff5f5, #f0f2ff);
}
.preview-card strong { font-size: 18px; display: block; }
.preview-card p { color: #888; margin-top: 4px; }
.preview-badge { font-size: 20px; margin-left: 6px; }

.space-info { margin-bottom: 16px; color: #666; }
.space-rooms { display: grid; gap: 12px; }
.space-room-card {
  padding: 14px; border-radius: 12px; background: #fafafa;
  border: 1px solid #e8e8e8;
}
.space-room-card div { display: flex; gap: 8px; align-items: center; }
.space-room-card small { color: #999; }

.save-bar { display: flex; align-items: center; gap: 12px; padding-top: 16px; border-top: 1px solid #f0f0f0; }
.role-select { width: 180px; }

@media (max-width: 760px) {
  .preview-card { flex-direction: column; text-align: center; }
  .preview-card .el-avatar { margin: 0 auto; }
  .save-bar { flex-direction: column; }
  .save-bar .el-button { width: 100%; }
  .role-select { width: 100%; }
  .space-room-card div { flex-wrap: wrap; }
}
</style>
