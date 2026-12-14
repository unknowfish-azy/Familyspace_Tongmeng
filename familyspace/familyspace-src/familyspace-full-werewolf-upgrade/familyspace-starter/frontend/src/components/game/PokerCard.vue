<template>
  <button
    v-if="card"
    class="poker-card"
    :class="cardClasses"
    :style="dealStyle"
    @click="$emit('click')"
  >
    <div class="card-corner">
      <span class="rank">{{ displayRank(card.rank) }}</span>
      <span class="suit">{{ displaySuit(card) }}</span>
    </div>
    <div class="card-center">{{ displaySuit(card) }}</div>
  </button>
  <div v-else class="poker-card card-back" :class="{ mini, small }" />
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  card: { type: Object, default: null },
  mini: { type: Boolean, default: false },
  small: { type: Boolean, default: false },
  selectable: { type: Boolean, default: false },
  selected: { type: Boolean, default: false },
  dealDelay: { type: Number, default: 0 }
})

defineEmits(['click'])

const ranks = ['3', '4', '5', '6', '7', '8', '9', '10', 'J', 'Q', 'K', 'A', '2', 'SJ', 'BJ']

function rankValue(r) { return ranks.indexOf(r) }

function displayRank(r) {
  if (r === 'SJ') return '小'
  if (r === 'BJ') return '大'
  return r
}

function displaySuit(c) {
  if (c.rank === 'SJ') return 'J'
  if (c.rank === 'BJ') return 'J'
  return c.suit
}

const cardClasses = computed(() => {
  if (!props.card) return {}
  const c = props.card
  const isJoker = c.rank === 'SJ' || c.rank === 'BJ'
  const isRed = c.suit === '♥' || c.suit === '♦' || c.rank === 'BJ'
  return {
    red: !isJoker && isRed,
    black: !isJoker && !isRed,
    'joker-red': c.rank === 'BJ',
    'joker-black': c.rank === 'SJ',
    mini: props.mini,
    small: props.small,
    selected: props.selected,
    selectable: props.selectable
  }
})

const dealStyle = computed(() => {
  if (props.dealDelay <= 0) return {}
  return {
    '--deal-from-x': (Math.random() - 0.5) * 400,
    '--deal-from-y': -200 - Math.random() * 200,
    '--deal-rot': (Math.random() - 0.5) * 60,
    animation: `cardDeal 0.35s ease-out ${props.dealDelay}ms both`
  }
})
</script>
