<template>
  <div class="medipaw-consultation-layout">
    <ConsultationVitalsBar
      v-model:weight="recordForm.weight"
      :patient="currentPatient"
      :record-submitted="recordSubmitted"
      :submitting="submittingRecord"
      :calling-next="callingNext"
      :next-waiting-ticket="nextWaitingTicket"
      :is-submit-ready="isSubmitReady"
      :submit-validation-hint="submitValidationHint"
      @weight-change="checkAllDosageSafety"
      @recall="handleRecall"
      @pass-number="handlePassNumber"
      @call-next="handleCallNext"
      @submit-record="submitMedicalRecord"
    />

    <div class="consultation-body-grid">
      <ConsultationQueueSidebar
        v-model:collapsed="sidebarCollapsed"
        v-model:left-tab="leftTab"
        :patient-list="patientList"
        :current-patient="currentPatient"
        :history-records="historyRecords"
        @select-patient="selectPatient"
        @copy-complaint="copyHistoryComplaint"
      />

      <ConsultationSoapForm
        ref="soapFormRef"
        :species="currentPatient?.species"
        :record-submitted="recordSubmitted"
        :record-form="recordForm"
        :vital-signs="vitalSigns"
        :addendum-logs="addendumLogs"
        @open-addendum="openAddendumDialog"
        @insert-complaint="insertComplaint"
        @body-finding="handleBodyFindingAdded"
        @insert-diagnosis="insertDiagnosis"
        @set-revisit="setRevisit"
      />

      <ConsultationOrderPanel
        v-model:right-tab="rightTab"
        :disabled="recordSubmitted || !currentPatient"
        :weight="recordForm.weight"
        :drug-dict="drugDict"
        :presc-items="prescItems"
        :available-exam-items="availableExamItems"
        :selected-exams="selectedExams"
        :vaccine-form="vaccineForm"
        :vaccine-items="vaccineItems"
        :next-vaccine-date="calculatedNextVaccineDate"
        :recall-alert-date="recallAlertDate"
        :clinic-fee="clinicFee"
        :total-presc-amount="totalPrescAmount"
        :total-exam-amount="totalExamAmount"
        :total-vaccine-amount="totalVaccineAmount"
        :grand-total="grandTotal"
        @apply-package="applyDiseasePackage"
        @add-drug="handleAddDrugSelect"
        @remove-presc="(i) => prescItems.splice(i, 1)"
        @check-dosage="checkDosageSafety"
        @toggle-exam="toggleExam"
        @vaccine-template-change="onVaccineTemplateChange"
        @add-vaccine="addVaccineItem"
        @remove-vaccine="(i) => vaccineItems.splice(i, 1)"
      />
    </div>

    <el-dialog v-model="addendumDialogVisible" title="📝 追加病历说明 (Addendum 记录)" width="540px">
      <div class="addendum-dialog-body">
        <p class="dialog-tip">说明：已归档病历不可修改原始记录。追加内容将作为审计补记附加于病历末尾。</p>
        <el-input
          v-model="addendumContent"
          type="textarea"
          :rows="4"
          placeholder="请输入就诊体征复核、补充化验回传或宠主随访情况..."
        />
      </div>
      <template #footer>
        <el-button @click="addendumDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingAddendum" @click="confirmAddendum">确认追加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import { useUserStore } from '@/store/modules/user'
import { useQueueStore } from '@/store/modules/queue'
import { listVisits, finishVisit } from '@/api/visit'
import { listAppointments } from '@/api/appointment'
import { listDrugs } from '@/api/dict'
import { getRecordByVisitId, submitRecord, addRecordLog, getPetRecordTimeline } from '@/api/record'
import { submitPrescription } from '@/api/prescription'
import { createExamOrder } from '@/api/exam'
import { createVaccineRecord } from '@/api/vaccine'

import ConsultationVitalsBar from '@/components/consultation/ConsultationVitalsBar.vue'
import ConsultationQueueSidebar from '@/components/consultation/ConsultationQueueSidebar.vue'
import ConsultationSoapForm from '@/components/consultation/ConsultationSoapForm.vue'
import ConsultationOrderPanel from '@/components/consultation/ConsultationOrderPanel.vue'

