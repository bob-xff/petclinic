<template>
  <view class="record-page safe-bottom">
    <view v-if="!record" class="card" style="padding: 60rpx 32rpx; text-align: center;">
      <text style="display:block; font-size: 30rpx; font-weight: 600; color: #334155;">{{ loadError || '暂无已归档门诊电子病历' }}</text>
      <button class="btn-primary" style="margin-top: 28rpx;" @tap="quickBookRevisit">去预约门诊</button>
    </view>
    <template v-else>
    <!-- 顶部就诊基础信息卡片 -->
    <view class="hero-card">
      <view class="clinic-flag">小萌宠门诊 · 电子病历</view>
      <view class="visit-main-info">
        <view class="pet-block">
          <text class="pet-icon">{{ getSpeciesEmoji(record.petSpecies) }}</text>
          <view class="pet-text">
            <text class="p-name">{{ record.petName }}</text>
            <text class="p-breed">{{ record.petBreed || '已建档爱宠' }}</text>
          </view>
        </view>
        <view class="status-locked">
          <text class="lock-icon">🔒</text>
          <text class="lock-txt">病历已归档冻结 (不可篡改)</text>
        </view>
      </view>

      <view class="meta-grid">
        <view class="meta-item">
          <text class="k">主治兽医</text>
          <text class="v">{{ record.doctorName }} ({{ record.doctorTitle }})</text>
        </view>
        <view class="meta-item">
          <text class="k">就诊科室</text>
          <text class="v">{{ record.deptName }}</text>
        </view>
        <view class="meta-item">
          <text class="k">就诊日期</text>
          <text class="v">{{ record.visitDate }}</text>
        </view>
        <view class="meta-item">
          <text class="k">病历单号</text>
          <text class="v font-mono">{{ record.recordNo }}</text>
        </view>
      </view>
    </view>

    <!-- 1. 核心生命体征 (规则6: 体重必填，用于核算给药剂量) -->
    <view class="card vital-card">
      <view class="card-title">基础生命体征 (测定体况)</view>
      <view class="vitals-row">
        <view class="vital-item highlight">
          <text class="vital-val">{{ record.weight }} <text class="unit">kg</text></text>
          <text class="vital-lab">就诊测量体重</text>
        </view>
        <view class="vital-item">
          <text class="vital-val">{{ record.temperature }} <text class="unit">℃</text></text>
          <text class="vital-lab">体温 (肛温)</text>
        </view>
        <view class="vital-item">
          <text class="vital-val">{{ record.heartRate }} <text class="unit">bpm</text></text>
          <text class="vital-lab">心率 / 听诊</text>
        </view>
      </view>
    </view>

    <!-- 2. 主诉与体格检查 (规则6) -->
    <view class="card">
      <view class="card-title">主诉与体格检查</view>

      <view class="section-block">
        <text class="sub-label">【主诉及现病史】</text>
        <text class="content-p">{{ record.chiefComplaint }}</text>
      </view>

      <view class="section-block">
        <text class="sub-label">【体格检查与视诊触诊】</text>
        <text class="content-p">{{ record.physicalExam }}</text>
      </view>

      <view class="section-block diagnosis-block">
        <text class="sub-label">【诊断结论】</text>
        <view class="diag-tag-wrap">
          <text class="diag-tag">{{ record.diagnosis }}</text>
        </view>
      </view>
    </view>

    <!-- 3. 电子处方明细 (规则6: 处方必须关联明确诊断) -->
    <view class="card">
      <view class="card-title-row">
        <text class="card-title">门诊处方明细</text>
        <text class="presc-status" :class="record.prescStatus === 'PAID' || record.prescStatus === 'DISPENSED' ? 'paid' : 'unpaid'">
          {{ record.prescStatus === 'DISPENSED' ? '已缴费发药' : (record.prescStatus === 'PAID' ? '已缴费待领药' : (record.prescriptionItems.length ? '待缴费解锁' : '无处方用药')) }}
        </text>
      </view>

      <view v-if="record.prescriptionItems.length === 0" style="padding: 20rpx 0; text-align: center; color: #94A3B8; font-size: 24rpx;">
        <text>本次就诊暂未开具药品处方</text>
      </view>
      <view v-else class="presc-table">
        <view class="table-head">
          <text class="th name">药品名称及规格</text>
          <text class="th usage">用法频次</text>
          <text class="th qty">数量</text>
          <text class="th price">小计</text>
        </view>

        <view
          v-for="item in record.prescriptionItems"
          :key="item.id"
          class="table-row"
        >
          <view class="td name">
            <text class="drug-name">{{ item.drugName }}</text>
            <text class="drug-spec">{{ item.specification }}</text>
          </view>
          <text class="td usage">{{ item.usageMethod }}</text>
          <text class="td qty">{{ item.quantity }}{{ item.unit }}</text>
          <text class="td price">¥{{ item.subtotal }}</text>
        </view>
      </view>

      <view class="doctor-advice">
        <text class="advice-label">兽医嘱托 / 用药指导：</text>
        <text class="advice-content">{{ record.doctorAdvice }}</text>
      </view>
    </view>

    <!-- 4. 辅助化验检查申请与报告 -->
    <view class="card">
      <view class="card-title-row">
        <text class="card-title">检查化验报告</text>
        <text style="font-size: 24rpx; color: #0D7A6F; font-weight: 600;" @tap="goExamCenter">检验中心全部报告 ›</text>
      </view>

      <view v-if="!record.examOrders || record.examOrders.length === 0" style="padding: 18rpx 0; text-align: center; color: #94A3B8; font-size: 24rpx;">
        <text>本次就诊暂未开具实验室化验或影像检查单</text>
      </view>

      <view
        v-else
        v-for="exam in record.examOrders"
        :key="exam.id"
        class="exam-item-card"
      >
        <view class="exam-header">
          <text class="exam-name">{{ exam.itemName }}</text>
          <text class="exam-status" :class="exam.normStatus === 'reported' ? 'done' : 'executing'">
            {{ exam.normStatus === 'reported' ? '已出报告' : (exam.normStatus === 'executed' ? '检验中' : (exam.normStatus === 'pending_payment' ? '待缴费' : '待采样')) }}
          </text>
        </view>

        <view class="exam-summary" v-if="exam.conclusion">
          <text class="sum-text">检验判定结论：{{ exam.conclusion }}</text>
        </view>

        <view class="exam-results-grid" v-if="exam.indicators.length > 0">
          <view v-for="(v, idx) in exam.indicators" :key="idx" class="metric-row">
            <text class="m-key">{{ v.name || `指标#${idx + 1}` }}</text>
            <text class="m-val" :class="{ abnormal: v.isAbnormal }">{{ v.value }} {{ v.unit || '' }}</text>
            <text class="m-ref">参考区间: {{ v.refRange || '--' }}</text>
          </view>
        </view>

        <view v-if="exam.imageList.length > 0" style="display:flex; gap:12rpx; flex-wrap:wrap; margin-top:10rpx;">
          <image
            v-for="(img, iIdx) in exam.imageList"
            :key="iIdx"
            :src="img"
            mode="aspectFill"
            style="width:120rpx; height:120rpx; border-radius:8rpx; border:1rpx solid #E2E8F0;"
            @tap="previewExamImg(exam.imageList, iIdx)"
          />
        </view>
      </view>
    </view>

    <!-- 5. 兽医建议复诊计划 (规则9: 医生设复诊日期，到期提醒，需重新预约) -->
    <view class="card revisit-card" v-if="record.revisitDate">
      <view class="revisit-header">
        <text class="r-icon">🗓️</text>
        <text class="r-title">建议复诊计划</text>
      </view>
      <view class="revisit-body">
        <text class="r-date">建议复诊日期：<text class="highlight">{{ record.revisitDate }}</text></text>
        <text class="r-reason">复诊目的：{{ record.revisitReason || '复查血常规与肠胃黏膜恢复情况' }}</text>
        <text class="r-tip">注：复诊需重新在 H5 端预约对应医生号源，系统会在到期日前发送站内提醒。</text>
      </view>
      <button class="btn-primary btn-revisit" @tap="quickBookRevisit">
        立即预约该日复诊
      </button>
    </view>

    <!-- 6. 病历追加修改记录 (规则6: 提交后物理冻结不可改，只能追加 Addendum 日志) -->
    <view class="card addendum-card" v-if="record.addendumLogs && record.addendumLogs.length > 0">
      <view class="card-title">病历质控追加记录 (Addendum)</view>
      <view
        v-for="log in record.addendumLogs"
        :key="log.id"
        class="log-item"
      >
        <view class="log-head">
          <text class="log-doctor">{{ log.doctorName }} 追加于 {{ log.createTime }}</text>
          <text class="log-tag">审计留痕</text>
        </view>
        <text class="log-content">{{ log.content }}</text>
      </view>
    </view>
    </template>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import * as recordApi from '../../api/record'
