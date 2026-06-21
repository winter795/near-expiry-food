<template>
  <div class="messages-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
      <div class="vintage-line"></div>
      <div class="dot-group">
        <div class="dot"></div>
        <div class="dot"></div>
        <div class="dot"></div>
      </div>
    </div>

    <div class="page-content">
      <!-- 页面标题 -->
      <div class="page-header">
        <div class="page-title">
          <i class="fas fa-bell"></i>
          消息中心
          <span v-if="unreadCount > 0" class="title-badge">未读 {{ unreadCount }} 条</span>
        </div>
      </div>

      <!-- 分类标签 -->
      <div class="category-tabs">
        <span
          v-for="tab in categoryTabs"
          :key="tab.value"
          class="category-tab"
          :class="{ active: activeCategory === tab.value }"
          @click="handleCategoryChange(tab.value)"
        >
          <i :class="tab.icon"></i>
          {{ tab.label }}
          <span v-if="tab.count > 0" class="badge">{{ tab.count }}</span>
        </span>
      </div>

      <!-- 操作栏 -->
      <div class="action-bar">
        <div></div>
        <div class="action-buttons">
          <button class="btn-text" @click="handleMarkAllRead">
            <i class="fas fa-check-double"></i> 全部已读
          </button>
        </div>
      </div>

      <!-- 消息列表 -->
      <div class="message-list">
        <div
          v-for="msg in messages"
          :key="msg.id"
          class="message-item"
          :class="{ unread: msg.isRead === 'unread' }"
          @click="openMessageDetail(msg)"
        >
          <div class="msg-icon">
            <i :class="getCategoryIcon(msg.category)"></i>
          </div>
          <div class="msg-content">
            <div class="msg-header">
              <div class="msg-title">
                <span v-if="msg.isRead === 'unread'" class="unread-dot"></span>
                {{ msg.title }}
              </div>
              <span class="msg-time">{{ formatTime(msg.createdAt) }}</span>
            </div>
            <div class="msg-desc">{{ msg.content }}</div>
            <div class="msg-meta">
              <span>
                <i :class="getCategoryIcon(msg.category)"></i>
                {{ getCategoryText(msg.category) }}
              </span>
              <span v-if="msg.relatedId">
                <i class="fas fa-link"></i>
                关联ID: {{ msg.relatedId }}
              </span>
            </div>
          </div>
        </div>

        <!-- 空状态 -->
        <div v-if="!loading && messages.length === 0" class="empty-tip">
          <i class="fas fa-inbox" style="font-size: 3rem; opacity: 0.3;"></i>
          <p>暂无消息</p>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <!-- 消息详情抽屉 -->
    <el-drawer
      v-model="detailDrawerVisible"
      title="消息详情"
      size="480px"
    >
      <div v-if="currentMessage" class="drawer-content">
        <div class="detail-section">
          <div class="detail-label">
            <i class="fas fa-heading"></i> 标题
          </div>
          <div class="detail-text">{{ currentMessage.title }}</div>
        </div>

        <div class="detail-section">
          <div class="detail-label">
            <i class="far fa-clock"></i> 发送时间
          </div>
          <div class="detail-text">{{ currentMessage.createdAt }}</div>
        </div>

        <div class="detail-section">
          <div class="detail-label">
            <i class="fas fa-tags"></i> 消息类型
          </div>
          <div class="detail-text">
            <span class="category-tag" :class="'category-' + currentMessage.category">
              <i :class="getCategoryIcon(currentMessage.category)"></i>
              {{ getCategoryText(currentMessage.category) }}
            </span>
          </div>
        </div>

        <div class="detail-section">
          <div class="detail-label">
            <i class="far fa-file-alt"></i> 详细内容
          </div>
          <div class="detail-text content-block">{{ currentMessage.content }}</div>
        </div>

        <div v-if="currentMessage.relatedId" class="detail-section">
          <div class="detail-label">
            <i class="fas fa-link"></i> 关联信息
          </div>
          <div class="detail-text">关联ID: {{ currentMessage.relatedId }}</div>
        </div>

        <div class="drawer-footer">
          <el-button
            v-if="currentMessage.isRead === 'unread'"
            type="primary"
            @click="handleMarkAsRead(currentMessage)"
          >
            <i class="fas fa-check"></i> 标记为已读
          </el-button>
          <el-button v-else type="info" disabled>
            <i class="fas fa-check-double"></i> 已读
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const emit = defineEmits(['badge-cleared'])

const loading = ref(false)
const messages = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const activeCategory = ref('all')
const detailDrawerVisible = ref(false)
const currentMessage = ref(null)

const unreadCount = ref(0)

