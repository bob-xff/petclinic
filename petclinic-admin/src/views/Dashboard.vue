<template>
  <div class="app-container dashboard-page">
    <!-- 顶部欢迎与问候条 -->
    <div class="welcome-bar">
      <div class="user-greeting">
        <h2>您好，{{ userStore.userName }}{{ roleEmoji }} {{ roleLabel }}</h2>
        <p class="greeting-subtitle">今天是 {{ todayText }}，{{ roleGreeting }}</p>
      </div>

      <div class="quick-nav-actions">
        <!-- 护士快捷入口 -->
        <template v-if="currentRole === 'nurse'">
          <el-button type="primary" :icon="Ticket" @click="$router.push('/checkin')">
            签到分诊
          </el-button>
          <el-button type="success" :icon="Bell" @click="$router.push('/queue')">
            叫号面板
          </el-button>
          <el-button type="warning" :icon="Money" @click="$router.push('/billing')">
            门诊收费
          </el-button>
          <el-button type="info" :icon="User" @click="$router.push('/customers')">
            客户档案
          </el-button>
        </template>
        <!-- 医生快捷入口 -->
        <template v-else-if="currentRole === 'doctor'">
          <el-button type="success" :icon="Bell" @click="$router.push('/queue')">
            叫号面板
          </el-button>
          <el-button type="warning" :icon="FirstAidKit" @click="$router.push('/consultation')">
            接诊工作台
          </el-button>
          <el-button type="primary" :icon="Document" @click="$router.push('/exam-report')">
            检验报告
          </el-button>
        </template>
        <!-- 管理员快捷入口 -->
        <template v-else>
          <el-button type="primary" :icon="Ticket" @click="$router.push('/checkin')">
            签到分诊
          </el-button>
          <el-button type="success" :icon="Bell" @click="$router.push('/queue')">
            叫号面板
          </el-button>
          <el-button type="warning" :icon="FirstAidKit" @click="$router.push('/consultation')">
            接诊工作台
          </el-button>
          <el-button type="info" :icon="Money" @click="$router.push('/billing')">
            门诊收费
          </el-button>
        </template>
      </div>
    </div>

    <!-- 4 个核心今日门诊统计卡片 -->
    <el-row :gutter="16" class="stats-row">
      <el-col :xs="12" :sm="6">
        <el-card class="stat-card waiting" shadow="hover">
          <div class="stat-content">
            <div class="stat-text">
              <span class="label">今日待诊</span>
              <span class="number">{{ stats.waitingCount }}</span>
            </div>
            <div class="stat-icon-wrapper">
              <el-icon><Clock /></el-icon>
            </div>
          </div>
          <div class="stat-footer">
            <span>较昨日同时段</span>
            <span class="trend-up">+12%</span>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="stat-card in-visit" shadow="hover">
          <div class="stat-content">
            <div class="stat-text">
              <span class="label">当前在诊</span>
              <span class="number">{{ stats.inVisitCount }}</span>
            </div>
            <div class="stat-icon-wrapper">
              <el-icon><FirstAidKit /></el-icon>
            </div>
          </div>
          <div class="stat-footer">
            <span>3 诊室并行服务中</span>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="stat-card completed" shadow="hover">
          <div class="stat-content">
            <div class="stat-text">
              <span class="label">今日已接诊</span>
              <span class="number">{{ stats.completedCount }}</span>
            </div>
            <div class="stat-icon-wrapper">
              <el-icon><CircleCheckFilled /></el-icon>
            </div>
          </div>
          <div class="stat-footer">
            <span>平均接诊时长 18 分钟</span>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="stat-card missed" shadow="hover">
          <div class="stat-content">
            <div class="stat-text">
              <span class="label">今日爽约</span>
              <span class="number text-danger">{{ stats.missedCount }}</span>
            </div>
            <div class="stat-icon-wrapper">
              <el-icon><WarningFilled /></el-icon>
            </div>
          </div>
          <div class="stat-footer">
            <span>爽约率 3.2% (规则:累计2次限约7天)</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 今日就诊流转列表 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span>今日门诊预约与挂号流转</span>
            <el-radio-group v-model="filterStatus" size="small" @change="fetchAppointmentList">
              <el-radio-button label="ALL">全部</el-radio-button>
              <el-radio-button label="WAITING">待签到/候诊</el-radio-button>
              <el-radio-button label="IN_VISIT">在诊中</el-radio-button>
              <el-radio-button label="COMPLETED">已完成</el-radio-button>
              <el-radio-button label="MISSED">爽约</el-radio-button>
            </el-radio-group>
          </div>

          <div class="header-actions">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索宠主姓名/手机号/宠物名"
              :prefix-icon="Search"
              clearable
              size="default"
              style="width: 260px"
              @keyup.enter="fetchAppointmentList"
            />
            <el-button type="primary" :icon="Refresh" @click="fetchAppointmentList">
              刷新
            </el-button>
          </div>
        </div>
      </template>

      <el-table
        v-loading="loadingTable"
        :data="appointmentList"
        stripe
        border
        style="width: 100%"
      >
        <el-table-column prop="appointCode" label="预约编号" width="130" />
        <el-table-column label="宠物档案" min-width="160">
          <template #default="{ row }">
            <div class="pet-cell">
              <span class="pet-name">{{ row.petName }}</span>
              <el-tag size="small" type="info">{{ row.species }} · {{ row.breed }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="宠物主" min-width="140">
          <template #default="{ row }">
            <span>{{ row.ownerName }} ({{ row.ownerPhone }})</span>
          </template>
        </el-table-column>
        <el-table-column prop="deptName" label="就诊科室" width="120" />
        <el-table-column prop="doctorName" label="预约主治医生" width="130" />
        <el-table-column prop="timeSlot" label="预约时段" width="120" />
        <el-table-column prop="ticketNumber" label="排队票号" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.ticketNumber" type="primary" effect="dark" size="small">
              {{ row.ticketNumber }}
            </el-tag>
            <span v-else class="text-secondary">未取号</span>
          </template>
        </el-table-column>
        <el-table-column label="就诊状态" width="110">
          <template #default="{ row }">
            <el-tag :type="getStatusTagType(row.status)">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'BOOKED' && currentRole !== 'doctor'"
              type="primary"
              link
              size="small"
              @click="handleCheckIn(row)"
            >
              签到取号
            </el-button>
            <el-button
              v-if="row.status === 'WAITING' && currentRole !== 'nurse'"
              type="success"
              link
              size="small"
              @click="handleGoConsult(row)"
            >
              叫号接诊
            </el-button>
            <el-button
              v-if="row.status === 'UNPAID' && currentRole !== 'doctor'"
              type="warning"
              link
              size="small"
              @click="$router.push('/billing')"
            >
              去收费
            </el-button>
            <el-button
              type="info"
              link
              size="small"
              @click="showDetail(row)"
            >
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :total="pagination.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="fetchAppointmentList"
          @current-change="fetchAppointmentList"
        />
      </div>
    </el-card>

    <!-- 挂号与就诊详情弹窗 -->
    <el-dialog v-model="showDetailDialog" title="预约挂号流转详情" width="540px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="预约编号" :span="2">
          <b>{{ selectedAppointment.appointCode }}</b>
        </el-descriptions-item>
        <el-descriptions-item label="宠物档案">
          {{ selectedAppointment.petName }} ({{ selectedAppointment.species }} · {{ selectedAppointment.breed }})
        </el-descriptions-item>
        <el-descriptions-item label="宠物主人">
          {{ selectedAppointment.ownerName }}
        </el-descriptions-item>
        <el-descriptions-item label="联系手机">
          {{ selectedAppointment.ownerPhone }}
        </el-descriptions-item>
        <el-descriptions-item label="就诊科室">
          {{ selectedAppointment.deptName }}
        </el-descriptions-item>
        <el-descriptions-item label="主治医生">
          {{ selectedAppointment.doctorName }}
        </el-descriptions-item>
        <el-descriptions-item label="预约时段">
          {{ selectedAppointment.timeSlot }}
        </el-descriptions-item>
        <el-descriptions-item label="排队票号">
          <el-tag v-if="selectedAppointment.ticketNumber" type="primary" effect="dark">
            {{ selectedAppointment.ticketNumber }}
          </el-tag>
          <span v-else>未取号</span>
        </el-descriptions-item>
        <el-descriptions-item label="就诊状态">
          <el-tag :type="getStatusTagType(selectedAppointment.status)">
            {{ getStatusLabel(selectedAppointment.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="初诊备注" :span="2">
          {{ selectedAppointment.remark || '无特殊初诊症状说明' }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="showDetailDialog = false">关闭</el-button>
        <el-button
          v-if="selectedAppointment.status === 'BOOKED' && currentRole !== 'doctor'"
          type="primary"
          @click="handleCheckIn(selectedAppointment); showDetailDialog = false"
        >
          立即签到取号
        </el-button>
        <el-button
          v-if="selectedAppointment.status === 'WAITING' && currentRole !== 'nurse'"
          type="success"
          @click="handleGoConsult(selectedAppointment); showDetailDialog = false"
        >
          进入接诊工作台
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { getTodayVisitStats } from '@/api/visit'
import { listAppointments, checkInAppointment } from '@/api/appointment'
import {
  Ticket,
  Bell,
  FirstAidKit,
  Money,
  Clock,
  CircleCheckFilled,
  WarningFilled,
  Search,
  Refresh,
  Document,
  User
} from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

const todayText = dayjs().format('YYYY年MM月DD日 星期dd')

// 角色相关计算属性
const currentRole = computed(() => (userStore.role || '').toLowerCase())

const roleEmoji = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '👩‍⚕️'
    case 'doctor': return '👨‍⚕️'
    case 'admin': return '🏥'
    default: return '👨‍⚕️'
  }
})

const roleLabel = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '(前台)'
    case 'doctor': return '(门诊)'
    case 'admin': return '(管理)'
    default: return ''
  }
})

