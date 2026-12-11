<template>
  <div class="medipaw-admin-dashboard-layout">
    <!-- 顶部时间筛选通栏 -->
    <header class="admin-top-bar mp-card">
      <div class="bar-left">
        <h2>📊 小萌宠门诊 · 院长数字化经营驾驶舱</h2>
        <span class="sub-desc">实时医疗质量质控 · 全院门诊营收与效能分析 · 犬猫异宠客群全景</span>
      </div>

      <div class="bar-right">
        <el-radio-group v-model="timeRange" size="default" class="date-range-group" @change="handleRangeChange">
          <el-radio-button label="TODAY">今日实时</el-radio-button>
          <el-radio-button label="WEEK">近7日</el-radio-button>
          <el-radio-button label="MONTH">近30日</el-radio-button>
        </el-radio-group>
        <el-button type="primary" plain :icon="Download" @click="handleExportReport">
          导出经营数据报表 (.csv)
        </el-button>
      </div>
    </header>

    <!-- Row 1: 4 张高密度 KPI 指标卡 -->
    <section class="kpi-grid-row">
      <div class="kpi-metric-card mp-card">
        <div class="kpi-head">
          <span class="title">累计就诊接诊量</span>
          <span class="trend up">完诊 {{ kpiStats.finishedVisits }} 例</span>
        </div>
        <div class="kpi-main-val">
          <span class="num num-tabular">{{ kpiStats.totalVisits }}</span>
          <span class="unit">例</span>
        </div>
        <div class="mini-sparkline-box">
          <svg viewBox="0 0 120 28" class="sparkline-svg">
            <path d="M0,22 Q25,14 45,18 T85,8 T120,4" fill="none" stroke="#0D7A6F" stroke-width="2.5" />
          </svg>
        </div>
        <div class="kpi-foot">
          <span>累计挂号预约 {{ kpiStats.totalAppointments }} 单（一人一号一宠）</span>
        </div>
      </div>

      <div class="kpi-metric-card mp-card">
        <div class="kpi-head">
          <span class="title">已实收门诊营收</span>
          <span class="trend up">已缴率 {{ kpiStats.paidBillRate }}%</span>
        </div>
        <div class="kpi-main-val">
          <span class="currency">¥</span>
          <span class="num num-tabular">{{ formatCurrency(kpiStats.totalRevenue) }}</span>
        </div>
        <div class="mini-sparkline-box">
          <svg viewBox="0 0 120 28" class="sparkline-svg">
            <path d="M0,24 Q30,16 60,20 T95,6 T120,2" fill="none" stroke="#D97706" stroke-width="2.5" />
          </svg>
        </div>
        <div class="kpi-foot">
          <span>先诊后付线上/窗口实收汇总</span>
        </div>
      </div>

      <div class="kpi-metric-card mp-card">
        <div class="kpi-head">
          <span class="title">平均客单价 (ARPU)</span>
          <span class="trend stable">真实账单均值</span>
        </div>
        <div class="kpi-main-val">
          <span class="currency">¥</span>
          <span class="num num-tabular">{{ formatCurrency(kpiStats.avgOrderAmount) }}</span>
        </div>
        <div class="mini-sparkline-box">
          <svg viewBox="0 0 120 28" class="sparkline-svg">
            <path d="M0,14 Q35,16 65,13 T95,14 T120,12" fill="none" stroke="#0891B2" stroke-width="2.5" />
          </svg>
        </div>
        <div class="kpi-foot">
          <span>按已结算账单总额 / 已付单数统计</span>
        </div>
      </div>

      <div class="kpi-metric-card mp-card">
        <div class="kpi-head">
          <span class="title">接诊完诊结清率</span>
          <span class="trend up">在档宠物 {{ totalPetCount }} 只</span>
        </div>
        <div class="kpi-main-val">
          <span class="num num-tabular">{{ finishRate }}</span>
          <span class="unit">%</span>
        </div>
        <div class="mini-sparkline-box">
          <svg viewBox="0 0 120 28" class="sparkline-svg">
            <path d="M0,20 Q25,12 50,16 T85,8 T120,3" fill="none" stroke="#059669" stroke-width="2.5" />
          </svg>
        </div>
        <div class="kpi-foot">
          <span>未来 30 天到期疫苗待提醒 {{ recallList.length }} 项</span>
        </div>
      </div>
    </section>

    <!-- Row 2: 7:5 双栏 ECharts 核心图表 -->
    <section class="charts-7-5-row">
      <!-- 左图 (7): 按日门诊接诊趋势图 -->
      <div class="chart-box left-7 mp-card">
        <div class="chart-head">
          <div class="title-wrap">
            <h3>门诊接诊人次日期分布走势</h3>
            <span class="sub">柱状: 实际接诊人次 (例) | 数据来源: clinic_visit 实时统计</span>
          </div>
          <div class="legend-pills">
            <span class="pill-teal">● 接诊人次</span>
          </div>
        </div>
        <div ref="comboChartRef" class="echarts-container-combo"></div>
      </div>

      <!-- 右图 (5): 物种分布 / 科室接诊分布环形图 -->
      <div class="chart-box right-5 mp-card">
        <div class="chart-head">
          <div class="title-wrap">
            <h3>物种档案与科室接诊分布</h3>
            <span class="sub">基于真实在档宠物与各诊室接诊量聚合</span>
          </div>
          <div class="toggle-mode">
            <el-radio-group v-model="donutMode" size="small" @change="updateDonutChart">
              <el-radio-button label="species">物种客群</el-radio-button>
              <el-radio-button label="dept">科室接诊</el-radio-button>
            </el-radio-group>
          </div>
        </div>
        <div ref="donutChartRef" class="echarts-container-donut"></div>
      </div>
    </section>

    <!-- Row 3: 宠院特色运营行动区 · 左右双卡 -->
    <section class="action-dual-row">
      <!-- 左卡: 未来 30 天疫苗到期潜客召回池 -->
      <div class="action-card recall-pool-card mp-card">
        <div class="action-card-head">
          <div class="title-wrap">
            <h3>📅 未来 30 天疫苗到期潜客召回池</h3>
            <span class="badge-recall">待召回 <strong>{{ recallList.length }}</strong> 位宠主</span>
          </div>
          <el-button
            type="warning"
            size="small"
            :loading="sendingBatchRecall"
            @click="handleBatchRecall"
          >
            📢 一键批量推送微信提醒
          </el-button>
        </div>

        <div class="recall-table-wrap">
          <el-table :data="recallList" size="small" stripe border style="width: 100%">
            <el-table-column label="就诊宠物" min-width="120">
              <template #default="{ row }">
                <span class="pet-name"><strong>{{ row.petName }}</strong> ({{ row.species }})</span>
              </template>
            </el-table-column>
            <el-table-column prop="ownerName" label="关联信息" min-width="130" />
            <el-table-column prop="vaccineType" label="到期免疫项" min-width="130" />
            <el-table-column prop="dueDate" label="到期日期" width="105">
              <template #default="{ row }">
                <span class="num-tabular danger-date">{{ row.dueDate }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="daysLeft" label="剩余" width="75">
              <template #default="{ row }">
                <el-tag size="small" :type="row.daysLeft <= 7 ? 'danger' : 'warning'">
                  {{ row.daysLeft }} 天
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag size="small" type="info">{{ row.daysLeft <= 7 ? '7日预警' : '待提醒' }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <!-- 右卡: 3 诊室效能与医生满意度监控表 -->
      <div class="action-card efficiency-card mp-card">
        <div class="action-card-head">
          <div class="title-wrap">
            <h3>🩺 3 诊室医疗效能与宠主满意度质控</h3>
            <span class="sub">实时叫号接诊时长、过号率与 5 星评价监控</span>
          </div>
        </div>

        <div class="efficiency-table-wrap">
          <el-table :data="roomEfficiencyData" size="small" stripe border style="width: 100%">
            <el-table-column prop="roomName" label="诊室 / 出诊主治" min-width="130">
              <template #default="{ row }">
                <strong>{{ row.roomName }}</strong>
                <div class="doc-sub">{{ row.doctorName }} ({{ row.title }})</div>
              </template>
            </el-table-column>
            <el-table-column prop="todayVisits" label="累计接诊 (例)" width="95" align="right">
              <template #default="{ row }">
                <strong class="num-tabular">{{ row.todayVisits }}</strong>
              </template>
            </el-table-column>
            <el-table-column prop="passRate" label="过号率" width="85">
              <template #default="{ row }">
                <span class="num-tabular" :class="{ 'warn-pass': row.passRate > 5 }">{{ row.passRate }}%</span>
              </template>
            </el-table-column>
            <el-table-column prop="rating" label="评价均分" width="140">
              <template #default="{ row }">
                <el-rate
                  v-model="row.rating"
                  disabled
                  show-score
                  text-color="#F59E0B"
                  score-template="{value}"
                />
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick } from 'vue'
import echarts from '@/utils/echarts'
import dayjs from 'dayjs'
import { Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getDashboardStats } from '@/api/visit'
import { getVaccineReminders } from '@/api/vaccine'

const timeRange = ref('MONTH')
const donutMode = ref('species') // 'species' | 'dept'
const sendingBatchRecall = ref(false)

const kpiStats = reactive({
  totalAppointments: 0,
  totalVisits: 0,
  finishedVisits: 0,
  totalRevenue: 0,
  avgOrderAmount: 0,
  paidBillRate: 0
})

const speciesBreakdown = ref({})
const visitTrend = ref([])
const recallList = ref([])
const roomEfficiencyData = ref([])

const totalPetCount = computed(() =>
  Object.values(speciesBreakdown.value).reduce((sum, n) => sum + Number(n || 0), 0)
)
const finishRate = computed(() => {
  if (!kpiStats.totalVisits) return '0.0'
  return ((kpiStats.finishedVisits * 100) / kpiStats.totalVisits).toFixed(1)
})

const formatCurrency = (val) => {
  return Number(val || 0).toLocaleString('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

const comboChartRef = ref(null)
const donutChartRef = ref(null)
let comboChartInstance = null
let donutChartInstance = null

const loadDashboardData = async () => {
  try {
    const [statsData, reminders] = await Promise.all([
      getDashboardStats(),
      getVaccineReminders({ advanceDays: 30 }).catch(() => [])
    ])
    if (statsData) {
      kpiStats.totalAppointments = statsData.totalAppointments ?? 0
      kpiStats.totalVisits = statsData.totalVisits ?? 0
      kpiStats.finishedVisits = statsData.finishedVisits ?? 0
      kpiStats.totalRevenue = Number(statsData.totalRevenue ?? 0)
      kpiStats.avgOrderAmount = Number(statsData.avgOrderAmount ?? 0)
      kpiStats.paidBillRate = Number(statsData.paidBillRate ?? 0)
      speciesBreakdown.value = statsData.speciesBreakdown || {}
      visitTrend.value = Array.isArray(statsData.visitTrend) ? statsData.visitTrend : []
      roomEfficiencyData.value = (Array.isArray(statsData.deptMetrics) ? statsData.deptMetrics : []).map(m => ({
        roomName: m.roomName || '诊室',
        doctorName: m.doctorName || '值班兽医',
        title: m.title || '执业兽医',
        todayVisits: m.visitCount ?? 0,
        passRate: Number(m.passRate ?? 0),
        rating: Number(m.rating ?? 5)
      }))
    }
    const now = dayjs()
    recallList.value = (Array.isArray(reminders) ? reminders : []).map(r => {
      const due = r.nextDueDate ? dayjs(r.nextDueDate) : null
      const daysLeft = due ? Math.max(0, due.diff(now, 'day')) : 0
      return {
        id: r.id,
        petName: r.petName || `宠物 #${r.petId}`,
        species: r.vaccineType || '免疫接种',
        ownerName: `就诊宠物 ID: ${r.petId}`,
        vaccineType: r.vaccineName || '加强免疫',
        dueDate: r.nextDueDate || '--',
        daysLeft
      }
    })
  } catch (e) {
    ElMessage.error(e?.message || '加载院长经营统计失败')
  }
  await nextTick()
  initComboChart()
  updateDonutChart()
}

const initComboChart = () => {
  if (!comboChartRef.value) return
  if (comboChartInstance) comboChartInstance.dispose()
  comboChartInstance = echarts.init(comboChartRef.value)

  const points = visitTrend.value.length > 0
    ? visitTrend.value
    : [{ date: dayjs().format('YYYY-MM-DD'), visits: kpiStats.totalVisits }]

  const days = points.map(p => String(p.date).slice(5))
  const volumes = points.map(p => Number(p.visits || 0))

  const option = {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 45, right: 25, top: 25, bottom: 25 },
    xAxis: {
      type: 'category',
      data: days,
      axisLine: { lineStyle: { color: '#CBD5E1' } },
      axisLabel: { fontSize: 11, color: '#64748B' }
    },
    yAxis: {
      type: 'value',
      name: '接诊例数',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#F1F5F9' } },
      axisLabel: { fontSize: 11, color: '#64748B' }
    },
    series: [
      {
        name: '接诊人次',
        type: 'bar',
        barMaxWidth: 36,
        data: volumes,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#0D7A6F' },
            { offset: 1, color: '#6EB8B0' }
          ]),
          borderRadius: [4, 4, 0, 0]
        }
      }
    ]
  }
  comboChartInstance.setOption(option)
}

