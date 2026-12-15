<template>
  <view class="exam-page safe-bottom">
    <!-- 未登录引导 -->
    <view v-if="!userStore.token" class="empty-card">
      <text class="empty-emoji">🧪</text>
      <text class="empty-title">登录后查看爱宠检验与化验报告</text>
      <text class="empty-sub">支持血常规、生化、影像及抗原快检结果在线查阅</text>
      <button class="btn-primary cta-btn" @tap="goLogin">立即登录宠主账号</button>
    </view>

    <template v-else>
      <!-- 顶部宠物筛选条 -->
      <view v-if="pets.length > 0" class="filter-bar">
        <view class="pet-chips">
          <view
            class="chip"
            :class="{ active: selectedPetId === null }"
            @tap="selectPet(null)"
          >
            <text>全部爱宠</text>
          </view>
          <view
            v-for="p in pets"
            :key="p.id"
            class="chip"
            :class="{ active: selectedPetId === p.id }"
            @tap="selectPet(p.id)"
          >
            <text>{{ getSpeciesEmoji(p.species) }} {{ p.name }}</text>
          </view>
        </view>
      </view>

      <!-- 状态筛选栏 -->
      <view class="status-tabs">
        <view
          v-for="tab in statusTabs"
          :key="tab.value"
          class="status-tab"
          :class="{ active: statusFilter === tab.value }"
          @tap="statusFilter = tab.value"
        >
          <text>{{ tab.label }}</text>
        </view>
      </view>

      <!-- 空状态 -->
      <view v-if="filteredExams.length === 0" class="empty-card">
        <text class="empty-emoji">🔬</text>
        <text class="empty-title">{{ loadError || '暂无对应的检验检查报告' }}</text>
        <text class="empty-sub">医生在诊中开立化验并由检验科回填后，将在此实时展示明细与影像</text>
        <button class="btn-primary cta-btn" @tap="goAppointment">预约门诊体检 / 化验</button>
      </view>

      <!-- 检验单卡片列表 -->
      <view v-else class="exam-list">
        <view v-for="exam in filteredExams" :key="exam.id" class="exam-card">
          <view class="exam-head">
            <view class="exam-title-wrap">
              <text class="exam-name">{{ exam.itemName || exam.examName }}</text>
              <text class="exam-no">单号 {{ exam.orderNumber || exam.orderNo }}</text>
            </view>
            <text class="status-pill" :class="exam.normStatus">
              {{ getStatusText(exam.normStatus) }}
            </text>
          </view>

          <view class="meta-line">
            <text>{{ getSpeciesEmoji(exam.species) }} {{ exam.petName || '就诊宠物' }}</text>
            <text class="dot">·</text>
            <text>开单医生：{{ exam.doctorName || '接诊兽医' }}</text>
          </view>

          <!-- 检验文字诊断结论 -->
          <view v-if="exam.resultSummary" class="summary-box">
            <text class="summary-label">检验判定结论</text>
            <text class="summary-text">{{ exam.resultSummary }}</text>
          </view>

          <!-- 结构化指标明细 -->
          <view v-if="exam.parsedIndicators.length > 0" class="indicators-grid">
            <view
              v-for="(ind, idx) in exam.parsedIndicators"
              :key="idx"
              class="indicator-row"
            >
              <text class="ind-name">{{ ind.name || ind.item || `指标#${idx + 1}` }}</text>
              <text class="ind-val" :class="{ abnormal: isIndicatorAbnormal(ind) }">
                {{ ind.value ?? ind.result ?? '--' }} {{ ind.unit || '' }}
              </text>
              <text class="ind-ref">{{ ind.refRange || ind.reference || '' }}</text>
            </view>
          </view>

          <!-- 纯文本详情说明 -->
          <view v-else-if="exam.resultDetail && !exam.resultDetail.trim().startsWith('[') && !exam.resultDetail.trim().startsWith('{')" class="detail-note">
            <text>{{ exam.resultDetail }}</text>
          </view>

          <!-- 报告影像附件预览 -->
          <view v-if="exam.imageList.length > 0" class="image-gallery">
            <image
              v-for="(imgUrl, iIdx) in exam.imageList"
              :key="iIdx"
              :src="imgUrl"
              mode="aspectFill"
              class="report-thumb"
              @tap="previewImage(exam.imageList, iIdx)"
            />
          </view>

          <!-- 底部操作与时间 -->
          <view class="exam-foot">
            <text class="time-text">
              {{ exam.reportTime ? `出报告: ${exam.reportTime}` : (exam.executeTime ? `采检: ${exam.executeTime}` : `开单: ${exam.createTime || '--'}`) }}
            </text>
            <button
              v-if="exam.normStatus === 'pending_payment'"
              class="pay-mini-btn"
              @tap="goPay"
            >
              去结算解锁 ›
            </button>
          </view>
        </view>
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import * as examApi from '../../api/exam'
import { getSpeciesEmoji } from '../../utils/pet'

const userStore = useUserStore()
const pets = computed(() => userStore.petList || [])
const selectedPetId = ref(null)
const statusFilter = ref('all')
const exams = ref([])
const loadError = ref('')