const roleGreeting = computed(() => {
  switch (currentRole.value) {
    case 'nurse': return '门诊运行正常。请关注签到分诊与候诊排队状态。'
    case 'doctor': return '门诊运行正常。请关注待接诊患者队列与诊疗进度。'
    case 'admin': return '门诊运行正常。请关注整体经营数据与异常预警。'
    default: return '门诊运行正常。'
  }
})

const stats = reactive({
  waitingCount: 8,
  inVisitCount: 3,
  completedCount: 24,
  missedCount: 1
})

const filterStatus = ref('ALL')
const searchKeyword = ref('')
const loadingTable = ref(false)

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 4
})

const appointmentList = ref([
  {
    id: 1,
    appointCode: 'AP20261117001',
    petName: '可可',
    species: '犬',
    breed: '金毛寻回犬',
    ownerName: '李建国',
    ownerPhone: '13800138001',
    deptName: '1号内科诊室',
    doctorName: '张医生 (主治)',
    timeSlot: '09:00~09:30',
    ticketNumber: 'A001',
    status: 'IN_VISIT'
  },
  {
    id: 2,
    appointCode: 'AP20261117002',
    petName: '咪咪',
    species: '猫',
    breed: '英国短毛猫',
    ownerName: '赵小雅',
    ownerPhone: '13900139002',
    deptName: '2号外科诊室',
    doctorName: '王医生 (主任)',
    timeSlot: '09:30~10:00',
    ticketNumber: 'B002',
    status: 'WAITING'
  },
  {
    id: 3,
    appointCode: 'AP20261117003',
    petName: '豆豆',
    species: '犬',
    breed: '柯基犬',
    ownerName: '陈志强',
    ownerPhone: '13700137003',
    deptName: '3号疫苗绝育诊室',
    doctorName: '刘医生 (执业)',
    timeSlot: '10:00~10:30',
    ticketNumber: 'C001',
    status: 'WAITING'
  },
  {
    id: 4,
    appointCode: 'AP20261117004',
    petName: '汤圆',
    species: '猫',
    breed: '布偶猫',
    ownerName: '林美美',
    ownerPhone: '13600136004',
    deptName: '1号内科诊室',
    doctorName: '张医生 (主治)',
    timeSlot: '10:30~11:00',
    ticketNumber: null,
    status: 'BOOKED'
  }
])

