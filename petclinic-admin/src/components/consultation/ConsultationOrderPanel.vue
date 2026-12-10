<template>
  <aside class="right-billing-panel mp-card">
    <div class="package-fast-bar">
      <span class="package-bar-label">⚡ 一键组套:</span>
      <button type="button" class="package-btn" @click="$emit('apply-package', 'cat_stomatitis')">
        猫口炎基础方
      </button>
      <button type="button" class="package-btn" @click="$emit('apply-package', 'dog_gastro')">
        犬急性肠胃炎
      </button>
      <button type="button" class="package-btn" @click="$emit('apply-package', 'health_check')">
        全身体检套餐
      </button>
    </div>

    <div class="panel-tab-nav">
      <button
        class="panel-tab-btn"
        :class="{ active: rightTab === 'presc' }"
        @click="$emit('update:rightTab', 'presc')"
      >
        💊 处方明细 ({{ prescItems.length }})
      </button>
      <button
        class="panel-tab-btn"
        :class="{ active: rightTab === 'exam' }"
        @click="$emit('update:rightTab', 'exam')"
      >
        🔬 化验检查 ({{ selectedExams.length }})
      </button>
      <button
        class="panel-tab-btn"
        :class="{ active: rightTab === 'vaccine' }"
        @click="$emit('update:rightTab', 'vaccine')"
      >
        💉 疫苗登记 ({{ vaccineItems.length }})
      </button>
    </div>

    <!-- Tab 1: 电子处方明细 -->
    <div v-if="rightTab === 'presc'" class="panel-tab-content">
      <div class="drug-search-box">
        <el-select
          v-model="selectedDrugId"
          placeholder="检索并添加药品..."
          filterable
          clearable
          size="default"
          style="width: 100%"
          :disabled="disabled"
          @change="handleSelectDrug"
        >
          <el-option
            v-for="d in drugDict"
            :key="d.id"
            :label="`${d.name} (${d.spec}) · 存${d.stock} · ¥${d.price}`"
            :value="d.id"
          />
        </el-select>
      </div>

      <div class="presc-cards-stream">
        <div v-for="(item, idx) in prescItems" :key="idx" class="presc-order-card">
          <div class="card-row-1">
            <div class="drug-name-spec">
              <strong class="name">{{ item.drugName }}</strong>
              <span class="spec">{{ item.spec }}</span>
            </div>
            <div class="price-and-del">
              <span class="subtotal num-tabular">¥{{ ((item.price || 0) * (item.quantity || 1)).toFixed(2) }}</span>
              <button v-if="!disabled" type="button" class="del-btn" @click="$emit('remove-presc', idx)">✕</button>
            </div>
          </div>

          <div class="card-row-2">
            <div class="unit-stepper">
              <span class="stepper-label">单次</span>
              <el-input-number
                v-model="item.singleDose"
                :min="0.25"
                :max="10"
                :step="0.25"
                size="small"
                style="width: 82px;"
                :disabled="disabled"
                @change="$emit('check-dosage', item)"
              />
              <span class="unit-tag">{{ item.doseUnit || '片' }}</span>
            </div>

            <el-select v-model="item.route" size="small" style="width: 76px;" :disabled="disabled">
              <el-option value="口服" label="口服" />
              <el-option value="皮下" label="皮下" />
              <el-option value="外用" label="外用" />
            </el-select>

            <el-select v-model="item.frequency" size="small" style="width: 82px;" :disabled="disabled">
              <el-option value="SID" label="SID(1次)" />
              <el-option value="BID" label="BID(2次)" />
              <el-option value="TID" label="TID(3次)" />
            </el-select>

            <div class="days-input">
              <el-input-number v-model="item.days" :min="1" :max="30" size="small" style="width: 72px;" :disabled="disabled" />
              <span class="unit-tag">天</span>
            </div>
          </div>

          <div class="card-row-3">
            <div class="dosage-verification-pill" :class="{ danger: item.isOverdose, safe: !item.isOverdose }">
              <span v-if="item.isOverdose">
                ⚠️ 剂量超出建议上限，请医生复核！(适配建议: {{ item.recommendDoseRange }})
              </span>
              <span v-else>
                ✓ 适配体重 {{ weight || '--' }}kg (推荐 {{ item.recommendDoseRange }})
              </span>
            </div>
          </div>
        </div>

        <div v-if="prescItems.length === 0" class="empty-presc-state">
          暂未开立处方药品，可在上方搜索或点击组套一键导入
        </div>
      </div>
    </div>

    <!-- Tab 2: 化验检查勾选 -->
    <div v-else-if="rightTab === 'exam'" class="panel-tab-content">
      <div class="exam-checklist-grid">
        <div
          v-for="exam in availableExamItems"
          :key="exam.id"
          class="exam-check-card"
          :class="{ selected: selectedExams.includes(exam.id) }"
          @click="!disabled && $emit('toggle-exam', exam.id)"
        >
          <div class="check-box-icon">{{ selectedExams.includes(exam.id) ? '☑' : '☐' }}</div>
          <div class="exam-info">
            <span class="name">{{ exam.name }}</span>
            <span class="desc">{{ exam.desc }}</span>
          </div>
          <div class="exam-price num-tabular">¥{{ exam.price.toFixed(2) }}</div>
        </div>
      </div>
    </div>

    <!-- Tab 3: 疫苗登记与推算 -->
    <div v-else class="panel-tab-content">
      <div class="vaccine-form-box">
        <el-form label-position="top" size="small" :disabled="disabled">
          <el-form-item label="免疫程序模板">
            <el-select v-model="vaccineForm.template" style="width: 100%" @change="$emit('vaccine-template-change', $event)">
              <el-option value="cat_core_3" label="猫三联核心免疫程序 (幼猫/初免)" />
              <el-option value="cat_rabies" label="狂犬灭活疫苗免疫 (年免)" />
              <el-option value="dog_core_8" label="犬八联预防疫苗 + 狂犬" />
              <el-option value="deworm" label="体内外一体化驱虫" />
            </el-select>
          </el-form-item>

          <el-form-item label="疫苗品牌与批号">
            <el-input v-model="vaccineForm.batchNo" placeholder="如：硕腾妙三多 / 批号 202610A" />
          </el-form-item>

          <div class="vaccine-next-shot-box">
            <div class="calc-label">📅 自动推算下针日期:</div>
            <div class="calc-date num-tabular">{{ nextVaccineDate }}</div>
            <div class="calc-recall-tip">
              🔔 宠主端将在 <strong>{{ recallAlertDate }}</strong> (提前7天) 收到提醒
            </div>
          </div>

          <el-button type="primary" plain style="width: 100%; margin-top: 10px;" :disabled="disabled" @click="$emit('add-vaccine')">
            + 登记该接种记录
          </el-button>
        </el-form>
      </div>

      <div class="registered-vaccine-list" v-if="vaccineItems.length > 0">
        <div class="reg-title">本次登记疫苗项：</div>
        <div v-for="(v, i) in vaccineItems" :key="i" class="vac-registered-row">
          <span>💉 {{ v.name }} (¥{{ v.price }})</span>
          <button v-if="!disabled" type="button" class="del-btn" @click="$emit('remove-vaccine', i)">✕</button>
        </div>
      </div>
    </div>

    <footer class="billing-summary-footer">
      <div class="fee-breakdown-row">
        <span>诊金 <strong class="num-tabular">¥{{ clinicFee.toFixed(2) }}</strong></span>
        <span class="plus">+</span>
        <span>药品 <strong class="num-tabular">¥{{ totalPrescAmount.toFixed(2) }}</strong></span>
        <span class="plus">+</span>
        <span>检查 <strong class="num-tabular">¥{{ totalExamAmount.toFixed(2) }}</strong></span>
        <span class="plus" v-if="totalVaccineAmount > 0">+</span>
        <span v-if="totalVaccineAmount > 0">疫苗 <strong class="num-tabular">¥{{ totalVaccineAmount.toFixed(2) }}</strong></span>
      </div>

      <div class="total-bar-row">
        <span class="label">待生成账单合计:</span>
        <span class="grand-total-amount num-tabular">¥{{ grandTotal.toFixed(2) }}</span>
      </div>
    </footer>
  </aside>
