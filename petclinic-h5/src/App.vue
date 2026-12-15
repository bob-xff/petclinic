<script setup>
import { onLaunch, onShow, onHide } from '@dcloudio/uni-app'
import { useUserStore } from './store/user'

onLaunch(() => {
  console.log('[App] 小萌宠门诊 H5 启动')
  const userStore = useUserStore()
  // 检查本地登录态
  const token = uni.getStorageSync('petclinic_token')
  if (token) {
    userStore.checkLogin().catch(() => {
      userStore.token = ''
      userStore.userInfo = null
    })
  } else {
    console.log('[App] 未检测到登录 Token，处于游客态')
  }
})

onShow(() => {
  console.log('[App] 应用前台展示')
})

onHide(() => {
  console.log('[App] 应用切入后台')
})
</script>

<style lang="scss">
/* 全局基础重置与移动端适配 */
*,
*::before,
*::after {
  box-sizing: border-box;
}

page {
  background-color: #F4F6F3;
  color: $text-main;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'HarmonyOS Sans SC', 'Helvetica Neue', 'Microsoft YaHei', Arial, sans-serif;
  font-size: clamp(13px, 3.6vw, 15px);
  line-height: 1.5;
  -webkit-font-smoothing: antialiased;
  min-height: 100dvh;
}

/* 跨设备统一外壳：手机全屏铺满，平板/桌面浏览器自动居中成精致 500px 移动医疗端视口 */
@media (min-width: 540px) {
  body {
    background-color: #EAECE8;
    background-image:
      radial-gradient(50% 45% at 15% 15%, rgba(13, 148, 136, 0.1) 0%, transparent 70%),
      radial-gradient(45% 40% at 88% 85%, rgba(245, 158, 11, 0.08) 0%, transparent 70%);
  }

  uni-app,
  uni-page,
  uni-page-wrapper,
  uni-page-body {
    max-width: 500px !important;
    width: 100% !important;
    margin-left: auto !important;
    margin-right: auto !important;
    overflow-x: clip !important;
  }

  uni-page-wrapper {
    background: #F4F6F3;
    box-shadow: 0 20px 60px rgba(15, 23, 42, 0.12);
    border-left: 1px solid rgba(15, 23, 42, 0.06);
    border-right: 1px solid rgba(15, 23, 42, 0.06);
  }

  uni-page-head,
  .uni-page-head,
  uni-tabbar,
  .uni-tabbar-bottom .uni-tabbar,
  .action-footer,
  .bottom-pay-bar,
  .bottom-bar,
  .modal-body {
    max-width: 500px !important;
    width: 100% !important;
    left: 0 !important;
    right: 0 !important;
    margin-left: auto !important;
    margin-right: auto !important;
    transform: none !important;
  }

  .modal-body {
    margin: 0 !important;
  }

  .fab-btn {
    right: calc(50% - 230px) !important;
  }
}

/* 常用通用工具类 */
.container {
  padding: $spacing-base;
}

.card {
  background-color: $bg-card;
  border-radius: $radius-lg;
  padding: $spacing-base;
  margin-bottom: $spacing-base;
  box-shadow: $shadow-base;
}

.flex-row {
  display: flex;
  flex-direction: row;
  align-items: center;
}

.flex-col {
  display: flex;
  flex-direction: column;
}

.justify-between {
  justify-content: space-between;
}

.justify-center {
  justify-content: center;
}

.align-center {
  align-items: center;
}

.flex-1 {
  flex: 1;
}

/* 按钮通用规范 */
.btn-primary {
  background: $primary-gradient;
  color: #ffffff;
  font-size: $font-base;
  font-weight: 600;
  border-radius: $radius-round;
  border: none;
  height: 80rpx;
  line-height: 80rpx;
  text-align: center;
  box-shadow: $shadow-lg;
  transition: opacity 0.2s;

  &:active {
    opacity: 0.85;
  }

  &[disabled] {
    background: #e0e0e0;
    color: #a0a0a0;
    box-shadow: none;
  }
}

.btn-secondary {
  background-color: $primary-light;
  color: $primary;
  font-size: $font-base;
  font-weight: 500;
  border-radius: $radius-round;
  border: 2rpx solid rgba(13, 148, 136, 0.35);
  height: 80rpx;
  line-height: 76rpx;
  text-align: center;
}

/* 状态标签徽章 */
.badge-tag {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 16rpx;
  font-size: $font-xs;
  border-radius: $radius-round;
  font-weight: 500;

  &.orange {
    background: $primary-light;
    color: $primary;
  }
  &.green {
    background: $success-light;
    color: $success;
  }
  &.blue {
    background: $info-light;
    color: $info;
  }
  &.red {
    background: $danger-light;
    color: $danger;
  }
  &.yellow {
    background: $warning-light;
    color: $warning;
  }
}

/* 空状态占位 */
.empty-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80rpx 0;
  color: $text-secondary;
  font-size: $font-base;

  .empty-icon {
    font-size: 80rpx;
    margin-bottom: 20rpx;
  }
}

/* 底部安全区预留 */
.safe-bottom {
  padding-bottom: constant(safe-area-inset-bottom);
  padding-bottom: env(safe-area-inset-bottom);
}
</style>