const route = useRoute()
const userStore = useUserStore()
const queueStore = useQueueStore()

const soapFormRef = ref(null)
const sidebarCollapsed = ref(false)
const leftTab = ref('queue')
const rightTab = ref('presc')
const recordSubmitted = ref(false)
const submittedRecordId = ref(null)
const submittingRecord = ref(false)
const callingNext = ref(false)
const clinicFee = ref(30.0)

const patientList = ref([])
const currentPatient = ref(null)
const historyRecords = ref([])

const vitalSigns = reactive({
  temperature: 38.5,
  heartRate: 110,
  respRate: 24,
  mucosa: '粉红',
  bcs: '5/9'
})

const recordForm = reactive({
  weight: null,
  chiefComplaint: '',
  physicalExam: '',
  diagnosis: '',
  treatmentPlan: '',
  followUpDate: ''
})

const isSubmitReady = computed(() =>
  Boolean(currentPatient.value && recordForm.weight && recordForm.chiefComplaint?.trim() && recordForm.diagnosis?.trim())
)

const submitValidationHint = computed(() => {
  if (!currentPatient.value) return '请先从左侧队列选择就诊宠物'
  if (!recordForm.weight) return '请录入本次就诊称重'
  if (!recordForm.chiefComplaint?.trim()) return '请填写主诉与现病史'
  if (!recordForm.diagnosis?.trim()) return '请明确临床初步诊断'
  return '所有质控必填项已通过，点击提交病历'
})

const nextWaitingTicket = computed(() => {
  const rooms = queueStore.rooms || []
  const waitingRoom = rooms.find(r => r.waitingList && r.waitingList.length > 0)
  if (waitingRoom) return waitingRoom.waitingList[0].ticketNumber
  const localWait = patientList.value.find(p => String(p.status).toUpperCase() === 'WAITING')
  return localWait ? localWait.ticketNumber : '无待诊'
})

const drugDict = ref([
  { id: 1, name: '速诺片 (阿莫西林克拉维酸钾)', spec: '50mg*10片', stock: 48, price: 68.0, unit: '片' },
  { id: 2, name: '拜宠清 (广谱驱虫片)', spec: '1片/盒', stock: 30, price: 45.0, unit: '片' },
  { id: 3, name: '爱沃克 (体内外一体化滴剂)', spec: '0.8ml*3支', stock: 22, price: 128.0, unit: '支' },
  { id: 4, name: '可鲁抗菌眼膏', spec: '5g/支', stock: 16, price: 38.0, unit: '支' },
  { id: 5, name: '胃溃宁 (硫糖铝混悬液)', spec: '100ml/瓶', stock: 15, price: 52.0, unit: 'ml' }
])

const prescItems = ref([])
const availableExamItems = [
  { id: 1, name: '全血细胞五分类计数 (CBC)', desc: '评估白细胞红细胞血小板与炎症', price: 60.0 },
  { id: 2, name: '急诊生化十项 (肝肾电解质)', desc: 'ALT, AST, CREA, BUN等器官功能', price: 180.0 },
  { id: 3, name: '血清淀粉样蛋白 A / CRP', desc: '急性全身性炎症超敏指示', price: 90.0 },
  { id: 4, name: '数字化X射线摄影 (DR双位)', desc: '胸腔心肺及腹腔胃肠异物透视', price: 160.0 },
  { id: 5, name: '全腹部彩色数字多普勒超声', desc: '实质脏器结构及胃肠蠕动检查', price: 180.0 },
  { id: 6, name: '深层皮肤刮片及拔毛镜检', desc: '真菌孢子及螨虫镜下排查', price: 40.0 },
  { id: 7, name: '双侧耳道分泌物细胞学镜检', desc: '耳痒螨、马拉色菌及细菌鉴别', price: 45.0 },
  { id: 8, name: '粪便常规浮聚及显微镜检', desc: '寄生虫卵、球虫及滴虫快速检查', price: 35.0 }
]
const selectedExams = ref([])

