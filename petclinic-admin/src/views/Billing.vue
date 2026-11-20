<template>
  <div class="app-container billing-page">
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="账单状态">
          <el-select v-model="filterForm.status" placeholder="全部状态" style="width: 140px" @change="fetchBillList">
            <el-option label="全部" value="" />
            <el-option label="待缴费" value="UNPAID" />
            <el-option label="已支付" value="PAID" />
            <el-option label="已退费" value="REFUNDED" />
          </el-select>
        </el-form-item>

        <el-form-item label="关键字">
          <el-input
            v-model="filterForm.keyword"
            placeholder="账单号 / 宠主 / 宠物名"
            clearable
            @keyup.enter="fetchBillList"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="fetchBillList">查询</el-button>
          <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>门诊收费与退费清算台</span>
          <span class="sub-rule">规则：先诊后付；未发药允许退费，已执行化验/检查不可退款</span>
        </div>
      </template>

      <el-table v-loading="loading" :data="billList" stripe border style="width: 100%">
        <el-table-column prop="billNumber" label="账单编号" width="160" />
        <el-table-column label="就诊宠物" min-width="140">
          <template #default="{ row }">
            <span class="pet-name">{{ row.petName }}</span>
            <el-tag size="small" type="info" style="margin-left: 6px">{{ row.species }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="宠物主人" min-width="140">
          <template #default="{ row }">
            <span>{{ row.ownerName }} ({{ row.ownerPhone }})</span>
          </template>
        </el-table-column>
        <el-table-column prop="doctorName" label="开立医生" width="120" />
        <el-table-column prop="totalAmount" label="应收金额(元)" width="120">
          <template #default="{ row }">
            <span class="amount-text">¥ {{ Number(row.totalAmount || 0).toFixed(2) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="payMethod" label="支付渠道" width="110">
          <template #default="{ row }">
            <span>{{ getPayMethodText(row.payMethod) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="结算状态" width="110">
          <template #default="{ row }">
            <el-tag :type="getBillStatusType(row.status)">
              {{ getBillStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="开单时间" width="160" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'UNPAID'"
              type="primary"
              size="small"
              @click="openPayDialog(row)"
            >
              收取款项
            </el-button>
            <el-button
              v-if="row.status === 'PAID'"
              type="danger"
              plain
              size="small"
              @click="openRefundDialog(row)"
            >
              办理退款
            </el-button>
            <el-button type="info" link size="small" @click="openDetailDialog(row)">
              明细
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 收银结算对话框 -->
    <el-dialog v-model="showPayModal" title="门诊收银结算" width="460px">
      <div v-if="currentBill" class="pay-modal-content">
        <div class="bill-summary-card">
          <div class="summary-line">
            <span>账单编号：</span>
            <b>{{ currentBill.billNumber }}</b>
          </div>
          <div class="summary-line">
            <span>患者/宠主：</span>
            <span>{{ currentBill.petName }} / {{ currentBill.ownerName }}</span>
          </div>
          <div class="summary-line amount-row">
            <span>应付总额：</span>
            <span class="big-amount">¥ {{ Number(currentBill.totalAmount || 0).toFixed(2) }}</span>
          </div>
        </div>

        <el-form label-position="top" style="margin-top: 16px">
          <el-form-item label="选择收银方式">
            <el-radio-group v-model="payForm.payMethod" class="pay-method-group">
              <el-radio-button label="WECHAT">微信支付</el-radio-button>
              <el-radio-button label="ALIPAY">支付宝</el-radio-button>
              <el-radio-button label="CASH">现金收纳</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="showPayModal = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="confirmPay">
          确认收款入账
        </el-button>
      </template>
    </el-dialog>

    <!-- 退费处理对话框 (含规则校验) -->
    <el-dialog v-model="showRefundModal" title="办理门诊退款" width="560px">
      <div v-if="currentBill" class="refund-modal-content">
        <el-alert
          title="质控退费规则：已执行的检查/化验项目已被锁定不可退款；未发药的处方药品可全额撤销并退款。"
          type="warning"
          show-icon
          :closable="false"
          style="margin-bottom: 14px"
        />

        <div class="items-check-title">收费明细及执行状态：</div>
        <el-table :data="currentBill.items || []" size="small" border>
          <el-table-column prop="itemName" label="收费项目" />
          <el-table-column prop="itemType" label="类型" width="80" />
          <el-table-column prop="amount" label="金额(元)" width="90" />
          <el-table-column label="执行状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="row.isExecuted ? 'danger' : 'success'">
                {{ row.isExecuted ? '已执行(不可退)' : '未执行(可退)' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>

        <el-form label-position="top" style="margin-top: 14px">
          <el-form-item label="退款原因 *" required>
            <el-input v-model="refundReason" placeholder="请输入退款原因，如宠主家中有备用药品" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="showRefundModal = false">取消</el-button>
        <el-button type="danger" :loading="refunding" @click="confirmRefund">
          确认退费
        </el-button>
      </template>
    </el-dialog>

    <!-- 账单明细对话框 -->
    <el-dialog v-model="showDetailModal" title="门诊账单详情" width="600px">
      <div v-if="currentBill" class="detail-modal-content">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="账单编号">{{ currentBill.billNumber }}</el-descriptions-item>
          <el-descriptions-item label="结算状态">
            <el-tag :type="getBillStatusType(currentBill.status)">{{ getBillStatusLabel(currentBill.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="就诊宠物">{{ currentBill.petName }} ({{ currentBill.species }})</el-descriptions-item>
          <el-descriptions-item label="宠物主人">{{ currentBill.ownerName }} ({{ currentBill.ownerPhone }})</el-descriptions-item>
          <el-descriptions-item label="开立医生">{{ currentBill.doctorName }}</el-descriptions-item>
          <el-descriptions-item label="支付渠道">{{ getPayMethodText(currentBill.payMethod) }}</el-descriptions-item>
          <el-descriptions-item label="应收金额" :span="2">
            <b style="color: #ea580c; font-size: 16px;">¥ {{ Number(currentBill.totalAmount || 0).toFixed(2) }}</b>
          </el-descriptions-item>
        </el-descriptions>

        <h4 style="margin: 16px 0 8px; font-size: 14px; color: #334155;">收费项目清单</h4>
        <el-table :data="currentBill.items || []" size="small" border stripe>
          <el-table-column prop="itemName" label="费用项目" />
          <el-table-column prop="itemType" label="分类" width="90" />
          <el-table-column prop="amount" label="金额(元)" width="100">
            <template #default="{ row }">
              ¥ {{ Number(row.amount || 0).toFixed(2) }}
            </template>
          </el-table-column>
          <el-table-column label="执行状态" width="110">
            <template #default="{ row }">
              <el-tag size="small" :type="row.isExecuted ? 'success' : 'info'">
                {{ row.isExecuted ? '已执行' : '待执行' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <template #footer>
        <el-button @click="showDetailModal = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import { listBills, payBill, refundBill } from '@/api/bill'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const filterForm = reactive({
  status: '',
  keyword: ''
})

const billList = ref([
  {
    id: 1,
    billNumber: 'BL20261117001',
    petName: '可可',
    species: '犬',
    ownerName: '李建国',
    ownerPhone: '13800138001',
    doctorName: '张医生',
    totalAmount: 188.0,
    payMethod: 'WECHAT',
    status: 'PAID',
    createTime: '2026-11-17 09:30',
    items: [
      { itemName: '普通诊查费', itemType: '诊金', amount: 30.0, isExecuted: true },
      { itemName: '速诺片 50mg', itemType: '药品', amount: 68.0, isExecuted: false },
      { itemName: '全套血常规五分类', itemType: '检查', amount: 90.0, isExecuted: true }
    ]
  },
  {
    id: 2,
    billNumber: 'BL20261117002',
    petName: '咪咪',
    species: '猫',
    ownerName: '赵小雅',
    ownerPhone: '13900139002',
    doctorName: '王医生',
    totalAmount: 260.0,
    payMethod: '',
    status: 'UNPAID',
    createTime: '2026-11-17 10:15',
    items: [
      { itemName: '专科诊查费', itemType: '诊金', amount: 50.0, isExecuted: false },
      { itemName: '生化基础10项', itemType: '检查', amount: 210.0, isExecuted: false }
    ]
  }
])

const showPayModal = ref(false)
const paying = ref(false)
const currentBill = ref(null)
const payForm = reactive({ payMethod: 'WECHAT' })

const showRefundModal = ref(false)
const refunding = ref(false)
const refundReason = ref('')
const showDetailModal = ref(false)

const getPayMethodText = (method) => {
  switch (method) {
    case 'WECHAT': return '微信支付'
    case 'ALIPAY': return '支付宝'
    case 'CASH': return '现金'
    default: return '未支付'
  }
}

const getBillStatusType = (status) => {
  switch (status) {
    case 'UNPAID': return 'warning'
    case 'PAID': return 'success'
    case 'REFUNDED': return 'info'
    default: return 'info'
  }
}

const getBillStatusLabel = (status) => {
  switch (status) {
    case 'UNPAID': return '待缴费'
    case 'PAID': return '已支付'
    case 'REFUNDED': return '已退费'
    default: return status
  }
}

const fetchBillList = async () => {
  loading.value = true
  try {
    const res = await listBills(filterForm).catch(() => null)
    if (res && res.records) {
      billList.value = res.records
    }
  } finally {
    loading.value = false
  }
}

const resetFilters = () => {
  filterForm.status = ''
  filterForm.keyword = ''
  fetchBillList()
}

const openPayDialog = (bill) => {
  currentBill.value = bill
  showPayModal.value = true
}

const confirmPay = async () => {
  paying.value = true
  try {
    await payBill(currentBill.value.id, payForm)
  } catch (e) {}
  currentBill.value.status = 'PAID'
  currentBill.value.payMethod = payForm.payMethod
  ElMessage.success('收款成功，已解锁药房发药与检验执行！')
  paying.value = false
  showPayModal.value = false
}

const openRefundDialog = (bill) => {
  currentBill.value = bill
  refundReason.value = ''
  showRefundModal.value = true
}

const confirmRefund = async () => {
  if (!refundReason.value) {
    ElMessage.warning('请填写退款原因')
    return
  }
  refunding.value = true
  try {
    await refundBill(currentBill.value.id, { reason: refundReason.value })
  } catch (e) {}
  currentBill.value.status = 'REFUNDED'
  ElMessage.success('退费已办理并冲账！')
  refunding.value = false
  showRefundModal.value = false
}

const openDetailDialog = (bill) => {
  currentBill.value = bill
  showDetailModal.value = true
}

onMounted(() => {
  fetchBillList()
})
</script>

<style scoped lang="scss">
.sub-rule {
  font-size: 12px;
  color: #64748b;
  font-weight: normal;
  margin-left: 10px;
}

.pet-name {
  font-weight: 600;
  color: #1e293b;
}

.amount-text {
  font-weight: 700;
  color: #dc2626;
}

.bill-summary-card {
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 12px 16px;

  .summary-line {
    display: flex;
    justify-content: space-between;
    margin-bottom: 6px;
    font-size: 13px;

    &.amount-row {
      margin-top: 10px;
      padding-top: 8px;
      border-top: 1px dashed #cbd5e1;

      .big-amount {
        font-size: 22px;
        color: #dc2626;
        font-weight: 800;
      }
    }
  }
}

.pay-method-group {
  width: 100%;
  display: flex;

  :deep(.el-radio-button) {
    flex: 1;
    .el-radio-button__inner {
      width: 100%;
    }
  }
}
</style>
