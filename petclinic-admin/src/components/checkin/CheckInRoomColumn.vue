<template>
  <section class="clinic-room-column mp-card">
    <header class="room-column-head" :class="accentClass">
      <div class="room-title-row">
        <div class="room-name">
          <span class="status-dot online"></span>
          <h3>{{ room.roomName }}</h3>
        </div>
        <span class="doc-badge">{{ room.doctorName }}</span>
      </div>
      <div class="room-metrics-sub">
        <span>候诊 <strong class="num-tabular">{{ waitingList.length }}</strong> 位</span>
        <el-divider direction="vertical" />
        <span>预计等候 <strong class="num-tabular">{{ waitingList.length * 6 }}</strong> min</span>
      </div>
    </header>

    <div class="room-current-anchor">
      <div v-if="room.currentTicket" class="calling-patient-card">
        <div class="anchor-tag-row">
          <VisitStatusPill :status="room.currentTicket.status === 1 ? 'CALLING' : 'IN_CONSULTATION'" />
          <span class="call-count-chip num-tabular">呼叫 {{ room.currentTicket.callCount || 1 }} 次</span>
        </div>
        <div class="pet-ticket-hero">
          <span class="ticket-big num-tabular">{{ room.currentTicket.ticketNumber }}</span>
          <span class="pet-hero-name">{{ room.currentTicket.petName }}</span>
          <span class="species-desc" v-if="room.currentTicket.species">({{ room.currentTicket.species }})</span>
        </div>
        <div class="anchor-actions">
          <el-button size="small" type="primary" plain @click="$emit('recall', room.currentTicket)">再次呼叫</el-button>
          <el-button size="small" type="danger" plain @click="$emit('skip', room.currentTicket)">顺延/过号</el-button>
          <el-button size="small" type="success" plain :loading="calling" @click="$emit('call-next', room)">下一位</el-button>
        </div>
      </div>

      <div v-else class="empty-anchor-state">
        <span>💤 诊室空闲，等待叫号</span>
        <el-button size="small" type="primary" :loading="calling" @click="$emit('call-next', room)">
          呼叫下一位
        </el-button>
      </div>
    </div>

    <div class="queue-scroll-stream">
      <div class="stream-title">候诊队列 ({{ waitingList.length }})</div>
      <div
        v-for="(item, idx) in waitingList"
        :key="item.ticketId || item.ticketNumber || idx"
        class="stream-queue-card"
      >
        <div class="card-line-top">
          <span class="ticket-badge num-tabular">{{ item.ticketNumber }}</span>
          <span class="pet-title">{{ item.breed === '猫' ? '🐱' : '🐾' }} {{ item.petName }}</span>
          <span class="origin-tag appoint">候诊中</span>
        </div>
        <div class="card-line-bottom">
          <span class="wait-time">已等 {{ item.waitMinutes ?? (idx + 1) * 4 }} min</span>
          <span class="owner-hint">宠主：{{ item.ownerName || '--' }}</span>
        </div>
      </div>
      <div v-if="waitingList.length === 0" class="stream-empty">暂无排队患者</div>
    </div>

    <footer class="passed-revive-footer" :class="{ 'has-passed': passedList.length > 0 }">
      <div class="passed-toggle-bar" @click="passedOpen = !passedOpen">
        <span class="title">⚠️ 已过号复活槽 ({{ passedList.length }})</span>
        <span class="arrow">{{ passedOpen ? '▼' : '▲' }}</span>
      </div>
      <div v-show="passedOpen && passedList.length > 0" class="passed-card-list">
        <div v-for="p in passedList" :key="p.ticketId || p.ticketNumber" class="passed-row">
          <span class="ticket num-tabular">{{ p.ticketNumber }} {{ p.petName }}</span>
          <el-button size="small" type="warning" @click="$emit('requeue', p)">
            ↻ 重新排队激活
          </el-button>
        </div>
      </div>
    </footer>
  </section>
</template>

<script setup>
import { ref, computed } from 'vue'
import VisitStatusPill from '@/components/medipaw/VisitStatusPill.vue'

const props = defineProps({
  room: { type: Object, required: true },
  passedList: { type: Array, default: () => [] },
  index: { type: Number, default: 0 },
  calling: { type: Boolean, default: false }
})

defineEmits(['call-next', 'recall', 'skip', 'requeue'])