const vaccineForm = reactive({
  template: 'cat_core_3',
  batchNo: '硕腾妙三多 / 202610A'
})
const vaccineItems = ref([])

const calculatedNextVaccineDate = computed(() => {
  const d = dayjs()
  return (vaccineForm.template.includes('deworm') ? d.add(1, 'month') : d.add(1, 'year')).format('YYYY-MM-DD')
})

const recallAlertDate = computed(() => dayjs(calculatedNextVaccineDate.value).subtract(7, 'day').format('YYYY-MM-DD'))

const checkDosageSafety = (item) => {
  const w = recordForm.weight || 5
  if (item.drugId === 1) {
    const minDose = Math.max(0.5, Number(((w * 12.5) / 50).toFixed(1)))
    const maxDose = Math.max(1, Number(((w * 25.0) / 50).toFixed(1)))
    item.recommendDoseRange = `${minDose}~${maxDose} 片/次`
    item.isOverdose = item.singleDose > maxDose * 1.4
  } else {
    item.recommendDoseRange = '1 剂量单位/次'
    item.isOverdose = item.singleDose > 3
  }
}

const checkAllDosageSafety = () => prescItems.value.forEach(checkDosageSafety)

const handleAddDrugSelect = (drugId) => {
  const found = drugDict.value.find(d => d.id === drugId)
  if (!found) return
  const item = {
    drugId: found.id,
    drugName: found.name,
    spec: found.spec,
    singleDose: 1,
    doseUnit: found.unit,
    route: '口服',
    frequency: 'BID',
    days: 3,
    quantity: 1,
    price: found.price,
    isOverdose: false,
    recommendDoseRange: '1 单位/次'
  }
  checkDosageSafety(item)
  prescItems.value.push(item)
}

const toggleExam = (id) => {
  const idx = selectedExams.value.indexOf(id)
  if (idx > -1) selectedExams.value.splice(idx, 1)
  else selectedExams.value.push(id)
}

const onVaccineTemplateChange = (val) => {
  if (val.includes('deworm')) vaccineForm.batchNo = '爱沃克 / 批号 202609X'
  else if (val.includes('rabies')) vaccineForm.batchNo = '狂犬灭活疫苗 / 批号 202611R'
  else vaccineForm.batchNo = '硕腾妙三多 / 批号 202610A'
}

const addVaccineItem = () => {
  vaccineItems.value.push({
    vaccineType: vaccineForm.template,
    name: vaccineForm.template === 'cat_core_3' ? '猫三联核心疫苗' : (vaccineForm.template === 'deworm' ? '体内外驱虫' : '狂犬病灭活疫苗'),
    batchNo: vaccineForm.batchNo,
    price: vaccineForm.template === 'deworm' ? 70.0 : 120.0,
    nextDate: calculatedNextVaccineDate.value
  })
  ElMessage.success('已加入本次接种清单，随病历归档保存')
}

const applyDiseasePackage = (pkgKey) => {
  if (recordSubmitted.value) return
  if (pkgKey === 'cat_stomatitis') {
    recordForm.diagnosis = '猫口炎'
    if (!recordForm.chiefComplaint) recordForm.chiefComplaint = '进食困难，流涎，牙龈红肿'
    prescItems.value = [{
      drugId: 1, drugName: '速诺片 (阿莫西林克拉维酸钾)', spec: '50mg*10片',
      singleDose: 1, doseUnit: '片', route: '口服', frequency: 'BID', days: 7, quantity: 1, price: 68.0,
      isOverdose: false, recommendDoseRange: '1.0~1.5 片/次'
    }]
    selectedExams.value = [1, 3]
  } else if (pkgKey === 'dog_gastro') {
    recordForm.diagnosis = '犬急性肠胃炎'
    if (!recordForm.chiefComplaint) recordForm.chiefComplaint = '突发呕吐伴软便，精神沉郁'
    prescItems.value = [{
      drugId: 5, drugName: '胃溃宁 (硫糖铝混悬液)', spec: '100ml/瓶',
      singleDose: 2, doseUnit: 'ml', route: '口服', frequency: 'BID', days: 5, quantity: 1, price: 52.0,
      isOverdose: false, recommendDoseRange: '1 单位/次'
    }]
    selectedExams.value = [1, 2, 8]
  } else if (pkgKey === 'health_check') {
    selectedExams.value = [1, 2, 3, 4, 5, 8]
  }
  checkAllDosageSafety()
  ElMessage.success('已应用标准组套方案，请医生核对体征与剂量')
}

