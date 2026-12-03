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
          导出月度经营审计报告
        </el-button>
      </div>
    </header>

    <!-- Row 1: 4 张高密度 KPI 指标卡 (内嵌 SVG Sparkline 微趋势) -->
    <section class="kpi-grid-row">
      <div class="kpi-metric-card mp-card">
        <div class="kpi-head">
          <span class="title">今日门诊接诊量</span>
          <span class="trend up">↑ 12.5%</span>
        </div>
        <div class="kpi-main-val">
          <span class="num num-tabular">48</span>
          <span class="unit">例</span>
        </div>
        <div class="mini-sparkline-box">
          <svg viewBox="0 0 120 28" class="sparkline-svg">
            <path d="M0,22 Q25,14 45,18 T85,8 T120,4" fill="none" stroke="#0D7A6F" stroke-width="2.5" />
          </svg>
        </div>
        <div class="kpi-foot">
          <span>分时预约率 87.5% (一人一号一宠)</span>
        </div>
      </div>

      <div class="kpi-metric-card mp-card">
        <div class="kpi-head">
          <span class="title">今日门诊总营收</span>
          <span class="trend up">↑ 8.3%</span>
        </div>
        <div class="kpi-main-val">
          <span class="currency">¥</span>
          <span class="num num-tabular">14,820.00</span>
        </div>
        <div class="mini-sparkline-box">
          <svg viewBox="0 0 120 28" class="sparkline-svg">
            <path d="M0,24 Q30,16 60,20 T95,6 T120,2" fill="none" stroke="#D97706" stroke-width="2.5" />
          </svg>
        </div>
        <div class="kpi-foot">
          <span>先诊后付线上结算占比 92.4%</span>
        </div>
      </div>

      <div class="kpi-metric-card mp-card">
        <div class="kpi-head">
          <span class="title">平均客单价 (ARPU)</span>
          <span class="trend stable">持平稳态</span>
        </div>
        <div class="kpi-main-val">
          <span class="currency">¥</span>
          <span class="num num-tabular">308.75</span>
        </div>
        <div class="mini-sparkline-box">
          <svg viewBox="0 0 120 28" class="sparkline-svg">
            <path d="M0,14 Q35,16 65,13 T95,14 T120,12" fill="none" stroke="#0891B2" stroke-width="2.5" />
          </svg>
        </div>
        <div class="kpi-foot">
          <span>药品 ¥148 + 检查 ¥140 + 诊金 ¥20</span>
        </div>
      </div>

      <div class="kpi-metric-card mp-card">
        <div class="kpi-head">
          <span class="title">30日客户复诊率</span>
          <span class="trend up">↑ 3.1%</span>
        </div>
        <div class="kpi-main-val">
          <span class="num num-tabular">64.2</span>
          <span class="unit">%</span>
        </div>
        <div class="mini-sparkline-box">
          <svg viewBox="0 0 120 28" class="sparkline-svg">
            <path d="M0,20 Q25,12 50,16 T85,8 T120,3" fill="none" stroke="#059669" stroke-width="2.5" />
          </svg>
        </div>
        <div class="kpi-foot">
          <span>慢病随访与下针推算触达转化</span>
        </div>
      </div>
    </section>

    <!-- Row 2: 7:5 双栏 ECharts 核心图表 -->
    <section class="charts-7-5-row">
      <!-- 左图 (7): 近30日门诊量(柱)与总营收(折线)双轴图 -->
      <div class="chart-box left-7 mp-card">
        <div class="chart-head">
          <div class="title-wrap">
            <h3>近 30 日门诊量与营业收入双轴走势</h3>
            <span class="sub">柱状: 门诊接诊人次 (例) | 折线: 实收营业额 (元)</span>
          </div>
          <div class="legend-pills">
            <span class="pill-teal">● 接诊人次</span>
            <span class="pill-amber">━ 门诊营收</span>
          </div>
        </div>
        <div ref="comboChartRef" class="echarts-container-combo"></div>
      </div>

      <!-- 右图 (5): 犬 / 猫 / 异宠客群营收占比环形图 -->
      <div class="chart-box right-5 mp-card">
        <div class="chart-head">
          <div class="title-wrap">
            <h3>物种客群与科室营收占比</h3>
            <span class="sub">犬、猫、异宠多物种医疗服务结构</span>
          </div>
          <div class="toggle-mode">
            <el-radio-group v-model="donutMode" size="small" @change="updateDonutChart">
              <el-radio-button label="species">物种客群</el-radio-button>
              <el-radio-button label="dept">科室营收</el-radio-button>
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
            <el-table-column prop="ownerName" label="宠主联系电话" min-width="140">
              <template #default="{ row }">
                <span>{{ row.ownerName }} ({{ row.phone }})</span>
              </template>
            </el-table-column>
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
            <el-table-column label="操作" width="90" align="center">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="handleSendSingleRecall(row)">
                  单独提醒
                </el-button>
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
            <el-table-column prop="todayVisits" label="接诊 (例)" width="85" align="right">
              <template #default="{ row }">
                <strong class="num-tabular">{{ row.todayVisits }}</strong>
              </template>
            </el-table-column>
            <el-table-column prop="avgWait" label="平均候诊" width="95">
              <template #default="{ row }">
                <span class="num-tabular">{{ row.avgWait }} min</span>
              </template>
            </el-table-column>
            <el-table-column prop="passRate" label="过号率" width="85">
              <template #default="{ row }">
                <span class="num-tabular" :class="{ 'warn-pass': row.passRate > 5 }">{{ row.passRate }}%</span>
              </template>
            </el-table-column>
            <el-table-column prop="rating" label="5星评价均分" width="130">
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
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const timeRange = ref('MONTH')
const donutMode = ref('species') // 'species' | 'dept'
const sendingBatchRecall = ref(false)

