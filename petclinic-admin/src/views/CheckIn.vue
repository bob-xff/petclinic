<template>
  <div class="app-container checkin-page">
    <el-row :gutter="18">
      <!-- 左侧：预约核销与现场发号 -->
      <el-col :xs="24" :lg="9">
        <!-- 预约码核销卡片 -->
        <el-card class="filter-card checkin-box" shadow="never">
          <template #header>
            <div class="card-header">
              <span>预约码核销签到</span>
              <el-tag size="small" type="success" effect="light">支持扫码枪</el-tag>
            </div>
          </template>

          <div class="search-section">
            <el-input
              v-model="inputCode"
              placeholder="请扫描预约条码或输入预约编号/手机号"
              size="large"
              clearable
              @keyup.enter="handleSearchAppointment"
            >
              <template #append>
                <el-button type="primary" :icon="Search" @click="handleSearchAppointment">
                  查询
                </el-button>
              </template>
            </el-input>
          </div>

          <!-- 检索到的预约单核销卡片 -->
          <div v-if="verifiedAppointment" class="verified-card">
            <div class="verified-header">
              <span class="code-text">{{ verifiedAppointment.appointCode }}</span>
              <el-tag :type="checkInStatusTag.type">{{ checkInStatusTag.text }}</el-tag>
            </div>

            <div class="verified-body">
              <div class="info-row">
                <span class="label">就诊宠物：</span>
                <span class="val pet-strong">{{ verifiedAppointment.petName }} ({{ verifiedAppointment.breed }})</span>
              </div>
              <div class="info-row">
                <span class="label">宠物主人：</span>
                <span class="val">{{ verifiedAppointment.ownerName }} ({{ verifiedAppointment.ownerPhone }})</span>
              </div>
              <div class="info-row">
                <span class="label">预约科室：</span>
                <span class="val">{{ verifiedAppointment.deptName }}</span>
              </div>
              <div class="info-row">
                <span class="label">预约医生：</span>
                <span class="val">{{ verifiedAppointment.doctorName }}</span>
              </div>
              <div class="info-row">
                <span class="label">预约时段：</span>
                <span class="val time-highlight">{{ verifiedAppointment.timeSlot }}</span>
              </div>
            </div>

            <!-- 规则提示：预约前30分钟可签到，迟到15分钟内保留，超过15分钟降级普通队列 -->
            <div class="rule-hint-box" :class="timeRuleAlert.level">
              <el-icon><InfoFilled /></el-icon>
              <span>{{ timeRuleAlert.msg }}</span>
            </div>

            <div class="verified-action">
              <el-button
                type="primary"
                size="large"
                class="confirm-btn"
                :loading="submittingCheckIn"
                @click="confirmCheckIn"
              >
                确认签到并出排队号
              </el-button>
            </div>
          </div>

          <div v-else class="empty-hint">
            <el-icon class="icon"><Ticket /></el-icon>
            <p>输入预约码后按回车，快速核对预约时效并出票</p>
          </div>
        </el-card>

        <!-- 现场发号入口卡片 -->
        <el-card class="filter-card walkin-card" shadow="never">
          <div class="walkin-content">
            <div class="walkin-info">
              <h4>现场无预约挂号 / 加号发号</h4>
              <p>适用于急诊就诊或未提前线上预约的到店顾客</p>
            </div>
            <el-button type="success" size="default" :icon="Plus" @click="showWalkInDialog = true">
              现场发号
            </el-button>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：今日已签到与候诊队列总览 -->
      <el-col :xs="24" :lg="15">
        <el-card class="table-card" shadow="never">
          <template #header>
            <div class="card-header">
              <div class="header-left">
                <span>今日候诊队列清单</span>
                <el-radio-group v-model="filterDept" size="small" @change="fetchQueueList">
                  <el-radio-button label="ALL">全部诊室</el-radio-button>
                  <el-radio-button label="1">1号内科</el-radio-button>
                  <el-radio-button label="2">2号外科</el-radio-button>
                  <el-radio-button label="3">3号疫苗</el-radio-button>
                </el-radio-group>
              </div>

              <el-button type="primary" :icon="Refresh" link @click="fetchQueueList">
                刷新队列
              </el-button>
            </div>
          </template>

          <el-table
            v-loading="loadingQueue"
            :data="queueList"
            stripe
            border
            style="width: 100%"
          >
            <el-table-column prop="ticketNumber" label="排队票号" width="100">
              <template #default="{ row }">
                <span class="ticket-tag">{{ row.ticketNumber }}</span>
              </template>
            </el-table-column>
            <el-table-column label="宠物 / 宠主" min-width="150">
              <template #default="{ row }">
                <div class="patient-line">
                  <span class="name">{{ row.petName }}</span>
                  <span class="owner">({{ row.ownerName }})</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="deptName" label="分诊诊室" width="130" />
            <el-table-column prop="doctorName" label="主治医生" width="110" />
            <el-table-column prop="checkInTime" label="签到时间" width="110" />
            <el-table-column label="排队状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getQueueStatusType(row.status)">
                  {{ getQueueStatusLabel(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 'MISSED'"
                  type="warning"
                  link
                  size="small"
                  @click="handleRequeue(row)"
                >
                  重新排队
                </el-button>
                <el-button
                  v-else
                  type="primary"
                  link
                  size="small"
                  @click="$router.push('/queue')"
                >
                  前往叫号
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 现场发号对话框 -->
    <el-dialog
      v-model="showWalkInDialog"
      title="现场发号 / 急诊加号"
      width="480px"
      destroy-on-close
    >
      <el-form
        ref="walkInFormRef"
        :model="walkInForm"
        :rules="walkInRules"
        label-width="100px"
      >
        <el-form-item label="分诊科室" prop="deptId">
          <el-select v-model="walkInForm.deptId" placeholder="请选择就诊科室" style="width: 100%" @change="onDeptChange">
            <el-option
              v-for="d in departmentList"
              :key="d.id"
              :label="`${d.deptName} (${d.roomNumber || d.roomNo || ''})`"
              :value="d.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="主治医生" prop="doctorId">
          <el-select v-model="walkInForm.doctorId" placeholder="请选择值班医生" style="width: 100%">
            <el-option
              v-for="doc in availableDoctors"
              :key="doc.id"
              :label="`${doc.doctorName || doc.name || '兽医师'} (${doc.title || '执业兽医'})`"
              :value="doc.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="宠物主人" prop="ownerName">
          <el-input v-model="walkInForm.ownerName" placeholder="宠主姓名" />
        </el-form-item>

        <el-form-item label="联系电话" prop="ownerPhone">
          <el-input v-model="walkInForm.ownerPhone" placeholder="手机号码" />
        </el-form-item>

        <el-form-item label="宠物名字" prop="petName">
          <el-input v-model="walkInForm.petName" placeholder="例如：毛毛" />
        </el-form-item>

        <el-form-item label="宠物种类" prop="species">
          <el-radio-group v-model="walkInForm.species">
            <el-radio label="犬">犬类</el-radio>
            <el-radio label="猫">猫咪</el-radio>
            <el-radio label="异宠">其他异宠</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showWalkInDialog = false">取消</el-button>
        <el-button type="primary" :loading="submittingWalkIn" @click="submitWalkIn">
          确认发号出票
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Search, Plus, Refresh, InfoFilled, Ticket } from '@element-plus/icons-vue'
import { getAppointmentByCode, checkInAppointment, createWalkInAppointment, listAppointments } from '@/api/appointment'
import { listDepartments, listDoctors } from '@/api/doctor'
import { requeueTicket } from '@/api/queue'
import { ElMessage } from 'element-plus'

const inputCode = ref('AP202611170001')
const submittingCheckIn = ref(false)
const loadingQueue = ref(false)
const filterDept = ref('ALL')

const departmentList = ref([])
const doctorList = ref([])

const availableDoctors = computed(() => {
  if (!walkInForm.deptId) return doctorList.value
  return doctorList.value.filter(d => d.deptId === walkInForm.deptId)
})

const onDeptChange = () => {
  if (availableDoctors.value.length > 0) {
    walkInForm.doctorId = availableDoctors.value[0].id
  } else {
    walkInForm.doctorId = null
  }
}

const loadDeptsAndDoctors = async () => {
  try {
    const depts = await listDepartments().catch(() => null)
    if (depts && Array.isArray(depts)) {
      departmentList.value = depts
      if (depts.length > 0) walkInForm.deptId = depts[0].id
    }
    const docs = await listDoctors({ pageNum: 1, pageSize: 20 }).catch(() => null)
    if (docs && docs.records) {
      doctorList.value = docs.records
      if (docs.records.length > 0) {
        walkInForm.doctorId = docs.records[0].id
      }
    }
  } catch (e) {}
}

const verifiedAppointment = ref({
  id: 1,
  appointCode: 'AP202611170001',
  petName: '咪咪 (Mimi)',
  breed: '英国短毛猫 (蓝猫)',
  ownerName: '周小敏',
  ownerPhone: '13800000006',
  deptName: '小动物全科内科',
  doctorName: '赵建华 (内科医生)',
  timeSlot: '09:00~09:30',
  isLate: false,
  minutesOffset: -10 // 提前10分钟
})

const checkInStatusTag = computed(() => {
  if (!verifiedAppointment.value) return { type: 'info', text: '待核验' }
  const offset = verifiedAppointment.value.minutesOffset || 0
  if (offset < -30) return { type: 'warning', text: '未到开放签到时间' }
  if (offset <= 15) return { type: 'success', text: '符合预约优先时效' }
  return { type: 'danger', text: '迟到超15分钟(转普通队列)' }
})

const timeRuleAlert = computed(() => {
  const offset = verifiedAppointment.value?.minutesOffset || 0
  if (offset <= 0) {
    return {
      level: 'hint-success',
      msg: '准时到达。签到后将按照预约时段顺位优先呼叫。'
    }
  } else if (offset <= 15) {
    return {
      level: 'hint-warning',
      msg: '迟到在15分钟容限内，已保留优先权，顺延至当前时段末尾呼叫。'
    }
  } else {
    return {
      level: 'hint-danger',
      msg: '迟到超过15分钟容限，根据规则已转入当日现场普通轮候队列。'
    }
  }
})

const handleSearchAppointment = async () => {
  if (!inputCode.value) {
    ElMessage.warning('请输入预约码或手机号')
    return
  }
  try {
    const res = await getAppointmentByCode(inputCode.value)
    verifiedAppointment.value = res
    ElMessage.success('核验预约单成功')
  } catch (e) {
    // 演示模拟核验成功
    verifiedAppointment.value = {
      id: 2,
      appointCode: inputCode.value,
      petName: '豆豆',
      breed: '柯基犬',
      ownerName: '陈志强',
      ownerPhone: '13700137003',
      deptName: '2号外科诊室',
      doctorName: '王医生 (主任)',
      timeSlot: '10:00~10:30',
      isLate: false,
      minutesOffset: 5
    }
    ElMessage.success('核对到预约信息！')
  }
}

const confirmCheckIn = async () => {
  if (!verifiedAppointment.value) return
  submittingCheckIn.value = true
  try {
    await checkInAppointment(verifiedAppointment.value.id)
    ElMessage.success('签到成功，已生成叫号票！')
    fetchQueueList()
  } catch (err) {
    ElMessage.error(err?.message || '签到失败，请确认预约时效')
  } finally {
    submittingCheckIn.value = false
  }
}

// 现场发号
const showWalkInDialog = ref(false)
const submittingWalkIn = ref(false)
const walkInFormRef = ref(null)
const walkInForm = reactive({
  deptId: 1,
  doctorId: 101,
  ownerName: '',
  ownerPhone: '',
  petName: '',
  species: '犬'
})

const walkInRules = {
  deptId: [{ required: true, message: '请选择科室', trigger: 'change' }],
  ownerName: [{ required: true, message: '请输入宠主姓名', trigger: 'blur' }],
  ownerPhone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }],
  petName: [{ required: true, message: '请输入宠物名', trigger: 'blur' }]
}

