<template>
  <main class="center-soap-canvas">
    <div v-if="recordSubmitted" class="record-freeze-banner">
      <div class="freeze-left">
        <span class="stamp-icon">🔒</span>
        <span class="freeze-text">电子病历已归档冻结（只读保护 · 提交后仅可追加质控补充说明）</span>
      </div>
      <el-button type="warning" size="small" plain @click="$emit('open-addendum')">
        + 病历追加记录 (Addendum)
      </el-button>
    </div>

    <el-form
      ref="recordFormRef"
      :model="recordForm"
      :rules="recordRules"
      label-position="top"
      :disabled="recordSubmitted"
      class="soap-form-container"
    >
      <!-- S: 主诉与现病史 -->
      <section class="soap-card mp-card">
        <div class="soap-card-header">
          <div class="header-title">
            <span class="soap-badge s">S</span>
            <h3>主诉与现病史 (Subjective)</h3>
          </div>
          <span class="sub-tip">按物种匹配典型症状芯片，点击快速录入</span>
        </div>

        <div class="species-chips-bar">
          <span class="chips-category-label">
            {{ isFeline ? '🐱 猫科高频症状:' : '🐕 犬科高频症状:' }}
          </span>
          <div class="chips-flex-wrap">
            <button
              v-for="chip in speciesChips"
              :key="chip"
              type="button"
              class="symptom-chip-btn"
              @click="$emit('insert-complaint', chip)"
            >
              + {{ chip }}
            </button>
          </div>
        </div>

        <el-form-item prop="chiefComplaint">
          <el-input
            v-model="recordForm.chiefComplaint"
            type="textarea"
            :rows="3"
            placeholder="记录宠主主诉、发病时长、诱因、精神食欲、大小便及近期异常体征..."
          />
        </el-form-item>
      </section>

      <!-- O: 体格检查与体表标注图 -->
      <section class="soap-card mp-card">
        <div class="soap-card-header">
          <div class="header-title">
            <span class="soap-badge o">O</span>
            <h3>现病史与体格检查 (Objective)</h3>
          </div>
          <span class="sub-tip">生命体征内联录入 + 8部位触诊交互图</span>
        </div>

        <div class="vitals-inline-grid">
          <div class="vital-item">
            <span class="v-label">体温 T:</span>
            <el-input-number v-model="vitalSigns.temperature" :precision="1" :step="0.1" :min="35" :max="42" size="small" class="num-tabular" />
            <span class="v-unit">℃</span>
          </div>
          <div class="vital-item">
            <span class="v-label">心率 P:</span>
            <el-input-number v-model="vitalSigns.heartRate" :precision="0" :step="5" :min="40" :max="260" size="small" class="num-tabular" />
            <span class="v-unit">次/分</span>
          </div>
          <div class="vital-item">
            <span class="v-label">呼吸 R:</span>
            <el-input-number v-model="vitalSigns.respRate" :precision="0" :step="2" :min="10" :max="90" size="small" class="num-tabular" />
            <span class="v-unit">次/分</span>
          </div>
          <div class="vital-item">
            <span class="v-label">黏膜色泽:</span>
            <el-select v-model="vitalSigns.mucosa" size="small" style="width: 100px;">
              <el-option value="粉红" label="粉红正常" />
              <el-option value="苍白" label="苍白贫血" />
              <el-option value="充血" label="红染充血" />
              <el-option value="黄染" label="黄染黄疸" />
              <el-option value="发绀" label="发绀缺氧" />
            </el-select>
          </div>
          <div class="vital-item">
            <span class="v-label">BCS体况:</span>
            <el-select v-model="vitalSigns.bcs" size="small" style="width: 110px;">
              <el-option value="3/9" label="3/9 偏瘦" />
              <el-option value="4/9" label="4/9 稍瘦" />
              <el-option value="5/9" label="5/9 理想" />
              <el-option value="6/9" label="6/9 超重" />
              <el-option value="7/9" label="7/9 肥胖" />
            </el-select>
          </div>
        </div>

        <div class="body-exam-split-grid">
          <div class="body-map-col">
            <PetBodyMap @add-finding="$emit('body-finding', $event)" />
          </div>
          <div class="body-text-col">
            <el-form-item prop="physicalExam">
              <el-input
                v-model="recordForm.physicalExam"
                type="textarea"
                :rows="7"
                placeholder="体表触诊、心肺听诊、淋巴结、腹部触诊、关节活动度及异常体征描述（可点击左侧体表图自动追加定位描述）..."
              />
            </el-form-item>
          </div>
        </div>
      </section>

      <!-- A & P: 临床初步诊断与医嘱计划 -->
      <section class="soap-card mp-card">
        <div class="soap-card-header">
          <div class="header-title">
            <span class="soap-badge a">A</span>
            <span class="soap-badge p">P</span>
            <h3>临床初步诊断与处置计划 (Assessment & Plan)</h3>
          </div>
          <span class="sub-tip">诊断为开具处方的前置强校验</span>
        </div>

        <div class="diag-action-bar">
          <span class="chips-category-label">常见诊断联想:</span>
          <div class="chips-flex-wrap">
            <button
              v-for="diag in commonDiagnoses"
              :key="diag"
              type="button"
              class="symptom-chip-btn diag-chip"
              @click="$emit('insert-diagnosis', diag)"
            >
              + {{ diag }}
            </button>
          </div>
        </div>

        <el-form-item prop="diagnosis">
          <el-input
            v-model="recordForm.diagnosis"
            placeholder="请输入或选择确诊/疑似诊断（例如：猫急性胃肠炎 / 耳痒螨感染）"
          />
        </el-form-item>

        <el-row :gutter="14">
          <el-col :span="15">
            <el-form-item label="处置医嘱与喂养家庭护理指导" prop="treatmentPlan">
              <el-input
                v-model="recordForm.treatmentPlan"
                type="textarea"
                :rows="3"
                placeholder="禁食禁水时间、饮食处方粮调整、用药护理防抓挠、观察要点..."
              />
            </el-form-item>
          </el-col>

          <el-col :span="9">
            <el-form-item label="建议复诊周期">
              <div class="revisit-shortcuts-row">
                <button type="button" class="revisit-btn" @click="$emit('set-revisit', 3)">3天后</button>
                <button type="button" class="revisit-btn" @click="$emit('set-revisit', 7)">7天后</button>
                <button type="button" class="revisit-btn" @click="$emit('set-revisit', 14)">14天后</button>
              </div>
              <el-date-picker
                v-model="recordForm.followUpDate"
                type="date"
                placeholder="选择复诊日期"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                style="width: 100%; margin-top: 6px;"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </section>

      <!-- 病历追加记录 (Addendum) 审计列表 -->
      <section v-if="addendumLogs.length > 0" class="soap-card mp-card addendum-history-card">
        <div class="soap-card-header">
          <div class="header-title">
            <span class="soap-badge addendum">附</span>
            <h3>病历追加记录 (Addendum Audit Trail)</h3>
          </div>
        </div>
        <div class="addendum-list">
          <div v-for="(item, idx) in addendumLogs" :key="idx" class="addendum-item">
            <div class="add-meta">
              <span class="add-time">{{ item.time }}</span>
              <span class="add-user">{{ item.author }}</span>
            </div>
            <div class="add-content">{{ item.content }}</div>
          </div>
        </div>
      </section>
    </el-form>
  </main>