const statusTabs = [
  { value: 'all', label: '全部项目' },
  { value: 'reported', label: '已出报告' },
  { value: 'in_progress', label: '待检·化验中' },
  { value: 'pending_payment', label: '待缴费' }
]

const parseObjectEntry = (key, rawVal) => {
  const text = String(rawVal ?? '').trim()
  const refMatch = text.match(/^(.*?)\s*[（(]\s*参考[:：]?\s*([^)）]+)[)）]$/)
  const valPart = refMatch ? refMatch[1].trim() : text
  const refPart = refMatch ? refMatch[2].trim() : ''
  let abnormal = false
  const numMatch = valPart.match(/^(-?\d+(?:\.\d+)?)/)
  const rangeMatch = refPart.match(/^(-?\d+(?:\.\d+)?)\s*[-~至]\s*(-?\d+(?:\.\d+)?)$/)
  if (numMatch && rangeMatch) {
    const num = parseFloat(numMatch[1])
    const low = parseFloat(rangeMatch[1])
    const high = parseFloat(rangeMatch[2])
    abnormal = num < low || num > high
  }
  return { name: key, value: valPart, unit: '', refRange: refPart ? `参考: ${refPart}` : '', isAbnormal: abnormal }
}

const parseIndicators = (rawDetail) => {
  if (!rawDetail || typeof rawDetail !== 'string') return []
  const trimmed = rawDetail.trim()
  if (trimmed.startsWith('[')) {
    try {
      const parsed = JSON.parse(trimmed)
      return Array.isArray(parsed) ? parsed : []
    } catch {
      return []
    }
  }
  if (trimmed.startsWith('{')) {
    try {
      const obj = JSON.parse(trimmed)
      if (obj && typeof obj === 'object' && !Array.isArray(obj)) {
        return Object.entries(obj).map(([k, v]) => parseObjectEntry(k, v))
      }
    } catch {
      return []
    }
  }
  return []
}

const parseImages = (rawImg) => {
  if (!rawImg || typeof rawImg !== 'string') return []
  return rawImg.split(',').map(s => s.trim()).filter(Boolean)
}

const normalizeStatus = (raw) => {
  const s = String(raw || '').trim().toLowerCase()
  if (s === 'reported' || s === 'completed' || s === 'finished' || s === 'done' || s === '2') return 'reported'
  if (s === 'executed' || s === '1') return 'executed'
  if (s === 'paid') return 'paid'
  if (s === 'pending_payment' || s === 'pending_pay' || s === '0') return 'pending_payment'
  if (s === 'cancelled') return 'cancelled'
  return s || 'paid'
}

const normalizedExams = computed(() => {
  return exams.value.map(item => ({
    ...item,
    normStatus: normalizeStatus(item.status),
    parsedIndicators: parseIndicators(item.resultDetail),
    imageList: parseImages(item.reportImageUrls || item.reportImage)
  }))
})

const filteredExams = computed(() => {
  return normalizedExams.value.filter(item => {
    if (statusFilter.value === 'all') return true
    if (statusFilter.value === 'in_progress') {
      return item.normStatus === 'paid' || item.normStatus === 'executed'
    }
    return item.normStatus === statusFilter.value
  })
})

const getStatusText = (st) => {
  if (st === 'reported') return '已出报告'
  if (st === 'executed') return '化验分析中'
  if (st === 'paid') return '已缴费待检'
  if (st === 'pending_payment') return '待缴费解锁'
  if (st === 'cancelled') return '已取消'
  return '检验中'
}

const isIndicatorAbnormal = (ind) => {
  if (ind.isAbnormal || ind.abnormal) return true
  const flag = String(ind.flag || ind.status || '').toUpperCase()
  return flag === 'H' || flag === 'L' || flag === 'HIGH' || flag === 'LOW' || flag === 'ABNORMAL'
}

onShow(async () => {
  if (!userStore.token) {
    exams.value = []
    return
  }
  await loadData()
})

async function loadData() {
  loadError.value = ''
  try {
    if (userStore.petList.length === 0) {
      await userStore.fetchPets().catch(() => [])
    }
    const params = selectedPetId.value ? { petId: selectedPetId.value } : {}
    const res = await examApi.getMyExams(params)
    exams.value = Array.isArray(res) ? res : (res?.records || [])
  } catch (e) {
    loadError.value = e?.message || '获取检验报告列表失败'
    exams.value = []
  }
}

function selectPet(petId) {
  selectedPetId.value = petId
  loadData()
}

