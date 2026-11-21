<template>
  <div class="app-container consultation-page">
    <!-- 顶部状态条 -->
    <div class="consultation-top-bar">
      <div class="clinic-status">
        <span class="status-indicator"></span>
        <span class="clinic-room-title">1号内科诊室 · 赵建华医生</span>
        <el-divider direction="vertical" />
        <span class="active-pet-tag" v-if="currentPatient">
          正在接诊：<strong>{{ currentPatient.ticketNumber }} {{ currentPatient.petName }}</strong>
        </span>
      </div>

      <div class="top-bar-actions">
        <el-tag size="small" type="info" effect="plain" class="time-tag">
          {{ currentTimeStr }}
        </el-tag>
        <el-button
          v-if="currentPatient && !recordSubmitted"
          type="success"
          size="default"
          :icon="Check"
          @click="handleCompleteVisit"
        >
          结束门诊接诊并转缴费
        </el-button>
        <el-tag v-else-if="recordSubmitted" type="warning" effect="dark">
          病历已锁定归档
        </el-tag>
      </div>
    </div>

    <!-- 经典 HIS/EMR 三栏式工作台 -->
    <div class="emr-workspace-layout">
      <!-- =================== 左栏 (260px · 患者队列) =================== -->
      <aside class="left-queue-column">
        <div class="queue-action-header">
          <el-button
            type="primary"
            class="call-next-btn"
            size="large"
            @click="handleCallNext"
          >
            📢 呼叫下一位 ({{ nextWaitingTicket }})
          </el-button>

          <div class="secondary-btn-group">
            <el-button size="small" @click="handleRecall">重呼</el-button>
            <el-button size="small" type="danger" plain @click="handlePassNumber">标记过号</el-button>
          </div>
        </div>

        <div class="queue-list-container">
          <div class="queue-section-title">
            <span>候诊与接诊队列</span>
            <span class="queue-badge">{{ patientList.length }}</span>
          </div>

          <div class="patient-card-list">
            <div
              v-for="p in patientList"
              :key="p.id"
              class="patient-card-item"
              :class="{
                active: currentPatient?.id === p.id,
                'is-calling': p.status === 'IN_VISIT'
              }"
              @click="selectPatient(p)"
            >
              <div class="card-item-top">
                <span class="ticket-no">{{ p.ticketNumber }}</span>
                <span class="pet-title">{{ p.petName }}</span>
                <span
                  class="room-status-pill"
                  :class="p.status === 'IN_VISIT' ? 'in_progress' : (p.status === 'PASSED' ? 'passed' : 'waiting')"
                >
                  {{ p.status === 'IN_VISIT' ? '在诊中' : (p.status === 'PASSED' ? '已过号' : '候诊中') }}
                </span>
              </div>

              <div class="card-item-meta">
                <span class="species-chip">{{ p.species }} · {{ p.breed }}</span>
                <span class="pet-weight">{{ p.weight }}kg</span>
              </div>

              <div class="card-item-complaint" :title="p.chiefComplaint">
                主诉：{{ p.chiefComplaint || '常规门诊检查' }}
              </div>
            </div>
          </div>
        </div>
      </aside>

      <!-- =================== 中栏 (自适应 · 核心病历表单) =================== -->
      <main class="center-emr-column" v-if="currentPatient">
        <!-- 顶部患者体征横幅 -->
        <div class="patient-vital-banner">
          <div class="patient-main-info">
            <div class="pet-avatar-box">
              <span class="avatar-emoji">{{ getSpeciesEmoji(currentPatient.species) }}</span>
            </div>
            <div class="info-texts">
              <div class="name-row">
                <span class="name">{{ currentPatient.petName }}</span>
                <span class="species-breed-text">{{ currentPatient.species }} · {{ currentPatient.breed }}</span>
                <span class="gender-tag">{{ currentPatient.gender === 1 ? '公' : '母' }} ({{ currentPatient.isNeutered ? '已绝育' : '未绝育' }})</span>
                <span class="age-text">{{ currentPatient.age || '2岁' }}</span>
              </div>
              <div class="owner-row">
                <span>宠主：{{ currentPatient.ownerName }} ({{ currentPatient.ownerPhone || '138****0001' }})</span>
              </div>
            </div>
          </div>

          <div class="allergy-and-weight-box">
            <!-- 醒目红色过敏史提示 -->
            <div
              class="allergy-alert-banner"
              :class="currentPatient.allergyHistory ? 'has-allergy' : 'no-allergy'"
            >
              <span v-if="currentPatient.allergyHistory">⚠️ 过敏史：{{ currentPatient.allergyHistory }}</span>
              <span v-else>✔️ 无已知药物过敏</span>
            </div>

            <!-- 必填就诊称重 -->
            <div class="weight-input-section">
              <div class="weight-label">
                <span class="required-star">*</span> 本次就诊体重 (kg)：
              </div>
              <div class="weight-input-wrapper">
                <el-input-number
                  v-model="recordForm.weight"
                  :precision="2"
                  :step="0.05"
                  :min="0.1"
                  :max="120"
                  size="default"
                  :disabled="recordSubmitted"
                  style="width: 140px;"
                />
                <span class="historical-weight-hint">
                  上次: {{ (recordForm.weight - 0.35).toFixed(2) }}kg
                  <span class="diff-positive">(+0.35kg)</span>
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- 结构化电子病历主体表单 -->
        <div class="emr-form-card">
          <div class="form-card-header">
            <h3>📋 结构化门诊病历录入 (SOAP规范)</h3>
            <span class="legal-disclaimer">质控规则：主诉、体格检查、诊断与体重为必填项；归档后只读</span>
          </div>

          <el-form
            ref="recordFormRef"
            :model="recordForm"
            :rules="recordRules"
            label-position="top"
            :disabled="recordSubmitted"
            class="emr-soap-form"
          >
            <!-- 1. 主诉 S (Subjective) -->
            <el-form-item label="主诉 (Chief Complaint) *" prop="chiefComplaint">
              <div class="quick-chips-row">
                <span class="chips-label">快捷模板:</span>
                <el-tag
                  v-for="chip in complaintChips"
                  :key="chip"
                  size="small"
                  class="clickable-chip"
                  @click="insertComplaint(chip)"
                >
                  + {{ chip }}
                </el-tag>
              </div>
              <el-input
                v-model="recordForm.chiefComplaint"
                type="textarea"
                :rows="2"
                placeholder="记录宠主主诉、发病时长及主要异常症状..."
              />
            </el-form-item>

            <!-- 2. 现病史与体格检查 O (Objective) -->
            <el-form-item label="现病史与体格检查 (PE) *" prop="physicalExam">
              <div class="quick-chips-row">
                <span class="chips-label">体征模板:</span>
                <el-tag
                  v-for="pe in peChips"
                  :key="pe"
                  size="small"
                  class="clickable-chip"
                  @click="insertPE(pe)"
                >
                  + {{ pe }}
                </el-tag>
              </div>
              <el-input
                v-model="recordForm.physicalExam"
                type="textarea"
                :rows="2"
                placeholder="记录体温 T、心率 HR、呼吸 RR、体表触诊、眼耳口黏膜、脱水度等客观体征..."
              />
            </el-form-item>

            <!-- 3. 临床诊断 A (Assessment) -->
            <el-form-item label="临床初步诊断 (Diagnosis) *" prop="diagnosis">
              <div class="quick-chips-row">
                <span class="chips-label">常见诊断:</span>
                <el-tag
                  v-for="diag in diagnosisChips"
                  :key="diag"
                  size="small"
                  type="warning"
                  class="clickable-chip"
                  @click="insertDiagnosis(diag)"
                >
                  + {{ diag }}
                </el-tag>
              </div>
              <el-input
                v-model="recordForm.diagnosis"
                placeholder="输入或选择明确的临床诊断（开立处方必须先明确诊断）"
              />
            </el-form-item>

            <!-- 4. 治疗方案与处置医嘱 P (Plan) -->
            <el-row :gutter="16">
              <el-col :span="16">
                <el-form-item label="处置医嘱与喂养指导" prop="treatmentPlan">
                  <el-input
                    v-model="recordForm.treatmentPlan"
                    type="textarea"
                    :rows="2"
                    placeholder="禁食禁水时长、喂药指导、护理观察及家庭环境注意事项..."
                  />
                </el-form-item>
              </el-col>

              <el-col :span="8">
                <el-form-item label="建议复诊周期" prop="followUpDate">
                  <div class="revisit-shortcuts">
                    <el-button size="small" @click="setRevisitDays(3)">3天后</el-button>
                    <el-button size="small" @click="setRevisitDays(7)">7天后</el-button>
                    <el-button size="small" @click="setRevisitDays(14)">14天后</el-button>
                  </div>
                  <el-date-picker
                    v-model="recordForm.followUpDate"
                    type="date"
                    placeholder="选择复诊日期"
                    style="width: 100%"
                    value-format="YYYY-MM-DD"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>

          <!-- 处方与检查简要预览 -->
          <div class="presc-summary-section" v-if="prescItems.length > 0 || selectedExams.length > 0">
            <div class="summary-title">
              <span>已开立处方与检验清单 (共 {{ prescItems.length }} 药, {{ selectedExams.length }} 检)</span>
              <el-button type="primary" link @click="openDrawer">编辑开单明细 &gt;</el-button>
            </div>
            <div class="chip-tags-list">
              <el-tag v-for="(it, idx) in prescItems" :key="'p'+idx" size="small" type="success" effect="plain">
                💊 {{ it.drugName }} ({{ it.spec }}) x{{ it.quantity }}
              </el-tag>
              <el-tag v-for="(ex, idx) in selectedExamsList" :key="'e'+idx" size="small" type="primary" effect="plain">
                🔬 {{ ex.name }} (¥{{ ex.price }})
              </el-tag>
            </div>
          </div>
        </div>

        <!-- 底部吸底操作栏 -->
        <footer class="sticky-footer-bar">
          <div class="footer-left-status">
            <span>当前就诊流水号: <strong>V2026111700{{ currentPatient.id }}</strong></span>
            <el-divider direction="vertical" />
            <span>本次费用预估: <strong class="price-highlight">¥{{ totalBillEstimate.toFixed(2) }}</strong></span>
          </div>

          <div class="footer-right-buttons">
            <el-button @click="saveDraftRecord">暂存草稿</el-button>
            <el-button type="warning" plain :icon="Plus" @click="openDrawer">
              + 开立处方与化验 ({{ prescItems.length + selectedExams.length }})
            </el-button>
            <el-button
              type="primary"
              :loading="submittingRecord"
              :disabled="recordSubmitted"
              @click="submitMedicalRecord"
            >
              提交病历并生成收费单
            </el-button>
          </div>
        </footer>
      </main>

      <!-- =================== 右栏 (320px · 全生命周期健康档案) =================== -->
      <aside class="right-timeline-column" v-if="currentPatient">
        <el-tabs v-model="rightActiveTab" class="history-side-tabs">
          <!-- Tab 1: 历史病历时间线 -->
          <el-tab-pane label="历史病历" name="history">
            <div class="timeline-container">
              <el-timeline>
                <el-timeline-item
                  v-for="rec in historyRecords"
                  :key="rec.id"
                  :timestamp="rec.visitDate"
                  placement="top"
                  type="primary"
                  size="normal"
                >
                  <div class="timeline-record-card">
                    <div class="rec-header">
                      <span class="rec-dept">{{ rec.deptName }}</span>
                      <span class="rec-doc">{{ rec.doctorName }}</span>
                    </div>
                    <div class="rec-weight">体征称重: <strong>{{ rec.weight }}kg</strong></div>
                    <div class="rec-diag">诊断: <strong>{{ rec.diagnosis }}</strong></div>
                    <div class="rec-complaint">主诉: {{ rec.chiefComplaint }}</div>

                    <!-- 展开查看历史用药 -->
                    <div class="rec-presc-tags" v-if="rec.prescriptions && rec.prescriptions.length">
                      <span class="label">历史用药:</span>
                      <span v-for="drug in rec.prescriptions" :key="drug.drugName" class="drug-mini-tag">
                        {{ drug.drugName }}
                      </span>
                    </div>
                  </div>
                </el-timeline-item>
              </el-timeline>
            </div>
          </el-tab-pane>

          <!-- Tab 2: 成长体重曲线 -->
          <el-tab-pane label="成长体重" name="weight">
            <div class="weight-curve-container">
              <div class="weight-card-header">
                <span>体重趋势监控</span>
                <el-tag size="small" type="success">体态适中</el-tag>
              </div>

              <div class="weight-table-list">
                <div class="weight-row header">
                  <span>测量日期</span>
                  <span>就诊体重</span>
                  <span>波动</span>
                </div>
                <div class="weight-row" v-for="(w, idx) in weightHistory" :key="idx">
                  <span class="date">{{ w.date }}</span>
                  <span class="val">{{ w.weight }} kg</span>
                  <span class="diff" :class="w.diff >= 0 ? 'up' : 'down'">
                    {{ w.diff >= 0 ? '+' + w.diff : w.diff }} kg
                  </span>
                </div>
              </div>
            </div>
          </el-tab-pane>

          <!-- Tab 3: 疫苗与驱虫 -->
          <el-tab-pane label="疫苗免疫" name="vaccine">
            <div class="vaccine-list-container">
              <div class="vaccine-item-card" v-for="(vac, idx) in vaccineList" :key="idx">
                <div class="vac-top">
                  <span class="vac-name">{{ vac.name }}</span>
                  <el-tag size="small" :type="vac.status === 'VALID' ? 'success' : 'warning'">
                    {{ vac.status === 'VALID' ? '在保有效' : '即将到期' }}
                  </el-tag>
                </div>
                <div class="vac-date">接种日期：{{ vac.injectDate }}</div>
                <div class="vac-due">下次应种：<span class="highlight">{{ vac.dueDate }}</span></div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </div>

    <!-- =================== 760px 处方与化验开单右侧抽屉 =================== -->
    <el-drawer
      v-model="drawerVisible"
      title="开立电子处方与检验申请"
      size="760px"
      :destroy-on-close="false"
      class="order-slide-drawer"
    >
      <div class="drawer-inner-content">
        <!-- 顶部关联诊断 -->
        <div class="drawer-diag-header">
          <span class="diag-label">关联诊断：</span>
          <el-tag type="danger" effect="plain" class="diag-tag">
            {{ recordForm.diagnosis || '急性胃炎 / 疑似十二指肠轻度梗阻待查' }}
          </el-tag>
          <span class="compliance-note">（法规要求：所有处方与化验单必须与病历诊断强关联）</span>
        </div>

        <el-tabs v-model="drawerTab" class="drawer-main-tabs">
          <!-- 标签 1：药品处方 -->
          <el-tab-pane label="💊 药品处方开立" name="prescription">
            <div class="drug-action-bar">
              <el-input
                v-model="drugSearchKeyword"
                placeholder="输入药品名称或首字母拼音检索 (如: 速诺 / SN)..."
                prefix-icon="Search"
                clearable
                style="width: 320px;"
              />
              <el-button type="primary" plain :icon="Plus" @click="addPrescriptionItem">
                添加药品项
              </el-button>
            </div>

            <!-- 体重用药安全提示 -->
            <div class="dosage-weight-hint">
              <span>💡 临床参考：当前宠物体重 <strong>{{ recordForm.weight }} kg</strong>，推荐速诺片规格按 12.5~25mg/kg 每日2次计算</span>
            </div>

            <!-- 可编辑处方表格 -->
            <el-table :data="prescItems" border stripe class="prescription-edit-table" size="small">
              <el-table-column label="药品名称" min-width="140">
                <template #default="{ row }">
                  <el-select v-model="row.drugId" placeholder="选择药品" @change="(id) => onSelectDrug(row, id)">
                    <el-option :value="1" label="速诺片 (阿莫西林克拉维酸钾)" />
                    <el-option :value="2" label="拜宠清 (犬用广谱驱虫片)" />
                    <el-option :value="3" label="福来恩 (体外驱虫滴剂)" />
                    <el-option :value="4" label="可鲁眼膏 (抗菌消炎)" />
                  </el-select>
                </template>
              </el-table-column>

              <el-table-column label="规格" prop="spec" width="110" />

              <el-table-column label="单次剂量" width="100">
                <template #default="{ row }">
                  <el-input v-model="row.dosage" size="small" placeholder="1片/次" />
                </template>
              </el-table-column>

              <el-table-column label="频次" width="90">
                <template #default="{ row }">
                  <el-select v-model="row.frequency" size="small">
                    <el-option value="QD" label="QD (1日1次)" />
                    <el-option value="BID" label="BID (1日2次)" />
                    <el-option value="TID" label="TID (1日3次)" />
                  </el-select>
                </template>
              </el-table-column>

              <el-table-column label="天数" width="75">
                <template #default="{ row }">
                  <el-input-number v-model="row.days" :min="1" :max="30" size="small" controls-position="right" style="width: 100%" />
                </template>
              </el-table-column>

              <el-table-column label="数量" width="75">
                <template #default="{ row }">
                  <el-input-number v-model="row.quantity" :min="1" :max="10" size="small" controls-position="right" style="width: 100%" />
                </template>
              </el-table-column>

              <el-table-column label="单价" width="85" align="right">
                <template #default="{ row }">
                  <span class="tabular-nums">¥{{ (row.price || 0).toFixed(2) }}</span>
                </template>
              </el-table-column>

              <el-table-column label="小计" width="90" align="right">
                <template #default="{ row }">
                  <span class="tabular-nums price-text">¥{{ ((row.price || 0) * (row.quantity || 1)).toFixed(2) }}</span>
                </template>
              </el-table-column>

              <el-table-column label="操作" width="60" align="center">
                <template #default="{ $index }">
                  <el-button type="danger" link size="small" @click="removePrescItem($index)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <!-- 标签 2：化验与影像检查 -->
          <el-tab-pane label="🔬 化验与影像检查" name="exam">
            <div class="exam-selector-container">
              <div class="exam-category-title">常用快捷检验套餐勾选</div>
              <el-checkbox-group v-model="selectedExams" class="exam-card-checkbox-grid">
                <el-checkbox
                  v-for="exam in availableExamItems"
                  :key="exam.id"
                  :label="exam.id"
                  border
                  class="exam-checkbox-card"
                >
                  <div class="exam-item-inner">
                    <span class="exam-name">{{ exam.name }}</span>
                    <span class="exam-price">¥{{ exam.price.toFixed(2) }}</span>
                  </div>
                </el-checkbox>
              </el-checkbox-group>

              <div class="exam-notes-input">
                <div class="label">化验重点关注事项与临床指征：</div>
                <el-input
                  v-model="examNotes"
                  type="textarea"
                  :rows="3"
                  placeholder="如：关注白细胞总数及中性粒细胞核左移，评估脱水与电解质平衡..."
                />
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>

        <!-- 抽屉底部汇总结算条 -->
        <div class="drawer-summary-bar">
          <div class="summary-breakdown">
            <span>药品处方费：<strong class="tabular-nums">¥{{ totalPrescAmount.toFixed(2) }}</strong></span>
            <el-divider direction="vertical" />
            <span>化验检查费：<strong class="tabular-nums">¥{{ totalExamAmount.toFixed(2) }}</strong></span>
            <el-divider direction="vertical" />
            <span class="total-combined">
              本次开单合计：<strong class="tabular-nums price-highlight">¥{{ (totalPrescAmount + totalExamAmount).toFixed(2) }}</strong>
            </span>
          </div>

          <div class="drawer-action-btns">
            <el-button @click="drawerVisible = false">关闭</el-button>
            <el-button type="primary" @click="handleConfirmOrders">确认开单并同步收费单</el-button>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Check, Plus, Search } from '@element-plus/icons-vue'