const passedOpen = ref(true)
const waitingList = computed(() => props.room.waitingList || [])
const accentClass = computed(() => `room-${(props.index % 3) + 1}`)
</script>

<style scoped lang="scss">
.clinic-room-column {
  border-radius: var(--mp-radius-card, 14px);
  display: flex;
  flex-direction: column;
  min-height: 420px;
  max-height: calc(100dvh - 180px);
  overflow: hidden;

  .room-column-head {
    padding: 12px 14px;
    border-bottom: 1px solid var(--el-border-color);

    &.room-1 { border-top: 3px solid #0D7A6F; }
    &.room-2 { border-top: 3px solid #0891B2; }
    &.room-3 { border-top: 3px solid #059669; }

    .room-title-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;

      .room-name {
        display: flex;
        align-items: center;
        gap: 6px;

        .status-dot {
          width: 8px;
          height: 8px;
          border-radius: 50%;
          background: #059669;
        }

        h3 {
          margin: 0;
          font-size: 14px;
          font-weight: 600;
          color: #0F172A;
        }
      }

      .doc-badge {
        font-size: 11px;
        color: #475569;
        background: #F1F5F9;
        padding: 2px 6px;
        border-radius: 4px;
      }
    }

    .room-metrics-sub {
      font-size: 11px;
      color: #64748B;
      strong { color: #0F172A; }
    }
  }

  .room-current-anchor {
    padding: 10px 12px;
    background: #F8FAFC;
    border-bottom: 1px solid #E2E8F0;

    .calling-patient-card {
      background: #E6F4F1;
      border: 1px solid #A7D7D2;
      border-radius: 8px;
      padding: 8px 10px;

      .anchor-tag-row {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 6px;

        .call-count-chip {
          font-size: 11px;
          color: #0D7A6F;
          font-weight: 600;
        }
      }

      .pet-ticket-hero {
        display: flex;
        align-items: baseline;
        gap: 8px;
        margin-bottom: 8px;

        .ticket-big {
          font-size: 22px;
          font-weight: 800;
          color: #0D7A6F;
        }
        .pet-hero-name {
          font-size: 15px;
          font-weight: 700;
          color: #0F172A;
        }
        .species-desc {
          font-size: 12px;
          color: #64748B;
        }
      }

      .anchor-actions {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
      }
    }

    .empty-anchor-state {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 8px 0;
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .queue-scroll-stream {
    flex: 1;
    overflow-y: auto;
    padding: 10px 12px;

    .stream-title {
      font-size: 11px;
      font-weight: 600;
      color: #64748B;
      margin-bottom: 8px;
    }

    .stream-queue-card {
      padding: 8px 10px;
      border-radius: 6px;
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      margin-bottom: 6px;

      .card-line-top {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 4px;

        .ticket-badge {
          font-size: 12px;
          font-weight: 700;
          color: #0F172A;
          background: #E2E8F0;
          padding: 1px 5px;
          border-radius: 4px;
        }
        .pet-title {
          font-size: 12px;
          font-weight: 600;
          color: #1E293B;
          flex: 1;
          margin-left: 6px;
        }
        .origin-tag {
          font-size: 10px;
          padding: 1px 4px;
          border-radius: 3px;
          background: #ECFDF5;
          color: #059669;
        }
      }

      .card-line-bottom {
        display: flex;
        justify-content: space-between;
        align-items: center;
        font-size: 11px;
        color: #64748B;
      }
    }

    .stream-empty {
      text-align: center;
      padding: 24px 0;
      font-size: 12px;
      color: #CBD5E1;
    }
  }

  .passed-revive-footer {
    background: #FAFAFA;
    border-top: 1px solid #F1F5F9;
    font-size: 11px;

    &.has-passed {
      background: #FEF2F2;
      border-color: #FCA5A5;
    }

    .passed-toggle-bar {
      padding: 6px 12px;
      display: flex;
      justify-content: space-between;
      cursor: pointer;
      color: #DC2626;
      font-weight: 600;
    }

    .passed-card-list {
      padding: 6px 12px 10px;
      display: flex;
      flex-direction: column;
      gap: 6px;

      .passed-row {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 4px 6px;
        background: #ffffff;
        border-radius: 4px;
        border: 1px solid #FCA5A5;
      }
    }
  }
}

@media (max-width: 1220px) {
  .clinic-room-column { max-height: 560px; }
}

@media (max-width: 720px) {
  .clinic-room-column { max-height: none; min-height: 320px; }
}
</style>
