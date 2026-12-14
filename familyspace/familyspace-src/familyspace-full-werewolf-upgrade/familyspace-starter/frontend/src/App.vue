<template>
  <div class="app-shell" :class="deviceClass">
    <aside class="sidebar" v-if="auth.token">
      <div class="brand">
        <div class="logo-wrap">
          <img class="logo-img" src="/images/eb611214bf33c7a727541d40c063eb34.jpg" alt="logo" />
        </div>
        <div>
          <strong>童梦家庭空间</strong>
          <span>FamilySpace</span>
        </div>
      </div>
      <RouterLink to="/">🏠 家庭首页</RouterLink>
      <RouterLink to="/friends">👥 好友</RouterLink>
      <RouterLink to="/chat">💬 群聊</RouterLink>
      <RouterLink to="/games">🎮 小游戏大厅</RouterLink>
      <RouterLink to="/profile">👤 个人中心</RouterLink>
      <RouterLink v-if="isAdmin" to="/admin">⚙️ 管理后台</RouterLink>
      <button class="xiaomeng-open" @click="openXiaoMeng">🤖 启动小梦</button>
    </aside>
    <main class="main-panel">
      <RouterView />
    </main>
    <XiaoMengAssistant v-if="auth.token" v-model="showXiaoMeng" />
    <FloatingLogout v-if="auth.token" />
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { RouterLink, RouterView } from 'vue-router'
import XiaoMengAssistant from './components/XiaoMengAssistant.vue'
import FloatingLogout from './components/FloatingLogout.vue'
import { useAuthStore } from './stores/auth'
const auth = useAuthStore()
const width = ref(window.innerWidth)
const showXiaoMeng = ref(localStorage.getItem('familyspace_xiaomeng_visible') === '1')
const onResize = () => { width.value = window.innerWidth }
window.addEventListener('resize', onResize)
const deviceClass = computed(() => width.value <= 760 ? 'device-mobile' : width.value <= 1100 ? 'device-tablet' : 'device-desktop')
const isAdmin = computed(() => ['ADMIN', 'SUPER_ADMIN'].includes(auth.user?.role))
function openXiaoMeng() {
  showXiaoMeng.value = true
  localStorage.setItem('familyspace_xiaomeng_visible', '1')
}
window.addEventListener('familyspace:xiaomeng-open', openXiaoMeng)
onMounted(() => {
  if (auth.token && !auth.user) {
    auth.loadMe().catch(() => auth.logout())
  }
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  window.removeEventListener('familyspace:xiaomeng-open', openXiaoMeng)
})
</script>
