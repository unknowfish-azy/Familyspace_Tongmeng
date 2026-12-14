<template>
  <div class="page">
    <section class="hero">
      <h1>今天家里有什么新鲜事？</h1>
      <p>发布照片、视频和心情，把家庭日常变成温暖的时间胶囊。</p>
      <div class="row mt">
        <el-button type="success" round @click="openXiaoMeng">启动小梦 AI 助手</el-button>
        <span class="muted">关闭悬浮窗后，可回到首页重新启动小梦。</span>
      </div>
    </section>

    <section class="card mt">
      <h3 class="soft-title">发一条空间动态</h3>
      <el-input v-model="content" type="textarea" :rows="4" placeholder="写点开心的、可爱的、天马行空的事情吧..." />
      <div class="row mt">
        <el-select v-model="visibility" class="visibility-select">
          <el-option label="好友可见" value="FRIENDS" />
          <el-option label="公开" value="PUBLIC" />
          <el-option label="仅自己" value="PRIVATE" />
        </el-select>
        <el-button type="primary" @click="createPost">发布</el-button>
      </div>
    </section>

    <section class="card mt">
      <h3 class="soft-title">家庭朋友圈</h3>
      <div class="post" v-for="post in posts" :key="post.id">
        <div class="row"><strong>{{ post.nickname || '用户' }} (ID: {{ post.publicId ? post.publicId : String(post.userId).padStart(6, '0') }})</strong><span>{{ post.createdAt }}</span></div>
        <p>{{ post.content }}</p>
        <div class="row">
          <el-button size="small" @click="like(post.id)">点赞</el-button>
          <el-button v-if="canDelete(post)" size="small" type="danger" @click="remove(post.id)">删除</el-button>
        </div>
      </div>
    </section>

    <!-- 家庭影院 -->
    <section class="card mt">
      <div class="cinema-header">
        <h3 class="soft-title">🎬 家庭影院</h3>
        <el-button type="primary" size="small" @click="openCinemaForm">+ 分享影片</el-button>
      </div>
      <p class="cinema-desc">上传本地视频或分享链接，和家人一起看电影、追剧、看短视频。</p>

      <!-- 视频目录（横向滚动） -->
      <div v-if="cinemaList.length" class="cinema-directory">
        <div
          v-for="item in cinemaList"
          :key="'dir-' + item.id"
          class="cinema-dir-item"
          :class="{ active: currentVideo?.id === item.id }"
          @click="selectVideo(item)"
        >
          <div class="cinema-dir-cover">
            <video v-if="item.videoUrl" :src="item.videoUrl" preload="metadata" class="cinema-dir-thumb" />
            <span v-else class="cinema-dir-icon">🎬</span>
            <span v-if="item.videoUrl" class="cinema-dir-play">▶</span>
          </div>
          <span class="cinema-dir-title">{{ item.title }}</span>
          <el-tag size="small" :type="cinemaTagType(item.type)">{{ item.type }}</el-tag>
        </div>
      </div>

      <!-- 当前播放视频 -->
      <div v-if="currentVideo" class="cinema-player-section">
        <div v-if="currentVideo.videoUrl" class="cinema-video-wrap">
          <video
            ref="playerRef"
            :src="currentVideo.videoUrl"
            controls
            class="cinema-video"
          />
        </div>
        <div class="cinema-player-info">
          <div class="cinema-card-header">
            <div>
              <strong class="cinema-title">{{ currentVideo.title }}</strong>
              <el-tag size="small" :type="cinemaTagType(currentVideo.type)">{{ currentVideo.type }}</el-tag>
            </div>
            <el-button size="small" type="danger" text @click="removeCinema(currentVideo.id)">删除</el-button>
          </div>
          <el-rate v-if="currentVideo.rating" :model-value="currentVideo.rating" disabled allow-half size="small" />
          <p v-if="currentVideo.note" class="cinema-note">{{ currentVideo.note }}</p>
          <div class="cinema-meta">
            <span>{{ currentVideo.user }}</span>
            <span>{{ currentVideo.time }}</span>
            <a v-if="currentVideo.link" :href="currentVideo.link" target="_blank" class="cinema-link">{{ linkPlatform(currentVideo.link) }} 观看</a>
          </div>
        </div>
      </div>

      <!-- 全部影片列表 -->
      <div v-if="cinemaList.length > 1" class="cinema-list-toggle" @click="showCinemaList = !showCinemaList">
        {{ showCinemaList ? '收起列表 ▲' : '展开全部影片 ▼' }} （{{ cinemaList.length }} 部）
      </div>
      <div v-if="showCinemaList" class="cinema-list">
        <div v-for="item in cinemaList" :key="item.id" class="cinema-card" :class="{ 'cinema-card-active': currentVideo?.id === item.id }" @click="selectVideo(item)">
          <div class="cinema-card-header">
            <div>
              <strong class="cinema-title">{{ item.title }}</strong>
              <el-tag size="small" :type="cinemaTagType(item.type)">{{ item.type }}</el-tag>
              <el-tag v-if="item.videoUrl" size="small" type="success">📹</el-tag>
            </div>
            <el-button size="small" type="danger" text @click.stop="removeCinema(item.id)">删除</el-button>
          </div>
          <el-rate v-if="item.rating" :model-value="item.rating" disabled allow-half size="small" />
          <p v-if="item.note" class="cinema-note">{{ item.note }}</p>
          <div class="cinema-meta">
            <span>{{ item.user }}</span>
            <span>{{ item.time }}</span>
          </div>
        </div>
      </div>
      <el-empty v-if="!cinemaList.length" description="还没有推荐，快来分享第一部影片吧！" />
    </section>

    <!-- 分享影片对话框 -->
    <el-dialog v-model="showCinemaForm" title="🎬 分享影片" width="min(480px, 92vw)" :show-close="true" @close="resetCinemaForm">
      <el-form label-position="top">
        <el-form-item label="影片名称">
          <el-input v-model="cinemaForm.title" placeholder="例如：龙猫、流浪地球、甄嬛传..." />
        </el-form-item>

        <el-form-item label="类型与评分">
          <div class="row">
            <el-select v-model="cinemaForm.type" style="width: 120px">
              <el-option label="电影" value="电影" />
              <el-option label="电视剧" value="电视剧" />
              <el-option label="动画" value="动画" />
              <el-option label="综艺" value="综艺" />
              <el-option label="纪录片" value="纪录片" />
              <el-option label="短视频" value="短视频" />
            </el-select>
            <el-rate v-model="cinemaForm.rating" allow-half />
          </div>
        </el-form-item>

        <!-- 视频上传区域 -->
        <el-form-item label="上传本地视频（可选）">
          <div class="video-upload-area" @click="triggerVideoInput" @dragover.prevent @drop.prevent="onVideoDrop" @paste="onVideoPaste">
            <input ref="videoInputRef" type="file" accept="video/*" style="display:none" @change="onVideoSelected" />
            <div v-if="!cinemaForm.videoUrl && !uploading" class="upload-placeholder">
              <span class="upload-icon">📹</span>
              <p>点击选择、拖拽或 Ctrl+V 粘贴视频</p>
              <small>支持 mp4、mov、avi、webm 等格式，最大 100MB</small>
            </div>
            <div v-if="uploading" class="upload-progress">
              <el-progress :percentage="uploadPercent" :stroke-width="12" />
              <p>上传中... {{ uploadPercent }}%</p>
            </div>
            <div v-if="cinemaForm.videoUrl && !uploading" class="upload-preview">
              <video :src="cinemaForm.videoUrl" class="preview-video" preload="metadata" />
              <div class="preview-actions">
                <el-button size="small" type="danger" @click.stop="removeVideo">移除视频</el-button>
              </div>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="观看链接（可选）">
          <el-input v-model="cinemaForm.link" placeholder="抖音、B站、爱奇艺等链接，例如 https://v.douyin.com/..." />
          <small class="form-tip">支持抖音、B站、优酷、爱奇艺等平台分享链接</small>
        </el-form-item>

        <el-form-item label="推荐理由">
          <el-input v-model="cinemaForm.note" type="textarea" :rows="3" placeholder="这部电影好看在哪里？适合什么心情看？" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCinemaForm = false">取消</el-button>
        <el-button type="success" :loading="uploading" @click="addCinema">确认分享</el-button>
      </template>
    </el-dialog>

    <!-- 家庭阅读 -->
    <section class="card mt">
      <div class="cinema-header">
        <h3 class="soft-title">📚 家庭阅读</h3>
        <el-button type="primary" size="small" @click="openReadingForm">+ 推荐书籍</el-button>
      </div>
      <p class="cinema-desc">上传本地文件或分享链接，和家人一起享受阅读的乐趣。</p>

      <!-- 书籍列表 -->
      <div class="cinema-list">
        <div v-for="item in readingList" :key="item.id" class="cinema-card reading-card">
          <div class="cinema-card-header">
            <div>
              <strong class="cinema-title">{{ item.title }}</strong>
              <el-tag size="small" :type="readingTagType(item.category)">{{ item.category }}</el-tag>
              <el-tag v-if="item.author" size="small" type="info">{{ item.author }}</el-tag>
            </div>
            <el-button size="small" type="danger" text @click="removeReading(item.id)">删除</el-button>
          </div>
          <el-rate v-if="item.rating" :model-value="item.rating" disabled allow-half size="small" />
          <div v-if="item.progress > 0" class="reading-progress">
            <span>阅读进度</span>
            <el-progress :percentage="item.progress" :stroke-width="8" :color="progressColor(item.progress)" />
          </div>
          <p v-if="item.note" class="cinema-note">{{ item.note }}</p>
          <div class="reading-actions">
            <button v-if="item.fileUrl" class="reading-btn primary" @click="openPreview(item)">📖 开始阅读</button>
            <a v-if="item.link" :href="item.link" target="_blank" class="reading-btn">🔗 在线阅读</a>
            <a v-if="item.fileUrl" :href="item.fileUrl" :download="item.fileName" class="reading-btn download">📥 下载</a>
          </div>
          <div class="cinema-meta">
            <span>{{ item.user }}</span>
            <span>{{ item.time }}</span>
            <span v-if="item.fileUrl" class="file-tag">{{ fileIcon(item.fileName) }} {{ item.fileName }}</span>
          </div>
        </div>
        <el-empty v-if="!readingList.length" description="还没有推荐，快来分享第一本好书吧！" />
      </div>
    </section>

    <!-- 推荐书籍对话框 -->
    <el-dialog v-model="showReadingForm" title="📚 推荐书籍" width="min(480px, 92vw)" :show-close="true" @close="resetReadingForm">
      <el-form label-position="top">
        <el-form-item label="书名">
          <el-input v-model="readingForm.title" placeholder="例如：小王子、三体、西游记..." />
        </el-form-item>

        <el-form-item label="作者">
          <el-input v-model="readingForm.author" placeholder="作者姓名（可选）" />
        </el-form-item>

        <el-form-item label="类型与评分">
          <div class="row">
            <el-select v-model="readingForm.category" style="width: 120px">
              <el-option label="小说" value="小说" />
              <el-option label="散文" value="散文" />
              <el-option label="科普" value="科普" />
              <el-option label="历史" value="历史" />
              <el-option label="漫画" value="漫画" />
              <el-option label="绘本" value="绘本" />
              <el-option label="教材" value="教材" />
              <el-option label="传记" value="传记" />
              <el-option label="哲学" value="哲学" />
              <el-option label="其他" value="其他" />
            </el-select>
            <el-rate v-model="readingForm.rating" allow-half />
          </div>
        </el-form-item>

        <el-form-item label="阅读进度">
          <el-slider v-model="readingForm.progress" :marks="{ 0: '未读', 50: '一半', 100: '读完' }" />
        </el-form-item>

        <!-- 文件上传区域 -->
        <el-form-item label="上传本地文件（可选）">
          <div class="file-upload-area" @click="triggerFileInput" @dragover.prevent @drop.prevent="onFileDrop" @paste="onFilePaste">
            <input ref="fileInputRef" type="file" accept=".pdf,.doc,.docx,.txt,.epub,.mobi,.wps,.xls,.xlsx,.ppt,.pptx,.csv,.md,.rtf" style="display:none" @change="onFileSelected" />
            <div v-if="!readingForm.fileUrl && !fileUploading" class="upload-placeholder">
              <span class="upload-icon">📄</span>
              <p>点击选择、拖拽或 Ctrl+V 粘贴文件</p>
              <small>支持 PDF、Word、TXT、WPS、EPUB 等格式，最大 50MB</small>
            </div>
            <div v-if="fileUploading" class="upload-progress">
              <el-progress :percentage="fileUploadPercent" :stroke-width="12" />
              <p>上传中... {{ fileUploadPercent }}%</p>
            </div>
            <div v-if="readingForm.fileUrl && !fileUploading" class="upload-preview file-uploaded">
              <span class="file-icon large">{{ fileIcon(readingForm.fileName) }}</span>
              <div>
                <p class="file-name">{{ readingForm.fileName }}</p>
                <small>{{ formatSize(readingForm.fileSize) }}</small>
              </div>
              <el-button size="small" type="danger" @click.stop="removeFile">移除</el-button>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="在线阅读链接（可选，无本地文件时填写）">
          <el-input v-model="readingForm.link" placeholder="https://..." :disabled="!!readingForm.fileUrl" />
        </el-form-item>

        <el-form-item label="推荐理由 / 读后感">
          <el-input v-model="readingForm.note" type="textarea" :rows="3" placeholder="这本书好在哪里？有什么收获？" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showReadingForm = false">取消</el-button>
        <el-button type="success" :loading="fileUploading" @click="addReading">确认推荐</el-button>
      </template>
    </el-dialog>

    <!-- 阅读模式对话框 -->
    <el-dialog v-model="showPreview" :title="previewTitle" width="min(960px, 98vw)" top="2vh" destroy-on-close class="reading-dialog">
      <div class="reading-container">
        <!-- PDF 阅读 -->
        <iframe v-if="previewType === 'pdf'" :src="previewUrl" class="reading-iframe" />
        <!-- DOCX 阅读 -->
        <div v-else-if="previewType === 'docx'" class="reading-docx-wrap">
          <div class="reading-docx-content" v-html="previewContent"></div>
        </div>
        <!-- Excel 阅读 -->
        <div v-else-if="previewType === 'excel'" class="reading-excel-wrap">
          <div class="reading-excel-content" v-html="previewContent"></div>
        </div>
        <!-- PPT 阅读 -->
        <div v-else-if="previewType === 'ppt'" class="reading-fallback">
          <span class="reading-fallback-icon">📙</span>
          <h3>{{ previewFileName }}</h3>
          <p>PPT 文件请下载后使用 Office 软件打开</p>
          <a :href="previewUrl" :download="previewFileName" class="reading-btn primary">📥 下载文件</a>
        </div>
        <!-- 图片阅读 -->
        <div v-else-if="previewType === 'image'" class="reading-image-wrap">
          <img :src="previewUrl" class="reading-image" />
        </div>
        <!-- 文本阅读 -->
        <div v-else-if="previewType === 'text'" class="reading-text-wrap">
          <div class="reading-text-content">{{ previewContent }}</div>
        </div>
        <!-- 其他格式 -->
        <div v-else class="reading-fallback">
          <span class="reading-fallback-icon">{{ fileIcon(previewFileName) }}</span>
          <h3>{{ previewFileName }}</h3>
          <p>该文件格式暂不支持在线阅读</p>
          <a :href="previewUrl" :download="previewFileName" class="reading-btn primary">📥 下载文件</a>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { postApi, fileApi } from '../api/modules'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const posts = ref([])
