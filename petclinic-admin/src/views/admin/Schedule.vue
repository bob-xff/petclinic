<template>
  <div class="app-container schedule-page">
    <!-- 顶部操作通栏 -->
    <div class="schedule-top-toolbar">
      <div class="toolbar-left">
        <h2>📅 医生出诊排班管理</h2>
        <div class="week-navigator">
          <el-button size="small" :icon="ArrowLeft" @click="changeWeekOffset(-1)">上一周</el-button>
          <span class="week-label">{{ currentWeekDisplay }}</span>
          <el-button size="small" @click="changeWeekOffset(1)">
            下一周 <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>
      </div>

      <div class="toolbar-right">
        <el-select v-model="filterDeptId" placeholder="全部科室" style="width: 150px">
          <el-option label="全部科室" :value="null" />
          <el-option v-for="dept in deptOptions" :key="dept.id" :label="dept.name" :value="dept.id" />
        </el-select>

        <el-button :loading="savingBatch" @click="handleCopyLastWeek">
          补齐当前周排班
        </el-button>

        <el-button type="primary" :icon="Plus" :loading="savingBatch" @click="handleBatchGenerate">
          + 生成未来7天排班
        </el-button>
      </div>
    </div>

    <!-- 主排班周矩阵表格 -->
    <div class="matrix-card">
      <div class="matrix-header-rule">
        <span class="icon">ℹ️</span>
        <span>排班容量规范：门诊 08:30~17:30，以 30 分钟为切片单元，单时段容量默认为 2 号；支持精确调控。</span>
      </div>

      <el-table :data="filteredScheduleRows" border class="schedule-matrix-table" style="width: 100%">
        <!-- 左侧固定医生信息列 -->
        <el-table-column label="出诊医生" width="180" fixed="left">
          <template #default="{ row }">
            <div class="doc-info-cell">
              <span class="doc-avatar">👨‍⚕️</span>
              <div class="doc-meta">
                <span class="name">{{ row.doctorName }}</span>
                <span class="dept-title">{{ row.title }} · {{ row.deptName }}</span>
              </div>
            </div>
          </template>
        </el-table-column>

        <!-- 7 天列 (周一至周日) -->
        <el-table-column
          v-for="(day, idx) in weekDays"
          :key="idx"
          :label="`${day.dayName} (${day.dateShort})`"
          min-width="150"
          align="center"
        >
          <template #default="{ row }">
            <!-- 已排班状态卡片 -->
            <div
              v-if="row.shifts[idx]"
              class="shift-card"
              :class="row.shifts[idx].type"
              @click="openSlotDialog(row, day, row.shifts[idx])"
            >
              <div class="shift-top">
                <span class="shift-type">{{ row.shifts[idx].shiftLabel }}</span>
                <span class="shift-time">{{ row.shifts[idx].timeText }}</span>
              </div>
              <div class="slot-pill">
                已约 <strong class="tabular-nums">{{ row.shifts[idx].booked }}/{{ row.shifts[idx].capacity }}</strong>
              </div>
            </div>

            <!-- 未排班：悬停虚线添加按钮 -->
            <div v-else class="unscheduled-cell" @click="addShift(row, day)">
              <span class="add-text">+ 添加排班</span>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 30分钟切片时段号源容量微调对话框 -->
    <el-dialog
      v-model="showSlotModal"
      title="时段号源容量微调 (30分钟切片)"
      width="580px"
      destroy-on-close
    >
      <div v-if="activeShiftConfig" class="slot-modal-body">
        <div class="slot-header-info">
          <span>出诊医生：<strong>{{ activeShiftConfig.doctorName }}</strong></span>
          <el-divider direction="vertical" />
          <span>排班日期：<strong>{{ activeShiftConfig.date }} ({{ activeShiftConfig.dayName }})</strong></span>
        </div>

        <div class="slot-grid-table">
          <div class="slot-grid-header">
            <span>分时时段 (30 min)</span>
            <span>当前已约</span>
            <span>号源容量限额</span>
            <span>状态控制</span>
          </div>

          <div
            v-for="(slot, sIdx) in activeShiftConfig.slots"
            :key="sIdx"
            class="slot-grid-row"
          >
            <span class="time-range tabular-nums font-semibold">{{ slot.time }}</span>
            <span class="booked tabular-nums">{{ slot.booked }} 人</span>
            <div class="capacity-stepper">
              <el-input-number
                v-model="slot.capacity"
                :min="slot.booked"
                :max="10"
                size="small"
                controls-position="right"
                style="width: 100px"
              />
            </div>
            <div class="status-switch">
              <el-switch
                v-model="slot.isOpen"
                size="small"
                active-text="开放"
                inactive-text="停诊"
              />
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="showSlotModal = false">取消</el-button>
        <el-button type="primary" @click="saveSlotConfig">保存容量配置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ArrowLeft, ArrowRight, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import { listDepartments, listDoctors } from '@/api/doctor'
