<template>
  <view class="pet-list-page safe-bottom">
    <view class="header-tip">
      <text class="tip-title">多宠家庭档案中心</text>
      <text class="tip-sub">支持绑定与管理多只爱宠，建立独立电子病历与免疫本</text>
    </view>

    <!-- 宠物卡片列表 -->
    <view class="pet-container">
      <view v-if="pets.length === 0" class="empty-placeholder">
        <text class="empty-icon">🐾</text>
        <text>您还没有添加爱宠档案</text>
        <button class="btn-primary add-first-btn" @tap="openAddModal">立即建档</button>
      </view>

      <view v-else class="pet-cards-list">
        <PetCard
          v-for="pet in pets"
          :key="pet.id"
          :pet="pet"
          @click="viewPetDetail(pet)"
        />
      </view>
    </view>

    <!-- 右下角悬浮添加宠物按钮 (FAB) -->
    <view class="fab-btn" @tap="openAddModal">
      <text class="fab-icon">+</text>
      <text class="fab-text">添加</text>
    </view>

    <!-- 新增宠物弹窗表单 (Modal Drawer) -->
    <view v-if="showModal" class="modal-mask" @tap.self="closeModal">
      <view class="modal-body">
        <view class="modal-header">
          <text class="modal-title">添加新宠物档案</text>
          <text class="modal-close" @tap="closeModal">✕</text>
        </view>

        <scroll-view class="modal-scroll" scroll-y="true">
          <view class="form-group">
            <text class="label">宠物物种 *</text>
            <view class="species-select">
              <view
                class="species-option"
                :class="{ active: newPet.species === 'cat' }"
                @tap="newPet.species = 'cat'"
              >
                <text class="icon">🐱</text>
                <text class="txt">猫咪</text>
              </view>
              <view
                class="species-option"
                :class="{ active: newPet.species === 'dog' }"
                @tap="newPet.species = 'dog'"
              >
                <text class="icon">🐶</text>
                <text class="txt">狗狗</text>
              </view>
              <view
                class="species-option"
                :class="{ active: newPet.species === 'other' }"
                @tap="newPet.species = 'other'"
              >
                <text class="icon">🐰</text>
                <text class="txt">异宠/其他</text>
              </view>
            </view>
          </view>

          <view class="form-group">
            <text class="label">宠物名字 *</text>
            <input v-model="newPet.name" class="input" placeholder="例如：奶茶 / 雪球" />
          </view>

          <view class="form-group">
            <text class="label">品种</text>
            <input v-model="newPet.breed" class="input" placeholder="例如：英国短毛猫 / 柴犬" />
          </view>

          <view class="form-group">
            <text class="label">性别</text>
            <view class="gender-radio">
              <view
                class="gender-btn"
                :class="{ active: newPet.gender === '公' }"
                @tap="newPet.gender = '公'"
              >
                ♂ 公
              </view>
              <view
                class="gender-btn"
                :class="{ active: newPet.gender === '母' }"
                @tap="newPet.gender = '母'"
              >
                ♀ 母
              </view>
            </view>
          </view>

          <view class="form-group">
            <text class="label">出生日期</text>
            <picker mode="date" :value="newPet.birthDate" @change="onDateChange">
              <view class="picker-val">
                {{ newPet.birthDate || '点击选择爱宠生日' }}
              </view>
            </picker>
          </view>

          <view class="form-group">
            <text class="label">当前体重 (kg) *</text>
            <input v-model="newPet.weight" type="digit" class="input" placeholder="例如：4.5" />
          </view>

          <view class="form-group">
            <text class="label">绝育状态</text>
            <view class="gender-radio">
              <view
                class="gender-btn"
                :class="{ active: newPet.isNeutered === 1 }"
                @tap="newPet.isNeutered = 1"
              >
                已绝育
              </view>
              <view
                class="gender-btn"
                :class="{ active: newPet.isNeutered === 0 }"
                @tap="newPet.isNeutered = 0"
              >
                未绝育
              </view>
            </view>
          </view>

          <view class="form-group">
            <text class="label">已知过敏史 / 特殊体况</text>
            <input v-model="newPet.allergyHistory" class="input" placeholder="例如：青霉素过敏、易应激、骨折史" />
          </view>
        </scroll-view>

        <view class="modal-footer">
          <button class="btn-cancel" @tap="closeModal">取消</button>
          <button class="btn-primary flex-1" :loading="saving" @tap="handleSavePet">
            确认建档保存
          </button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { onPullDownRefresh } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import PetCard from '../../components/PetCard.vue'
import * as petApi from '../../api/pet'

const userStore = useUserStore()
const pets = computed(() => userStore.petList)

const showModal = ref(false)
const saving = ref(false)

const newPet = reactive({
  name: '',
  species: 'cat',
  breed: '',
  gender: '公',
  birthDate: '2025-06-01',
  weight: '',
  isNeutered: 1,
  allergyHistory: ''
})

onMounted(async () => {
  await loadPets()
})

onPullDownRefresh(async () => {
  await loadPets()
  uni.stopPullDownRefresh()
})

async function loadPets() {
  await userStore.fetchPets()
}

function viewPetDetail(pet) {
  uni.navigateTo({
    url: `/pages/pet/detail?id=${pet.id}`
  })
}

