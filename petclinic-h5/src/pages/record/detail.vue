<template>
  <view class="record-page safe-bottom">
    <!-- 顶部就诊基础信息卡片 -->
    <view class="hero-card">
      <view class="clinic-flag">小萌兽宠物医院 · 电子病历</view>
      <view class="visit-main-info">
        <view class="pet-block">
          <text class="pet-icon">{{ record.petSpecies === 'cat' ? '🐱' : '🐶' }}</text>
          <view class="pet-text">
            <text class="p-name">{{ record.petName }}</text>
            <text class="p-breed">{{ record.petBreed }} · {{ record.petAge }}</text>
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
          <text class="vital-lab">就诊实时体重 (必填)</text>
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
        <text class="sub-label">【主诉及现病史】(必填)</text>
        <text class="content-p">{{ record.chiefComplaint }}</text>
      </view>

      <view class="section-block">
        <text class="sub-label">【体格检查与视诊触诊】</text>
        <text class="content-p">{{ record.physicalExam }}</text>
      </view>

      <view class="section-block diagnosis-block">
        <text class="sub-label">【诊断结论】(必填)</text>
        <view class="diag-tag-wrap">
          <text class="diag-tag">{{ record.diagnosis }}</text>
        </view>
      </view>
    </view>

    <!-- 3. 电子处方明细 (规则6: 处方必须关联明确诊断) -->
    <view class="card">
      <view class="card-title-row">
        <text class="card-title">门诊处方明细</text>
        <text class="presc-status" :class="record.prescStatus === 'PAID' ? 'paid' : 'unpaid'">
          {{ record.prescStatus === 'PAID' ? '已缴费发药' : '待缴费解锁' }}
        </text>
      </view>

      <view class="presc-table">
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
    <view class="card" v-if="record.examOrders && record.examOrders.length > 0">
      <view class="card-title">检查化验报告</view>

      <view
        v-for="exam in record.examOrders"
        :key="exam.id"
        class="exam-item-card"
      >
        <view class="exam-header">
          <text class="exam-name">{{ exam.itemName }}</text>
          <text class="exam-status" :class="exam.status === 'DONE' ? 'done' : 'executing'">
            {{ exam.status === 'DONE' ? '已出报告' : '检验执行中' }}
          </text>
        </view>

        <view class="exam-summary">
          <text class="sum-text">检验判定结论：{{ exam.conclusion }}</text>
        </view>

        <view class="exam-results-grid">
          <view v-for="(v, k) in exam.metrics" :key="k" class="metric-row">
            <text class="m-key">{{ k }}</text>
            <text class="m-val" :class="{ abnormal: v.isAbnormal }">{{ v.value }} {{ v.unit }}</text>
            <text class="m-ref">参考区间: {{ v.refRange }}</text>
          </view>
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
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import * as recordApi from '../../api/record'

const recordId = ref(null)

const record = ref({
  id: 501,
  recordNo: 'MR202611150012',
  visitDate: '2026-11-15 10:15',
  petSpecies: 'cat',
  petName: '奥利奥 (Oreo)',
  petBreed: '英国短毛猫 (蓝白)',
  petAge: '1岁3个月',
  doctorName: '李主任',
  doctorTitle: '全科主治兽医师',
  deptName: '小动物内科 (1号诊室)',
  weight: 4.35,
  temperature: 38.6,
  heartRate: 140,
  chiefComplaint: '主人述昨日夜间至今晨呕吐胃内容物2次，微带白色泡沫，排便一次稍软，食欲减退，精神尚可。',
  physicalExam: '可视黏膜粉红，水合状态良好，毛细血管再充盈时间 CRT < 2s。触诊腹部中前段轻微敏感，听诊心肺音正常，未触及明显肠道异物结块。',
  diagnosis: '急性轻度肠胃炎 (疑似饮食突换或轻微应激引起)',
  prescStatus: 'PAID',
  prescriptionItems: [
    {
      id: 1,
      drugName: '奥美拉唑胶囊 (速诺伴侣)',
      specification: '10mg * 14粒/盒',
      usageMethod: '口服 每日1次 每次半粒 (餐前)',
      quantity: 1,
      unit: '盒',
      subtotal: '45.00'
    },
    {
      id: 2,
      drugName: '蒙脱石散剂 (宠物用)',
      specification: '3g * 10袋/盒',
      usageMethod: '温水溶服 每日2次 每次0.5袋',
      quantity: 1,
      unit: '盒',
      subtotal: '38.00'
    },
    {
      id: 3,
      drugName: '复合益生菌膏',
      specification: '50ml/支',
      usageMethod: '口服 每日1次 每次2ml',
      quantity: 1,
      unit: '支',
      subtotal: '68.00'
    }
  ],
  doctorAdvice: '遵医嘱按时服用保护胃粘膜药物。停喂干粮半天，期间给予温开水或适量电解质液，好转后以易消化肠胃处方罐头少食多餐过渡。',
  examOrders: [
    {
      id: 1,
      itemName: '猫胰腺炎特异性脂酶快检 (fPL)',
      status: 'DONE',
      conclusion: '检测结果为阴性，基本排除急性坏死性胰腺炎',
      metrics: {
        'fPL 快速判读': { value: '阴性', unit: '', isAbnormal: false, refRange: '阴性 (<3.5 ug/L)' }
      }
    },
    {
      id: 2,
      itemName: '猫全血常规五分类 (CBC)',
      status: 'DONE',
      conclusion: '白细胞总数未见明显升高，未见急性全身性严重感染征象',
      metrics: {
        '白细胞计数 (WBC)': { value: '8.4', unit: '10^9/L', isAbnormal: false, refRange: '5.5 ~ 19.5' },
        '红细胞计数 (RBC)': { value: '8.8', unit: '10^12/L', isAbnormal: false, refRange: '5.0 ~ 10.0' },
        '血小板计数 (PLT)': { value: '290', unit: '10^9/L', isAbnormal: false, refRange: '180 ~ 550' }
      }
    }
  ],
  revisitDate: '2026-11-22',
  revisitReason: '若仍有频繁干呕或持续软便，建议携带便样前来复查',
  addendumLogs: [
    {
      id: 1,
      doctorName: '李主任',
      createTime: '2026-11-15 11:30',
      content: '【追加记录】接诊后1小时宠主致电反馈：服药前补充喂食了少许温水，未见二次呕吐，精神状态良好。嘱继续观察。'
    }
  ]
})

onLoad((options) => {
  if (options && options.id) {
    recordId.value = options.id
  }
})

onMounted(async () => {
  if (recordId.value) {
    try {
      const res = await recordApi.getRecordDetail(recordId.value)
      if (res) record.value = { ...record.value, ...res }
    } catch (e) {
      console.warn('获取病历详情失败，使用演示数据:', e)
    }
  }
})

function quickBookRevisit() {
  uni.switchTab({
    url: '/pages/appointment/appointment'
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
