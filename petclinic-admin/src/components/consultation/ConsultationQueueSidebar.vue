<template>
  <aside class="left-queue-sidebar" :class="{ collapsed }">
    <div
      class="sidebar-toggle-btn"
      :title="collapsed ? '展开侧栏' : '收起侧栏'"
      @click="$emit('update:collapsed', !collapsed)"
    >
      <span>{{ collapsed ? '▶' : '◀' }}</span>
    </div>

    <div v-show="!collapsed" class="sidebar-content-wrapper">
      <div class="sidebar-segmented-tabs">
        <button
          class="seg-tab"
          :class="{ active: leftTab === 'queue' }"
          @click="$emit('update:leftTab', 'queue')"
        >
          本诊室队列 ({{ patientList.length }})
        </button>
        <button
          class="seg-tab"
          :class="{ active: leftTab === 'history' }"
          @click="$emit('update:leftTab', 'history')"
        >
          历史病史 ({{ historyRecords.length }})
        </button>
      </div>

      <div v-if="leftTab === 'queue'" class="queue-tab-panel">
        <div class="queue-list-scroll">
          <div
            v-for="p in patientList"
            :key="p.visitId || p.id"
            class="patient-queue-card"
            :class="{
              'is-active': currentPatient?.id === p.id,
              'is-calling': p.status === 'IN_VISIT' || p.status === 'consulting'
            }"
            @click="$emit('select-patient', p)"
          >
            <div class="card-head">
              <span class="ticket-badge num-tabular">{{ p.ticketNumber }}</span>
              <span class="pet-name">{{ p.petName }}</span>
              <VisitStatusPill :status="mapVisitPillStatus(p.status)" />
            </div>
            <div class="card-meta">
              <span class="breed">{{ p.species }} · {{ p.breed || '常规门诊' }}</span>
              <span class="weight num-tabular" v-if="p.weight">{{ p.weight }}kg</span>
            </div>
            <div class="card-complaint text-ellipsis">
              主诉: {{ p.chiefComplaint || '常规门诊初诊' }}
            </div>
          </div>

          <el-empty v-if="patientList.length === 0" description="当前队列暂无候诊宠物" :image-size="60" />
        </div>
      </div>

      <div v-else class="history-tab-panel">
        <div class="mini-weight-chart-box" v-if="weightPoints.length > 0">
          <div class="chart-title">
            <span>📈 历史体重轨迹 (kg)</span>
            <span class="badge-mild">{{ weightPoints.length }} 次记录</span>
          </div>
          <div ref="weightChartRef" class="mini-echarts-container"></div>
        </div>

        <div class="history-timeline-scroll">
          <div
            v-for="rec in historyRecords"
            :key="rec.id"
            class="history-timeline-card"
          >
            <div class="rec-date-row">
              <span class="timeline-dot" :class="rec.type"></span>
              <span class="date-text">{{ rec.visitDate }}</span>
              <span class="doc-text">{{ rec.doctorName }}</span>
            </div>
            <div class="rec-diag-row">
              <strong>{{ rec.diagnosis }}</strong>
              <span class="weight-tag num-tabular" v-if="rec.weight">{{ rec.weight }}kg</span>
            </div>
            <div class="rec-complaint-text">
              主诉：{{ rec.chiefComplaint }}
            </div>
            <div class="rec-actions">
              <el-button
                type="primary"
                link
                size="small"
                @click="$emit('copy-complaint', rec.chiefComplaint)"
              >
                引用历史主诉
              </el-button>
            </div>
          </div>
          <el-empty v-if="historyRecords.length === 0" description="该宠物暂无历史就诊记录" :image-size="56" />
        </div>
      </div>
    </div>
  </aside>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import echarts from '@/utils/echarts'
import VisitStatusPill from '@/components/medipaw/VisitStatusPill.vue'

const props = defineProps({
  collapsed: { type: Boolean, default: false },
  leftTab: { type: String, default: 'queue' },
  patientList: { type: Array, default: () => [] },
  currentPatient: { type: Object, default: null },
  historyRecords: { type: Array, default: () => [] }
})

defineEmits(['update:collapsed', 'update:leftTab', 'select-patient', 'copy-complaint'])

const weightChartRef = ref(null)
let weightChartInstance = null

const weightPoints = computed(() =>
  props.historyRecords
    .filter(r => r.weight && !isNaN(Number(r.weight)))
    .map(r => ({
      date: String(r.visitDate || '').slice(0, 10),
      weight: Number(r.weight)
    }))
    .reverse()
)

const mapVisitPillStatus = (status) => {
  const s = String(status || '').toUpperCase()
  if (s === 'IN_VISIT' || s === 'CONSULTING') return 'IN_CONSULTATION'
  if (s === 'PASSED') return 'PASSED'
  if (s === 'TO_PAY' || s === 'UNPAID') return 'PENDING_PAY'
  if (s === 'FINISHED' || s === 'COMPLETED') return 'COMPLETED'
  return 'WAITING'
}

