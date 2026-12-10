<template>
  <div class="medipaw-checkin-layout">
    <CheckInVerifyBar
      v-model:query="inputQuery"
      :searching="searching"
      :submitting="submittingCheckin"
      :matched-appointment="matchedAppointment"
      :sibling-appointment="siblingAppointment"
      :punctuality-verdict="punctualityVerdict"
      @verify="handleFastVerify"
      @open-walkin="openWalkInModal"
      @confirm="confirmInlineCheckin"
      @checkin-both="handleCheckInBoth"
      @cancel="clearMatched"
    />

    <main class="kanban-3rooms-grid" v-loading="loadingBoard">
      <CheckInRoomColumn
        v-for="(room, idx) in queueStore.rooms"
        :key="room.roomId"
        :room="room"
        :index="idx"
        :passed-list="getPassedForRoom(room)"
        :calling="callingRoomId === room.roomId"
        @call-next="handleCallNextInRoom"
        @recall="handleRecallRoom"
        @skip="handlePassPatient"
        @requeue="handleReviveTicket"
      />
      <el-empty
        v-if="!loadingBoard && queueStore.rooms.length === 0"
        description="暂无诊室队列数据，请检查后端服务连接"
        style="grid-column: 1 / -1;"
      />
    </main>

    <!-- 现场无预约即时挂号登记弹窗（调用真实 walk-in + check-in 接口） -->
    <el-dialog v-model="showWalkInModal" title="🎫 现场无预约挂号出票" width="480px" destroy-on-close>
      <el-form label-position="top" size="default">
        <el-form-item label="选择已建档宠主 *">
          <el-select
            v-model="walkInForm.ownerId"
            filterable
            placeholder="请选择宠主姓名/手机号"
            style="width: 100%"
            @change="onWalkInOwnerChange"
          >
            <el-option
              v-for="o in ownerOptions"
              :key="o.id"
              :label="`${o.realName || o.username} (${o.phone || '--'})`"
              :value="o.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="选择就诊宠物 *">
          <el-select
            v-model="walkInForm.petId"
            placeholder="请先选择宠主后再选择宠物"
            style="width: 100%"
            :disabled="!walkInForm.ownerId"
          >
            <el-option
              v-for="p in ownerPetOptions"
              :key="p.id"
              :label="`${p.name} (${p.species} · ${p.breed || '常规'})`"
              :value="p.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="接诊医师与诊室 *">
          <el-select
            v-model="walkInForm.doctorId"
            placeholder="请选择当日出诊兽医"
            style="width: 100%"
            @change="onWalkInDoctorChange"
          >
            <el-option
              v-for="d in doctorOptions"
              :key="d.id"
              :label="`${d.realName || d.name} · ${d.deptName || '门诊科室'}`"
              :value="d.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="今日可用分时号源 *">
          <el-select
            v-model="walkInForm.scheduleId"
            placeholder="请选择今日号源时段"
            style="width: 100%"
            :disabled="!walkInForm.doctorId"
          >
            <el-option
              v-for="s in todaySlotOptions"
              :key="s.id"
              :label="`${s.timeSlot} (余 ${Math.max(0, (s.totalCapacity || 2) - (s.bookedCount || 0))} 号)`"
              :value="s.id"
              :disabled="s.status === 0 || (s.bookedCount || 0) >= (s.totalCapacity || 2)"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showWalkInModal = false">取消</el-button>
        <el-button type="primary" :loading="submittingWalkIn" @click="confirmWalkIn">确认登记并签到入队</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import CheckInVerifyBar from '@/components/checkin/CheckInVerifyBar.vue'
import CheckInRoomColumn from '@/components/checkin/CheckInRoomColumn.vue'
import { useQueueStore } from '@/store/modules/queue'
import {
  listAppointments,
  getAppointmentByCode,
  checkInAppointment,
  createWalkInAppointment
} from '@/api/appointment'
import { listOwners, getOwnerPets } from '@/api/owner'
import { listDoctors } from '@/api/doctor'
import { getScheduleSlots } from '@/api/schedule'

const route = useRoute()
const queueStore = useQueueStore()

const inputQuery = ref('')
const searching = ref(false)
const loadingBoard = ref(false)
const submittingCheckin = ref(false)
const callingRoomId = ref(null)

const matchedAppointment = ref(null)
const siblingAppointment = ref(null)

