<template>
  <div class="app-container admin-dashboard-page">
    <!-- 顶部时间筛选通栏 -->
    <div class="admin-top-filter-bar">
      <div class="filter-left">
        <h2>🏥 院长经营分析数据看板</h2>
        <span class="sub-desc">实时医疗质量质控 · 全院门诊营收与效能分析</span>
      </div>

      <div class="filter-right">
        <el-radio-group v-model="timeRange" size="default" class="date-range-group">
          <el-radio-button label="TODAY">今日</el-radio-button>
          <el-radio-button label="WEEK">近7日</el-radio-button>
          <el-radio-button label="MONTH">本月</el-radio-button>
        </el-radio-group>
        <el-button type="primary" plain :icon="Download" @click="handleExportReport">
          导出经营报表
        </el-button>
      </div>
    </div>

    <!-- 第一行 · 4 张核心 KPI 指标卡 (含迷你趋势 Sparkline) -->
    <el-row :gutter="16" class="kpi-row">
      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card" shadow="hover">
          <div class="kpi-title-row">
            <span class="label">今日门诊接诊量</span>
            <el-tag size="small" type="success" effect="light">↑ 12.5% 较昨日</el-tag>
          </div>
          <div class="kpi-number-row">
            <span class="big-number">48</span>
            <span class="unit">例</span>
          </div>
          <!-- 纯 CSS/SVG 迷你 Sparkline -->
          <div class="mini-sparkline">
            <svg viewBox="0 0 100 24" class="sparkline-svg">
              <path d="M0,18 Q20,12 35,16 T70,8 T100,4" fill="none" stroke="#0D9488" stroke-width="2.5" />
            </svg>
          </div>
          <div class="kpi-footer-row">
            <span>分时预约挂号占比 85.4%</span>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card" shadow="hover">
          <div class="kpi-title-row">
            <span class="label">今日门诊总营收</span>
            <el-tag size="small" type="success" effect="light">↑ 8.3% 较昨日</el-tag>
          </div>
          <div class="kpi-number-row">
            <span class="currency">¥</span>
            <span class="big-number">14,820.00</span>
          </div>
          <div class="mini-sparkline">
            <svg viewBox="0 0 100 24" class="sparkline-svg">
              <path d="M0,20 Q25,14 45,18 T75,6 T100,2" fill="none" stroke="#F59E0B" stroke-width="2.5" />
            </svg>
          </div>
          <div class="kpi-footer-row">
            <span>实收现金及移动支付闭环</span>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card" shadow="hover">
          <div class="kpi-title-row">
            <span class="label">平均客单价 (ARPU)</span>
            <el-tag size="small" type="info" effect="light">持平稳定</el-tag>
          </div>
          <div class="kpi-number-row">
            <span class="currency">¥</span>
            <span class="big-number">308.75</span>
          </div>
          <div class="mini-sparkline">
            <svg viewBox="0 0 100 24" class="sparkline-svg">
              <path d="M0,12 Q30,14 50,11 T80,12 T100,10" fill="none" stroke="#3B82F6" stroke-width="2.5" />
            </svg>
          </div>
          <div class="kpi-footer-row">
            <span>处方发药 + 检验检查驱动</span>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card" shadow="hover">
          <div class="kpi-title-row">
            <span class="label">30日客户复诊率</span>
            <el-tag size="small" type="success" effect="light">↑ 3.1% 达标</el-tag>
          </div>
          <div class="kpi-number-row">
            <span class="big-number">64.2</span>
            <span class="unit">%</span>
          </div>
          <div class="mini-sparkline">
            <svg viewBox="0 0 100 24" class="sparkline-svg">
              <path d="M0,16 Q20,10 40,14 T70,6 T100,2" fill="none" stroke="#10B981" stroke-width="2.5" />
            </svg>
          </div>
          <div class="kpi-footer-row">
            <span>系统自动触达随访与复查</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 第二行 · 双栏图表区 (60% : 40% 比例) -->
    <el-row :gutter="16" class="charts-row">
      <!-- 左侧：门诊量与营收趋势图 -->
      <el-col :xs="24" :lg="14">
        <el-card class="chart-card" shadow="never">
          <template #header>
            <div class="chart-header">
              <span>近 30 日门诊量与营收趋势</span>
              <div class="legend-tags">
                <span class="legend-item"><span class="dot bar"></span>接诊人次 (例)</span>
                <span class="legend-item"><span class="dot line"></span>门诊营收 (元)</span>
              </div>
            </div>
          </template>

          <div class="trend-visual-box">
            <!-- 仿真双轴柱状+折线图表 -->
            <div class="trend-bars-container">
              <div v-for="(day, idx) in trendData" :key="idx" class="trend-col">
                <div class="bar-track">
                  <div class="bar-fill" :style="{ height: day.volumePercent + '%' }">
                    <span class="bar-tooltip">¥{{ day.revenue }}</span>
                  </div>
                </div>
                <span class="day-label">{{ day.date }}</span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：科室营收结构占比环形图 -->
      <el-col :xs="24" :lg="10">
        <el-card class="chart-card" shadow="never">
          <template #header>
            <div class="chart-header">
              <span>科室营收与接诊结构占比</span>
              <el-tag size="small" type="primary" effect="plain">全部科室</el-tag>
            </div>
          </template>

          <div class="donut-visual-box">
            <div class="donut-chart-mock">
              <div class="donut-center-text">
                <span class="total-amount">¥ 14.8k</span>
                <span class="total-label">今日总营收</span>
              </div>
            </div>

            <div class="donut-legend-list">
              <div class="legend-row">
                <span class="dept-dot internal"></span>
                <span class="dept-name">101 小动物内科</span>
                <span class="dept-percent">48%</span>
                <span class="dept-amount">¥ 7,113.60</span>
              </div>
              <div class="legend-row">
                <span class="dept-dot surgery"></span>
                <span class="dept-name">102 软组织外科</span>
                <span class="dept-percent">24%</span>
                <span class="dept-amount">¥ 3,556.80</span>
              </div>
              <div class="legend-row">
                <span class="dept-dot vaccine"></span>
                <span class="dept-name">103 免疫保健科</span>
                <span class="dept-percent">28%</span>
                <span class="dept-amount">¥ 4,149.60</span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 第三行 · 医生接诊效能与满意度排行表 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="chart-header">
          <span>👨‍⚕️ 医生接诊效能与宠主满意度排行</span>
          <span class="table-sub-rule">严格遵循门诊规程 · 处方合理用药质控评分</span>
        </div>
      </template>

      <el-table :data="doctorRankings" stripe border style="width: 100%">
        <el-table-column type="index" label="排名" width="70" align="center" />
        <el-table-column label="出诊医生" min-width="140">
          <template #default="{ row }">
            <div class="doctor-profile-cell">
              <span class="doc-emoji">👨‍⚕️</span>
              <div class="doc-names">
                <span class="name">{{ row.name }}</span>
                <span class="title">{{ row.title }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="department" label="所属科室" width="160" />
        <el-table-column prop="completedVisits" label="今日接诊 (例)" width="130" align="right">
          <template #default="{ row }">
            <strong class="tabular-nums font-bold">{{ row.completedVisits }}</strong>
          </template>
        </el-table-column>
        <el-table-column prop="avgWaitMinutes" label="平均候诊时长" width="140">
          <template #default="{ row }">
            <span class="tabular-nums">{{ row.avgWaitMinutes }} 分钟</span>
          </template>
        </el-table-column>
        <el-table-column prop="complianceRate" label="处方合规率" width="140">
          <template #default="{ row }">
            <el-progress
              :percentage="row.complianceRate"
              :color="row.complianceRate >= 98 ? '#10B981' : '#F59E0B'"
              :stroke-width="8"
            />
          </template>
        </el-table-column>
        <el-table-column prop="rating" label="宠主满意度评价" width="160">
          <template #default="{ row }">
            <el-rate
              v-model="row.rating"
              disabled
              show-score
              text-color="#f59e0b"
              score-template="{value} 分"
            />
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const timeRange = ref('MONTH')

const trendData = ref([
  { date: '11-01', revenue: 11200, volumePercent: 65 },
  { date: '11-04', revenue: 12500, volumePercent: 72 },
  { date: '11-07', revenue: 14100, volumePercent: 80 },
  { date: '11-10', revenue: 13200, volumePercent: 75 },
  { date: '11-13', revenue: 15400, volumePercent: 88 },
  { date: '11-16', revenue: 13900, volumePercent: 79 },
  { date: '11-19', revenue: 16200, volumePercent: 94 },
  { date: '11-21', revenue: 14820, volumePercent: 85 }
])

const doctorRankings = ref([
  { name: '赵建华', title: '主治医师', department: '101 小动物全科内科', completedVisits: 22, avgWaitMinutes: 14, complianceRate: 99, rating: 4.9 },
  { name: '王医生', title: '主任医师', department: '102 软组织与骨外科', completedVisits: 14, avgWaitMinutes: 18, complianceRate: 98, rating: 4.8 },
  { name: '刘医生', title: '执业兽医', department: '103 免疫体检保健科', completedVisits: 12, avgWaitMinutes: 10, complianceRate: 100, rating: 5.0 }
])

const handleExportReport = () => {
  ElMessage.success('正在导出全院经营财务报表 Excel...')
}
</script>

<style scoped lang="scss">
.admin-dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.admin-top-filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #ffffff;
  padding: 14px 20px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;

  .filter-left {
    h2 {
      margin: 0 0 4px 0;
      font-size: 18px;
      color: #0f172a;
    }
    .sub-desc {
      font-size: 12px;
      color: #64748b;
    }
  }

  .filter-right {
    display: flex;
    gap: 12px;
    align-items: center;
  }
}

