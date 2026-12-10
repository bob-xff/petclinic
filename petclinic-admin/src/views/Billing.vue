<template>
  <div class="medipaw-billing-layout">
    <!-- 顶部状态栏与快速查询 -->
    <header class="billing-header-bar mp-card">
      <div class="bar-left">
        <span class="bar-title">💳 门诊收费结账与处方发药工作台</span>
        <span class="rule-hint">核心铁律：先诊后付；未发药允许退费，已执行化验/检查自动锁死不可退</span>
      </div>

      <div class="bar-right">
        <el-input
          v-model="filterKeyword"
          placeholder="检索账单号 / 宠主 / 宠物名..."
          size="default"
          clearable
          class="billing-search-input"
          @input="handleFilter"
        />
        <el-select v-model="filterStatus" size="default" class="billing-status-select" @change="handleFilter">
          <el-option label="全部状态" value="" />
          <el-option label="待缴费" value="UNPAID" />
          <el-option label="已支付" value="PAID" />
          <el-option label="已退费" value="REFUNDED" />
        </el-select>
        <el-button type="primary" :icon="Refresh" @click="fetchBills">刷新</el-button>
      </div>
    </header>

    <!-- 主体左右分栏布局 -->
    <div class="billing-main-grid">
      <!-- 左栏：账单流水卡片流 -->
      <aside class="bills-list-column mp-card">
        <div class="bills-list-header">
          <span>账单流 ({{ filteredBills.length }})</span>
          <span class="pending-count">待缴 {{ pendingCount }} 单</span>
        </div>

        <div class="bills-scroll-stream">
          <div
            v-for="bill in filteredBills"
            :key="bill.id"
            class="bill-summary-card"
            :class="{
              'is-active': selectedBill?.id === bill.id,
              'unpaid': bill.status === 'UNPAID',
              'paid': bill.status === 'PAID'
            }"
            @click="selectBill(bill)"
          >
            <div class="bill-card-top">
              <span class="bill-no num-tabular">{{ bill.billNumber }}</span>
              <VisitStatusPill :status="bill.status === 'UNPAID' ? 'PENDING_PAY' : (bill.status === 'PAID' ? 'COMPLETED' : 'PASSED')" />
            </div>

            <div class="bill-card-pet">
              <span class="pet-name">{{ bill.petName }}</span>
              <span class="pet-species">({{ bill.species }} · {{ bill.breed || '混血' }})</span>
              <span class="owner-name">{{ bill.ownerName }}</span>
            </div>

            <div class="bill-card-bottom">
              <span class="doc-text">{{ bill.doctorName }}</span>
              <span class="amount-highlight num-tabular">¥{{ Number(bill.totalAmount || 0).toFixed(2) }}</span>
            </div>
          </div>

          <div v-if="filteredBills.length === 0" class="empty-bills">
            暂无匹配的门诊账单
          </div>
        </div>
      </aside>

      <!-- 右栏：强状态锁可视化详情卡片 -->
      <main class="bill-detail-column mp-card" v-if="selectedBill">
        <!-- 详情卡头部 -->
        <div class="detail-hero-header">
          <div class="hero-left">
            <div class="bill-meta-title">
              <h2>账单详情 · {{ selectedBill.billNumber }}</h2>
              <span class="create-time num-tabular">开立时间：{{ selectedBill.createTime || '2026-11-21 10:15' }}</span>
            </div>
            <div class="hero-pet-info">
              <PetIdentityChip
                :species="selectedBill.species"
                :name="selectedBill.petName"
                :breed="selectedBill.breed || selectedBill.species"
                :gender="selectedBill.gender === 1 ? 'M' : 'F'"
                :neutered="true"
                :age-text="selectedBill.age || '2岁'"
              />
            </div>
          </div>

          <div class="hero-right-status">
            <!-- 强状态锁可视化卡片 -->
            <div class="lock-status-badge" :class="selectedBill.status">
              <span class="lock-icon">{{ selectedBill.status === 'UNPAID' ? '🔒' : '🔓' }}</span>
              <div class="lock-texts">
                <span class="lock-title">
                  {{ selectedBill.status === 'UNPAID' ? '未结算 · 药房发药锁定' : (selectedBill.status === 'PAID' ? '已支付 · 药房发药解锁' : '已退款') }}
                </span>
                <span class="lock-desc">
                  {{ selectedBill.status === 'UNPAID' ? '需完成支付后解锁药房发药' : '已具备发药与化验采血执行权限' }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- 费用明细分组清单 -->
        <div class="bill-items-breakdown" v-loading="loadingItems">
          <h3>📋 费用组成明细清单 (先诊后付)</h3>

          <!-- 分组 1: 门诊挂号诊金 -->
          <div class="item-group-card" v-if="regItems.length > 0">
            <div class="group-title">
              <span>🩺 门诊挂号与诊疗费</span>
              <span class="group-subtotal num-tabular">¥{{ regAmount.toFixed(2) }}</span>
            </div>
            <div class="group-row" v-for="item in regItems" :key="item.id">
              <span>{{ item.itemName }}</span>
              <span class="price num-tabular">¥{{ Number(item.itemAmount || 0).toFixed(2) }}</span>
            </div>
          </div>

          <!-- 分组 2: 药品处方费用 -->
          <div class="item-group-card" v-if="drugItems.length > 0">
            <div class="group-title">
              <span>💊 电子处方药品明细 (药房发药)</span>
              <span class="group-subtotal num-tabular">¥{{ drugAmount.toFixed(2) }}</span>
            </div>
            <div class="group-row" v-for="drug in drugItems" :key="drug.id">
              <div class="exam-name-with-lock">
                <span class="name">{{ drug.itemName }} x{{ drug.quantity || 1 }}</span>
                <el-tag v-if="drug.refunded === 1" size="small" type="info">已退费</el-tag>
                <el-tag v-else-if="drug.refundable === 0" size="small" type="danger" effect="plain">已发药 · 不可退</el-tag>
              </div>
              <span class="price num-tabular">¥{{ Number(drug.itemAmount || 0).toFixed(2) }}</span>
            </div>
          </div>

          <!-- 分组 3: 化验与影像检查费用 -->
          <div class="item-group-card" v-if="examItems.length > 0">
            <div class="group-title">
              <span>🔬 化验检查申请 (化验室执行)</span>
              <span class="group-subtotal num-tabular">¥{{ examAmount.toFixed(2) }}</span>
            </div>
            <div class="group-row" v-for="exam in examItems" :key="exam.id">
              <div class="exam-name-with-lock">
                <span>{{ exam.itemName }}</span>
                <el-tag v-if="exam.refunded === 1" size="small" type="info">已退费</el-tag>
                <el-tag v-else-if="exam.refundable === 0" size="small" type="danger" effect="plain" class="non-refundable-tag">已执行 · 锁死不可退</el-tag>
                <el-tag v-else size="small" type="success" effect="plain">未执行 · 可退</el-tag>
              </div>
              <span class="price num-tabular">¥{{ Number(exam.itemAmount || 0).toFixed(2) }}</span>
            </div>
          </div>

          <el-empty v-if="!loadingItems && billItems.length === 0" description="暂无费用明细项" :image-size="60" />
        </div>

        <!-- 底部吸底操作与结算条 -->
        <footer class="bill-action-footer">
          <div class="footer-amount-box">
            <span class="label">应收总金额:</span>
            <span class="grand-total-price num-tabular">¥{{ Number(selectedBill.totalAmount || 0).toFixed(2) }}</span>
          </div>

          <div class="footer-btns">
            <!-- 待支付时展示支付按钮 -->
            <template v-if="selectedBill.status === 'UNPAID'">
              <el-button
                type="success"
                size="large"
                class="pay-btn"
                @click="handlePayBill(selectedBill)"
              >
                💵 窗口收取款项 (微信/现金确认)
              </el-button>
            </template>

            <!-- 已支付时展示发药与退款 -->
            <template v-else-if="selectedBill.status === 'PAID'">
              <el-button
                type="primary"
                size="large"
                :disabled="selectedBill.isDispensed"
                @click="handleDispenseDrug"
              >
                {{ selectedBill.isDispensed ? '✓ 药房已发药完毕' : '💊 确认药房发药出库' }}
              </el-button>

              <el-button
                type="danger"
                plain
                size="large"
                @click="handleRefundBill"
              >
                未发药原路退费
              </el-button>
            </template>
          </div>
        </footer>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PetIdentityChip from '@/components/medipaw/PetIdentityChip.vue'
import VisitStatusPill from '@/components/medipaw/VisitStatusPill.vue'
import { listBills, getBillItems, payBill, refundBill } from '@/api/bill'
import { getPrescriptionByVisitId, dispensePrescription } from '@/api/prescription'

const filterKeyword = ref('')
const filterStatus = ref('')
const loadingBills = ref(false)
const loadingItems = ref(false)

const billList = ref([])
const selectedBill = ref(null)
const billItems = ref([])

const filteredBills = computed(() => {
  return billList.value.filter(b => {
    const matchStatus = !filterStatus.value || b.status === filterStatus.value
    const kw = filterKeyword.value.toLowerCase().trim()
    const matchKw =
      !kw ||
      (b.billNumber || '').toLowerCase().includes(kw) ||
      (b.petName || '').toLowerCase().includes(kw) ||
      (b.ownerName || '').toLowerCase().includes(kw)
    return matchStatus && matchKw
  })
})

const pendingCount = computed(() => {
  return billList.value.filter(b => b.status === 'UNPAID').length
})

const regItems = computed(() => billItems.value.filter(i => i.itemType === 'registration'))
const drugItems = computed(() => billItems.value.filter(i => i.itemType === 'medicine'))
const examItems = computed(() => billItems.value.filter(i => i.itemType === 'exam'))

const regAmount = computed(() => regItems.value.reduce((s, i) => s + Number(i.itemAmount || 0), 0))
const drugAmount = computed(() => drugItems.value.reduce((s, i) => s + Number(i.itemAmount || 0), 0))
const examAmount = computed(() => examItems.value.reduce((s, i) => s + Number(i.itemAmount || 0), 0))
const refundableAmount = computed(() =>
  billItems.value
    .filter(i => i.refundable !== 0 && i.refunded !== 1)
    .reduce((s, i) => s + Number(i.itemAmount || 0), 0)
)

const mapBillStatus = (r) => {
  if (r.payStatus === 1) return 'PAID'
  if (r.payStatus === 2) return 'REFUNDED'
  if (r.status) return r.status
  return 'UNPAID'
}

const loadBillItems = async (billId) => {
  if (!billId) {
    billItems.value = []
    return
  }
  loadingItems.value = true
  try {
    const items = await getBillItems(billId)
    billItems.value = Array.isArray(items) ? items : []
    if (selectedBill.value && selectedBill.value.id === billId && drugItems.value.length > 0) {
      selectedBill.value.isDispensed = drugItems.value.every(d => d.refundable === 0)
    }
  } catch (e) {
    ElMessage.error(e?.message || '获取账单明细失败')
    billItems.value = []
  } finally {
    loadingItems.value = false
  }
}

const selectBill = (bill) => {
  selectedBill.value = bill
  loadBillItems(bill?.id)
}

const handleFilter = () => {
  if (filteredBills.value.length > 0 && !filteredBills.value.find(b => b.id === selectedBill.value?.id)) {
    selectBill(filteredBills.value[0])
  } else if (filteredBills.value.length === 0) {
    selectedBill.value = null
    billItems.value = []
  }
}

const fetchBills = async () => {
  loadingBills.value = true
  try {
    const res = await listBills({ pageNum: 1, pageSize: 30 })
    const records = res?.records || (Array.isArray(res) ? res : [])
    billList.value = records.map(r => ({
      id: r.id,
      visitId: r.visitId,
      billNumber: r.billNumber || r.billNo || `B${r.id}`,
      petName: r.petName || '门诊宠物',
      species: r.species || '未知',
      breed: r.breed || '',
      gender: 1,
      ownerName: r.ownerName || '宠主',
      ownerPhone: r.ownerPhone || '',
      doctorName: r.doctorName || '接诊兽医',
      totalAmount: Number(r.totalAmount || r.actualAmount || 0),
      status: mapBillStatus(r),
      isDispensed: false,
      createTime: r.createTime || '--'
    }))
    if (billList.value.length > 0) {
      const keep = billList.value.find(b => b.id === selectedBill.value?.id) || billList.value[0]
      selectBill(keep)
    } else {
      selectedBill.value = null
      billItems.value = []
    }
  } catch (e) {
    ElMessage.error(e?.message || '加载门诊收费单失败')
    billList.value = []
    selectedBill.value = null
    billItems.value = []
  } finally {
    loadingBills.value = false
  }
}

// 支付账单
const handlePayBill = (bill) => {
  ElMessageBox.confirm(
    `确认收取账单 ${bill.billNumber} 款项 ¥${Number(bill.totalAmount || 0).toFixed(2)}？完成后将自动解锁药房发药。`,
    '收取款项确认',
    { confirmButtonText: '确认收款', cancelButtonText: '取消', type: 'success' }
  ).then(async () => {
    try {
      await payBill(bill.id, { billId: bill.id, payChannel: 'WECHAT' })
      ElMessage.success('✓ 收款成功！已解锁药房发药与检验凭单。')
      await fetchBills()
    } catch (e) {
      ElMessage.error(e?.message || '收款处理失败')
    }
  }).catch(() => {})
}

// 药房发药
const handleDispenseDrug = async () => {
  if (!selectedBill.value?.visitId) {
    ElMessage.warning('该账单未关联就诊记录，无法定位处方')
    return
  }
  try {
    const presList = await getPrescriptionByVisitId(selectedBill.value.visitId)
    const prescriptions = Array.isArray(presList) ? presList : (presList ? [presList] : [])
    const target = prescriptions.find(p => p && p.id && p.dispenseStatus !== 1)
    if (!target) {
      ElMessage.info('该就诊单暂无待发药处方')
      return
    }
    await dispensePrescription(target.id)
    selectedBill.value.isDispensed = true
    ElMessage.success('✓ 药房发药完成！已锁定已发药品退费权限。')
    await loadBillItems(selectedBill.value.id)
  } catch (e) {
    ElMessage.error(e?.message || '药房发药出库失败')
  }
}

// 退费
const handleRefundBill = () => {
  const maxRefund = refundableAmount.value
  ElMessageBox.confirm(
    maxRefund > 0
      ? `确认办理退费吗？已执行/已发药项目锁死不可退，当前可退未执行项目金额 ¥${maxRefund.toFixed(2)}。`
      : '当前账单项目已执行或已发药，后端将校验退费资格，是否继续提交退费检查？',
    '退费审核确认',
    { confirmButtonText: '确认提交', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    try {
      await refundBill(selectedBill.value.id, {
        billId: selectedBill.value.id,
        refundAmount: maxRefund > 0 ? maxRefund : selectedBill.value.totalAmount,
        refundReason: '未发药/未执行项目退费'
      })
      ElMessage.success('退款处理完成并已更新账单状态！')
      await fetchBills()
    } catch (e) {
      ElMessage.error(e?.message || '退费申请被规则拦截或处理失败')
    }
  }).catch(() => {})
}

onMounted(() => {
  fetchBills()
})
</script>

<style scoped lang="scss">
.medipaw-billing-layout {
  display: flex;
  flex-direction: column;
  min-height: calc(100dvh - 80px);
  padding: var(--mp-space-page-y, 14px) var(--mp-space-page-x, 18px);
  gap: 14px;
  max-width: 1680px;
  margin: 0 auto;
  width: 100%;
}

.billing-header-bar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 10px 14px;
  padding: 12px 16px;
  border-radius: var(--mp-radius-card, 14px);

  .bar-left {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: 6px 12px;
    min-width: 0;
    flex: 1 1 260px;

    .bar-title {
      font-size: 15px;
      font-weight: 800;
      color: #0F172A;
    }
    .rule-hint {
      font-size: 12px;
      color: #64748B;
    }
  }

  .bar-right {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;

    .billing-search-input {
      width: clamp(180px, 22vw, 260px);
    }

    .billing-status-select {
      width: 120px;
    }
  }
}

