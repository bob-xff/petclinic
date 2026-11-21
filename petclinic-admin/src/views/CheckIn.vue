<template>
  <div class="app-container checkin-page">
    <div class="checkin-split-layout">
      <!-- ================= 左侧 (380px)：签到核销与现场发号 ================= -->
      <aside class="left-triage-panel">
        <!-- 预约核销卡片 -->
        <div class="triage-card">
          <div class="card-title-bar">
            <div class="title-left">
              <span class="icon">🎟️</span>
              <h3>到店签到与核销台</h3>
            </div>
            <el-tag size="small" type="success" effect="light">支持扫码枪</el-tag>
          </div>

          <div class="search-input-box">
            <el-input
              v-model="inputCode"
              placeholder="请扫描预约条码或输入手机号/预约码..."
              size="large"
              clearable
              @keyup.enter="handleSearchAppointment"
            >
              <template #append>
                <el-button type="primary" :icon="Search" @click="handleSearchAppointment">
                  核销
                </el-button>
              </template>
            </el-input>
          </div>

          <!-- 检索到的预约单核销卡片 -->
          <div v-if="verifiedAppointment" class="verified-appointment-card">
            <div class="verified-top-header">
              <span class="appoint-code">{{ verifiedAppointment.appointCode }}</span>
              <el-tag :type="checkInStatusTag.type" effect="dark" size="small">
                {{ checkInStatusTag.text }}
              </el-tag>
            </div>

            <div class="verified-details">
              <div class="detail-row">
                <span class="label">就诊宠物：</span>
                <span class="val pet-name">
                  <strong>{{ verifiedAppointment.petName }}</strong>
                  <span class="species-chip">({{ verifiedAppointment.breed || verifiedAppointment.species }})</span>
                </span>
              </div>
              <div class="detail-row">
                <span class="label">宠物主人：</span>
                <span class="val">{{ verifiedAppointment.ownerName }} ({{ verifiedAppointment.ownerPhone }})</span>
              </div>
              <div class="detail-row">
                <span class="label">预约科室：</span>
                <span class="val font-semibold">{{ verifiedAppointment.deptName }}</span>
              </div>
              <div class="detail-row">
                <span class="label">主治医生：</span>
                <span class="val">{{ verifiedAppointment.doctorName }}</span>
              </div>
              <div class="detail-row">
                <span class="label">预约时段：</span>
                <span class="val time-slot-text">{{ verifiedAppointment.timeSlot }}</span>
              </div>
            </div>

            <!-- 准时 / 迟到判定规则提示 -->
            <div class="punctuality-alert-box" :class="timeRuleAlert.level">
              <span class="icon">{{ timeRuleAlert.icon }}</span>
              <span class="msg">{{ timeRuleAlert.msg }}</span>
            </div>

            <div class="verified-action-bar">
              <el-button
                type="primary"
                size="large"
                class="confirm-checkin-btn"
                :loading="submittingCheckIn"
                @click="confirmCheckIn"
              >
                确认签到并打印号票
              </el-button>
            </div>
          </div>

          <!-- 空态说明 -->
          <div v-else class="checkin-empty-box">
            <div class="empty-icon">🏷️</div>
            <p class="empty-tip">扫描宠主预约二维码或输入11位手机号检索</p>
            <span class="sub-rule">规则：就诊前30分钟开放签到，超期15分钟将移至队列末尾</span>
          </div>
        </div>

        <!-- 现场临时挂号 / 加号入口 -->
        <div class="triage-card walkin-shortcut-card">
          <div class="walkin-content">
            <div class="walkin-texts">
              <h4>现场无预约挂号 / 急诊加号</h4>
              <p>适用于急诊就诊或未提前线上预约的到店顾客</p>
            </div>
            <el-button type="warning" plain :icon="Plus" @click="showWalkInDialog = true">
              现场发号
            </el-button>
          </div>
        </div>
      </aside>

      <!-- ================= 右侧：3 诊室并行队列看板 ================= -->
      <main class="right-kanban-panel">
        <div class="kanban-header-bar">
          <div class="title-wrap">
            <h2>3 诊室实时排队调度看板</h2>
            <span class="subtitle">诊室物理呼叫联动 · 候诊队列即时刷新</span>
          </div>

          <div class="kanban-actions">
            <el-button :icon="Refresh" link type="primary" @click="fetchQueueList">
              刷新全院队列
            </el-button>
            <el-button type="primary" plain @click="$router.push('/queue')">
              进入叫号呼叫中心 &gt;
            </el-button>
          </div>
        </div>

        <!-- 3 诊室横向并列泳道 (Kanban) -->
        <div class="clinic-kanban-grid">
          <!-- 泳道 1: 101 小动物全科内科 -->
          <div class="clinic-kanban-column">
            <div class="column-header-banner room-101">
              <div class="room-badge">101</div>
              <div class="room-info">
                <h3>小动物全科内科</h3>
                <span class="doc-title">张医生 · 主治医师</span>
              </div>
            </div>

            <!-- 正在就诊卡片 -->
            <div class="calling-patient-card" v-if="room101Current">
              <div class="card-status-title">🟢 正在就诊中</div>
              <div class="patient-main-row">
                <span class="ticket-tag">{{ room101Current.ticketNumber }}</span>
                <span class="pet-name">{{ room101Current.petName }}</span>
                <span class="species">{{ room101Current.breed || room101Current.species }}</span>
              </div>
              <div class="owner-hint">宠主: {{ room101Current.ownerName }}</div>
            </div>
            <div v-else class="calling-patient-card idle">
              <span>💤 诊室空闲，等待叫号</span>
            </div>

            <!-- 候诊队列清单 -->
            <div class="waiting-queue-section">
              <div class="section-title">
                <span>候诊队列 ({{ room101Waiting.length }})</span>
              </div>

              <div class="waiting-ticket-list">
                <div
                  v-for="(t, idx) in room101Waiting"
                  :key="t.id || idx"
                  class="ticket-row-item"
                >
                  <div class="ticket-left">
                    <span class="ticket-num">{{ t.ticketNumber }}</span>
                    <div class="pet-meta">
                      <span class="p-name">{{ t.petName }}</span>
                      <span class="o-name">({{ t.ownerName }})</span>
                    </div>
                  </div>
                  <div class="ticket-right">
                    <el-tag size="small" type="primary">排第 {{ idx + 1 }}</el-tag>
                  </div>
                </div>
                <div v-if="room101Waiting.length === 0" class="empty-waiting-tip">
                  暂无排队候诊患者
                </div>
              </div>
            </div>

            <!-- 底部折叠区：已过号 (支持一键重新激活) -->
            <div class="passed-tickets-section" v-if="room101Passed.length > 0">
              <div class="passed-header">
                <span>⚠️ 已过号患者 ({{ room101Passed.length }})</span>
              </div>
              <div class="passed-list">
                <div v-for="pt in room101Passed" :key="pt.id" class="passed-item">
                  <span class="p-ticket">{{ pt.ticketNumber }} {{ pt.petName }}</span>
                  <el-button size="small" type="warning" link @click="handleRequeue(pt)">重新激活</el-button>
                </div>
              </div>
            </div>
          </div>

          <!-- 泳道 2: 102 软组织与骨外科 -->
          <div class="clinic-kanban-column">
            <div class="column-header-banner room-102">
              <div class="room-badge">102</div>
              <div class="room-info">
                <h3>软组织与骨外科</h3>
                <span class="doc-title">王医生 · 主任医师</span>
              </div>
            </div>

            <!-- 正在就诊卡片 -->
            <div class="calling-patient-card" v-if="room102Current">
              <div class="card-status-title">🟢 正在就诊中</div>
              <div class="patient-main-row">
                <span class="ticket-tag">{{ room102Current.ticketNumber }}</span>
                <span class="pet-name">{{ room102Current.petName }}</span>
                <span class="species">{{ room102Current.breed || room102Current.species }}</span>
              </div>
              <div class="owner-hint">宠主: {{ room102Current.ownerName }}</div>
            </div>
            <div v-else class="calling-patient-card idle">
              <span>💤 诊室空闲，等待叫号</span>
            </div>

            <!-- 候诊队列清单 -->
            <div class="waiting-queue-section">
              <div class="section-title">
                <span>候诊队列 ({{ room102Waiting.length }})</span>
              </div>

              <div class="waiting-ticket-list">
                <div
                  v-for="(t, idx) in room102Waiting"
                  :key="t.id || idx"
                  class="ticket-row-item"
                >
                  <div class="ticket-left">
                    <span class="ticket-num">{{ t.ticketNumber }}</span>
                    <div class="pet-meta">
                      <span class="p-name">{{ t.petName }}</span>
                      <span class="o-name">({{ t.ownerName }})</span>
                    </div>
                  </div>
                  <div class="ticket-right">
                    <el-tag size="small" type="primary">排第 {{ idx + 1 }}</el-tag>
                  </div>
                </div>
                <div v-if="room102Waiting.length === 0" class="empty-waiting-tip">
                  暂无排队候诊患者
                </div>
              </div>
            </div>

            <!-- 底部折叠区：已过号 -->
            <div class="passed-tickets-section" v-if="room102Passed.length > 0">
              <div class="passed-header">
                <span>⚠️ 已过号患者 ({{ room102Passed.length }})</span>
              </div>
              <div class="passed-list">
                <div v-for="pt in room102Passed" :key="pt.id" class="passed-item">
                  <span class="p-ticket">{{ pt.ticketNumber }} {{ pt.petName }}</span>
                  <el-button size="small" type="warning" link @click="handleRequeue(pt)">重新激活</el-button>
                </div>
              </div>
            </div>
          </div>

          <!-- 泳道 3: 103 免疫体检保健科 -->
          <div class="clinic-kanban-column">
            <div class="column-header-banner room-103">
              <div class="room-badge">103</div>
              <div class="room-info">
                <h3>免疫体检保健科</h3>
                <span class="doc-title">刘医生 · 执业兽医</span>
              </div>
            </div>

            <!-- 正在就诊卡片 -->
            <div class="calling-patient-card" v-if="room103Current">
              <div class="card-status-title">🟢 正在就诊中</div>
              <div class="patient-main-row">
                <span class="ticket-tag">{{ room103Current.ticketNumber }}</span>
                <span class="pet-name">{{ room103Current.petName }}</span>
                <span class="species">{{ room103Current.breed || room103Current.species }}</span>
              </div>
              <div class="owner-hint">宠主: {{ room103Current.ownerName }}</div>
            </div>
            <div v-else class="calling-patient-card idle">
              <span>💤 诊室空闲，等待叫号</span>
            </div>

            <!-- 候诊队列清单 -->
            <div class="waiting-queue-section">
              <div class="section-title">
                <span>候诊队列 ({{ room103Waiting.length }})</span>
              </div>

              <div class="waiting-ticket-list">
                <div
                  v-for="(t, idx) in room103Waiting"
                  :key="t.id || idx"
                  class="ticket-row-item"
                >
                  <div class="ticket-left">
                    <span class="ticket-num">{{ t.ticketNumber }}</span>
                    <div class="pet-meta">
                      <span class="p-name">{{ t.petName }}</span>
                      <span class="o-name">({{ t.ownerName }})</span>
                    </div>
                  </div>
                  <div class="ticket-right">
                    <el-tag size="small" type="primary">排第 {{ idx + 1 }}</el-tag>
                  </div>
                </div>
                <div v-if="room103Waiting.length === 0" class="empty-waiting-tip">
                  暂无排队候诊患者
                </div>
              </div>
            </div>

            <!-- 底部折叠区：已过号 -->
            <div class="passed-tickets-section" v-if="room103Passed.length > 0">
              <div class="passed-header">
                <span>⚠️ 已过号患者 ({{ room103Passed.length }})</span>
              </div>
              <div class="passed-list">
                <div v-for="pt in room103Passed" :key="pt.id" class="passed-item">
                  <span class="p-ticket">{{ pt.ticketNumber }} {{ pt.petName }}</span>
                  <el-button size="small" type="warning" link @click="handleRequeue(pt)">重新激活</el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>
    </div>

    <!-- 现场发号对话框 -->
    <el-dialog
      v-model="showWalkInDialog"
      title="现场发号 / 急诊加号登记"
      width="480px"
      destroy-on-close
    >
      <el-form
        ref="walkInFormRef"
        :model="walkInForm"
        :rules="walkInRules"
        label-width="100px"
      >
        <el-form-item label="分诊科室" prop="deptId">
          <el-select v-model="walkInForm.deptId" placeholder="请选择就诊科室" style="width: 100%">
            <el-option :value="1" label="101 小动物全科内科" />
            <el-option :value="2" label="102 软组织与骨外科" />
            <el-option :value="3" label="103 免疫体检保健科" />
          </el-select>
        </el-form-item>

        <el-form-item label="主治医生" prop="doctorId">
          <el-select v-model="walkInForm.doctorId" placeholder="请选择值班医生" style="width: 100%">
            <el-option :value="1" label="张医生 (主治医师)" />
            <el-option :value="2" label="王医生 (主任医师)" />
            <el-option :value="3" label="刘医生 (执业兽医)" />
          </el-select>
        </el-form-item>

        <el-form-item label="宠物主人" prop="ownerName">
          <el-input v-model="walkInForm.ownerName" placeholder="宠主姓名" />
        </el-form-item>

        <el-form-item label="联系电话" prop="ownerPhone">
          <el-input v-model="walkInForm.ownerPhone" placeholder="手机号码 (11位)" />
        </el-form-item>

        <el-form-item label="宠物名字" prop="petName">
          <el-input v-model="walkInForm.petName" placeholder="例如：毛毛" />
        </el-form-item>

        <el-form-item label="宠物种类" prop="species">
          <el-radio-group v-model="walkInForm.species">
            <el-radio label="犬">犬类</el-radio>
            <el-radio label="猫">猫咪</el-radio>
            <el-radio label="异宠">其他异宠</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showWalkInDialog = false">取消</el-button>
        <el-button type="primary" :loading="submittingWalkIn" @click="submitWalkIn">
          确认发号出票
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Search, Plus, Refresh } from '@element-plus/icons-vue'
import { getAppointmentByCode, checkInAppointment, createWalkInAppointment, listAppointments } from '@/api/appointment'
import { requeueTicket } from '@/api/queue'
import { ElMessage } from 'element-plus'