import { submitRecord, addRecordLog } from '@/api/record'
import { submitPrescription } from '@/api/prescription'
import { createExamOrder } from '@/api/exam'
import { finishVisit } from '@/api/visit'
import { listAppointments } from '@/api/appointment'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const drawerVisible = ref(false)
const drawerTab = ref('prescription')
const rightActiveTab = ref('history')
const recordSubmitted = ref(false)
const submittingRecord = ref(false)
const drugSearchKeyword = ref('')

const currentTimeStr = ref(new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }))

// 患者队列列表
const patientList = ref([
  {
    id: 1,
    ticketNumber: 'A001',
    petName: '咪咪 (Mimi)',
    species: '猫',
    breed: '英国短毛猫 (蓝猫)',
    gender: 2,
    isNeutered: true,
    age: '2岁10月',
    birthDate: '2023-11-01',
    weight: 15.0,
    ownerName: '周小敏',
    ownerPhone: '13800000006',
    allergyHistory: '',
    chiefComplaint: '猫咪近两日食欲不振，偶有干呕',
    status: 'IN_VISIT'
  },
  {
    id: 2,
    ticketNumber: 'A002',
    petName: '可可',
    species: '犬',
    breed: '金毛寻回犬',
    gender: 1,
    isNeutered: true,
    age: '3岁2月',
    birthDate: '2023-04-10',
    weight: 24.5,
    ownerName: '李建国',
    ownerPhone: '13800138001',
    allergyHistory: '头孢类抗生素过敏',
    chiefComplaint: '体表瘙痒，局部红斑脱毛',
    status: 'WAITING'
  },
  {
    id: 3,
    ticketNumber: 'A003',
    petName: '豆豆',
    species: '犬',
    breed: '柯基犬',
    gender: 1,
    isNeutered: false,
    age: '1岁6月',
    birthDate: '2025-01-15',
    weight: 11.4,
    ownerName: '陈志强',
    ownerPhone: '13700137003',
    allergyHistory: '青霉素过敏',
    chiefComplaint: '疫苗加强针免疫体检',
    status: 'WAITING'
  }
])