const totalPrescAmount = computed(() => prescItems.value.reduce((acc, it) => acc + (it.price || 0) * (it.quantity || 1), 0))
const totalExamAmount = computed(() =>
  selectedExams.value.reduce((acc, id) => {
    const ex = availableExamItems.find(e => e.id === id)
    return acc + (ex ? ex.price : 0)
  }, 0)
)
const totalVaccineAmount = computed(() => vaccineItems.value.reduce((acc, v) => acc + (v.price || 0), 0))
const grandTotal = computed(() => clinicFee.value + totalPrescAmount.value + totalExamAmount.value + totalVaccineAmount.value)

const selectPatient = async (patient) => {
  currentPatient.value = patient
  recordSubmitted.value = false
  submittedRecordId.value = null
  recordForm.weight = patient.weight || null
  recordForm.chiefComplaint = patient.chiefComplaint || ''
  recordForm.physicalExam = ''
  recordForm.diagnosis = ''
  recordForm.treatmentPlan = ''
  recordForm.followUpDate = ''
  prescItems.value = []
  selectedExams.value = []
  vaccineItems.value = []
  addendumLogs.value = []

  if (patient.visitId) {
    try {
      const existing = await getRecordByVisitId(patient.visitId).catch(() => null)
      if (existing && existing.id) {
        submittedRecordId.value = existing.id
        recordForm.weight = Number(existing.weight || patient.weight || 4)
        recordForm.chiefComplaint = existing.chiefComplaint || ''
        recordForm.physicalExam = existing.physicalExam || ''
        recordForm.diagnosis = existing.diagnosis || ''
        recordForm.treatmentPlan = existing.medicalAdvice || ''
        recordForm.followUpDate = existing.revisitDate || ''
        recordSubmitted.value = existing.status === 'submitted' || existing.status === 1
      }
    } catch (e) {
      console.warn('[Consultation] 查询既有病历失败:', e)
    }
  }

  if (patient.petId) {
    try {
      const timeline = await getPetRecordTimeline(patient.petId).catch(() => [])
      historyRecords.value = (Array.isArray(timeline) ? timeline : []).map(r => ({
        id: r.id,
        visitDate: r.createTime || '--',
        doctorName: `医生 #${r.doctorId || ''}`,
        weight: r.weight,
        diagnosis: r.diagnosis || '门诊接诊',
        chiefComplaint: r.chiefComplaint || '--',
        type: 'clinic'
      }))
    } catch (e) {
      historyRecords.value = []
    }
  } else {
    historyRecords.value = []
  }
}

const insertComplaint = (chip) => {
  recordForm.chiefComplaint = recordForm.chiefComplaint ? `${recordForm.chiefComplaint}，${chip}` : chip
}
const insertDiagnosis = (diag) => {
  recordForm.diagnosis = recordForm.diagnosis ? `${recordForm.diagnosis} / ${diag}` : diag
}
const handleBodyFindingAdded = (finding) => {
  recordForm.physicalExam = recordForm.physicalExam ? `${recordForm.physicalExam}；${finding}` : finding
}
const setRevisit = (days) => {
  recordForm.followUpDate = dayjs().add(days, 'day').format('YYYY-MM-DD')
}
const copyHistoryComplaint = (text) => {
  if (text) {
    recordForm.chiefComplaint = text
    ElMessage.success('已引用历史主诉至当前病历')
  }
}