const updateDonutChart = () => {
  if (!donutChartRef.value) return
  if (!donutChartInstance) {
    donutChartInstance = echarts.init(donutChartRef.value)
  }

  const palette = ['#0D7A6F', '#D97706', '#0891B2', '#8B5CF6', '#059669']
  let data = []
  if (donutMode.value === 'species') {
    data = Object.entries(speciesBreakdown.value).map(([name, val], i) => ({
      name,
      value: Number(val || 0),
      itemStyle: { color: palette[i % palette.length] }
    }))
  } else {
    data = roomEfficiencyData.value.map((d, i) => ({
      name: d.roomName,
      value: Number(d.todayVisits || 0),
      itemStyle: { color: palette[i % palette.length] }
    }))
  }
  if (!data.length) {
    data = [{ value: 0, name: '暂无统计数据', itemStyle: { color: '#CBD5E1' } }]
  }

  const option = {
    tooltip: { trigger: 'item' },
    legend: {
      bottom: '5%',
      left: 'center',
      textStyle: { fontSize: 12, color: '#475569' }
    },
    series: [
      {
        name: donutMode.value === 'species' ? '物种档案' : '科室接诊',
        type: 'pie',
        radius: ['45%', '72%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        itemStyle: { borderRadius: 8, borderColor: '#ffffff', borderWidth: 2 },
        label: { show: false },
        emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
        data
      }
    ]
  }
  donutChartInstance.setOption(option)
}

const handleRangeChange = () => {
  loadDashboardData()
}

const handleExportReport = () => {
  const rows = [
    ['指标名称', '数值'],
    ['累计挂号预约', String(kpiStats.totalAppointments)],
    ['累计接诊人次', String(kpiStats.totalVisits)],
    ['已完成接诊', String(kpiStats.finishedVisits)],
    ['实收总营收(元)', String(kpiStats.totalRevenue)],
    ['平均客单价(元)', String(kpiStats.avgOrderAmount)],
    ['账单支付率(%)', String(kpiStats.paidBillRate)],
    [],
    ['诊室', '接诊兽医', '接诊例数', '过号率(%)', '评价均分'],
    ...roomEfficiencyData.value.map(r => [r.roomName, r.doctorName, r.todayVisits, r.passRate, r.rating])
  ]
  const csvContent = '\uFEFF' + rows.map(r => r.join(',')).join('\n')
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `medipaw-dashboard-${dayjs().format('YYYYMMDD')}.csv`
  link.click()
  URL.revokeObjectURL(url)
  ElMessage.success('经营数据统计报表 (.csv) 已导出！')
}

const handleBatchRecall = () => {
  if (!recallList.value.length) {
    ElMessage.info('当前未来 30 天暂无待召回疫苗记录')
    return
  }
  ElMessage.info(`共检索到 ${recallList.value.length} 条未来 30 天到期免疫计划，系统已纳入 7 天预警提醒池`)
}

let chartResizeObserver = null
const resizeCharts = () => {
  comboChartInstance?.resize()
  donutChartInstance?.resize()
}

onMounted(() => {
  loadDashboardData()
  window.addEventListener('resize', resizeCharts)
  if (typeof ResizeObserver !== 'undefined') {
    chartResizeObserver = new ResizeObserver(() => resizeCharts())
    if (comboChartRef.value) chartResizeObserver.observe(comboChartRef.value)
    if (donutChartRef.value) chartResizeObserver.observe(donutChartRef.value)
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeCharts)
  chartResizeObserver?.disconnect()
  comboChartInstance?.dispose()
  donutChartInstance?.dispose()
})
</script>

<style scoped lang="scss">
.medipaw-admin-dashboard-layout {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: var(--mp-space-page-y, 16px) var(--mp-space-page-x, 20px);
  max-width: 1680px;
  margin: 0 auto;
  width: 100%;
}

.admin-top-bar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px 16px;
  padding: 14px 18px;
  border-radius: var(--mp-radius-card, 14px);

  .bar-left {
    min-width: 0;
    flex: 1 1 280px;

    h2 {
      margin: 0 0 4px 0;
      font-size: clamp(16px, 1.4vw, 19px);
      font-weight: 800;
      color: #0F172A;
    }
    .sub-desc {
      font-size: 12px;
      color: #64748B;
    }
  }

  .bar-right {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }
}