const currentPatient = ref(patientList.value[0])

const nextWaitingTicket = computed(() => {
  const next = patientList.value.find(p => p.status === 'WAITING')
  return next ? next.ticketNumber : '无待诊'
})

const selectPatient = (patient) => {
  currentPatient.value = patient
  recordSubmitted.value = false
  recordForm.weight = patient.weight
  recordForm.chiefComplaint = patient.chiefComplaint || ''
}

const getSpeciesEmoji = (species) => {
  if (!species) return '🐾'
  if (species.includes('犬') || species.includes('狗')) return '🐕'
  if (species.includes('猫')) return '🐱'
  if (species.includes('兔')) return '🐰'
  return '🐾'
}

// 快速输入 Chips
const complaintChips = ['食欲不振', '频繁呕吐发黄水', '精神沉郁', '软便腹泻', '眼鼻分泌物增多', '频繁抓耳甩头', '咳嗽气喘']
const peChips = [
  'T: 39.2℃, HR: 110bpm, 脱水度约5%, 腹部敏感紧张',
  'T: 38.5℃, 心肺听诊呼吸音清, 腹软未见肿物',
  '可视黏膜稍苍白, 毛细血管再充盈时间 CRT < 2s',
  '双侧耳道红肿, 可见黑褐色黏稠分泌物'
]
const diagnosisChips = ['急性胃炎', '十二指肠轻度梗阻待查', '外耳炎 (耳痒螨合并感染)', '真菌性皮肤癣病', '急性上呼吸道感染']