function previewImage(urls, idx) {
  uni.previewImage({
    urls,
    current: urls[idx]
  })
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

function goAppointment() {
  uni.switchTab({ url: '/pages/appointment/appointment' })
}

function goPay() {
  uni.navigateTo({ url: '/pages/bill/pay' })
}
</script>

<style lang="scss" scoped>
.exam-page {
  min-height: 100dvh;
  background-color: #F4F6F3;
  padding: 14px 12px calc(32px + env(safe-area-inset-bottom));
  box-sizing: border-box;
}

.filter-bar {
  margin-bottom: 10px;

  .pet-chips {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;

    .chip {
      padding: 6px 12px;
      border-radius: 999px;
      background: #FFFFFF;
      border: 1px solid #E2E8F0;
      font-size: 12.5px;
      color: #475569;
      font-weight: 600;
      white-space: nowrap;
      flex-shrink: 0;

      &.active {
        background: #0D7A6F;
        border-color: #0D7A6F;
        color: #FFFFFF;
      }
    }
  }
}

.status-tabs {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 6px;
  padding: 4px;
  background: #E2E8F0;
  border-radius: 11px;
  margin-bottom: 14px;

  .status-tab {
    height: 32px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 12px;
    font-weight: 600;
    color: #475569;

    &.active {
      background: #FFFFFF;
      color: #0D7A6F;
      font-weight: 700;
      box-shadow: 0 2px 6px rgba(15, 23, 42, 0.08);
    }
  }
}

.empty-card {
  background: #FFFFFF;
  border-radius: 16px;
  padding: 40px 20px;
  text-align: center;
  border: 1px solid rgba(15, 23, 42, 0.06);

  .empty-emoji {
    display: block;
    font-size: 40px;
    margin-bottom: 10px;
  }

  .empty-title {
    display: block;
    font-size: 15px;
    font-weight: 700;
    color: #0F172A;
    margin-bottom: 6px;
  }

  .empty-sub {
    display: block;
    font-size: 12px;
    color: #64748B;
    line-height: 1.5;
    margin-bottom: 18px;
  }

  .cta-btn {
    background: #0D7A6F;
    color: #FFFFFF;
    font-size: 13.5px;
    font-weight: 600;
    border-radius: 999px;
    padding: 0 24px;
    height: 38px;
    line-height: 38px;
    display: inline-block;
  }
}

.exam-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.exam-card {
  background: #FFFFFF;
  border-radius: 16px;
  padding: 14px;
  border: 1px solid rgba(15, 23, 42, 0.06);
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.04);

  .exam-head {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 8px;
    margin-bottom: 8px;

    .exam-title-wrap {
      display: flex;
      flex-direction: column;
      gap: 2px;

      .exam-name {
        font-size: 15px;
        font-weight: 800;
        color: #0F172A;
      }

      .exam-no {
        font-size: 11px;
        color: #94A3B8;
        font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      }
    }

    .status-pill {
      font-size: 11px;
      font-weight: 700;
      padding: 3px 9px;
      border-radius: 999px;
      flex-shrink: 0;

      &.reported { background: #ECFDF5; color: #059669; }
      &.executed { background: #EFF6FF; color: #2563EB; }
      &.paid { background: #E6F4F1; color: #0D7A6F; }
      &.pending_payment { background: #FEF3C7; color: #D97706; }
      &.cancelled { background: #F1F5F9; color: #64748B; }
    }
  }

  .meta-line {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: #475569;
    margin-bottom: 10px;

    .dot { color: #CBD5E1; }
  }

  .summary-box {
    background: #F0FDFA;
    border: 1px solid #CCFBF1;
    border-radius: 10px;
    padding: 9px 11px;
    margin-bottom: 10px;

    .summary-label {
      display: block;
      font-size: 11px;
      font-weight: 700;
      color: #0D7A6F;
      margin-bottom: 2px;
    }

    .summary-text {
      font-size: 13px;
      color: #0F172A;
      line-height: 1.5;
    }
  }

  .indicators-grid {
    background: #F8FAFC;
    border-radius: 10px;
    padding: 8px 10px;
    margin-bottom: 10px;

    .indicator-row {
      display: grid;
      grid-template-columns: 1.2fr 1fr 1fr;
      gap: 6px;
      padding: 5px 0;
      border-bottom: 1px dashed #E2E8F0;
      font-size: 12px;

      &:last-child { border-bottom: none; }

      .ind-name { color: #334155; font-weight: 600; }
      .ind-val {
        color: #0F172A;
        font-weight: 700;

        &.abnormal { color: #DC2626; }
      }
      .ind-ref { color: #64748B; font-size: 11px; text-align: right; }
    }
  }

  .detail-note {
    font-size: 12px;
    color: #475569;
    background: #F8FAFC;
    border-radius: 8px;
    padding: 8px 10px;
    margin-bottom: 10px;
  }

  .image-gallery {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    margin-bottom: 10px;

    .report-thumb {
      width: 78px;
      height: 78px;
      border-radius: 8px;
      border: 1px solid #E2E8F0;
    }
  }

  .exam-foot {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-top: 8px;
    border-top: 1px solid #F1F5F9;

    .time-text {
      font-size: 11px;
      color: #94A3B8;
    }

    .pay-mini-btn {
      margin: 0;
      padding: 0 12px;
      height: 26px;
      line-height: 26px;
      border-radius: 999px;
      background: #D97706;
      color: #FFFFFF;
      font-size: 11.5px;
      font-weight: 600;
    }
  }
}
</style>
