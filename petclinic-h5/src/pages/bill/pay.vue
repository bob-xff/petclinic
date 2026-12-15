<template>
  <view class="pay-page safe-bottom">
    <view v-if="!bill" class="card" style="padding: 60rpx 32rpx; text-align: center;">
      <text style="display:block; font-size: 30rpx; font-weight: 600; color: #334155;">{{ loadError || '当前暂无待结算或已开立的门诊账单' }}</text>
      <button class="btn-primary" style="margin-top: 28rpx;" @tap="goHome">返回门诊首页</button>
    </view>
    <template v-else>
    <!-- 顶部账单状态 -->
    <view class="bill-header" :class="bill.payStatus === 1 ? 'paid' : 'unpaid'">
      <view class="status-box">
        <text class="status-icon">{{ bill.payStatus === 1 ? '✅' : '💳' }}</text>
        <view class="status-texts">
          <text class="status-name">{{ bill.payStatus === 1 ? '账单已结清' : '门诊费用待支付' }}</text>
          <text class="status-desc">
            {{ bill.payStatus === 1 ? '费用已缴清，处方药房与化验权已全部解锁' : '先诊后付模式：请核对项目后完成模拟缴费' }}
          </text>
        </view>
      </view>
      <text class="bill-no">单号: {{ bill.billNo }}</text>
    </view>

    <!-- 就诊基础关联信息 -->
    <view class="card visit-card">
      <view class="v-row">
        <text class="label">就诊爱宠：</text>
        <text class="val font-bold">{{ bill.petName }} ({{ bill.petBreed }})</text>
      </view>
      <view class="v-row">
        <text class="label">接诊医生：</text>
        <text class="val">{{ bill.doctorName }} · {{ bill.deptName }}</text>
      </view>
      <view class="v-row">
        <text class="label">开单时间：</text>
        <text class="val">{{ bill.createTime }}</text>
      </view>
    </view>

    <!-- 费用分类明细清单 (规则7) -->
    <view class="card items-card">
      <view class="card-title">费用结算项目明细</view>

      <!-- 1. 诊查费 -->
      <view class="category-block" v-if="bill.items.consultation">
        <view class="cat-header">
          <text class="cat-tag">挂号诊查</text>
          <text class="cat-name">专家诊查与基础体检费</text>
        </view>
        <view class="cat-item-row" v-for="item in bill.items.consultation" :key="item.name">
          <text class="item-name">{{ item.name }}</text>
          <text class="item-qty">x{{ item.quantity }}</text>
          <text class="item-price">¥{{ item.price }}</text>
        </view>
      </view>

      <!-- 2. 检查检验费 -->
      <view class="category-block" v-if="bill.items.exams">
        <view class="cat-header">
          <text class="cat-tag blue">辅助检查</text>
          <text class="cat-name">实验室检验与影像化验</text>
        </view>
        <view class="cat-item-row" v-for="item in bill.items.exams" :key="item.name">
          <text class="item-name">{{ item.name }}</text>
          <text class="item-qty">x{{ item.quantity }}</text>
          <text class="item-price">¥{{ item.price }}</text>
        </view>
      </view>

      <!-- 3. 处方药品费 -->
      <view class="category-block" v-if="bill.items.drugs">
        <view class="cat-header">
          <text class="cat-tag green">处方药品</text>
          <text class="cat-name">门诊处方西药/中成药</text>
        </view>
        <view class="cat-item-row" v-for="item in bill.items.drugs" :key="item.name">
          <text class="item-name">{{ item.name }}</text>
          <text class="item-qty">x{{ item.quantity }}</text>
          <text class="item-price">¥{{ item.price }}</text>
        </view>
      </view>

      <!-- 4. 处置耗材费 -->
      <view class="category-block" v-if="bill.items.treatments">
        <view class="cat-header">
          <text class="cat-tag yellow">处置耗材</text>
          <text class="cat-name">医疗护理与一次性耗材</text>
        </view>
        <view class="cat-item-row" v-for="item in bill.items.treatments" :key="item.name">
          <text class="item-name">{{ item.name }}</text>
          <text class="item-qty">x{{ item.quantity }}</text>
          <text class="item-price">¥{{ item.price }}</text>
        </view>
      </view>
    </view>

    <!-- 支付方式选择 (模拟) -->
    <view class="card pay-method-card" v-if="bill.payStatus === 0">
      <view class="card-title">选择支付方式 (模拟演示)</view>
      <view class="method-list">
        <view
          class="method-item"
          :class="{ active: selectedPayMethod === 'wechat' }"
          @tap="selectedPayMethod = 'wechat'"
        >
          <text class="m-icon">💚</text>
          <text class="m-name">微信支付 (快捷通道)</text>
          <view class="m-radio" :class="{ checked: selectedPayMethod === 'wechat' }"></view>
        </view>

        <view
          class="method-item"
          :class="{ active: selectedPayMethod === 'alipay' }"
          @tap="selectedPayMethod = 'alipay'"
        >
          <text class="m-icon">💙</text>
          <text class="m-name">支付宝支付 (模拟扣费)</text>
          <view class="m-radio" :class="{ checked: selectedPayMethod === 'alipay' }"></view>
        </view>

        <view
          class="method-item"
          :class="{ active: selectedPayMethod === 'member' }"
          @tap="selectedPayMethod = 'member'"
        >
          <text class="m-icon">💳</text>
          <text class="m-name">宠主会员钱包余额扣减</text>
          <view class="m-radio" :class="{ checked: selectedPayMethod === 'member' }"></view>
        </view>
      </view>
    </view>

    <!-- 规则说明卡片 (规则7: 未发药可退，已执行不可退) -->
    <view class="rules-card">
      <text class="rule-title">💡 收费与退费政策：</text>
      <text class="rule-txt">1. 先诊后付：开单后请核对明细并结算，缴费凭证将实时同步药房与检验科；</text>
      <text class="rule-txt">2. 退款政策：未发药的药品可在前台全额退款；已执行化验或影像检查的项目锁定不可退费。</text>
    </view>

    <!-- 底部结算栏 -->
    <view class="bottom-pay-bar">
      <view class="amount-summary">
        <text class="label">应付金额：</text>
        <text class="currency">¥</text>
        <text class="total-price">{{ bill.totalAmount }}</text>
      </view>

      <button
        v-if="bill.payStatus === 0"
        class="btn-primary pay-btn"
        :loading="paying"
        :disabled="paying"
        @tap="handleSimulatePay"
      >
        {{ paying ? '扣款处理中...' : '立 即 模 拟 支 付' }}
      </button>

      <button
        v-else
        class="btn-secondary pay-btn"
        @tap="viewPrescriptionRecord"
      >
        查看处方及取药指引
      </button>
    </view>
    </template>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import * as billApi from '../../api/bill'