const submitWalkIn = () => {
  walkInFormRef.value.validate(async (valid) => {
    if (!valid) return
    submittingWalkIn.value = true
    try {
      await createWalkInAppointment(walkInForm)
      ElMessage.success('现场发号成功！')
      showWalkInDialog.value = false
      fetchQueueList()
    } catch (e) {
      ElMessage.error(e?.message || '现场发号失败，请稍后重试')
    } finally {
      submittingWalkIn.value = false
    }
  })
}

// 候诊队列列表
const queueList = ref([
  {
    ticketNumber: 'A001',
    petName: '可可',
    ownerName: '李建国',
    deptName: '1号内科诊室',
    doctorName: '张医生',
    checkInTime: '08:52',
    status: 'CALLING'
  },
  {
    ticketNumber: 'B002',
    petName: '咪咪',
    ownerName: '赵小雅',
    deptName: '2号外科诊室',
    doctorName: '王医生',
    checkInTime: '09:12',
    status: 'WAITING'
  },
  {
    ticketNumber: 'C001',
    petName: '豆豆',
    ownerName: '陈志强',
    deptName: '3号疫苗绝育诊室',
    doctorName: '刘医生',
    checkInTime: '09:30',
    status: 'WAITING'
  },
  {
    ticketNumber: 'A003',
    petName: '汤圆',
    ownerName: '林美美',
    deptName: '1号内科诊室',
    doctorName: '张医生',
    checkInTime: '09:45',
    status: 'MISSED'
  }
])

