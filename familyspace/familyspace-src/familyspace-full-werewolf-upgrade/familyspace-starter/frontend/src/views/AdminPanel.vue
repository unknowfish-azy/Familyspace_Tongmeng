<template>
  <div class="page admin-page">
    <section class="hero"><h1>管理员权限中心</h1><p>终极管理员可分派/撤回管理员、换绑和重置；分派管理员可封禁、禁言、审核申诉。普通用户没有此页面。</p></section>
    <section class="grid mt">
      <div class="card"><h3>用户管理</h3><el-button @click="loadUsers">刷新用户</el-button><div class="admin-list"><div v-for="u in users" :key="u.id" class="admin-row"><b>{{ u.publicId }}</b><span>{{ u.email }}</span><el-tag>{{ u.role }}</el-tag><el-tag :type="u.status===1?'success':'danger'">{{ u.status===1?'正常':'封禁' }}</el-tag><el-button size="small" type="danger" @click="ban(u)">封禁</el-button><el-button size="small" @click="unban(u)">解封</el-button><el-button size="small" @click="mute(u)">禁言</el-button></div></div></div>
      <div class="card"><h3>分派管理员</h3><el-input v-model="assign.publicId" placeholder="指定 ID，可空" class="mb"/><el-input v-model="assign.email" placeholder="绑定邮箱" class="mb"/><el-input v-model="assign.password" placeholder="初始密码" type="password" show-password class="mb"/><el-button type="danger" @click="assignAdmin">由终极管理员分派</el-button><el-divider/><el-input v-model="revokeId" placeholder="撤回管理员 ID" class="mb"/><el-button @click="revokeAdmin">撤回授权并重置密码</el-button></div>
      <div class="card"><h3>申诉审核</h3><el-button @click="loadAppeals">刷新申诉</el-button><div v-for="a in appeals" :key="a.id" class="appeal"><b>{{ a.publicId }}</b><p>{{ a.reason }}</p><small>{{ a.status }}</small><div class="row"><el-button size="small" type="success" @click="handleAppeal(a,'APPROVED')">解除封禁</el-button><el-button size="small" @click="handleAppeal(a,'REJECTED')">驳回</el-button></div></div></div>
      <div class="card"><h3>AI 助手体系</h3><el-select v-model="ai.scene" class="mb"><el-option label="通用陪聊" value="general"/><el-option label="五子棋" value="gomoku"/><el-option label="麻将" value="mahjong"/><el-option label="狼人杀" value="werewolf"/></el-select><el-input v-model="ai.message" type="textarea" :rows="4" placeholder="输入问题或战术场景"/><el-button class="mt" type="primary" @click="askAi">询问 AI</el-button><p class="ai-reply">{{ aiReply }}</p></div>
<div class="card"><h3>🧹 房间清理</h3><el-button @click="loadRoomStats" size="small">刷新房间统计</el-button><div v-if="roomData" style="margin:10px 0"><el-tag>总数：{{ roomData.total }}</el-tag><el-tag type="success">等待中：{{ roomData.waiting }}</el-tag><el-tag type="warning">游戏中：{{ roomData.playing }}</el-tag><el-tag type="info">已结束：{{ roomData.finished }}</el-tag></div><div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px"><el-button type="danger" size="small" @click="cleanup('finished')">清理已结束房间</el-button><el-button type="warning" size="small" @click="cleanup('idle')">清理超30分钟闲置</el-button><el-button type="danger" size="small" @click="cleanup('all-idle')">清理全部闲置+已结束</el-button></div><div v-if="roomData?.idleRooms?.length" class="idle-room-list"><div v-for="r in roomData.idleRooms" :key="r.id" class="idle-room-row"><span>[{{ r.gameCode }}] {{ r.roomName }}</span><el-tag size="small" :type="r.status==='PLAYING'?'warning':'info'">{{ r.status==='PLAYING'?'游戏中':r.status==='WAITING'?'等待中':'已结束' }}</el-tag><span>{{ r.players }}人</span><el-tag v-if="r.idle" size="small" type="danger">闲置</el-tag><el-button size="small" type="danger" @click="removeOneRoom(r.id)">删除</el-button></div></div><p v-else style="color:#999">暂无闲置房间</p></div>
    </section>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../api/modules'