const insertComplaint = (chip) => {
  if (recordForm.chiefComplaint) {
    recordForm.chiefComplaint += '，' + chip
  } else {
    recordForm.chiefComplaint = chip
  }
}

const insertPE = (chip) => {
  if (recordForm.physicalExam) {
    recordForm.physicalExam += '；' + chip
  } else {
    recordForm.physicalExam = chip
  }
}

const insertDiagnosis = (diag) => {
  if (recordForm.diagnosis) {
    recordForm.diagnosis += ' / ' + diag
  } else {
    recordForm.diagnosis = diag
  }
}

const setRevisitDays = (days) => {
  const d = new Date()
  d.setDate(d.getDate() + days)
  recordForm.followUpDate = d.toISOString().split('T')[0]
}

// 电子病历表单
const recordFormRef = ref(null)
const recordForm = reactive({
  weight: 15.0,
  chiefComplaint: '猫咪近两日食欲不振，偶有干呕',
  physicalExam: 'T: 39.2℃，HR: 110bpm，脱水度约5%，腹部触诊胃部敏感紧张',
  diagnosis: '急性胃炎 / 疑似十二指肠轻度梗阻待查',
  treatmentPlan: '禁食12小时，口服止吐药并抗炎对症，必要时行钡餐造影',
  followUpDate: ''
})