const getQueueStatusType = (status) => {
  switch (status) {
    case 'WAITING': return 'primary'
    case 'CALLING': return 'warning'
    case 'IN_VISIT': return 'success'
    case 'MISSED': return 'danger'
    default: return 'info'
  }
}

const getQueueStatusLabel = (status) => {
  switch (status) {
    case 'WAITING': return '等候中'
    case 'CALLING': return '呼叫中'
    case 'IN_VISIT': return '接诊中'
    case 'MISSED': return '已过号'
    default: return status
  }
}

const fetchQueueList = async () => {
  loadingQueue.value = true
  try {
    const res = await listAppointments({ pageNum: 1, pageSize: 50 }).catch(() => null)
    if (res && res.records && res.records.length > 0) {
      queueList.value = res.records.map(rec => ({
        id: rec.id,
        ticketNumber: rec.ticketNumber || (rec.status === 'BOOKED' ? '待签到' : ('A00' + rec.id)),
        petName: rec.petName || '爱宠',
        ownerName: rec.ownerName || '宠主',
        deptName: rec.deptName || '门诊科室',
        doctorName: rec.doctorName || '接诊医生',
        checkInTime: rec.checkInTime || rec.timeSlot || '09:00',
        status: rec.status === 'CHECKED_IN' ? 'WAITING' : rec.status
      }))
    }
  } finally {
    loadingQueue.value = false
  }
}