const handleCallNext = async () => {
  const doctorId = currentPatient.value?.doctorId || userStore.doctorId || 1
  const deptId = currentPatient.value?.deptId || 1
  callingNext.value = true
  try {
    await queueStore.callNextTicket({ deptId, doctorId })
    await loadPatients()
  } catch (e) {
    ElMessage.error(e?.message || '呼叫下一位失败')
  } finally {
    callingNext.value = false
  }
}

const handleRecall = async () => {
  const room = queueStore.rooms.find(r => r.currentTicket)
  if (!room?.currentTicket?.ticketId) {
    ElMessage.warning('当前诊室暂无正在呼叫的候诊票')
    return
  }
  try {
    await queueStore.recallCurrentTicket(room.currentTicket.ticketId)
  } catch (e) {
    ElMessage.error(e?.message || '重呼失败')
  }
}

const handlePassNumber = async () => {
  const room = queueStore.rooms.find(r => r.currentTicket)
  if (!room?.currentTicket?.ticketId) {
    ElMessage.warning('当前诊室暂无正在呼叫的候诊票')
    return
  }
  try {
    await queueStore.skipCurrentTicket(room.currentTicket.ticketId)
    await loadPatients()
  } catch (e) {
    ElMessage.error(e?.message || '过号处理失败')
  }
}

const submitMedicalRecord = () => {
  if (!currentPatient.value) return
  soapFormRef.value?.validate(async (valid) => {
    if (!valid) return
    submittingRecord.value = true
    try {
      const visitId = currentPatient.value.visitId
      const saved = await submitRecord({
        visitId,
        petId: currentPatient.value.petId,
        ownerId: currentPatient.value.ownerId,
        doctorId: currentPatient.value.doctorId || userStore.doctorId || 1,
        deptId: currentPatient.value.deptId || 1,
        weight: recordForm.weight,
        chiefComplaint: recordForm.chiefComplaint,
        physicalExam: recordForm.physicalExam || `T:${vitalSigns.temperature}℃, P:${vitalSigns.heartRate}次/分, R:${vitalSigns.respRate}次/分`,
        diagnosis: recordForm.diagnosis,
        medicalAdvice: recordForm.treatmentPlan,
        revisitDate: recordForm.followUpDate || undefined
      })
      submittedRecordId.value = saved?.id || submittedRecordId.value

      if (prescItems.value.length > 0) {
        await submitPrescription({
          visitId,
          recordId: submittedRecordId.value,
          petId: currentPatient.value.petId,
          ownerId: currentPatient.value.ownerId,
          doctorId: currentPatient.value.doctorId || userStore.doctorId || 1,
          diagnosis: recordForm.diagnosis,
          items: prescItems.value
        })
      }

      if (selectedExams.value.length > 0) {
        await createExamOrder({
          visitId,
          recordId: submittedRecordId.value,
          petId: currentPatient.value.petId,
          ownerId: currentPatient.value.ownerId,
          doctorId: currentPatient.value.doctorId || userStore.doctorId || 1,
          examItemIds: selectedExams.value,
          notes: `门诊检查项目(${selectedExams.value.length}项)`
        })
      }

      for (const vac of vaccineItems.value) {
        await createVaccineRecord({
          petId: currentPatient.value.petId,
          ownerId: currentPatient.value.ownerId,
          visitId,
          vaccineName: vac.name,
          vaccineType: vac.vaccineType,
          batchNo: vac.batchNo,
          inoculateDate: dayjs().format('YYYY-MM-DD'),
          nextDueDate: vac.nextDate
        })
      }

      await finishVisit(visitId)
      recordSubmitted.value = true
      ElMessage.success('✓ 病历已归档冻结，处方/化验及先诊后付账单已生成！')
      await loadPatients()
    } catch (e) {
      ElMessage.error(e?.message || '提交病历或开立单据失败，请核对必填项与状态')
    } finally {
      submittingRecord.value = false
    }
  })
}

const addendumDialogVisible = ref(false)
const addendumContent = ref('')
const savingAddendum = ref(false)
const addendumLogs = ref([])

const openAddendumDialog = () => {
  addendumContent.value = ''
  addendumDialogVisible.value = true
}