const userStore = useUserStore()
const billId = ref(null)
const selectedPayMethod = ref('wechat')
const paying = ref(false)
const bill = ref(null)
const loadError = ref('')

const groupBillItems = (items) => {
  const groups = { consultation: [], exams: [], drugs: [], treatments: [] }
  ;(Array.isArray(items) ? items : []).forEach(it => {
    const entry = {
      name: it.itemName,
      quantity: it.quantity || 1,
      price: Number(it.itemAmount || it.unitPrice || 0).toFixed(2)
    }
    if (it.itemType === 'registration') groups.consultation.push(entry)
    else if (it.itemType === 'exam') groups.exams.push(entry)
    else if (it.itemType === 'medicine') groups.drugs.push(entry)
    else groups.treatments.push(entry)
  })
  return {
    consultation: groups.consultation.length ? groups.consultation : null,
    exams: groups.exams.length ? groups.exams : null,
    drugs: groups.drugs.length ? groups.drugs : null,
    treatments: groups.treatments.length ? groups.treatments : null
  }
}

onLoad((options) => {
  if (options && options.id) {
    billId.value = options.id
  }
})

onMounted(async () => {
  if (!userStore.token) {
    loadError.value = '请先登录宠主账号查看账单详情'
    return
  }
  try {
    let targetId = billId.value
    let detail = null
    if (targetId) {
      detail = await billApi.getBillDetail(targetId)
    } else {
      const listRes = await billApi.getMyBills({ pageNum: 1, pageSize: 1 })
      const records = listRes?.records || (Array.isArray(listRes) ? listRes : [])
      if (records.length > 0) {
        detail = records[0]
        targetId = detail.id
      }
    }
    if (!detail) {
      bill.value = null
      return
    }
    const rawItems = await billApi.getBillItems(targetId).catch(() => [])
    const statusText = String(detail.payStatus ?? detail.status ?? '').toLowerCase()
    const isPaid = statusText === 'paid' || statusText === 'refunded' || statusText === '1' || detail.payStatus === 1
    bill.value = {
      id: detail.id,
      visitId: detail.visitId,
      billNo: detail.billNo || detail.billNumber || `B${detail.id}`,
      createTime: detail.createTime || '--',
      petName: detail.petName || '就诊爱宠',
      petBreed: detail.species || '宠物',
      doctorName: detail.doctorName || '接诊兽医',
      deptName: '小萌宠门诊',
      totalAmount: Number(detail.totalAmount || detail.actualAmount || 0).toFixed(2),
      discountAmount: '0.00',
      payStatus: isPaid ? 1 : 0,
      items: groupBillItems(rawItems)
    }
  } catch (e) {
    loadError.value = e?.message || '获取账单详情失败'
    uni.showToast({ title: loadError.value, icon: 'none' })
  }
})

