<template>
  <view class="message-page safe-bottom">
    <!-- 顶部操作条 -->
    <view class="top-action-bar">
      <view class="unread-hint">
        <text class="count" v-if="unreadCount > 0">{{ unreadCount }} 条未读通知</text>
        <text class="count all-read" v-else>暂无未读消息</text>
      </view>
      <text class="mark-read-btn" @tap="handleMarkAllRead">全部标为已读</text>
    </view>

    <!-- 分类 Tabs (疫苗提醒/预约通知/系统消息) -->
    <view class="category-tabs">
      <view
        v-for="tab in tabs"
        :key="tab.key"
        class="tab-item"
        :class="{ active: currentTab === tab.key }"
        @tap="currentTab = tab.key"
      >
        <text class="tab-label">{{ tab.name }}</text>
      </view>
    </view>

    <!-- 消息通知列表 -->
    <view class="msg-list-wrap">
      <view v-if="filteredMessages.length === 0" class="empty-placeholder">
        <text class="empty-icon">📫</text>
        <text>该分类下暂无通知消息</text>
      </view>

      <view v-else class="msg-list">
        <view
          v-for="msg in filteredMessages"
          :key="msg.id"
          class="card msg-card"
          :class="{ unread: !msg.isRead }"
          @tap="handleMessageClick(msg)"
        >
          <view class="msg-header">
            <view class="msg-type-badge" :class="msg.type">
              <text class="badge-icon">{{ getTypeIcon(msg.type) }}</text>
              <text class="badge-text">{{ getTypeText(msg.type) }}</text>
            </view>
            <text class="msg-time">{{ msg.createTime }}</text>
          </view>

          <view class="msg-title-row">
            <view v-if="!msg.isRead" class="unread-dot"></view>
            <text class="msg-title">{{ msg.title }}</text>
          </view>

          <text class="msg-content">{{ msg.content }}</text>

          <view class="msg-footer" v-if="msg.linkUrl">
            <text class="link-text">点击查看详情 ›</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onPullDownRefresh } from '@dcloudio/uni-app'
import * as notificationApi from '../../api/notification'

const currentTab = ref('all')

const tabs = [
  { key: 'all', name: '全部' },
  { key: 'vaccine', name: '疫苗提醒' },
  { key: 'appointment', name: '预约通知' },
  { key: 'queue', name: '叫号动态' },
  { key: 'system', name: '系统公告' }
]

const messages = ref([
  {
    id: 1,
    type: 'vaccine',
    title: '爱宠疫苗即将到期提醒',
    content: '您的爱宠【奥利奥】的「猫三联核心疫苗 (第二针强化)」将于 7 天后到期 (2026-11-23)，请合理安排预约接种时间。',
    createTime: '今天 09:30',
    isRead: false,
    linkUrl: '/pages/vaccine/list'
  },
  {
    id: 2,
    type: 'appointment',
    title: '门诊预约挂号成功通知',
    content: '您已成功预约【李主任】2026-11-18 09:30~10:00 的门诊号源。请在预约时段前 30 分钟内到达诊所前台扫码签到。',
    createTime: '昨天 15:40',
    isRead: false,
    linkUrl: '/pages/appointment/detail?id=1001'
  },
  {
    id: 3,
    type: 'queue',
    title: '诊室呼叫过号提醒',
    content: '【系统提示】就诊号 A003 呼叫2次未到，已为您顺延2位等候。如需重新排队请联系前台护士站。',
    createTime: '前天 11:20',
    isRead: true,
    linkUrl: '/pages/queue/progress'
  },
  {
    id: 4,
    type: 'system',
    title: '小萌兽门诊秋冬季驱虫特惠公告',
    content: '即日起至本月底，全院进口内外同驱滴剂享 85 折优惠，完成疫苗体检即赠爱宠定制健康档案袋。',
    createTime: '2026-11-12',
    isRead: true,
    linkUrl: ''
  }
])

const unreadCount = computed(() => messages.value.filter(m => !m.isRead).length)

const filteredMessages = computed(() => {
  if (currentTab.value === 'all') return messages.value
  return messages.value.filter(m => m.type === currentTab.value)
})

