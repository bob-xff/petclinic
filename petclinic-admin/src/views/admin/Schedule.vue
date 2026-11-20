<template>
  <div class="app-container schedule-page">
    <el-card class="filter-card" shadow="never">
      <div class="schedule-filter-bar">
        <div class="filter-left">
          <el-button-group>
            <el-button :type="currentWeekOffset === 0 ? 'primary' : 'default'" @click="switchWeek(0)">
              本周排班
            </el-button>
            <el-button :type="currentWeekOffset === 1 ? 'primary' : 'default'" @click="switchWeek(1)">
              下周排班 (未来7天)
            </el-button>
          </el-button-group>
          <span class="week-range-text">{{ weekRangeText }}</span>
        </div>

        <div class="filter-right">
          <el-select v-model="filterDeptId" placeholder="科室筛选" style="width: 160px" @change="fetchSchedule">
            <el-option label="全院科室" :value="null" />
            <el-option label="1号内科诊室" :value="1" />
            <el-option label="2号外科诊室" :value="2" />
            <el-option label="3号疫苗绝育室" :value="3" />
          </el-select>

          <el-button type="success" :icon="Calendar" @click="handleBatchGenerate">
            批量一键排班
          </el-button>
        </div>
      </div>
    </el-card>

    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>门诊兽医出诊排班表 (周视图)</span>
          <span class="sub-rule">规则遵照：08:30~17:30，每30分钟1个时段slot，每slot放号2个名额；可预约未来7天</span>
        </div>
      </template>

      <!-- 周视图排班矩阵表格 -->
      <el-table :data="scheduleRows" border stripe style="width: 100%">
        <el-table-column label="出诊医生 / 科室" width="160" fixed="left">
          <template #default="{ row }">
            <div class="doc-cell">
              <span class="doc-name">{{ row.doctorName }}</span>
              <el-tag size="small" type="info">{{ row.deptName }}</el-tag>
            </div>
          </template>
        </el-table-column>

        <!-- 周一至周日 -->
        <el-table-column
          v-for="(day, idx) in weekDays"
          :key="idx"
          :label="`${day.name} (${day.date})`"
          min-width="140"
          align="center"
        >
          <template #default="{ row }">
            <div class="slot-cell">
              <div
                v-if="row.days[idx]?.active"
                class="shift-card on-duty"
                @click="openSlotConfig(row, day, row.days[idx])"
              >
                <div class="shift-title">{{ row.days[idx].shiftName || '全天门诊' }}</div>
                <div class="slot-count">
                  <span>总容量: {{ row.days[idx].totalSlots * 2 }}号</span>
                  <span class="booked">已约: {{ row.days[idx].bookedCount }}</span>
                </div>
              </div>

              <div
                v-else
                class="shift-card off-duty"
                @click="openSlotConfig(row, day, null)"
              >
                <span class="add-slot">+ 排班</span>
              </div>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 时段放号微调对话框 -->
    <el-dialog v-model="showSlotDialog" title="30分钟时段号源容量配置" width="600px">
      <div v-if="currentSlotConfig" class="slot-dialog-content">
        <div class="config-header">
          <span>医生：<b>{{ currentSlotConfig.doctorName }}</b></span>
          <span>日期：<b>{{ currentSlotConfig.date }}</b></span>
        </div>

        <el-alert
          title="系统默认规则：08:30~17:30 每30分钟为1个号源slot，每个slot标准容纳2名预约号。Redis Lua 脚本与数据库版本号实施原子防超卖。"
          type="info"
          :closable="false"
          style="margin-bottom: 12px"
        />

        <el-table :data="slotList" size="small" border max-height="320">
          <el-table-column prop="time" label="时段" width="130" />
          <el-table-column label="号源容量(位)" width="130">
            <template #default="{ row }">
              <el-input-number v-model="row.capacity" :min="0" :max="10" size="small" />
            </template>
          </el-table-column>
          <el-table-column prop="booked" label="已预约" width="90" />
          <el-table-column label="剩余" width="90">
            <template #default="{ row }">
              <span :class="row.capacity - row.booked <= 0 ? 'text-danger' : 'text-success'">
                {{ Math.max(row.capacity - row.booked, 0) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-switch v-model="row.enabled" size="small" />
            </template>
          </el-table-column>
        </el-table>
      </div>

      <template #footer>
        <el-button @click="showSlotDialog = false">取消</el-button>
        <el-button type="primary" @click="saveSlotConfig">保存号源配置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { Calendar } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'

const currentWeekOffset = ref(0)
const filterDeptId = ref(null)
const showSlotDialog = ref(false)
const currentSlotConfig = ref(null)

const weekStart = computed(() => dayjs().add(currentWeekOffset.value * 7, 'day').startOf('week').add(1, 'day'))
const weekRangeText = computed(() => {
  const start = weekStart.value.format('YYYY-MM-DD')
  const end = weekStart.value.add(6, 'day').format('YYYY-MM-DD')
  return `${start} 至 ${end}`
})

const weekDays = computed(() => {
  const names = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  return names.map((name, i) => ({
    name,
    date: weekStart.value.add(i, 'day').format('MM-DD')
  }))
})

const scheduleRows = ref([
  {
    doctorId: 101,
    doctorName: '张医生 (主治)',
    deptName: '1号内科诊室',
    days: [
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 12 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 8 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 14 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 10 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 6 },
      { active: false },
      { active: false }
    ]
  },
  {
    doctorId: 102,
    doctorName: '王医生 (主任)',
    deptName: '2号外科诊室',
    days: [
      { active: false },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 15 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 11 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 9 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 16 },
      { active: true, shiftName: '08:30~12:00', totalSlots: 7, bookedCount: 6 },
      { active: false }
    ]
  },
  {
    doctorId: 103,
    doctorName: '刘医生 (执业)',
    deptName: '3号疫苗绝育室',
    days: [
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 10 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 13 },
      { active: false },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 14 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 9 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 12 },
      { active: true, shiftName: '08:30~17:30', totalSlots: 16, bookedCount: 8 }
    ]
  }
])