const punctualityVerdict = computed(() => {
  if (!matchedAppointment.value) return { type: 'on-time', text: '' }
  const dateStr = matchedAppointment.value.appointDate
  const slotStr = String(matchedAppointment.value.timeSlot || '').split('-')[0].split('~')[0].trim()
  if (!dateStr || !slotStr) {
    return { type: 'on-time', text: '预约已核验，可办理签到出票' }
  }
  const slotTime = dayjs(`${dateStr} ${slotStr}`)
  if (!slotTime.isValid()) {
    return { type: 'on-time', text: '预约已核验，可办理签到出票' }
  }
  const diffMinutes = dayjs().diff(slotTime, 'minute')
  if (diffMinutes < -30) {
    return { type: 'late-mild', text: `距预约尚早 ${Math.abs(diffMinutes)} 分钟（提前30分钟开放签到）` }
  }
  if (diffMinutes > 15) {
    return { type: 'late-severe', text: `已迟到 ${diffMinutes} 分钟，超出15分钟宽限将由后端判定降级或转普通队列` }
  }
  if (diffMinutes > 0) {
    return { type: 'late-mild', text: `迟到 ${diffMinutes} 分钟（15分钟容忍期内，保留原序号优先）` }
  }
  return { type: 'on-time', text: '✓ 准点到店（处于有效签到时间窗）' }
})

const clearMatched = () => {
  matchedAppointment.value = null
  siblingAppointment.value = null
}

const getPassedForRoom = (room) => {
  return (queueStore.passedList || []).filter(p => p.deptName === room.roomName)
}

const refreshKanban = async () => {
  loadingBoard.value = true
  try {
    await queueStore.fetchActiveQueueData()
  } finally {
    loadingBoard.value = false
  }
}

const handleFastVerify = async () => {
  const q = inputQuery.value.trim()
  if (!q) {
    ElMessage.warning('请输入预约条码、宠物名或手机号')
    return
  }
  searching.value = true
  try {
    let found = null
    if (q.toUpperCase().startsWith('AP')) {
      found = await getAppointmentByCode(q).catch(() => null)
    }
    if (!found) {
      const res = await listAppointments({ keyword: q, pageNum: 1, pageSize: 10 })
      const records = res?.records || (Array.isArray(res) ? res : [])
      found = records.find(r => r.status === 'BOOKED') || records[0] || null
    }
    if (!found) {
      clearMatched()
      ElMessage.warning('未检索到匹配的预约记录')
      return
    }
    matchedAppointment.value = found
    siblingAppointment.value = null

    if (found.ownerId) {
      const allOwnerAppts = await listAppointments({ ownerId: found.ownerId, pageNum: 1, pageSize: 10 }).catch(() => null)
      const list = allOwnerAppts?.records || []
      const sibling = list.find(a => a.id !== found.id && a.status === 'BOOKED' && a.appointDate === found.appointDate)
      if (sibling) {
        siblingAppointment.value = sibling
      }
    }
  } catch (e) {
    ElMessage.error(e?.message || '检索预约信息失败')
  } finally {
    searching.value = false
  }
}

const confirmInlineCheckin = async () => {
  if (!matchedAppointment.value?.id) return
  submittingCheckin.value = true
  try {
    const ticket = await checkInAppointment(matchedAppointment.value.id)
    const no = ticket?.ticketNo || ticket?.ticketNumber || '已出号'
    ElMessage.success(`✓ 签到成功！已分配票号 [${no}]`)
    clearMatched()
    inputQuery.value = ''
    await refreshKanban()
  } catch (e) {
    ElMessage.error(e?.message || '核销签到失败（请确认预约时间窗与状态）')
  } finally {
    submittingCheckin.value = false
  }
}

const handleCheckInBoth = async () => {
  if (!matchedAppointment.value?.id || !siblingAppointment.value?.id) return
  submittingCheckin.value = true
  try {
    await Promise.all([
      checkInAppointment(matchedAppointment.value.id),
      checkInAppointment(siblingAppointment.value.id)
    ])
    ElMessage.success('✓ 多宠连签完成！已分别排入各自诊室队列')
    clearMatched()
    inputQuery.value = ''
    await refreshKanban()
  } catch (e) {
    ElMessage.error(e?.message || '连签处理存在失败项，请逐单确认')
    await refreshKanban()
  } finally {
    submittingCheckin.value = false
  }
}

const handleCallNextInRoom = async (room) => {
  callingRoomId.value = room.roomId
  try {
    await queueStore.callNextTicket(room)
  } catch (e) {
    ElMessage.error(e?.message || `${room.roomName} 呼叫下一位失败`)
  } finally {
    callingRoomId.value = null
  }
}

const handleRecallRoom = async (ticket) => {
  if (!ticket?.ticketId) {
    ElMessage.warning('缺少有效票据 ID')
    return
  }
  try {
    await queueStore.recallCurrentTicket(ticket.ticketId)
  } catch (e) {
    ElMessage.error(e?.message || '再次呼叫失败')
  }
}

