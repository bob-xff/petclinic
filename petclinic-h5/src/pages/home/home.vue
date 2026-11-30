<template>
  <view class="medipaw-h5-home safe-bottom">
    <!-- 1. 顶部品牌栏 -->
    <view class="brand-top-header">
      <view class="brand-identity">
        <view class="brand-badge-icon">
          <text class="paw-icon">🐾</text>
        </view>
        <view class="brand-text-col">
          <text class="brand-name">小萌宠门诊 · 旗舰总院</text>
          <text class="brand-tagline">Clinical Precision × Biological Warmth</text>
        </view>
      </view>

      <view class="header-msg-bell" @tap="navTo('/pages/message/message', true)">
        <text class="bell-emoji">🔔</text>
        <view v-if="unreadCount > 0" class="unread-dot">{{ unreadCount }}</view>
      </view>
    </view>

    <!-- 2. 智能就医动态岛 (航空登机牌样式 · 根据就诊状态自动变形) -->
    <view class="boarding-pass-island" :class="activeVisit.status">
      <!-- 登机牌左右半圆物理打孔缺口 -->
      <view class="punch-hole left"></view>
      <view class="punch-hole right"></view>

      <!-- 登机牌头部 -->
      <view class="pass-head">
        <view class="clinic-room-tag">
          <text class="pulse-dot"></text>
          <text class="room-title">{{ activeVisit.deptName }} · {{ activeVisit.roomName }}</text>
        </view>
        <view class="pass-status-pill" :class="activeVisit.status">
          {{ getBoardingStatusLabel(activeVisit.status) }}
        </view>
      </view>

      <!-- 登机牌核心内容体 -->
      <!-- A: 候诊/呼叫态 -->
      <view v-if="activeVisit.status === 'CALLING' || activeVisit.status === 'WAITING'" class="pass-body calling-mode">
        <view class="ticket-hero-line">
          <text class="big-ticket-num">{{ activeVisit.ticketNumber }}</text>
          <view class="pet-patient-meta">
            <text class="pet-name">{{ activeVisit.petName }}</text>
            <text class="doc-duty">{{ activeVisit.doctorName }} 主治</text>
          </view>
        </view>

        <view class="queue-eta-progress">
          <view class="eta-text-row">
            <text class="eta-highlight">前方还有 {{ activeVisit.aheadCount }} 位</text>
            <text class="eta-time">预计等候约 {{ activeVisit.aheadCount * 6 }} 分钟</text>
          </view>
          <view class="progress-bar-track">
            <view class="progress-bar-fill" :style="{ width: activeVisit.status === 'CALLING' ? '100%' : '65%' }"></view>
          </view>
        </view>
      </view>

      <!-- B: 待缴费态 (暖琥珀高亮) -->
      <view v-else-if="activeVisit.status === 'PENDING_PAY'" class="pass-body payment-mode" @tap="navTo('/pages/bill/pay')">
        <view class="pay-alert-title">
          <text class="warn-icon">💰</text>
          <text class="pay-text">{{ activeVisit.doctorName }} 医生已完成接诊 · 待缴费</text>
        </view>
        <view class="pay-amount-action">
          <text class="amount-val">¥{{ activeVisit.totalAmount.toFixed(2) }}</text>
          <button class="pay-cta-btn">立即去缴费 ›</button>
        </view>
      </view>

      <!-- C: 已预约态 -->
      <view v-else class="pass-body booked-mode">
        <view class="booked-info-row">
          <text class="booked-time-slot">预约时段: {{ activeVisit.timeSlot }}</text>
          <text class="booked-code">预约凭码: {{ activeVisit.appointCode }}</text>
        </view>
        <button class="checkin-qr-btn" @tap="navTo('/pages/queue/progress')">
          📱 出示签到二维码
        </button>
      </view>

      <!-- 登机牌撕裂虚线底栏 -->
      <view class="pass-tear-line"></view>
      <view class="pass-footer-tip">
        <text class="rule-tip">先诊后付 · 一人一号一宠 · 到店前台扫码即出排队号</text>
      </view>
    </view>

    <!-- 3. 拟物化多宠「健康护照卡」 (横向堆叠滑动) -->
    <view class="passport-swiper-section">
      <view class="section-title-row">
        <text class="section-title">爱宠健康护照</text>
        <text class="add-pet-btn" @tap="navTo('/pages/pet/list')">+ 添加爱宠</text>
      </view>

      <scroll-view class="passport-scroll-x" scroll-x="true" show-scrollbar="false">
        <view class="passport-cards-row">
          <view
            v-for="pet in petList"
            :key="pet.id"
            class="health-passport-card"
            :class="pet.species === '猫' ? 'feline-card' : (pet.species === '犬' ? 'canine-card' : 'exotic-card')"
            @tap="navTo('/pages/pet/detail?id=' + pet.id)"
          >
            <!-- 卡片水印 -->
            <view class="card-paw-watermark">🐾</view>

            <!-- 顶部身份信息 -->
            <view class="passport-top-row">
              <view class="avatar-ring">
                <text class="species-emoji">{{ pet.species === '猫' ? '🐱' : (pet.species === '犬' ? '🐶' : '🐰') }}</text>
              </view>
              <view class="pet-bio">
                <view class="name-pill-row">
                  <text class="pet-name">{{ pet.name }}</text>
                  <text class="gender-pill">{{ pet.gender }} ({{ pet.neutered ? '已绝育' : '未绝育' }})</text>
                </view>
                <text class="breed-text">{{ pet.breed }} · {{ pet.age }} (相当于人类{{ pet.humanAge }}岁)</text>
              </view>
              <view class="weight-badge">
                <text class="w-val">{{ pet.weight }}</text>
                <text class="w-unit">kg</text>
              </view>
            </view>

            <!-- 底部 3 枚健康状态胶囊 -->
            <view class="passport-capsules-row">
              <view class="status-capsule vaccine">
                <text class="cap-icon">🛡️</text>
                <text class="cap-text">核心疫苗保护中</text>
              </view>
              <view class="status-capsule deworm">
                <text class="cap-icon">💊</text>
                <text class="cap-text">驱虫剩 5 天</text>
              </view>
              <view class="status-capsule record">
                <text class="cap-icon">❤️</text>
                <text class="cap-text">健康档完善</text>
              </view>
            </view>
          </view>
        </view>
      </scroll-view>
    </view>

    <!-- 4. 核心 4 列金刚区 -->
    <view class="core-action-grid">
      <view class="action-item" @tap="navTo('/pages/appointment/appointment', true)">
        <view class="action-icon-circle teal-bg">
          <text class="action-icon">📅</text>
        </view>
        <text class="action-title">预约挂号</text>
        <text class="action-sub">爪印余号网格</text>
      </view>

      <view class="action-item" @tap="navTo('/pages/record/detail')">
        <view class="action-icon-circle blue-bg">
          <text class="action-icon">📋</text>
        </view>
        <text class="action-title">电子病历</text>
        <text class="action-sub">宠主易读指引</text>
      </view>

      <view class="action-item" @tap="navTo('/pages/vaccine/list')">
        <view class="action-icon-circle amber-bg">
          <text class="action-icon">💉</text>
        </view>
        <text class="action-title">疫苗驱虫</text>
        <text class="action-sub">免疫防护盾</text>
      </view>

      <view class="action-item" @tap="navTo('/pages/bill/pay')">
        <view class="action-icon-circle green-bg">
          <text class="action-icon">💳</text>
        </view>
        <text class="action-title">费用账单</text>
        <text class="action-sub">先诊后付结算</text>
      </view>
    </view>

    <!-- 5. 近期就诊动态流 -->
    <view class="recent-visits-section">
      <view class="section-title-row">
        <text class="section-title">近期门诊健康动态</text>
        <text class="more-link" @tap="navTo('/pages/record/detail')">查看全部病历 ›</text>
      </view>

      <view class="recent-visit-card" @tap="navTo('/pages/record/detail')">
        <view class="card-head-row">
          <text class="date-chip">2026-11-21 门诊初诊</text>
          <text class="status-chip completed">✓ 已归档</text>
        </view>
        <view class="visit-summary-text">
          <text class="diag-bold">诊断：急性胃肠炎</text>
          <text class="doc-sign">主治兽医：李明 · 1号内科诊室</text>
        </view>
        <view class="presc-summary-tags">
          <text class="mini-tag">💊 速诺片 x1</text>
          <text class="mini-tag">🔬 全血细胞CBC</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'