import { getWeekSchedule, getScheduleSlots, saveScheduleBatch, updateSchedule } from '@/api/schedule'

const weekOffset = ref(0)
const filterDeptId = ref(null)
const loadingMatrix = ref(false)
const savingBatch = ref(false)
const savingSlots = ref(false)
const showSlotModal = ref(false)
const activeShiftConfig = ref(null)

const deptOptions = ref([])
const doctorList = ref([])
const rawSchedules = ref([])

const dayNames = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

// 以当前周周一为基准，或偏移周数
const weekStart = computed(() => {
  const today = dayjs()
  const mondayOffset = today.day() === 0 ? -6 : 1 - today.day()
  return today.add(mondayOffset, 'day').add(weekOffset.value * 7, 'day')
})

const weekDays = computed(() => {
  return Array.from({ length: 7 }, (_, i) => {
    const d = weekStart.value.add(i, 'day')
    return {
      dayName: dayNames[d.day()],
      dateShort: d.format('MM-DD'),
      fullDate: d.format('YYYY-MM-DD')
    }
  })
})

const currentWeekDisplay = computed(() => {
  const startStr = weekStart.value.format('YYYY-MM-DD')
  const endStr = weekStart.value.add(6, 'day').format('MM-DD')
  const label = weekOffset.value === 0 ? '(本周)' : (weekOffset.value > 0 ? `(+${weekOffset.value}周)` : `(${weekOffset.value}周)`)
  return `${startStr} 至 ${endStr} ${label}`
})

const loadScheduleMatrix = async () => {
  loadingMatrix.value = true
  try {
    const [depts, docsResp, scheds] = await Promise.all([
      listDepartments().catch(() => []),
      listDoctors({ pageNum: 1, pageSize: 50 }),
      getWeekSchedule({ startDate: weekStart.value.format('YYYY-MM-DD') })
    ])
    deptOptions.value = (Array.isArray(depts) ? depts : []).map(d => ({
      id: d.id,
      name: d.deptName || d.name
    }))
    const docRecords = docsResp?.records || (Array.isArray(docsResp) ? docsResp : [])
    doctorList.value = docRecords.map(d => ({
      id: d.id,
      name: d.realName || d.name || `医生#${d.id}`,
      title: d.title || '执业兽医',
      deptId: d.deptId,
      deptName: d.deptName || (deptOptions.value.find(dp => dp.id === d.deptId)?.name || '门诊诊室')
    }))
    rawSchedules.value = Array.isArray(scheds) ? scheds : []
  } catch (e) {
    ElMessage.error(e?.message || '加载排班矩阵失败')
    rawSchedules.value = []
  } finally {
    loadingMatrix.value = false
  }
}

onMounted(() => {
  loadScheduleMatrix()
})

const changeWeekOffset = (delta) => {
  weekOffset.value += delta
  loadScheduleMatrix()
}