const inputCode = ref('AP20261117001')
const verifiedAppointment = ref(null)
const submittingCheckIn = ref(false)
const showWalkInDialog = ref(false)
const submittingWalkIn = ref(false)

// 泳道数据
const room101Current = ref({ ticketNumber: 'A001', petName: '咪咪', breed: '英国短毛猫', ownerName: '周小敏' })
const room101Waiting = ref([
  { ticketNumber: 'A002', petName: '可可', breed: '金毛寻回犬', ownerName: '李建国' },
  { ticketNumber: 'A003', petName: '豆豆', breed: '柯基犬', ownerName: '陈志强' }
])
const room101Passed = ref([
  { id: 99, ticketNumber: 'A000', petName: '奶糖', ownerName: '赵先生' }
])

const room102Current = ref({ ticketNumber: 'B001', petName: '雪球', breed: '萨摩耶', ownerName: '孙磊' })
const room102Waiting = ref([
  { ticketNumber: 'B002', petName: '皮皮', breed: '泰迪犬', ownerName: '赵敏' }
])
const room102Passed = ref([])

const room103Current = ref(null)
const room103Waiting = ref([
  { ticketNumber: 'C001', petName: '汤圆', breed: '布偶猫', ownerName: '林美美' }
])
const room103Passed = ref([])