</template>

<script setup>
import { ref } from 'vue'

defineProps({
  rightTab: { type: String, default: 'presc' },
  disabled: { type: Boolean, default: false },
  weight: { type: Number, default: null },
  drugDict: { type: Array, default: () => [] },
  prescItems: { type: Array, default: () => [] },
  availableExamItems: { type: Array, default: () => [] },
  selectedExams: { type: Array, default: () => [] },
  vaccineForm: { type: Object, required: true },
  vaccineItems: { type: Array, default: () => [] },
  nextVaccineDate: { type: String, default: '' },
  recallAlertDate: { type: String, default: '' },
  clinicFee: { type: Number, default: 20 },
  totalPrescAmount: { type: Number, default: 0 },
  totalExamAmount: { type: Number, default: 0 },
  totalVaccineAmount: { type: Number, default: 0 },
  grandTotal: { type: Number, default: 20 }
})

const emit = defineEmits([
  'update:rightTab',
  'apply-package',
  'add-drug',
  'remove-presc',
  'check-dosage',
  'toggle-exam',
  'vaccine-template-change',
  'add-vaccine',
  'remove-vaccine'
])

const selectedDrugId = ref(null)

const handleSelectDrug = (val) => {
  if (val) {
    emit('add-drug', val)
  }
  selectedDrugId.value = null
}
</script>

