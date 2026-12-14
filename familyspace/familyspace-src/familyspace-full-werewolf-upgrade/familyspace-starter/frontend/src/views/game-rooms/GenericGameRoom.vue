<template>
  <div class="page">
    <section class="hero">
      <h1>{{ gameName(detail.room.gameCode) }}对局</h1>
      <p>当前提供通用对局占位，后续可继续扩展完整规则。</p>
    </section>

    <section class="card mt">
      <h2>{{ detail.room.roomName }}</h2>
      <p>房间号：<strong>{{ detail.room.roomCode }}</strong></p>
      <p>游戏：{{ gameName(detail.room.gameCode) }}</p>
      <p>状态：{{ statusName(detail.room.status) }} / 人数：{{ detail.room.currentPlayers }}/{{ detail.room.maxPlayers }}</p>
      <el-alert type="info" :closable="false" show-icon title="该游戏暂未绑定专属对局组件，可在这里继续扩展棋盘、牌桌、身份流程和回放。" />
      <h3 class="mt">玩家</h3>
      <div v-for="p in detail.players" :key="p.id" class="post">
        {{ p.nickname }} / 座位 {{ p.seatNo }} / {{ p.bot ? '机器人' : '真人玩家' }}
      </div>
      <el-button class="mt" @click="router.push('/games')">返回大厅</el-button>
    </section>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
const router = useRouter()
defineProps({ roomId: [String, Number], detail: Object })
function gameName(code){ return {GOMOKU:'五子棋',CHINESE_CHESS:'中国象棋',DOUDIZHU:'斗地主',MAHJONG:'大众麻将',WEREWOLF:'狼人杀'}[code]||code }
function statusName(status){ return {WAITING:'等待中',PLAYING:'游戏中',FINISHED:'已结束'}[status]||status }
</script>
