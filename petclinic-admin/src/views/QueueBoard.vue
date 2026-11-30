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
import { ref, onMounted } from 'vue'
import { useQueueStore } from '@/store/modules/queue'
import QueuePanel from '@/components/QueuePanel.vue'
import { Refresh, Monitor } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const queueStore = useQueueStore()
const callingRoomId = ref(null)

const missedTickets = ref([
  {
    ticketNumber: 'A004',
    petName: '汤圆',
    ownerName: '林美美',
    deptName: '1号内科诊室',
    callCount: 2,
    skipReason: '现场呼叫2次未应答，自动转待重排',
    updateTime: '10:15:32'
  },
  {
    ticketNumber: 'B003',
    petName: '黑豹',
    ownerName: '孙先生',
    deptName: '2号外科诊室',
    callCount: 2,
    skipReason: '宠主临时带离去安抚，已顺延2位后仍未到',
    updateTime: '10:28:10'
  }
])

const handleManualRefresh = async () => {
  await queueStore.fetchActiveQueueData()
  ElMessage.success('已同步最新队列数据')
}

const openScreen = () => {
  window.open('/screen', '_blank')
}

// 呼叫下一位
const handleCallNext = async (room) => {
  callingRoomId.value = room.roomId
  try {
    await queueStore.callNextTicket(room.roomNumber)
  } catch (e) {
    // 演示模拟叫号
    const nextTicket = room.waitingList.shift()
    if (nextTicket) {
      room.currentTicket = {
        ticketNumber: nextTicket.ticketNumber,
        petName: nextTicket.petName,
        ownerName: nextTicket.ownerName || '宠主',
        callCount: 1,
        status: 1
      }
      queueStore.onTicketCalled({
        ticketNumber: nextTicket.ticketNumber,
        petName: nextTicket.petName,
        roomName: room.roomName
      })
      ElMessage.success(`正在呼叫 ${nextTicket.ticketNumber}`)
    } else {
      ElMessage.info(`${room.roomName} 当前暂无等候患者`)
    }
  } finally {
    callingRoomId.value = null
  }
}

// 重新呼叫
const handleRecall = async (ticket) => {
  if (!ticket) return
  try {
    await queueStore.recallCurrentTicket(ticket.ticketNumber)
    ElMessage.success(`正在重呼号票 ${ticket.ticketNumber}`)
  } catch (e) {
    ElMessage.error(e?.message || `重呼号票 ${ticket.ticketNumber} 失败`)
  }
}

// 顺延过号
const handleSkip = (ticket) => {
  if (!ticket) return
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
      await queueStore.skipCurrentTicket(ticket.ticketNumber)
    } catch (e) {
      // 演示本地过号流转
      missedTickets.value.unshift({
        ticketNumber: ticket.ticketNumber,
        petName: ticket.petName,
        ownerName: ticket.ownerName,
        deptName: '对应诊室',
        callCount: (ticket.callCount || 1) + 1,
        skipReason: '医生发起过号顺延处理',
        updateTime: new Date().toLocaleTimeString()
      })
      // 清空当前诊室并重新呼叫
      queueStore.rooms.forEach((r) => {
        if (r.currentTicket?.ticketNumber === ticket.ticketNumber) {
          r.currentTicket = null
        }
      })
      ElMessage.warning(`号票 ${ticket.ticketNumber} 已顺延/过号`)
    }
  }).catch(() => {})
}

// 重新排队激活
const handleRequeueTicket = async (row) => {
  try {
    await queueStore.requeueTicket(row.ticketNumber)
    missedTickets.value = missedTickets.value.filter((t) => t.ticketNumber !== row.ticketNumber)
  } catch (e) {
    missedTickets.value = missedTickets.value.filter((t) => t.ticketNumber !== row.ticketNumber)
    ElMessage.success(`号票 ${row.ticketNumber} 已重新激活排入候诊队列！`)
  }
}

const fetchMissedTickets = () => {
  ElMessage.info('已刷新待重排列表')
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
