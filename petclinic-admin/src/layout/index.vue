<template>
  <div class="layout-wrapper">
    <!-- 侧边导航栏 -->
    <Sidebar :is-collapse="isCollapse" />

    <!-- 右侧主体区域 -->
    <div class="main-container">
      <!-- 顶部导航栏 -->
      <Navbar :is-collapse="isCollapse" @toggle-collapse="toggleCollapse" />

      <!-- 主视图渲染区 -->
      <el-scrollbar class="content-scrollbar">
        <div class="content-body">
          <router-view v-slot="{ Component }">
            <transition name="fade-transform" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
      </el-scrollbar>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import Sidebar from './components/Sidebar.vue'
import Navbar from './components/Navbar.vue'
import { useQueueStore } from '@/store/modules/queue'

const isCollapse = ref(false)
const toggleCollapse = () => {
  isCollapse.value = !isCollapse.value
}

const queueStore = useQueueStore()

onMounted(() => {
  // 全局初始化叫号系统 WebSocket 监听
  queueStore.initQueueConnection()
})

onUnmounted(() => {
  queueStore.destroy()
})
</script>

<style scoped lang="scss">
.layout-wrapper {
  display: flex;
  height: 100vh;
  width: 100vw;
  overflow: hidden;
  background-color: #f8fafc;
}

.main-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  min-width: 0;
}

.content-scrollbar {
  flex: 1;
  background-color: #f8fafc;
}

.content-body {
  min-height: calc(100vh - 56px);
}

// 页面切换过渡动画
.fade-transform-leave-active,
.fade-transform-enter-active {
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

.fade-transform-enter-from {
  opacity: 0;
  transform: translateX(-10px);
}

.fade-transform-leave-to {
  opacity: 0;
  transform: translateX(10px);
}
</style>
