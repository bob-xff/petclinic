<template>
  <div class="timeline-record-item">
    <div class="record-header" @click="expanded = !expanded">
      <div class="header-left">
        <span class="visit-date">{{ record.visitDate || record.createTime }}</span>
        <el-tag size="small" type="primary" effect="light">{{ record.deptName || '门诊' }}</el-tag>
        <span class="doctor-name">接诊医生：{{ record.doctorName || '主治兽医' }}</span>
        <span class="weight-badge" v-if="record.weight">
          当时体重：<b>{{ record.weight }} kg</b>
        </span>
      </div>

      <div class="header-right">
        <el-tag size="small" :type="record.status === 'COMPLETED' ? 'success' : 'warning'">
          {{ record.status === 'COMPLETED' ? '已归档' : '诊疗中' }}
        </el-tag>
        <el-icon class="expand-icon" :class="{ 'is-expanded': expanded }">
          <ArrowDown />
        </el-icon>
      </div>
    </div>

    <!-- 摘要信息（常显） -->
    <div class="record-summary">
      <div class="summary-line">
        <span class="label">主诉：</span>
        <span class="content">{{ record.chiefComplaint || '无主诉记录' }}</span>
      </div>
      <div class="summary-line">
        <span class="label">诊断：</span>
        <span class="content highlight-diagnosis">{{ record.diagnosis || '未明确诊断' }}</span>
      </div>
    </div>

    <!-- 折叠展开的详情部分 -->
    <el-collapse-transition>
      <div v-show="expanded" class="record-detail">
        <div class="detail-section" v-if="record.physicalExam">
          <div class="section-title">体格检查：</div>
          <div class="section-content">{{ record.physicalExam }}</div>
        </div>

        <div class="detail-section" v-if="record.treatmentPlan">
          <div class="section-title">诊疗医嘱：</div>
          <div class="section-content">{{ record.treatmentPlan }}</div>
        </div>

        <!-- 处方明细 -->
        <div class="detail-section" v-if="record.prescriptions && record.prescriptions.length">
          <div class="section-title">开具处方 ({{ record.prescriptions.length }} 项)：</div>
          <el-table :data="record.prescriptions" size="small" border stripe class="detail-table">
            <el-table-column prop="drugName" label="药品名称" min-width="120" />
            <el-table-column prop="specification" label="规格" width="90" />
            <el-table-column prop="dosage" label="单次用量" width="90" />
            <el-table-column prop="frequency" label="频次" width="80" />
            <el-table-column prop="days" label="天数" width="60" />
            <el-table-column prop="quantity" label="总量" width="70" />
            <el-table-column prop="subtotal" label="小计(元)" width="80" />
          </el-table>
        </div>

        <!-- 检查项目 -->
        <div class="detail-section" v-if="record.exams && record.exams.length">
          <div class="section-title">检验检查：</div>
          <div class="exam-tags">
            <el-tag v-for="ex in record.exams" :key="ex.id" size="small" type="info">
              {{ ex.itemName }}：{{ ex.resultSummary || (ex.status === 2 ? '已出报告' : '检验中') }}
            </el-tag>
          </div>
        </div>

        <!-- 病历追加日志（质控修正） -->
        <div class="detail-section addendum-box" v-if="record.logs && record.logs.length">
          <div class="section-title text-warning">病历追加更正记录 ({{ record.logs.length }})：</div>
          <div v-for="(log, idx) in record.logs" :key="idx" class="addendum-item">
            <div class="addendum-meta">
              <span>追加人：{{ log.doctorName }}</span>
              <span>时间：{{ log.createTime }}</span>
            </div>
            <div class="addendum-text">{{ log.addendumContent }}</div>
          </div>
        </div>
      </div>
    </el-collapse-transition>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ArrowDown } from '@element-plus/icons-vue'

defineProps({
  record: {
    type: Object,
    required: true,
    default: () => ({})
  }
})

const expanded = ref(false)
</script>

<style scoped lang="scss">
.timeline-record-item {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background-color: #ffffff;
  padding: 12px 16px;
  margin-bottom: 12px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.03);
}

.record-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  cursor: pointer;
  padding-bottom: 8px;
  border-bottom: 1px dashed #f1f5f9;

  .header-left {
    display: flex;
    align-items: center;
    gap: 10px;

    .visit-date {
      font-weight: 600;
      color: #0f172a;
      font-size: 14px;
    }

    .doctor-name {
      font-size: 13px;
      color: #475569;
    }

    .weight-badge {
      font-size: 12px;
      color: #2563eb;
      background-color: #eff6ff;
      padding: 2px 8px;
      border-radius: 4px;
    }
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 10px;

    .expand-icon {
      font-size: 14px;
      color: #94a3b8;
      transition: transform 0.2s ease;

      &.is-expanded {
        transform: rotate(180deg);
      }
    }
  }
}

.record-summary {
  margin-top: 8px;
  font-size: 13px;

  .summary-line {
    margin-bottom: 4px;
    .label {
      color: #64748b;
    }
    .content {
      color: #1e293b;
    }
    .highlight-diagnosis {
      font-weight: 600;
      color: #dc2626;
    }
  }
}

.record-detail {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #f1f5f9;

  .detail-section {
    margin-bottom: 10px;

    .section-title {
      font-size: 13px;
      font-weight: 600;
      color: #334155;
      margin-bottom: 4px;

      &.text-warning {
        color: #d97706;
      }
    }

    .section-content {
      font-size: 13px;
      color: #475569;
      line-height: 1.5;
      background-color: #f8fafc;
      padding: 8px 10px;
      border-radius: 4px;
    }

    .detail-table {
      margin-top: 6px;
    }

    .exam-tags {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
  }

  .addendum-box {
    background-color: #fffbeb;
    border: 1px solid #fef3c7;
    padding: 10px;
    border-radius: 6px;

    .addendum-item {
      margin-top: 6px;
      font-size: 12px;

      .addendum-meta {
        color: #b45309;
        display: flex;
        gap: 12px;
        margin-bottom: 2px;
      }

      .addendum-text {
        color: #78350f;
      }
    }
  }
}
</style>
