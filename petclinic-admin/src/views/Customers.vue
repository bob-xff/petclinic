<template>
  <div class="app-container customers-page">
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true" :model="filterForm">
        <el-form-item label="客户搜索">
          <el-input
            v-model="filterForm.keyword"
            placeholder="宠主姓名 / 手机号 / 宠物昵称"
            clearable
            @keyup.enter="fetchOwnerList"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :icon="Search" @click="fetchOwnerList">查询</el-button>
          <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
          <el-button type="success" :icon="Plus" @click="showAddOwnerDialog = true">
            新建客户建档
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>客户与宠物全景档案库</span>
          <span class="sub-rule">规则：支持多宠家庭建档；爽约累计达2次将自动锁定预约权限7天</span>
        </div>
      </template>

      <el-table v-loading="loading" :data="ownerList" stripe border style="width: 100%">
        <el-table-column prop="id" label="客户卡号" width="100" />
        <el-table-column prop="realName" label="宠主姓名" width="130">
          <template #default="{ row }">
            <span class="owner-name">{{ row.realName }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="联系手机" width="130" />
        <el-table-column label="名下宠物数量" width="120" align="center">
          <template #default="{ row }">
            <el-tag type="primary" round>{{ row.petCount !== undefined ? row.petCount : (row.pets ? row.pets.length : 0) }} 只</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="memberPoints" label="会员积分" width="100" />
        <el-table-column prop="missCount" label="近30天爽约" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="row.missCount >= 2 ? 'danger' : 'info'">
              {{ row.missCount || 0 }} 次 {{ row.missCount >= 2 ? '(已限制预约)' : '' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="160" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="openOwnerPets(row)">
              查看宠物 ({{ row.pets ? row.pets.length : (row.petCount ?? 0) }})
            </el-button>
            <el-button type="success" link size="small" @click="openAddPetDialog(row)">
              + 添加爱宠
            </el-button>
            <el-button
              v-if="row.missCount >= 2"
              type="danger"
              link
              size="small"
              @click="handleResetMiss(row)"
            >
              解除预约限制
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 客户下属多宠管理抽屉 -->
    <el-drawer
      v-model="showPetsDrawer"
      :title="`${currentOwner?.realName || ''} 的宠物健康档案`"
      size="640px"
    >
      <div v-if="currentOwner" class="drawer-pet-list">
        <div class="drawer-header-actions">
          <span>共绑定 {{ currentOwner.pets?.length || 0 }} 只宠物</span>
          <el-button type="primary" size="small" :icon="Plus" @click="openAddPetDialog(currentOwner)">
            新增绑定宠物
          </el-button>
        </div>

        <div v-for="pet in currentOwner.pets || []" :key="pet.id" class="pet-block">
          <PetCard :pet="pet" :hoverable="false">
            <template #action>
              <el-button size="small" type="primary" plain @click="showWeightCurve(pet)">
                体重曲线
              </el-button>
            </template>
          </PetCard>
        </div>
      </div>
    </el-drawer>

    <!-- 新建客户建档弹窗 -->
    <el-dialog v-model="showAddOwnerDialog" title="新建客户资料建档" width="460px">
      <el-form ref="addOwnerFormRef" :model="addOwnerForm" :rules="addOwnerRules" label-width="90px">
        <el-form-item label="客户姓名" prop="realName">
          <el-input v-model="addOwnerForm.realName" placeholder="如：李建国" />
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="addOwnerForm.phone" placeholder="11位手机号" />
        </el-form-item>
        <el-form-item label="会员等级">
          <el-select v-model="addOwnerForm.level" style="width: 100%">
            <el-option label="普通会员" value="STANDARD" />
            <el-option label="银卡会员" value="SILVER" />
            <el-option label="金卡会员" value="GOLD" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddOwnerDialog = false">取消</el-button>
        <el-button type="primary" @click="submitAddOwner">确认建档</el-button>
      </template>
    </el-dialog>

    <!-- 添加宠物档案弹窗 -->
    <el-dialog v-model="showAddPetDialog" title="登记新宠物" width="480px">
      <el-form ref="addPetFormRef" :model="addPetForm" :rules="addPetRules" label-width="90px">
        <el-form-item label="宠物名字" prop="name">
          <el-input v-model="addPetForm.name" placeholder="如：布丁" />
        </el-form-item>
        <el-form-item label="物种" prop="species">
          <el-radio-group v-model="addPetForm.species">
            <el-radio label="犬">犬类</el-radio>
            <el-radio label="猫">猫咪</el-radio>
            <el-radio label="异宠">其他</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="品种" prop="breed">
          <el-input v-model="addPetForm.breed" placeholder="如：柯基 / 英短" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="addPetForm.gender">
            <el-radio :label="1">雄性(公)</el-radio>
            <el-radio :label="2">雌性(母)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="绝育状态">
          <el-switch v-model="addPetForm.isNeutered" active-text="已绝育" inactive-text="未绝育" />
        </el-form-item>
        <el-form-item label="体重(kg)" prop="weight">
          <el-input-number v-model="addPetForm.weight" :precision="2" :step="0.1" :min="0.1" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddPetDialog = false">取消</el-button>
        <el-button type="primary" @click="submitAddPet">确认登记</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { listOwners, createOwner, resetOwnerMissCount } from '@/api/owner'
import { createPet } from '@/api/pet'
import PetCard from '@/components/PetCard.vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const filterForm = reactive({ keyword: '' })

const ownerList = ref([])

const showPetsDrawer = ref(false)
const currentOwner = ref(null)

const showAddOwnerDialog = ref(false)
const addOwnerForm = reactive({ realName: '', phone: '', level: 'STANDARD' })
const addOwnerRules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }]
}

