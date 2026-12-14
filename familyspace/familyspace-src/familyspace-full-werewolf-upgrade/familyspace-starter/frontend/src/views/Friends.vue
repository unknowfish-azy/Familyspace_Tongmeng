<template>
  <div class="page">
    <section class="hero"><h1>好友与家人</h1><p>通过 6 位玩家 ID 搜索、申请、删除或拉黑好友。可以搜到自己，但不能添加自己。</p></section>
    <div class="grid">
      <section class="card">
        <h3 class="soft-title">搜索玩家</h3>
        <el-input v-model="publicId" maxlength="6" placeholder="输入 6 位玩家 ID" />
        <el-button class="mt" type="primary" @click="search">搜索</el-button>
        <div v-if="found" class="post mt">
          <div class="row">
            <el-avatar class="clickable-avatar" :src="found.avatarUrl" @click="openProfile(found)">{{ found.nickname?.[0] || 'F' }}</el-avatar>
            <div><strong>{{ found.nickname }}</strong><br><span>ID：{{ found.publicId }} <el-tag v-if="found.self" size="small">这是你自己</el-tag></span></div>
          </div>
          <el-input v-model="message" class="mt" placeholder="申请原因，例如：一起玩五子棋吧" />
          <el-button class="mt" type="success" :disabled="found.self" @click="requestFriend">发送好友申请</el-button>
        </div>
      </section>

      <section class="card">
        <h3 class="soft-title">待处理申请</h3>
        <div v-for="r in requests" :key="r.requestId" class="post">
          <strong>{{ r.nickname }}</strong>（ID：{{ r.publicId }}）<br>
          <span>申请原因：{{ r.message || '想加你为好友' }}</span>
          <div class="row mt"><el-button size="small" type="success" @click="accept(r.requestId)">同意</el-button><el-button size="small" @click="reject(r.requestId)">拒绝</el-button></div>
        </div>
        <el-empty v-if="!requests.length" description="暂无申请" />
      </section>

      <section class="card">
        <h3 class="soft-title">我的好友</h3>
        <div v-for="f in friends" :key="f.relationId" class="post">
          <div class="row">
            <el-avatar class="clickable-avatar" :src="f.avatarUrl" @click="openProfile(f)">{{ f.nickname?.[0] || 'F' }}</el-avatar>
            <div><strong>{{ f.nickname }}</strong><br><span>ID：{{ f.publicId }}</span> <el-tag v-if="f.blocked" type="danger" size="small">已拉黑</el-tag></div>
          </div>
          <div class="row mt">
            <el-button size="small" type="danger" plain @click="remove(f.userId)">删除</el-button>
            <el-button v-if="!f.blocked" size="small" type="warning" @click="block(f.userId)">拉黑</el-button>
            <el-button v-else size="small" @click="unblock(f.userId)">取消拉黑</el-button>
          </div>
        </div>
        <el-empty v-if="!friends.length" description="暂无好友" />
      </section>
    </div>
    <el-dialog v-model="profileDialog" title="玩家资料" width="min(380px, 92vw)">
      <div v-if="profileUser" class="profile-popup">
        <el-avatar :size="72" :src="profileUser.avatarUrl">{{ profileUser.nickname?.[0] || '玩' }}</el-avatar>
        <h3>{{ profileUser.nickname }}</h3>
        <p>玩家 ID：<strong>{{ profileUser.publicId }}</strong></p>
        <p v-if="profileUser.self"><el-tag>这是你自己</el-tag></p>
        <el-input v-if="!profileUser.self" v-model="message" class="mt" placeholder="申请原因" />
        <el-button v-if="!profileUser.self" class="mt" type="primary" @click="requestFromProfile">添加好友</el-button>
      </div>
    </el-dialog>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { friendApi, userApi } from '../api/modules'
const publicId = ref('')
const found = ref(null)
const message = ref('你好呀，一起玩 FamilySpace 吧')
const requests = ref([])
const friends = ref([])
const profileDialog = ref(false)
const profileUser = ref(null)
function msg(e, fallback='操作失败'){ const d=e?.response?.data; return (typeof d==='string'?d:d?.message)||e?.message||fallback }
async function load(){ requests.value=(await friendApi.pending()).data||[]; friends.value=(await friendApi.list()).data||[] }
async function search(){ try{ found.value=(await userApi.search(publicId.value)).data }catch(e){ found.value=null; ElMessage.error(msg(e,'没有找到该玩家')) } }
async function requestFriend(){ try{ await friendApi.request({ toUserId: found.value.id, message: message.value }); ElMessage.success('申请已发送') }catch(e){ ElMessage.error(msg(e,'申请失败')) } }
function openProfile(user){ profileUser.value=user; profileDialog.value=true }
async function requestFromProfile(){ try{ await friendApi.request({ toUserId: profileUser.value.id || profileUser.value.userId, message: message.value }); ElMessage.success('申请已发送'); profileDialog.value=false }catch(e){ ElMessage.error(msg(e,'申请失败')) } }
async function accept(id){ await friendApi.accept(id); ElMessage.success('已同意'); await load() }
async function reject(id){ await friendApi.reject(id); ElMessage.success('已拒绝'); await load() }
async function remove(id){ await ElMessageBox.confirm('确定删除该好友吗？','删除好友'); await friendApi.remove(id); ElMessage.success('已删除'); await load() }
async function block(id){ await friendApi.block(id); ElMessage.success('已拉黑'); await load() }
async function unblock(id){ await friendApi.unblock(id); ElMessage.success('已取消拉黑'); await load() }
onMounted(load)
</script>

<style scoped>
.clickable-avatar{cursor:pointer;transition:transform .15s ease}.clickable-avatar:hover{transform:scale(1.08)}.profile-popup{text-align:center}.profile-popup h3{margin:12px 0 6px}
</style>