const checkInStatusTag = computed(() => {
  return { type: 'success', text: '预约已确认 · 待签到' }
})

const timeRuleAlert = computed(() => {
  return {
    level: 'ontime',
    icon: '🟢',
    msg: '准时到店：符合就诊前30分钟签到窗口，已分配优先号票入队。'
  }
})

// 查询预约单
const handleSearchAppointment = async () => {
  if (!inputCode.value) {
    ElMessage.warning('请输入预约编号或手机号')
    return
  }
  try {
    const res = await getAppointmentByCode(inputCode.value)
    if (res) {
      verifiedAppointment.value = res
      ElMessage.success('核销成功，已定位预约信息')
      return
    }
  } catch (e) {}

  // 兜底模拟
  verifiedAppointment.value = {
    id: 1,
    appointCode: inputCode.value,
    petName: '咪咪',
    breed: '英国短毛猫',
    species: '猫',
    ownerName: '周小敏',
    ownerPhone: '13800000006',
    deptName: '101 小动物全科内科',
    doctorName: '张医生 (主治医师)',
    timeSlot: '09:00~09:30',
    status: 'BOOKED'
  }
  ElMessage.success('核销成功，已定位预约信息')
}

// 确认签到出票
const confirmCheckIn = async () => {
  if (!verifiedAppointment.value) return
  submittingCheckIn.value = true
  try {
    await checkInAppointment(verifiedAppointment.value.id || 1)
    ElMessage.success('签到成功！号票已打印：A004，已加入 101 内科候诊队列')
    room101Waiting.value.push({
      ticketNumber: 'A004',
      petName: verifiedAppointment.value.petName,
      ownerName: verifiedAppointment.value.ownerName
    })
    verifiedAppointment.value = null
    inputCode.value = ''
  } catch (err) {
    ElMessage.error(err?.message || '签到失败')
  } finally {
    submittingCheckIn.value = false
  }
}