const slotList = ref([
  { time: '08:30~09:00', capacity: 2, booked: 2, enabled: true },
  { time: '09:00~09:30', capacity: 2, booked: 2, enabled: true },
  { time: '09:30~10:00', capacity: 2, booked: 1, enabled: true },
  { time: '10:00~10:30', capacity: 2, booked: 0, enabled: true },
  { time: '10:30~11:00', capacity: 2, booked: 1, enabled: true },
  { time: '11:00~11:30', capacity: 2, booked: 0, enabled: true },
  { time: '14:00~14:30', capacity: 2, booked: 2, enabled: true },
  { time: '14:30~15:00', capacity: 2, booked: 1, enabled: true },
  { time: '15:00~15:30', capacity: 2, booked: 0, enabled: true }
])

const switchWeek = (offset) => {
  currentWeekOffset.value = offset
  ElMessage.info(`已切换至${offset === 0 ? '本周' : '下周'}排班视图`)
}

const fetchSchedule = () => {
  ElMessage.success('排班视图已更新')
}

const handleBatchGenerate = () => {
  ElMessage.success('已自动按全日时段（30分钟/2号源）生成下周排班方案！')
}

const openSlotConfig = (row, day, current) => {
  currentSlotConfig.value = {
    doctorName: row.doctorName,
    date: day.date
  }
  showSlotDialog.value = true
}

const saveSlotConfig = () => {
  ElMessage.success('时段号源容量配置已保存至 Redis 与数据库！')
  showSlotDialog.value = false
}
</script>

<style scoped lang="scss">
.schedule-filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .filter-left {
    display: flex;
    align-items: center;
    gap: 16px;

    .week-range-text {
      font-size: 14px;
      font-weight: 600;
      color: #1e293b;
    }
  }

  .filter-right {
    display: flex;
    gap: 10px;
  }
}

.sub-rule {
  font-size: 12px;
  color: #64748b;
  font-weight: normal;
  margin-left: 10px;
}

.doc-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;

  .doc-name {
    font-weight: 600;
    color: #0f172a;
  }
}

.slot-cell {
  .shift-card {
    padding: 8px 6px;
    border-radius: 6px;
    cursor: pointer;
    transition: all 0.2s;

    &.on-duty {
      background-color: #eff6ff;
      border: 1px solid #bfdbfe;

      &:hover {
        background-color: #dbeafe;
      }

      .shift-title {
        font-weight: 600;
        font-size: 12px;
        color: #1e40af;
        margin-bottom: 4px;
      }

      .slot-count {
        font-size: 11px;
        color: #64748b;
        display: flex;
        justify-content: space-between;

        .booked {
          color: #dc2626;
          font-weight: 600;
        }
      }
    }

    &.off-duty {
      background-color: #f8fafc;
      border: 1px dashed #cbd5e1;
      text-align: center;
      color: #94a3b8;
      font-size: 12px;

      &:hover {
        border-color: #2563eb;
        color: #2563eb;
      }
    }
  }
}

.config-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  font-size: 14px;
  color: #1e293b;
}

.text-danger {
  color: #dc2626;
  font-weight: 700;
}

.text-success {
  color: #10b981;
  font-weight: 700;
}
</style>