const renderWeightChart = () => {
  if (!weightChartRef.value || weightPoints.value.length === 0) return
  if (weightChartInstance) weightChartInstance.dispose()
  weightChartInstance = echarts.init(weightChartRef.value)
  weightChartInstance.setOption({
    grid: { left: 26, right: 10, top: 14, bottom: 20 },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: weightPoints.value.map(p => p.date.slice(5)),
      axisLabel: { fontSize: 10, color: '#64748B' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#F1F5F9' } },
      axisLabel: { fontSize: 10, color: '#64748B' }
    },
    series: [{
      type: 'line',
      smooth: true,
      data: weightPoints.value.map(p => p.weight),
      itemStyle: { color: '#0D7A6F' },
      lineStyle: { width: 2, color: '#0D7A6F' },
      areaStyle: { color: 'rgba(13, 122, 111, 0.12)' }
    }]
  })
}

const handleResize = () => weightChartInstance?.resize()

watch([() => props.leftTab, () => props.historyRecords], () => {
  if (props.leftTab === 'history') {
    nextTick(renderWeightChart)
  }
})

onMounted(() => {
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  weightChartInstance?.dispose()
})
</script>

<style scoped lang="scss">
.left-queue-sidebar {
  width: 260px;
  background: #ffffff;
  border-right: 1px solid var(--el-border-color);
  position: relative;
  transition: width 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;

  &.collapsed {
    width: 36px;
    .sidebar-content-wrapper { display: none; }
  }

  .sidebar-toggle-btn {
    position: absolute;
    right: -12px;
    top: 14px;
    width: 24px;
    height: 24px;
    background: #ffffff;
    border: 1px solid var(--el-border-color);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 11px;
    color: #64748B;
    cursor: pointer;
    z-index: 5;
    box-shadow: 0 1px 2px rgba(0, 0, 0, 0.06);
    &:hover {
      color: #0D7A6F;
      border-color: #0D7A6F;
    }
  }

  .sidebar-content-wrapper {
    display: flex;
    flex-direction: column;
    height: 100%;
    overflow: hidden;
  }

  .sidebar-segmented-tabs {
    display: flex;
    background: #F1F5F9;
    padding: 3px;
    margin: 8px;
    border-radius: 8px;

    .seg-tab {
      flex: 1;
      padding: 6px 0;
      font-size: 12px;
      font-weight: 500;
      border: none;
      background: transparent;
      color: #64748B;
      cursor: pointer;
      border-radius: 6px;
      transition: all 0.15s ease;

      &.active {
        background: #ffffff;
        color: #0D7A6F;
        font-weight: 600;
        box-shadow: 0 1px 2px rgba(0, 0, 0, 0.06);
      }
    }
  }

  .queue-tab-panel, .history-tab-panel {
    flex: 1;
    overflow-y: auto;
    padding: 0 8px 12px 8px;
  }

  .patient-queue-card {
    padding: 10px;
    border-radius: 8px;
    background: #FAFAFA;
    border: 1px solid #F1F5F9;
    margin-bottom: 8px;
    cursor: pointer;
    transition: all 0.15s ease;

    &:hover { border-color: #CBD5E1; background: #F8FAFC; }
    &.is-active {
      border-color: #0D7A6F;
      background: #F0FDF9;
      box-shadow: 0 1px 3px rgba(13, 122, 111, 0.1);
    }

    .card-head {
      display: flex;
      align-items: center;
      gap: 6px;
      margin-bottom: 4px;

      .ticket-badge {
        font-size: 11px;
        font-weight: 700;
        padding: 1px 5px;
        background: #E2E8F0;
        border-radius: 4px;
        color: #1E293B;
      }
      .pet-name {
        font-size: 13px;
        font-weight: 600;
        color: #0F172A;
        flex: 1;
      }
    }

    .card-meta {
      display: flex;
      justify-content: space-between;
      font-size: 11px;
      color: #64748B;
      margin-bottom: 3px;
    }

    .card-complaint {
      font-size: 11px;
      color: #94A3B8;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }

  .mini-weight-chart-box {
    background: #F8FAFC;
    border: 1px solid #E2E8F0;
    border-radius: 8px;
    padding: 8px;
    margin-bottom: 10px;

    .chart-title {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 11px;
      font-weight: 600;
      color: #475569;
      margin-bottom: 4px;

      .badge-mild {
        font-size: 10px;
        color: #059669;
        background: #ECFDF5;
        padding: 1px 5px;
        border-radius: 4px;
      }
    }

    .mini-echarts-container {
      width: 100%;
      height: 100px;
    }
  }

  .history-timeline-card {
    border-left: 2px solid #0D7A6F;
    background: #F8FAFC;
    padding: 8px 10px;
    border-radius: 0 6px 6px 0;
    margin-bottom: 10px;
    font-size: 12px;

    .rec-date-row {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 11px;
      color: #64748B;
      margin-bottom: 4px;

      .timeline-dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: #0D7A6F;
      }
    }

    .rec-diag-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 4px;
      color: #0F172A;
      font-size: 12px;

      .weight-tag {
        font-size: 11px;
        color: #0D7A6F;
        background: #E6F4F1;
        padding: 1px 5px;
        border-radius: 4px;
      }
    }

    .rec-complaint-text {
      color: #64748B;
      font-size: 11px;
      margin-bottom: 6px;
    }

    .rec-actions { text-align: right; }
  }
}

@media (max-width: 1340px) {
  .left-queue-sidebar { width: 230px; }
}

@media (max-width: 860px) {
  .left-queue-sidebar {
    width: 100% !important;
    border-right: none;
    border-bottom: 1px solid var(--el-border-color);
    max-height: 280px;
    .sidebar-toggle-btn { display: none; }
  }
}
</style>