function openAddModal() {
  newPet.name = ''
  newPet.species = 'cat'
  newPet.breed = ''
  newPet.gender = '公'
  newPet.birthDate = '2025-06-01'
  newPet.weight = ''
  newPet.isNeutered = 1
  newPet.allergyHistory = ''
  showModal.value = true
}

function closeModal() {
  showModal.value = false
}

function onDateChange(e) {
  newPet.birthDate = e.detail.value
}

async function handleSavePet() {
  if (!newPet.name.trim()) {
    return uni.showToast({ title: '请输入宠物名字', icon: 'none' })
  }
  if (!newPet.weight) {
    return uni.showToast({ title: '请输入宠物体重', icon: 'none' })
  }
  if (!userStore.token) {
    return uni.navigateTo({ url: '/pages/login/login' })
  }

  saving.value = true
  try {
    const ownerId = userStore.userInfo?.ownerId || userStore.userInfo?.id
    const payload = {
      ...newPet,
      ownerId,
      weight: parseFloat(newPet.weight)
    }

    await petApi.addPet(payload)
    await userStore.fetchPets()
    uni.showToast({ title: '建档成功', icon: 'success' })
    closeModal()
  } catch (e) {
    uni.showToast({ title: e?.message || '建档保存失败，请重试', icon: 'none' })
  } finally {
    saving.value = false
  }
}
</script>

<style lang="scss" scoped>
.pet-list-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding: 24rpx;
  position: relative;
}

.header-tip {
  margin-bottom: 24rpx;

  .tip-title {
    font-size: 32rpx;
    font-weight: bold;
    color: $text-main;
    display: block;
    margin-bottom: 6rpx;
  }

  .tip-sub {
    font-size: 22rpx;
    color: $text-secondary;
  }
}

.pet-cards-list {
  padding-bottom: 120rpx;
}

.add-first-btn {
  margin-top: 24rpx;
  width: 240rpx;
}

/* 悬浮 FAB 按钮 */
.fab-btn {
  position: fixed;
  right: 40rpx;
  bottom: 80rpx;
  width: 120rpx;
  height: 120rpx;
  border-radius: 60rpx;
  background: $primary-gradient;
  box-shadow: 0 10rpx 24rpx rgba(255, 154, 60, 0.4);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  z-index: 100;
  transition: transform 0.2s;

  &:active {
    transform: scale(0.92);
  }

  .fab-icon {
    font-size: 44rpx;
    font-weight: bold;
    line-height: 1;
  }

  .fab-text {
    font-size: 20rpx;
    font-weight: 500;
  }
}

/* 弹窗抽屉 */
.modal-mask {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: flex-end;
  z-index: 200;
}

.modal-body {
  width: 100%;
  max-height: 85vh;
  background: #ffffff;
  border-top-left-radius: 36rpx;
  border-top-right-radius: 36rpx;
  padding: 32rpx 32rpx 40rpx;
  display: flex;
  flex-direction: column;

  .modal-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-bottom: 24rpx;
    border-bottom: 1rpx solid $border-color;

    .modal-title {
      font-size: 32rpx;
      font-weight: bold;
      color: $text-main;
    }

    .modal-close {
      font-size: 36rpx;
      color: $text-placeholder;
      padding: 10rpx;
    }
  }

  .modal-scroll {
    flex: 1;
    max-height: 60vh;
    padding: 24rpx 0;

    .form-group {
      margin-bottom: 24rpx;

      .label {
        font-size: 26rpx;
        font-weight: 600;
        color: $text-main;
        display: block;
        margin-bottom: 12rpx;
      }

      .input {
        height: 80rpx;
        background: #F9F9F9;
        border-radius: $radius-base;
        padding: 0 24rpx;
        font-size: 26rpx;
        color: $text-main;
        border: 1rpx solid #ECECEC;
      }

      .picker-val {
        height: 80rpx;
        line-height: 80rpx;
        background: #F9F9F9;
        border-radius: $radius-base;
        padding: 0 24rpx;
        font-size: 26rpx;
        color: $text-main;
        border: 1rpx solid #ECECEC;
      }

      .species-select {
        display: flex;
        gap: 20rpx;

        .species-option {
          flex: 1;
          display: flex;
          flex-direction: column;
          align-items: center;
          padding: 16rpx 0;
          background: #F9F9F9;
          border-radius: $radius-base;
          border: 2rpx solid transparent;

          &.active {
            border-color: $primary;
            background: #FFF4E8;

            .txt { color: $primary; font-weight: bold; }
          }

          .icon { font-size: 40rpx; margin-bottom: 6rpx; }
          .txt { font-size: 24rpx; color: $text-regular; }
        }
      }

      .gender-radio {
        display: flex;
        gap: 24rpx;

        .gender-btn {
          flex: 1;
          height: 72rpx;
          line-height: 72rpx;
          text-align: center;
          background: #F9F9F9;
          border-radius: $radius-round;
          font-size: 26rpx;
          color: $text-regular;
          border: 2rpx solid transparent;

          &.active {
            border-color: $primary;
            background: #FFF4E8;
            color: $primary;
            font-weight: bold;
          }
        }
      }
    }
  }

  .modal-footer {
    display: flex;
    gap: 20rpx;
    padding-top: 16rpx;

    .btn-cancel {
      width: 200rpx;
      height: 80rpx;
      line-height: 76rpx;
      border-radius: $radius-round;
      background: #ffffff;
      border: 2rpx solid #D9D9D9;
      color: $text-secondary;
      font-size: 28rpx;
    }
  }
}
</style>