import { getSpeciesEmoji, normalizeSpecies } from '../../utils/pet'

const userStore = useUserStore()
const recordId = ref(null)
const record = ref(null)
const loadError = ref('')

const parseVitalFromText = (text, regex) => {
  const m = String(text || '').match(regex)
  return m ? m[1] : '--'
}

const parseObjectIndicator = (key, rawVal) => {
  const text = String(rawVal ?? '').trim()
  const refMatch = text.match(/^(.*?)\s*[（(]\s*参考[:：]?\s*([^)）]+)[)）]$/)
  const valPart = refMatch ? refMatch[1].trim() : text
  const refPart = refMatch ? refMatch[2].trim() : ''
  let abnormal = false
  const numMatch = valPart.match(/^(-?\d+(?:\.\d+)?)/)
  const rangeMatch = refPart.match(/^(-?\d+(?:\.\d+)?)\s*[-~至]\s*(-?\d+(?:\.\d+)?)$/)
  if (numMatch && rangeMatch) {
    const num = parseFloat(numMatch[1])
    abnormal = num < parseFloat(rangeMatch[1]) || num > parseFloat(rangeMatch[2])
  }
  return { name: key, value: valPart, unit: '', refRange: refPart || '--', isAbnormal: abnormal }
}

const parseExamOrders = (orders) => {
  if (!Array.isArray(orders)) return []
  return orders.map(ex => {
    const st = String(ex.status || '').toLowerCase()
    const normStatus = (st === 'reported' || st === 'completed' || st === 'finished' || st === 'done' || st === '2')
      ? 'reported'
      : (st === 'executed' || st === '1' ? 'executed' : (st === 'pending_payment' ? 'pending_payment' : 'paid'))
    let indicators = []
    const trimmed = typeof ex.resultDetail === 'string' ? ex.resultDetail.trim() : ''
    if (trimmed.startsWith('[')) {
      try {
        const arr = JSON.parse(trimmed)
        if (Array.isArray(arr)) indicators = arr
      } catch {
        indicators = []
      }
    } else if (trimmed.startsWith('{')) {
      try {
        const obj = JSON.parse(trimmed)
        if (obj && typeof obj === 'object' && !Array.isArray(obj)) {
          indicators = Object.entries(obj).map(([k, v]) => parseObjectIndicator(k, v))
        }
      } catch {
        indicators = []
      }
    }
    const rawImg = ex.reportImageUrls || ex.reportImage || ''
    const imageList = typeof rawImg === 'string' ? rawImg.split(',').map(s => s.trim()).filter(Boolean) : []
    return {
      ...ex,
      itemName: ex.itemName || ex.examName || '化验检查',
      normStatus,
      conclusion: ex.resultSummary || ex.conclusion || '',
      indicators,
      imageList
    }
  })
}

