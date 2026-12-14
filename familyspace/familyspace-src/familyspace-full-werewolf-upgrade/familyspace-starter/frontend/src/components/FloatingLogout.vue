<template>
  <div class="floating-logout" :class="{ expanded }" @mouseenter="expanded = true" @mouseleave="expanded = false">
    <button class="logout-btn" @click="confirmLogout" :title="expanded ? '' : '退出登录'">
      <svg class="logout-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
        <polyline points="16 17 21 12 16 7"/>
        <line x1="21" y1="12" x2="9" y2="12"/>
      </svg>
      <span class="logout-text" v-show="expanded">退出登录</span>
    </button>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const auth = useAuthStore()
const expanded = ref(false)

async function confirmLogout() {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '退出确认', {
      confirmButtonText: '确定退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    auth.logout()
    router.push('/login')
  } catch { /* cancelled */ }
}
</script>

<style scoped>
.floating-logout {
  position: fixed;
  bottom: 24px;
  left: 16px;
  z-index: 1000;
  transition: all .3s cubic-bezier(.4, 0, .2, 1);
}

.logout-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  border: none;
  border-radius: 28px;
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
  color: #fff;
  font-size: 14px;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(238, 90, 36, .35);
  transition: all .3s cubic-bezier(.4, 0, .2, 1);
  white-space: nowrap;
  overflow: hidden;
}

.floating-logout.expanded .logout-btn {
  padding: 10px 20px;
}

.logout-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(238, 90, 36, .5);
}

.logout-icon {
  width: 20px;
  height: 20px;
  flex-shrink: 0;
}

.logout-text {
  font-size: 14px;
  font-weight: 500;
  animation: fadeIn .3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateX(-8px); }
  to { opacity: 1; transform: translateX(0); }
}

/* 移动端：放在底部导航栏旁 */
@media (max-width: 760px) {
  .floating-logout {
    bottom: 12px;
    left: 12px;
  }
  .logout-btn {
    padding: 8px;
  }
  .floating-logout.expanded .logout-btn {
    padding: 8px 14px;
  }
}
</style>