const unreadCount = ref(1)

// 进行中的就诊单 (动态登机牌)
const activeVisit = ref({
  status: 'CALLING', // 'BOOKED' | 'WAITING' | 'CALLING' | 'PENDING_PAY' | 'PAID'
  deptName: '小动物全科内科',
  roomName: '1号诊室',
  ticketNumber: 'A003',
  petName: '奥利奥',
  doctorName: '李明',
  aheadCount: 2,
  totalAmount: 268.0,
  appointCode: 'AP202611210012',
  timeSlot: '09:30-10:00'
})

// 多宠健康护照数据
const petList = ref([
  {
    id: 1,
    name: '奥利奥',
    species: '猫',
    breed: '布偶猫',
    gender: '公',
    neutered: false,
    age: '1岁6月',
    humanAge: 20,
    weight: 4.20
  },
  {
    id: 2,
    name: '皮皮',
    species: '犬',
    breed: '柯基犬',
    gender: '公',
    neutered: true,
    age: '3岁2月',
    humanAge: 28,
    weight: 11.40
  }
])

const getBoardingStatusLabel = (status) => {
  if (status === 'CALLING') return '📢 正在呼叫'
  if (status === 'WAITING') return '● 候诊等待中'
  if (status === 'PENDING_PAY') return '⚠️ 待缴费'
  if (status === 'PAID') return '✓ 已缴费'
  return '✓ 已预约'
}

