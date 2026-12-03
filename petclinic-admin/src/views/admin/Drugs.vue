<template>
  <div class="app-container drugs-page">
    <el-card class="table-card" shadow="never">
      <el-tabs v-model="activeTab">
        <!-- 标签 1：药品与耗材字典 -->
        <el-tab-pane label="💊 药品耗材目录与库存" name="drugs">
          <div class="tab-toolbar">
            <el-input
              v-model="searchDrugKeyword"
              placeholder="搜索药品名 / 通用名 / 编码"
              style="width: 260px"
              clearable
            />
            <el-button type="primary" :icon="Plus" @click="openDrugDialog()">
              新增药品
            </el-button>
          </div>

          <el-table :data="filteredDrugs" border stripe style="width: 100%">
            <el-table-column prop="code" label="药品编码" width="120" />
            <el-table-column prop="name" label="通用名称" min-width="160">
              <template #default="{ row }">
                <b>{{ row.name }}</b>
                <div class="sub-info">{{ row.tradeName }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="category" label="分类" width="110" />
            <el-table-column prop="specification" label="规格" width="120" />
            <el-table-column prop="dosageForm" label="剂型" width="90" />
            <el-table-column prop="price" label="零售价(元)" width="100">
              <template #default="{ row }">
                <span class="price-text">¥ {{ Number(row.price || 0).toFixed(2) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="stock" label="当前库存" width="100">
              <template #default="{ row }">
                <el-tag :type="row.stock < 10 ? 'danger' : 'success'">{{ row.stock }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="contraindication" label="用药禁忌" min-width="150" show-overflow-tooltip />
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openDrugDialog(row)">编辑</el-button>
                <el-button type="danger" link size="small" @click="deleteDrugItem(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 标签 2：诊疗与检验收费字典 -->
        <el-tab-pane label="🩺 诊疗处置与化验收费项目" name="services">
          <div class="tab-toolbar">
            <el-button type="primary" :icon="Plus" @click="openServiceDialog()">
              新增诊疗收费项
            </el-button>
          </div>

          <el-table :data="serviceItems" border stripe style="width: 100%">
            <el-table-column prop="code" label="项目编号" width="120" />
            <el-table-column prop="name" label="项目名称" min-width="180" />
            <el-table-column prop="type" label="项目类别" width="120">
              <template #default="{ row }">
                <el-tag size="small">{{ row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="price" label="收费标准(元)" width="120">
              <template #default="{ row }">
                <span class="price-text">¥ {{ Number(row.price || 0).toFixed(2) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="deptName" label="执行科室" width="140" />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openServiceDialog(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 标签 3：疫苗免疫程序推算模板库 -->
        <el-tab-pane label="💉 疫苗免疫程序模板 (算法推算)" name="vaccines">
          <el-alert
            title="规则遵循：根据宠物体况与上一次接种日期（inoculation_date），结合模板推荐间隔天数，自动推算下一针日期（next_due_date），并在提前7天通过系统消息预警。"
            type="info"
            show-icon
            :closable="false"
            style="margin-bottom: 16px"
          />

          <el-table :data="vaccineTemplates" border stripe style="width: 100%">
            <el-table-column prop="name" label="程序模板名称" min-width="160" />
            <el-table-column prop="targetSpecies" label="适用物种" width="100" />
            <el-table-column prop="totalShots" label="总针次" width="90" />
            <el-table-column prop="intervalDays" label="推荐推算间隔(天)" width="140" />
            <el-table-column prop="description" label="程序说明" min-width="220" />
            <el-table-column label="提醒策略" width="140">
              <template #default>
                <el-tag size="small" type="warning">提前 7 天自动提醒</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 药品维护对话框 -->
    <el-dialog v-model="showDrugModal" :title="drugForm.id ? '编辑药品' : '新增药品'" width="520px">
      <el-form :model="drugForm" label-width="90px">
        <el-form-item label="药品名称 *" required>
          <el-input v-model="drugForm.name" placeholder="如：阿莫西林克拉维酸钾片" />
        </el-form-item>
        <el-form-item label="商品名称">
          <el-input v-model="drugForm.tradeName" placeholder="如：速诺" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="drugForm.category" style="width: 100%">
            <el-option label="抗生素消炎" value="抗生素消炎" />
            <el-option label="体内外驱虫" value="体内外驱虫" />
            <el-option label="消化系统" value="消化系统" />
            <el-option label="外用滴剂" value="外用滴剂" />
          </el-select>
        </el-form-item>
        <el-form-item label="规格">
          <el-input v-model="drugForm.specification" placeholder="如：50mg*10片" />
        </el-form-item>
        <el-form-item label="零售单价(元) *" required>
          <el-input-number v-model="drugForm.price" :min="0" :precision="2" :step="1" />
        </el-form-item>
        <el-form-item label="当前库存">
          <el-input-number v-model="drugForm.stock" :min="0" />
        </el-form-item>
        <el-form-item label="禁忌提示">
          <el-input v-model="drugForm.contraindication" placeholder="如：对青霉素类过敏动物禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDrugModal = false">取消</el-button>
        <el-button type="primary" @click="saveDrug">保存药品</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listDrugs, saveDrug as saveDrugApi, deleteDrug } from '@/api/dict'

const activeTab = ref('drugs')
const searchDrugKeyword = ref('')

const drugList = ref([
  { id: 1, code: 'DRUG001', name: '阿莫西林克拉维酸钾片', tradeName: '速诺', category: '抗生素消炎', specification: '50mg*10片', dosageForm: '片剂', price: 68.0, stock: 45, contraindication: '青霉素过敏动物禁用' },
  { id: 2, code: 'DRUG002', name: '拜宠清牛肉味体内驱虫片', tradeName: '拜宠清', category: '体内外驱虫', specification: '1片/盒', dosageForm: '咀嚼片', price: 45.0, stock: 120, contraindication: '幼犬未满2周龄禁用' },
  { id: 3, code: 'DRUG003', name: '福来恩犬用体外驱虫滴剂', tradeName: '福来恩', category: '体内外驱虫', specification: '0.67ml*3支', dosageForm: '滴剂', price: 118.0, stock: 8, contraindication: '禁止口服，滴于舔舐不到的后颈' }
])

const loadDrugData = async () => {
  try {
    const res = await listDrugs()
    const records = res?.records || (Array.isArray(res) ? res : null)
    if (records && records.length > 0) {
      drugList.value = records.map(d => {
        let meta = {}
        try {
          if (d.remark && d.remark.startsWith('{')) {
            meta = JSON.parse(d.remark)
          }
        } catch (e) {}
        return {
          id: d.id,
          code: d.dictCode || `DRUG_${d.id}`,
          name: d.dictLabel || d.name,
          tradeName: d.dictLabel?.match(/\((.*?)\)/)?.[1] || d.dictLabel || '',
          category: '抗感染/常用药',
          specification: meta.spec || d.specification || '常规规格',
          dosageForm: meta.dosageForm || '片剂',
          price: meta.price || d.price || 50.0,
          stock: d.stock || 50,
          contraindication: meta.desc || d.contraindication || '遵兽医医嘱用药'
        }
      })
    }
  } catch (e) {}
}

onMounted(() => {
  loadDrugData()
})

const filteredDrugs = computed(() => {
  if (!searchDrugKeyword.value) return drugList.value
  return drugList.value.filter((d) => d.name.includes(searchDrugKeyword.value) || d.tradeName.includes(searchDrugKeyword.value))
})

const serviceItems = ref([
  { id: 1, code: 'SRV001', name: '普通门诊诊查费', type: '诊金', price: 30.0, deptName: '全院' },
  { id: 2, code: 'SRV002', name: '全血细胞分析五分类', type: '检验化验', price: 90.0, deptName: '检验室' },
  { id: 3, code: 'SRV003', name: '腹部彩色超声多普勒探查', type: '影像检查', price: 150.0, deptName: 'B超室' },
  { id: 4, code: 'SRV004', name: '犬细小病毒抗原检测试纸板', type: '快检化验', price: 80.0, deptName: '检验室' }
])

const vaccineTemplates = ref([
  { id: 1, name: '幼犬三联核心疫苗程序', targetSpecies: '犬类', totalShots: 3, intervalDays: 21, description: '首次接种满45天，后续每隔21天一针，共3针；加打一针狂犬' },
  { id: 2, name: '幼猫猫三联基础免疫', targetSpecies: '猫咪', totalShots: 3, intervalDays: 28, description: '满8周龄接种第1针，间隔4周打第2、3针；满16周接种狂犬' },
  { id: 3, name: '成年犬猫年度加强免疫', targetSpecies: '犬猫通用', totalShots: 1, intervalDays: 330, description: '基础免疫完成后，每年强化接种核心疫苗1针+狂犬1针' }
])

const showDrugModal = ref(false)
const drugForm = reactive({ id: null, code: '', name: '', tradeName: '', category: '抗生素消炎', specification: '', price: 0, stock: 10, contraindication: '' })

const openDrugDialog = (drug = null) => {
  if (drug) {
    Object.assign(drugForm, drug)
  } else {
    drugForm.id = null
    drugForm.code = 'DRUG00' + (drugList.value.length + 1)
    drugForm.name = ''
    drugForm.tradeName = ''
    drugForm.price = 0
    drugForm.stock = 20
    drugForm.contraindication = ''
  }
  showDrugModal.value = true
}

const saveDrug = async () => {
  if (!drugForm.name) return
  try {
    const remarkObj = {
      spec: drugForm.specification,
      price: drugForm.price,
      desc: drugForm.contraindication,
      dosageForm: drugForm.dosageForm || '片剂'
    }
    await saveDrugApi({
      id: drugForm.id,
      dictType: 'drug_catalog',
      dictCode: drugForm.code || `DRUG_${Date.now()}`,
      dictLabel: drugForm.name,
      remark: JSON.stringify(remarkObj),
      status: 1
    })
    ElMessage.success('药品字典保存成功')
    showDrugModal.value = false
    await loadDrugData()
  } catch (e) {
    ElMessage.error(e?.message || '保存药品字典失败')
  }
}

const deleteDrugItem = async (drug) => {
  ElMessageBox.confirm(`确认删除药品【${drug.name}】吗？`, '提示', { type: 'warning' }).then(async () => {
    try {
      await deleteDrug(drug.id)
      ElMessage.success('已删除')
      await loadDrugData()
    } catch (e) {
      ElMessage.error(e?.message || '删除失败')
    }
  }).catch(() => {})
}

const openServiceDialog = () => {
  ElMessage.info('可维护诊疗项目价格标准')
}
</script>

<style scoped lang="scss">
.tab-toolbar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.sub-info {
  font-size: 12px;
  color: #64748b;
}

.price-text {
  font-weight: 700;
  color: #dc2626;
}
</style>