const content = ref('今天和家人一起做了一朵会飞的云 ☁️')
const visibility = ref('FRIENDS')

// 家庭影院
const showCinemaForm = ref(false)
const cinemaForm = ref({ title: '', type: '电影', rating: 0, link: '', note: '', videoUrl: '', videoName: '' })
const cinemaList = ref(JSON.parse(localStorage.getItem('familyspace_cinema') || '[]'))
const videoInputRef = ref(null)
const uploading = ref(false)
const uploadPercent = ref(0)
const currentVideo = ref(cinemaList.value.find(v => v.videoUrl) || cinemaList.value[0] || null)
const showCinemaList = ref(false)
const playerRef = ref(null)

function selectVideo(item) {
  currentVideo.value = item
  nextTick(() => {
    const el = document.querySelector('.cinema-player-section')
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
  })
}

function openXiaoMeng() {
  window.dispatchEvent(new Event('familyspace:xiaomeng-open'))
}

function openCinemaForm() {
  resetCinemaForm()
  showCinemaForm.value = true
}

function resetCinemaForm() {
  cinemaForm.value = { title: '', type: '电影', rating: 0, link: '', note: '', videoUrl: '', videoName: '' }
  uploadPercent.value = 0
  uploading.value = false
}

function triggerVideoInput() {
  if (uploading.value || cinemaForm.value.videoUrl) return
  videoInputRef.value?.click()
}

