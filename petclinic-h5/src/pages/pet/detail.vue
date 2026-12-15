<template>
  <view class="pet-detail-page safe-bottom">
    <view v-if="!pet" class="card" style="padding: 60rpx 32rpx; text-align: center;">
      <text style="display:block; font-size: 30rpx; font-weight: 600; color: #334155;">{{ loadError || '未找到对应宠物档案' }}</text>
    </view>
    <template v-else>
    <!-- 顶部宠物档案头部 -->
    <view class="pet-hero">
      <view class="hero-main">
        <view class="avatar-box">
          <text class="avatar-emoji">{{ getSpeciesEmoji(pet.species) }}</text>
        </view>
        <view class="hero-info">
          <view class="name-row">
            <text class="name">{{ pet.name }}</text>
            <text class="gender-symbol" :class="pet.gender === '公' ? 'male' : 'female'">
              {{ pet.gender === '公' ? '♂' : '♀' }}
            </text>
            <text class="neutered-tag">{{ pet.isNeutered ? '已绝育' : '未绝育' }}</text>
          </view>
          <text class="breed-text">{{ pet.breed }} · {{ pet.age || '已建档' }}</text>
          <view class="hero-badges">
            <text class="badge-chip">最新体重: {{ pet.weight }} kg</text>
          </view>
        </view>
      </view>

      <!-- 过敏与特别注意 -->
      <view class="allergy-strip" v-if="hasAllergy(pet.allergyHistory)">
        <text class="alert-icon">⚠️</text>
        <text class="alert-text">过敏史 / 注意：{{ pet.allergyHistory }}</text>
      </view>
    </view>

    <!-- 选项卡切换 -->
    <view class="tabs-bar">
      <view
        class="tab-btn"
        :class="{ active: currentTab === 'weight' }"
        @tap="currentTab = 'weight'"
      >
        <text class="tab-label">📈 体重成长曲线</text>
      </view>
      <view
        class="tab-btn"
        :class="{ active: currentTab === 'timeline' }"
        @tap="currentTab = 'timeline'"
      >
        <text class="tab-label">📋 全生命时间线</text>
      </view>
      <view
        class="tab-btn"
        :class="{ active: currentTab === 'info' }"
        @tap="currentTab = 'info'"
      >
        <text class="tab-label">🐾 基本体况信息</text>
      </view>
    </view>

    <!-- 1. 体重曲线 Tab (Canvas 绘制) -->
    <view v-show="currentTab === 'weight'" class="tab-panel">
      <view class="card weight-card">
        <view class="card-header-bar">
          <text class="card-title">历次称重变化趋势</text>
          <text class="card-sub">体重用于校准用药安全剂量</text>
        </view>

        <!-- Canvas 体重折线图 -->
        <view class="canvas-wrap">
          <canvas canvas-id="weightCanvas" id="weightCanvas" class="weight-canvas"></canvas>
        </view>

        <!-- 称重记录表格 -->
        <view class="weight-history-list">
          <view class="table-header">
            <text class="th col-date">记录日期</text>
            <text class="th col-weight">测得体重 (kg)</text>
            <text class="th col-source">就诊/记录类型</text>
          </view>
          <view
            v-for="(w, idx) in weightLogs"
            :key="idx"
            class="table-row"
          >
            <text class="td col-date">{{ w.date }}</text>
            <text class="td col-weight highlight">{{ w.weight }} kg</text>
            <text class="td col-source">{{ w.source }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 2. 全生命就诊与免疫时间线 Tab -->
    <view v-show="currentTab === 'timeline'" class="tab-panel">
      <view class="card">
        <view class="card-header-bar">
          <text class="card-title">爱宠诊疗与健康履历</text>
          <text class="card-sub">门诊、疫苗、驱虫全程留痕</text>
        </view>

        <RecordTimeline :records="timelineRecords" @select="handleTimelineSelect" />
      </view>
    </view>

    <!-- 3. 基本档案详细信息 Tab -->
    <view v-show="currentTab === 'info'" class="tab-panel">
      <view class="card info-card">
        <view class="card-title">档案详情</view>
        <view class="info-row">
          <text class="label">电子芯片号</text>
          <text class="val">{{ pet.chipNo || '900215003482109' }}</text>
        </view>
        <view class="info-row">
          <text class="label">出生日期</text>
          <text class="val">{{ pet.birthDate || '2025-08-10' }}</text>
        </view>
        <view class="info-row">
          <text class="label">毛色特征</text>
          <text class="val">{{ pet.color || '蓝白双色、白手套' }}</text>
        </view>
        <view class="info-row">
          <text class="label">建档时间</text>
          <text class="val">{{ pet.createTime || '--' }}</text>
        </view>
        <view class="info-row">
          <text class="label">就诊动态记录</text>
          <text class="val highlight">{{ visitCount }} 次</text>
        </view>
        <view class="info-row">
          <text class="label">疫苗接种记录</text>
          <text class="val highlight">{{ vaccineCount }} 剂次</text>
        </view>
      </view>
    </view>

    <!-- 快捷预约挂号浮动入口 -->
    <view class="bottom-bar">
      <button class="btn-primary flex-1" @tap="quickAppoint">
        为 {{ pet.name }} 预约门诊挂号
      </button>
    </view>
    </template>
  </view>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import RecordTimeline from '../../components/RecordTimeline.vue'
import * as petApi from '../../api/pet'
import { getSpeciesEmoji, normalizeSpecies, normalizeGender, hasAllergy } from '../../utils/pet'

const userStore = useUserStore()
const petId = ref(null)
const currentTab = ref('weight')
const pet = ref(null)
const weightLogs = ref([])
const timelineRecords = ref([])
const loadError = ref('')

const visitCount = computed(() => timelineRecords.value.filter(t => t.type === 'visit').length)
const vaccineCount = computed(() => timelineRecords.value.filter(t => t.type === 'vaccine').length)

onLoad((options) => {
  if (options && options.id) {
    petId.value = options.id
  }
})

onMounted(async () => {
  if (!userStore.token) {
    loadError.value = '请先登录宠主账号查看宠物档案'
    return
  }
  try {
    let targetId = petId.value
    if (!targetId) {
      if (userStore.petList.length === 0) {
        await userStore.fetchPets().catch(() => [])
      }
      targetId = userStore.currentPet?.id || userStore.petList[0]?.id
    }
    if (!targetId) {
      loadError.value = '暂无宠物档案，请先在宠物列表添加爱宠'
      return
    }
    const [detail, timeline] = await Promise.all([
      petApi.getPetDetail(targetId),
      petApi.getPetWeightHistory(targetId).catch(() => [])
    ])
    if (detail) {
      pet.value = {
        ...detail,
        species: normalizeSpecies(detail.species),
        gender: normalizeGender(detail.gender)
      }
    }
    const items = Array.isArray(timeline) ? timeline : (timeline?.records || [])
    timelineRecords.value = items.map((t, idx) => ({
      id: t.id || idx + 1,
      type: t.type || (t.vaccineName ? 'vaccine' : 'visit'),
      date: t.date || t.createTime || '--',
      title: t.title || t.diagnosis || t.vaccineName || '门诊记录',
      doctorName: t.doctorName || '接诊兽医',
      weight: t.weight,
      summary: t.summary || t.chiefComplaint || t.advice || '',
      recordId: t.recordId || t.id
    }))
    const weights = timelineRecords.value
      .filter(t => t.weight && !isNaN(Number(t.weight)))
      .map(t => ({ date: String(t.date).slice(0, 10), weight: Number(t.weight), source: t.title }))
    if (weights.length === 0 && pet.value?.weight) {
      weights.push({ date: String(pet.value.createTime || '当前建档').slice(0, 10), weight: Number(pet.value.weight), source: '建档体重' })
    }
    weightLogs.value = weights
  } catch (e) {
    loadError.value = e?.message || '获取宠物档案详情失败'
    uni.showToast({ title: loadError.value, icon: 'none' })
  }

  nextTick(() => {
    drawWeightChart()
  })
})

watch(currentTab, (val) => {
  if (val === 'weight') {
    nextTick(() => {
      drawWeightChart()
    })
  }
})

/**
 * 原生 HTML5 / uni-app Canvas 绘制体重折线图
 */
function drawWeightChart() {
  if (!weightLogs.value || weightLogs.value.length === 0) return
  const ctx = uni.createCanvasContext('weightCanvas')
  const width = 340
  const height = 180
  const paddingLeft = 42
  const paddingRight = 20
  const paddingTop = 25
  const paddingBottom = 30

  const plotWidth = width - paddingLeft - paddingRight
  const plotHeight = height - paddingTop - paddingBottom

  const weights = weightLogs.value.map(w => w.weight)
  const minW = Math.min(...weights) - 0.5
  const maxW = Math.max(...weights) + 0.5

  ctx.clearRect(0, 0, width, height)

  ctx.setStrokeStyle('#F0F0F0')
  ctx.setLineWidth(1)
  for (let i = 0; i <= 3; i++) {
    const y = paddingTop + (plotHeight / 3) * i
    ctx.beginPath()
    ctx.moveTo(paddingLeft, y)
    ctx.lineTo(width - paddingRight, y)
    ctx.stroke()

    const val = (maxW - ((maxW - minW) / 3) * i).toFixed(1)
    ctx.setFontSize(10)
    ctx.setFillStyle('#8C8C8C')
    ctx.fillText(`${val}kg`, 4, y + 3)
  }

  const count = weightLogs.value.length
  const points = weightLogs.value.map((w, idx) => {
    const x = count === 1
      ? paddingLeft + plotWidth / 2
      : paddingLeft + (plotWidth / (count - 1)) * idx
    const y = paddingTop + plotHeight - ((w.weight - minW) / Math.max(0.1, maxW - minW)) * plotHeight
    return { x, y, weight: w.weight, date: String(w.date).slice(5) }
  })

  if (points.length > 1) {
    ctx.beginPath()
    ctx.moveTo(points[0].x, points[0].y)
    for (let i = 1; i < points.length; i++) {
      ctx.lineTo(points[i].x, points[i].y)
    }
    ctx.lineTo(points[points.length - 1].x, paddingTop + plotHeight)
    ctx.lineTo(points[0].x, paddingTop + plotHeight)
    ctx.closePath()
    ctx.setFillStyle('rgba(255, 154, 60, 0.15)')
    ctx.fill()

    ctx.beginPath()
    ctx.moveTo(points[0].x, points[0].y)
    for (let i = 1; i < points.length; i++) {
      ctx.lineTo(points[i].x, points[i].y)
    }
    ctx.setStrokeStyle('#FF9A3C')
    ctx.setLineWidth(3)
    ctx.stroke()
  }

  points.forEach((p) => {
    ctx.beginPath()
    ctx.arc(p.x, p.y, 4, 0, Math.PI * 2)
    ctx.setFillStyle('#FFFFFF')
    ctx.fill()
    ctx.setStrokeStyle('#FF9A3C')
    ctx.setLineWidth(2)
    ctx.stroke()

    ctx.setFontSize(10)
    ctx.setFillStyle('#E68225')
    ctx.fillText(`${p.weight}kg`, p.x - 14, p.y - 8)

    ctx.setFontSize(9)
    ctx.setFillStyle('#8C8C8C')
    ctx.fillText(p.date, p.x - 10, paddingTop + plotHeight + 16)
  })

  ctx.draw()
}

function handleTimelineSelect(item) {
  if (item.type === 'visit' || item.recordId) {
    uni.navigateTo({
      url: `/pages/record/detail?id=${item.recordId || item.id}`
    })
  }
}

function quickAppoint() {
  userStore.setCurrentPet(pet.value)
  uni.switchTab({
    url: '/pages/appointment/appointment'
  })
}
</script>

<style lang="scss" scoped>
.pet-detail-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding-bottom: 140rpx;
}

