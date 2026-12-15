<template>
  <view class="vaccine-page safe-bottom">
    <!-- 宠物切换选择横幅 -->
    <view class="pet-bar">
      <scroll-view class="pet-scroll" scroll-x="true" show-scrollbar="false">
        <view class="pet-tabs">
          <view
            v-for="p in pets"
            :key="p.id"
            class="pet-tab-chip"
            :class="{ active: currentPetId === p.id }"
            @tap="switchPet(p)"
          >
            <text class="pet-emoji">{{ getSpeciesEmoji(p.species) }}</text>
            <text class="pet-name">{{ p.name }}</text>
          </view>
        </view>
      </scroll-view>
    </view>

    <!-- 下针到期预警与倒计时卡片 (规则8: 按上次接种推算，提前7天提醒) -->
    <view v-if="nextVaccine" class="countdown-card" :class="{ urgent: nextVaccine.remainingDays <= 7 }">
      <view class="cd-header">
        <view class="cd-badge">
          <text class="cd-badge-icon">⏳</text>
          <text class="cd-badge-text">下针接种倒计时</text>
        </view>
        <text class="cd-days-text">
          剩余 <text class="days-num">{{ nextVaccine.remainingDays }}</text> 天到期
        </text>
      </view>

      <view class="cd-body">
        <view class="vaccine-target-name">{{ nextVaccine.name }}</view>
        <view class="cd-meta">
          <text class="meta-item">推荐接种日: {{ nextVaccine.dueDate }}</text>
          <text class="meta-item">推算逻辑: 上次接种日期 + 标准间隔天数</text>
        </view>
      </view>

      <button class="btn-primary appoint-btn" @tap="quickAppointVaccine">
        立即预约该针剂
      </button>
    </view>

    <view v-else class="countdown-card">
      <view class="cd-body">
        <view class="vaccine-target-name">当前暂无待接种免疫倒计时</view>
        <view class="cd-meta">
          <text class="meta-item">完成疫苗接种登记后，系统将依据程序模板自动推算下一针提醒日期</text>
        </view>
      </view>
      <button class="btn-primary appoint-btn" @tap="quickAppointVaccine">
        预约疫苗体检
      </button>
    </view>

    <!-- 免疫记录分类切换 (已接种记录 / 免疫程序模板) -->
    <view class="segment-tabs">
      <text
        class="seg-item"
        :class="{ active: activeSegment === 'records' }"
        @tap="activeSegment = 'records'"
      >
        已接种流水 ({{ records.length }})
      </text>
      <text
        class="seg-item"
        :class="{ active: activeSegment === 'template' }"
        @tap="activeSegment = 'template'"
      >
        标准免疫程序模板
      </text>
    </view>

    <!-- 分支 1: 已接种历史记录列表 -->
    <view v-if="activeSegment === 'records'" class="records-container">
      <view v-if="records.length === 0" class="empty-placeholder">
        <text class="empty-icon">💉</text>
        <text>暂无免疫记录，可预约前来进行抗体筛查与建档</text>
      </view>

      <view
        v-for="item in records"
        :key="item.id"
        class="card vaccine-record-card"
      >
        <view class="v-header">
          <view class="v-title-box">
            <text class="v-type-tag" :class="item.category === 'deworm' ? 'deworm' : 'vaccine'">
              {{ item.category === 'deworm' ? '定期驱虫' : '疫苗免疫' }}
            </text>
            <text class="v-name">{{ item.name }}</text>
          </view>
          <view class="stamp-badge">已合格接种</view>
        </view>

        <view class="v-details">
          <view class="row">
            <text class="label">生产厂家/品牌：</text>
            <text class="val">{{ item.brand }}</text>
          </view>
          <view class="row">
            <text class="label">疫苗追溯批号：</text>
            <text class="val code-font">{{ item.batchNo }}</text>
          </view>
          <view class="row">
            <text class="label">接种兽医及诊所：</text>
            <text class="val">{{ item.doctorName }} · 小萌宠门诊</text>
          </view>
          <view class="row">
            <text class="label">本次接种日期：</text>
            <text class="val">{{ item.inoculateDate }}</text>
          </view>
          <view class="row" v-if="item.nextDueDate">
            <text class="label">下次建议接种：</text>
            <text class="val highlight">{{ item.nextDueDate }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 分支 2: 标准免疫程序模板库 (规则8) -->
    <view v-else class="template-container">
      <view class="card template-intro">
        <view class="t-title">🐾 小萌宠国际标准猫犬免疫规范</view>
        <text class="t-desc">
          严格遵循 WSAVA (世界小动物兽医师协会) 免疫指南。幼宠需按周期完成联苗打底，成年后建议每年进行抗体效价检测或接种加强针。
        </text>
      </view>

      <view
        v-for="tpl in templateSteps"
        :key="tpl.step"
        class="card tpl-step-card"
      >
        <view class="step-badge">第 {{ tpl.step }} 阶段</view>
        <view class="step-content">
          <view class="step-title">{{ tpl.name }}</view>
          <text class="step-time">建议接种日龄 / 周期：{{ tpl.ageRange }}</text>
          <text class="step-memo">{{ tpl.memo }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../../store/user'
import * as vaccineApi from '../../api/vaccine'
import { getSpeciesEmoji } from '../../utils/pet'

const userStore = useUserStore()
const pets = computed(() => userStore.petList)
const currentPetId = ref(null)
const activeSegment = ref('records')

const nextVaccine = ref(null)
const records = ref([])

const templateSteps = ref([
  {
    step: 1,
    name: '幼猫核心第一针 (妙三多联苗)',
    ageRange: '8~9 周龄 (约2月龄)',
    memo: '建立基础免疫，预防猫泛白细胞减少症(猫瘟)、疱疹病毒、杯状病毒'
  },
  {
    step: 2,
    name: '幼猫核心第二针 (妙三多联苗)',
    ageRange: '间隔 21~28 天',
    memo: '强化抗体滴度，避免母源抗体中和失效'
  },
  {
    step: 3,
    name: '幼猫核心第三针 + 狂犬疫苗',
    ageRange: '间隔 21~28 天 (16周龄以上)',
    memo: '联苗第三针，同日或间隔7天皮下接种狂犬疫苗(狂犬需满3月龄)'
  },
  {
    step: 4,
    name: '成年后年度强化 / 抗体检测',
    ageRange: '末针完成后 11~12 个月',
    memo: '建议每年到院进行抗体水平滴度测定，效价不足时补强1针'
  }
])

onMounted(async () => {
  if (userStore.token) {
    if (userStore.petList.length === 0) {
      await userStore.fetchPets().catch(() => [])
    }
    currentPetId.value = userStore.currentPet?.id || userStore.petList[0]?.id || null
    await loadVaccineRecords()
  }
})

async function loadVaccineRecords() {
  if (!userStore.token || !currentPetId.value) {
    records.value = []
    nextVaccine.value = null
    return
  }
  try {
    const res = await vaccineApi.getVaccineRecords({ petId: currentPetId.value })
    const raw = Array.isArray(res) ? res : (res?.records || [])
    records.value = raw.map(r => ({
      id: r.id,
      category: String(r.vaccineType || '').toLowerCase().includes('deworm') ? 'deworm' : 'vaccine',
      name: r.vaccineName || '疫苗接种',
      brand: r.manufacturer || r.brand || '正规兽用免疫制剂',
      batchNo: r.batchNo || '--',
      doctorName: r.vetName || r.doctorName || '接诊兽医',
      inoculateDate: r.inoculateDate || '--',
      nextDueDate: r.nextDueDate || ''
    }))
    const upcoming = records.value
      .filter(r => r.nextDueDate)
      .map(r => ({
        ...r,
        remainingDays: Math.max(0, Math.ceil((new Date(r.nextDueDate).getTime() - Date.now()) / 86400000))
      }))
      .sort((a, b) => a.remainingDays - b.remainingDays)
    nextVaccine.value = upcoming.length > 0
      ? {
          name: upcoming[0].name,
          dueDate: upcoming[0].nextDueDate,
          remainingDays: upcoming[0].remainingDays
        }
      : null
  } catch (e) {
    uni.showToast({ title: e?.message || '获取电子疫苗本失败', icon: 'none' })
    records.value = []
    nextVaccine.value = null
  }
}

function switchPet(pet) {
  currentPetId.value = pet.id
  userStore.setCurrentPet(pet)
  loadVaccineRecords()
}

function quickAppointVaccine() {
  uni.switchTab({
    url: '/pages/appointment/appointment'
  })
}
</script>

<style lang="scss" scoped>
.vaccine-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding: 24rpx;
}

.pet-bar {
  margin-bottom: 24rpx;

  .pet-scroll {
    white-space: nowrap;

    .pet-tabs {
      display: inline-flex;
      gap: 16rpx;

      .pet-tab-chip {
        display: inline-flex;
        align-items: center;
        background: #ffffff;
        padding: 12rpx 24rpx;
        border-radius: $radius-round;
        box-shadow: $shadow-sm;
        border: 2rpx solid transparent;

        &.active {
          border-color: $primary;
          background: #FFF5EB;

          .pet-name { color: $primary; font-weight: bold; }
        }

        .pet-emoji { font-size: 32rpx; margin-right: 10rpx; }
        .pet-name { font-size: 26rpx; color: $text-main; }
      }
    }
  }
}

/* 下针倒计时预警卡片 */
.countdown-card {
  background: linear-gradient(135deg, #FFF9F2 0%, #FFF2E6 100%);
  border: 2rpx solid #FFE0C2;
  border-radius: $radius-xl;
  padding: 30rpx 28rpx;
  margin-bottom: 28rpx;
  box-shadow: $shadow-base;

  &.urgent {
    border-color: #FFA39E;
    background: linear-gradient(135deg, #FFF1F0 0%, #FFE8E6 100%);

    .days-num { color: $danger; }
  }

  .cd-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16rpx;

    .cd-badge {
      display: flex;
      align-items: center;
      background: rgba(255, 154, 60, 0.2);
      padding: 4rpx 14rpx;
      border-radius: $radius-round;

      .cd-badge-icon { font-size: 24rpx; margin-right: 6rpx; }
      .cd-badge-text { font-size: 22rpx; color: $primary-dark; font-weight: 600; }
    }

    .cd-days-text {
      font-size: 24rpx;
      color: $text-secondary;

      .days-num {
        font-size: 36rpx;
        font-weight: bold;
        color: $primary;
      }
    }
  }

  .cd-body {
    margin-bottom: 20rpx;

    .vaccine-target-name {
      font-size: 32rpx;
      font-weight: bold;
      color: $text-main;
      margin-bottom: 8rpx;
    }

    .cd-meta {
      .meta-item {
        font-size: 22rpx;
        color: $text-secondary;
        display: block;
        margin-bottom: 4rpx;
      }
    }
  }

  .appoint-btn {
    height: 72rpx;
    line-height: 72rpx;
    font-size: 26rpx;
  }
}

/* 选项卡切换 */
.segment-tabs {
  display: flex;
  background: #ffffff;
  border-radius: $radius-round;
  padding: 6rpx;
  margin-bottom: 24rpx;
  box-shadow: $shadow-sm;

  .seg-item {
    flex: 1;
    text-align: center;
    height: 64rpx;
    line-height: 64rpx;
    font-size: 26rpx;
    color: $text-secondary;
    border-radius: $radius-round;
    transition: all 0.2s;

    &.active {
      background: $primary;
      color: #ffffff;
      font-weight: bold;
    }
  }
}

/* 记录卡片 */
.vaccine-record-card {
  position: relative;
  overflow: hidden;

  .v-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-bottom: 16rpx;
    border-bottom: 1rpx solid $border-color;
    margin-bottom: 16rpx;

    .v-title-box {
      display: flex;
      align-items: center;

      .v-type-tag {
        font-size: 20rpx;
        padding: 2rpx 10rpx;
        border-radius: $radius-sm;
        margin-right: 12rpx;

        &.vaccine { background: #F6FFED; color: #52C41A; }
        &.deworm { background: #F9F0FF; color: #722ED1; }
      }

      .v-name {
        font-size: 28rpx;
        font-weight: bold;
        color: $text-main;
      }
    }

    .stamp-badge {
      font-size: 20rpx;
      border: 2rpx solid #52C41A;
      color: #52C41A;
      padding: 2rpx 10rpx;
      border-radius: $radius-xs;
      transform: rotate(-4deg);
      font-weight: bold;
    }
  }

  .v-details {
    .row {
      display: flex;
      justify-content: space-between;
      font-size: 24rpx;
      margin-bottom: 10rpx;

      .label { color: $text-secondary; }
      .val {
        color: $text-regular;

        &.code-font { font-family: monospace; }
        &.highlight { color: $primary; font-weight: bold; }
      }
    }
  }
}

/* 模板卡片 */
.template-intro {
  .t-title {
    font-size: 28rpx;
    font-weight: bold;
    color: $text-main;
    margin-bottom: 8rpx;
  }
  .t-desc {
    font-size: 22rpx;
    color: $text-secondary;
    line-height: 1.5;
  }
}

.tpl-step-card {
  display: flex;
  align-items: flex-start;

  .step-badge {
    font-size: 22rpx;
    font-weight: bold;
    background: $primary-light;
    color: $primary;
    padding: 6rpx 14rpx;
    border-radius: $radius-sm;
    margin-right: 18rpx;
    flex-shrink: 0;
  }

  .step-content {
    flex: 1;

    .step-title {
      font-size: 26rpx;
      font-weight: bold;
      color: $text-main;
      margin-bottom: 6rpx;
    }
    .step-time {
      font-size: 22rpx;
      color: $primary-dark;
      display: block;
      margin-bottom: 4rpx;
    }
    .step-memo {
      font-size: 20rpx;
      color: $text-secondary;
      line-height: 1.4;
      display: block;
    }
  }
}
</style>