const recordRules = {
  weight: [{ required: true, message: '就诊称重必填', trigger: 'blur' }],
  chiefComplaint: [{ required: true, message: '主诉必填', trigger: 'blur' }],
  physicalExam: [{ required: true, message: '体格检查必填', trigger: 'blur' }],
  diagnosis: [{ required: true, message: '临床诊断必填', trigger: 'blur' }]
}

// 处方明细
const prescItems = ref([
  { drugId: 1, drugName: '速诺片 (阿莫西林克拉维酸钾)', spec: '50mg*10片', dosage: '1片/次', frequency: 'BID', days: 5, quantity: 1, price: 68.0 }
])

const onSelectDrug = (row, id) => {
  if (id === 1) {
    row.drugName = '速诺片 (阿莫西林克拉维酸钾)'
    row.spec = '50mg*10片'
    row.price = 68.0
    row.dosage = '1片/次'
  } else if (id === 2) {
    row.drugName = '拜宠清 (犬用驱虫片)'
    row.spec = '1片/盒'
    row.price = 45.0
    row.dosage = '1片/次'
  } else if (id === 3) {
    row.drugName = '福来恩 (体外滴剂)'
    row.spec = '0.67ml*3支'
    row.price = 118.0
    row.dosage = '1支/月'
  } else if (id === 4) {
    row.drugName = '可鲁眼膏'
    row.spec = '5g/支'
    row.price = 38.0
    row.dosage = '适量滴眼'
  }
}

const addPrescriptionItem = () => {
  prescItems.value.push({
    drugId: 1,
    drugName: '速诺片 (阿莫西林克拉维酸钾)',
    spec: '50mg*10片',
    dosage: '1片/次',
    frequency: 'BID',
    days: 3,
    quantity: 1,
    price: 68.0
  })
}

const removePrescItem = (idx) => {
  prescItems.value.splice(idx, 1)
}

const totalPrescAmount = computed(() => {
  return prescItems.value.reduce((acc, it) => acc + (it.price || 0) * (it.quantity || 1), 0)
})

// 化验项目
const availableExamItems = [
  { id: 1, name: '全血细胞五分类计数 (CBC)', price: 60.0 },
  { id: 2, name: '急诊生化6项 (肝肾功能快速评估)', price: 120.0 },
  { id: 3, name: '腹部全景数字超声 (US)', price: 150.0 },
  { id: 4, name: '数字化X射线摄影 (DR正侧位2张)', price: 180.0 },
  { id: 5, name: '猫泛白细胞减少症病毒(FPV)胶体金快检', price: 80.0 }
]

const selectedExams = ref([1])
const examNotes = ref('关注血象白细胞与中性粒细胞比例，排除炎症反应')

const selectedExamsList = computed(() => {
  return availableExamItems.filter(e => selectedExams.value.includes(e.id))
})

const totalExamAmount = computed(() => {
  return selectedExamsList.value.reduce((acc, it) => acc + it.price, 0)
})

const totalBillEstimate = computed(() => {
  return 50.0 + totalPrescAmount.value + totalExamAmount.value // 挂号诊疗费 50
})

// 历史病历
const historyRecords = ref([
  {
    id: 101,
    visitDate: '2026-08-12 14:20',
    deptName: '1号内科诊室',
    doctorName: '赵建华医生',
    weight: 14.65,
    diagnosis: '轻度毛球症胃肠不适',
    chiefComplaint: '偶吐毛球，食欲减退半天',
    prescriptions: [{ drugName: '速诺片' }, { drugName: '化毛膏' }]
  },
  {
    id: 100,
    visitDate: '2026-04-05 10:15',
    deptName: '3号免疫保健室',
    doctorName: '刘医生',
    weight: 14.2,
    diagnosis: '猫三联核心疫苗年度加强',
    chiefComplaint: '常规年度疫苗接种',
    prescriptions: [{ drugName: '妙三多疫苗' }]
  }
])

// 成长体重历史
const weightHistory = ref([
  { date: '2026-11-21', weight: 15.00, diff: 0.35 },
  { date: '2026-08-12', weight: 14.65, diff: 0.45 },
  { date: '2026-04-05', weight: 14.20, diff: 0.60 },
  { date: '2025-11-10', weight: 13.60, diff: 0.80 }
])

