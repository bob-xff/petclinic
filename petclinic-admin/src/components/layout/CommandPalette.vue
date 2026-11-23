<template>
  <el-dialog
    v-model="visible"
    :show-header="false"
    width="540px"
    class="command-palette-dialog"
    destroy-on-close
    append-to-body
  >
    <div class="command-palette-box">
      <!-- 搜索输入框 -->
      <div class="search-input-header">
        <span class="icon">🔍</span>
        <input
          ref="inputRef"
          v-model="query"
          placeholder="全局指令检索：输入手机尾号/宠物名/病历号/功能跳转..."
          class="palette-input"
          @keydown.down.prevent="moveSelection(1)"
          @keydown.up.prevent="moveSelection(-1)"
          @keydown.enter="handleSelectActive"
        />
        <span class="esc-badge" @click="visible = false">ESC</span>
      </div>

      <!-- 搜索结果列表 -->
      <div class="results-list">
        <div class="section-title">快捷导航与业务直达</div>
        <div
          v-for="(item, idx) in filteredActions"
          :key="item.id"
          class="action-item"
          :class="{ active: selectedIndex === idx }"
          @click="executeAction(item)"
          @mouseenter="selectedIndex = idx"
        >
          <span class="action-icon">{{ item.icon }}</span>
          <div class="action-meta">
            <span class="action-title">{{ item.title }}</span>
            <span class="action-desc">{{ item.desc }}</span>
          </div>
          <span class="action-badge">{{ item.badge }}</span>
        </div>

        <div v-if="filteredActions.length === 0" class="empty-results">
          未检索到相关业务指令或档案
        </div>
      </div>

      <div class="palette-footer">
        <span>↑↓ 导航选择</span>
        <el-divider direction="vertical" />
        <span>↵ 确认执行</span>
        <el-divider direction="vertical" />
        <span>ESC 关闭</span>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const visible = ref(false)
const query = ref('')
const selectedIndex = ref(0)
const inputRef = ref(null)

const allActions = [
  { id: 'checkin', title: '到店签到与核销台', desc: '快速扫码核销、发号与迟到规则判定', icon: '🎟️', path: '/checkin', badge: '前台护士' },
  { id: 'consult', title: '门诊接诊工作台', desc: '三栏式心流接诊、SOAP病历、处方化验开立', icon: '🩺', path: '/consultation', badge: '门诊兽医' },
  { id: 'billing', title: '门诊收费与退费清算', desc: '待付结算、扫码收费入账、发药解锁', icon: '💳', path: '/billing', badge: '前台收费' },
  { id: 'screen', title: '公共候诊叫号大屏', desc: '独立全屏展示 3 诊室叫号动态与隐私脱敏', icon: '📺', path: '/screen', badge: '大屏中心' },
  { id: 'admin-dash', title: '院长经营数据看板', desc: '门诊量、营收趋势、科室占比与医生效能', icon: '📊', path: '/admin/dashboard', badge: '院长管理' },
  { id: 'schedule', title: '医生出诊排班管理', desc: '周视图排班矩阵与 30 分钟号源切片配置', icon: '📅', path: '/admin/schedule', badge: '运营中台' },
  { id: 'sample-pet-1', title: '周小敏 · 爱宠 咪咪 (蓝猫)', desc: '手机 13800000006 · 今日挂号 A001', icon: '🐱', path: '/consultation?visitId=1', badge: '在诊患者' },
  { id: 'sample-pet-2', title: '李建国 · 爱宠 可可 (金毛)', desc: '手机 13800138001 · 候诊票 A002', icon: '🐕', path: '/checkin?code=AP20261117002', badge: '候诊中' }
]

const filteredActions = computed(() => {
  const q = query.value.trim().toLowerCase()
  if (!q) return allActions
  return allActions.filter(a =>
    a.title.toLowerCase().includes(q) ||
    a.desc.toLowerCase().includes(q) ||
    a.badge.toLowerCase().includes(q)
  )
})

const moveSelection = (step) => {
  if (filteredActions.value.length === 0) return
  selectedIndex.value = (selectedIndex.value + step + filteredActions.value.length) % filteredActions.value.length
}

const handleSelectActive = () => {
  const act = filteredActions.value[selectedIndex.value]
  if (act) executeAction(act)
}

const executeAction = (action) => {
  visible.value = false
  if (action.path) {
    if (action.path === '/screen') {
      window.open('/screen', '_blank')
    } else {
      router.push(action.path)
    }
  }
}

const open = () => {
  visible.value = true
  query.value = ''
  selectedIndex.value = 0
  nextTick(() => {
    inputRef.value?.focus()
  })
}

const handleKeyDown = (e) => {
  if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    if (visible.value) {
      visible.value = false
    } else {
      open()
    }
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeyDown)
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeyDown)
})

defineExpose({ open })
</script>

<style lang="scss">
.command-palette-dialog {
  border-radius: 12px !important;
  overflow: hidden;
  box-shadow: 0 20px 45px rgba(15, 23, 42, 0.25) !important;
  .el-dialog__body {
    padding: 0 !important;
  }
}

.command-palette-box {
  background: #FFFFFF;
  display: flex;
  flex-direction: column;

  .search-input-header {
    display: flex;
    align-items: center;
    padding: 14px 18px;
    border-bottom: 1px solid #E5E7EB;
    gap: 10px;

    .icon {
      font-size: 16px;
    }

    .palette-input {
      flex: 1;
      border: none;
      outline: none;
      font-size: 15px;
      color: #0F172A;
      background: transparent;
      &::placeholder {
        color: #94A3B8;
        font-size: 13.5px;
      }
    }

    .esc-badge {
      background: #F1F5F9;
      color: #64748B;
      font-size: 11px;
      padding: 2px 6px;
      border-radius: 4px;
      font-weight: 600;
      cursor: pointer;
    }
  }

  .results-list {
    max-height: 340px;
    overflow-y: auto;
    padding: 8px 10px;

    .section-title {
      font-size: 11px;
      font-weight: 600;
      color: #94A3B8;
      padding: 6px 10px 4px;
      letter-spacing: 0.04em;
    }

    .action-item {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 10px 12px;
      border-radius: 8px;
      cursor: pointer;
      transition: background 0.15s;

      .action-icon {
        font-size: 18px;
        width: 24px;
        text-align: center;
      }

      .action-meta {
        flex: 1;
        display: flex;
        flex-direction: column;

        .action-title {
          font-size: 14px;
          font-weight: 600;
          color: #0F172A;
        }

        .action-desc {
          font-size: 11.5px;
          color: #64748B;
        }
      }

      .action-badge {
        font-size: 11px;
        background: #F1F5F9;
        color: #475569;
        padding: 2px 6px;
        border-radius: 4px;
      }

      &.active {
        background: #F0FDF9;
        .action-title {
          color: #0D7A6F;
        }
        .action-badge {
          background: #E6F4F1;
          color: #0D7A6F;
        }
      }
    }

    .empty-results {
      padding: 30px;
      text-align: center;
      font-size: 13px;
      color: #94A3B8;
    }
  }

  .palette-footer {
    display: flex;
    align-items: center;
    padding: 8px 16px;
    background: #F8FAFC;
    border-top: 1px solid #F1F5F9;
    font-size: 11.5px;
    color: #64748B;
    gap: 8px;
  }
}
</style>
