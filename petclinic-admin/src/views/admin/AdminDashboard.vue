<template>
  <div class="app-container admin-dashboard-page">
    <!-- 顶部经营 KPI 卡片 -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card" shadow="hover">
          <div class="kpi-header">
            <span>今日总营收</span>
            <el-tag size="small" type="success">+18.5%</el-tag>
          </div>
          <div class="kpi-val">¥ 12,480.00</div>
          <div class="kpi-footer">本月累计：¥ 284,500</div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card" shadow="hover">
          <div class="kpi-header">
            <span>门诊接诊总人次</span>
            <el-tag size="small" type="primary">+8.2%</el-tag>
          </div>
          <div class="kpi-val">58 <span class="unit">次</span></div>
          <div class="kpi-footer">线上预约占比 82%</div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card" shadow="hover">
          <div class="kpi-header">
            <span>平均客单价 (ARPU)</span>
            <el-tag size="small" type="warning">平稳</el-tag>
          </div>
          <div class="kpi-val">¥ 215.17</div>
          <div class="kpi-footer">处方发药+检验为核心驱动</div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card" shadow="hover">
          <div class="kpi-header">
            <span>复诊履约率</span>
            <el-tag size="small" type="success">质控达标</el-tag>
          </div>
          <div class="kpi-val">42.8 <span class="unit">%</span></div>
          <div class="kpi-footer">到期提醒提前自动触达</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表展示第一行：近7天门诊趋势折线图 + 科室就诊分布饼图 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="16">
        <el-card class="chart-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>近 7 天门诊接诊量与线上挂号趋势</span>
              <el-radio-group v-model="trendRange" size="small">
                <el-radio-button label="7D">近7天</el-radio-button>
                <el-radio-button label="30D">近30天</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div ref="lineChartRef" class="chart-container"></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="8">
        <el-card class="chart-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>科室接诊负荷分布</span>
            </div>
          </template>
          <div ref="pieChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表展示第二行：月度客单价与营收双轴柱状图 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :span="24">
        <el-card class="chart-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>月度总营收与平均客单价相关性分析</span>
            </div>
          </template>
          <div ref="barChartRef" class="chart-container-large"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'

const trendRange = ref('7D')
const lineChartRef = ref(null)
const pieChartRef = ref(null)
const barChartRef = ref(null)

let lineChart = null
let pieChart = null
let barChart = null

const initCharts = () => {
  // 1. 折线图：近7天门诊量趋势
  if (lineChartRef.value) {
    lineChart = echarts.init(lineChartRef.value)
    lineChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['线上预约挂号', '实际完成接诊', '爽约人数'], top: 10 },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: ['11-11', '11-12', '11-13', '11-14', '11-15', '11-16', '11-17']
      },
      yAxis: { type: 'value' },
      series: [
        {
          name: '线上预约挂号',
          type: 'line',
          smooth: true,
          data: [42, 48, 55, 60, 52, 68, 64],
          itemStyle: { color: '#2563eb' }
        },
        {
          name: '实际完成接诊',
          type: 'line',
          smooth: true,
          data: [40, 46, 52, 58, 50, 65, 58],
          itemStyle: { color: '#10b981' }
        },
        {
          name: '爽约人数',
          type: 'line',
          smooth: true,
          data: [2, 2, 3, 2, 2, 3, 1],
          itemStyle: { color: '#ef4444' }
        }
      ]
    })
  }

  // 2. 环形饼图：科室分布
  if (pieChartRef.value) {
    pieChart = echarts.init(pieChartRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c}次 ({d}%)' },
      legend: { bottom: '5%', left: 'center' },
      series: [
        {
          name: '科室负荷',
          type: 'pie',
          radius: ['45%', '70%'],
          avoidLabelOverlap: false,
          itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
          label: { show: false, position: 'center' },
          emphasis: {
            label: { show: true, fontSize: 16, fontWeight: 'bold' }
          },
          data: [
            { value: 168, name: '1号内科诊室', itemStyle: { color: '#3b82f6' } },
            { value: 112, name: '2号外科诊室', itemStyle: { color: '#f59e0b' } },
            { value: 85, name: '3号疫苗绝育室', itemStyle: { color: '#10b981' } }
          ]
        }
      ]
    })
  }

  // 3. 柱状与折线混合图：营收与客单价
  if (barChartRef.value) {
    barChart = echarts.init(barChartRef.value)
    barChart.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'cross' } },
      legend: { data: ['门诊月营收 (千元)', '客单价 (元)'], top: 10 },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'category',
        data: ['5月', '6月', '7月', '8月', '9月', '10月', '11月']
      },
      yAxis: [
        { type: 'value', name: '营收(千元)', min: 0, max: 350 },
        { type: 'value', name: '客单价(元)', min: 0, max: 300 }
      ],
      series: [
        {
          name: '门诊月营收 (千元)',
          type: 'bar',
          barWidth: 32,
          data: [180, 210, 240, 260, 255, 290, 284],
          itemStyle: { color: '#60a5fa', borderRadius: [4, 4, 0, 0] }
        },
        {
          name: '客单价 (元)',
          type: 'line',
          yAxisIndex: 1,
          smooth: true,
          data: [195, 202, 210, 218, 212, 225, 215],
          itemStyle: { color: '#f59e0b' }
        }
      ]
    })
  }
}

const handleResize = () => {
  lineChart?.resize()
  pieChart?.resize()
  barChart?.resize()
}

onMounted(() => {
  initCharts()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  lineChart?.dispose()
  pieChart?.dispose()
  barChart?.dispose()
})
</script>

<style scoped lang="scss">
.kpi-row {
  margin-bottom: 20px;

  .kpi-card {
    border-radius: 8px;
    border: 1px solid #e2e8f0;

    .kpi-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 13px;
      color: #64748b;
      margin-bottom: 8px;
    }

    .kpi-val {
      font-size: 26px;
      font-weight: 800;
      color: #0f172a;
      margin-bottom: 8px;

      .unit {
        font-size: 14px;
        font-weight: 500;
        color: #64748b;
      }
    }

    .kpi-footer {
      font-size: 12px;
      color: #94a3b8;
      border-top: 1px solid #f1f5f9;
      padding-top: 8px;
    }
  }
}

.chart-row {
  margin-bottom: 20px;

  .chart-card {
    border-radius: 8px;
    border: 1px solid #e2e8f0;

    .chart-container {
      height: 320px;
      width: 100%;
    }

    .chart-container-large {
      height: 360px;
      width: 100%;
    }
  }
}
</style>