.pet-hero {
  background: $primary-gradient;
  padding: 36rpx 32rpx;
  color: #ffffff;
  border-bottom-left-radius: 36rpx;
  border-bottom-right-radius: 36rpx;

  .hero-main {
    display: flex;
    align-items: center;

    .avatar-box {
      width: 120rpx;
      height: 120rpx;
      border-radius: 60rpx;
      background: #FFFFFF;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 24rpx;
      box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.1);

      .avatar-emoji { font-size: 64rpx; }
    }

    .hero-info {
      flex: 1;

      .name-row {
        display: flex;
        align-items: center;
        margin-bottom: 8rpx;

        .name {
          font-size: 36rpx;
          font-weight: bold;
          margin-right: 12rpx;
        }

        .gender-symbol {
          font-size: 26rpx;
          margin-right: 12rpx;
          font-weight: bold;
          &.male { color: #87CEEB; }
          &.female { color: #FFB6C1; }
        }

        .neutered-tag {
          font-size: 20rpx;
          background: rgba(255, 255, 255, 0.3);
          padding: 2rpx 10rpx;
          border-radius: $radius-sm;
        }
      }

      .breed-text {
        font-size: 24rpx;
        opacity: 0.9;
        display: block;
        margin-bottom: 8rpx;
      }

      .hero-badges {
        .badge-chip {
          display: inline-block;
          font-size: 20rpx;
          background: rgba(255, 255, 255, 0.25);
          padding: 2rpx 14rpx;
          border-radius: $radius-round;
        }
      }
    }
  }

  .allergy-strip {
    display: flex;
    align-items: center;
    background: rgba(255, 77, 79, 0.2);
    border-radius: $radius-base;
    padding: 12rpx 20rpx;
    margin-top: 20rpx;

    .alert-icon { font-size: 28rpx; margin-right: 10rpx; }
    .alert-text { font-size: 22rpx; color: #FFF1F0; line-height: 1.4; }
  }
}

.tabs-bar {
  display: flex;
  background: #ffffff;
  margin: 20rpx 24rpx;
  border-radius: $radius-base;
  padding: 8rpx;
  box-shadow: $shadow-sm;

  .tab-btn {
    flex: 1;
    text-align: center;
    padding: 16rpx 0;
    border-radius: $radius-sm;
    transition: all 0.2s;

    .tab-label {
      font-size: 24rpx;
      color: $text-secondary;
      font-weight: 500;
    }

    &.active {
      background: $primary-light;
      .tab-label {
        color: $primary;
        font-weight: bold;
      }
    }
  }
}

.tab-panel {
  padding: 0 24rpx;
}

.card {
  background: #ffffff;
  border-radius: $radius-lg;
  padding: 24rpx;
  margin-bottom: 24rpx;
  box-shadow: $shadow-base;

  .card-header-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20rpx;

    .card-title {
      font-size: 28rpx;
      font-weight: bold;
      color: $text-main;
    }
    .card-sub {
      font-size: 22rpx;
      color: $text-secondary;
    }
  }
}

/* Canvas 图表 */
.canvas-wrap {
  width: 100%;
  height: 380rpx;
  display: flex;
  justify-content: center;
  align-items: center;

  .weight-canvas {
    width: 340px;
    height: 180px;
  }
}

.weight-history-list {
  margin-top: 20rpx;
  border-top: 1rpx solid $border-color;
  padding-top: 16rpx;

  .table-header, .table-row {
    display: flex;
    font-size: 24rpx;
    padding: 10rpx 0;

    .col-date { width: 35%; color: $text-secondary; }
    .col-weight { width: 35%; }
    .col-source { width: 30%; color: $text-secondary; text-align: right; }
  }

  .table-header {
    font-weight: 600;
    color: $text-main;
  }

  .table-row {
    border-bottom: 1rpx solid #FAFAFA;
    .highlight { color: $primary; font-weight: bold; }
  }
}

.info-card {
  .card-title {
    font-size: 28rpx;
    font-weight: bold;
    color: $text-main;
    margin-bottom: 18rpx;
  }

  .info-row {
    display: flex;
    justify-content: space-between;
    font-size: 26rpx;
    padding: 14rpx 0;
    border-bottom: 1rpx solid #F5F5F5;

    .label { color: $text-secondary; }
    .val { color: $text-main; &.highlight { color: $primary; font-weight: bold; } }
  }
}

.bottom-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #ffffff;
  padding: 20rpx 32rpx;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.06);
  z-index: 20;
}
</style>