async function onVideoSelected(e) {
  const file = e.target.files?.[0]
  if (!file) return
  await uploadVideo(file)
  e.target.value = ''
}

function onVideoDrop(e) {
  const file = e.dataTransfer?.files?.[0]
  if (file && file.type.startsWith('video/')) {
    uploadVideo(file)
  }
}

async function uploadVideo(file) {
  if (file.size > 100 * 1024 * 1024) {
    ElMessage.error('视频文件不能超过 100MB')
    return
  }
  if (!file.type.startsWith('video/')) {
    ElMessage.error('请选择视频文件')
    return
  }
  uploading.value = true
  uploadPercent.value = 0
  try {
    const formData = new FormData()
    formData.append('file', file)
    const res = await fileApi.upload(file, (percent) => { uploadPercent.value = percent })
    cinemaForm.value.videoUrl = res.data.url
    cinemaForm.value.videoName = file.name
    if (!cinemaForm.value.title) {
      cinemaForm.value.title = file.name.replace(/\.[^.]+$/, '')
    }
    ElMessage.success('视频上传成功')
  } catch (err) {
    ElMessage.error('视频上传失败: ' + (err?.message || '未知错误'))
  } finally {
    uploading.value = false
  }
}

function removeVideo() {
  cinemaForm.value.videoUrl = ''
  cinemaForm.value.videoName = ''
  uploadPercent.value = 0
}