.kpi-row {
  .kpi-card {
    border-radius: 8px;
    border: 1px solid #e2e8f0;

    .kpi-title-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 8px;

      .label {
        font-size: 13px;
        color: #64748b;
      }
    }

    .kpi-number-row {
      display: flex;
      align-items: baseline;
      gap: 4px;
      margin-bottom: 8px;

      .currency {
        font-size: 18px;
        font-weight: 700;
        color: #0f172a;
      }
      .big-number {
        font-size: 28px;
        font-weight: 800;
        color: #0f172a;
        font-variant-numeric: tabular-nums;
      }
      .unit {
        font-size: 14px;
        color: #64748b;
      }
    }

    .mini-sparkline {
      height: 24px;
      width: 100%;
      margin-bottom: 8px;
      .sparkline-svg {
        width: 100%;
        height: 100%;
      }
    }

    .kpi-footer-row {
      font-size: 12px;
      color: #94a3b8;
      border-top: 1px solid #f1f5f9;
      padding-top: 8px;
    }
  }
}

.charts-row {
  .chart-card {
    border-radius: 8px;
    border: 1px solid #e2e8f0;

    .chart-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-weight: 700;
      color: #0f172a;
      font-size: 15px;

      .legend-tags {
        display: flex;
        gap: 14px;
        font-size: 12px;
        font-weight: normal;
        color: #64748b;

        .legend-item {
          display: flex;
          align-items: center;
          gap: 6px;

          .dot {
            width: 8px;
            height: 8px;
            border-radius: 50%;
            &.bar { background-color: #0d9488; }
            &.line { background-color: #f59e0b; }
          }
        }
      }
    }
  }
}

.trend-visual-box {
  padding: 10px 0;

  .trend-bars-container {
    display: flex;
    justify-content: space-between;
    align-items: flex-end;
    height: 200px;
    padding-top: 20px;
    border-bottom: 1px solid #e2e8f0;

    .trend-col {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 8px;
      flex: 1;

      .bar-track {
        width: 24px;
        height: 160px;
        background: #f1f5f9;
        border-radius: 4px;
        display: flex;
        align-items: flex-end;

        .bar-fill {
          width: 100%;
          background: linear-gradient(180deg, #0d9488, #2dd4bf);
          border-radius: 4px;
          position: relative;
          cursor: pointer;
          transition: height 0.3s ease;

          &:hover .bar-tooltip {
            opacity: 1;
            transform: translateY(-4px);
          }

          .bar-tooltip {
            position: absolute;
            top: -26px;
            left: 50%;
            transform: translateX(-50%);
            background: #0f172a;
            color: #ffffff;
            font-size: 10px;
            padding: 2px 6px;
            border-radius: 4px;
            opacity: 0;
            pointer-events: none;
            transition: all 0.2s;
            white-space: nowrap;
          }
        }
      }

      .day-label {
        font-size: 11px;
        color: #64748b;
      }
    }
  }
}

.donut-visual-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10px 0;

  .donut-chart-mock {
    width: 160px;
    height: 160px;
    border-radius: 50%;
    background: conic-gradient(
      #0d9488 0% 48%,
      #2563eb 48% 72%,
      #f59e0b 72% 100%
    );
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 16px;

    .donut-center-text {
      width: 100px;
      height: 100px;
      border-radius: 50%;
      background: #ffffff;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;

      .total-amount {
        font-weight: 800;
        font-size: 18px;
        color: #0f172a;
        font-variant-numeric: tabular-nums;
      }
      .total-label {
        font-size: 11px;
        color: #94a3b8;
      }
    }
  }

  .donut-legend-list {
    width: 100%;
    display: flex;
    flex-direction: column;
    gap: 8px;

    .legend-row {
      display: flex;
      align-items: center;
      font-size: 13px;

      .dept-dot {
        width: 10px;
        height: 10px;
        border-radius: 50%;
        margin-right: 8px;

        &.internal { background: #0d9488; }
        &.surgery { background: #2563eb; }
        &.vaccine { background: #f59e0b; }
      }

      .dept-name {
        flex: 1;
        color: #334155;
      }
      .dept-percent {
        width: 50px;
        color: #64748b;
        font-variant-numeric: tabular-nums;
      }
      .dept-amount {
        width: 80px;
        text-align: right;
        font-weight: 700;
        color: #0f172a;
        font-variant-numeric: tabular-nums;
      }
    }
  }
}

.table-card {
  border-radius: 8px;
  border: 1px solid #e2e8f0;

  .chart-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-weight: 700;
    font-size: 15px;

    .table-sub-rule {
      font-size: 12px;
      color: #94a3b8;
      font-weight: normal;
    }
  }

  .doctor-profile-cell {
    display: flex;
    align-items: center;
    gap: 8px;

    .doc-emoji {
      font-size: 20px;
    }
    .doc-names {
      display: flex;
      flex-direction: column;
      .name {
        font-weight: 700;
        color: #0f172a;
      }
      .title {
        font-size: 11px;
        color: #64748b;
      }
    }
  }
}
</style>