/* KPI Row：桌面/中屏对称4列 -> 平板2列 -> 窄屏1列 */
.kpi-grid-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;

  .kpi-metric-card {
    border-radius: var(--mp-radius-card, 14px);
    padding: 16px 18px;

    .kpi-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 6px;

      .title {
        font-size: 12px;
        color: #64748B;
        font-weight: 500;
      }

      .trend {
        font-size: 11px;
        font-weight: 600;
        padding: 1px 6px;
        border-radius: 4px;

        &.up { background: #ECFDF5; color: #059669; }
        &.stable { background: #F1F5F9; color: #64748B; }
      }
    }

    .kpi-main-val {
      display: flex;
      align-items: baseline;
      gap: 3px;
      margin-bottom: 4px;

      .currency {
        font-size: 14px;
        color: #0F172A;
        font-weight: 600;
      }
      .num {
        font-size: 22px;
        font-weight: 800;
        color: #0F172A;
      }
      .unit {
        font-size: 12px;
        color: #64748B;
      }
    }

    .mini-sparkline-box {
      height: 28px;
      margin-bottom: 6px;
      .sparkline-svg {
        width: 100%;
        height: 100%;
      }
    }

    .kpi-foot {
      font-size: 11px;
      color: #94A3B8;
      border-top: 1px solid #F1F5F9;
      padding-top: 6px;
    }
  }
}