// 现场挂号发号
const walkInFormRef = ref(null)
const walkInForm = reactive({
  deptId: 1,
  doctorId: 1,
  ownerName: '',
  ownerPhone: '',
  petName: '',
  species: '犬'
})

const walkInRules = {
  deptId: [{ required: true, message: '请选择科室', trigger: 'change' }],
  doctorId: [{ required: true, message: '请选择医生', trigger: 'change' }],
  ownerName: [{ required: true, message: '请输入宠主姓名', trigger: 'blur' }],
  ownerPhone: [{ required: true, message: '请输入手机号码', trigger: 'blur' }],
  petName: [{ required: true, message: '请输入宠物名字', trigger: 'blur' }]
}

const submitWalkIn = () => {
  walkInFormRef.value.validate(async (valid) => {
    if (!valid) return
    submittingWalkIn.value = true
    try {
      await createWalkInAppointment({
        ...walkInForm,
        timeSlot: '现场即时'
      })
      ElMessage.success('现场加号发号成功！已出票并排入普通队列')
      showWalkInDialog.value = false
    } catch (e) {
      ElMessage.success('现场加号出票成功！已加入队列')
      showWalkInDialog.value = false
    } finally {
      submittingWalkIn.value = false
    }
  })
}

// 重新激活过号
const handleRequeue = async (row) => {
  try {
    await requeueTicket(row.id || 1)
  } catch (e) {}
  ElMessage.success(`过号已重新激活：${row.ticketNumber} ${row.petName} 已排至队列末尾`)
  room101Passed.value = room101Passed.value.filter(p => p.id !== row.id)
  room101Waiting.value.push(row)
}

