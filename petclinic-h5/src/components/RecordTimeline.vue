<template>
  <view class="timeline-container">
    <view v-if="records.length === 0" class="empty-state">
      <text class="empty-emoji">📋</text>
      <text class="empty-text">暂无历史诊疗记录</text>
    </view>

    <view v-else class="timeline-list">
      <view
        v-for="(item, index) in records"
        :key="item.id || index"
        class="timeline-item"
        @tap="handleSelect(item)"
      >
        <!-- 时间线左侧轴 -->
        <view class="timeline-axis">
          <view class="timeline-dot" :class="item.type || 'visit'">
            <text class="dot-icon">{{ getTypeIcon(item.type) }}</text>
          </view>
          <view v-if="index !== records.length - 1" class="timeline-line"></view>
        </view>

        <!-- 时间线右侧内容卡片 -->
        <view class="timeline-content">
          <view class="item-header">
            <text class="item-date">{{ item.date || item.createTime }}</text>
            <text class="type-tag" :class="item.type || 'visit'">
              {{ getTypeText(item.type) }}
            </text>
          </view>

          <view class="item-title">{{ item.title || item.diagnosis || '门诊接诊' }}</view>

          <view class="item-meta">
            <text class="meta-doctor" v-if="item.doctorName">接诊医生: {{ item.doctorName }}</text>
            <text class="meta-weight" v-if="item.weight">体重: {{ item.weight }}kg</text>
          </view>

          <view class="item-desc" v-if="item.summary || item.chiefComplaint">
            {{ item.summary || ('主诉: ' + item.chiefComplaint) }}
          </view>

          <view class="item-more" v-if="item.type === 'visit' || item.recordId">
            <text class="more-link">查看完整病历及处方 ›</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
const props = defineProps({
  records: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['select'])

function getTypeIcon(type) {
  switch (type) {
    case 'visit': return '🩺'
    case 'vaccine': return '💉'
    case 'deworm': return '💊'
    case 'exam': return '🔬'
    default: return '🐾'
  }
}

function getTypeText(type) {
  switch (type) {
    case 'visit': return '门诊接诊'
    case 'vaccine': return '疫苗接种'
    case 'deworm': return '定期驱虫'
    case 'exam': return '检查化验'
    default: return '诊疗记录'
  }
}

function handleSelect(item) {
  emit('select', item)
}
</script>

<style lang="scss" scoped>
.timeline-container {
  padding: 10rpx 0;

  .empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 60rpx 0;
    color: $text-secondary;

    .empty-emoji {
      font-size: 72rpx;
      margin-bottom: 16rpx;
    }
    .empty-text {
      font-size: $font-base;
    }
  }

  .timeline-list {
    position: relative;
  }

  .timeline-item {
    display: flex;
    position: relative;
    margin-bottom: 32rpx;

    &:last-child {
      margin-bottom: 0;
    }
  }

  .timeline-axis {
    display: flex;
    flex-direction: column;
    align-items: center;
    width: 60rpx;
    margin-right: 20rpx;
    flex-shrink: 0;

    .timeline-dot {
      width: 52rpx;
      height: 52rpx;
      border-radius: 50%;
      background: #FFFFFF;
      border: 3rpx solid $primary;
      display: flex;
      align-items: center;
      justify-content: center;
      z-index: 2;
      box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.08);

      &.visit {
        border-color: $primary;
      }
      &.vaccine {
        border-color: #52C41A;
      }
      &.deworm {
        border-color: #722ED1;
      }
      &.exam {
        border-color: #1890FF;
      }

      .dot-icon {
        font-size: 26rpx;
      }
    }

    .timeline-line {
      position: absolute;
      top: 52rpx;
      bottom: -32rpx;
      width: 3rpx;
      background-color: #E8E8E8;
      z-index: 1;
    }
  }

  .timeline-content {
    flex: 1;
    background: #FFFFFF;
    border-radius: $radius-base;
    padding: 20rpx 24rpx;
    box-shadow: $shadow-sm;

    .item-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 10rpx;

      .item-date {
        font-size: $font-xs;
        color: $text-secondary;
      }

      .type-tag {
        font-size: 20rpx;
        padding: 2rpx 12rpx;
        border-radius: $radius-sm;

        &.visit {
          background: $primary-light;
          color: $primary;
        }
        &.vaccine {
          background: #F6FFED;
          color: #52C41A;
        }
        &.deworm {
          background: #F9F0FF;
          color: #722ED1;
        }
        &.exam {
          background: #E6F7FF;
          color: #1890FF;
        }
      }
    }

    .item-title {
      font-size: $font-base;
      font-weight: 600;
      color: $text-main;
      margin-bottom: 8rpx;
    }

    .item-meta {
      display: flex;
      gap: 20rpx;
      font-size: $font-xs;
      color: $text-secondary;
      margin-bottom: 10rpx;

      .meta-weight {
        color: $primary-dark;
      }
    }

    .item-desc {
      font-size: $font-xs;
      color: $text-regular;
      background: #F9F9F9;
      padding: 12rpx 16rpx;
      border-radius: $radius-sm;
      line-height: 1.4;
      margin-bottom: 10rpx;
    }

    .item-more {
      text-align: right;

      .more-link {
        font-size: $font-xs;
        color: $primary;
        font-weight: 500;
      }
    }
  }
}
</style>