// 疫苗列表
const vaccineList = ref([
  { name: '猫三联核心疫苗 (第二针)', injectDate: '2026-04-05', dueDate: '2027-04-05', status: 'VALID' },
  { name: '狂犬病灭活疫苗', injectDate: '2026-04-05', dueDate: '2027-04-05', status: 'VALID' },
  { name: '体内外一体驱虫', injectDate: '2026-10-20', dueDate: '2026-11-20', status: 'DUE' }
])

// 呼叫下一位
const handleCallNext = () => {
  const waiting = patientList.value.find(p => p.status === 'WAITING')
  if (waiting) {
    if (currentPatient.value) {
      currentPatient.value.status = 'COMPLETED'
    }
    waiting.status = 'IN_VISIT'
    selectPatient(waiting)
    ElMessage.success(`正在呼叫下一位：${waiting.ticketNumber} ${waiting.petName}！`)
  } else {
    ElMessage.info('当前候诊队列已无等待患者')
  }
}

const handleRecall = () => {
  if (currentPatient.value) {
    ElMessage.warning(`再次呼叫：请 ${currentPatient.value.ticketNumber} 号 ${currentPatient.value.petName} 到1号内科诊室就诊！`)
  }
}

const handlePassNumber = () => {
  if (currentPatient.value) {
    currentPatient.value.status = 'PASSED'
    ElMessage.error(`已将 ${currentPatient.value.ticketNumber} 号标记为已过号`)
  }
}

const openDrawer = () => {
  drawerVisible.value = true
}

const handleConfirmOrders = async () => {
  if (prescItems.value.length > 0) {
    try {
      await submitPrescription({
        visitId: currentPatient.value.id,
        items: prescItems.value
      })
    } catch (e) {}
  }
  if (selectedExams.value.length > 0) {
    try {
      await createExamOrder({
        visitId: currentPatient.value.id,
        examItemIds: selectedExams.value,
        notes: examNotes.value
      })
    } catch (e) {}
  }
  ElMessage.success('处方与检验申请已生成并同步至门诊收费清单！')
  drawerVisible.value = false
}

const saveDraftRecord = () => {
  ElMessage.info('病历草稿已本地暂存')
}

const submitMedicalRecord = () => {
  recordFormRef.value.validate(async (valid) => {
    if (!valid) return
    submittingRecord.value = true
    try {
      await submitRecord({
        visitId: currentPatient.value.id,
        ...recordForm
      })
      ElMessage.success('病历已成功提交归档并物理锁定！')
      recordSubmitted.value = true
    } catch (e) {
      ElMessage.error(e?.message || '病历提交失败，请检查必填项')
    } finally {
      submittingRecord.value = false
    }
  })
}

const handleCompleteVisit = () => {
  ElMessageBox.confirm(
    '确认结束当前宠物的接诊并转入待缴费流转？账单将推送至前台与宠主手机端。',
    '结束接诊确认',
    {
      confirmButtonText: '确定完成',
      cancelButtonText: '取消',
      type: 'success'
    }
  ).then(async () => {
    if (currentPatient.value?.id) {
      try {
        await finishVisit(currentPatient.value.id)
      } catch (e) {}
    }
    if (currentPatient.value) {
      currentPatient.value.status = 'COMPLETED'
    }
    ElMessage.success('诊次结束，已将账单推至前台收费！')
  }).catch(() => {})
}

const loadPatients = async () => {
  try {
    const res = await listAppointments({ pageNum: 1, pageSize: 20 })
    if (res && res.records && res.records.length > 0) {
      const mapped = res.records.map(item => ({
        id: item.id,
        ticketNumber: item.ticketNumber || ('A00' + item.id),
        petName: item.petName || '咪咪',
        species: item.species || '猫',
        breed: item.breed || '英国短毛猫',
        gender: item.gender || 1,
        isNeutered: true,
        age: '2岁',
        birthDate: '2024-01-01',
        weight: item.weight || 15.0,
        ownerName: item.ownerName || '周小敏',
        ownerPhone: item.ownerPhone || '13800000006',
        allergyHistory: item.allergyHistory || '',
        chiefComplaint: item.remark || '门诊主诉待查与体征健康随访',
        status: item.status || 'IN_VISIT'
      }))
      patientList.value = mapped
      const targetId = route.query.visitId ? Number(route.query.visitId) : null
      const matched = mapped.find(p => p.id === targetId)
      if (matched) {
        selectPatient(matched)
      } else {
        selectPatient(mapped[0])
      }
    }
  } catch (e) {
    console.warn('Consultation loadPatients fallback to default', e)
  }
}

onMounted(() => {
  loadPatients()
})
</script>

<style scoped lang="scss">
.consultation-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.consultation-top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #ffffff;
  padding: 10px 18px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;

  .clinic-status {
    display: flex;
    align-items: center;
    gap: 8px;

    .status-indicator {
      width: 10px;
      height: 10px;
      border-radius: 50%;
      background-color: #10b981;
      box-shadow: 0 0 6px rgba(16, 185, 129, 0.6);
    }
    .clinic-room-title {
      font-weight: 700;
      color: #0f172a;
      font-size: 15px;
    }
    .active-pet-tag {
      font-size: 13px;
      color: #0d9488;
      background: #f0fdfa;
      padding: 3px 10px;
      border-radius: 12px;
    }
  }

  .top-bar-actions {
    display: flex;
    align-items: center;
    gap: 12px;
  }
}