// 疫苗召回潜客
const recallList = ref([
  { id: 1, petName: '豆豆', species: '犬', ownerName: '张建军', phone: '138****1024', vaccineType: '狂犬病灭活疫苗', dueDate: '2026-11-26', daysLeft: 5 },
  { id: 2, petName: '奶球', species: '猫', ownerName: '林小雨', phone: '139****5566', vaccineType: '猫三联核心第二针', dueDate: '2026-11-28', daysLeft: 7 },
  { id: 3, petName: '黑豹', species: '犬', ownerName: '王大壮', phone: '137****8899', vaccineType: '犬八联高危加强', dueDate: '2026-12-05', daysLeft: 14 },
  { id: 4, petName: '雪球', species: '猫', ownerName: '陈阿姨', phone: '136****4432', vaccineType: '体内外一体化驱虫', dueDate: '2026-12-10', daysLeft: 19 }
])

// 3 诊室效能数据
const roomEfficiencyData = ref([
  { roomName: '1号内科诊室', doctorName: '李明', title: '主治兽医师', todayVisits: 22, avgWait: 14.2, passRate: 4.5, rating: 4.9 },
  { roomName: '2号外科诊室', doctorName: '王芳', title: '副主任兽医', todayVisits: 14, avgWait: 18.5, passRate: 7.1, rating: 4.8 },
  { roomName: '3号疫苗绝育室', doctorName: '陈晨', title: '主治兽医师', todayVisits: 12, avgWait: 8.6, passRate: 0.0, rating: 5.0 }
])

// ECharts 引用
const comboChartRef = ref(null)
const donutChartRef = ref(null)
let comboChartInstance = null
let donutChartInstance = null