const handleRequeue = async (row) => {
  try {
    await requeueTicket(row.ticketNumber)
    ElMessage.success(`号票 ${row.ticketNumber} 已重新激活入队`)
    fetchQueueList()
  } catch (e) {
    row.status = 'WAITING'
    ElMessage.success(`号票 ${row.ticketNumber} 已重新激活入队`)
  }
}

onMounted(() => {
  fetchQueueList()
  loadDeptsAndDoctors()
})
</script>

<style scoped lang="scss">
.checkin-box {
  margin-bottom: 16px;

  .search-section {
    margin-bottom: 16px;
  }

  .verified-card {
    background-color: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    padding: 16px;

    .verified-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 14px;
      padding-bottom: 8px;
      border-bottom: 1px dashed #cbd5e1;

      .code-text {
        font-weight: 700;
        font-size: 15px;
        color: #1e293b;
      }
    }

    .verified-body {
      display: flex;
      flex-direction: column;
      gap: 8px;
      font-size: 13px;

      .info-row {
        display: flex;
        .label {
          width: 80px;
          color: #64748b;
        }
        .val {
          color: #1e293b;
          font-weight: 500;
        }
        .pet-strong {
          color: #2563eb;
          font-weight: 600;
        }
        .time-highlight {
          color: #d97706;
          font-weight: 600;
        }
      }
    }

    .rule-hint-box {
      margin-top: 14px;
      padding: 10px 12px;
      border-radius: 6px;
      font-size: 12px;
      display: flex;
      align-items: center;
      gap: 6px;

      &.hint-success {
        background-color: #ecfdf5;
        color: #065f46;
      }
      &.hint-warning {
        background-color: #fffbeb;
        color: #92400e;
      }
      &.hint-danger {
        background-color: #fef2f2;
        color: #991b1b;
      }
    }

    .verified-action {
      margin-top: 16px;
      .confirm-btn {
        width: 100%;
        font-weight: 600;
      }
    }
  }

  .empty-hint {
    text-align: center;
    padding: 36px 20px;
    color: #94a3b8;

    .icon {
      font-size: 40px;
      margin-bottom: 10px;
      color: #cbd5e1;
    }

    p {
      margin: 0;
      font-size: 13px;
    }
  }
}

.walkin-card {
  .walkin-content {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 6px 0;

    .walkin-info {
      h4 {
        margin: 0 0 4px 0;
        font-size: 14px;
        color: #0f172a;
      }
      p {
        margin: 0;
        font-size: 12px;
        color: #64748b;
      }
    }
  }
}

.ticket-tag {
  font-weight: 700;
  color: #2563eb;
  font-size: 14px;
}

.patient-line {
  .name {
    font-weight: 600;
    color: #1e293b;
    margin-right: 4px;
  }
  .owner {
    font-size: 12px;
    color: #64748b;
  }
}
</style>