const getStatusTagType = (status) => {
  switch (status) {
    case 'BOOKED': return 'info'
    case 'WAITING': return 'primary'
    case 'IN_VISIT': return 'warning'
    case 'UNPAID': return 'danger'
    case 'COMPLETED': return 'success'
    case 'MISSED': return 'danger'
    default: return 'info'
  }
}

const getStatusLabel = (status) => {
  switch (status) {
    case 'BOOKED': return '已预约(待签到)'
    case 'WAITING': return '候诊排队中'
    case 'IN_VISIT': return '接诊进行中'
    case 'UNPAID': return '待门诊缴费'
    case 'COMPLETED': return '诊疗已完成'
    case 'MISSED': return '爽约'
    default: return status
  }
}

const fetchAppointmentList = async () => {
  loadingTable.value = true
  try {
    const res = await listAppointments({
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      status: filterStatus.value === 'ALL' ? undefined : filterStatus.value,
      keyword: searchKeyword.value
    }).catch(() => null)

    if (res && res.records) {
      appointmentList.value = res.records
      pagination.total = res.total || res.records.length
    }
  } finally {
    loadingTable.value = false
  }
}

const showDetailDialog = ref(false)
const selectedAppointment = ref({})

const fetchStats = async () => {
  try {
    const res = await getTodayVisitStats().catch(() => null)
    if (res) {
      stats.waitingCount = res.waitingCount ?? 0
      stats.inVisitCount = res.inVisitCount ?? res.consultingCount ?? 0
      stats.completedCount = res.completedCount ?? res.finishedCount ?? 0
      stats.missedCount = res.missedCount ?? 0
    }
  } catch (e) {}
}

