<template>
  <div class="app-container department-page">
    <el-row :gutter="18">
      <!-- 左侧：科室与诊室房间配置 -->
      <el-col :xs="24" :lg="9">
        <el-card class="table-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>门诊科室与诊室列表</span>
              <el-button type="primary" size="small" :icon="Plus" @click="openDeptDialog()">
                新增科室
              </el-button>
            </div>
          </template>

          <el-table :data="deptList" border stripe style="width: 100%">
            <el-table-column prop="name" label="科室名称" min-width="120" />
            <el-table-column prop="roomNumber" label="诊室房间" width="100">
              <template #default="{ row }">
                <el-tag size="small">{{ row.roomNumber }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openDeptDialog(row)">编辑</el-button>
                <el-button type="danger" link size="small" @click="deleteDept(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>

      <!-- 右侧：医生档案与挂号配置 -->
      <el-col :xs="24" :lg="15">
        <el-card class="table-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>门诊兽医档案与挂号费维护</span>
              <el-button type="success" size="small" :icon="Plus" @click="openDoctorDialog()">
                新增执业兽医
              </el-button>
            </div>
          </template>

          <el-table :data="doctorList" border stripe style="width: 100%">
            <el-table-column label="兽医姓名" min-width="140">
              <template #default="{ row }">
                <div class="doctor-name-cell">
                  <b>{{ row.name }}</b>
                  <el-tag size="small" type="success" effect="plain">{{ row.title }}</el-tag>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="deptName" label="所属科室" width="130" />
            <el-table-column prop="specialty" label="专业特长" min-width="150" show-overflow-tooltip />
            <el-table-column prop="consultFee" label="挂号费(元)" width="100">
              <template #default="{ row }">
                <span class="fee-text">¥ {{ row.consultFee }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="80" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
                  {{ row.status === 1 ? '在职' : '休假' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right" align="center">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openDoctorDialog(row)">编辑</el-button>
                <el-button type="danger" link size="small" @click="deleteDoc(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 科室编辑对话框 -->
    <el-dialog v-model="showDeptModal" :title="deptForm.id ? '编辑科室' : '新增科室'" width="420px">
      <el-form :model="deptForm" label-width="90px">
        <el-form-item label="科室名称 *" required>
          <el-input v-model="deptForm.name" placeholder="如：1号内科诊室" />
        </el-form-item>
        <el-form-item label="房间编号 *" required>
          <el-input v-model="deptForm.roomNumber" placeholder="如：101室" />
        </el-form-item>
        <el-form-item label="科室说明">
          <el-input v-model="deptForm.description" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDeptModal = false">取消</el-button>
        <el-button type="primary" @click="saveDept">保存</el-button>
      </template>
    </el-dialog>

    <!-- 医生编辑对话框 -->
    <el-dialog v-model="showDocModal" :title="docForm.id ? '编辑医生档案' : '新增执业兽医'" width="520px">
      <el-form :model="docForm" label-width="100px">
        <el-form-item label="医生姓名 *" required>
          <el-input v-model="docForm.name" placeholder="如：张明华" />
        </el-form-item>
        <el-form-item label="专业职称 *" required>
          <el-select v-model="docForm.title" style="width: 100%">
            <el-option label="主治兽医" value="主治兽医" />
            <el-option label="主任兽医师" value="主任兽医师" />
            <el-option label="执业兽医" value="执业兽医" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属科室 *" required>
          <el-select v-model="docForm.deptId" style="width: 100%">
            <el-option v-for="d in deptList" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="门诊挂号费(元) *" required>
          <el-input-number v-model="docForm.consultFee" :min="0" :step="10" />
        </el-form-item>
        <el-form-item label="专业特长">
          <el-input v-model="docForm.specialty" type="textarea" :rows="2" placeholder="如：犬猫消化系统疾病、老年慢性病" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDocModal = false">取消</el-button>
        <el-button type="primary" @click="saveDoctor">保存档案</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listDepartments,
  listDoctors,
  saveDepartment,
  deleteDepartment,
  createDoctor,
  updateDoctor,
  deleteDoctor
} from '@/api/doctor'

const deptList = ref([])
const doctorList = ref([])
const loadError = ref('')

const loadData = async () => {
  loadError.value = ''
  try {
    const depts = await listDepartments()
    if (Array.isArray(depts)) {
      deptList.value = depts.map(d => ({
        id: d.id,
        name: d.deptName || d.name,
        roomNumber: d.roomNumber || d.roomNo || `${d.id}01诊室`,
        description: d.description || ''
      }))
    }
  } catch (e) {
    loadError.value = e?.message || '加载科室列表失败'
    ElMessage.error(loadError.value)
  }

  try {
    const docs = await listDoctors({ pageNum: 1, pageSize: 50 })
    const records = docs?.records || (Array.isArray(docs) ? docs : [])
    doctorList.value = records.map(d => ({
      id: d.id,
      name: d.realName || d.name,
      title: d.title || '主治兽医师',
      deptId: d.deptId,
      deptName: d.deptName || (deptList.value.find(dp => dp.id === d.deptId)?.name || '门诊科室'),
      consultFee: d.consultationFee ?? d.consultFee ?? 30.0,
      specialty: d.specialty || '全科诊疗',
      status: d.status ?? 1
    }))
  } catch (e) {
    ElMessage.error(e?.message || '加载兽医师列表失败')
  }
}

onMounted(() => {
  loadData()
})

const showDeptModal = ref(false)
const deptForm = reactive({ id: null, name: '', roomNumber: '', description: '' })

const showDocModal = ref(false)
const docForm = reactive({ id: null, name: '', title: '主治兽医', deptId: 1, consultFee: 30.0, specialty: '' })

const openDeptDialog = (dept = null) => {
  if (dept) {
    Object.assign(deptForm, dept)
  } else {
    deptForm.id = null
    deptForm.name = ''
    deptForm.roomNumber = ''
    deptForm.description = ''
  }
  showDeptModal.value = true
}

const saveDept = async () => {
  if (!deptForm.name) return
  try {
    await saveDepartment({
      id: deptForm.id,
      deptName: deptForm.name,
      roomNumber: deptForm.roomNumber,
      description: deptForm.description
    })
    ElMessage.success('科室信息保存成功')
    showDeptModal.value = false
    await loadData()
  } catch (e) {
    ElMessage.error(e?.message || '保存科室失败')
  }
}

const deleteDept = async (dept) => {
  ElMessageBox.confirm(`确认删除科室【${dept.name}】吗？`, '提示', { type: 'warning' }).then(async () => {
    try {
      await deleteDepartment(dept.id)
      ElMessage.success('已删除')
      await loadData()
    } catch (e) {
      ElMessage.error(e?.message || '删除科室失败')
    }
  }).catch(() => {})
}

const openDoctorDialog = (doc = null) => {
  if (doc) {
    Object.assign(docForm, doc)
  } else {
    docForm.id = null
    docForm.name = ''
    docForm.title = '主治兽医'
    docForm.deptId = 1
    docForm.consultFee = 30.0
    docForm.specialty = ''
  }
  showDocModal.value = true
}

const saveDoctor = async () => {
  if (!docForm.name) return
  try {
    const payload = {
      realName: docForm.name,
      name: docForm.name,
      title: docForm.title,
      deptId: docForm.deptId,
      consultationFee: docForm.consultFee,
      specialty: docForm.specialty,
      status: 1
    }
    if (docForm.id) {
      await updateDoctor(docForm.id, payload)
    } else {
      await createDoctor(payload)
    }
    ElMessage.success('医生档案保存成功')
    showDocModal.value = false
    await loadData()
  } catch (e) {
    ElMessage.error(e?.message || '保存医生档案失败')
  }
}

const deleteDoc = async (doc) => {
  ElMessageBox.confirm(`确认注销医生【${doc.name}】档案吗？`, '提示', { type: 'warning' }).then(async () => {
    try {
      await deleteDoctor(doc.id)
      ElMessage.success('已注销档案')
      await loadData()
    } catch (e) {
      ElMessage.error(e?.message || '注销医生档案失败')
    }
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.doctor-name-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.fee-text {
  font-weight: 700;
  color: #2563eb;
}
</style>
