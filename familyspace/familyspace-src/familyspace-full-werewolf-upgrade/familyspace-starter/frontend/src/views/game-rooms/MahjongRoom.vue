<template>
  <div class="mahjong-page">
    <section class="mahjong-hero">
      <h1>大众麻将对局</h1>
      <p>已修复回合流程：必须先摸牌，再选择手牌；第一次点击只抬起预览，第二次点击才确认打出，避免误触。</p>
    </section>

    <section class="mahjong-layout">
      <div class="card table-card">
        <div class="room-head">
          <div>
            <h2>{{ detail.room.roomName }}</h2>
            <p>
              房间号：<strong>{{ detail.room.roomCode }}</strong>
              牌墙：{{ wall.length }} 张
              当前：{{ playerName(current) }}
              阶段：<el-tag :type="finished ? 'warning' : drawnThisTurn ? 'success' : 'info'">{{ phaseText }}</el-tag>
            </p>
          </div>
          <div class="row">
            <el-button @click="newRound">重新开局</el-button>
            <el-button type="danger" plain @click="finishGame">结束对局</el-button>
            <el-button @click="router.push('/games')">返回大厅</el-button>
          </div>
        </div>

        <el-alert class="mt" :type="finished ? 'warning' : current === 0 ? 'success' : 'info'" :title="message" :closable="false" show-icon />
        <div v-if="botThinking" class="thinking-banner">🤖 Bot 正在思考中，请稍等...</div>

        <div class="mahjong-table">
          <div class="bot-seat top">
            <div class="bot-avatar">北</div>
            <b>Bot-2</b>
            <span>{{ hands[2].length }} 张</span>
          </div>

          <div class="middle-row">
            <div class="bot-seat left">
              <div class="bot-avatar">西</div>
              <b>Bot-1</b>
              <span>{{ hands[1].length }} 张</span>
            </div>

            <div class="discard-pool">
              <h3>弃牌池</h3>
              <div class="discard-tiles">
                <span v-for="(t,i) in discards" :key="i" class="mj-tile mini" :class="tileClass(t)">{{ tileText(t) }}</span>
              </div>
            </div>

            <div class="bot-seat right">
              <div class="bot-avatar">东</div>
              <b>Bot-3</b>
              <span>{{ hands[3].length }} 张</span>
            </div>
          </div>
        </div>

        <div class="my-hand">
          <div class="hand-toolbar">
            <b>我的手牌</b>
            <el-button size="small" type="primary" :disabled="!canDraw" @click="drawTile">摸牌</el-button>
            <el-button size="small" type="success" :disabled="finished" @click="checkHu">检查胡牌</el-button>
            <span class="hint">{{ handHint }}</span>
          </div>

          <div class="tiles">
            <button
              v-for="(t,i) in hands[0]"
              :key="`${t}-${i}`"
              class="mj-tile hand-tile"
              :class="[tileClass(t), { selected: selectedIndex === i, disabled: !canSelectTile }]"
              :disabled="!canSelectTile"
              @click="selectOrDiscard(i)"
            >
              <span>{{ tileText(t) }}</span>
            </button>
          </div>
        </div>
      </div>

      <aside class="card info-card">
        <!-- 人机设置 -->
        <div class="bot-setup-panel" v-if="(detail?.room?.status || 'WAITING') === 'WAITING'">
          <h4 style="margin:0 0 8px;font-size:0.85rem;color:#8a6a4a">🤖 人机设置</h4>
          <div style="display:flex;align-items:center;gap:8px;margin-bottom:8px">
            <span style="font-size:0.78rem">难度</span>
            <el-select v-model="botDifficulty" size="small" style="width:100px">
              <el-option label="简单" value="SIMPLE" />
              <el-option label="中等" value="MEDIUM" />
              <el-option label="困难" value="HARD" />
              <el-option label="大师" value="MASTER" />
            </el-select>
          </div>
          <div style="display:flex;gap:6px">
            <el-button type="success" size="small" :disabled="botCount >= maxSlots" @click="addBots(1)">补 Bot</el-button>
            <el-button type="danger" size="small" plain :disabled="botCount <= 0" @click="removeBots(1)">删 Bot</el-button>
            <el-button size="small" :disabled="botDifficulty === currentLevel" @click="updateLevel">保存</el-button>
          </div>
          <p style="margin:6px 0 0;font-size:0.75rem;color:#8a6a4a">Bot：{{ botCount }} / 需补 {{ needed }} 人</p>
        </div>
        <h3>操作记录</h3>
        <div class="history"><div v-for="(h,i) in history" :key="i" class="history-item">{{ h }}</div></div>
      </aside>
    </section>

    <!-- 聊天面板 -->
    <GameChatPanel :room-id="props.roomId" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { gameApi } from '../../api/modules'
import GameChatPanel from '../../components/GameChatPanel.vue'

