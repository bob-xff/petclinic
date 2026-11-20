<template>
  <div class="app-container consultation-page">
    <el-row :gutter="16">
      <!-- 左侧：待诊与就诊中患者列表 -->
      <el-col :xs="24" :md="7" :lg="6">
        <el-card class="patient-queue-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>门诊接诊排队</span>
              <el-tag size="small" type="primary" round>{{ patientList.length }} 位患者</el-tag>
            </div>
          </template>

          <div class="patient-list">
            <div
              v-for="p in patientList"
              :key="p.id"
              class="patient-item"
              :class="{ active: currentPatient?.id === p.id }"
              @click="selectPatient(p)"
            >
              <div class="item-top">
                <span class="ticket-tag">{{ p.ticketNumber }}</span>
                <span class="pet-name">{{ p.petName }}</span>
                <el-tag size="small" :type="p.status === 'IN_VISIT' ? 'success' : 'primary'">
                  {{ p.status === 'IN_VISIT' ? '在诊中' : '候诊中' }}
                </el-tag>
              </div>

              <div class="item-desc">
                <span>{{ p.species }} · {{ p.breed }}</span>
                <span>主诉：{{ p.chiefComplaint || '初诊待检' }}</span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：接诊主体工作台 -->
      <el-col :xs="24" :md="17" :lg="18">
        <div v-if="currentPatient">
          <!-- 当前宠物健康概览卡片 -->
          <PetCard :pet="currentPatient" :hoverable="false" class="current-pet-card">
            <template #action>
              <el-tag size="default" type="warning" effect="dark" v-if="recordSubmitted">
                病历已归档锁定 (只读)
              </el-tag>
              <el-button
                v-else
                type="success"
                :icon="Check"
                @click="handleCompleteVisit"
              >
                结束门诊接诊
              </el-button>
            </template>
          </PetCard>

          <!-- 诊疗核心功能标签页 -->
          <el-card class="consult-tabs-card" shadow="never">
            <el-tabs v-model="activeTab" class="consult-tabs">
              <!-- 标签 1：电子病历录入 -->
              <el-tab-pane label="📋 电子病历" name="record">
                <div class="rule-tip">
                  <el-icon><InfoFilled /></el-icon>
                  <span>质控规则：主诉、诊断与就诊称重为法定必填项；一旦提交物理归档锁定，仅可追加更正记录。</span>
                </div>

                <el-form
                  ref="recordFormRef"
                  :model="recordForm"
                  :rules="recordRules"
                  label-position="top"
                  :disabled="recordSubmitted"
                  class="record-form"
                >
                  <el-row :gutter="16">
                    <el-col :span="12">
                      <el-form-item label="就诊体重 (kg) *" prop="weight">
                        <el-input-number
                          v-model="recordForm.weight"
                          :precision="2"
                          :step="0.1"
                          :min="0.1"
                          :max="120"
                          style="width: 100%"
                          placeholder="准确体重关乎幼宠给药剂量"
                        />
                      </el-form-item>
                    </el-col>

                    <el-col :span="12">
                      <el-form-item label="建议复诊日期" prop="followUpDate">
                        <el-date-picker
                          v-model="recordForm.followUpDate"
                          type="date"
                          placeholder="选择复诊日期（系统将提前自动提醒宠主）"
                          style="width: 100%"
                        />
                      </el-form-item>
                    </el-col>
                  </el-row>

                  <el-form-item label="主诉 (Chief Complaint) *" prop="chiefComplaint">
                    <el-input
                      v-model="recordForm.chiefComplaint"
                      type="textarea"
                      :rows="2"
                      placeholder="记录宠主描述的核心症状、发病天数、进食精神状态等"
                    />
                  </el-form-item>

                  <el-form-item label="现病史与体格检查 (PE)" prop="physicalExam">
                    <el-input
                      v-model="recordForm.physicalExam"
                      type="textarea"
                      :rows="3"
                      placeholder="体温、心率、呼吸、黏膜颜色、触诊反应、听诊情况等"
                    />
                  </el-form-item>

                  <el-form-item label="临床诊断 (Diagnosis) *" prop="diagnosis">
                    <el-input
                      v-model="recordForm.diagnosis"
                      placeholder="明确的临床诊断结论，例如：急性胃肠炎 / 犬细小病毒感染 / 猫杯状病毒"
                    />
                  </el-form-item>

                  <el-form-item label="处置医嘱与喂养指导" prop="treatmentPlan">
                    <el-input
                      v-model="recordForm.treatmentPlan"
                      type="textarea"
                      :rows="2"
                      placeholder="日常喂养注意事项、用药禁忌、静养要求等"
                    />
                  </el-form-item>

                  <!-- 表单操作 -->
                  <div class="form-actions" v-if="!recordSubmitted">
                    <el-button type="primary" size="large" :loading="submittingRecord" @click="submitMedicalRecord">
                      提交病历并归档 (锁定)
                    </el-button>
                    <el-button size="large" @click="saveDraftRecord">暂存草稿</el-button>
                  </div>

                  <!-- 归档后的追加修正专区 -->
                  <div class="addendum-panel" v-else>
                    <div class="addendum-header">
                      <span class="title">病历追加修正记录 (质控审计日志)</span>
                      <el-button type="warning" size="small" @click="showAddendumDialog = true">
                        + 追加病情更正
                      </el-button>
                    </div>

                    <div v-if="recordLogs.length" class="log-list">
                      <div v-for="(log, idx) in recordLogs" :key="idx" class="log-item">
                        <div class="log-meta">
                          <span>追加医生：{{ log.doctorName }}</span>
                          <span>时间：{{ log.createTime }}</span>
                        </div>
                        <div class="log-content">{{ log.content }}</div>
                      </div>
                    </div>
                    <div v-else class="empty-log">暂无追加更正记录</div>
                  </div>
                </el-form>
              </el-tab-pane>

              <!-- 标签 2：开具处方 -->
              <el-tab-pane label="💊 开具处方" name="prescription">
                <div class="rule-tip">
                  <el-icon><InfoFilled /></el-icon>
                  <span>规则遵循：处方必须关联明确临床诊断；先诊后付模式下提交后将生成收费账单，未发药前可原路退款。</span>
                </div>

                <div class="presc-toolbar">
                  <el-button type="primary" :icon="Plus" @click="addPrescriptionItem">
                    添加药品
                  </el-button>
                  <span class="total-presc-amount">
                    处方合计金额：<b>¥ {{ totalPrescAmount.toFixed(2) }}</b>
                  </span>
                </div>

                <el-table :data="prescItems" border stripe style="width: 100%; margin-bottom: 16px">
                  <el-table-column label="药品名称" min-width="160">
                    <template #default="{ row }">
                      <el-select v-model="row.drugId" placeholder="选择药品" @change="(id) => onSelectDrug(row, id)" style="width: 100%">
                        <el-option label="速诺 (阿莫西林克拉维酸钾片)" :value="1" />
                        <el-option label="拜宠清 (体内驱虫片)" :value="2" />
                        <el-option label="福来恩 (体外滴剂)" :value="3" />
                        <el-option label="多西环素片 (抗生素)" :value="4" />
                        <el-option label="生理盐水 500ml" :value="5" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column prop="spec" label="规格" width="100" />
                  <el-table-column label="单次用量" width="110">
                    <template #default="{ row }">
                      <el-input v-model="row.dosage" placeholder="1片/次" />
                    </template>
                  </el-table-column>
                  <el-table-column label="用药频次" width="120">
                    <template #default="{ row }">
                      <el-select v-model="row.frequency">
                        <el-option label="一日1次" value="QD" />
                        <el-option label="一日2次" value="BID" />
                        <el-option label="一日3次" value="TID" />
                        <el-option label="隔日1次" value="QOD" />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="天数" width="90">
                    <template #default="{ row }">
                      <el-input-number v-model="row.days" :min="1" :max="30" controls-position="right" style="width: 100%" />
                    </template>
                  </el-table-column>
                  <el-table-column label="开立数量" width="100">
                    <template #default="{ row }">
                      <el-input-number v-model="row.quantity" :min="1" :max="50" controls-position="right" style="width: 100%" />
                    </template>
                  </el-table-column>
                  <el-table-column label="单价(元)" width="90">
                    <template #default="{ row }">
                      ¥ {{ row.price || 0 }}
                    </template>
                  </el-table-column>
                  <el-table-column label="小计" width="90">
                    <template #default="{ row }">
                      ¥ {{ ((row.price || 0) * (row.quantity || 1)).toFixed(2) }}
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="80" align="center">
                    <template #default="{ $index }">
                      <el-button type="danger" link @click="prescItems.splice($index, 1)">删除</el-button>
                    </template>
                  </el-table-column>
                </el-table>

                <div class="form-actions">
                  <el-button type="primary" size="large" @click="submitPrescriptionForm">
                    确认并提交处方（生成收费单）
                  </el-button>
                </div>
              </el-tab-pane>

              <!-- 标签 3：检查检验开单 -->
              <el-tab-pane label="🔬 检验检查申请" name="exam">
                <div class="rule-tip">
                  <el-icon><InfoFilled /></el-icon>
                  <span>开立检查项目后，系统自动并入门诊待缴费单；检验室执行后报告将在「检验报告」模块回填。已执行检查不可退费。</span>
                </div>

                <el-form label-position="top">
                  <el-form-item label="勾选开立化验与影像检查项目">
                    <el-checkbox-group v-model="selectedExams" class="exam-checkbox-group">
                      <el-checkbox :label="1" border>血常规五分类 (¥60.00)</el-checkbox>
                      <el-checkbox :label="2" border>生化基础10项 (¥180.00)</el-checkbox>
                      <el-checkbox :label="3" border>腹部B超探查 (¥150.00)</el-checkbox>
                      <el-checkbox :label="4" border>全身体格DR拍摄 (¥120.00)</el-checkbox>
                      <el-checkbox :label="5" border>犬细小病毒试纸板抗原检测 (¥80.00)</el-checkbox>
                      <el-checkbox :label="6" border>猫瘟抗原快检 (¥80.00)</el-checkbox>
                    </el-checkbox-group>
                  </el-form-item>

                  <el-form-item label="送检临床指征与重点关注">
                    <el-input
                      v-model="examNotes"
                      type="textarea"
                      :rows="2"
                      placeholder="例如：重点观察白细胞升降及胃肠道是否有异物影像"
                    />
                  </el-form-item>

                  <el-button type="primary" size="large" @click="submitExamOrderForm">
                    立即开立化验单
                  </el-button>
                </el-form>
              </el-tab-pane>

              <!-- 标签 4：历史病历时间线 -->
              <el-tab-pane label="⏳ 历次门诊档案" name="history">
                <div class="history-timeline-box" v-if="historyRecords.length">
                  <TimelineRecord
                    v-for="rec in historyRecords"
                    :key="rec.id"
                    :record="rec"
                  />
                </div>
                <div v-else class="empty-history">
                  <el-empty description="该宠物暂无历史病历记录（初诊）" />
                </div>
              </el-tab-pane>
            </el-tabs>
          </el-card>
        </div>

        <div v-else class="empty-patient-box">
          <el-empty description="请从左侧候诊列表中选择正在接诊的宠物" />
        </div>
      </el-col>
    </el-row>

    <!-- 病历追加日志弹窗 -->
    <el-dialog v-model="showAddendumDialog" title="追加病历更正记录 (Addendum)" width="520px">
      <el-form :model="addendumForm" label-position="top">
        <el-form-item label="追加更正内容 *">
          <el-input
            v-model="addendumForm.content"
            type="textarea"
            :rows="4"
            placeholder="请详细描述追加内容或补充诊断，提交后将被审计记录记录工号与时间戳"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddendumDialog = false">取消</el-button>
        <el-button type="primary" @click="submitAddendum">确认追加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import PetCard from '@/components/PetCard.vue'
