<template>
  <div class="login-shell">
    <!-- 左侧装饰区 -->
    <div class="login-left">
      <div class="brand-hero">
        <div class="brand-icon">🏠</div>
        <h1>FamilySpace</h1>
        <p>家庭社交娱乐平台</p>
      </div>
      <div class="feature-list">
        <div class="feature-item"><span>🎮</span> 五子棋 · 象棋 · 斗地主 · 麻将 · 狼人杀</div>
        <div class="feature-item"><span>👨‍👩‍👧‍👦</span> 家庭好友 · 群组聊天 · 动态分享</div>
        <div class="feature-item"><span>📱</span> 手机 · 平板 · 电脑 全端互通</div>
        <div class="feature-item"><span>🤖</span> 智能 Bot · 多级难度 · 随时开局</div>
      </div>
    </div>

    <!-- 右侧登录卡片 -->
    <div class="login-right">
      <div class="login-card-wrapper">
        <div class="login-tab-header">
          <button
            v-for="tab in tabs" :key="tab.key"
            class="tab-btn"
            :class="{ active: mode === tab.key }"
            @click="mode = tab.key"
          >{{ tab.label }}</button>
        </div>

        <!-- 普通登录 -->
        <div v-show="mode === 'login'" class="form-body">
          <div class="login-type-switch">
            <span :class="{ on: loginForm.loginType === 'EMAIL' }" @click="loginForm.loginType = 'EMAIL'">邮箱登录</span>
            <span :class="{ on: loginForm.loginType === 'PUBLIC_ID' }" @click="loginForm.loginType = 'PUBLIC_ID'">ID 登录</span>
          </div>
          <div class="input-group">
            <span class="input-icon">{{ loginForm.loginType === 'EMAIL' ? '📧' : '🆔' }}</span>
            <input v-model="loginForm.account" :placeholder="loginForm.loginType === 'EMAIL' ? '请输入邮箱地址' : '请输入 6 位玩家 ID'" />
          </div>
          <div class="input-group">
            <span class="input-icon">🔒</span>
            <input v-model="loginForm.password" type="password" placeholder="请输入密码" @keyup.enter="login" />
          </div>
          <button class="submit-btn primary" :disabled="loading" @click="login">
            {{ loading ? '登录中...' : '登 录' }}
          </button>
        </div>

        <!-- 邮箱注册 -->
        <div v-show="mode === 'register'" class="form-body">
          <div class="input-group">
            <span class="input-icon">😊</span>
            <input v-model="registerForm.nickname" placeholder="设置昵称" />
          </div>
          <div class="input-group">
            <span class="input-icon">📧</span>
            <input v-model="registerForm.email" placeholder="真实邮箱地址" />
          </div>
          <div class="input-group verify-row">
            <input v-model="registerForm.verificationCode" placeholder="邮箱验证码" maxlength="8" style="flex:1" />
            <button class="send-code-btn" :disabled="codeCountdown > 0 || sending" @click="sendCode">
              {{ sending ? '发送中' : codeCountdown > 0 ? `${codeCountdown}s` : '获取验证码' }}
            </button>
          </div>
          <div class="input-group">
            <span class="input-icon">🔒</span>
            <input v-model="registerForm.password" type="password" placeholder="设置密码（至少6位）" />
          </div>
          <button class="submit-btn success" :disabled="loading" @click="register">
            {{ loading ? '注册中...' : '注 册' }}
          </button>
          <p class="form-tip">注册后手机电脑同一账号互通，数据永久保存</p>
        </div>

        <!-- 管理员登录 -->
        <div v-show="mode === 'admin'" class="form-body">
          <div class="admin-badge">🔐 管理员入口</div>
          <div class="input-group">
            <span class="input-icon">👤</span>
            <input v-model="adminForm.account" placeholder="管理员邮箱或 ID" />
          </div>
          <div class="input-group">
            <span class="input-icon">🔒</span>
            <input v-model="adminForm.password" type="password" placeholder="管理员密码" @keyup.enter="adminLogin" />
          </div>
          <button class="submit-btn danger" :disabled="loading" @click="adminLogin">
            {{ loading ? '登录中...' : '管理员登录' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { authApi } from '../api/modules'

const router = useRouter()
const auth = useAuthStore()
const mode = ref('login')
const loading = ref(false)
const sending = ref(false)
const codeCountdown = ref(0)

const tabs = [
  { key: 'login', label: '登录' },
  { key: 'register', label: '注册' },
  { key: 'admin', label: '管理员' }
]

const loginForm = reactive({ loginType: 'EMAIL', account: '', password: '' })
const adminForm = reactive({ account: '', password: '' })
const registerForm = reactive({ email: '', password: '', nickname: '', verificationCode: '' })

function msg(e, fallback = '操作失败') {
  const data = e?.response?.data
  return (typeof data === 'string' ? data : data?.message) || e?.message || fallback
}
function validEmail(email) { return /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test((email || '').trim()) }
function tick() { if (codeCountdown.value > 0) { setTimeout(() => { codeCountdown.value--; tick() }, 1000) } }

async function sendCode() {
  if (!validEmail(registerForm.email)) return ElMessage.warning('请填写真实邮箱地址')
  try {
    sending.value = true
    const res = await authApi.requestEmailCode({ email: registerForm.email, purpose: 'REGISTER' })
    if (res.data?.devCode) ElMessage.success(`开发验证码：${res.data.devCode}`)
    else ElMessage.success('验证码已发送，请查收邮箱')
    codeCountdown.value = 60; tick()
  } catch (e) { ElMessage.error(msg(e, '发送验证码失败')) } finally { sending.value = false }
}
async function login() {
  try { loading.value = true; await auth.login(loginForm.account, loginForm.password, loginForm.loginType); ElMessage.success('登录成功'); router.push('/') }
  catch (e) { ElMessage.error(msg(e, '账号或密码错误')) } finally { loading.value = false }
}
async function adminLogin() {
  try { loading.value = true; await auth.login(adminForm.account, adminForm.password, 'ADMIN'); ElMessage.success('管理员登录成功'); router.push('/admin') }
  catch (e) { ElMessage.error(msg(e, '管理员账号或密码错误')) } finally { loading.value = false }
}
async function register() {
  if (!validEmail(registerForm.email)) return ElMessage.warning('请填写真实邮箱')
  if (!registerForm.verificationCode) return ElMessage.warning('请填写邮箱验证码')
  try {
    loading.value = true
    await auth.register({ ...registerForm })
    ElMessage.success('注册成功！')
    router.push('/')
  } catch (e) { ElMessage.error(msg(e, '注册失败')) } finally { loading.value = false }
}
</script>

<style scoped>
/* ── 整体布局：左右分栏 ── */
.login-shell {
  min-height: 100vh;
  display: flex;
  background:
    url('/images/721aebc420cbbc7c3c4670180a1213ea.jpg') no-repeat center center / cover,
    linear-gradient(135deg, #e8f5e9 0%, #f1f8e9 30%, #fffde7 60%, #e3f2fd 100%);
  position: relative;
}

/* 左侧品牌区 */
.login-left {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  padding: 40px;
  background: linear-gradient(135deg, rgba(255,255,255,0.6) 0%, rgba(255,255,255,0.3) 100%);
  backdrop-filter: blur(4px);
}

.brand-hero {
  text-align: center;
  margin-bottom: 48px;
}

.brand-icon {
  font-size: 72px;
  margin-bottom: 16px;
  filter: drop-shadow(0 4px 12px rgba(100,180,100,0.3));
  animation: brandFloat 3s ease-in-out infinite;
}

@keyframes brandFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

.brand-hero h1 {
  font-size: 2.6rem;
  font-weight: 900;
  letter-spacing: -1px;
  background: linear-gradient(135deg, #43a047, #2e7d32, #1b5e20);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin: 0 0 8px;
}

.brand-hero p {
  font-size: 1.05rem;
  color: #558b5a;
  margin: 0;
  letter-spacing: 2px;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.feature-item {
  padding: 12px 20px;
  background: rgba(255,255,255,0.7);
  border-radius: 14px;
  font-size: 0.92rem;
  color: #3e5a40;
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255,255,255,0.8);
  box-shadow: 0 2px 12px rgba(0,0,0,0.04);
  transition: transform 0.2s ease;
}

.feature-item:hover {
  transform: translateX(4px);
}

.feature-item span {
  margin-right: 8px;
  font-size: 1.2rem;
}

/* 右侧登录卡片 */
.login-right {
  width: 460px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
  background: rgba(255,255,255,0.85);
  backdrop-filter: blur(20px);
  box-shadow: -8px 0 40px rgba(0,0,0,0.06);
}

.login-card-wrapper {
  width: 100%;
  max-width: 400px;
}

/* 标签切换 */
.login-tab-header {
  display: flex;
  background: #f1f5f0;
  border-radius: 16px;
  padding: 4px;
  margin-bottom: 32px;
}

.tab-btn {
  flex: 1;
  padding: 10px;
  border: none;
  background: transparent;
  border-radius: 13px;
  font-size: 0.9rem;
  font-weight: 600;
  color: #7a9a7d;
  cursor: pointer;
  transition: all 0.25s ease;
}

.tab-btn.active {
  background: #fff;
  color: #2e7d32;
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
}

/* 登录类型切换 */
.login-type-switch {
  display: flex;
  gap: 4px;
  background: #f1f5f0;
  border-radius: 10px;
  padding: 3px;
  margin-bottom: 20px;
}

.login-type-switch span {
  flex: 1;
  text-align: center;
  padding: 7px;
  border-radius: 8px;
  font-size: 0.82rem;
  cursor: pointer;
  color: #8a9a8a;
  transition: all 0.2s ease;
}

.login-type-switch span.on {
  background: #fff;
  color: #2e7d32;
  font-weight: 600;
  box-shadow: 0 1px 6px rgba(0,0,0,0.06);
}

/* 输入框 */
.form-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.input-group {
  display: flex;
  align-items: center;
  background: #f8faf7;
  border: 2px solid #e8efe6;
  border-radius: 14px;
  padding: 0 16px;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.input-group:focus-within {
  border-color: #66bb6a;
  box-shadow: 0 0 0 3px rgba(102,187,106,0.1);
}

.input-icon {
  font-size: 1.1rem;
  margin-right: 10px;
  flex-shrink: 0;
}

.input-group input {
  flex: 1;
  border: none;
  background: transparent;
  padding: 14px 0;
  font-size: 0.92rem;
  color: #2e3a2e;
  outline: none;
  font-family: inherit;
}

.input-group input::placeholder {
  color: #b0c0b0;
}

.verify-row {
  padding-right: 6px;
}

.send-code-btn {
  padding: 8px 16px;
  border: none;
  background: linear-gradient(135deg, #66bb6a, #43a047);
  color: #fff;
  border-radius: 10px;
  font-size: 0.78rem;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.2s ease;
  flex-shrink: 0;
}

.send-code-btn:hover:not(:disabled) {
  background: linear-gradient(135deg, #43a047, #2e7d32);
  transform: translateY(-1px);
}

.send-code-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 提交按钮 */
.submit-btn {
  width: 100%;
  padding: 14px;
  border: none;
  border-radius: 14px;
  font-size: 1rem;
  font-weight: 700;
  letter-spacing: 2px;
  cursor: pointer;
  color: #fff;
  transition: all 0.25s ease;
  margin-top: 4px;
}

.submit-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0,0,0,0.15);
}

.submit-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.submit-btn.primary {
  background: linear-gradient(135deg, #66bb6a, #43a047);
}

.submit-btn.success {
  background: linear-gradient(135deg, #43a047, #2e7d32);
}

.submit-btn.danger {
  background: linear-gradient(135deg, #ef5350, #c62828);
}

/* 管理员标识 */
.admin-badge {
  text-align: center;
  padding: 10px;
  background: linear-gradient(135deg, #fff3e0, #ffe0b2);
  border-radius: 10px;
  font-size: 0.85rem;
  color: #e65100;
  font-weight: 600;
  margin-bottom: 4px;
}

.form-tip {
  text-align: center;
  font-size: 0.78rem;
  color: #8a9a8a;
  margin: 4px 0 0;
}

/* ── 响应式 ── */
@media (max-width: 860px) {
  .login-shell {
    flex-direction: column;
  }
  .login-left {
    padding: 32px 20px;
  }
  .brand-icon {
    font-size: 48px;
  }
  .brand-hero h1 {
    font-size: 1.8rem;
  }
  .brand-hero {
    margin-bottom: 24px;
  }
  .feature-list {
    display: none;
  }
  .login-right {
    width: 100%;
    padding: 24px 20px;
    flex: 1;
  }
}

@media (max-width: 420px) {
  .login-right {
    padding: 20px 16px;
  }
  .submit-btn {
    padding: 12px;
    font-size: 0.9rem;
  }
  .verify-row {
    flex-direction: column;
    padding-right: 0;
  }
  .verify-row .send-code-btn {
    width: 100%;
  }
  .input-group input {
    min-width: 0;
  }
}
</style>