const props=defineProps({ roomId:[String,Number], detail:Object })
const emit=defineEmits(['reload-detail'])

// ── Bot 管理 ──────────────────────
const botDifficulty = ref('SIMPLE')
const currentLevel = computed(() => props.detail?.room?.botLevel || 'SIMPLE')
const botCount = computed(() => (props.detail?.players || []).filter(p => p.bot).length)
const maxSlots = computed(() => Math.max(0, (props.detail?.room?.maxPlayers || 4) - (props.detail?.players || []).length))
const needed = computed(() => Math.max(0, (props.detail?.room?.maxPlayers || 4) - (props.detail?.players || []).length))

async function addBots(n) {
  try { await gameApi.addBots(props.roomId, { botCount: n }); emit('reload-detail'); ElMessage.success(`已补 ${n} 个 Bot`) } catch(e) { ElMessage.error(e?.response?.data?.message||e?.message||'补Bot失败') }
}
async function removeBots(n) {
  try { await gameApi.removeBots(props.roomId, { botCount: n }); emit('reload-detail'); ElMessage.success(`已删 ${n} 个 Bot`) } catch(e) { ElMessage.error(e?.response?.data?.message||e?.message||'删Bot失败') }
}
async function updateLevel() {
  try { await gameApi.updateBotLevel(props.roomId, { botLevel: botDifficulty.value }); emit('reload-detail'); ElMessage.success('Bot难度已更新') } catch(e) { ElMessage.error(e?.response?.data?.message||e?.message||'更新失败') }
}
const router=useRouter()
const tileTypes=['1万','2万','3万','4万','5万','6万','7万','8万','9万','1条','2条','3条','4条','5条','6条','7条','8条','9条','1筒','2筒','3筒','4筒','5筒','6筒','7筒','8筒','9筒','东','南','西','北','中','发','白']
const wall=ref([]), hands=ref([[],[],[],[]]), discards=ref([]), history=ref([]), current=ref(0), drawnThisTurn=ref(false), finished=ref(false), message=ref('请点击"摸牌"开始你的回合。')
const selectedIndex=ref(null)
const botThinking=ref(false)

const phaseText = computed(() => finished.value ? '已结束' : current.value !== 0 ? 'Bot 回合' : drawnThisTurn.value ? '已摸牌，可出牌' : '等待摸牌')
const canDraw = computed(() => current.value === 0 && !drawnThisTurn.value && !finished.value && !botThinking.value)
const canSelectTile = computed(() => current.value === 0 && drawnThisTurn.value && !finished.value && !botThinking.value)
const handHint = computed(() => {
  if (finished.value) return '本局已结束'
  if (current.value !== 0) return '等待 Bot 摸打'
  if (!drawnThisTurn.value) return '必须先摸牌，不能直接出牌'
  return selectedIndex.value === null ? '单击手牌抬起预览，二次点击确认打出' : '再次点击已选中的牌确认打出'
})

function playerName(i){ return i===0?'我':`Bot-${i}` }
function errorMsg(e, fallback='操作失败'){ const d=e?.response?.data; return (typeof d==='string'?d:d?.message)||e?.message||fallback }
function botDelay(){ return 800 + Math.floor(Math.random()*401) }
function makeWall(){ const a=[]; tileTypes.forEach(t=>{ for(let i=0;i<4;i++) a.push(t) }); return a.sort(()=>Math.random()-.5) }
function sortTiles(arr){ const order=Object.fromEntries(tileTypes.map((t,i)=>[t,i])); return arr.sort((a,b)=>order[a]-order[b]) }
async function log(t){ history.value.unshift(t); try{ await gameApi.action(props.roomId,{actionType:'MAHJONG_ACTION',payloadJson:t}) }catch{} }

async function newRound(){
  try { await gameApi.mahjongReset(props.roomId) } catch {}
  wall.value=makeWall(); hands.value=[[],[],[],[]]; discards.value=[]; history.value=[]; finished.value=false; current.value=0; drawnThisTurn.value=false; selectedIndex.value=null; botThinking.value=false
  for(let p=0;p<4;p++){ hands.value[p]=sortTiles(wall.value.splice(0,13)) }
  message.value='新局开始。请先摸牌，再选择一张牌打出。'
  log('大众麻将开局，已洗牌发牌。')
}

async function drawTile(){
  if(!canDraw.value) return
  try { await gameApi.mahjongDraw(props.roomId) } catch(e) { ElMessage.error(errorMsg(e, '当前不能摸牌')); return }
  if(wall.value.length===0){ finishDraw(); return }
  const t=wall.value.shift()
  hands.value[0]=sortTiles([...hands.value[0],t])
  drawnThisTurn.value=true
  selectedIndex.value=null
  message.value=`你摸到 ${t}。请选择一张牌，二次点击确认打出。`
  await log(`我摸牌：${t}`)
}