onMounted(async () => {
  await loadMessages()
})

onPullDownRefresh(async () => {
  await loadMessages()
  uni.stopPullDownRefresh()
})

async function loadMessages() {
  try {
    const res = await notificationApi.getNotifications()
    if (res && res.records && res.records.length > 0) {
      messages.value = res.records
    }
  } catch (e) {
    // ignore
  }
}

function getTypeIcon(type) {
  switch (type) {
    case 'vaccine': return '💉'
    case 'appointment': return '📅'
    case 'queue': return '📢'
    case 'system': return '📢'
    default: return '💬'
  }
}

function getTypeText(type) {
  switch (type) {
    case 'vaccine': return '疫苗到期'
    case 'appointment': return '挂号通知'
    case 'queue': return '叫号动态'
    case 'system': return '系统通知'
    default: return '消息'
  }
}

function handleMessageClick(msg) {
  msg.isRead = true
  if (msg.linkUrl) {
    uni.navigateTo({ url: msg.linkUrl })
  }
}

function handleMarkAllRead() {
  messages.value.forEach(m => m.isRead = true)
  uni.showToast({ title: '已全部标为已读', icon: 'success' })
}
</script>

<style lang="scss" scoped>
.message-page {
  min-height: 100vh;
  background-color: $bg-page;
  padding: 24rpx;
}

.top-action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
  padding: 0 4rpx;

  .unread-hint {
    .count {
      font-size: 26rpx;
      font-weight: bold;
      color: $primary-dark;

      &.all-read {
        color: $text-placeholder;
        font-weight: normal;
      }
    }
  }

  .mark-read-btn {
    font-size: 24rpx;
    color: $text-secondary;
  }
}

.category-tabs {
  display: flex;
  background: #ffffff;
  border-radius: $radius-round;
  padding: 6rpx;
  margin-bottom: 24rpx;
  box-shadow: $shadow-sm;

  .tab-item {
    flex: 1;
    text-align: center;
    height: 60rpx;
    line-height: 60rpx;
    font-size: 24rpx;
    color: $text-secondary;
    border-radius: $radius-round;
    transition: all 0.2s;

    &.active {
      background: $primary;
      color: #ffffff;
      font-weight: bold;
    }
  }
}

.msg-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;

  .msg-card {
    background: #ffffff;
    border-radius: $radius-lg;
    padding: 24rpx;
    box-shadow: $shadow-base;
    border: 2rpx solid transparent;

    &.unread {
      border-color: #FFE0C2;
    }

    .msg-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12rpx;

      .msg-type-badge {
        display: flex;
        align-items: center;
        padding: 4rpx 14rpx;
        border-radius: $radius-round;
        font-size: 20rpx;

        &.vaccine { background: #F6FFED; color: #52C41A; }
        &.appointment { background: $primary-light; color: $primary; }
        &.queue { background: #E6F7FF; color: #1890FF; }
        &.system { background: #FFFBE6; color: #FAAD14; }

        .badge-icon { margin-right: 6rpx; font-size: 22rpx; }
        .badge-text { font-weight: 500; }
      }

      .msg-time {
        font-size: 22rpx;
        color: $text-placeholder;
      }
    }

    .msg-title-row {
      display: flex;
      align-items: center;
      margin-bottom: 8rpx;

      .unread-dot {
        width: 14rpx;
        height: 14rpx;
        border-radius: 50%;
        background: $danger;
        margin-right: 12rpx;
        flex-shrink: 0;
      }

      .msg-title {
        font-size: 28rpx;
        font-weight: bold;
        color: $text-main;
      }
    }

    .msg-content {
      font-size: 24rpx;
      color: $text-regular;
      line-height: 1.5;
      display: block;
      margin-bottom: 12rpx;
    }

    .msg-footer {
      border-top: 1rpx solid #F5F5F5;
      padding-top: 12rpx;
      text-align: right;

      .link-text {
        font-size: 22rpx;
        color: $primary;
        font-weight: 500;
      }
    }
  }
}
</style>