function onVideoPaste(e) {
  const items = e.clipboardData?.items
  if (!items) return
  for (const item of items) {
    if (item.kind === 'file') {
      const file = item.getAsFile()
      if (file && file.type.startsWith('video/')) {
        e.preventDefault()
        uploadVideo(file)
        return
      }
    }
  }
}

function addCinema() {
  if (!cinemaForm.value.title.trim()) { ElMessage.warning('请输入影片名称'); return }
  const item = {
    id: Date.now(),
    title: cinemaForm.value.title.trim(),
    type: cinemaForm.value.type,
    rating: cinemaForm.value.rating,
    link: cinemaForm.value.link.trim(),
    note: cinemaForm.value.note.trim(),
    videoUrl: cinemaForm.value.videoUrl || '',
    videoName: cinemaForm.value.videoName || '',
    user: auth.user?.profile?.nickname || auth.user?.publicId || '家人',
    time: new Date().toLocaleString('zh-CN')
  }
  cinemaList.value.unshift(item)
  localStorage.setItem('familyspace_cinema', JSON.stringify(cinemaList.value))
  // 自动选中新添加的视频
  if (item.videoUrl) currentVideo.value = item
  resetCinemaForm()
  showCinemaForm.value = false
  ElMessage.success('分享成功！')
}

