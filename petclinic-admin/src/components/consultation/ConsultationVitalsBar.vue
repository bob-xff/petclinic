<template>
  <header class="consultation-vital-sticky-bar">
    <div class="vital-left-identity" v-if="patient">
      <PetIdentityChip
        :species="patient.species"
        :name="patient.petName"
        :breed="patient.breed"
        :gender="patient.gender === 1 ? 'M' : 'F'"
        :neutered="patient.isNeutered"
        :age-text="patient.age || ''"
      />

      <FasStressBadge :level="patient.fasLevel || 'LOW'" />

      <div
        class="allergy-redline-pill"
        :class="{ 'has-allergy': !!patient.allergyHistory }"
      >
        <span v-if="patient.allergyHistory">
          ⚠️ 过敏史：<strong>{{ patient.allergyHistory }}</strong>
        </span>
        <span v-else class="allergy-safe">
          ✔️ 无已知药物过敏
        </span>
      </div>
    </div>

    <div class="vital-center-weight" v-if="patient">
      <div class="weight-inline-field">
        <span class="required-star">*</span>
        <span class="field-label">本次称重：</span>
        <el-input-number
          :model-value="weight"
          :precision="2"
          :step="0.1"
          :min="0.1"
          :max="120"
          size="small"
          class="weight-num-input num-tabular"
          :disabled="recordSubmitted"
          @update:model-value="$emit('update:weight', $event)"
          @change="$emit('weight-change')"
        />
        <span class="unit-text">kg</span>
      </div>

      <WeightDeltaPill
        :current-kg="weight"
        :last-kg="patient.lastWeight || null"
      />
    </div>

    <div class="vital-right-actions">
      <el-button-group class="call-control-group">
        <el-button size="small" :disabled="!patient" @click="$emit('recall')">重呼</el-button>
        <el-button size="small" type="danger" plain :disabled="!patient" @click="$emit('pass-number')">过号</el-button>
      </el-button-group>

      <el-button
        type="primary"
        size="default"
        class="call-next-btn"
        :loading="callingNext"
        @click="$emit('call-next')"
      >
        📢 呼叫下一位 ({{ nextWaitingTicket }})
      </el-button>

      <el-tooltip
        :content="submitValidationHint"
        placement="bottom"
        :disabled="isSubmitReady"
      >
        <el-button
          type="success"
          size="default"
          class="submit-visit-btn"
          :loading="submitting"
          :disabled="recordSubmitted || !patient"
          @click="$emit('submit-record')"
        >
          ✓ 提交病历并生成收费单
        </el-button>
      </el-tooltip>
    </div>
  </header>
</template>

<script setup>
import PetIdentityChip from '@/components/medipaw/PetIdentityChip.vue'
import FasStressBadge from '@/components/medipaw/FasStressBadge.vue'
import WeightDeltaPill from '@/components/medipaw/WeightDeltaPill.vue'

defineProps({
  patient: { type: Object, default: null },
  weight: { type: Number, default: null },
  recordSubmitted: { type: Boolean, default: false },
  submitting: { type: Boolean, default: false },
  callingNext: { type: Boolean, default: false },
  nextWaitingTicket: { type: String, default: '无待诊' },
  isSubmitReady: { type: Boolean, default: false },
  submitValidationHint: { type: String, default: '' }
})

defineEmits(['update:weight', 'weight-change', 'recall', 'pass-number', 'call-next', 'submit-record'])
</script>

<style scoped lang="scss">
.consultation-vital-sticky-bar {
  min-height: 60px;
  background: var(--mp-aura-glass, rgba(255, 255, 255, 0.92));
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--el-border-color);
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px 14px;
  padding: 8px 16px;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
  z-index: 10;
  flex-shrink: 0;

  .vital-left-identity {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px 12px;
    min-width: 0;

    .allergy-redline-pill {
      padding: 4px 10px;
      border-radius: 6px;
      font-size: 12px;
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      color: #64748B;

      &.has-allergy {
        background: #FEF2F2;
        border-color: #FCA5A5;
        color: #DC2626;
        font-weight: 600;
        animation: mp-pulse-glow 2s infinite ease-in-out;
      }

      .allergy-safe {
        color: #059669;
      }
    }
  }

  .vital-center-weight {
    display: flex;
    align-items: center;
    gap: 10px;

    .weight-inline-field {
      display: flex;
      align-items: center;
      gap: 4px;
      background: #E6F4F1;
      padding: 3px 10px;
      border-radius: 6px;
      border: 1px solid #A7D7D2;

      .required-star {
        color: #DC2626;
        font-weight: bold;
      }
      .field-label {
        font-size: 13px;
        font-weight: 600;
        color: #0D7A6F;
      }
      .unit-text {
        font-size: 12px;
        color: #0D7A6F;
        font-weight: 500;
      }
    }
  }

  .vital-right-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;

    .call-next-btn {
      background: #0D7A6F;
      border-color: #0D7A6F;
      font-weight: 600;
    }

    .submit-visit-btn {
      font-weight: 600;
      background: #059669;
      border-color: #059669;
      box-shadow: 0 1px 3px rgba(5, 150, 105, 0.25);
    }
  }
}
</style>
