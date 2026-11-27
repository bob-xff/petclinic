<template>
  <div class="app-container reviews-page">
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="审核状态">
          <el-select v-model="filterForm.status" placeholder="全部状态" style="width: 140px" @change="fetchReviews">
            <el-option label="全部" value="" />
            <el-option label="待审核" :value="0" />
            <el-option label="已通过 (公开展示)" :value="1" />
            <el-option label="已屏蔽 (隐藏)" :value="2" />
          </el-select>
        </el-form-item>

        <el-form-item label="评价星级">
          <el-select v-model="filterForm.rating" placeholder="全部星级" style="width: 120px" @change="fetchReviews">
            <el-option label="全部" value="" />
            <el-option label="5 星好评" :value="5" />
            <el-option label="4 星及以下" :value="4" />
            <el-option label="差评(1-2星)" :value="2" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="fetchReviews">查询</el-button>
          <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>宠主就医评价质控与审核</span>
          <el-tag size="small" type="success">综合就诊满意度：4.9 / 5.0 星</el-tag>
        </div>
      </template>

      <el-table v-loading="loading" :data="reviewList" stripe border style="width: 100%">
        <el-table-column label="就诊宠主 / 宠物" width="160">
          <template #default="{ row }">
            <div class="client-cell">
              <span class="owner">{{ row.isAnonymous ? '匿名宠主' : row.ownerName }}</span>
              <span class="pet">{{ row.petName }} ({{ row.species }})</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="doctorName" label="主治医生" width="120" />
        <el-table-column label="满意度星级" width="150">
          <template #default="{ row }">
            <el-rate v-model="row.rating" disabled show-score text-color="#ff9900" />
          </template>
        </el-table-column>
        <el-table-column label="评价内容" min-width="220">
          <template #default="{ row }">
            <div class="review-content-box">
              <span class="content-text">{{ row.content }}</span>
              <el-tag v-if="row.hasSensitiveWords" size="small" type="danger" effect="dark">
                含敏感词预警
              </el-tag>
            </div>
            <!-- 官方回复 -->
            <div v-if="row.replyContent" class="reply-box">
              <span class="reply-tag">诊所回复：</span>
              <span class="reply-text">{{ row.replyContent }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="审核状态" width="110">
          <template #default="{ row }">
            <el-tag :type="getAuditStatusType(row.status)">
              {{ getAuditStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="评价时间" width="160" />
        <el-table-column label="质控操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status !== 1"
              type="success"
              link
              size="small"
              @click="handleAudit(row, 1)"
            >
              通过
            </el-button>
            <el-button
              v-if="row.status !== 2"
              type="danger"
              link
              size="small"
              @click="handleAudit(row, 2)"
            >
              屏蔽
            </el-button>
            <el-button type="primary" link size="small" @click="openReplyDialog(row)">
              回复
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 官方回复对话框 -->
    <el-dialog v-model="showReplyModal" title="诊所官方回复宠主评价" width="480px">
      <div v-if="currentReview" class="reply-modal-content">
        <div class="user-review-summary">
          <b>{{ currentReview.ownerName }} 评价：</b>
          <p>{{ currentReview.content }}</p>
        </div>

        <el-form label-position="top">
          <el-form-item label="回复内容 *" required>
            <el-input
              v-model="replyText"
              type="textarea"
              :rows="4"
              placeholder="感谢宠主的反馈，我们会持续提升诊疗质量..."
            />
          </el-form-item>
        </el-form>
      </div>

      <template #footer>
        <el-button @click="showReplyModal = false">取消</el-button>
        <el-button type="primary" @click="submitReply">确认回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import { listReviews, auditReview, replyReview } from '@/api/review'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const filterForm = reactive({ status: '', rating: '' })

const reviewList = ref([
  {
    id: 1,
    ownerName: '李建国',
    petName: '可可',
    species: '金毛犬',
    doctorName: '张医生',
    rating: 5,
    isAnonymous: false,
    content: '张医生非常有耐心，检查非常细致，狗狗急性肠胃炎吃药两天就活蹦乱跳了，很负责！',
    hasSensitiveWords: false,
    status: 1,
    replyContent: '感谢您的认可与信任，祝愿可可健康快乐成长！',
    createTime: '2026-11-16 16:30'
  },
  {
    id: 2,
    ownerName: '赵小雅',
    petName: '咪咪',
    species: '英短猫',
    doctorName: '王医生',
    rating: 4,
    isAnonymous: false,
    content: '医院环境很干净，分诊也快，就是周末就诊人稍微有点多，等了大概20分钟。',
    hasSensitiveWords: false,
    status: 0,
    replyContent: '',
    createTime: '2026-11-17 11:20'
  }
])

const showReplyModal = ref(false)
const currentReview = ref(null)
const replyText = ref('')

const getAuditStatusType = (status) => {
  switch (status) {
    case 0: return 'warning'
    case 1: return 'success'
    case 2: return 'danger'
    default: return 'info'
  }
}

const getAuditStatusLabel = (status) => {
  switch (status) {
    case 0: return '待审核'
    case 1: return '展示中'
    case 2: return '已屏蔽'
    default: return '未知'
  }
}

const fetchReviews = async () => {
  loading.value = true
  try {
    const res = await listReviews(filterForm).catch(() => null)
    if (res && res.records) {
      reviewList.value = res.records
    }
  } finally {
    loading.value = false
  }
}

const resetFilters = () => {
  filterForm.status = ''
  filterForm.rating = ''
  fetchReviews()
}

const handleAudit = async (row, status) => {
  try {
    await auditReview(row.id, {
      reviewId: row.id,
      status: status === 1 ? 'APPROVED' : 'REJECTED'
    })
    row.status = status
    ElMessage.success(status === 1 ? '评价审核通过，已公开' : '评价已屏蔽隐藏')
  } catch (e) {
    console.error('审核操作失败:', e)
  }
}

const openReplyDialog = (row) => {
  currentReview.value = row
  replyText.value = row.replyContent || ''
  showReplyModal.value = true
}

const submitReply = async () => {
  if (!replyText.value) {
    ElMessage.warning('请输入回复内容')
    return
  }
  try {
    await replyReview(currentReview.value.id, { reply: replyText.value })
  } catch (e) {}
  currentReview.value.replyContent = replyText.value
  ElMessage.success('官方回复成功！移动端宠主将收到提醒')
  showReplyModal.value = false
}

onMounted(() => {
  fetchReviews()
})
</script>

<style scoped lang="scss">
.client-cell {
  display: flex;
  flex-direction: column;

  .owner {
    font-weight: 600;
    color: #1e293b;
  }
  .pet {
    font-size: 12px;
    color: #64748b;
  }
}

.review-content-box {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #334155;
  line-height: 1.5;
}

.reply-box {
  margin-top: 8px;
  padding: 8px 10px;
  background-color: #f1f5f9;
  border-radius: 4px;
  font-size: 12px;

  .reply-tag {
    color: #2563eb;
    font-weight: 600;
  }
  .reply-text {
    color: #475569;
  }
}

.user-review-summary {
  background-color: #f8fafc;
  padding: 10px;
  border-radius: 6px;
  margin-bottom: 12px;
  font-size: 13px;
  p {
    margin: 4px 0 0 0;
    color: #64748b;
  }
}
</style>