function removeCinema(id) {
  cinemaList.value = cinemaList.value.filter(i => i.id !== id)
  localStorage.setItem('familyspace_cinema', JSON.stringify(cinemaList.value))
  // 如果删除的是当前播放视频，切换到下一个
  if (currentVideo.value?.id === id) {
    currentVideo.value = cinemaList.value.find(v => v.videoUrl) || cinemaList.value[0] || null
  }
}

function cinemaTagType(type) {
  return { '电影': '', '电视剧': 'success', '动画': 'warning', '综艺': 'info', '纪录片': 'danger', '短视频': 'warning' }[type] || 'info'
}

function linkPlatform(url) {
  if (!url) return '🔗'
  const u = url.toLowerCase()
  if (u.includes('douyin.com') || u.includes('iesdouyin.com')) return '🎵 抖音'
  if (u.includes('bilibili.com') || u.includes('b23.tv')) return '📺 B站'
  if (u.includes('youku.com')) return '📺 优酷'
  if (u.includes('iqiyi.com')) return '📺 爱奇艺'
  if (u.includes('qq.com') && u.includes('video')) return '📺 腾讯视频'
  if (u.includes('youtube.com') || u.includes('youtu.be')) return '▶️ YouTube'
  if (u.includes('ixigua.com')) return '🍉 西瓜视频'
  return '🔗 观看链接'
}

// 家庭阅读
const showReadingForm = ref(false)
const readingForm = ref({ title: '', author: '', category: '小说', rating: 0, progress: 0, link: '', note: '', fileUrl: '', fileName: '', fileSize: 0 })
const readingList = ref(JSON.parse(localStorage.getItem('familyspace_reading') || '[]'))
const fileInputRef = ref(null)
const fileUploading = ref(false)
const fileUploadPercent = ref(0)

// 文件预览
const showPreview = ref(false)
const previewUrl = ref('')
const previewTitle = ref('')
const previewFileName = ref('')
const previewType = ref('')
const previewContent = ref('')

function openReadingForm() {
  resetReadingForm()
  showReadingForm.value = true
}

function resetReadingForm() {
  readingForm.value = { title: '', author: '', category: '小说', rating: 0, progress: 0, link: '', note: '', fileUrl: '', fileName: '', fileSize: 0 }
  fileUploadPercent.value = 0
  fileUploading.value = false
}

function triggerFileInput() {
  if (fileUploading.value || readingForm.value.fileUrl) return
  fileInputRef.value?.click()
}

async function onFileSelected(e) {
  const file = e.target.files?.[0]
  if (!file) return
  await uploadReadingFile(file)
  e.target.value = ''
}

function onFileDrop(e) {
  const file = e.dataTransfer?.files?.[0]
  if (file) uploadReadingFile(file)
}

async function uploadReadingFile(file) {
  if (file.size > 50 * 1024 * 1024) {
    ElMessage.error('文件不能超过 50MB')
    return
  }
  fileUploading.value = true
  fileUploadPercent.value = 0
  try {
    const res = await fileApi.upload(file, (percent) => { fileUploadPercent.value = percent })
    readingForm.value.fileUrl = res.data.url
    readingForm.value.fileName = file.name
    readingForm.value.fileSize = file.size
    if (!readingForm.value.title) {
      readingForm.value.title = file.name.replace(/\.[^.]+$/, '')
    }
    ElMessage.success('文件上传成功')
  } catch (err) {
    ElMessage.error('文件上传失败: ' + (err?.message || '未知错误'))
  } finally {
    fileUploading.value = false
  }
}

function removeFile() {
  readingForm.value.fileUrl = ''
  readingForm.value.fileName = ''
  readingForm.value.fileSize = 0
  fileUploadPercent.value = 0
}

function onFilePaste(e) {
  const items = e.clipboardData?.items
  if (!items) return
  for (const item of items) {
    if (item.kind === 'file') {
      const file = item.getAsFile()
      if (file) {
        e.preventDefault()
        uploadReadingFile(file)
        return
      }
    }
  }
}

function addReading() {
  if (!readingForm.value.title.trim()) { ElMessage.warning('请输入书名'); return }
  const item = {
    id: Date.now(),
    title: readingForm.value.title.trim(),
    author: readingForm.value.author.trim(),
    category: readingForm.value.category,
    rating: readingForm.value.rating,
    progress: readingForm.value.progress,
    link: readingForm.value.link.trim(),
    note: readingForm.value.note.trim(),
    fileUrl: readingForm.value.fileUrl || '',
    fileName: readingForm.value.fileName || '',
    fileSize: readingForm.value.fileSize || 0,
    user: auth.user?.profile?.nickname || auth.user?.publicId || '家人',
    time: new Date().toLocaleString('zh-CN')
  }
  readingList.value.unshift(item)
  localStorage.setItem('familyspace_reading', JSON.stringify(readingList.value))
  resetReadingForm()
  showReadingForm.value = false
  ElMessage.success('推荐成功！')
}

function removeReading(id) {
  readingList.value = readingList.value.filter(i => i.id !== id)
  localStorage.setItem('familyspace_reading', JSON.stringify(readingList.value))
}