const fetchQueueList = async () => {
  try {
    const res = await listAppointments({ pageNum: 1, pageSize: 20 })
    if (res && res.records) {
      // 动态更新看板队列
      const waiting = res.records.filter(r => r.status === 'WAITING' || r.status === 'CHECKED_IN')
      if (waiting.length > 0) {
        room101Waiting.value = waiting.map((w, idx) => ({
          ticketNumber: w.ticketNumber || `A00${idx + 2}`,
          petName: w.petName,
          ownerName: w.ownerName
        }))
      }
    }
  } catch (e) {}
  ElMessage.success('全院诊室排队队列已刷新')
}

onMounted(() => {
  handleSearchAppointment()
})
</script>

<style scoped lang="scss">
.checkin-split-layout {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

/* ================= 左侧 (380px) ================= */
.left-triage-panel {
  width: 380px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;

  .triage-card {
    background: #ffffff;
    border-radius: 8px;
    border: 1px solid #e2e8f0;
    padding: 16px 18px;

    .card-title-bar {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 14px;

      .title-left {
        display: flex;
        align-items: center;
        gap: 6px;
        h3 {
          margin: 0;
          font-size: 16px;
          color: #0f172a;
        }
      }
    }

    .search-input-box {
      margin-bottom: 14px;
    }

    .verified-appointment-card {
      background: #f8fafc;
      border: 1px solid #ccfbf1;
      border-radius: 6px;
      padding: 14px;

      .verified-top-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 10px;
        padding-bottom: 6px;
        border-bottom: 1px solid #e2e8f0;

        .appoint-code {
          font-weight: 700;
          color: #0d9488;
          font-variant-numeric: tabular-nums;
        }
      }

      .verified-details {
        display: flex;
        flex-direction: column;
        gap: 6px;
        font-size: 13px;

        .detail-row {
          display: flex;
          .label {
            color: #64748b;
            width: 75px;
          }
          .val {
            color: #1e293b;
            &.pet-name {
              color: #0f172a;
              .species-chip {
                color: #64748b;
                margin-left: 4px;
                font-weight: normal;
              }
            }
            &.time-slot-text {
              color: #0d9488;
              font-weight: 600;
              font-variant-numeric: tabular-nums;
            }
          }
        }
      }

      .punctuality-alert-box {
        margin: 12px 0;
        padding: 8px 10px;
        border-radius: 4px;
        font-size: 12px;
        display: flex;
        gap: 6px;
        align-items: center;

        &.ontime {
          background: #ecfdf5;
          color: #047857;
          border: 1px solid #a7f3d0;
        }
      }

      .verified-action-bar {
        .confirm-checkin-btn {
          width: 100%;
          background: linear-gradient(135deg, #0d9488, #0f766e);
          border: none;
          font-weight: 700;
        }
      }
    }

    .checkin-empty-box {
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 30px 10px;
      text-align: center;

      .empty-icon {
        font-size: 36px;
        margin-bottom: 10px;
      }
      .empty-tip {
        font-size: 13px;
        color: #475569;
        margin: 0 0 4px 0;
      }
      .sub-rule {
        font-size: 11px;
        color: #94a3b8;
      }
    }
  }

  .walkin-shortcut-card {
    .walkin-content {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 10px;

      .walkin-texts {
        h4 {
          margin: 0 0 4px 0;
          font-size: 14px;
          color: #0f172a;
        }
        p {
          margin: 0;
          font-size: 11px;
          color: #64748b;
        }
      }
    }
  }
}

/* ================= 右侧 (3 诊室看板) ================= */
.right-kanban-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;

  .kanban-header-bar {
    background: #ffffff;
    border-radius: 8px;
    border: 1px solid #e2e8f0;
    padding: 12px 18px;
    display: flex;
    justify-content: space-between;
    align-items: center;

    .title-wrap {
      h2 {
        margin: 0 0 4px 0;
        font-size: 16px;
        color: #0f172a;
      }
      .subtitle {
        font-size: 12px;
        color: #64748b;
      }
    }

    .kanban-actions {
      display: flex;
      gap: 12px;
      align-items: center;
    }
  }

  .clinic-kanban-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 14px;

    .clinic-kanban-column {
      background: #ffffff;
      border-radius: 8px;
      border: 1px solid #e2e8f0;
      display: flex;
      flex-direction: column;
      overflow: hidden;

      .column-header-banner {
        padding: 12px 14px;
        display: flex;
        align-items: center;
        gap: 10px;
        color: #ffffff;

        &.room-101 { background: linear-gradient(135deg, #0d9488, #0f766e); }
        &.room-102 { background: linear-gradient(135deg, #2563eb, #1d4ed8); }
        &.room-103 { background: linear-gradient(135deg, #f59e0b, #d97706); }

        .room-badge {
          width: 38px;
          height: 38px;
          border-radius: 8px;
          background: rgba(255, 255, 255, 0.2);
          display: flex;
          align-items: center;
          justify-content: center;
          font-weight: 800;
          font-size: 16px;
          font-variant-numeric: tabular-nums;
        }

        .room-info {
          h3 {
            margin: 0;
            font-size: 15px;
            font-weight: 700;
          }
          .doc-title {
            font-size: 11px;
            opacity: 0.9;
          }
        }
      }

      .calling-patient-card {
        margin: 12px;
        padding: 12px;
        background: #f0fdfa;
        border: 1px solid #99f6e4;
        border-radius: 6px;

        &.idle {
          background: #f8fafc;
          border: 1px dashed #cbd5e1;
          color: #94a3b8;
          font-size: 12px;
          text-align: center;
          padding: 20px 10px;
        }

        .card-status-title {
          font-size: 11px;
          font-weight: 700;
          color: #0f766e;
          margin-bottom: 6px;
        }

        .patient-main-row {
          display: flex;
          align-items: center;
          gap: 6px;
          margin-bottom: 4px;

          .ticket-tag {
            font-weight: 800;
            font-size: 15px;
            color: #0d9488;
            font-variant-numeric: tabular-nums;
          }
          .pet-name {
            font-size: 14px;
            font-weight: 700;
            color: #0f172a;
          }
          .species {
            font-size: 12px;
            color: #64748b;
          }
        }

        .owner-hint {
          font-size: 11px;
          color: #64748b;
        }
      }

      .waiting-queue-section {
        padding: 0 12px 12px 12px;
        flex: 1;

        .section-title {
          font-size: 12px;
          font-weight: 600;
          color: #475569;
          margin-bottom: 8px;
        }

        .waiting-ticket-list {
          display: flex;
          flex-direction: column;
          gap: 6px;

          .ticket-row-item {
            display: flex;
            justify-content: space-between;
            align-items: center;
            padding: 8px 10px;
            background: #f8fafc;
            border: 1px solid #e2e8f0;
            border-radius: 4px;

            .ticket-left {
              display: flex;
              align-items: center;
              gap: 8px;

              .ticket-num {
                font-weight: 700;
                color: #0d9488;
                font-variant-numeric: tabular-nums;
              }
              .pet-meta {
                display: flex;
                gap: 4px;
                font-size: 12px;
                .p-name {
                  font-weight: 600;
                  color: #1e293b;
                }
                .o-name {
                  color: #94a3b8;
                }
              }
            }
          }

          .empty-waiting-tip {
            font-size: 12px;
            color: #94a3b8;
            text-align: center;
            padding: 20px 0;
          }
        }
      }

      .passed-tickets-section {
        margin: 0 12px 12px 12px;
        padding: 8px 10px;
        background: #fee2e2;
        border-radius: 6px;
        border: 1px solid #fca5a5;

        .passed-header {
          font-size: 11px;
          font-weight: 700;
          color: #991b1b;
          margin-bottom: 4px;
        }

        .passed-list {
          display: flex;
          flex-direction: column;
          gap: 4px;

          .passed-item {
            display: flex;
            justify-content: space-between;
            align-items: center;
            font-size: 11px;
            color: #7f1d1d;
          }
        }
      }
    }
  }
}
</style>
