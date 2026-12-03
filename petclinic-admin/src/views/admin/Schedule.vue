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
          <el-option label="101 小动物内科" :value="1" />
          <el-option label="102 软组织外科" :value="2" />
          <el-option label="103 免疫保健科" :value="3" />
        </el-select>

        <el-button @click="handleCopyLastWeek">
          一键复制上周排班
        </el-button>

        <el-button type="primary" :icon="Plus" @click="handleBatchGenerate">
          + 批量新增排班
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
import { ref, computed } from 'vue'
import { ArrowLeft, ArrowRight, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const weekOffset = ref(0)
const filterDeptId = ref(null)
const showSlotModal = ref(false)
const activeShiftConfig = ref(null)

const changeWeekOffset = (delta) => {
  weekOffset.value += delta
  ElMessage.info(`已切换至${weekOffset.value === 0 ? '本周' : (weekOffset.value > 0 ? `未来第 ${weekOffset.value} 周` : `前 ${-weekOffset.value} 周`)}排班`)
}

const currentWeekDisplay = computed(() => {
  if (weekOffset.value === 0) return '2026-11-16 至 11-22 (本周)'
  if (weekOffset.value === 1) return '2026-11-23 至 11-29 (下周)'
  return '2026-11-30 至 12-06'
})

const weekDays = [
  { dayName: '周一', dateShort: '11-16' },
  { dayName: '周二', dateShort: '11-17' },
  { dayName: '周三', dateShort: '11-18' },
  { dayName: '周四', dateShort: '11-19' },
  { dayName: '周五', dateShort: '11-20' },
  { dayName: '周六', dateShort: '11-21' },
  { dayName: '周日', dateShort: '11-22' }
]

const scheduleRows = ref([
  {
    doctorId: 1,
    doctorName: '赵建华',
    title: '主治医师',
    deptId: 1,
    deptName: '101 内科',
    shifts: [
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 24, capacity: 36 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 28, capacity: 36 },
      { type: 'morning', shiftLabel: '上午班', timeText: '08:30-12:00', booked: 14, capacity: 18 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 31, capacity: 36 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 35, capacity: 36 },
      { type: 'afternoon', shiftLabel: '下午班', timeText: '13:30-17:30', booked: 16, capacity: 18 },
      null
    ]
  },
  {
    doctorId: 2,
    doctorName: '王医生',
    title: '主任医师',
    deptId: 2,
    deptName: '102 外科',
    shifts: [
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 18, capacity: 36 },
      null,
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 22, capacity: 36 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 20, capacity: 36 },
      { type: 'morning', shiftLabel: '上午班', timeText: '08:30-12:00', booked: 12, capacity: 18 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 30, capacity: 36 },
      { type: 'afternoon', shiftLabel: '下午班', timeText: '13:30-17:30', booked: 15, capacity: 18 }
    ]
  },
  {
    doctorId: 3,
    doctorName: '刘医生',
    title: '执业兽医',
    deptId: 3,
    deptName: '103 保健科',
    shifts: [
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 12, capacity: 36 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 15, capacity: 36 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 18, capacity: 36 },
      { type: 'morning', shiftLabel: '上午班', timeText: '08:30-12:00', booked: 10, capacity: 18 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 22, capacity: 36 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 32, capacity: 36 },
      { type: 'full', shiftLabel: '全天班', timeText: '08:30-17:30', booked: 28, capacity: 36 }
    ]
  }
])

const filteredScheduleRows = computed(() => {
  if (!filterDeptId.value) return scheduleRows.value
  return scheduleRows.value.filter(r => r.deptId === filterDeptId.value)
})

const handleCopyLastWeek = () => {
  ElMessage.success('已成功复制上周排班方案至当前周，所有时段号源已初始化！')
}

const handleBatchGenerate = () => {
  ElMessage.success('批量排班任务已完成，未来7天共生成 378 个预约切片号源！')
}

const addShift = (row, day) => {
  ElMessage.success(`已为 ${row.doctorName} 在 ${day.dayName} 安排全天门诊班`)
}

const openSlotDialog = (row, day, shift) => {
  activeShiftConfig.value = {
    doctorName: row.doctorName,
    date: '2026-' + day.dateShort,
    dayName: day.dayName,
    slots: [
      { time: '08:30-09:00', booked: 2, capacity: 2, isOpen: true },
      { time: '09:00-09:30', booked: 2, capacity: 2, isOpen: true },
      { time: '09:30-10:00', booked: 1, capacity: 2, isOpen: true },
      { time: '10:00-10:30', booked: 2, capacity: 2, isOpen: true },
      { time: '10:30-11:00', booked: 0, capacity: 2, isOpen: true },
      { time: '11:00-11:30', booked: 1, capacity: 2, isOpen: true }
    ]
  }
  showSlotModal.value = true
}

const saveSlotConfig = () => {
  ElMessage.success('号源容量配置已保存，实时更新至线上宠主预约矩阵！')
  showSlotModal.value = false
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
