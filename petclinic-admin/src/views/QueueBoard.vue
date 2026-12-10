<template>
  <div class="app-container queue-board-page">
    <!-- 顶部状态栏与大屏快捷跳转 -->
    <div class="board-top-bar">
      <div class="title-zone">
        <h2>3 诊室并行叫号调度中心</h2>
        <span class="sub-text">
          规则遵循：过号顺延2位；呼叫2次未到转“待重排”；免登录大屏实时同态联动
        </span>
      </div>

      <div class="action-zone">
        <el-tag
          :type="queueStore.isOnline ? 'success' : (queueStore.isDegraded ? 'warning' : 'info')"
          size="large"
          effect="dark"
          class="ws-tag"
        >
          {{ queueStore.isOnline ? '🟢 WebSocket 实时在线' : (queueStore.isDegraded ? '🟡 降级 3秒轮询中' : '⚪ 连接中') }}
        </el-tag>

        <el-button type="primary" plain :icon="Refresh" @click="handleManualRefresh">
          刷新队列
        </el-button>

        <el-button type="success" :icon="Monitor" @click="openScreen">
          投屏大屏视图
        </el-button>
      </div>
    </div>

    <!-- 3 个诊室叫号面板（并列排布） -->
    <el-row :gutter="18" class="panels-row">
      <el-col
        v-for="room in queueStore.rooms"
        :key="room.roomId"
        :xs="24"
        :md="8"
      >
        <QueuePanel
          :room="room"
          :loading-call="callingRoomId === room.roomId"
          @call-next="handleCallNext"
          @recall="handleRecall"
          @skip="handleSkip"
        />
      </el-col>
    </el-row>

    <!-- 底部：已过号/待重排患者管理表 -->
    <el-card class="table-card missed-table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span>待重排 / 已过号患者专区 ({{ missedTickets.length }})</span>
            <span class="tip-text">呼叫两次以上未到者自动移入此列表，前台可人工核实后一键恢复排队</span>
          </div>
          <el-button type="primary" link size="small" @click="fetchMissedTickets">
            刷新
          </el-button>
        </div>
      </template>

      <el-table :data="missedTickets" stripe border style="width: 100%">
        <el-table-column prop="ticketNumber" label="排队票号" width="100">
          <template #default="{ row }">
            <span class="ticket-badge">{{ row.ticketNumber }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="petName" label="宠物姓名" width="120" />
        <el-table-column prop="ownerName" label="宠主姓名" width="120" />
        <el-table-column prop="deptName" label="诊室科室" width="150" />
        <el-table-column prop="callCount" label="呼叫次数" width="100">
          <template #default="{ row }">
            <el-tag type="danger" size="small">{{ row.callCount }} 次未到</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="skipReason" label="过号原因" min-width="160" />
        <el-table-column prop="updateTime" label="过号处理时间" width="160" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              type="warning"
              link
              size="small"
              @click="handleRequeueTicket(row)"
            >
              重新激活排队
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useQueueStore } from '@/store/modules/queue'
import QueuePanel from '@/components/QueuePanel.vue'
import { Refresh, Monitor } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const queueStore = useQueueStore()
const callingRoomId = ref(null)

const missedTickets = computed(() => queueStore.passedList || [])

const handleManualRefresh = async () => {
  await queueStore.fetchActiveQueueData()
  if (queueStore.loadError) {
    ElMessage.error(queueStore.loadError)
  } else {
    ElMessage.success('已同步最新队列数据')
  }
}

const openScreen = () => {
  window.open('/screen', '_blank')
}

// 呼叫下一位
const handleCallNext = async (room) => {
  callingRoomId.value = room.roomId
  try {
    await queueStore.callNextTicket(room)
  } catch (e) {
    ElMessage.error(e?.message || `${room.roomName} 呼叫下一位失败`)
  } finally {
    callingRoomId.value = null
  }
}

// 重新呼叫
const handleRecall = async (ticket) => {
  if (!ticket || !ticket.ticketId) {
    ElMessage.warning('未找到有效的队列票据 ID')
    return
  }
  try {
    await queueStore.recallCurrentTicket(ticket.ticketId)
  } catch (e) {
    ElMessage.error(e?.message || `重呼号票 ${ticket.ticketNumber} 失败`)
  }
}

// 顺延过号
const handleSkip = (ticket) => {
  if (!ticket || !ticket.ticketId) {
    ElMessage.warning('未找到有效的队列票据 ID')
    return
  }
  ElMessageBox.confirm(
    `确定要办理号票 ${ticket.ticketNumber} (${ticket.petName}) 的顺延过号吗？系统将自动后延2位；若累计呼叫>=2次将转入待重排专区。`,
    '过号处理确认',
    {
      confirmButtonText: '确认过号',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      await queueStore.skipCurrentTicket(ticket.ticketId)
    } catch (e) {
      ElMessage.error(e?.message || '办理顺延过号失败')
    }
  }).catch(() => {})
}

// 重新排队激活
const handleRequeueTicket = async (row) => {
  if (!row || !row.ticketId) {
    ElMessage.warning('未找到有效的队列票据 ID')
    return
  }
  try {
    await queueStore.requeueTicket(row.ticketId)
  } catch (e) {
    ElMessage.error(e?.message || '重新激活排队失败')
  }
}

const fetchMissedTickets = async () => {
  await queueStore.fetchActiveQueueData()
  if (queueStore.loadError) {
    ElMessage.error(queueStore.loadError)
  } else {
    ElMessage.info('已同步最新待重排名单')
  }
}

onMounted(() => {
  queueStore.fetchActiveQueueData()
})
</script>

<style scoped lang="scss">
.board-top-bar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px 16px;
  background: var(--mp-aura-surface, #ffffff);
  padding: 16px 20px;
  border-radius: var(--mp-radius-card, 14px);
  border: 1px solid var(--mp-aura-border, #e2e8f0);
  box-shadow: var(--mp-aura-shadow-sm);
  margin-bottom: 18px;

  .title-zone {
    min-width: 0;
    flex: 1 1 260px;

    h2 {
      margin: 0 0 4px 0;
      font-size: clamp(16px, 1.4vw, 19px);
      font-weight: 800;
      color: #0f172a;
    }
    .sub-text {
      font-size: 12.5px;
      color: #64748b;
    }
  }

  .action-zone {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;

    .ws-tag {
      font-weight: 600;
    }
  }
}

.panels-row {
  margin-bottom: 18px;
  row-gap: 14px;
}

.missed-table-card {
  border-radius: var(--mp-radius-card, 14px);

  .card-header {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .header-left {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  .tip-text {
    font-size: 12px;
    color: #94a3b8;
    font-weight: normal;
  }

  .ticket-badge {
    font-weight: 700;
    color: #dc2626;
  }
}
</style>
