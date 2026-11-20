<template>
  <el-card class="pet-card" :shadow="hoverable ? 'hover' : 'never'" :class="{ active: selected }">
    <div class="pet-card-content">
      <div class="avatar-box">
        <el-avatar :size="54" :src="pet.avatar || defaultAvatar" class="pet-avatar">
          {{ pet.name?.charAt(0) || '宠' }}
        </el-avatar>
        <span class="gender-badge" :class="pet.gender === 1 ? 'male' : 'female'">
          {{ pet.gender === 1 ? '♂' : '♀' }}
        </span>
      </div>

      <div class="info-box">
        <div class="pet-header">
          <span class="pet-name">{{ pet.name || '未命名宠物' }}</span>
          <el-tag size="small" :type="speciesTagType" effect="light" class="species-tag">
            {{ pet.species || '未知种类' }} · {{ pet.breed || '混血' }}
          </el-tag>
          <el-tag v-if="pet.isNeutered" size="small" type="info" effect="plain">已绝育</el-tag>
        </div>

        <div class="meta-row">
          <span class="meta-item">
            <span class="label">年龄：</span>
            <span>{{ calculateAge(pet.birthDate) }}</span>
          </span>
          <span class="meta-item">
            <span class="label">体重：</span>
            <span class="weight-text">{{ pet.weight ? `${pet.weight} kg` : '未录入' }}</span>
          </span>
          <span class="meta-item" v-if="pet.ownerName">
            <span class="label">主人：</span>
            <span>{{ pet.ownerName }} ({{ pet.ownerPhone || '' }})</span>
          </span>
        </div>

        <div class="tag-row" v-if="pet.allergyHistory">
          <el-tag size="small" type="danger" effect="plain">
            过敏史：{{ pet.allergyHistory }}
          </el-tag>
        </div>
      </div>

      <div class="action-box" v-if="$slots.action">
        <slot name="action" :pet="pet" />
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { computed } from 'vue'
import dayjs from 'dayjs'

const props = defineProps({
  pet: {
    type: Object,
    required: true,
    default: () => ({})
  },
  hoverable: {
    type: Boolean,
    default: true
  },
  selected: {
    type: Boolean,
    default: false
  }
})

const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const speciesTagType = computed(() => {
  if (!props.pet.species) return 'info'
  if (props.pet.species.includes('犬') || props.pet.species.includes('狗')) return 'primary'
  if (props.pet.species.includes('猫')) return 'warning'
  return 'success'
})

const calculateAge = (birthDate) => {
  if (!birthDate) return '未知'
  const diffMonths = dayjs().diff(dayjs(birthDate), 'month')
  if (diffMonths < 12) {
    return `${Math.max(diffMonths, 1)}个月`
  }
  const years = Math.floor(diffMonths / 12)
  const remainderMonths = diffMonths % 12
  return remainderMonths > 0 ? `${years}岁${remainderMonths}月` : `${years}岁`
}
</script>

<style scoped lang="scss">
.pet-card {
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  transition: all 0.2s ease-in-out;
  margin-bottom: 12px;

  &.active {
    border-color: #2563eb;
    background-color: #eff6ff;
  }

  :deep(.el-card__body) {
    padding: 12px 14px;
  }
}

.pet-card-content {
  display: flex;
  align-items: center;
  gap: 14px;
}

.avatar-box {
  position: relative;
  flex-shrink: 0;

  .pet-avatar {
    background-color: #e0e7ff;
    color: #3730a3;
    font-weight: 600;
  }

  .gender-badge {
    position: absolute;
    bottom: -2px;
    right: -2px;
    width: 18px;
    height: 18px;
    border-radius: 50%;
    color: #fff;
    font-size: 11px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 2px solid #fff;

    &.male {
      background-color: #3b82f6;
    }

    &.female {
      background-color: #ec4899;
    }
  }
}

.info-box {
  flex: 1;
  min-width: 0;

  .pet-header {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 6px;

    .pet-name {
      font-size: 15px;
      font-weight: 600;
      color: #1e293b;
    }
  }

  .meta-row {
    font-size: 12px;
    color: #64748b;
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    margin-bottom: 4px;

    .meta-item {
      .label {
        color: #94a3b8;
      }
      .weight-text {
        font-weight: 600;
        color: #0f172a;
      }
    }
  }

  .tag-row {
    margin-top: 4px;
  }
}

.action-box {
  flex-shrink: 0;
}
</style>