const handleCheckIn = async (row) => {
  try {
    await checkInAppointment(row.id)
    ElMessage.success(`签到成功，已生成叫号票`)
    fetchAppointmentList()
    fetchStats()
  } catch (err) {
    ElMessage.error(err?.message || '签到失败，请确认预约时效')
  }
}

const handleGoConsult = (row) => {
  router.push({ path: '/consultation', query: { visitId: row.id, petName: row.petName } })
}

const showDetail = (row) => {
  selectedAppointment.value = row
  showDetailDialog.value = true
}

onMounted(() => {
  fetchStats()
  fetchAppointmentList()
})
</script>

<style scoped lang="scss">
.welcome-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px 20px;
  margin-bottom: 18px;
  background: linear-gradient(120deg, rgba(255, 255, 255, 0.96) 0%, rgba(234, 247, 244, 0.88) 100%);
  padding: clamp(14px, 1.8vw, 22px) clamp(16px, 2vw, 24px);
  border-radius: var(--mp-radius-card, 14px);
  border: 1px solid rgba(13, 122, 111, 0.14);
  box-shadow: var(--mp-aura-shadow-sm);

  .user-greeting {
    min-width: 0;
    flex: 1 1 260px;

    h2 {
      margin: 0 0 6px 0;
      font-size: clamp(17px, 1.5vw, 21px);
      font-weight: 800;
      color: #0f172a;
      word-break: break-word;
    }
    .greeting-subtitle {
      margin: 0;
      font-size: 13px;
      color: #64748b;
    }
  }

  .quick-nav-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
}

.stats-row {
  margin-bottom: 18px;
  row-gap: 12px;

  .stat-card {
    border-radius: var(--mp-radius-card, 14px);
    border: 1px solid var(--mp-aura-border, rgba(15, 23, 42, 0.08));
    background: var(--mp-aura-surface, #FFFFFF);

    .stat-content {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .stat-text {
        display: flex;
        flex-direction: column;
        min-width: 0;

        .label {
          font-size: 13px;
          color: #64748b;
          margin-bottom: 4px;
        }

        .number {
          font-size: clamp(22px, 2vw, 28px);
          font-weight: 800;
          color: #0f172a;
          line-height: 1.2;
          font-variant-numeric: tabular-nums;
        }
      }

      .stat-icon-wrapper {
        width: 44px;
        height: 44px;
        border-radius: 12px;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 22px;
        flex-shrink: 0;
      }
    }

    .stat-footer {
      font-size: 12px;
      color: #94a3b8;
      display: flex;
      justify-content: space-between;
      gap: 8px;
      border-top: 1px solid #f1f5f9;
      padding-top: 8px;

      .trend-up {
        color: #10b981;
        font-weight: 600;
      }
    }

    &.waiting .stat-icon-wrapper {
      background-color: #eff6ff;
      color: #2563eb;
    }

    &.in-visit .stat-icon-wrapper {
      background-color: #fef3c7;
      color: #d97706;
    }

    &.completed .stat-icon-wrapper {
      background-color: #ecfdf5;
      color: #10b981;
    }

    &.missed .stat-icon-wrapper {
      background-color: #fee2e2;
      color: #ef4444;
    }
  }
}

@media (max-width: 768px) {
  .welcome-bar .quick-nav-actions {
    width: 100%;
    .el-button {
      flex: 1 1 calc(50% - 8px);
      margin-left: 0 !important;
    }
  }
}

.pet-cell {
  display: flex;
  align-items: center;
  gap: 8px;

  .pet-name {
    font-weight: 600;
    color: #1e293b;
  }
}
</style>
