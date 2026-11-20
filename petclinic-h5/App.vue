<script setup>
import { onLaunch, onShow, onHide } from '@dcloudio/uni-app'
import { useUserStore } from './store/user'

onLaunch(() => {
  console.log('[App] 小萌兽宠物医院 H5 启动')
  const userStore = useUserStore()
  // 检查本地登录态
  const token = uni.getStorageSync('petclinic_token')
  if (token) {
    userStore.checkLogin()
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
  background-color: $bg-page;
  color: $text-main;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Helvetica Neue', STHeiti, 'Microsoft YaHei', Arial, sans-serif;
  font-size: $font-base;
  line-height: 1.5;
  -webkit-font-smoothing: antialiased;
  min-height: 100vh;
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
  border: 2rpx solid rgba(255, 154, 60, 0.4);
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