.billing-main-grid {
  display: grid;
  grid-template-columns: minmax(270px, 340px) minmax(0, 1fr);
  gap: 14px;
  flex: 1;
  min-height: 460px;

  .bills-list-column {
    border-radius: var(--mp-radius-card, 14px);
    display: flex;
    flex-direction: column;
    max-height: calc(100dvh - 170px);
    overflow: hidden;

    .bills-list-header {
      padding: 10px 14px;
      border-bottom: 1px solid var(--el-border-color);
      display: flex;
      justify-content: space-between;
      font-size: 12px;
      font-weight: 600;
      color: #475569;

      .pending-count {
        color: #D97706;
      }
    }

    .bills-scroll-stream {
      flex: 1;
      overflow-y: auto;
      padding: 10px 12px;
      display: flex;
      flex-direction: column;
      gap: 8px;

      .bill-summary-card {
        padding: 10px 12px;
        border: 1px solid #E2E8F0;
        border-radius: 8px;
        background: #F8FAFC;
        cursor: pointer;
        transition: all 0.15s ease;

        &:hover {
          border-color: #0D7A6F;
        }

        &.is-active {
          border-color: #0D7A6F;
          background: #F0FDF9;
          box-shadow: 0 1px 4px rgba(13, 122, 111, 0.15);
        }

        .bill-card-top {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 6px;

          .bill-no {
            font-size: 11px;
            font-weight: 700;
            color: #64748B;
          }
        }

        .bill-card-pet {
          display: flex;
          align-items: baseline;
          gap: 6px;
          margin-bottom: 6px;

          .pet-name {
            font-size: 14px;
            font-weight: 700;
            color: #0F172A;
          }
          .pet-species {
            font-size: 11px;
            color: #64748B;
          }
          .owner-name {
            font-size: 11px;
            color: #94A3B8;
            margin-left: auto;
          }
        }

        .bill-card-bottom {
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-size: 12px;

          .doc-text {
            color: #64748B;
          }
          .amount-highlight {
            font-size: 14px;
            font-weight: 700;
            color: #0D7A6F;
          }
        }
      }

      .empty-bills {
        text-align: center;
        padding: 30px;
        color: #94A3B8;
        font-size: 12px;
      }
    }
  }

  .bill-detail-column {
    background: #ffffff;
    border-radius: 10px;
    display: flex;
    flex-direction: column;
    overflow: hidden;

    .detail-hero-header {
      padding: 14px 18px;
      border-bottom: 1px solid var(--el-border-color);
      display: flex;
      justify-content: space-between;
      align-items: center;
      background: #F8FAFC;

      .hero-left {
        display: flex;
        align-items: center;
        gap: 16px;

        .bill-meta-title {
          h2 {
            margin: 0 0 4px 0;
            font-size: 16px;
            font-weight: 700;
            color: #0F172A;
          }
          .create-time {
            font-size: 11px;
            color: #64748B;
          }
        }
      }

      .hero-right-status {
        .lock-status-badge {
          display: flex;
          align-items: center;
          gap: 8px;
          padding: 8px 12px;
          border-radius: 8px;

          &.UNPAID {
            background: #FFFBEB;
            border: 1px solid #FDE68A;
            color: #B45309;
            .lock-icon { font-size: 18px; }
          }

          &.PAID {
            background: #ECFDF5;
            border: 1px solid #A7F3D0;
            color: #059669;
            .lock-icon { font-size: 18px; }
          }

          .lock-texts {
            display: flex;
            flex-direction: column;

            .lock-title {
              font-size: 12px;
              font-weight: 700;
            }
            .lock-desc {
              font-size: 10px;
              opacity: 0.85;
            }
          }
        }
      }
    }

    .bill-items-breakdown {
      flex: 1;
      overflow-y: auto;
      padding: 16px 20px;

      h3 {
        margin: 0 0 12px 0;
        font-size: 13px;
        font-weight: 600;
        color: #475569;
      }

      .item-group-card {
        border: 1px solid #E2E8F0;
        border-radius: 8px;
        padding: 10px 14px;
        margin-bottom: 12px;
        background: #FAFAFA;

        .group-title {
          display: flex;
          justify-content: space-between;
          font-size: 12px;
          font-weight: 600;
          color: #0D7A6F;
          border-bottom: 1px dashed #E2E8F0;
          padding-bottom: 6px;
          margin-bottom: 6px;
        }

        .group-row {
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-size: 12px;
          color: #334155;
          padding: 4px 0;

          .exam-name-with-lock {
            display: flex;
            align-items: center;
            gap: 8px;
          }
        }
      }
    }

    .bill-action-footer {
      padding: 12px 20px;
      background: #F8FAFC;
      border-top: 1px solid var(--el-border-color);
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 10px 14px;

      .footer-amount-box {
        display: flex;
        align-items: baseline;
        gap: 8px;

        .label {
          font-size: 13px;
          font-weight: 600;
          color: #64748B;
        }

        .grand-total-price {
          font-size: clamp(20px, 1.8vw, 24px);
          font-weight: 800;
          color: #0D7A6F;
        }
      }

      .footer-btns {
        display: flex;
        flex-wrap: wrap;
        gap: 10px;

        .pay-btn {
          background: #059669;
          border-color: #059669;
          font-weight: 600;
        }
      }
    }
  }
}

@media (max-width: 1040px) {
  .billing-main-grid {
    grid-template-columns: 1fr;

    .bills-list-column {
      max-height: 300px;
    }
  }

  .billing-main-grid .bill-detail-column .detail-hero-header {
    flex-wrap: wrap;
    gap: 12px;

    .hero-left {
      flex-wrap: wrap;
    }
  }
}

@media (max-width: 640px) {
  .billing-header-bar .bar-right {
    width: 100%;
    .billing-search-input {
      flex: 1 1 100%;
      width: 100%;
    }
  }
}
</style>
