<template>
  <el-card class="queue-panel-card" shadow="hover">
    <!-- 面板头部 -->
    <template #header>
      <div class="panel-header">
        <div class="room-info">
          <div class="room-title">
            <span class="room-badge">{{ room.roomNumber }}</span>
            <span class="room-name">{{ room.roomName }}</span>
          </div>
          <div class="doctor-badge">
            <el-icon><User /></el-icon>
            <span>{{ room.doctorName || '暂未安排医生' }}</span>
          </div>
        </div>
        <div class="status-indicator">
          <el-tag :type="room.currentTicket ? 'success' : 'info'" size="small" effect="dark">
            {{ room.currentTicket ? '诊疗中' : '空闲中' }}
          </el-tag>
        </div>
      </div>
    </template>

    <!-- 当前就诊卡片 -->
    <div class="current-ticket-zone">
      <div class="zone-label">当前呼叫 / 接诊中</div>
      <div v-if="room.currentTicket" class="current-ticket-card">
        <div class="ticket-number">{{ room.currentTicket.ticketNumber }}</div>
        <div class="ticket-pet">
          <span class="pet-name">{{ room.currentTicket.petName }}</span>
          <span class="owner-name">({{ room.currentTicket.ownerName }})</span>
        </div>
        <div class="call-badge">
          已呼叫 {{ room.currentTicket.callCount || 1 }} 次
          <span v-if="room.currentTicket.callCount >= 2" class="warning-text"> (再呼未到将转过号)</span>
        </div>
      </div>
      <div v-else class="empty-current">
        <el-icon class="empty-icon"><CoffeeCup /></el-icon>
        <span>当前无就诊患者，请呼叫下一位</span>
      </div>
    </div>

    <!-- 快捷操作栏 -->
    <div class="action-bar">
      <el-button
        type="primary"
        size="large"
        :icon="Microphone"
        :loading="loadingCall"
        @click="$emit('call-next', room)"
      >
        呼叫下一位
      </el-button>

      <el-button
        type="warning"
        size="default"
        :disabled="!room.currentTicket"
        :icon="RefreshRight"
        @click="$emit('recall', room.currentTicket)"
      >
        重新呼叫
      </el-button>

      <el-button
        type="danger"
        size="default"
        plain
        :disabled="!room.currentTicket"
        :icon="DArrowRight"
        @click="$emit('skip', room.currentTicket)"
      >
        顺延过号
      </el-button>
    </div>

    <!-- 等候队列列表 -->
    <div class="waiting-queue-section">
      <div class="queue-header">
        <span class="title">候诊队列</span>
        <el-tag size="small" type="primary" round>{{ room.waitingList ? room.waitingList.length : 0 }} 位等候</el-tag>
      </div>

      <div class="queue-list" v-if="room.waitingList && room.waitingList.length">
        <div
          v-for="(item, index) in room.waitingList"
          :key="item.id || item.ticketNumber"
          class="queue-item"
        >
          <div class="queue-index">{{ index + 1 }}</div>
          <div class="queue-info">
            <span class="q-ticket">{{ item.ticketNumber }}</span>
            <span class="q-pet">{{ item.petName }}</span>
            <span class="q-breed" v-if="item.breed">({{ item.breed }})</span>
          </div>
          <div class="queue-time">{{ item.appointTimeSlot || '现场号' }}</div>
        </div>
      </div>

      <div v-else class="empty-waiting">
        <span>当前暂无候诊患者</span>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { User, Microphone, RefreshRight, DArrowRight, CoffeeCup } from '@element-plus/icons-vue'

defineProps({
  room: {
    type: Object,
    required: true,
    default: () => ({})
  },
  loadingCall: {
    type: Boolean,
    default: false
  }
})

defineEmits(['call-next', 'recall', 'skip'])
</script>

<style scoped lang="scss">
.queue-panel-card {
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  display: flex;
  flex-direction: column;
  transition: transform 0.2s, box-shadow 0.2s;

  &:hover {
    box-shadow: 0 4px 12px rgba(37, 99, 235, 0.08);
  }

  :deep(.el-card__header) {
    padding: 14px 16px;
    background-color: #f8fafc;
    border-bottom: 1px solid #f1f5f9;
  }

  :deep(.el-card__body) {
    padding: 16px;
    flex: 1;
    display: flex;
    flex-direction: column;
  }
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .room-info {
    .room-title {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;

      .room-badge {
        background-color: #2563eb;
        color: #fff;
        font-weight: 700;
        font-size: 13px;
        padding: 2px 8px;
        border-radius: 4px;
      }

      .room-name {
        font-size: 16px;
        font-weight: 700;
        color: #0f172a;
      }
    }

    .doctor-badge {
      display: flex;
      align-items: center;
      gap: 4px;
      font-size: 12px;
      color: #64748b;
    }
  }
}

.current-ticket-zone {
  background: linear-gradient(135deg, #eff6ff 0%, #dbeafe 100%);
  border: 1px solid #bfdbfe;
  border-radius: 8px;
  padding: 14px;
  text-align: center;
  margin-bottom: 16px;

  .zone-label {
    font-size: 12px;
    color: #1e40af;
    font-weight: 600;
    margin-bottom: 8px;
    text-transform: uppercase;
    letter-spacing: 0.5px;
  }

  .current-ticket-card {
    .ticket-number {
      font-size: 32px;
      font-weight: 800;
      color: #1d4ed8;
      letter-spacing: 2px;
      line-height: 1.2;
    }

    .ticket-pet {
      margin-top: 4px;
      font-size: 15px;
      color: #1e293b;
      font-weight: 600;

      .owner-name {
        font-size: 13px;
        color: #64748b;
        font-weight: 400;
        margin-left: 4px;
      }
    }

    .call-badge {
      margin-top: 6px;
      font-size: 12px;
      color: #2563eb;

      .warning-text {
        color: #dc2626;
        font-weight: 600;
      }
    }
  }

  .empty-current {
    padding: 16px 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    color: #94a3b8;
    font-size: 13px;

    .empty-icon {
      font-size: 28px;
      color: #cbd5e1;
    }
  }
}

.action-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;

  .el-button {
    flex: 1;
    padding: 8px 10px;
  }
}

.waiting-queue-section {
  flex: 1;
  display: flex;
  flex-direction: column;

  .queue-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-bottom: 8px;
    border-bottom: 1px solid #e2e8f0;
    margin-bottom: 8px;

    .title {
      font-size: 13px;
      font-weight: 600;
      color: #334155;
    }
  }

  .queue-list {
    flex: 1;
    max-height: 220px;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 6px;

    .queue-item {
      display: flex;
      align-items: center;
      padding: 6px 10px;
      background-color: #f8fafc;
      border: 1px solid #f1f5f9;
      border-radius: 6px;
      font-size: 13px;

      .queue-index {
        width: 20px;
        font-weight: 700;
        color: #94a3b8;
      }

      .queue-info {
        flex: 1;
        display: flex;
        gap: 6px;
        align-items: center;

        .q-ticket {
          font-weight: 600;
          color: #2563eb;
        }

        .q-pet {
          font-weight: 500;
          color: #1e293b;
        }

        .q-breed {
          color: #64748b;
          font-size: 12px;
        }
      }

      .queue-time {
        font-size: 12px;
        color: #94a3b8;
      }
    }
  }

  .empty-waiting {
    padding: 24px 0;
    text-align: center;
    font-size: 12px;
    color: #94a3b8;
  }
}
</style>
