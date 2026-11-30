<template>
  <div class="layout-wrapper mp-aura-bg" :class="{ 'is-mobile': isMobile }">
    <!-- 桌面/平板端：悬浮岛屿式侧边导航栏 -->
    <aside v-if="!isMobile" class="desktop-sidebar-slot">
      <Sidebar :is-collapse="effectiveCollapse" />
    </aside>

    <!-- 窄屏/高倍缩放端：滑出式玻璃导航抽屉 -->
    <el-drawer
      v-model="mobileDrawerOpen"
      direction="ltr"
      :with-header="false"
      size="252px"
      class="mp-mobile-nav-drawer"
      append-to-body
    >
      <Sidebar
        :is-collapse="false"
        :is-drawer="true"
        @navigate="mobileDrawerOpen = false"
      />
    </el-drawer>

    <!-- 右侧流体主体工作区 (绝不锁死 overflow:hidden 导致缩放裁切) -->
    <div class="main-container">
      <Navbar
        :is-collapse="effectiveCollapse"
        :is-mobile="isMobile"
        @toggle-collapse="handleToggleMenu"
      />

      <main class="content-viewport">
        <router-view v-slot="{ Component }">
          <transition name="fade-transform" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import Sidebar from './components/Sidebar.vue'
import Navbar from './components/Navbar.vue'
import { useQueueStore } from '@/store/modules/queue'

const route = useRoute()
const queueStore = useQueueStore()

const isCollapse = ref(false)
const isMobile = ref(false)
const mobileDrawerOpen = ref(false)
const userToggledCollapse = ref(false)

const effectiveCollapse = computed(() => (isMobile.value ? false : isCollapse.value))

const syncViewportLayout = () => {
  const width = window.innerWidth
  const nextMobile = width < 960
  isMobile.value = nextMobile

  if (!nextMobile) {
    mobileDrawerOpen.value = false
    // 960px~1240px（如高倍DPI缩放或小屏笔记本）默认折叠侧栏给业务区让出空间
    if (!userToggledCollapse.value) {
      isCollapse.value = width < 1240
    }
  }
}

const handleToggleMenu = () => {
  if (isMobile.value) {
    mobileDrawerOpen.value = !mobileDrawerOpen.value
  } else {
    userToggledCollapse.value = true
    isCollapse.value = !isCollapse.value
  }
}

watch(
  () => route.fullPath,
  () => {
    mobileDrawerOpen.value = false
  }
)

onMounted(() => {
  syncViewportLayout()
  window.addEventListener('resize', syncViewportLayout, { passive: true })
  queueStore.initQueueConnection()
})

onUnmounted(() => {
  window.removeEventListener('resize', syncViewportLayout)
  queueStore.destroy()
})
</script>

<style scoped lang="scss">
.layout-wrapper {
  display: flex;
  align-items: flex-start;
  min-height: 100dvh;
  width: 100%;
  overflow-x: clip;
}

.desktop-sidebar-slot {
  position: sticky;
  top: 10px;
  height: calc(100dvh - 20px);
  margin: 10px 0 10px 10px;
  flex-shrink: 0;
  z-index: 30;
}

.main-container {
  flex: 1;
  min-width: 0;
  min-height: 100dvh;
  display: flex;
  flex-direction: column;
}

.content-viewport {
  flex: 1;
  min-width: 0;
  width: 100%;
}

/* 平板与高倍缩放微调外边距 */
@media (max-width: 1200px) {
  .desktop-sidebar-slot {
    top: 8px;
    height: calc(100dvh - 16px);
    margin: 8px 0 8px 8px;
  }
}

/* 页面切换过渡动画 */
.fade-transform-leave-active,
.fade-transform-enter-active {
  transition: opacity 0.18s cubic-bezier(0.4, 0, 0.2, 1), transform 0.18s cubic-bezier(0.4, 0, 0.2, 1);
}

.fade-transform-enter-from {
  opacity: 0;
  transform: translateY(4px);
}

.fade-transform-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
