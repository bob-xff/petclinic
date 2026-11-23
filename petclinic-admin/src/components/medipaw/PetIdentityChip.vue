<template>
  <div class="pet-identity-chip">
    <!-- 物种专属底托头像 -->
    <div class="species-avatar-box" :class="normalizedSpecies">
      <span class="species-icon">{{ speciesEmoji }}</span>
    </div>

    <!-- 宠物名称与品种 -->
    <div class="pet-info-text">
      <div class="name-row">
        <span class="pet-name">{{ name || '爱宠' }}</span>
        <!-- 性别与绝育微标 -->
        <span class="gender-neutered-pill" :class="genderClass">
          {{ genderText }} {{ neutered ? '已绝育' : '未绝育' }}
        </span>
      </div>

      <div class="breed-age-row">
        <span class="breed-text">{{ breed || speciesText }}</span>
        <el-tooltip :content="humanAgeTooltip" placement="top" :show-after="200">
          <span class="age-badge">{{ ageText }}</span>
        </el-tooltip>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  species: {
    type: String,
    default: 'CANINE' // 'CANINE' | 'FELINE' | 'EXOTIC' | '犬' | '猫' | '异宠'
  },
  name: {
    type: String,
    default: ''
  },
  breed: {
    type: String,
    default: ''
  },
  gender: {
    type: [Number, String],
    default: 1 // 1 / 'M' (公), 2 / 'F' (母)
  },
  neutered: {
    type: Boolean,
    default: true
  },
  ageMonths: {
    type: Number,
    default: 24
  }
})

const normalizedSpecies = computed(() => {
  const s = String(props.species || '').toUpperCase()
  if (s.includes('CAT') || s.includes('猫') || s.includes('FELINE')) return 'cat'
  if (s.includes('EXOTIC') || s.includes('异宠') || s.includes('兔') || s.includes('鸟')) return 'exotic'
  return 'dog'
})

const speciesEmoji = computed(() => {
  if (normalizedSpecies.value === 'cat') return '🐱'
  if (normalizedSpecies.value === 'exotic') return '🐰'
  return '🐕'
})

const speciesText = computed(() => {
  if (normalizedSpecies.value === 'cat') return '猫科'
  if (normalizedSpecies.value === 'exotic') return '异宠科'
  return '犬科'
})

const genderClass = computed(() => {
  const isMale = props.gender === 1 || props.gender === 'M' || props.gender === '公'
  if (isMale) {
    return props.neutered ? 'male-neutered' : 'male-intact'
  } else {
    return props.neutered ? 'female-neutered' : 'female-intact'
  }
})

const genderText = computed(() => {
  const isMale = props.gender === 1 || props.gender === 'M' || props.gender === '公'
  return isMale ? '♂' : '♀'
})

const ageText = computed(() => {
  const m = props.ageMonths || 24
  const y = Math.floor(m / 12)
  const rem = m % 12
  if (y <= 0) return `${rem}月龄`
  if (rem === 0) return `${y}岁`
  return `${y}岁${rem}月`
})

const humanAgeTooltip = computed(() => {
  const m = props.ageMonths || 24
  // 简易犬猫人类年龄折算法：第1年≈15岁，第2年≈24岁，之后每年+4岁
  let humanAge = 15
  if (m <= 12) humanAge = Math.round((m / 12) * 15)
  else if (m <= 24) humanAge = 15 + Math.round(((m - 12) / 12) * 9)
  else humanAge = 24 + Math.round(((m - 24) / 12) * 4)

  return `${ageText.value} · 相当于人类 ${humanAge} 岁`
})
</script>

<style scoped lang="scss">
.pet-identity-chip {
  display: inline-flex;
  align-items: center;
  gap: 10px;

  .species-avatar-box {
    width: 40px;
    height: 40px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22px;
    flex-shrink: 0;
    transition: transform 0.2s;

    &.dog {
      background: #E6F4F1;
      border: 1px solid #A7D7D2;
    }
    &.cat {
      background: #FFFBEB;
      border: 1px solid #FDE68A;
    }
    &.exotic {
      background: #F3E8FF;
      border: 1px solid #DDD6FE;
    }
  }

  .pet-info-text {
    display: flex;
    flex-direction: column;
    gap: 3px;

    .name-row {
      display: flex;
      align-items: center;
      gap: 6px;

      .pet-name {
        font-weight: 700;
        font-size: 15px;
        color: #0F172A;
      }

      .gender-neutered-pill {
        font-size: 11px;
        padding: 1px 6px;
        border-radius: 4px;
        font-weight: 600;

        &.male-neutered {
          background: #F1F5F9;
          color: #475569;
        }
        &.male-intact {
          background: #EFF6FF;
          color: #2563EB;
        }
        &.female-neutered {
          background: #F1F5F9;
          color: #475569;
        }
        &.female-intact {
          background: #FDF2F8;
          color: #DB2777;
          border: 1px solid #FBCFE8;
        }
      }
    }

    .breed-age-row {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 12px;
      color: #64748B;

      .age-badge {
        background: #F8FAFC;
        border: 1px solid #E2E8F0;
        padding: 0 5px;
        border-radius: 4px;
        cursor: pointer;
        font-variant-numeric: tabular-nums;
        font-size: 11px;
      }
    }
  }
}
</style>