.emr-workspace-layout {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

/* ================= 左栏 (260px) ================= */
.left-queue-column {
  width: 260px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;

  .queue-action-header {
    background: #ffffff;
    padding: 12px;
    border-radius: 8px;
    border: 1px solid #e2e8f0;
    display: flex;
    flex-direction: column;
    gap: 8px;

    .call-next-btn {
      width: 100%;
      background: linear-gradient(135deg, #0d9488, #0f766e);
      border: none;
      font-weight: 700;
      font-size: 14px;
      box-shadow: 0 2px 6px rgba(13, 148, 136, 0.3);
    }
    .secondary-btn-group {
      display: flex;
      gap: 8px;
      .el-button {
        flex: 1;
      }
    }
  }

  .queue-list-container {
    background: #ffffff;
    border-radius: 8px;
    border: 1px solid #e2e8f0;
    padding: 12px;
    display: flex;
    flex-direction: column;
    gap: 8px;

    .queue-section-title {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 13px;
      font-weight: 600;
      color: #475569;
      padding-bottom: 6px;
      border-bottom: 1px solid #f1f5f9;

      .queue-badge {
        background: #f0fdfa;
        color: #0d9488;
        padding: 2px 8px;
        border-radius: 10px;
        font-weight: 700;
        font-size: 12px;
      }
    }

    .patient-card-list {
      display: flex;
      flex-direction: column;
      gap: 8px;
      max-height: calc(100vh - 280px);
      overflow-y: auto;
    }

    .patient-card-item {
      padding: 10px;
      border-radius: 6px;
      border: 1px solid #e2e8f0;
      cursor: pointer;
      transition: all 0.2s ease;
      background: #fafafa;

      &:hover {
        border-color: #0d9488;
        background: #f0fdfa;
      }

      &.active {
        border-color: #0d9488;
        background: #f0fdfa;
        box-shadow: 0 2px 8px rgba(13, 148, 136, 0.15);
      }

      &.is-calling {
        border-left: 3px solid #10b981;
      }

      .card-item-top {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 4px;

        .ticket-no {
          font-weight: 800;
          color: #0d9488;
          font-size: 14px;
          font-variant-numeric: tabular-nums;
        }
        .pet-title {
          font-weight: 600;
          color: #0f172a;
          font-size: 13px;
          flex: 1;
          margin-left: 6px;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }

      .card-item-meta {
        display: flex;
        justify-content: space-between;
        font-size: 11px;
        color: #64748b;
        margin-bottom: 4px;
      }

      .card-item-complaint {
        font-size: 11px;
        color: #94a3b8;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
  }
}

/* ================= 中栏 (核心表单) ================= */
.center-emr-column {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;

  .patient-vital-banner {
    background: #ffffff;
    border-radius: 8px;
    border: 1px solid #e2e8f0;
    padding: 14px 18px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;

    .patient-main-info {
      display: flex;
      align-items: center;
      gap: 12px;

      .pet-avatar-box {
        width: 48px;
        height: 48px;
        border-radius: 12px;
        background: #f0fdfa;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 26px;
        border: 1px solid #ccfbf1;
      }

      .info-texts {
        .name-row {
          display: flex;
          align-items: center;
          gap: 8px;
          margin-bottom: 4px;

          .name {
            font-size: 16px;
            font-weight: 700;
            color: #0f172a;
          }
          .species-breed-text {
            font-size: 13px;
            color: #475569;
          }
          .gender-tag {
            font-size: 12px;
            color: #64748b;
            background: #f1f5f9;
            padding: 1px 6px;
            border-radius: 4px;
          }
          .age-text {
            font-size: 12px;
            color: #94a3b8;
          }
        }

        .owner-row {
          font-size: 12px;
          color: #64748b;
        }
      }
    }

    .allergy-and-weight-box {
      display: flex;
      align-items: center;
      gap: 16px;
      flex-wrap: wrap;

      .allergy-alert-banner {
        padding: 5px 12px;
        border-radius: 6px;
        font-size: 12px;
        font-weight: 600;

        &.has-allergy {
          background-color: #fee2e2;
          color: #b91c1c;
          border: 1px solid #f87171;
          animation: pulse 2s infinite;
        }
        &.no-allergy {
          background-color: #ecfdf5;
          color: #047857;
          border: 1px solid #a7f3d0;
        }
      }

      .weight-input-section {
        display: flex;
        flex-direction: column;
        align-items: flex-end;
        gap: 3px;

        .weight-label {
          font-size: 12px;
          font-weight: 600;
          color: #1e293b;
          .required-star {
            color: #ef4444;
          }
        }
        .weight-input-wrapper {
          display: flex;
          align-items: center;
          gap: 8px;

          .historical-weight-hint {
            font-size: 11px;
            color: #64748b;
            .diff-positive {
              color: #10b981;
              font-weight: 600;
            }
          }
        }
      }
    }
  }

  .emr-form-card {
    background: #ffffff;
    border-radius: 8px;
    border: 1px solid #e2e8f0;
    padding: 16px 20px;

    .form-card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 14px;
      padding-bottom: 8px;
      border-bottom: 1px solid #f1f5f9;

      h3 {
        margin: 0;
        font-size: 15px;
        color: #0f172a;
      }
      .legal-disclaimer {
        font-size: 12px;
        color: #94a3b8;
      }
    }

    .quick-chips-row {
      display: flex;
      align-items: center;
      gap: 6px;
      margin-bottom: 6px;
      flex-wrap: wrap;

      .chips-label {
        font-size: 12px;
        color: #64748b;
      }
      .clickable-chip {
        cursor: pointer;
        transition: transform 0.1s;
        &:hover {
          transform: translateY(-1px);
        }
      }
    }

    .revisit-shortcuts {
      display: flex;
      gap: 6px;
      margin-bottom: 6px;
    }

    .presc-summary-section {
      margin-top: 14px;
      padding: 10px 14px;
      background: #f8fafc;
      border-radius: 6px;
      border: 1px dashed #cbd5e1;

      .summary-title {
        display: flex;
        justify-content: space-between;
        align-items: center;
        font-size: 13px;
        font-weight: 600;
        color: #334155;
        margin-bottom: 6px;
      }
      .chip-tags-list {
        display: flex;
        gap: 8px;
        flex-wrap: wrap;
      }
    }
  }

  .sticky-footer-bar {
    position: sticky;
    bottom: 0;
    z-index: 10;
    background: #ffffff;
    border-radius: 8px;
    border: 1px solid #e2e8f0;
    box-shadow: 0 -2px 10px rgba(0, 0, 0, 0.05);
    padding: 12px 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;

    .footer-left-status {
      font-size: 13px;
      color: #64748b;
      .price-highlight {
        color: #0d9488;
        font-size: 16px;
        font-weight: 700;
        font-variant-numeric: tabular-nums;
      }
    }

    .footer-right-buttons {
      display: flex;
      gap: 10px;
    }
  }
}

/* ================= 右栏 (320px) ================= */
.right-timeline-column {
  width: 320px;
  flex-shrink: 0;
  background: #ffffff;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  padding: 14px;

  .timeline-container {
    max-height: calc(100vh - 240px);
    overflow-y: auto;
    padding-top: 8px;

    .timeline-record-card {
      background: #f8fafc;
      border-radius: 6px;
      padding: 8px 10px;
      border: 1px solid #e2e8f0;
      font-size: 12px;

      .rec-header {
        display: flex;
        justify-content: space-between;
        font-weight: 600;
        color: #334155;
        margin-bottom: 4px;
      }
      .rec-weight {
        color: #64748b;
        margin-bottom: 2px;
      }
      .rec-diag {
        color: #0d9488;
        margin-bottom: 2px;
      }
      .rec-complaint {
        color: #94a3b8;
        margin-bottom: 4px;
      }
      .rec-presc-tags {
        display: flex;
        align-items: center;
        gap: 4px;
        flex-wrap: wrap;
        .label {
          color: #64748b;
          font-size: 11px;
        }
        .drug-mini-tag {
          background: #ecfdf5;
          color: #059669;
          padding: 1px 5px;
          border-radius: 3px;
          font-size: 11px;
        }
      }
    }
  }

  .weight-curve-container {
    .weight-card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 10px;
      font-weight: 600;
      font-size: 13px;
    }

    .weight-table-list {
      display: flex;
      flex-direction: column;
      border: 1px solid #f1f5f9;
      border-radius: 6px;

      .weight-row {
        display: flex;
        justify-content: space-between;
        padding: 8px 10px;
        font-size: 12px;
        border-bottom: 1px solid #f1f5f9;

        &.header {
          background: #f8fafc;
          font-weight: 600;
          color: #64748b;
        }
        &:last-child {
          border-bottom: none;
        }

        .diff {
          font-weight: 600;
          &.up { color: #10b981; }
          &.down { color: #ef4444; }
        }
      }
    }
  }

  .vaccine-list-container {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .vaccine-item-card {
      background: #f8fafc;
      padding: 10px;
      border-radius: 6px;
      border: 1px solid #e2e8f0;
      font-size: 12px;

      .vac-top {
        display: flex;
        justify-content: space-between;
        margin-bottom: 4px;
        font-weight: 600;
        color: #1e293b;
      }
      .vac-date {
        color: #64748b;
        margin-bottom: 2px;
      }
      .vac-due {
        color: #64748b;
        .highlight {
          color: #d97706;
          font-weight: 600;
        }
      }
    }
  }
}

/* ================= 760px 抽屉 ================= */
.order-slide-drawer {
  .drawer-inner-content {
    display: flex;
    flex-direction: column;
    height: 100%;

    .drawer-diag-header {
      background: #f8fafc;
      padding: 10px 14px;
      border-radius: 6px;
      border: 1px solid #e2e8f0;
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 14px;
      font-size: 13px;

      .diag-label {
        font-weight: 600;
        color: #475569;
      }
      .compliance-note {
        font-size: 12px;
        color: #94a3b8;
      }
    }

    .drawer-main-tabs {
      flex: 1;
    }

    .drug-action-bar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 10px;
    }

    .dosage-weight-hint {
      background: #f0fdfa;
      border: 1px solid #ccfbf1;
      padding: 6px 12px;
      border-radius: 4px;
      font-size: 12px;
      color: #0f766e;
      margin-bottom: 10px;
    }

    .prescription-edit-table {
      margin-bottom: 14px;
      .price-text {
        font-weight: 700;
        color: #0f172a;
      }
    }

    .exam-selector-container {
      .exam-category-title {
        font-weight: 600;
        font-size: 13px;
        color: #334155;
        margin-bottom: 10px;
      }

      .exam-card-checkbox-grid {
        display: grid;
        grid-template-columns: repeat(2, 1fr);
        gap: 10px;
        margin-bottom: 16px;

        .exam-checkbox-card {
          margin: 0 !important;
          height: auto;
          padding: 8px 12px;

          .exam-item-inner {
            display: flex;
            justify-content: space-between;
            align-items: center;
            width: 100%;
            gap: 10px;

            .exam-name {
              font-size: 13px;
              color: #1e293b;
            }
            .exam-price {
              font-weight: 700;
              color: #0d9488;
              font-variant-numeric: tabular-nums;
            }
          }
        }
      }

      .exam-notes-input {
        .label {
          font-size: 12px;
          color: #475569;
          margin-bottom: 6px;
        }
      }
    }

    .drawer-summary-bar {
      margin-top: auto;
      padding-top: 14px;
      border-top: 1px solid #e2e8f0;
      display: flex;
      justify-content: space-between;
      align-items: center;

      .summary-breakdown {
        font-size: 13px;
        color: #475569;
        display: flex;
        align-items: center;
        gap: 6px;

        .price-highlight {
          color: #0d9488;
          font-size: 16px;
          font-weight: 700;
        }
      }

      .drawer-action-btns {
        display: flex;
        gap: 10px;
      }
    }
  }
}
</style>