const categoryTabs = ref([
  { label: '全部消息', value: 'all', icon: 'far fa-envelope', count: 0 },
  { label: '订单消息', value: 'order', icon: 'fas fa-shopping-cart', count: 0 },
  { label: '退款通知', value: 'refund', icon: 'fas fa-rotate-left', count: 0 },
  { label: '客服消息', value: 'cs', icon: 'fas fa-headset', count: 0 },
  { label: '系统公告', value: 'announcement', icon: 'fas fa-bullhorn', count: 0 }
])

const categoryMap = {
  all: null,
  order: 'order',
  refund: 'refund',
  cs: 'cs',
  announcement: 'announcement'
}

const loadMessages = async () => {
  loading.value = true
  try {
    const params = {
      page: page.value,
      pageSize: pageSize.value
    }
    // 只有非 all 分类才传递 category 参数
    const cat = categoryMap[activeCategory.value]
    if (cat) {
      params.category = cat
    }

    const res = await request.get('/messages', { params })
    messages.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    console.error('Failed to load messages:', e)
    ElMessage.error('加载消息失败')
  } finally {
    loading.value = false
  }
}

const loadUnreadCounts = async () => {
  try {
    const res = await request.get('/messages/unread-count-by-category')
    const data = res.data || {}

    unreadCount.value = data.total || 0

    // 更新各类别未读数
    categoryTabs.value.forEach(tab => {
      if (tab.value === 'all') {
        tab.count = data.total || 0
      } else if (tab.value === 'order') {
        tab.count = data.order || 0
      } else if (tab.value === 'announcement') {
        tab.count = data.announcement || 0
      } else if (tab.value === 'refund') {
        // 退款通知使用 order 类型的未读数
        tab.count = data.order || 0
      } else if (tab.value === 'cs') {
        tab.count = data.cs || 0
      }
    })
  } catch (e) {
    console.error('Failed to load unread counts:', e)
  }
}

const handleCategoryChange = (category) => {
  activeCategory.value = category
  page.value = 1
  loadMessages()
}

const handleSizeChange = () => {
  page.value = 1
  loadMessages()
}

const handlePageChange = () => {
  loadMessages()
}

const openMessageDetail = async (msg) => {
  currentMessage.value = msg
  detailDrawerVisible.value = true

  // 如果是未读，自动标记为已读
  if (msg.isRead === 'unread') {
    await handleMarkAsRead(msg)
  }
}

const handleMarkAsRead = async (msg) => {
  try {
    await request.put(`/messages/${msg.id}/read`)
    msg.isRead = 'read'
    unreadCount.value = Math.max(0, unreadCount.value - 1)

    // 更新分类计数
    const categoryTab = categoryTabs.value.find(t => t.value === activeCategory.value)
    if (categoryTab && categoryTab.count > 0) {
      categoryTab.count--
    }
  } catch (e) {
    console.error('Failed to mark as read:', e)
  }
}