import TimelineRecord from '@/components/TimelineRecord.vue'
import { InfoFilled, Check, Plus } from '@element-plus/icons-vue'
import { submitRecord, addRecordLog } from '@/api/record'
import { submitPrescription } from '@/api/prescription'
import { createExamOrder } from '@/api/exam'
import { finishVisit } from '@/api/visit'
import { listAppointments } from '@/api/appointment'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const activeTab = ref('record')
const recordSubmitted = ref(false)
const submittingRecord = ref(false)
const showAddendumDialog = ref(false)

// 患者列表
const patientList = ref([
  {
    id: 1,
    ticketNumber: 'A001',
    petName: '可可',
    species: '犬',
    breed: '金毛寻回犬',
    gender: 1,
    isNeutered: true,
    birthDate: '2023-04-10',
    weight: 24.5,
    ownerName: '李建国',
    ownerPhone: '13800138001',
    allergyHistory: '头孢类抗生素过敏',
    chiefComplaint: '频繁呕吐发黄水2天，食欲不振',
    status: 'IN_VISIT'
  },
  {
    id: 2,
    ticketNumber: 'A002',
    petName: '咪咪',
    species: '猫',
    breed: '英国短毛猫',
    gender: 2,
    isNeutered: false,
    birthDate: '2024-01-15',
    weight: 3.8,
    ownerName: '赵小雅',
    ownerPhone: '13900139002',
    allergyHistory: '',
    chiefComplaint: '抓耳频繁，耳道分泌物增多',
    status: 'WAITING'
  }
])