function openPreview(item) {
  if (!item.fileUrl) return
  previewTitle.value = item.title + ' - 阅读'
  previewFileName.value = item.fileName || ''
  previewContent.value = ''
  previewUrl.value = item.fileUrl

  const ext = (item.fileName || '').split('.').pop()?.toLowerCase()
  const textExts = ['txt', 'md', 'csv', 'json', 'xml', 'html', 'css', 'js', 'rtf']
  const imageExts = ['jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp']

  if (ext === 'pdf') {
    previewType.value = 'pdf'
  } else if (imageExts.includes(ext)) {
    previewType.value = 'image'
  } else if (textExts.includes(ext)) {
    previewType.value = 'text'
    fetch(item.fileUrl).then(r => r.text()).then(t => { previewContent.value = t }).catch(() => { previewContent.value = '无法读取文件内容' })
  } else if (ext === 'docx' || ext === 'doc') {
    previewType.value = 'docx'
    previewContent.value = '加载中...'
    fetch(item.fileUrl).then(r => r.arrayBuffer()).then(buf => {
      if (window.mammoth) {
        return window.mammoth.convertToHtml({ arrayBuffer: buf })
      }
      throw new Error('mammoth 未加载')
    }).then(r => { previewContent.value = r.value || '无法解析文档内容' })
      .catch(() => { previewContent.value = '文档解析失败，请下载查看' })
  } else if (ext === 'xlsx' || ext === 'xls') {
    previewType.value = 'excel'
    previewContent.value = '加载中...'
    fetch(item.fileUrl).then(r => r.arrayBuffer()).then(buf => {
      if (window.XLSX) {
        const wb = window.XLSX.read(buf, { type: 'array' })
        let html = ''
        wb.sheetNames.forEach(name => {
          html += '<h3>' + name + '</h3>'
          html += window.XLSX.utils.sheet_to_html(wb.Sheets[name])
        })
        previewContent.value = html
      } else {
        throw new Error('XLSX 未加载')
      }
    }).catch(() => { previewContent.value = '表格解析失败，请下载查看' })
  } else if (ext === 'pptx' || ext === 'ppt') {
    previewType.value = 'ppt'
  } else {
    previewType.value = 'other'
  }
  showPreview.value = true
}

function readingTagType(category) {
  return { '小说': '', '散文': 'success', '科普': 'warning', '历史': 'danger', '漫画': 'warning', '绘本': 'info', '教材': 'info', '传记': '', '哲学': 'danger', '其他': 'info' }[category] || 'info'
}

function progressColor(p) {
  if (p >= 100) return '#67c23a'
  if (p >= 60) return '#409eff'
  return '#e6a23c'
}

function fileIcon(name) {
  if (!name) return '📄'
  const ext = name.split('.').pop()?.toLowerCase()
  const icons = { pdf: '📕', doc: '📘', docx: '📘', txt: '📝', epub: '📗', mobi: '📗', wps: '📘', xls: '📊', xlsx: '📊', ppt: '📙', pptx: '📙', csv: '📊', md: '📝', rtf: '📄' }
  return icons[ext] || '📄'
}