const scheduleRows = computed(() => {
  return doctorList.value.map(doc => {
    const shifts = weekDays.value.map(day => {
      const daySlots = rawSchedules.value.filter(s => s.doctorId === doc.id && s.workDate === day.fullDate)
      if (!daySlots.length) return null
      const booked = daySlots.reduce((sum, s) => sum + (s.bookedCount || 0), 0)
      const capacity = daySlots.reduce((sum, s) => sum + (s.totalCapacity || 0), 0)
      const sortedTimes = daySlots.map(s => s.timeSlot).filter(Boolean).sort()
      const firstTime = sortedTimes[0] || '08:30'
      const lastTime = sortedTimes[sortedTimes.length - 1] || '17:30'
      const hasMorning = sortedTimes.some(t => t < '12:30')
      const hasAfternoon = sortedTimes.some(t => t >= '13:00')
      const type = hasMorning && hasAfternoon ? 'full' : (hasMorning ? 'morning' : 'afternoon')
      const shiftLabel = type === 'full' ? '全天班' : (type === 'morning' ? '上午班' : '下午班')
      return {
        type,
        shiftLabel,
        timeText: `${firstTime}~${lastTime}`,
        booked,
        capacity,
        slots: daySlots
      }
    })
    return {
      doctorId: doc.id,
      doctorName: doc.name,
      title: doc.title,
      deptId: doc.deptId,
      deptName: doc.deptName,
      shifts
    }
  })
})

const filteredScheduleRows = computed(() => {
  if (!filterDeptId.value) return scheduleRows.value
  return scheduleRows.value.filter(r => r.deptId === filterDeptId.value)
})

const handleCopyLastWeek = async () => {
  savingBatch.value = true
  try {
    await saveScheduleBatch({
      startDate: weekStart.value.format('YYYY-MM-DD'),
      days: 7
    })
    ElMessage.success('已按全院模板补齐当前周排班号源！')
    await loadScheduleMatrix()
  } catch (e) {
    ElMessage.error(e?.message || '生成当前周排班失败')
  } finally {
    savingBatch.value = false
  }
}

const handleBatchGenerate = async () => {
  savingBatch.value = true
  try {
    await saveScheduleBatch({
      startDate: dayjs().format('YYYY-MM-DD'),
      days: 7
    })
    ElMessage.success('已生成未来7天门诊排班切片号源！')
    await loadScheduleMatrix()
  } catch (e) {
    ElMessage.error(e?.message || '批量生成排班失败')
  } finally {
    savingBatch.value = false
  }
}

const addShift = async (row, day) => {
  try {
    await saveScheduleBatch({
      doctorId: row.doctorId,
      deptId: row.deptId,
      startDate: day.fullDate,
      days: 1
    })
    ElMessage.success(`已为 ${row.doctorName} 在 ${day.fullDate} (${day.dayName}) 初始化当天时段号源`)
    await loadScheduleMatrix()
  } catch (e) {
    ElMessage.error(e?.message || '新增当天排班失败')
  }
}

const openSlotDialog = async (row, day, shift) => {
  try {
    const serverSlots = await getScheduleSlots(row.doctorId, day.fullDate).catch(() => shift.slots || [])
    const list = (Array.isArray(serverSlots) && serverSlots.length ? serverSlots : (shift.slots || [])).map(s => ({
      id: s.id,
      doctorId: s.doctorId,
      workDate: s.workDate || day.fullDate,
      timeSlot: s.timeSlot,
      time: s.timeSlot,
      booked: s.bookedCount || 0,
      capacity: s.totalCapacity || 2,
      isOpen: (s.status ?? 1) === 1,
      version: s.version
    }))
    activeShiftConfig.value = {
      doctorName: row.doctorName,
      date: day.fullDate,
      dayName: day.dayName,
      slots: list
    }
    showSlotModal.value = true
  } catch (e) {
    ElMessage.error(e?.message || '读取当天号源切片失败')
  }
}

const saveSlotConfig = async () => {
  if (!activeShiftConfig.value?.slots?.length) {
    showSlotModal.value = false
    return
  }
  savingSlots.value = true
  try {
    await Promise.all(
      activeShiftConfig.value.slots.map(slot =>
        updateSchedule(slot.id, {
          doctorId: slot.doctorId,
          workDate: slot.workDate,
          timeSlot: slot.timeSlot,
          totalCapacity: slot.capacity,
          bookedCount: slot.booked,
          status: slot.isOpen ? 1 : 0,
          version: slot.version
        })
      )
    )
    ElMessage.success('号源容量与开停诊配置已保存至数据库！')
    showSlotModal.value = false
    await loadScheduleMatrix()
  } catch (e) {
    ElMessage.error(e?.message || '保存号源容量配置失败')
  } finally {
    savingSlots.value = false
  }
}
</script>