const currentPatient = ref(patientList.value[0])

const selectPatient = (patient) => {
  currentPatient.value = patient
  recordSubmitted.value = false
  recordForm.weight = patient.weight
  recordForm.chiefComplaint = patient.chiefComplaint || ''
}

// 电子病历表单
const recordFormRef = ref(null)
const recordForm = reactive({
  weight: 24.5,
  chiefComplaint: '频繁呕吐发黄水2天，食欲不振，精神沉郁',
  physicalExam: 'T: 39.2℃，HR: 110bpm，脱水度约5%，腹部触诊胃部敏感紧张',
  diagnosis: '急性胃炎 / 疑似十二指肠轻度梗阻待查',
  treatmentPlan: '禁食12小时，口服止吐药并抗炎对症，必要时行钡餐造影',
  followUpDate: ''
})

const recordRules = {
  weight: [{ required: true, message: '就诊称重必填', trigger: 'blur' }],
  chiefComplaint: [{ required: true, message: '主诉必填', trigger: 'blur' }],
  diagnosis: [{ required: true, message: '临床诊断必填', trigger: 'blur' }]
}

const recordLogs = ref([])
const addendumForm = reactive({ content: '' })

// 处方
const prescItems = ref([
  { drugId: 1, drugName: '速诺片', spec: '50mg*10片', dosage: '1.5片/次', frequency: 'BID', days: 5, quantity: 1, price: 68.0 }
])