const initComboChart = () => {
  if (!comboChartRef.value) return
  if (comboChartInstance) comboChartInstance.dispose()
  comboChartInstance = echarts.init(comboChartRef.value)

  const days = []
  const volumes = []
  const revenues = []
  for (let i = 1; i <= 30; i++) {
    days.push(`11-${i < 10 ? '0' + i : i}`)
    const vol = Math.floor(30 + Math.sin(i / 3) * 15 + Math.random() * 8)
    volumes.push(vol)
    revenues.push(Number((vol * (280 + Math.random() * 60)).toFixed(0)))
  }

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'cross' }
    },
    grid: { left: 45, right: 45, top: 25, bottom: 25 },
    xAxis: {
      type: 'category',
      data: days,
      axisLine: { lineStyle: { color: '#CBD5E1' } },
      axisLabel: { fontSize: 11, color: '#64748B' }
    },
    yAxis: [
      {
        type: 'value',
        name: '接诊例数',
        position: 'left',
        splitLine: { lineStyle: { color: '#F1F5F9' } },
        axisLabel: { fontSize: 11, color: '#64748B' }
      },
      {
        type: 'value',
        name: '营收 (元)',
        position: 'right',
        splitLine: { show: false },
        axisLabel: { fontSize: 11, color: '#64748B' }
      }
    ],
    series: [
      {
        name: '接诊人次',
        type: 'bar',
        data: volumes,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#0D7A6F' },
            { offset: 1, color: '#6EB8B0' }
          ]),
          borderRadius: [4, 4, 0, 0]
        }
      },
      {
        name: '门诊营收',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        data: revenues,
        itemStyle: { color: '#D97706' },
        lineStyle: { width: 3, color: '#D97706' }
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

  let data = []
  if (donutMode.value === 'species') {
    data = [
      { value: 6840, name: '🐱 猫科诊疗 (46%)', itemStyle: { color: '#0D7A6F' } },
      { value: 6220, name: '🐕 犬科诊疗 (42%)', itemStyle: { color: '#D97706' } },
      { value: 1760, name: '🐰 异宠小宠 (12%)', itemStyle: { color: '#8B5CF6' } }
    ]
  } else {
    data = [
      { value: 7113, name: '101 小动物内科 (48%)', itemStyle: { color: '#0D7A6F' } },
      { value: 4149, name: '103 免疫保健 (28%)', itemStyle: { color: '#059669' } },
      { value: 3556, name: '102 软组织外科 (24%)', itemStyle: { color: '#0891B2' } }
    ]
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
        name: '营收结构',
        type: 'pie',
        radius: ['45%', '72%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 8,
          borderColor: '#ffffff',
          borderWidth: 2
        },
        label: { show: false },
        emphasis: {
          label: {
            show: true,
            fontSize: 14,
            fontWeight: 'bold'
          }
        },
        data: data
      }
    ]
  }
  donutChartInstance.setOption(option)
}

const handleRangeChange = () => {
  ElMessage.success(`已切换时间维度：${timeRange.value}`)
  initComboChart()
}

const handleExportReport = () => {
  ElMessage.success('月度经营数据审计报表 (.xlsx) 已生成并下载！')
}

const handleBatchRecall = () => {
  sendingBatchRecall.value = true
  setTimeout(() => {
    sendingBatchRecall.value = false
    ElMessage.success(`✓ 成功向全部 ${recallList.value.length} 位宠主推送疫苗到期关怀提醒！`)
  }, 800)
}

const handleSendSingleRecall = (row) => {
  ElMessage.success(`已向 ${row.ownerName} (${row.petName}) 单独发送疫苗预约提醒短信`)
}

let chartResizeObserver = null
const resizeCharts = () => {
  comboChartInstance?.resize()
  donutChartInstance?.resize()
}

onMounted(() => {
  nextTick(() => {
    initComboChart()
    updateDonutChart()
    window.addEventListener('resize', resizeCharts)
    if (typeof ResizeObserver !== 'undefined') {
      chartResizeObserver = new ResizeObserver(() => resizeCharts())
      if (comboChartRef.value) chartResizeObserver.observe(comboChartRef.value)
      if (donutChartRef.value) chartResizeObserver.observe(donutChartRef.value)
    }
  })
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