</template>

<script setup>
import { ref, computed } from 'vue'
import PetBodyMap from '@/components/medipaw/PetBodyMap.vue'

const props = defineProps({
  species: { type: String, default: '' },
  recordSubmitted: { type: Boolean, default: false },
  recordForm: { type: Object, required: true },
  vitalSigns: { type: Object, required: true },
  addendumLogs: { type: Array, default: () => [] }
})

defineEmits(['open-addendum', 'insert-complaint', 'body-finding', 'insert-diagnosis', 'set-revisit'])

const recordFormRef = ref(null)
const isFeline = computed(() => String(props.species || '').includes('猫'))

const speciesChips = computed(() =>
  isFeline.value
    ? ['软便/腹泻', '打喷嚏/流涕', '频尿/闭尿', '抓耳/耳垢', '食欲废绝', '频繁呕吐发黄水']
    : ['呕吐黄水', '皮肤红疹/脱毛', '跛行拒走', '咳嗽气喘', '频繁甩头抓耳', '眼角黏液脓性分泌物']
)

const commonDiagnoses = [
  '急性胃肠炎',
  '猫下泌尿道综合征 (FLUTD)',
  '外耳炎 (耳痒螨合并感染)',
  '真菌性皮炎 (猫癣)',
  '犬急性上呼吸道感染',
  '胰腺炎疑似待查'
]