const showAddPetDialog = ref(false)
const addPetForm = reactive({ name: '', species: '犬', breed: '', gender: 1, isNeutered: false, weight: 5.0 })
const addPetRules = {
  name: [{ required: true, message: '请输入宠物名', trigger: 'blur' }],
  breed: [{ required: true, message: '请输入品种', trigger: 'blur' }]
}

const fetchOwnerList = async () => {
  loading.value = true
  try {
    const res = await listOwners(filterForm)
    ownerList.value = res?.records || (Array.isArray(res) ? res : [])
  } catch (e) {
    ElMessage.error(e?.message || '加载客户与宠物档案失败')
    ownerList.value = []
  } finally {
    loading.value = false
  }
}

const resetFilters = () => {
  filterForm.keyword = ''
  fetchOwnerList()
}

const openOwnerPets = (owner) => {
  currentOwner.value = owner
  showPetsDrawer.value = true
}

const openAddPetDialog = (owner) => {
  currentOwner.value = owner
  addPetForm.name = ''
  addPetForm.breed = ''
  showAddPetDialog.value = true
}

const submitAddOwner = async () => {
  if (!addOwnerForm.realName || !addOwnerForm.phone) {
    ElMessage.warning('请填写客户姓名与手机号')
    return
  }
  try {
    await createOwner(addOwnerForm)
    ElMessage.success('新客户建档成功！')
    showAddOwnerDialog.value = false
    await fetchOwnerList()
  } catch (e) {
    ElMessage.error(e?.message || '新增客户建档失败')
  }
}

const submitAddPet = async () => {
  if (!addPetForm.name || !addPetForm.breed) {
    ElMessage.warning('请填写宠物名称与品种')
    return
  }
  try {
    await createPet({ ownerId: currentOwner.value.id, ...addPetForm })
    ElMessage.success(`成功为客户登记新宠物【${addPetForm.name}】`)
    showAddPetDialog.value = false
    await fetchOwnerList()
  } catch (e) {
    ElMessage.error(e?.message || '登记宠物失败')
  }
}

const handleResetMiss = (owner) => {
  ElMessageBox.confirm(
    `确认解除客户 ${owner.realName} 的爽约限制，将其近30天爽约次数重置为 0 吗？`,
    '解除预约限制',
    { confirmButtonText: '确定解除', cancelButtonText: '取消', type: 'warning' }
  ).then(async () => {
    try {
      await resetOwnerMissCount(owner.id)
      owner.missCount = 0
      ElMessage.success('已解除爽约锁定，恢复预约挂号资格')
    } catch (e) {
      ElMessage.error(e?.message || '解除爽约限制失败')
    }
  }).catch(() => {})
}

const showWeightCurve = (pet) => {
  ElMessage.info(`宠物【${pet.name}】当前建档体重：${pet.weight ?? '--'} kg`)
}

onMounted(() => {
  fetchOwnerList()
})
</script>

<style scoped lang="scss">
.sub-rule {
  font-size: 12px;
  color: #64748b;
  font-weight: normal;
  margin-left: 10px;
}

.owner-name {
  font-weight: 600;
  color: #1e293b;
}

.drawer-pet-list {
  display: flex;
  flex-direction: column;
  gap: 12px;

  .drawer-header-actions {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;
    font-size: 13px;
    color: #64748b;
  }
}
</style>
