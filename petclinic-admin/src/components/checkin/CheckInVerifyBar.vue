<template>
  <header class="air-traffic-control-bar mp-card">
    <div class="fast-search-row">
      <div class="search-input-wrap">
        <span class="scan-icon">📷</span>
        <el-input
          ref="quickInputRef"
          :model-value="query"
          placeholder="扫描预约码 (如 AP...) / 输入宠主姓名或宠物名，按 Enter 极速核销..."
          size="large"
          clearable
          class="atc-search-input num-tabular"
          @update:model-value="$emit('update:query', $event)"
          @keyup.enter="$emit('verify')"
        />
      </div>

      <el-button
        type="primary"
        size="large"
        class="verify-action-btn"
        :loading="searching"
        @click="$emit('verify')"
      >
        极速检索核销
      </el-button>

      <el-button
        type="warning"
        plain
        size="large"
        @click="$emit('open-walkin')"
      >
        + 现场无预约挂号
      </el-button>
    </div>

    <transition name="slide-expand">
      <div v-if="matchedAppointment" class="inline-verification-card">
        <div class="verify-left-pet">
          <PetIdentityChip
            :species="matchedAppointment.species"
            :name="matchedAppointment.petName"
            :breed="matchedAppointment.breed"
            :gender="matchedAppointment.gender === 1 ? 'M' : 'F'"
            :neutered="matchedAppointment.isNeutered"
            :age-text="matchedAppointment.age || ''"
          />
          <FasStressBadge :level="matchedAppointment.fasLevel || 'LOW'" />
        </div>

        <div class="verify-center-meta">
          <div class="meta-line">
            <span class="label">预约码:</span>
            <strong class="num-tabular">{{ matchedAppointment.appointCode }}</strong>
            <el-divider direction="vertical" />
            <span class="label">宠主:</span>
            <strong class="num-tabular">{{ matchedAppointment.ownerName }} ({{ maskPhone(matchedAppointment.ownerPhone) }})</strong>
            <el-divider direction="vertical" />
            <span class="label">预约科室:</span>
            <span class="doc-text">{{ matchedAppointment.deptName }} · {{ matchedAppointment.doctorName }}</span>
            <el-divider direction="vertical" />
            <span class="label">时段:</span>
            <span class="slot-text num-tabular">{{ matchedAppointment.appointDate }} {{ matchedAppointment.timeSlot }}</span>
          </div>

          <div class="rule-verdict-line">
            <span class="verdict-tag" :class="punctualityVerdict.type">
              {{ punctualityVerdict.text }}
            </span>

            <div v-if="siblingAppointment" class="multi-pet-alert-chip">
              <span>🐾 检测到同宠主另有待签到预约「{{ siblingAppointment.petName }} · {{ siblingAppointment.timeSlot }}」</span>
              <el-button
                type="primary"
                link
                size="small"
                :loading="submitting"
                @click="$emit('checkin-both')"
              >
                [ 一键同时签到两宠 ]
              </el-button>
            </div>
          </div>
        </div>

        <div class="verify-right-cta">
          <el-button
            type="success"
            size="large"
            class="confirm-atc-btn"
            :loading="submitting"
            @click="$emit('confirm')"
          >
            确认签到并出票 (Enter)
          </el-button>
          <el-button link size="small" @click="$emit('cancel')">取消</el-button>
        </div>
      </div>
    </transition>
  </header>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import PetIdentityChip from '@/components/medipaw/PetIdentityChip.vue'
import FasStressBadge from '@/components/medipaw/FasStressBadge.vue'

defineProps({
  query: { type: String, default: '' },
  searching: { type: Boolean, default: false },
  submitting: { type: Boolean, default: false },
  matchedAppointment: { type: Object, default: null },
  siblingAppointment: { type: Object, default: null },
  punctualityVerdict: { type: Object, default: () => ({ type: 'on-time', text: '' }) }
})

defineEmits(['update:query', 'verify', 'open-walkin', 'confirm', 'checkin-both', 'cancel'])

const quickInputRef = ref(null)

const maskPhone = (phone) => {
  if (!phone || phone.length < 7) return phone || '--'
  return phone.slice(0, 3) + '****' + phone.slice(-4)
}

onMounted(() => {
  quickInputRef.value?.focus()
})
</script>

<style scoped lang="scss">
.air-traffic-control-bar {
  padding: 14px 16px;
  border-radius: var(--mp-radius-card, 14px);
  flex-shrink: 0;

  .fast-search-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;

    .search-input-wrap {
      flex: 1 1 280px;
      min-width: 0;
      position: relative;
      display: flex;
      align-items: center;

      .scan-icon {
        position: absolute;
        left: 12px;
        font-size: 18px;
        z-index: 2;
      }

      :deep(.el-input__wrapper) {
        padding-left: 38px;
        border-radius: 10px;
        background: #F8FAFC;
        border: 1px solid #CBD5E1;
        &:focus-within {
          border-color: #0D7A6F;
          box-shadow: 0 0 0 2px rgba(13, 122, 111, 0.15);
        }
      }
    }

    .verify-action-btn {
      background: #0D7A6F;
      border-color: #0D7A6F;
      font-weight: 600;
    }
  }

  .inline-verification-card {
    margin-top: 12px;
    padding: 12px 14px;
    background: #F0FDF9;
    border: 1px solid #A7D7D2;
    border-radius: 10px;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px 16px;

    .verify-left-pet {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 10px;
    }

    .verify-center-meta {
      flex: 1 1 300px;
      min-width: 0;

      .meta-line {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 6px 8px;
        font-size: 13px;
        color: #334155;
        margin-bottom: 6px;

        .label { color: #64748B; }
        .doc-text { font-weight: 600; color: #0D7A6F; }
        .slot-text { color: #D97706; font-weight: 600; }
      }

      .rule-verdict-line {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 8px 12px;

        .verdict-tag {
          font-size: 11px;
          padding: 2px 8px;
          border-radius: 4px;
          font-weight: 600;

          &.on-time { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }
          &.late-mild { background: #FFFBEB; color: #D97706; border: 1px solid #FDE68A; }
          &.late-severe { background: #FEF2F2; color: #DC2626; border: 1px solid #FCA5A5; }
        }

        .multi-pet-alert-chip {
          display: flex;
          flex-wrap: wrap;
          align-items: center;
          gap: 6px;
          font-size: 11px;
          color: #0D7A6F;
          background: #E6F4F1;
          padding: 2px 8px;
          border-radius: 4px;
        }
      }
    }

    .verify-right-cta {
      display: flex;
      align-items: center;
      gap: 10px;

      .confirm-atc-btn {
        background: #059669;
        border-color: #059669;
        font-weight: 600;
      }
    }
  }
}

.slide-expand-enter-active,
.slide-expand-leave-active {
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}
.slide-expand-enter-from,
.slide-expand-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
