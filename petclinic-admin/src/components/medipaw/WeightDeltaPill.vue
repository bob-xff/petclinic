<template>
  <span class="weight-delta-pill num-tabular" :class="statusClass">
    <span class="weight-value">{{ currentKg ? currentKg.toFixed(2) : '--' }} kg</span>
    <span class="delta-text" v-if="lastKg && currentKg">
      ({{ deltaText }})
    </span>
    <span class="delta-text empty" v-else-if="!lastKg">
      (初诊称重)
    </span>
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  currentKg: {
    type: Number,
    default: 0
  },
  lastKg: {
    type: Number,
    default: null
  },
  idealRange: {
    type: Array,
    default: () => [10, 14]
  }
})

const deltaRate = computed(() => {
  if (!props.lastKg || !props.currentKg) return 0
  return ((props.currentKg - props.lastKg) / props.lastKg) * 100
})

const deltaDiffKg = computed(() => {
  if (!props.lastKg || !props.currentKg) return 0
  return props.currentKg - props.lastKg
})

const statusClass = computed(() => {
  if (!props.lastKg) return 'normal'
  if (deltaRate.value <= -8) return 'danger-loss' // 短期骤降预警
  if (deltaRate.value >= 10) return 'warning-gain' // 明显增重
  return 'normal'
})

const deltaText = computed(() => {
  if (!props.lastKg) return '初诊'
  const rate = deltaRate.value
  const diff = deltaDiffKg.value
  if (rate <= -8) {
    return `↓${Math.abs(rate).toFixed(1)}% 近期消瘦预警`
  }
  if (Math.abs(rate) < 2) {
    return '上次 ' + props.lastKg.toFixed(2) + 'kg · 平稳'
  }
  const sign = diff >= 0 ? '+' : ''
  return `上次 ${props.lastKg.toFixed(2)}kg · ${sign}${diff.toFixed(2)}kg (${sign}${rate.toFixed(1)}%)`
})
</script>

<style scoped lang="scss">
.weight-delta-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;

  .weight-value {
    color: #0F172A;
    font-weight: 700;
  }

  .delta-text {
    font-size: 11px;
    font-weight: 500;
  }

  &.normal {
    background: #E6F4F1;
    color: #0D7A6F;
    border: 1px solid #C5E5E2;
    .delta-text {
      color: #0A645B;
    }
  }

  &.danger-loss {
    background: #FEF2F2;
    color: #DC2626;
    border: 1px solid #FCA5A5;
    .delta-text {
      color: #B91C1C;
      font-weight: 700;
    }
  }

  &.warning-gain {
    background: #FFFBEB;
    color: #D97706;
    border: 1px solid #FDE68A;
    .delta-text {
      color: #B45309;
    }
  }
}
</style>