async function handleSimulatePay() {
  if (!bill.value?.id) return
  paying.value = true
  try {
    await billApi.payBill(bill.value.id, {
      payMethod: selectedPayMethod.value,
      amount: bill.value.totalAmount
    })

    bill.value.payStatus = 1
    uni.showModal({
      title: '🎉 支付成功！',
      content: '门诊费用 ¥' + bill.value.totalAmount + ' 已结清！\n处方发药权限已自动解锁，请前往 1 楼药房窗口凭预约码取药。',
      confirmColor: '#FF9A3C',
      confirmText: '查看病历记录',
      showCancel: false,
      success: () => {
        uni.navigateTo({
          url: '/pages/record/detail'
        })
      }
    })
  } catch (e) {
    uni.showModal({
      title: '缴费未完成',
      content: e?.message || '支付请求失败，请检查网络或确认账单状态',
      showCancel: false
    })
  } finally {
    paying.value = false
  }
}

function viewPrescriptionRecord() {
  uni.navigateTo({
    url: '/pages/record/detail'
  })
}

function goHome() {
  uni.switchTab({ url: '/pages/home/home' })
}
</script>

<style lang="scss" scoped>
.pay-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding: 24rpx;
  padding-bottom: 140rpx;
}

.bill-header {
  border-radius: $radius-xl;
  padding: 32rpx 28rpx;
  color: #ffffff;
  margin-bottom: 24rpx;
  box-shadow: $shadow-base;

  &.unpaid {
    background: $primary-gradient;
  }
  &.paid {
    background: linear-gradient(135deg, #73D13D 0%, #52C41A 100%);
  }

  .status-box {
    display: flex;
    align-items: center;
    margin-bottom: 16rpx;

    .status-icon {
      font-size: 52rpx;
      margin-right: 18rpx;
    }

    .status-texts {
      flex: 1;

      .status-name {
        font-size: 34rpx;
        font-weight: bold;
        display: block;
        margin-bottom: 4rpx;
      }
      .status-desc {
        font-size: 22rpx;
        opacity: 0.9;
        line-height: 1.4;
      }
    }
  }

  .bill-no {
    font-size: 20rpx;
    opacity: 0.8;
    font-family: monospace;
  }
}

.visit-card {
  .v-row {
    display: flex;
    justify-content: space-between;
    font-size: 26rpx;
    margin-bottom: 12rpx;

    &:last-child { margin-bottom: 0; }

    .label { color: $text-secondary; }
    .val { color: $text-main; }
  }
}

.items-card {
  .card-title {
    font-size: 28rpx;
    font-weight: bold;
    color: $text-main;
    margin-bottom: 20rpx;
    padding-bottom: 14rpx;
    border-bottom: 1rpx solid $border-color;
  }

  .category-block {
    margin-bottom: 24rpx;

    &:last-child { margin-bottom: 0; }

    .cat-header {
      display: flex;
      align-items: center;
      margin-bottom: 12rpx;

      .cat-tag {
        font-size: 20rpx;
        background: $primary-light;
        color: $primary;
        padding: 2rpx 10rpx;
        border-radius: $radius-sm;
        margin-right: 12rpx;
        font-weight: 500;

        &.blue { background: #E6F7FF; color: #1890FF; }
        &.green { background: #F6FFED; color: #52C41A; }
        &.yellow { background: #FFFBE6; color: #FAAD14; }
      }

      .cat-name {
        font-size: 24rpx;
        font-weight: 600;
        color: $text-secondary;
      }
    }

    .cat-item-row {
      display: flex;
      align-items: center;
      font-size: 24rpx;
      padding: 10rpx 0;
      border-bottom: 1rpx solid #FAFAFA;

      .item-name { flex: 1; color: $text-regular; }
      .item-qty { width: 80rpx; text-align: center; color: $text-placeholder; }
      .item-price { width: 120rpx; text-align: right; color: $text-main; font-weight: 600; }
    }
  }
}

.pay-method-card {
  .card-title {
    font-size: 28rpx;
    font-weight: bold;
    color: $text-main;
    margin-bottom: 16rpx;
  }

  .method-list {
    .method-item {
      display: flex;
      align-items: center;
      padding: 20rpx 16rpx;
      border-radius: $radius-base;
      margin-bottom: 12rpx;
      border: 2rpx solid transparent;
      background: #F9F9F9;

      &.active {
        border-color: $primary;
        background: #FFF9F2;
      }

      .m-icon { font-size: 36rpx; margin-right: 16rpx; }
      .m-name { flex: 1; font-size: 26rpx; color: $text-main; font-weight: 500; }

      .m-radio {
        width: 32rpx;
        height: 32rpx;
        border-radius: 50%;
        border: 3rpx solid #C0C4CC;

        &.checked {
          border-color: $primary;
          background: $primary;
        }
      }
    }
  }
}

.rules-card {
  background: #FFFBE6;
  border-radius: $radius-base;
  padding: 20rpx;
  margin-bottom: 24rpx;

  .rule-title {
    font-size: 22rpx;
    font-weight: bold;
    color: #D48806;
    display: block;
    margin-bottom: 6rpx;
  }
  .rule-txt {
    font-size: 20rpx;
    color: #8C6B2D;
    line-height: 1.5;
    display: block;
    margin-bottom: 4rpx;
  }
}

.bottom-pay-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #ffffff;
  padding: 20rpx 32rpx;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.08);
  z-index: 20;

  .amount-summary {
    display: flex;
    align-items: baseline;

    .label { font-size: 24rpx; color: $text-secondary; }
    .currency { font-size: 28rpx; color: $primary; font-weight: bold; margin-left: 6rpx; }
    .total-price { font-size: 44rpx; font-weight: bold; color: $primary; }
  }

  .pay-btn {
    width: 340rpx;
    height: 84rpx;
    line-height: 84rpx;
    font-size: 28rpx;
  }
}
</style>
