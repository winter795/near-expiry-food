<template>
  <div class="messages-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="page-title">
        <i class="fas fa-bell"></i>
        消息中心
        <span class="unread-count" v-if="unreadCount > 0">
          <i class="fas fa-circle" style="font-size: 8px;"></i>
          未读 {{ unreadCount }} 条
        </span>
      </div>
    </div>

    <!-- 分类标签 -->
    <div class="category-tabs">
      <span
        v-for="tab in categoryTabs"
        :key="tab.value"
        class="category-tab"
        :class="{ active: activeCategory === tab.value }"
        @click="activeCategory = tab.value"
      >
        <i :class="tab.icon"></i>
        {{ tab.label }}
        <span class="badge" v-if="tabCounts[tab.value] > 0">{{ tabCounts[tab.value] }}</span>
      </span>
    </div>

    <!-- 操作栏 -->
    <div class="action-bar">
      <div></div>
      <div class="action-buttons">
        <button class="btn-text" @click="markAllRead">
          <i class="fas fa-check-double"></i> 全部已读
        </button>
        <button class="btn-text" @click="clearRead">
          <i class="fas fa-trash-alt"></i> 清空
        </button>
      </div>
    </div>

    <!-- 消息列表 -->
    <div class="message-list" v-loading="loading">
      <div
        v-for="msg in messages"
        :key="msg.id"
        class="message-item"
        :class="{ unread: msg.isRead === 'unread' }"
        @click="openMessage(msg)"
      >
        <div class="msg-icon">
          <i :class="getCategoryIcon(msg.category)"></i>
        </div>
        <div class="msg-content">
          <div class="msg-header">
            <span class="msg-title">
              <span class="unread-dot" v-if="msg.isRead === 'unread'"></span>
              {{ msg.title }}
            </span>
            <span class="msg-time">{{ formatTime(msg.createdAt) }}</span>
          </div>
          <div class="msg-desc">{{ msg.content }}</div>
          <div class="msg-meta">
            <span><i class="fas fa-tag"></i> {{ getCategoryText(msg.category) }}</span>
          </div>
        </div>
      </div>

      <div v-if="messages.length === 0 && !loading" class="empty-list">
        <i class="fas fa-inbox"></i>
        <p>暂无消息</p>
      </div>
    </div>

    <!-- 分页 -->
    <div class="pagination" v-if="total > 0">
      <div
        v-for="p in totalPages"
        :key="p"
        class="page-item"
        :class="{ active: page === p }"
        @click="page = p"
      >
        {{ p }}
      </div>
    </div>

    <!-- 消息详情抽屉 -->
    <div class="drawer-overlay" :class="{ show: drawerVisible }" @click.self="closeDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title">{{ currentMessage?.title || '消息详情' }}</span>
          <span class="close-btn" @click="closeDrawer">&times;</span>
        </div>
        <div class="drawer-body">
          <div class="detail-section">
            <div class="detail-label"><i class="far fa-clock"></i> 发送时间</div>
            <div class="detail-text">{{ formatDateTime(currentMessage?.createdAt) }}</div>
          </div>
          <div class="detail-section">
            <div class="detail-label"><i class="fas fa-tags"></i> 消息类型</div>
            <div class="detail-text">{{ getCategoryText(currentMessage?.category) }}</div>
          </div>
          <div class="detail-section">
            <div class="detail-label"><i class="far fa-file-alt"></i> 详细内容</div>
            <div class="detail-text">{{ currentMessage?.content }}</div>
          </div>
          <button class="btn-full" @click="markAsRead" v-if="currentMessage?.isRead === 'unread'">
            <i class="fas fa-check"></i> 标记为已读
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const messages = ref([])
const unreadCount = ref(0)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const activeCategory = ref('all')
const drawerVisible = ref(false)
const currentMessage = ref(null)

const tabCounts = reactive({
  all: 0,
  announcement: 0
})

const categoryTabs = [
  { label: '全部消息', value: 'all', icon: 'far fa-envelope' },
  { label: '系统公告', value: 'announcement', icon: 'fas fa-bullhorn' }
]

const categoryMap = {
  all: '',
  announcement: 'announcement'
}

const totalPages = computed(() => {
  return Math.ceil(total.value / pageSize.value)
})

const loadMessages = async () => {
  loading.value = true
  try {
    const res = await request.get('/messages', {
      params: {
        page: page.value,
        pageSize: pageSize.value,
        category: categoryMap[activeCategory.value]
      }
    })
    messages.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    console.error('加载消息失败', e)
  } finally {
    loading.value = false
  }
}