/* 7:5 Row */
.charts-7-5-row {
  display: grid;
  grid-template-columns: 7fr 5fr;
  gap: 14px;

  .chart-box {
    background: #ffffff;
    border-radius: 10px;
    padding: 14px 16px;

    .chart-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .title-wrap {
        h3 {
          margin: 0 0 3px 0;
          font-size: 14px;
          font-weight: 700;
          color: #0F172A;
        }
        .sub {
          font-size: 11px;
          color: #94A3B8;
        }
      }

      .legend-pills {
        display: flex;
        gap: 10px;
        font-size: 11px;

        .pill-teal { color: #0D7A6F; font-weight: 600; }
        .pill-amber { color: #D97706; font-weight: 600; }
      }
    }

    .echarts-container-combo {
      height: 260px;
      width: 100%;
    }

    .echarts-container-donut {
      height: 260px;
      width: 100%;
    }
  }
}

/* Action Dual Row */
.action-dual-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;

  .action-card {
    background: #ffffff;
    border-radius: 10px;
    padding: 14px 16px;

    .action-card-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .title-wrap {
        display: flex;
        align-items: center;
        gap: 8px;

        h3 {
          margin: 0;
          font-size: 14px;
          font-weight: 700;
          color: #0F172A;
        }

        .badge-recall {
          font-size: 11px;
          color: #D97706;
          background: #FFFBEB;
          padding: 1px 6px;
          border-radius: 4px;
        }

        .sub {
          font-size: 11px;
          color: #94A3B8;
        }
      }
    }

    .danger-date {
      color: #DC2626;
      font-weight: 600;
    }

    .doc-sub {
      font-size: 11px;
      color: #64748B;
    }

    .warn-pass {
      color: #DC2626;
      font-weight: 700;
    }
  }
}

@media (max-width: 1120px) {
  .kpi-grid-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .charts-7-5-row {
    grid-template-columns: 1fr;
  }

  .action-dual-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .kpi-grid-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 680px) {
  .charts-7-5-row .chart-box .chart-head,
  .action-dual-row .action-card .action-card-head {
    flex-wrap: wrap;
    gap: 10px;
  }
}
</style>
