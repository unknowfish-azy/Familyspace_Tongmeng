<template>
  <component
    v-if="detail"
    :is="roomComponent"
    :room-id="roomId"
    :detail="detail"
    @reload-detail="loadDetail"
  />
  <div v-else class="page">
    <section class="hero">
      <h1>游戏对局加载中...</h1>
      <p>正在同步房间、座位、Bot 与对局状态。</p>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { gameApi } from '../api/modules'
import GomokuRoom from './game-rooms/GomokuRoom.vue'
import ChineseChessRoom from './game-rooms/ChineseChessRoom.vue'
import DoudizhuRoom from './game-rooms/DoudizhuRoom.vue'
import MahjongRoom from './game-rooms/MahjongRoom.vue'
import WerewolfRoom from './game-rooms/WerewolfRoom.vue'
import GenericGameRoom from './game-rooms/GenericGameRoom.vue'

const route = useRoute()
const roomId = route.params.id
const detail = ref(null)

const componentMap = {
  GOMOKU: GomokuRoom,
  CHINESE_CHESS: ChineseChessRoom,
  DOUDIZHU: DoudizhuRoom,
  MAHJONG: MahjongRoom,
  WEREWOLF: WerewolfRoom
}

const roomComponent = computed(() => componentMap[detail.value?.room?.gameCode] || GenericGameRoom)

function msg(e, fallback = '加载对局失败') {
  const data = e?.response?.data
  return (typeof data === 'string' ? data : data?.message) || e?.message || fallback
}

async function loadDetail() {
  try {
    detail.value = (await gameApi.room(roomId)).data
  } catch (e) {
    ElMessage.error(msg(e))
  }
}

watch(detail, value => {
  if (value?.room?.gameCode) {
    localStorage.setItem('familyspace_current_game', value.room.gameCode)
    localStorage.setItem('familyspace_current_room_id', String(value.room.id))
    window.dispatchEvent(new CustomEvent('familyspace:game-context', { detail: value.room }))
  }
}, { immediate: true })

onMounted(loadDetail)
</script>