const normalizeRecord = (raw) => {
  if (!raw) return null
  const physText = raw.physicalExam || ''
  const temp = raw.temperature ?? parseVitalFromText(physText, /(?:T|体温)[:：\s]*(\d+(?:\.\d+)?)/i)
  const hr = raw.heartRate ?? parseVitalFromText(physText, /(?:HR|心率)[:：\s]*(\d+)/i)
  return {
    id: raw.id,
    recordNo: raw.recordNo || `MR${raw.id}`,
    visitDate: raw.createTime || raw.visitDate || '--',
    petSpecies: normalizeSpecies(raw.petSpecies),
    petName: raw.petName || '就诊宠物',
    petBreed: raw.petBreed || '',
    doctorName: raw.doctorName || '接诊兽医',
    doctorTitle: raw.doctorTitle || '执业兽医师',
    deptName: raw.deptName || '小萌宠门诊',
    weight: raw.weightKg ?? raw.weight ?? '--',
    temperature: temp,
    heartRate: hr,
    chiefComplaint: raw.chiefComplaint || '--',
    physicalExam: raw.physicalExam || '--',
    diagnosis: raw.diagnosis || '--',
    prescStatus: String(raw.prescStatus || 'PAID').toUpperCase(),
    prescriptionItems: Array.isArray(raw.prescriptionItems) ? raw.prescriptionItems : [],
    doctorAdvice: raw.doctorAdvice || raw.medicalAdvice || raw.treatmentPlan || '遵医嘱按时用药与复诊',
    examOrders: parseExamOrders(raw.examOrders),
    revisitDate: raw.revisitDate || '',
    revisitReason: raw.revisitReason || '',
    addendumLogs: Array.isArray(raw.addendumLogs) ? raw.addendumLogs : (Array.isArray(raw.logs) ? raw.logs : [])
  }
}