const recordRules = {
  weight: [{ required: true, message: '本次就诊称重必填', trigger: 'blur' }],
  chiefComplaint: [{ required: true, message: '主诉必填', trigger: 'blur' }],
  physicalExam: [{ required: true, message: '体格检查必填', trigger: 'blur' }],
  diagnosis: [{ required: true, message: '诊断必填', trigger: 'blur' }]
}

defineExpose({
  validate: (cb) => recordFormRef.value?.validate(cb)
})
</script>

<style scoped lang="scss">
.center-soap-canvas {
  flex: 1;
  overflow-y: auto;
  padding: 14px 18px;
  background-color: var(--el-bg-color-page);

  .record-freeze-banner {
    display: flex;
    justify-content: space-between;
    align-items: center;
    background: #E6F4F1;
    border: 1px solid #A7D7D2;
    padding: 8px 14px;
    border-radius: 8px;
    margin-bottom: 12px;

    .freeze-left {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;
      font-weight: 600;
      color: #0D7A6F;
    }
  }

  .soap-card {
    background: #ffffff;
    border: 1px solid var(--el-border-color);
    border-radius: 10px;
    padding: 14px 16px;
    margin-bottom: 14px;

    .soap-card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .header-title {
        display: flex;
        align-items: center;
        gap: 8px;

        .soap-badge {
          width: 22px;
          height: 22px;
          border-radius: 5px;
          color: #ffffff;
          font-weight: 700;
          font-size: 12px;
          display: flex;
          align-items: center;
          justify-content: center;

          &.s { background: #0D7A6F; }
          &.o { background: #0891B2; }
          &.a { background: #D97706; }
          &.p { background: #7C3AED; }
          &.addendum { background: #64748B; }
        }

        h3 {
          margin: 0;
          font-size: 14px;
          font-weight: 600;
          color: #0F172A;
        }
      }

      .sub-tip {
        font-size: 11px;
        color: #94A3B8;
      }
    }
  }

  .species-chips-bar, .diag-action-bar {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
    flex-wrap: wrap;

    .chips-category-label {
      font-size: 12px;
      color: #64748B;
      font-weight: 500;
    }

    .chips-flex-wrap {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
    }

    .symptom-chip-btn {
      font-size: 11px;
      padding: 3px 8px;
      border-radius: 5px;
      border: 1px solid #E2E8F0;
      background: #F8FAFC;
      color: #334155;
      cursor: pointer;
      transition: all 0.15s ease;

      &:hover {
        background: #E6F4F1;
        border-color: #0D7A6F;
        color: #0D7A6F;
      }

      &.diag-chip {
        background: #FFFBEB;
        border-color: #FDE68A;
        color: #B45309;
        &:hover {
          background: #FEF3C7;
          border-color: #D97706;
        }
      }
    }
  }

  .vitals-inline-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
    gap: 10px;
    background: #F8FAFC;
    border: 1px solid #F1F5F9;
    padding: 10px 12px;
    border-radius: 10px;
    margin-bottom: 12px;

    .vital-item {
      display: flex;
      align-items: center;
      gap: 4px;
      font-size: 12px;
      color: #475569;
      .v-label { font-weight: 600; white-space: nowrap; }
      .v-unit { font-size: 11px; color: #94A3B8; }
    }
  }

  .body-exam-split-grid {
    display: grid;
    grid-template-columns: minmax(250px, 340px) minmax(0, 1fr);
    gap: 14px;
    align-items: flex-start;
  }

  .revisit-shortcuts-row {
    display: flex;
    gap: 6px;

    .revisit-btn {
      flex: 1;
      padding: 4px 0;
      border: 1px solid #E2E8F0;
      background: #F8FAFC;
      font-size: 11px;
      border-radius: 5px;
      color: #475569;
      cursor: pointer;
      &:hover {
        background: #E6F4F1;
        border-color: #0D7A6F;
        color: #0D7A6F;
      }
    }
  }

  .addendum-list {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .addendum-item {
      padding: 8px 10px;
      background: #F8FAFC;
      border-left: 3px solid #64748B;
      border-radius: 0 6px 6px 0;
      font-size: 12px;

      .add-meta {
        display: flex;
        justify-content: space-between;
        color: #64748B;
        font-size: 11px;
        margin-bottom: 3px;
      }

      .add-content { color: #0F172A; }
    }
  }
}

@media (max-width: 1080px) {
  .center-soap-canvas .body-exam-split-grid {
    grid-template-columns: 1fr;
  }
}
</style>