<style scoped lang="scss">
.schedule-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.schedule-top-toolbar {
  background: var(--mp-aura-surface, #ffffff);
  padding: 14px 20px;
  border-radius: var(--mp-radius-card, 14px);
  border: 1px solid var(--mp-aura-border, #e2e8f0);
  box-shadow: var(--mp-aura-shadow-sm);
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px 16px;

  .toolbar-left {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px 18px;

    h2 {
      margin: 0;
      font-size: 18px;
      color: #0f172a;
    }

    .week-navigator {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px;

      .week-label {
        font-weight: 700;
        color: #0d9488;
        font-size: 14px;
        font-variant-numeric: tabular-nums;
      }
    }
  }

  .toolbar-right {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    align-items: center;
  }
}

.matrix-card {
  background: var(--mp-aura-surface, #ffffff);
  border-radius: var(--mp-radius-card, 14px);
  border: 1px solid var(--mp-aura-border, #e2e8f0);
  box-shadow: var(--mp-aura-shadow-sm);
  padding: 16px;
  overflow-x: auto;

  .matrix-header-rule {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: #64748b;
    margin-bottom: 12px;
  }

  .doc-info-cell {
    display: flex;
    align-items: center;
    gap: 8px;

    .doc-avatar {
      font-size: 20px;
    }

    .doc-meta {
      display: flex;
      flex-direction: column;

      .name {
        font-weight: 700;
        color: #0f172a;
      }
      .dept-title {
        font-size: 11px;
        color: #64748b;
      }
    }
  }

  .shift-card {
    padding: 8px 10px;
    border-radius: 6px;
    cursor: pointer;
    transition: all 0.2s;
    text-align: left;

    &.full {
      background: #f0fdfa;
      border: 1px solid #99f6e4;
      border-left: 3px solid #0d9488;
    }
    &.morning {
      background: #eff6ff;
      border: 1px solid #bfdbfe;
      border-left: 3px solid #2563eb;
    }
    &.afternoon {
      background: #fffbeb;
      border: 1px solid #fde68a;
      border-left: 3px solid #f59e0b;
    }

    &:hover {
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      transform: translateY(-1px);
    }

    .shift-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 4px;

      .shift-type {
        font-weight: 700;
        font-size: 12px;
        color: #0f172a;
      }
      .shift-time {
        font-size: 10px;
        color: #64748b;
      }
    }

    .slot-pill {
      font-size: 11px;
      color: #0d9488;
      font-variant-numeric: tabular-nums;
    }
  }

  .unscheduled-cell {
    height: 52px;
    border: 1px dashed #cbd5e1;
    border-radius: 6px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    color: #94a3b8;
    font-size: 12px;
    transition: all 0.2s;

    &:hover {
      border-color: #0d9488;
      color: #0d9488;
      background: #f0fdfa;
    }
  }
}

.slot-modal-body {
  .slot-header-info {
    background: #f8fafc;
    padding: 8px 12px;
    border-radius: 6px;
    border: 1px solid #e2e8f0;
    margin-bottom: 14px;
    font-size: 13px;
  }

  .slot-grid-table {
    display: flex;
    flex-direction: column;
    border: 1px solid #e2e8f0;
    border-radius: 6px;

    .slot-grid-header {
      display: grid;
      grid-template-columns: 2fr 1fr 2fr 1.5fr;
      padding: 8px 12px;
      background: #f8fafc;
      font-weight: 600;
      font-size: 12px;
      color: #64748b;
      border-bottom: 1px solid #e2e8f0;
    }

    .slot-grid-row {
      display: grid;
      grid-template-columns: 2fr 1fr 2fr 1.5fr;
      align-items: center;
      padding: 8px 12px;
      border-bottom: 1px solid #f1f5f9;
      font-size: 12px;

      &:last-child {
        border-bottom: none;
      }

      .time-range {
        color: #0f172a;
      }
      .booked {
        color: #0d9488;
        font-weight: 600;
      }
    }
  }
}
</style>
