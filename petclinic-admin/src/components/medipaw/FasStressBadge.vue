<template>
  <span class="fas-stress-badge" :class="normalizedLevel">
    <span class="icon">{{ badgeConfig.icon }}</span>
    <span class="text">{{ badgeConfig.text }}</span>
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  level: {
    type: String,
    default: 'LOW' // 'LOW' | 'MEDIUM' | 'HIGH' | '1' | '2' | '3'
  }
})

const normalizedLevel = computed(() => {
  const l = String(props.level || 'LOW').toUpperCase()
  if (l === 'HIGH' || l === '3' || l.includes('高') || l.includes('咬') || l.includes('攻击')) return 'high'
  if (l === 'MEDIUM' || l === '2' || l.includes('中') || l.includes('胆小') || l.includes('应激')) return 'medium'
  return 'low'
})

const badgeConfig = computed(() => {
  if (normalizedLevel.value === 'high') {
    return {
      icon: '⚠️',
      text: '具攻击性 · 需戴防咬圈/双人保定'
    }
  }
  if (normalizedLevel.value === 'medium') {
    return {
      icon: '▲',
      text: '胆小易应激 · 需轻声缓动'
    }
  }
  return {
    icon: '●',
    text: '亲人温顺'
  }
})
</script>

<style scoped lang="scss">
.fas-stress-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 8px;
  border-radius: 4px;
  font-size: 11.5px;
  font-weight: 600;
  white-space: nowrap;
  user-select: none;

  .icon {
    font-size: 11px;
    line-height: 1;
  }

  &.low {
    background: #ECFDF5;
    color: #059669;
    border: 1px solid #A7F3D0;
  }

  &.medium {
    background: #FFFBEB;
    color: #D97706;
    border: 1px solid #FDE68A;
  }

  &.high {
    background: #FEF2F2;
    color: #DC2626;
    border: 1px solid #FCA5A5;
    box-shadow: 0 0 4px rgba(220, 38, 38, 0.15);
  }
}
</style>