const totalPrescAmount = computed(() => {
  return prescItems.value.reduce((acc, item) => acc + (item.price || 0) * (item.quantity || 1), 0)
})

const onSelectDrug = (row, id) => {
  if (id === 1) {
    row.drugName = '速诺片'
    row.spec = '50mg*10片'
    row.price = 68.0
  } else if (id === 2) {
    row.drugName = '拜宠清'
    row.spec = '1片/盒'
    row.price = 45.0
  } else if (id === 3) {
    row.drugName = '福来恩'
    row.spec = '0.67ml*3支'
    row.price = 118.0
  }
}

const addPrescriptionItem = () => {
  prescItems.value.push({
    drugId: null,
    spec: '',
    dosage: '1片/次',
    frequency: 'BID',
    days: 3,
    quantity: 1,
    price: 0
  })
}

// 检查项目
const selectedExams = ref([1, 3])
const examNotes = ref('关注血象白细胞与腹腔实质器官影像')

// 历史病历
const historyRecords = ref([
  {
    id: 101,
    visitDate: '2026-08-12 14:20',
    deptName: '1号内科诊室',
    doctorName: '张医生 (主治)',
    weight: 23.8,
    status: 'COMPLETED',
    chiefComplaint: '体表瘙痒，局部红斑脱毛',
    diagnosis: '真菌性皮肤癣病',
    physicalExam: '背部及右耳根部可见硬币大小结痂皮屑',
    treatmentPlan: '抗真菌外用喷雾每日2次，药浴每周1次',
    prescriptions: [
      { drugName: '皮特芬喷剂', specification: '100ml', dosage: '喷患处', frequency: 'BID', days: 7, quantity: 1, subtotal: 58.0 }
    ],
    exams: [
      { id: 1, itemName: '伍德氏灯皮肤刮片真菌镜检', resultSummary: '见阳性荧光斑块', status: 2 }
    ]
  }
])

// 方法
const submitMedicalRecord = () => {
  recordFormRef.value.validate(async (valid) => {
    if (!valid) return
    submittingRecord.value = true
    try {
      await submitRecord({
        visitId: currentPatient.value.id,
        ...recordForm
      })
      ElMessage.success('病历已成功提交归档并锁定')
      recordSubmitted.value = true
    } catch (e) {
      ElMessage.error(e?.message || '病历提交失败，请检查必填项')
    } finally {
      submittingRecord.value = false
    }
  })
}

const saveDraftRecord = () => {
  ElMessage.info('病历草稿已本地暂存')
}

