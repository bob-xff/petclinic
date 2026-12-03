<template>
  <span class="visit-status-pill" :class="normalizedStatus">
    <span class="dot-indicator" v-if="hasDot"></span>
    <span class="icon" v-if="icon">{{ icon }}</span>
    <span class="label">{{ labelText }}</span>
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    default: 'WAITING'
  }
})

const normalizedStatus = computed(() => {
  const s = String(props.status || '').toUpperCase()
  if (s === 'BOOKED' || s.includes('约')) return 'booked'
  if (s === 'CALLING' || s.includes('叫号') || s.includes('呼叫')) return 'calling'
  if (s === 'IN_CONSULTATION' || s === 'IN_VISIT' || s.includes('在诊') || s.includes('就诊')) return 'in-visit'
  if (s === 'PENDING_PAY' || s === 'UNPAID' || s.includes('待缴') || s.includes('待付')) return 'pending-pay'
  if (s === 'PASSED' || s === 'MISSED' || s.includes('过号') || s.includes('爽约')) return 'passed'
  if (s === 'COMPLETED' || s === 'PAID' || s.includes('完成') || s.includes('已结')) return 'completed'
  return 'waiting'
})

const hasDot = computed(() => {
  return normalizedStatus.value === 'waiting'
})

const icon = computed(() => {
  if (normalizedStatus.value === 'calling') return '📢'
  if (normalizedStatus.value === 'completed') return '✓'
  if (normalizedStatus.value === 'passed') return '⚠️'
  return ''
})

const labelText = computed(() => {
  switch (normalizedStatus.value) {
    case 'booked': return '已预约'
    case 'waiting': return '候诊中'
    case 'calling': return '呼叫中'
    case 'in-visit': return '就诊中'
    case 'pending-pay': return '待缴费'
    case 'passed': return '已过号'
    case 'completed': return '已完成'
    default: return '候诊中'
  }
})
</script>

<style scoped lang="scss">
.visit-status-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 7px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  line-height: 1.3;
  white-space: nowrap;

  .dot-indicator {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background-color: #0D7A6F;
    box-shadow: 0 0 6px rgba(13, 122, 111, 0.6);
  }

  &.booked {
    background: #EFF6FF;
    color: #2563EB;
    border: 1px solid #BFDBFE;
  }

  &.waiting {
    background: #E6F4F1;
    color: #0D7A6F;
    border: 1px solid #A7D7D2;
  }

  &.calling {
    background: #FFFBEB;
    color: #D97706;
    border: 1px solid #FDE68A;
    animation: mp-pulse-glow 1.6s infinite;
  }

  &.in-visit {
    background: #0D7A6F;
    color: #FFFFFF;
  }

  &.pending-pay {
    background: #FEF3C7;
    color: #B45309;
    border: 1px solid #FCD34D;
  }

  &.passed {
    background: #FEF2F2;
    color: #DC2626;
    border: 1px solid #FCA5A5;
  }

  &.completed {
    background: #ECFDF5;
    color: #059669;
    border: 1px solid #A7F3D0;
  }
}

@keyframes mp-pulse-glow {
  0% { box-shadow: 0 0 0 0 rgba(217, 119, 6, 0.4); }
  70% { box-shadow: 0 0 0 6px rgba(217, 119, 6, 0); }
  100% { box-shadow: 0 0 0 0 rgba(217, 119, 6, 0); }
}
</style>