function selectOrDiscard(index){
  if(!canSelectTile.value) return
  if(selectedIndex.value !== index){
    selectedIndex.value = index
    message.value = `已选择 ${hands.value[0][index]}，再次点击确认打出。`
    return
  }
  discard(index)
}

async function discard(index){
  if(!drawnThisTurn.value){ ElMessage.warning('请先摸牌，再出牌'); return }
  const t=hands.value[0][index]
  try { await gameApi.mahjongDiscard(props.roomId, { tile: t }) } catch(e) { ElMessage.error(errorMsg(e, '当前不能出牌')); return }
  hands.value[0].splice(index,1)
  discards.value.push(t)
  selectedIndex.value=null
  drawnThisTurn.value=false
  await log(`我打出：${t}`)
  if(checkHuSilent(hands.value[0])){ finishWin('我胡牌获胜！'); return }
  current.value=1
  message.value='Bot 正在思考并摸打...'
  botThinking.value=true
  setTimeout(botLoop, botDelay())
}

async function botLoop(){
  if(finished.value) return
  for(let p=1;p<=3;p++){
    if(wall.value.length===0){ finishDraw(); return }
    const draw=wall.value.shift()
    hands.value[p].push(draw)
    if(checkHuSilent(hands.value[p])){ finishWin(`${playerName(p)} 自摸胡牌！`); return }
    const idx=Math.floor(Math.random()*hands.value[p].length)
    const out=hands.value[p].splice(idx,1)[0]
    discards.value.push(out)
    await log(`${playerName(p)} 摸牌并打出：${out}`)
  }
  current.value=0
  drawnThisTurn.value=false
  botThinking.value=false
  message.value='轮到你，请先摸牌。'
}

function checkHu(){ if(checkHuSilent(hands.value[0])) finishWin('我胡牌获胜！'); else ElMessage.info('当前还不能胡牌') }
function finishWin(t){ finished.value=true; botThinking.value=false; message.value=t; log(t); ElMessage.success(t) }
function finishDraw(){ finished.value=true; botThinking.value=false; message.value='牌墙摸完，流局。'; log('牌墙摸完，流局。') }
async function finishGame(){ try { await gameApi.mahjongEnd(props.roomId) } catch {} finished.value=true; botThinking.value=false; message.value='对局已结束'; log('房主结束麻将对局。') }
function tileKey(t){ if(t.length===2 && ['万','条','筒'].includes(t[1])) return t; return t }
function tileText(t){ return t }
function tileClass(t){ if(t.endsWith('万') || ['中'].includes(t)) return 'wan'; if(t.endsWith('条') || ['发'].includes(t)) return 'tiao'; if(t.endsWith('筒')) return 'tong'; return 'zi' }
function checkHuSilent(hand){ const arr=[...hand]; if(arr.length%3!==2) return false; const counts={}; arr.forEach(t=>counts[tileKey(t)]=(counts[tileKey(t)]||0)+1); const vals=Object.values(counts); if(arr.length===14 && vals.filter(v=>v===2).length===7) return true; for(const pair of Object.keys(counts)){ if(counts[pair]>=2){ counts[pair]-=2; if(canFormSets(counts)){ counts[pair]+=2; return true } counts[pair]+=2 } } return false }
function canFormSets(counts){ const keys=Object.keys(counts).filter(k=>counts[k]>0); if(!keys.length) return true; const k=keys[0]; if(counts[k]>=3){ counts[k]-=3; if(canFormSets(counts)){ counts[k]+=3; return true } counts[k]+=3 } if(k.length===2 && ['万','条','筒'].includes(k[1])){ const n=Number(k[0]), suit=k[1], k2=`${n+1}${suit}`, k3=`${n+2}${suit}`; if(n<=7 && counts[k2]>0 && counts[k3]>0){ counts[k]--; counts[k2]--; counts[k3]--; if(canFormSets(counts)){ counts[k]++; counts[k2]++; counts[k3]++; return true } counts[k]++; counts[k2]++; counts[k3]++ } } return false }
onMounted(newRound)
</script>

<style scoped>
/* Styles are now provided by src/styles/games/mahjong.css */
/* Scoped overrides: history panel styling */
.history { max-height: 620px; overflow: auto; }
.history-item { padding: 9px 0; border-bottom: 1px dashed rgba(150,120,90,.25); font-size: 13px; }
.row { display: flex; gap: 8px; flex-wrap: wrap; }
.mt { margin-top: 12px; }
/* 人机设置面板 */
.bot-setup-panel {
  background: linear-gradient(135deg, rgba(240,200,80,0.08), rgba(240,180,60,0.04));
  border: 1px solid rgba(200,150,50,0.2);
  border-radius: 12px;
  padding: 12px;
  margin-bottom: 12px;
}
</style>