const confirmAddendum = async () => {
  if (!addendumContent.value.trim()) {
    ElMessage.warning('请输入追加内容')
    return
  }
  if (!submittedRecordId.value) {
    ElMessage.error('未找到已归档的病历 ID，无法追加日志')
    return
  }
  savingAddendum.value = true
  try {
    await addRecordLog(submittedRecordId.value, {
      recordId: submittedRecordId.value,
      doctorId: currentPatient.value?.doctorId || userStore.doctorId || 1,
      modifyReason: '门诊补充说明',
      appendContent: addendumContent.value.trim()
    })
    addendumLogs.value.push({
      time: new Date().toLocaleTimeString(),
      author: userStore.userName,
      content: addendumContent.value.trim()
    })
    ElMessage.success('病历追加记录已保存并记入审计日志！')
    addendumDialogVisible.value = false
  } catch (e) {
    ElMessage.error(e?.message || '追加病历审计日志失败')
  } finally {
    savingAddendum.value = false
  }
}

const loadPatients = async () => {
  try {
    const [visitsRes, apptsRes, drugsRes] = await Promise.all([
      listVisits({ pageNum: 1, pageSize: 30 }),
      listAppointments({ pageNum: 1, pageSize: 30 }).catch(() => ({ records: [] })),
      listDrugs().catch(() => null)
    ])

    const drugRecords = drugsRes?.records || (Array.isArray(drugsRes) ? drugsRes : [])
    if (drugRecords.length > 0) {
      drugDict.value = drugRecords.map(d => {
        let meta = {}
        if (d.remark && d.remark.startsWith('{')) {
          try { meta = JSON.parse(d.remark) } catch (parseErr) { console.warn('[Consultation] parse drug remark:', parseErr) }
        }
        return {
          id: d.id,
          name: d.dictLabel || d.name,
          spec: meta.spec || '常规规格',
          stock: d.stock || 50,
          price: meta.price || 50.0,
          unit: '片'
        }
      })
    }

    const appts = apptsRes?.records || []
    const visits = visitsRes?.records || []
    const mapped = visits.map((v, idx) => {
      const appt = appts.find(a => a.id === v.appointmentId)
      return {
        id: v.id,
        visitId: v.id,
        visitNo: v.visitNo,
        petId: v.petId,
        ownerId: v.ownerId,
        doctorId: v.doctorId,
        deptId: v.deptId,
        ticketNumber: appt?.ticketNumber || v.visitNo || `V${v.id}`,
        petName: appt?.petName || `宠物 #${v.petId}`,
        species: appt?.species || '宠物',
        breed: appt?.breed || '',
        gender: 1,
        isNeutered: true,
        weight: null,
        lastWeight: null,
        ownerName: appt?.ownerName || `宠主 #${v.ownerId}`,
        ownerPhone: appt?.ownerPhone || '',
        allergyHistory: '',
        fasLevel: 'LOW',
        chiefComplaint: appt?.remark || '',
        status: v.status || 'waiting'
      }
    })

    patientList.value = mapped
    const targetId = route.query.visitId ? Number(route.query.visitId) : null
    const matched = (targetId && mapped.find(p => p.visitId === targetId)) ||
      mapped.find(p => p.visitId === currentPatient.value?.visitId) ||
      mapped[0]
    if (matched) {
      await selectPatient(matched)
    } else {
      currentPatient.value = null
    }
  } catch (e) {
    ElMessage.error(e?.message || '加载接诊患者队列失败')
    patientList.value = []
    currentPatient.value = null
  }
}

onMounted(() => {
  loadPatients()
})
</script>

<style scoped lang="scss">
.medipaw-consultation-layout {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 56px);
  background-color: var(--el-bg-color-page);
  overflow: hidden;
}

.consultation-body-grid {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.addendum-dialog-body {
  .dialog-tip {
    font-size: 12px;
    color: #64748B;
    margin-bottom: 10px;
  }
}

@media (max-width: 1340px) {
  .consultation-body-grid {
    flex-wrap: wrap;
    overflow-y: auto;
  }
}

@media (max-width: 860px) {
  .consultation-body-grid {
    flex-direction: column;
  }
}
</style>