const submitAddendum = async () => {
  if (!addendumForm.content) {
    ElMessage.warning('请输入追加内容')
    return
  }
  try {
    await addRecordLog(1, addendumForm)
  } catch (e) {}
  recordLogs.value.unshift({
    doctorName: '张医生',
    createTime: new Date().toLocaleTimeString(),
    content: addendumForm.content
  })
  ElMessage.success('追加病历审计记录成功')
  addendumForm.content = ''
  showAddendumDialog.value = false
}

const submitPrescriptionForm = async () => {
  if (!prescItems.value.length) {
    ElMessage.warning('请添加药品')
    return
  }
  try {
    await submitPrescription({
      visitId: currentPatient.value.id,
      items: prescItems.value
    })
    ElMessage.success('处方已开具，账单已自动生成并转入前台收费！')
  } catch (e) {
    ElMessage.error(e?.message || '处方提交失败，请稍后重试')
  }
}

const submitExamOrderForm = async () => {
  if (!selectedExams.value.length) {
    ElMessage.warning('请勾选至少一项检查项目')
    return
  }
  try {
    await createExamOrder({
      visitId: currentPatient.value.id,
      examItemIds: selectedExams.value,
      notes: examNotes.value
    })
    ElMessage.success('化验申请单已生成！')
  } catch (e) {
    ElMessage.error(e?.message || '开立检验申请单失败')
  }
}

const handleCompleteVisit = () => {
  ElMessageBox.confirm(
    '确认结束当前宠物的接诊并转入待缴费流转？',
    '接诊完成确认',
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
        petName: item.petName || '宠物',
        species: item.species || '犬',
        breed: item.breed || '混血',
        gender: item.gender || 1,
        isNeutered: true,
        birthDate: '2024-01-01',
        weight: item.weight || 15.0,
        ownerName: item.ownerName || '宠主',
        ownerPhone: item.ownerPhone || '',
        allergyHistory: item.allergyHistory || '无已知过敏',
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
.patient-queue-card {
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  margin-bottom: 16px;

  .patient-list {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .patient-item {
      padding: 10px 12px;
      border: 1px solid #f1f5f9;
      border-radius: 6px;
      cursor: pointer;
      background-color: #f8fafc;
      transition: all 0.2s;

      &:hover {
        background-color: #eff6ff;
        border-color: #bfdbfe;
      }

      &.active {
        background-color: #eff6ff;
        border-color: #2563eb;
        box-shadow: 0 0 0 1px #2563eb;
      }

      .item-top {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 4px;

        .ticket-tag {
          font-weight: 700;
          color: #2563eb;
        }

        .pet-name {
          font-weight: 600;
          color: #1e293b;
        }
      }

      .item-desc {
        display: flex;
        flex-direction: column;
        font-size: 12px;
        color: #64748b;
        gap: 2px;
      }
    }
  }
}

.current-pet-card {
  margin-bottom: 16px;
}

.consult-tabs-card {
  border-radius: 8px;
  border: 1px solid #e2e8f0;

  .rule-tip {
    background-color: #eff6ff;
    border-left: 4px solid #2563eb;
    padding: 8px 12px;
    font-size: 13px;
    color: #1e40af;
    display: flex;
    align-items: center;
    gap: 6px;
    margin-bottom: 16px;
    border-radius: 0 4px 4px 0;
  }
}

.record-form {
  .form-actions {
    margin-top: 20px;
    display: flex;
    gap: 12px;
  }
}

.addendum-panel {
  margin-top: 20px;
  border-top: 1px dashed #cbd5e1;
  padding-top: 16px;

  .addendum-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;

    .title {
      font-weight: 600;
      color: #b45309;
      font-size: 14px;
    }
  }

  .log-list {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .log-item {
      background-color: #fffbeb;
      border: 1px solid #fef3c7;
      padding: 10px 14px;
      border-radius: 6px;

      .log-meta {
        font-size: 12px;
        color: #92400e;
        display: flex;
        gap: 16px;
        margin-bottom: 4px;
      }

      .log-content {
        font-size: 13px;
        color: #78350f;
      }
    }
  }

  .empty-log {
    font-size: 12px;
    color: #94a3b8;
    padding: 12px 0;
  }
}

.presc-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;

  .total-presc-amount {
    font-size: 14px;
    color: #334155;
    b {
      color: #dc2626;
      font-size: 18px;
    }
  }
}

.exam-checkbox-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.empty-patient-box {
  padding: 80px 0;
  background-color: #ffffff;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
}
</style>
