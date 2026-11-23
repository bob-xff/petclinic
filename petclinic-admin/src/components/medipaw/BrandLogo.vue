<template>
  <div class="medipaw-brand-logo" :class="[variant, size]">
    <!-- 核心标准矢量 Logo 图标 (40x40 标准视图) -->
    <svg :width="iconSize" :height="iconSize" viewBox="0 0 40 40" fill="none" xmlns="http://www.w3.org/2000/svg" class="logo-svg">
      <!-- 圆角盾形医疗底托 -->
      <rect width="40" height="40" rx="11" fill="url(#medipaw_grad)"/>
      <!-- 极简负空间医疗十字背景微光 -->
      <path d="M20 7.5V32.5M7.5 20H32.5" stroke="white" stroke-opacity="0.16" stroke-width="5" stroke-linecap="round"/>
      <!-- 宠物三趾肉垫 -->
      <circle cx="13.5" cy="15.5" r="2.6" fill="#FFFFFF"/>
      <circle cx="20" cy="12.5" r="2.8" fill="#FFFFFF"/>
      <circle cx="26.5" cy="15.5" r="2.6" fill="#FFFFFF"/>
      <!-- 掌心（融合心形与临床守护意象） -->
      <path d="M13.2 24.2C13.2 20.8 16.2 18.8 20 18.8C23.8 18.8 26.8 20.8 26.8 24.2C26.8 27.1 24.4 28.8 22.1 28.5C21.2 28.4 20.6 28.1 20 28.1C19.4 28.1 18.8 28.4 17.9 28.5C15.6 28.8 13.2 27.1 13.2 24.2Z" fill="#FFFFFF"/>
      <!-- 掌心暖阳生命光点 -->
      <circle cx="20" cy="23.8" r="2.2" fill="#F59E0B"/>
      <defs>
        <linearGradient id="medipaw_grad" x1="0" y1="0" x2="40" y2="40" gradientUnits="userSpaceOnUse">
          <stop stop-color="#0F9486"/>
          <stop offset="1" stop-color="#0A645B"/>
        </linearGradient>
      </defs>
    </svg>

    <!-- 文本部分（若非仅图标态） -->
    <div v-if="variant !== 'icon'" class="brand-text-wrap">
      <span class="brand-title">小萌宠门诊</span>
      <span class="brand-subtitle">MEDIPAW CLINIC</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  variant: {
    type: String,
    default: 'full' // 'full' | 'icon' | 'dark'
  },
  size: {
    type: String,
    default: 'medium' // 'small' (32px) | 'medium' (38px) | 'large' (46px)
  }
})

const iconSize = computed(() => {
  if (props.size === 'small') return 32
  if (props.size === 'large') return 46
  return 38
})
</script>

<style scoped lang="scss">
.medipaw-brand-logo {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  user-select: none;

  .logo-svg {
    flex-shrink: 0;
    filter: drop-shadow(0 2px 4px rgba(13, 122, 111, 0.15));
    transition: transform 0.2s ease;
  }

  &:hover .logo-svg {
    transform: scale(1.04);
  }

  .brand-text-wrap {
    display: flex;
    flex-direction: column;
    justify-content: center;
    line-height: 1.15;

    .brand-title {
      font-size: 17px;
      font-weight: 800;
      color: #0F172A;
      letter-spacing: 0.06em;
      white-space: nowrap;
    }

    .brand-subtitle {
      font-size: 9px;
      font-weight: 700;
      color: #0D7A6F;
      letter-spacing: 0.14em;
      font-family: 'Inter', sans-serif;
      margin-top: 2px;
      white-space: nowrap;
    }
  }

  /* 深色模式（如大屏） */
  &.dark {
    .logo-svg {
      filter: drop-shadow(0 0 16px rgba(45, 212, 191, 0.4));
    }
    .brand-text-wrap {
      .brand-title {
        color: #F8FAFC;
        text-shadow: 0 0 10px rgba(255, 255, 255, 0.2);
      }
      .brand-subtitle {
        color: #5EEAD4;
      }
    }
  }
}
</style>