const loadUnreadCount = async () => {
  try {
    const res = await request.get('/messages/unread-count-by-category')
    unreadCount.value = res.data?.total || 0
  } catch (e) {
    // ignore
  }
}

const loadCategoryCounts = async () => {
  try {
    const res = await request.get('/messages/unread-count-by-category')
    tabCounts.announcement = res.data?.announcement || 0
    tabCounts.all = res.data?.total || 0
    unreadCount.value = tabCounts.all
  } catch (e) {
    // ignore
  }
}

const openMessage = async (msg) => {
  currentMessage.value = msg
  drawerVisible.value = true

  if (msg.isRead === 'unread') {
    await markAsRead()
  }
}

const closeDrawer = () => {
  drawerVisible.value = false
}

const markAsRead = async () => {
  if (!currentMessage.value || currentMessage.value.isRead === 'read') return
  try {
    await request.put(`/messages/${currentMessage.value.id}/read`)
    currentMessage.value.isRead = 'read'
    unreadCount.value = Math.max(0, unreadCount.value - 1)
    // Update local list
    const msg = messages.value.find(m => m.id === currentMessage.value.id)
    if (msg) msg.isRead = 'read'
  } catch (e) {
    console.error('标记已读失败', e)
  }
}

const markAllRead = async () => {
  try {
    await request.put('/messages/read-all')
    ElMessage.success('已全部标为已读')
    unreadCount.value = 0
    messages.value.forEach(m => m.isRead = 'read')
    Object.keys(tabCounts).forEach(k => tabCounts[k] = 0)
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const clearRead = async () => {
  try {
    await request.delete('/messages/read')
    ElMessage.success('已清空已读消息')
    loadMessages()
    loadUnreadCount()
    loadCategoryCounts()
  } catch (e) {
    ElMessage.error('清空失败')
  }
}

const getCategoryIcon = (category) => {
  const icons = {
    announcement: 'fas fa-bullhorn'
  }
  return icons[category] || 'fas fa-bell'
}

const getCategoryText = (category) => {
  const texts = {
    announcement: '系统公告'
  }
  return texts[category] || category
}

const formatTime = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  const oneMinute = 60 * 1000
  const oneHour = 60 * 60 * 1000
  const oneDay = 24 * 60 * 60 * 1000

  if (diff < oneMinute) return '刚刚'
  if (diff < oneHour) return Math.floor(diff / oneMinute) + '分钟前'
  if (diff < oneDay && date.getDate() === now.getDate()) return Math.floor(diff / oneHour) + '小时前'
  if (diff < 2 * oneDay) return '昨天'
  if (diff < 7 * oneDay) return Math.floor(diff / oneDay) + '天前'
  return `${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')}`
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
}

watch([activeCategory, page], () => {
  loadMessages()
})

onMounted(() => {
  loadMessages()
  loadUnreadCount()
  loadCategoryCounts()
})
</script>

<style scoped>
.messages-page {
  padding: 24px;
  height: calc(100vh - 120px);
  overflow: hidden;
}

.page-header {
  margin-bottom: 28px;
}

.page-title {
  font-size: 2rem;
  font-weight: 650;
  color: #1C4023;
  letter-spacing: -0.5px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title i {
  color: #4F7A4C;
}

.unread-count {
  font-size: 0.9rem;
  font-weight: 400;
  margin-left: 16px;
  background: #e6dcc8;
  padding: 4px 16px;
  border-radius: 30px;
  color: #5a4a30;
}

/* 分类标签 */
.category-tabs {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
  background: rgba(255, 255, 245, 0.5);
  backdrop-filter: blur(8px);
  padding: 6px 12px;
  border-radius: 48px;
  border: 1px solid #cdddc0;
  width: fit-content;
  flex-wrap: nowrap;
  overflow-x: auto;
}

.category-tab {
  padding: 10px 20px;
  border-radius: 40px;
  font-weight: 550;
  color: #2C5438;
  cursor: pointer;
  transition: 0.2s;
  border: 1px solid transparent;
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
  flex-shrink: 0;
}

.category-tab:hover {
  background: rgba(235, 220, 180, 0.5);
}

.category-tab.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
  box-shadow: 0 4px 10px rgba(170, 130, 70, 0.15);
}

.category-tab .badge {
  background: rgba(255, 255, 240, 0.7);
  padding: 2px 10px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 600;
  white-space: nowrap;
}

/* 操作栏 */
.action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.action-buttons {
  display: flex;
  gap: 12px;
}

.btn-text {
  background: none;
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 8px 20px;
  color: #3D6239;
  cursor: pointer;
  font-weight: 500;
  backdrop-filter: blur(4px);
  transition: 0.2s;
  font-family: inherit;
}

.btn-text:hover {
  background: #e0d4bc;
}

/* 消息列表 */
.message-list {
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(8px);
  border-radius: 28px;
  padding: 8px;
  border: 1px solid rgba(170, 190, 140, 0.25);
  height: calc(100vh - 340px);
  overflow-y: auto;
}

.message-item {
  display: flex;
  align-items: flex-start;
  gap: 18px;
  padding: 20px 18px;
  border-bottom: 1px solid #d4e0c4;
  cursor: pointer;
  transition: background 0.2s;
  border-radius: 18px;
}

.message-item:last-child {
  border-bottom: none;
}

.message-item.unread {
  background: rgba(235, 225, 200, 0.3);
  border-left: 4px solid #D9B382;
}

.message-item:hover {
  background: rgba(255, 255, 250, 0.5);
}

.msg-icon {
  width: 48px;
  height: 48px;
  background: rgba(210, 200, 170, 0.4);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.4rem;
  color: #5F8B4C;
  flex-shrink: 0;
}

.msg-content {
  flex: 1;
}

.msg-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.msg-title {
  font-weight: 650;
  color: #1F4025;
  display: flex;
  align-items: center;
  gap: 10px;
  white-space: nowrap;
}

.unread-dot {
  width: 8px;
  height: 8px;
  background: #D97A3E;
  border-radius: 50%;
  flex-shrink: 0;
}

.msg-time {
  font-size: 0.8rem;
  color: #6F8E6A;
  white-space: nowrap;
}

.msg-desc {
  color: #2E4A2E;
  margin-bottom: 8px;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg-meta {
  display: flex;
  gap: 16px;
  font-size: 0.8rem;
  color: #6F8E6A;
  white-space: nowrap;
}

.empty-list {
  text-align: center;
  padding: 60px 20px;
  color: #7F9A70;
}

.empty-list i {
  font-size: 4rem;
  margin-bottom: 16px;
  opacity: 0.5;
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
}

.page-item {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 20px;
  background: rgba(255, 255, 240, 0.6);
  border: 1px solid #b7c6a4;
  cursor: pointer;
  color: #2F5835;
  transition: all 0.2s;
}

.page-item:hover {
  background: rgba(235, 220, 180, 0.5);
}

.page-item.active {
  background: #D9B382;
  border-color: #b3894b;
}

/* 抽屉 */
.drawer-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(3px);
  z-index: 100;
  display: none;
  align-items: center;
  justify-content: flex-end;
  transition: display 0.3s;
}

.drawer-overlay.show {
  display: flex;
}

.drawer {
  width: 480px;
  max-width: 90%;
  height: 100vh;
  background: rgba(255, 255, 250, 0.95);
  backdrop-filter: blur(20px);
  box-shadow: -10px 0 30px rgba(30, 50, 10, 0.1);
  border-left: 1px solid #d4dec4;
  padding: 28px 24px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.drawer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.drawer-title {
  font-size: 1.5rem;
  font-weight: 650;
  color: #1B4721;
}

.close-btn {
  font-size: 1.8rem;
  cursor: pointer;
  color: #5F7E55;
  transition: opacity 0.2s;
}

.close-btn:hover {
  opacity: 0.7;
}

.drawer-body {
  flex: 1;
}

.detail-section {
  background: rgba(255, 255, 250, 0.5);
  border-radius: 24px;
  padding: 18px;
  margin-bottom: 20px;
  border: 1px solid #d4e0c4;
}

.detail-label {
  color: #476A47;
  font-weight: 500;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-text {
  color: #1D3822;
  line-height: 1.6;
}

.btn-full {
  background: #5F8B4C;
  border: none;
  padding: 16px;
  border-radius: 48px;
  font-weight: 600;
  color: white;
  cursor: pointer;
  width: 100%;
  border: 1px solid #a2bf91;
  font-family: inherit;
  font-size: 1rem;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: all 0.2s;
}

.btn-full:hover {
  background: #4a7a3c;
}
</style>