<style scoped lang="scss">
.right-billing-panel {
  width: 420px;
  background: #ffffff;
  border-left: 1px solid var(--el-border-color);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;

  .package-fast-bar {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 8px 12px;
    background: #F8FAFC;
    border-bottom: 1px solid #E2E8F0;

    .package-bar-label {
      font-size: 11px;
      font-weight: 600;
      color: #0D7A6F;
      white-space: nowrap;
    }

    .package-btn {
      font-size: 11px;
      padding: 3px 8px;
      border: 1px solid #CBD5E1;
      background: #ffffff;
      color: #334155;
      border-radius: 5px;
      cursor: pointer;
      transition: all 0.15s ease;

      &:hover { background: #0D7A6F; border-color: #0D7A6F; color: #ffffff; }
    }
  }

  .panel-tab-nav {
    display: flex;
    border-bottom: 1px solid var(--el-border-color);

    .panel-tab-btn {
      flex: 1;
      padding: 8px 0;
      background: #ffffff;
      border: none;
      border-bottom: 2px solid transparent;
      font-size: 12px;
      font-weight: 500;
      color: #64748B;
      cursor: pointer;

      &.active {
        color: #0D7A6F;
        border-bottom-color: #0D7A6F;
        font-weight: 600;
      }
    }
  }

  .panel-tab-content {
    flex: 1;
    overflow-y: auto;
    padding: 12px;
  }

  .drug-search-box { margin-bottom: 10px; }

  .presc-cards-stream {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .presc-order-card {
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      border-radius: 8px;
      padding: 8px 10px;

      .card-row-1 {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 6px;
        .drug-name-spec {
          display: flex;
          align-items: baseline;
          gap: 6px;
          .name { font-size: 13px; color: #0F172A; }
          .spec { font-size: 11px; color: #64748B; }
        }
        .price-and-del {
          display: flex;
          align-items: center;
          gap: 8px;
          .subtotal { font-size: 13px; font-weight: 700; color: #0D7A6F; }
          .del-btn {
            background: transparent;
            border: none;
            color: #94A3B8;
            cursor: pointer;
            font-size: 12px;
            &:hover { color: #DC2626; }
          }
        }
      }

      .card-row-2 {
        display: flex;
        align-items: center;
        gap: 6px;
        margin-bottom: 6px;
        .unit-stepper, .days-input {
          display: flex;
          align-items: center;
          gap: 3px;
          .stepper-label, .unit-tag { font-size: 11px; color: #64748B; }
        }
      }

      .card-row-3 {
        .dosage-verification-pill {
          padding: 3px 8px;
          border-radius: 4px;
          font-size: 11px;
          &.safe { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }
          &.danger { background: #FEF2F2; color: #DC2626; border: 1px solid #FCA5A5; font-weight: 600; }
        }
      }
    }

    .empty-presc-state {
      text-align: center;
      padding: 30px 10px;
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .exam-checklist-grid {
    display: flex;
    flex-direction: column;
    gap: 6px;

    .exam-check-card {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 8px 10px;
      border: 1px solid #E2E8F0;
      border-radius: 6px;
      background: #F8FAFC;
      cursor: pointer;

      &:hover { border-color: #0D7A6F; }
      &.selected {
        background: #F0FDF9;
        border-color: #0D7A6F;
        .check-box-icon { color: #0D7A6F; }
      }
      .check-box-icon { font-size: 14px; color: #94A3B8; }
      .exam-info {
        flex: 1;
        display: flex;
        flex-direction: column;
        .name { font-size: 12px; font-weight: 600; color: #0F172A; }
        .desc { font-size: 10px; color: #64748B; }
      }
      .exam-price { font-size: 12px; font-weight: 600; color: #0D7A6F; }
    }
  }

  .vaccine-form-box {
    background: #F8FAFC;
    border: 1px solid #E2E8F0;
    border-radius: 8px;
    padding: 10px;

    .vaccine-next-shot-box {
      background: #FFFBEB;
      border: 1px solid #FDE68A;
      padding: 8px 10px;
      border-radius: 6px;
      margin-top: 8px;
      .calc-label { font-size: 11px; color: #92400E; font-weight: 600; }
      .calc-date { font-size: 14px; font-weight: 700; color: #B45309; margin: 2px 0; }
      .calc-recall-tip { font-size: 10px; color: #78350F; }
    }
  }

  .registered-vaccine-list {
    margin-top: 10px;
    padding: 8px;
    background: #F1F5F9;
    border-radius: 6px;
    font-size: 11px;
    .reg-title { font-weight: 600; color: #475569; margin-bottom: 4px; }
    .vac-registered-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 3px 0;
      color: #0F172A;
      .del-btn {
        background: transparent;
        border: none;
        color: #94A3B8;
        cursor: pointer;
        &:hover { color: #DC2626; }
      }
    }
  }

  .billing-summary-footer {
    padding: 10px 14px;
    background: #F8FAFC;
    border-top: 1px solid var(--el-border-color);
    .fee-breakdown-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      font-size: 11px;
      color: #64748B;
      margin-bottom: 6px;
      strong { color: #1E293B; }
    }
    .total-bar-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      .label { font-size: 13px; font-weight: 600; color: #0F172A; }
      .grand-total-amount { font-size: 18px; font-weight: 700; color: #0D7A6F; }
    }
  }
}

@media (max-width: 1340px) {
  .right-billing-panel {
    width: 100%;
    border-left: none;
    border-top: 1px solid var(--el-border-color);
    max-height: none;
  }
}
</style>