const users=ref([]), appeals=ref([]), aiReply=ref(''), roomData=ref(null)
const assign=reactive({ publicId:'', email:'', password:'' })
const revokeId=ref('')
const ai=reactive({ scene:'general', message:'' })
function msg(e,f='失败'){const d=e?.response?.data;return (typeof d==='string'?d:d?.message)||e?.message||f}
async function loadUsers(){ users.value=(await adminApi.users()).data||[] }
async function loadAppeals(){ appeals.value=(await adminApi.appeals()).data||[] }
async function assignAdmin(){ try{ await adminApi.assignAdmin(assign); ElMessage.success('已分派管理员'); await loadUsers() }catch(e){ElMessage.error(msg(e))} }
async function revokeAdmin(){ try{ await adminApi.revokeAdmin(revokeId.value); ElMessage.success('已撤回授权'); await loadUsers() }catch(e){ElMessage.error(msg(e))} }
async function ban(u){ const { value }=await ElMessageBox.prompt('封禁原因','封禁用户'); try{ await adminApi.ban({ publicId:u.publicId, reason:value }); await loadUsers() }catch(e){ElMessage.error(msg(e))} }
async function unban(u){ try{ await adminApi.unban(u.publicId); await loadUsers() }catch(e){ElMessage.error(msg(e))} }
async function mute(u){ try{ await adminApi.mute({ publicId:u.publicId, minutes:60, reason:'违规发言' }); await loadUsers() }catch(e){ElMessage.error(msg(e))} }
async function handleAppeal(a,status){ try{ await adminApi.handleAppeal(a.id,{status,reply:status==='APPROVED'?'申诉通过':'申诉驳回'}); await loadAppeals(); await loadUsers() }catch(e){ElMessage.error(msg(e))} }
async function askAi(){ const res=await adminApi.aiChat(ai); aiReply.value=res.data.reply }
async function loadRoomStats(){ try { roomData.value=(await adminApi.roomStats()).data } catch(e) { ElMessage.error(msg(e)) } }
async function cleanup(mode){ try { const r=(await adminApi.cleanupRooms(mode)).data; ElMessage.success(r.message); await loadRoomStats() } catch(e) { ElMessage.error(msg(e)) } }
async function removeOneRoom(id){ try { await ElMessageBox.confirm('确定删除该房间？','删除房间',{confirmButtonText:'删除',cancelButtonText:'取消',type:'warning'}); const r=(await adminApi.adminDeleteRoom(id)).data; ElMessage.success(r.message); await loadRoomStats() } catch(e) { if(e!=='cancel'&&e!=='close') ElMessage.error(msg(e)) } }
onMounted(()=>{loadUsers(); loadAppeals(); loadRoomStats()})
</script>
<style scoped>
.admin-list{margin-top:12px}
.admin-row,.appeal{padding:12px;margin-top:10px;border-radius:16px;background:#fffaf0;display:flex;gap:10px;align-items:center;flex-wrap:wrap}
.appeal{display:block}
.mb{margin-bottom:10px}
.ai-reply{white-space:pre-wrap;color:#5d4d3d;background:#fffaf0;border-radius:16px;padding:12px}
.admin-page .grid{grid-template-columns:repeat(auto-fit,minmax(320px,1fr))}
.idle-room-list{max-height:360px;overflow-y:auto;margin-top:8px}
.idle-room-row{display:flex;align-items:center;gap:8px;padding:8px;margin-top:6px;border-radius:12px;background:#fffaf0;font-size:0.82rem;flex-wrap:wrap}
@media(max-width:760px){
  .admin-row{align-items:flex-start;flex-direction:column}
  .admin-row .el-button{width:100%}
  .admin-page .grid{grid-template-columns:1fr}
  .mb :deep(.el-input){width:100% !important}
  .idle-room-row{flex-direction:column;align-items:flex-start}
}
</style>
