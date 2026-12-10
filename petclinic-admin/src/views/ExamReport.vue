<template>
  <div class="app-container exam-report-page">
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="检验状态">
          <el-select v-model="filterForm.status" placeholder="全部状态" style="width: 140px" @change="fetchExamList">
            <el-option label="全部" value="" />
            <el-option label="待化验/待回填" value="PAID" />
            <el-option label="化验中" value="EXECUTED" />
            <el-option label="已出报告" value="REPORTED" />
          </el-select>
        </el-form-item>

        <el-form-item label="关键字">
          <el-input
            v-model="filterForm.keyword"
            placeholder="宠物名 / 检验项目 / 申请单号"
            clearable
            @keyup.enter="fetchExamList"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="fetchExamList">查询</el-button>
          <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>检验化验项目与报告回填工作台</span>
          <el-tag size="small" type="primary" effect="light">支持 8 大临床检验项目指标判异</el-tag>
        </div>
      </template>

      <el-table v-loading="loading" :data="examList" stripe border style="width: 100%">
        <el-table-column label="化验单号" width="160">
          <template #default="{ row }">
            {{ row.orderNumber || row.orderNo }}
          </template>
        </el-table-column>
        <el-table-column label="检验项目名称" min-width="160">
          <template #default="{ row }">
            <span class="exam-item-name">{{ row.itemName || row.examName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="受检宠物" width="140">
          <template #default="{ row }">
            <span>{{ row.petName }} ({{ row.species || '未知' }})</span>
          </template>
        </el-table-column>
        <el-table-column prop="ownerName" label="宠主姓名" width="120" />
        <el-table-column prop="doctorName" label="开立医生" width="120" />
        <el-table-column prop="status" label="报告状态" width="110">
          <template #default="{ row }">
            <el-tag :type="getExamStatusType(row.status)">
              {{ getExamStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="开单时间" width="160" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="!isReported(row.status)"
              type="primary"
              size="small"
              @click="openReportDrawer(row)"
            >
              录入/回填报告
            </el-button>
            <el-button
              v-else
              type="info"
              link
              size="small"
              @click="openReportDrawer(row)"
            >
              查看报告
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 报告回填与指标录入抽屉 -->
    <el-drawer
      v-model="showReportDrawer"
      title="检验报告录入与指标判异"
      size="640px"
      destroy-on-close
    >
      <div v-if="currentExam" class="report-drawer-content">
        <div class="exam-meta-card">
          <div class="meta-line">
            <span>受检项目：<b>{{ currentExam.itemName }}</b></span>
            <span>送检医生：{{ currentExam.doctorName }}</span>
          </div>
          <div class="meta-line">
            <span>受检宠物：{{ currentExam.petName }} ({{ currentExam.species }} / {{ currentExam.breed }})</span>
            <span>单号：{{ currentExam.orderNumber }}</span>
          </div>
        </div>

        <!-- 化验指标回填表 -->
        <div class="indicators-section">
          <h4>🧪 重点检测指标数据录入</h4>
          <el-table :data="indicatorList" size="small" border stripe>
            <el-table-column prop="name" label="指标名称" min-width="120" />
            <el-table-column prop="unit" label="单位" width="70" />
            <el-table-column prop="refRange" label="参考范围" width="110" />
            <el-table-column label="检测数值 *" min-width="110">
              <template #default="{ row }">
                <el-input
                  v-model="row.val"
                  size="small"
                  placeholder="数值"
                  @change="judgeAbnormal(row)"
                />
              </template>
            </el-table-column>
            <el-table-column label="判异" width="80" align="center">
              <template #default="{ row }">
                <span v-if="row.abnormal === 'HIGH'" class="abnormal-high">↑ 偏高</span>
                <span v-else-if="row.abnormal === 'LOW'" class="abnormal-low">↓ 偏低</span>
                <span v-else-if="row.abnormal === 'NORMAL'" class="abnormal-normal">正常</span>
                <span v-else class="text-secondary">-</span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 影像/报告单拍照上传 -->
        <div class="upload-section">
          <h4>📷 检验报告图 / 影像胶片上传</h4>
          <el-upload
            class="report-uploader"
            action="#"
            :http-request="handleUploadImage"
            :file-list="uploadedFiles"
            :limit="1"
            list-type="picture-card"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </div>

        <!-- 检验医师诊断小结 -->
        <div class="conclusion-section">
          <h4>🩺 检验小结与临床提示</h4>
          <el-input
            v-model="reportConclusion"
            type="textarea"
            :rows="3"
            placeholder="例如：白细胞总数及中性粒细胞轻度升高，提示急性细菌感染或炎症反应，建议结合临床对症消炎。"
          />
        </div>
      </div>

      <template #footer>
        <el-button @click="showReportDrawer = false">关闭</el-button>
        <el-button type="primary" :loading="savingReport" @click="submitReport">
          提交并发布报告
        </el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { listExamOrders, fillExamReport, uploadExamImage } from '@/api/exam'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const filterForm = reactive({
  status: '',
  keyword: ''
})

const examList = ref([])

const showReportDrawer = ref(false)
const savingReport = ref(false)
const currentExam = ref(null)
const reportConclusion = ref('')
const uploadedFiles = ref([])
const reportImageUrl = ref('')

const defaultIndicatorTemplates = () => [
  { name: '白细胞计数 (WBC)', unit: '10^9/L', refRange: '6.0 - 17.0', val: '', min: 6.0, max: 17.0, abnormal: '' },
  { name: '红细胞计数 (RBC)', unit: '10^12/L', refRange: '5.5 - 8.5', val: '', min: 5.5, max: 8.5, abnormal: '' },
  { name: '血小板计数 (PLT)', unit: '10^9/L', refRange: '175 - 500', val: '', min: 175, max: 500, abnormal: '' },
  { name: 'C反应蛋白 (CRP)', unit: 'mg/L', refRange: '0 - 10', val: '', min: 0, max: 10, abnormal: '' }
]

const indicatorList = ref(defaultIndicatorTemplates())

const judgeAbnormal = (row) => {
  const num = parseFloat(row.val)
  if (isNaN(num)) {
    row.abnormal = ''
    return
  }
  if (num > row.max) {
    row.abnormal = 'HIGH'
  } else if (num < row.min) {
    row.abnormal = 'LOW'
  } else {
    row.abnormal = 'NORMAL'
  }
}

const fetchExamList = async () => {
  loading.value = true
  try {
    const res = await listExamOrders(filterForm)
    examList.value = res?.records || (Array.isArray(res) ? res : [])
  } catch (e) {
    ElMessage.error(e?.message || '加载检验检查单失败')
    examList.value = []
  } finally {
    loading.value = false
  }
}

const resetFilters = () => {
  filterForm.status = ''
  filterForm.keyword = ''
  fetchExamList()
}

const isReported = (status) => status === 2 || status === 'REPORTED'

const getExamStatusType = (status) => {
  if (status === 'REPORTED' || status === 2) return 'success'
  if (status === 'EXECUTED') return 'primary'
  if (status === 'PAID') return 'warning'
  return 'info'
}

const getExamStatusLabel = (status) => {
  if (status === 'REPORTED' || status === 2) return '报告已出'
  if (status === 'EXECUTED') return '已采样/化验中'
  if (status === 'PAID') return '待化验/待回填'
  if (status === 'PENDING_PAY') return '待缴费'
  return status || '待回填'
}

const handleUploadImage = async ({ file, onSuccess, onError }) => {
  try {
    const url = await uploadExamImage(file)
    reportImageUrl.value = url
    ElMessage.success('报告影像上传成功')
    onSuccess(url)
  } catch (e) {
    ElMessage.error(e?.message || '上传检验影像失败')
    onError(e)
  }
}

const openReportDrawer = (exam) => {
  currentExam.value = exam
  reportConclusion.value = isReported(exam.status) ? (exam.resultSummary || exam.reportResult || '') : ''
  reportImageUrl.value = exam.reportImgUrl || ''
  uploadedFiles.value = reportImageUrl.value ? [{ name: '检验报告图', url: reportImageUrl.value }] : []
  indicatorList.value = Array.isArray(exam.indicators) && exam.indicators.length > 0
    ? exam.indicators
    : defaultIndicatorTemplates()
  showReportDrawer.value = true
}

const submitReport = async () => {
  if (!reportConclusion.value || !reportConclusion.value.trim()) {
    ElMessage.warning('请填写检验报告诊断结论')
    return
  }
  savingReport.value = true
  try {
    await fillExamReport(currentExam.value.id, {
      examOrderId: currentExam.value.id,
      resultSummary: reportConclusion.value.trim(),
      conclusion: reportConclusion.value.trim(),
      reportImgUrl: reportImageUrl.value || undefined,
      indicators: indicatorList.value
    })
    currentExam.value.status = 'REPORTED'
    currentExam.value.resultSummary = reportConclusion.value.trim()
    ElMessage.success('检验报告已成功发布！宠物主移动端与兽医端即刻可见')
    showReportDrawer.value = false
    await fetchExamList()
  } catch (e) {
    ElMessage.error(e?.message || '提交检验报告失败')
  } finally {
    savingReport.value = false
  }
}

onMounted(() => {
  fetchExamList()
})
</script>

<style scoped lang="scss">
.exam-item-name {
  font-weight: 600;
  color: #1e293b;
}

.report-drawer-content {
  display: flex;
  flex-direction: column;
  gap: 16px;

  .exam-meta-card {
    background-color: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 6px;
    padding: 12px 14px;
    font-size: 13px;

    .meta-line {
      display: flex;
      justify-content: space-between;
      margin-bottom: 6px;
      &:last-child {
        margin-bottom: 0;
      }
    }
  }

  h4 {
    margin: 0 0 10px 0;
    font-size: 14px;
    color: #1e293b;
  }
}

.abnormal-high {
  color: #dc2626;
  font-weight: 700;
}

.abnormal-low {
  color: #2563eb;
  font-weight: 700;
}

.abnormal-normal {
  color: #10b981;
}
</style>
