<template>
  <view
    class="pet-card"
    :class="{ 'pet-card--active': active, 'pet-card--clickable': clickable }"
    @tap="handleClick"
  >
    <view class="pet-card__avatar">
      <text v-if="!pet.avatarUrl" class="avatar-emoji">{{ getSpeciesEmoji(pet.species) }}</text>
      <image v-else :src="pet.avatarUrl" mode="aspectFill" class="avatar-img" />
    </view>

    <view class="pet-card__content">
      <view class="pet-card__header">
        <text class="pet-name">{{ pet.name || '未命名宠物' }}</text>
        <text class="pet-gender" :class="genderText === '公' ? 'gender-male' : 'gender-female'">
          {{ genderText === '公' ? '♂' : '♀' }}
        </text>
        <text class="pet-neutered" v-if="pet.isNeutered !== undefined">
          {{ pet.isNeutered ? '已绝育' : '未绝育' }}
        </text>
      </view>

      <view class="pet-card__tags">
        <text class="tag">{{ pet.breed || (speciesType === 'cat' ? '猫咪' : '狗狗') }}</text>
        <text class="tag" v-if="pet.age">{{ pet.age }}</text>
        <text class="tag weight" v-if="pet.weight">{{ pet.weight }} kg</text>
      </view>
    </view>

    <view class="pet-card__action" v-if="showArrow">
      <text class="arrow-icon">›</text>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { getSpeciesEmoji, normalizeGender, normalizeSpecies } from '../utils/pet'

const props = defineProps({
  pet: {
    type: Object,
    required: true,
    default: () => ({})
  },
  active: {
    type: Boolean,
    default: false
  },
  clickable: {
    type: Boolean,
    default: true
  },
  showArrow: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['click'])
const genderText = computed(() => normalizeGender(props.pet?.gender))
const speciesType = computed(() => normalizeSpecies(props.pet?.species))

function handleClick() {
  if (props.clickable) {
    emit('click', props.pet)
  }
}
</script>

<style lang="scss" scoped>
.pet-card {
  display: flex;
  align-items: center;
  background-color: #ffffff;
  border-radius: $radius-lg;
  padding: 24rpx;
  margin-bottom: 20rpx;
  box-shadow: $shadow-base;
  border: 2rpx solid transparent;
  transition: all 0.25s ease;

  &--active {
    border-color: $primary;
    background-color: $primary-light;
  }

  &--clickable:active {
    opacity: 0.9;
    transform: scale(0.99);
  }

  &__avatar {
    width: 100rpx;
    height: 100rpx;
    border-radius: 50rpx;
    background: #FFF0E0;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    margin-right: 20rpx;
    border: 3rpx solid #FFE0C2;

    .avatar-emoji {
      font-size: 52rpx;
    }

    .avatar-img {
      width: 100%;
      height: 100%;
      border-radius: 50%;
    }
  }

  &__content {
    flex: 1;
    overflow: hidden;
  }

  &__header {
    display: flex;
    align-items: center;
    margin-bottom: 12rpx;

    .pet-name {
      font-size: $font-md;
      font-weight: 600;
      color: $text-main;
      margin-right: 12rpx;
    }

    .pet-gender {
      font-size: 24rpx;
      margin-right: 12rpx;
      font-weight: bold;

      &.gender-male {
        color: #1890FF;
      }
      &.gender-female {
        color: #FF69B4;
      }
    }

    .pet-neutered {
      font-size: 20rpx;
      background: #F0F2F5;
      color: $text-secondary;
      padding: 2rpx 10rpx;
      border-radius: $radius-sm;
    }
  }

  &__tags {
    display: flex;
    flex-wrap: wrap;
    gap: 10rpx;

    .tag {
      font-size: $font-xs;
      background: #F7F8FA;
      color: $text-regular;
      padding: 4rpx 14rpx;
      border-radius: $radius-round;

      &.weight {
        color: $primary;
        background: #FFF5EB;
        font-weight: 500;
      }
    }
  }

  &__action {
    padding-left: 16rpx;
    .arrow-icon {
      font-size: 40rpx;
      color: $text-placeholder;
    }
  }
}
</style>
