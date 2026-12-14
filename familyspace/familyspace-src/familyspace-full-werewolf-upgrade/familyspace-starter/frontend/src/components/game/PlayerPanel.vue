<template>
  <div class="player-panel" :class="[side, { current: isCurrent }]">
    <div class="panel-head">
      <div class="panel-avatar">{{ player.name.slice(0, 1) }}</div>
      <div class="panel-info">
        <b>{{ player.name }}</b>
        <span>{{ player.tag }} · {{ handCount }} 张</span>
      </div>
      <span v-if="isLandlord" class="landlord-badge">
        <span class="landlord-crown">&#x1F451;</span> 地主
      </span>
      <span v-else class="landlord-badge farmer-badge">农民</span>
    </div>
    <div class="hand-cards-back">
      <div
        v-for="n in Math.min(handCount, 12)"
        :key="n"
        class="mini-card-back"
      />
    </div>
    <div class="played-mini">
      <template v-if="lastCards && lastCards.length">
        <PokerCard
          v-for="c in lastCards"
          :key="c.id"
          :card="c"
          mini
        />
      </template>
      <span v-else class="no-play-text">暂无出牌</span>
    </div>
  </div>
</template>

<script setup>
import PokerCard from './PokerCard.vue'

defineProps({
  player: { type: Object, required: true },
  handCount: { type: Number, default: 0 },
  isLandlord: { type: Boolean, default: false },
  isCurrent: { type: Boolean, default: false },
  lastCards: { type: Array, default: () => [] },
  side: { type: String, default: 'left' }
})
</script>

<style scoped>
.panel-info b {
  display: block;
  font-size: var(--font-size-sm);
}
.panel-info span {
  display: block;
  font-size: var(--font-size-xs);
  opacity: 0.6;
}
.farmer-badge {
  background: rgba(255, 255, 255, 0.15);
  color: rgba(255, 255, 255, 0.8);
}
.no-play-text {
  font-size: 12px;
  opacity: 0.5;
}
</style>