const navTo = (url, isTab = false) => {
  if (isTab) {
    uni.switchTab({ url })
  } else {
    uni.navigateTo({ url })
  }
}
</script>

<style scoped lang="scss">
.medipaw-h5-home {
  min-height: 100dvh;
  max-width: 100%;
  overflow-x: hidden;
  background-color: #F4F6F3;
  background-image:
    radial-gradient(85% 40% at 0% 0%, rgba(13, 148, 136, 0.09) 0%, transparent 65%),
    radial-gradient(70% 35% at 100% 35%, rgba(245, 158, 11, 0.06) 0%, transparent 65%);
  padding: clamp(12px, 3.5vw, 18px) clamp(12px, 3.5vw, 16px) calc(28px + env(safe-area-inset-bottom));
  box-sizing: border-box;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'HarmonyOS Sans SC', Arial, sans-serif;
}

/* 1. 顶部品牌栏 */
.brand-top-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  padding: 10px 12px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(15, 23, 42, 0.06);
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.04);

  .brand-identity {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;
    flex: 1;

    .brand-badge-icon {
      width: 38px;
      height: 38px;
      border-radius: 11px;
      flex-shrink: 0;
      background: linear-gradient(135deg, #0D7A6F 0%, #14B8A6 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 4px 12px rgba(13, 122, 111, 0.25);

      .paw-icon {
        font-size: 19px;
      }
    }

    .brand-text-col {
      display: flex;
      flex-direction: column;
      min-width: 0;

      .brand-name {
        font-size: clamp(14px, 4vw, 16px);
        font-weight: 800;
        color: #0F172A;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
      .brand-tagline {
        font-size: 10px;
        color: #0D7A6F;
        font-weight: 600;
        letter-spacing: 0.04em;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
    }
  }

  .header-msg-bell {
    position: relative;
    width: 36px;
    height: 36px;
    border-radius: 11px;
    flex-shrink: 0;
    background: #F8FAFC;
    border: 1px solid #E2E8F0;
    display: flex;
    align-items: center;
    justify-content: center;

    .bell-emoji {
      font-size: 16px;
    }

    .unread-dot {
      position: absolute;
      top: -3px;
      right: -3px;
      min-width: 16px;
      height: 16px;
      padding: 0 3px;
      border-radius: 999px;
      background: #DC2626;
      color: #ffffff;
      font-size: 9px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 700;
      border: 1.5px solid #FFFFFF;
    }
  }
}

/* 2. 航空登机牌式就医动态岛 */
.boarding-pass-island {
  position: relative;
  background: rgba(255, 255, 255, 0.96);
  border-radius: 20px;
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.06), 0 1px 3px rgba(15, 23, 42, 0.04);
  padding: clamp(14px, 3.8vw, 18px);
  margin-bottom: 16px;
  overflow: hidden;
  border: 1px solid rgba(13, 122, 111, 0.14);

  &.CALLING {
    border-color: #F59E0B;
    background: linear-gradient(180deg, #FFFBEB 0%, #FFFFFF 100%);
    box-shadow: 0 10px 28px rgba(245, 158, 11, 0.14);
  }

  &.PENDING_PAY {
    border-color: #D97706;
    background: linear-gradient(180deg, #FFFBEB 0%, #FFFFFF 100%);
  }

  .punch-hole {
    position: absolute;
    width: 16px;
    height: 16px;
    background: #F4F6F3;
    border-radius: 50%;
    bottom: 26px;
    z-index: 2;

    &.left { left: -8px; }
    &.right { right: -8px; }
  }

  .pass-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;

    .clinic-room-tag {
      display: flex;
      align-items: center;
      gap: 6px;

      .pulse-dot {
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: #0D7A6F;
      }
      .room-title {
        font-size: 13px;
        font-weight: 700;
        color: #0F172A;
      }
    }

    .pass-status-pill {
      font-size: 11px;
      font-weight: 600;
      padding: 2px 8px;
      border-radius: 12px;

      &.CALLING { background: #FEF3C7; color: #D97706; }
      &.WAITING { background: #E6F4F1; color: #0D7A6F; }
      &.PENDING_PAY { background: #FEF2F2; color: #DC2626; }
    }
  }

  .pass-body {
    &.calling-mode {
      .ticket-hero-line {
        display: flex;
        align-items: baseline;
        gap: 12px;
        margin-bottom: 10px;

        .big-ticket-num {
          font-size: 34px;
          font-weight: 800;
          color: #0D7A6F;
          line-height: 1;
        }
        .pet-patient-meta {
          display: flex;
          flex-direction: column;

          .pet-name {
            font-size: 16px;
            font-weight: 700;
            color: #0F172A;
          }
          .doc-duty {
            font-size: 11px;
            color: #64748B;
          }
        }
      }

      .queue-eta-progress {
        .eta-text-row {
          display: flex;
          justify-content: space-between;
          font-size: 11px;
          margin-bottom: 4px;

          .eta-highlight { color: #D97706; font-weight: 600; }
          .eta-time { color: #64748B; }
        }

        .progress-bar-track {
          height: 6px;
          background: #E2E8F0;
          border-radius: 3px;
          overflow: hidden;

          .progress-bar-fill {
            height: 100%;
            background: linear-gradient(90deg, #0D7A6F, #2DD4BF);
            border-radius: 3px;
          }
        }
      }
    }

    &.payment-mode {
      .pay-alert-title {
        display: flex;
        align-items: center;
        gap: 6px;
        margin-bottom: 8px;

        .pay-text {
          font-size: 13px;
          font-weight: 600;
          color: #92400E;
        }
      }

      .pay-amount-action {
        display: flex;
        justify-content: space-between;
        align-items: center;

        .amount-val {
          font-size: 26px;
          font-weight: 800;
          color: #0D7A6F;
        }

        .pay-cta-btn {
          font-size: 13px;
          font-weight: 600;
          background: #0D7A6F;
          color: #ffffff;
          padding: 6px 14px;
          border-radius: 20px;
          border: none;
        }
      }
    }
  }

  .pass-tear-line {
    margin-top: 14px;
    border-bottom: 1px dashed #CBD5E1;
  }

  .pass-footer-tip {
    padding-top: 8px;
    font-size: 10px;
    color: #94A3B8;
    text-align: center;
  }
}

/* 3. 拟物化多宠「健康护照卡」 */
.passport-swiper-section {
  margin-bottom: 16px;
  max-width: 100%;
  overflow: hidden;

  .section-title-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;

    .section-title {
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
    }

    .add-pet-btn {
      font-size: 12px;
      color: #0D7A6F;
      font-weight: 600;
    }
  }

  .passport-scroll-x {
    width: 100%;
    max-width: 100%;
    overflow-x: auto;
    white-space: nowrap;
    scrollbar-width: none;
    &::-webkit-scrollbar {
      display: none;
    }

    .passport-cards-row {
      display: inline-flex;
      gap: 12px;
      padding-bottom: 4px;

      .health-passport-card {
        position: relative;
        width: min(78vw, 310px);
        min-width: 256px;
        border-radius: 18px;
        padding: 15px 16px;
        box-sizing: border-box;
        overflow: hidden;
        color: #ffffff;
        box-shadow: 0 10px 24px rgba(15, 23, 42, 0.12);

        &.feline-card {
          background: linear-gradient(135deg, #C2410C 0%, #EA580C 52%, #F97316 100%);
        }

        &.canine-card {
          background: linear-gradient(135deg, #0A645B 0%, #0D9488 52%, #14B8A6 100%);
        }

        &.exotic-card {
          background: linear-gradient(135deg, #6D28D9 0%, #7C3AED 55%, #A855F7 100%);
        }

        .card-paw-watermark {
          position: absolute;
          right: -10px;
          bottom: -15px;
          font-size: 72px;
          opacity: 0.15;
          pointer-events: none;
        }

        .passport-top-row {
          display: flex;
          align-items: center;
          gap: 10px;
          margin-bottom: 12px;

          .avatar-ring {
            width: 44px;
            height: 44px;
            border-radius: 50%;
            background: rgba(255, 255, 255, 0.25);
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 22px;
          }

          .pet-bio {
            flex: 1;

            .name-pill-row {
              display: flex;
              flex-wrap: wrap;
              align-items: center;
              gap: 4px 6px;

              .pet-name {
                font-size: 16px;
                font-weight: 800;
                white-space: nowrap;
              }

              .gender-pill {
                font-size: 10px;
                padding: 1px 6px;
                border-radius: 10px;
                background: rgba(255, 255, 255, 0.2);
                white-space: nowrap;
              }
            }

            .breed-text {
              font-size: 11px;
              opacity: 0.85;
            }
          }

          .weight-badge {
            display: flex;
            align-items: baseline;
            gap: 2px;
            background: rgba(255, 255, 255, 0.2);
            padding: 3px 8px;
            border-radius: 8px;

            .w-val { font-size: 16px; font-weight: 800; }
            .w-unit { font-size: 10px; }
          }
        }

        .passport-capsules-row {
          display: flex;
          flex-wrap: wrap;
          gap: 6px;

          .status-capsule {
            display: flex;
            align-items: center;
            gap: 3px;
            padding: 3px 7px;
            border-radius: 7px;
            background: rgba(255, 255, 255, 0.2);
            font-size: 10px;
            white-space: nowrap;
          }
        }
      }
    }
  }
}

/* 4. 金刚区服务宫格 (自适应列数：窄屏2列，常规4列) */
.core-action-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px 8px;
  background: rgba(255, 255, 255, 0.96);
  border: 1px solid rgba(15, 23, 42, 0.06);
  padding: 15px 10px;
  border-radius: 18px;
  margin-bottom: 16px;
  box-shadow: 0 4px 16px rgba(15, 23, 42, 0.04);

  .action-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    text-align: center;

    .action-icon-circle {
      width: 44px;
      height: 44px;
      border-radius: 13px;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-bottom: 6px;

      &.teal-bg { background: #E6F4F1; }
      &.blue-bg { background: #E0F2FE; }
      &.amber-bg { background: #FEF3C7; }
      &.green-bg { background: #ECFDF5; }

      .action-icon {
        font-size: 20px;
      }
    }

    .action-title {
      font-size: clamp(11px, 3vw, 12.5px);
      font-weight: 700;
      color: #0F172A;
      margin-bottom: 2px;
    }

    .action-sub {
      font-size: 10px;
      color: #94A3B8;
    }
  }
}

@media (max-width: 345px) {
  .core-action-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

/* 5. 近期就诊动态流 */
.recent-visits-section {
  .section-title-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;

    .section-title {
      font-size: 14px;
      font-weight: 700;
      color: #0F172A;
    }

    .more-link {
      font-size: 12px;
      color: #64748B;
    }
  }

  .recent-visit-card {
    background: #ffffff;
    border-radius: 14px;
    padding: 12px 14px;
    box-shadow: 0 2px 10px rgba(15, 23, 42, 0.03);

    .card-head-row {
      display: flex;
      justify-content: space-between;
      margin-bottom: 6px;

      .date-chip {
        font-size: 11px;
        color: #64748B;
      }

      .status-chip {
        font-size: 10px;
        color: #059669;
        background: #ECFDF5;
        padding: 1px 6px;
        border-radius: 4px;
      }
    }

    .visit-summary-text {
      display: flex;
      flex-direction: column;
      margin-bottom: 6px;

      .diag-bold {
        font-size: 14px;
        font-weight: 700;
        color: #0F172A;
      }
      .doc-sign {
        font-size: 11px;
        color: #64748B;
      }
    }

    .presc-summary-tags {
      display: flex;
      gap: 6px;

      .mini-tag {
        font-size: 10px;
        background: #F1F5F9;
        color: #475569;
        padding: 2px 6px;
        border-radius: 4px;
      }
    }
  }
}
</style>