const handleMarkAllRead = async () => {
  try {
    await request.put('/messages/read-all')
    ElMessage.success('已全部标记为已读')
    emit('badge-cleared', 'messages')
    loadMessages()
    loadUnreadCounts()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const getCategoryIcon = (category) => {
  const iconMap = {
    order: 'fas fa-shopping-cart',
    refund: 'fas fa-rotate-left',
    announcement: 'fas fa-bullhorn',
    cs: 'fas fa-headset',
    return_reply: 'fas fa-rotate-left',
    system: 'fas fa-cog'
  }
  return iconMap[category] || 'far fa-envelope'
}

const getCategoryText = (category) => {
  const textMap = {
    order: '订单消息',
    refund: '退款通知',
    announcement: '系统公告',
    cs: '客服消息',
    return_reply: '退款通知',
    system: '系统消息'
  }
  return textMap[category] || '消息'
}

const formatTime = (time) => {
  if (!time) return '-'
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  const minutes = Math.floor(diff / (1000 * 60))
  const hours = Math.floor(diff / (1000 * 60 * 60))
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))

  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours2 = String(date.getHours()).padStart(2, '0')
  const minutes2 = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours2}:${minutes2}`
}

onMounted(() => {
  loadMessages()
  loadUnreadCounts()
})
</script>

<style scoped>
.messages-page {
  padding: 0;
  position: relative;
}

/* 背景装饰 */
.bg-deco {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 0;
}

.leaf-big {
  position: absolute;
  top: -5%;
  right: -2%;
  width: 350px;
  height: 350px;
  background: radial-gradient(circle at 30% 30%, #bdd6af, #7ba07e);
  border-radius: 70% 30% 60% 40% / 40% 60% 30% 70%;
  opacity: 0.15;
  filter: blur(8px);
}

.leaf-small {
  position: absolute;
  bottom: 3%;
  left: 2%;
  width: 220px;
  height: 220px;
  background: #e6cfb3;
  border-radius: 40% 60% 30% 70% / 50% 40% 60% 50%;
  opacity: 0.2;
  filter: blur(6px);
  transform: rotate(25deg);
}

.vintage-line {
  position: absolute;
  top: 20%;
  left: 5%;
  width: 180px;
  height: 2px;
  background: #cfb595;
  opacity: 0.2;
  transform: rotate(-8deg);
}

.dot-group {
  position: absolute;
  bottom: 15%;
  right: 8%;
  display: flex;
  gap: 14px;
  opacity: 0.3;
}

.dot {
  width: 10px;
  height: 10px;
  background: #b38b5e;
  border-radius: 50%;
}

.dot:nth-child(2) {
  width: 18px;
  height: 18px;
  background: #95ab88;
}

/* 页面内容 */
.page-content {
  position: relative;
  z-index: 5;
  max-width: 1100px;
  margin: 0 auto;
  padding: 0 4px;
  max-height: calc(100vh - 32px);
  overflow-y: auto;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.page-title {
  font-size: 1.8rem;
  font-weight: 650;
  color: #1C4023;
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title i {
  color: #4F7A4C;
}

.title-badge {
  font-size: 0.9rem;
  font-weight: 400;
  margin-left: 12px;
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
}

.category-tab {
  padding: 10px 24px;
  border-radius: 40px;
  font-weight: 550;
  color: #2C5438;
  cursor: pointer;
  transition: 0.2s;
  border: 1px solid transparent;
  display: flex;
  align-items: center;
  gap: 8px;
}

.category-tab:hover {
  background: rgba(220, 200, 170, 0.3);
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
  background: rgba(255, 255, 245, 0.6);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 8px 20px;
  color: #3D6239;
  cursor: pointer;
  font-weight: 500;
  font-size: 0.9rem;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: 0.2s;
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
  margin-bottom: 24px;
}

.message-item {
  display: flex;
  align-items: flex-start;
  gap: 18px;
  padding: 20px 18px;
  border-bottom: 1px solid #d4e0c4;
  cursor: pointer;
  transition: all 0.2s;
  border-radius: 18px;
  margin: 0 4px;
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

.message-item.unread:hover {
  background: rgba(240, 230, 210, 0.4);
}

.msg-icon {
  width: 48px;
  height: 48px;
  min-width: 48px;
  background: rgba(210, 200, 170, 0.4);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.4rem;
  color: #5F8B4C;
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
}

.msg-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.empty-tip {
  text-align: center;
  padding: 60px 20px;
  color: #6F8F6A;
}

.empty-tip p {
  margin-top: 12px;
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0;
}

/* 抽屉内容 */
.drawer-content {
  padding: 0 4px;
}

.detail-section {
  background: rgba(255, 255, 250, 0.5);
  border-radius: 24px;
  padding: 18px;
  margin-bottom: 16px;
  border: 1px solid #d4e0c4;
}

.detail-label {
  color: #476A47;
  font-weight: 500;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 0.9rem;
}

.detail-text {
  color: #1D3822;
  line-height: 1.6;
  font-size: 0.95rem;
}

.content-block {
  background: rgba(255, 255, 250, 0.5);
  padding: 12px;
  border-radius: 12px;
  white-space: pre-wrap;
}

.category-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 0.85rem;
}

.category-order,
.category-refund {
  background: #f3e1c2;
  color: #8a5e2e;
}

.category-announcement {
  background: #d9e3cf;
  color: #3A6B3A;
}

.category-cs {
  background: #cbdcc0;
  color: #2B5E2B;
}

.drawer-footer {
  display: flex;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid #e8e4d8;
}

/* Element Plus 覆盖 */
:deep(.el-pagination) {
  justify-content: flex-end;
}

:deep(.el-pagination button),
:deep(.el-pager li) {
  background: rgba(255, 255, 240, 0.6);
  border: 1px solid #b7c6a4;
  border-radius: 20px;
}

:deep(.el-pager li.is-active) {
  background: #D9B382 !important;
  border-color: #b3894b !important;
}

:deep(.el-drawer__header) {
  border-bottom: 1px solid #d4e0c4;
  margin-bottom: 20px;
  padding: 20px 24px;
}

:deep(.el-drawer__title) {
  color: #1B4721;
  font-size: 1.3rem;
  font-weight: 650;
}

:deep(.el-drawer__body) {
  padding: 0 24px 24px;
}

@media (max-width: 768px) {
  .category-tabs {
    flex-wrap: wrap;
    border-radius: 20px;
  }

  .category-tab {
    padding: 8px 16px;
    font-size: 0.85rem;
  }
}
</style>