function formatSize(bytes) {
  if (!bytes) return ''
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

function canDelete(post) {
  const userId = auth.user?.id
  const role = auth.user?.role
  console.log('canDelete check:', { postUserId: post.userId, userId, role, postUserIdType: typeof post.userId, userIdType: typeof userId })
  return post.userId === userId || role === 'ADMIN' || role === 'SUPER_ADMIN'
}

async function load() {
  const res = await postApi.feed()
  posts.value = res.data
}
async function createPost() {
  await postApi.create({ content: content.value, visibility: visibility.value })
  ElMessage.success('发布成功')
  content.value = ''
  await load()
}
async function like(id) {
  const res = await postApi.like(id)
  ElMessage.success(res.data)
}
async function remove(id) {
  try {
    await ElMessageBox.confirm('确定要删除这条动态吗？', '提示', { type: 'warning' })
    console.log('Deleting post:', id)
    const res = await postApi.delete(id)
    console.log('Delete response:', res)
    ElMessage.success('删除成功')
    await load()
  } catch (err) {
    console.error('Delete error:', err)
    if (err !== 'cancel') ElMessage.error('删除失败: ' + (err?.response?.data?.message || err?.message || '未知错误'))
  }
}
onMounted(load)
</script>

<style scoped>
.visibility-select { width: 160px; }
@media (max-width: 760px) {
  .visibility-select { width: 100%; }
}

/* 家庭影院 */
.cinema-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.cinema-header .soft-title { margin: 0; }
.cinema-desc { color: #8d7260; font-size: 14px; margin: 0 0 16px; }
.cinema-list { display: flex; flex-direction: column; gap: 12px; }
.cinema-card {
  padding: 16px; border-radius: 18px;
  background: linear-gradient(135deg, rgba(255,255,255,.9), rgba(255,250,240,.8));
  border: 1px solid rgba(200, 170, 130, .15);
  transition: transform .2s, box-shadow .2s;
  overflow: hidden;
}
.cinema-card:hover { transform: translateY(-2px); box-shadow: 0 8px 24px rgba(0,0,0,.08); }
.cinema-card-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 6px; }
.cinema-card-header > div { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.cinema-title { font-size: 16px; }
.cinema-note { color: #5e514b; margin: 8px 0; line-height: 1.6; font-size: 14px; }
.cinema-meta { display: flex; gap: 12px; font-size: 12px; color: #8d7260; flex-wrap: wrap; }
.cinema-link { color: #409eff; text-decoration: none; }
.cinema-link:hover { text-decoration: underline; }

/* 视频目录（横向滚动） */
.cinema-directory {
  display: flex; gap: 12px; padding: 12px 0;
  overflow-x: auto; overflow-y: hidden;
  -webkit-overflow-scrolling: touch;
  scrollbar-width: thin;
}
.cinema-directory::-webkit-scrollbar { height: 6px; }
.cinema-directory::-webkit-scrollbar-thumb { background: rgba(200,170,130,.3); border-radius: 3px; }
.cinema-dir-item {
  flex: 0 0 auto; width: 120px; cursor: pointer;
  text-align: center; padding: 8px; border-radius: 12px;
  transition: background .2s, transform .2s;
}
.cinema-dir-item:hover { background: rgba(255,250,240,.8); transform: translateY(-2px); }
.cinema-dir-item.active { background: rgba(101,201,139,.15); border: 2px solid #65c98b; }
.cinema-dir-cover {
  position: relative; width: 100%; aspect-ratio: 16/9;
  border-radius: 8px; overflow: hidden; background: #000;
  display: flex; align-items: center; justify-content: center;
}
.cinema-dir-thumb { width: 100%; height: 100%; object-fit: cover; }
.cinema-dir-icon { font-size: 32px; }
.cinema-dir-play {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  background: rgba(0,0,0,.3); color: #fff; font-size: 24px;
  opacity: 0; transition: opacity .2s;
}
.cinema-dir-item:hover .cinema-dir-play { opacity: 1; }
.cinema-dir-title {
  display: block; margin-top: 6px; font-size: 12px; font-weight: 600;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.cinema-dir-item .el-tag { margin-top: 4px; }

/* 当前播放区域 */
.cinema-player-section { margin: 16px 0; }
.cinema-player-section .cinema-video-wrap { margin: 0; border-radius: 18px; overflow: hidden; }
.cinema-player-section .cinema-video { border-radius: 18px; max-height: 500px; }
.cinema-player-info { padding: 12px 0; }

/* 列表展开/收起 */
.cinema-list-toggle {
  text-align: center; padding: 10px; margin: 12px 0;
  color: #8d7260; font-size: 14px; cursor: pointer;
  border-radius: 12px; background: rgba(255,250,240,.5);
  transition: background .2s;
}
.cinema-list-toggle:hover { background: rgba(255,250,240,.9); }
.cinema-card-active { border-color: #65c98b; background: rgba(101,201,139,.08); }

/* 表单提示 */
.form-tip { display: block; margin-top: 4px; font-size: 12px; color: #8d7260; }

/* 响应式 */
@media (max-width: 760px) {
  .carousel-info strong { font-size: 16px; }
  .carousel-play-btn { width: 48px; height: 48px; font-size: 20px; }
  .carousel-arrow { width: 32px; height: 32px; font-size: 18px; }
}

/* 视频预览（卡片内） */
.cinema-video-wrap { margin: -16px -16px 12px; overflow: hidden; }
.cinema-video {
  width: 100%; display: block; max-height: 400px; object-fit: contain;
  background: #000; border-radius: 18px 18px 0 0;
}

/* 视频上传区域（对话框内） */
.video-upload-area {
  width: 100%; min-height: 160px; border: 2px dashed #d9e8dc; border-radius: 16px;
  cursor: pointer; transition: border-color .2s, background .2s;
  display: flex; align-items: center; justify-content: center;
  background: rgba(255, 250, 240, .5);
}
.video-upload-area:hover { border-color: #65c98b; background: rgba(101, 201, 139, .05); }
.upload-placeholder { text-align: center; padding: 24px; }
.upload-icon { font-size: 48px; display: block; margin-bottom: 8px; }
.upload-placeholder p { margin: 0 0 4px; color: #5e514b; }
.upload-placeholder small { color: #8d7260; }
.upload-progress { width: 100%; padding: 24px 32px; text-align: center; }
.upload-progress p { margin: 8px 0 0; color: #5e514b; }
.upload-preview { width: 100%; padding: 12px; }
.preview-video { width: 100%; max-height: 200px; border-radius: 12px; background: #000; display: block; }
.preview-actions { text-align: center; margin-top: 8px; }

/* 家庭阅读 */
.reading-card { position: relative; }
.reading-progress {
  display: flex; align-items: center; gap: 12px; margin: 8px 0;
  font-size: 13px; color: #8d7260;
}
.reading-progress .el-progress { flex: 1; }

/* 文件上传区域 */
.file-upload-area {
  width: 100%; min-height: 120px; border: 2px dashed #d9e8dc; border-radius: 16px;
  cursor: pointer; transition: border-color .2s, background .2s;
  display: flex; align-items: center; justify-content: center;
  background: rgba(255, 250, 240, .5);
}
.file-upload-area:hover { border-color: #65c98b; background: rgba(101, 201, 139, .05); }

/* 文件预览条（卡片内） */
.file-preview-bar {
  display: flex; align-items: center; gap: 12px; padding: 12px;
  margin: -16px -16px 12px; background: rgba(255,250,240,.8);
  border-bottom: 1px solid rgba(200,170,130,.15);
}
.file-icon { font-size: 28px; }
.file-icon.large { font-size: 36px; }
.file-info { flex: 1; min-width: 0; }
.file-name { display: block; font-weight: 600; font-size: 14px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.file-size { font-size: 12px; color: #8d7260; }
.file-download-btn {
  padding: 6px 14px; border-radius: 20px; background: #eef7ed; color: #326346;
  text-decoration: none; font-size: 13px; white-space: nowrap;
  transition: background .2s;
}
.file-download-btn:hover { background: #d4f0d4; }

/* 文件已上传预览（对话框内） */
.file-uploaded {
  display: flex; align-items: center; gap: 12px; padding: 16px; width: 100%;
}
.file-uploaded .file-name { font-weight: 600; margin: 0; }
.file-uploaded small { color: #8d7260; }

/* 阅读按钮 */
.reading-actions { display: flex; gap: 10px; margin: 12px 0; flex-wrap: wrap; }
.reading-btn {
  padding: 10px 20px; border-radius: 20px; border: none;
  background: #eef7ed; color: #326346; font-size: 14px; font-weight: 600;
  cursor: pointer; white-space: nowrap; transition: all .2s;
  text-decoration: none; display: inline-flex; align-items: center; gap: 6px;
}
.reading-btn:hover { background: #d4f0d4; transform: translateY(-1px); }
.reading-btn.primary { background: #409eff; color: #fff; }
.reading-btn.primary:hover { background: #66b1ff; }
.reading-btn.download { background: #f0f0f0; color: #666; }
.reading-btn.download:hover { background: #e0e0e0; }

/* 文件信息标签 */
.file-tag {
  display: inline-flex; align-items: center; gap: 4px;
  padding: 2px 8px; border-radius: 8px;
  background: rgba(255,250,240,.8); font-size: 12px;
}

/* 阅读模式对话框 */
.reading-dialog .el-dialog__body { padding: 0; }
.reading-container { width: 100%; height: 80vh; display: flex; align-items: center; justify-content: center; }
.reading-iframe { width: 100%; height: 100%; border: none; }
.reading-image-wrap { width: 100%; height: 100%; overflow: auto; display: flex; align-items: center; justify-content: center; background: #f5f5f5; }
.reading-image { max-width: 100%; max-height: 100%; object-fit: contain; }
.reading-text-wrap { width: 100%; height: 100%; overflow: auto; background: #fff; }
.reading-text-content {
  max-width: 800px; margin: 0 auto; padding: 40px 32px;
  font-size: 16px; line-height: 1.8; color: #333;
  white-space: pre-wrap; word-break: break-word;
  font-family: "PingFang SC", "Microsoft YaHei", serif;
}
.reading-fallback { text-align: center; padding: 60px 20px; }
.reading-fallback-icon { font-size: 80px; display: block; margin-bottom: 20px; }
.reading-fallback h3 { margin: 0 0 12px; color: #333; }
.reading-fallback p { color: #8d7260; font-size: 15px; margin-bottom: 20px; }

/* DOCX 阅读 */
.reading-docx-wrap { width: 100%; height: 100%; overflow: auto; background: #fff; }
.reading-docx-content {
  max-width: 800px; margin: 0 auto; padding: 40px 32px;
  font-size: 16px; line-height: 1.8; color: #333;
  font-family: "PingFang SC", "Microsoft YaHei", serif;
}
.reading-docx-content h1, .reading-docx-content h2, .reading-docx-content h3 { margin: 1.5em 0 0.5em; color: #1a1a1a; }
.reading-docx-content p { margin: 0.8em 0; }
.reading-docx-content img { max-width: 100%; height: auto; }
.reading-docx-content table { border-collapse: collapse; width: 100%; margin: 1em 0; }
.reading-docx-content th, .reading-docx-content td { border: 1px solid #ddd; padding: 8px 12px; text-align: left; }
.reading-docx-content th { background: #f5f5f5; }

/* Excel 阅读 */
.reading-excel-wrap { width: 100%; height: 100%; overflow: auto; background: #fff; }
.reading-excel-content {
  padding: 20px; font-size: 14px;
}
.reading-excel-content h3 { margin: 16px 0 8px; color: #333; }
.reading-excel-content table { border-collapse: collapse; width: 100%; margin: 0 0 24px; }
.reading-excel-content th, .reading-excel-content td { border: 1px solid #ddd; padding: 6px 10px; font-size: 13px; }
.reading-excel-content th { background: #f0f0f0; font-weight: 600; }
.reading-excel-content tr:nth-child(even) { background: #fafafa; }
</style>