const handlePassPatient = (ticket) => {
  if (!ticket?.ticketId) {
    ElMessage.warning('缺少有效票据 ID')
    return
  }
  ElMessageBox.confirm(
    `确定将票号 ${ticket.ticketNumber} (${ticket.petName}) 标记过号顺延吗？`,
    '过号确认',
    { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消' }
  ).then(async () => {
    try {
      await queueStore.skipCurrentTicket(ticket.ticketId)
    } catch (e) {
      ElMessage.error(e?.message || '过号处理失败')
    }
  }).catch(() => {})
}

const handleReviveTicket = async (ticket) => {
  if (!ticket?.ticketId) {
    ElMessage.warning('缺少有效票据 ID')
    return
  }
  try {
    await queueStore.requeueTicket(ticket.ticketId)
  } catch (e) {
    ElMessage.error(e?.message || '重新排队激活失败')
  }
}

// 现场无预约挂号弹窗数据
const showWalkInModal = ref(false)
const submittingWalkIn = ref(false)
const ownerOptions = ref([])
const ownerPetOptions = ref([])
const doctorOptions = ref([])
const todaySlotOptions = ref([])

const walkInForm = reactive({
  ownerId: null,
  petId: null,
  doctorId: null,
  deptId: null,
  scheduleId: null
})

const openWalkInModal = async () => {
  showWalkInModal.value = true
  walkInForm.ownerId = null
  walkInForm.petId = null
  walkInForm.doctorId = null
  walkInForm.deptId = null
  walkInForm.scheduleId = null
  ownerPetOptions.value = []
  todaySlotOptions.value = []
  try {
    const [ownersRes, docsRes] = await Promise.all([
      listOwners({ pageNum: 1, pageSize: 50 }),
      listDoctors({ pageNum: 1, pageSize: 50 })
    ])
    ownerOptions.value = ownersRes?.records || (Array.isArray(ownersRes) ? ownersRes : [])
    doctorOptions.value = docsRes?.records || (Array.isArray(docsRes) ? docsRes : [])
  } catch (e) {
    ElMessage.error(e?.message || '加载现场挂号基础数据失败')
  }
}

const onWalkInOwnerChange = async (ownerId) => {
  walkInForm.petId = null
  ownerPetOptions.value = []
  if (!ownerId) return
  try {
    const pets = await getOwnerPets(ownerId)
    ownerPetOptions.value = Array.isArray(pets) ? pets : (pets?.records || [])
  } catch (e) {
    ElMessage.error(e?.message || '加载宠主名下宠物失败')
  }
}

const onWalkInDoctorChange = async (doctorId) => {
  walkInForm.scheduleId = null
  todaySlotOptions.value = []
  const doc = doctorOptions.value.find(d => d.id === doctorId)
  walkInForm.deptId = doc?.deptId || null
  if (!doctorId) return
  try {
    const slots = await getScheduleSlots(doctorId, dayjs().format('YYYY-MM-DD'))
    todaySlotOptions.value = Array.isArray(slots) ? slots : (slots?.records || [])
  } catch (e) {
    ElMessage.error(e?.message || '加载医生今日号源失败')
  }
}

const confirmWalkIn = async () => {
  if (!walkInForm.ownerId || !walkInForm.petId || !walkInForm.doctorId || !walkInForm.scheduleId) {
    ElMessage.warning('请完整选择宠主、宠物、医生与今日可用时段')
    return
  }
  const slot = todaySlotOptions.value.find(s => s.id === walkInForm.scheduleId)
  submittingWalkIn.value = true
  try {
    const appt = await createWalkInAppointment({
      ownerId: walkInForm.ownerId,
      petId: walkInForm.petId,
      doctorId: walkInForm.doctorId,
      deptId: walkInForm.deptId || 1,
      scheduleId: walkInForm.scheduleId,
      appointDate: dayjs().format('YYYY-MM-DD'),
      timeSlot: slot?.timeSlot || '09:00',
      remark: '前台现场挂号'
    })
    if (appt?.id) {
      const ticket = await checkInAppointment(appt.id)
      ElMessage.success(`现场登记并出票成功！票号：${ticket?.ticketNo || ticket?.ticketNumber || '已入队'}`)
    }
    showWalkInModal.value = false
    await refreshKanban()
  } catch (e) {
    ElMessage.error(e?.message || '现场挂号出票失败')
  } finally {
    submittingWalkIn.value = false
  }
}

onMounted(async () => {
  await refreshKanban()
  if (route.query.code) {
    inputQuery.value = String(route.query.code)
    handleFastVerify()
  }
})
</script>

<style scoped lang="scss">
.medipaw-checkin-layout {
  display: flex;
  flex-direction: column;
  min-height: calc(100dvh - 80px);
  padding: var(--mp-space-page-y, 14px) var(--mp-space-page-x, 18px);
  gap: 14px;
  max-width: 1680px;
  margin: 0 auto;
  width: 100%;
}

.kanban-3rooms-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  flex: 1;
  min-height: 460px;
}

@media (max-width: 1220px) {
  .kanban-3rooms-grid {
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr));
  }
}

@media (max-width: 720px) {
  .kanban-3rooms-grid {
    grid-template-columns: 1fr;
  }
}
</style>