onLoad((options) => {
  if (options && options.id) {
    recordId.value = options.id
  }
})

onMounted(async () => {
  if (!userStore.token) {
    loadError.value = '请先登录宠主账号查看电子病历'
    return
  }
  try {
    let targetId = recordId.value
    if (!targetId) {
      const list = await recordApi.getMyRecords({ pageNum: 1, pageSize: 1 })
      const records = list?.records || (Array.isArray(list) ? list : [])
      if (records.length > 0) {
        targetId = records[0].id
      }
    }
    if (!targetId) {
      record.value = null
      return
    }
    const res = await recordApi.getRecordDetail(targetId)
    record.value = normalizeRecord(res)
  } catch (e) {
    loadError.value = e?.message || '获取电子病历详情失败'
    uni.showToast({ title: loadError.value, icon: 'none' })
  }
})

function quickBookRevisit() {
  uni.switchTab({
    url: '/pages/appointment/appointment'
  })
}

function goExamCenter() {
  uni.navigateTo({
    url: '/pages/exam/list'
  })
}

function previewExamImg(urls, idx) {
  uni.previewImage({
    urls,
    current: urls[idx]
  })
}
</script>

<style lang="scss" scoped>
.record-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding: 24rpx;
}

.hero-card {
  background: linear-gradient(135deg, #2C3E50 0%, #34495E 100%);
  border-radius: $radius-xl;
  padding: 32rpx 28rpx;
  color: #ffffff;
  margin-bottom: 24rpx;
  box-shadow: $shadow-base;

  .clinic-flag {
    font-size: 20rpx;
    letter-spacing: 2rpx;
    color: rgba(255, 255, 255, 0.7);
    margin-bottom: 16rpx;
  }

  .visit-main-info {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 24rpx;

    .pet-block {
      display: flex;
      align-items: center;

      .pet-icon { font-size: 48rpx; margin-right: 14rpx; }
      .pet-text {
        .p-name { font-size: 32rpx; font-weight: bold; display: block; }
        .p-breed { font-size: 22rpx; opacity: 0.8; }
      }
    }

    .status-locked {
      background: rgba(255, 255, 255, 0.15);
      padding: 6rpx 16rpx;
      border-radius: $radius-round;
      display: flex;
      align-items: center;

      .lock-icon { font-size: 20rpx; margin-right: 6rpx; }
      .lock-txt { font-size: 20rpx; color: #FFF; }
    }
  }

  .meta-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 12rpx;
    background: rgba(0, 0, 0, 0.2);
    border-radius: $radius-base;
    padding: 16rpx 20rpx;

    .meta-item {
      font-size: 22rpx;
      .k { color: rgba(255, 255, 255, 0.6); margin-right: 8rpx; }
      .v { color: #ffffff; font-weight: 500; }
      .font-mono { font-family: monospace; }
    }
  }
}

.vital-card {
  .vitals-row {
    display: flex;
    justify-content: space-around;
    padding: 10rpx 0;

    .vital-item {
      display: flex;
      flex-direction: column;
      align-items: center;

      &.highlight {
        .vital-val { color: $primary; }
      }

      .vital-val {
        font-size: 40rpx;
        font-weight: bold;
        color: $text-main;
        margin-bottom: 4rpx;

        .unit { font-size: 24rpx; font-weight: normal; }
      }

      .vital-lab {
        font-size: 20rpx;
        color: $text-secondary;
      }
    }
  }
}

.card-title {
  font-size: 28rpx;
  font-weight: bold;
  color: $text-main;
  margin-bottom: 18rpx;
}

.card-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18rpx;

  .presc-status {
    font-size: 20rpx;
    padding: 2rpx 14rpx;
    border-radius: $radius-round;

    &.paid { background: #F6FFED; color: #52C41A; }
    &.unpaid { background: #FFFBE6; color: #FAAD14; }
  }
}

.section-block {
  margin-bottom: 18rpx;

  .sub-label {
    font-size: 24rpx;
    font-weight: bold;
    color: $text-secondary;
    display: block;
    margin-bottom: 6rpx;
  }

  .content-p {
    font-size: 26rpx;
    color: $text-regular;
    line-height: 1.5;
  }

  &.diagnosis-block {
    .diag-tag-wrap {
      margin-top: 8rpx;
      .diag-tag {
        background: #FFF5EB;
        color: $primary-dark;
        font-size: 26rpx;
        font-weight: bold;
        padding: 8rpx 18rpx;
        border-radius: $radius-base;
        display: inline-block;
        border: 1rpx solid #FFD4A3;
      }
    }
  }
}

/* 处方表格 */
.presc-table {
  background: #F9F9F9;
  border-radius: $radius-base;
  padding: 16rpx;
  margin-bottom: 16rpx;

  .table-head, .table-row {
    display: flex;
    align-items: center;
    font-size: 22rpx;
    padding: 10rpx 0;

    .name { width: 44%; }
    .usage { width: 30%; color: $text-secondary; }
    .qty { width: 12%; text-align: center; }
    .price { width: 14%; text-align: right; }
  }

  .table-head {
    font-weight: bold;
    color: $text-secondary;
    border-bottom: 1rpx solid #EAEAEA;
  }

  .table-row {
    border-bottom: 1rpx solid #F0F0F0;
    &:last-child { border-bottom: none; }

    .drug-name { font-size: 24rpx; font-weight: 600; color: $text-main; display: block; }
    .drug-spec { font-size: 20rpx; color: $text-placeholder; display: block; }
    .price { font-weight: bold; color: $primary-dark; }
  }
}

.doctor-advice {
  background: #FFFBE6;
  border-radius: $radius-base;
  padding: 16rpx;

  .advice-label { font-size: 22rpx; font-weight: bold; color: #D48806; display: block; margin-bottom: 4rpx; }
  .advice-content { font-size: 24rpx; color: #8C6B2D; line-height: 1.4; }
}

/* 化验报告 */
.exam-item-card {
  background: #F9F9F9;
  border-radius: $radius-base;
  padding: 20rpx;
  margin-bottom: 16rpx;

  .exam-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 10rpx;

    .exam-name { font-size: 26rpx; font-weight: bold; color: $text-main; }
    .exam-status {
      font-size: 20rpx;
      padding: 2rpx 10rpx;
      border-radius: $radius-sm;
      &.done { background: #E6F7FF; color: #1890FF; }
      &.executing { background: #FFFBE6; color: #FAAD14; }
    }
  }

  .exam-summary {
    font-size: 22rpx;
    color: $text-regular;
    margin-bottom: 12rpx;
  }

  .exam-results-grid {
    border-top: 1rpx solid #ECECEC;
    padding-top: 10rpx;

    .metric-row {
      display: flex;
      justify-content: space-between;
      font-size: 22rpx;
      padding: 6rpx 0;

      .m-key { color: $text-secondary; width: 45%; }
      .m-val { color: $text-main; font-weight: 500; width: 25%; &.abnormal { color: $danger; font-weight: bold; } }
      .m-ref { color: $text-placeholder; width: 30%; text-align: right; }
    }
  }
}

/* 复诊卡片 */
.revisit-card {
  background: #FFF9F2;
  border: 2rpx solid #FFE0C2;

  .revisit-header {
    display: flex;
    align-items: center;
    margin-bottom: 12rpx;
    .r-icon { font-size: 32rpx; margin-right: 10rpx; }
    .r-title { font-size: 28rpx; font-weight: bold; color: $primary-dark; }
  }

  .revisit-body {
    font-size: 24rpx;
    margin-bottom: 16rpx;
    line-height: 1.5;

    .r-date { color: $text-main; display: block; .highlight { color: $primary; font-weight: bold; } }
    .r-reason { color: $text-regular; display: block; margin: 4rpx 0; }
    .r-tip { font-size: 20rpx; color: $text-secondary; display: block; }
  }

  .btn-revisit {
    height: 68rpx;
    line-height: 68rpx;
    font-size: 24rpx;
  }
}

/* 追加审计记录 */
.addendum-card {
  .log-item {
    background: #F9F9F9;
    border-left: 6rpx solid #FAAD14;
    border-radius: $radius-sm;
    padding: 16rpx;
    margin-bottom: 12rpx;

    .log-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 8rpx;

      .log-doctor { font-size: 22rpx; font-weight: 600; color: $text-secondary; }
      .log-tag { font-size: 18rpx; background: #FFFBE6; color: #FAAD14; padding: 2rpx 8rpx; border-radius: $radius-xs; }
    }

    .log-content {
      font-size: 22rpx;
      color: $text-regular;
      line-height: 1.4;
    }
  }
}
</style>
