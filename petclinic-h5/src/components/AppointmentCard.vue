<template>
  <view class="appoint-card" @tap="handleDetail">
    <view class="appoint-card__header">
      <view class="dept-info">
        <text class="dept-name">{{ appointment.deptName || '全科门诊' }}</text>
        <text class="room-tag" v-if="appointment.roomName">{{ appointment.roomName }}</text>
      </view>
      <view class="status-badge" :class="statusClass">
        {{ appointment.statusText || getStatusText(appointment.status) }}
      </view>
    </view>

    <view class="appoint-card__body">
      <view class="row">
        <text class="label">就诊宠物：</text>
        <text class="val pet-name">
          {{ appointment.petSpecies === 'cat' ? '🐱' : '🐶' }} {{ appointment.petName || '宠物' }}
        </text>
      </view>
      <view class="row">
        <text class="label">主治兽医：</text>
        <text class="val">{{ appointment.doctorName || '接诊医生' }} ({{ appointment.doctorTitle || '执业兽医师' }})</text>
      </view>
      <view class="row">
        <text class="label">预约时间：</text>
        <text class="val highlight">{{ appointment.appointDate }} {{ appointment.timeSlot }}</text>
      </view>
      <view class="row" v-if="appointment.chiefComplaint">
        <text class="label">预约主诉：</text>
        <text class="val complaint">{{ appointment.chiefComplaint }}</text>
      </view>
    </view>

    <view class="appoint-card__footer" @tap.stop>
      <view class="appoint-no">单号: {{ appointment.appointNo || ('AP' + appointment.id) }}</view>
      <view class="btn-group">
        <button
          v-if="appointment.status === 0 && appointment.canCancel !== false"
          class="btn-sm btn-cancel"
          @tap="handleCancel"
        >
          取消预约
        </button>
        <button
          v-if="appointment.status === 0"
          class="btn-sm btn-checkin"
          @tap="handleCheckIn"
        >
          到店签到
        </button>
        <button
          v-if="appointment.status === 1"
          class="btn-sm btn-queue"
          @tap="handleQueue"
        >
          查看排队
        </button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  appointment: {
    type: Object,
    required: true,
    default: () => ({})
  }
})

const emit = defineEmits(['click', 'cancel', 'checkIn', 'queue'])

const statusClass = computed(() => {
  const s = props.appointment.status
  switch (s) {
    case 0: return 'status-pending'
    case 1: return 'status-waiting'
    case 2: return 'status-visiting'
    case 3: return 'status-paying'
    case 4: return 'status-done'
    case 5: return 'status-cancelled'
    case 6: return 'status-missed'
    default: return 'status-pending'
  }
})

function getStatusText(status) {
  const map = {
    0: '待到店就诊',
    1: '候诊排队中',
    2: '诊室接诊中',
    3: '待缴费',
    4: '就诊已完成',
    5: '已取消',
    6: '爽约未到'
  }
  return map[status] || '处理中'
}

function handleDetail() {
  emit('click', props.appointment)
}

function handleCancel() {
  emit('cancel', props.appointment)
}

function handleCheckIn() {
  emit('checkIn', props.appointment)
}

function handleQueue() {
  emit('queue', props.appointment)
}
</script>

<style lang="scss" scoped>
.appoint-card {
  background: #ffffff;
  border-radius: $radius-lg;
  padding: 24rpx;
  margin-bottom: 24rpx;
  box-shadow: $shadow-base;

  &__header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-bottom: 16rpx;
    border-bottom: 1rpx solid $border-color;
    margin-bottom: 16rpx;

    .dept-info {
      display: flex;
      align-items: center;

      .dept-name {
        font-size: $font-md;
        font-weight: 600;
        color: $text-main;
        margin-right: 12rpx;
      }

      .room-tag {
        font-size: $font-xs;
        background: #F0F5FF;
        color: #2F54EB;
        padding: 2rpx 12rpx;
        border-radius: $radius-sm;
      }
    }

    .status-badge {
      font-size: $font-xs;
      padding: 4rpx 16rpx;
      border-radius: $radius-round;
      font-weight: 500;

      &.status-pending {
        background: $primary-light;
        color: $primary;
      }
      &.status-waiting {
        background: #E6F7FF;
        color: #1890FF;
      }
      &.status-visiting {
        background: #F9F0FF;
        color: #722ED1;
      }
      &.status-paying {
        background: #FFFBE6;
        color: #FAAD14;
      }
      &.status-done {
        background: #F6FFED;
        color: #52C41A;
      }
      &.status-cancelled {
        background: #F5F5F5;
        color: #8C8C8C;
      }
      &.status-missed {
        background: #FFF1F0;
        color: #FF4D4F;
      }
    }
  }

  &__body {
    .row {
      display: flex;
      font-size: $font-base;
      margin-bottom: 10rpx;
      line-height: 1.4;

      .label {
        color: $text-secondary;
        width: 150rpx;
        flex-shrink: 0;
      }

      .val {
        color: $text-regular;
        flex: 1;

        &.highlight {
          color: $primary-dark;
          font-weight: 600;
        }

        &.complaint {
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }
    }
  }

  &__footer {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 20rpx;
    padding-top: 16rpx;
    border-top: 1rpx solid $border-color;

    .appoint-no {
      font-size: $font-xs;
      color: $text-placeholder;
    }

    .btn-group {
      display: flex;
      gap: 16rpx;

      .btn-sm {
        height: 56rpx;
        line-height: 54rpx;
        font-size: $font-xs;
        padding: 0 24rpx;
        border-radius: $radius-round;
        margin: 0;

        &.btn-cancel {
          background: #ffffff;
          border: 1rpx solid #D9D9D9;
          color: $text-regular;
        }

        &.btn-checkin {
          background: $primary;
          color: #ffffff;
          border: none;
        }

        &.btn-queue {
          background: #1890FF;
          color: #ffffff;
          border: none;
        }
      }
    }
  }
}
</style>
