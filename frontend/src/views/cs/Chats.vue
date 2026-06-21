<template>
  <div class="chats-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="page-title">
        <i class="fas fa-comments"></i>
        会话管理
        <span class="status-badge">
          <i class="fas fa-circle" style="font-size: 8px; color: #67c23a;"></i>
          在线 · 服务中
        </span>
      </div>
    </div>

    <!-- 左右布局 -->
    <div class="chat-layout">
      <!-- 左侧会话列表 -->
      <div class="session-panel">
        <div class="session-header">
          <div class="filter-tabs">
            <span
              v-for="tab in filterTabs"
              :key="tab.value"
              class="filter-tab"
              :class="{ active: activeFilter === tab.value }"
              @click="activeFilter = tab.value"
            >
              {{ tab.label }}
            </span>
          </div>
          <div class="search-box">
            <i class="fas fa-search" style="color: #7A9A70;"></i>
            <input
              v-model="searchKeyword"
              type="text"
              placeholder="搜索用户或订单号"
              @keyup.enter="handleSearch"
            />
            <button @click="handleSearch">搜索</button>
          </div>
        </div>

        <div class="session-list" v-loading="loading">
          <div
            v-for="session in sessions"
            :key="session.id"
            class="session-item"
            :class="{ active: currentSession?.id === session.id }"
            @click="selectSession(session)"
          >
            <div class="session-avatar">
              <img v-if="session.customerAvatar" :src="getFullImageUrl(session.customerAvatar)" class="avatar-img" />
              <i v-else class="fas fa-user"></i>
            </div>
            <div class="session-info">
              <div class="session-top">
                <span class="session-name">{{ session.customerName || '用户' + session.userId }}</span>
                <span class="session-time">{{ formatTime(session.updatedAt) }}</span>
              </div>
              <div class="session-preview">{{ session.lastMessage || '暂无消息' }}</div>
              <div class="session-meta">
                <span v-if="session.csUnreadCount > 0" class="unread-badge">{{ session.csUnreadCount }}</span>
                <span class="status-tag" :class="getStatusClass(session)">
                  {{ getStatusText(session) }}
                </span>
              </div>
            </div>
          </div>

          <div v-if="sessions.length === 0 && !loading" class="empty-list">
            <i class="fas fa-inbox"></i>
            <p>暂无会话记录</p>
          </div>
        </div>
      </div>

      <!-- 右侧聊天区域 -->
      <div class="chat-panel" v-if="currentSession">
        <!-- 聊天头部 -->
        <div class="chat-header">
          <div class="chat-user-info">
            <div class="chat-avatar">
              <img v-if="currentSession.customerAvatar" :src="getFullImageUrl(currentSession.customerAvatar)" class="avatar-img" />
              <i v-else class="fas fa-user"></i>
            </div>
            <div>
              <div class="chat-user-name">{{ currentSession.customerName || '用户' + currentSession.userId }}</div>
              <div class="chat-user-desc">
                {{ currentSession.orderNo ? '订单 ' + currentSession.orderNo : '会话咨询' }}
              </div>
            </div>
          </div>
          <div class="chat-actions">
            <button class="chat-action-btn" @click="showOrderHistory">
              <i class="fas fa-shopping-bag"></i> 订单记录
            </button>
            <button class="chat-action-btn" @click="markAsRead">
              <i class="fas fa-check"></i> 标为已读
            </button>
            <button class="chat-action-btn" @click="endCurrentSession" v-if="currentSession.status === 'active'">
              <i class="fas fa-phone-slash"></i> 结束
            </button>
          </div>
        </div>

        <!-- 聊天消息区域 -->
        <div class="chat-messages" ref="messagesRef">
          <template v-if="messages.length > 0">
            <div
              v-for="msg in messages"
              :key="msg.id"
              class="message-row"
              :class="msg.senderRole === 'cs' ? 'cs' : 'customer'"
            >
              <!-- 顾客消息：显示顾客头像和昵称 -->
              <div v-if="msg.senderRole !== 'cs'" class="msg-sender-info">
                <img v-if="msg.senderAvatar" :src="getFullImageUrl(msg.senderAvatar)" class="msg-avatar" />
                <i v-else class="fas fa-user msg-avatar-default"></i>
                <span class="msg-sender-name">{{ msg.senderNickname || '顾客' }}</span>
              </div>
              <!-- 食品咨询卡片（独立显示，不包裹在msg-bubble内） -->
                <div v-if="msg.messageType === 'product'" class="product-card-wrapper">
                  <div class="product-card-msg">
                    <img :src="getFullImageUrl(msg.productImage) || '/assets/icons/product.png'" class="product-card-img" @click="viewProduct(msg.productId)" />
                    <div class="product-card-content">
                      <div class="product-card-name">{{ msg.productName || '食品' }}</div>
                      <div class="product-card-price">¥{{ msg.productPrice }}</div>
                    </div>
                    <button class="product-card-btn" @click="viewProduct(msg.productId)">查看</button>
                  </div>
                  <div class="msg-time">{{ formatDateTime(msg.createdAt) }}</div>
                </div>
                <div v-else class="msg-bubble">
                  <img v-if="msg.messageType === 'image' && msg.imageUrl" :src="getFullImageUrl(msg.imageUrl)" class="msg-image" @click="previewImage(msg.imageUrl)" />
                  <div v-else class="msg-text">{{ msg.content }}</div>
                  <div class="msg-time">{{ formatDateTime(msg.createdAt) }}</div>
                </div>
              <!-- 客服消息：显示客服昵称 -->
              <div v-if="msg.senderRole === 'cs'" class="msg-sender-info cs-sender">
                <span class="msg-sender-name">{{ msg.senderNickname || '客服' }}</span>
                <img v-if="msg.senderAvatar" :src="getFullImageUrl(msg.senderAvatar)" class="msg-avatar" />
                <i v-else class="fas fa-headset msg-avatar-default"></i>
              </div>
            </div>
          </template>
          <div v-else class="empty-chat">
            <i class="far fa-comments" style="font-size: 3rem;"></i>
            <p>暂无消息记录</p>
          </div>
        </div>

        <!-- 输入区 -->
        <div class="chat-input-area">
          <input type="file" ref="imageInput" accept="image/*" @change="handleImageSelect" style="display: none;" />
          <button class="image-btn" @click="triggerImageSelect" title="发送图片">
            <i class="fas fa-image"></i>
          </button>
          <textarea
            v-model="sendContent"
            class="chat-input"
            placeholder="输入回复内容..."
            rows="1"
            @keydown.enter.exact.prevent="handleSend"
          ></textarea>
          <button class="send-btn" @click="handleSend" :disabled="!sendContent.trim() && !pendingImage">
            <i class="fas fa-paper-plane"></i>
          </button>
        </div>
        <!-- 待发送图片预览 -->
        <div v-if="pendingImage" class="image-preview">
          <img :src="previewUrl" alt="待发送图片" />
          <button class="remove-btn" @click="removePendingImage">
            <i class="fas fa-times"></i>
          </button>
        </div>
      </div>

      <!-- 空状态：未选中会话 -->
      <div class="chat-panel empty-state" v-else>
        <div class="empty-chat">
          <i class="fas fa-comment-dots" style="font-size: 4rem; opacity: 0.5;"></i>
          <p>请选择左侧会话开始对话</p>
        </div>
      </div>
    </div>
  </div>

  <!-- 订单记录弹窗 -->
  <el-dialog v-model="orderHistoryVisible" title="顾客订单记录" width="800px">
    <div class="order-history-wrapper" v-if="customerOrders.length > 0">
      <table class="order-history-table">
        <thead>
          <tr>
            <th>订单号</th>
            <th>食品信息</th>
            <th>规格</th>
            <th>数量</th>
            <th>单价</th>
            <th>状态</th>
            <th>下单时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-for="orderWrap in customerOrders" :key="orderWrap.order.id">
            <tr v-for="(item, idx) in (orderWrap.items || [])" :key="item.id">
              <td v-if="idx === 0" :rowspan="orderWrap.items?.length || 1" class="order-no-cell">
                <div class="order-no">{{ orderWrap.order.orderNo }}</div>
              </td>
              <td class="product-cell">
                <div class="product-name">{{ item.productName }}</div>
              </td>
              <td class="spec-cell">
                <span v-if="item.spec">{{ item.spec }}</span>
                <span v-else class="text-gray">-</span>
              </td>
              <td class="qty-cell">x{{ item.quantity }}</td>
              <td class="price-cell">¥{{ item.price }}</td>
              <td v-if="idx === 0" :rowspan="orderWrap.items?.length || 1" class="status-cell">
                <span class="status-badge" :class="'status-' + orderWrap.order.status">
                  {{ getOrderStatusText(orderWrap.order.status) }}
                </span>
              </td>
              <td v-if="idx === 0" :rowspan="orderWrap.items?.length || 1" class="time-cell">
                {{ formatDateTime(orderWrap.order.createdAt) }}
              </td>
              <td v-if="idx === 0" :rowspan="orderWrap.items?.length || 1" class="action-cell">
                <el-button size="small" type="primary" link @click="viewOrderDetail(orderWrap.order.id)">查看详情</el-button>
              </td>
            </tr>
          </template>
        </tbody>
      </table>
    </div>
    <div v-else class="empty-orders">
      <i class="fas fa-inbox"></i>
      <p>暂无订单记录</p>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()

const loading = ref(false)
const sessions = ref([])
const currentSession = ref(null)
const messages = ref([])
const sendContent = ref('')
const messagesRef = ref()
const searchKeyword = ref('')
const activeFilter = ref('all')
const imageInput = ref()
const pendingImage = ref(null)
const previewUrl = ref('')
const orderHistoryVisible = ref(false)
const customerOrders = ref([])

// 轮询定时器
let messageTimer = null
let sessionTimer = null

const filterTabs = [
  { label: '全部', value: 'all' },
  { label: '进行中', value: 'active' },
  { label: '待回复', value: 'pending' },
  { label: '已结束', value: 'ended' }
]

const loadSessions = async () => {
  loading.value = true
  try {
    const res = await request.get('/chat/sessions', {
      params: {
        status: activeFilter.value === 'all' ? null : activeFilter.value,
        keyword: searchKeyword.value
      }
    })
    sessions.value = res.data || []
  } catch (e) {
    console.error('加载会话列表失败', e)
  } finally {
    loading.value = false
  }
}

const loadMessages = async (sessionId) => {
  try {
    const res = await request.get(`/chat/messages/${sessionId}`)
    messages.value = res.data || []
    await nextTick()
    scrollToBottom()
  } catch (e) {
    console.error('加载消息失败', e)
  }
}

const selectSession = async (session) => {
  currentSession.value = session

  // 标记已读
  if (session.csUnreadCount > 0) {
    await request.post(`/chat/mark-read/${session.id}`)
    session.csUnreadCount = 0
  }

  await loadMessages(session.id)
}

const handleSearch = () => {
  loadSessions()
}

const handleSend = async () => {
  if ((!sendContent.value.trim() && !pendingImage.value) || !currentSession.value) return

  try {
    let imageUrl = null

    // 如果有待发送的图片，先上传
    if (pendingImage.value) {
      const formData = new FormData()
      formData.append('file', pendingImage.value)
      const uploadRes = await request.post('/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      if (uploadRes.code === 200 || uploadRes.code === 0) {
        imageUrl = uploadRes.data?.url || uploadRes.data
      } else {
        ElMessage.error('图片上传失败')
        return
      }
    }

    await request.post('/chat/send', {
      sessionId: currentSession.value.id,
      content: sendContent.value.trim() || (imageUrl ? '[图片]' : ''),
      messageType: imageUrl ? 'image' : 'text',
      imageUrl: imageUrl
    })

    sendContent.value = ''
    pendingImage.value = null
    previewUrl.value = ''
    await loadMessages(currentSession.value.id)
  } catch (e) {
    ElMessage.error('发送失败')
  }
}

const triggerImageSelect = () => {
  imageInput.value.click()
}

const handleImageSelect = (event) => {
  const file = event.target.files[0]
  if (file) {
    pendingImage.value = file
    previewUrl.value = URL.createObjectURL(file)
  }
  // 清空input，允许重复选择同一文件
  event.target.value = ''
}

const removePendingImage = () => {
  pendingImage.value = null
  previewUrl.value = ''
}

const showOrderHistory = async () => {
  if (!currentSession.value || !currentSession.value.userId) {
    ElMessage.warning('无法获取用户信息')
    return
  }
  orderHistoryVisible.value = true
  try {
    // 获取该顾客在本店铺的订单 - merchant端订单接口
    const res = await request.get('/merchant/orders', {
      params: {
        page: 1,
        pageSize: 50
      }
    })
    // 过滤出该顾客的订单（order.order.userId 是正确的嵌套路径）
    const allOrders = res.data?.records || []
    customerOrders.value = allOrders.filter(orderWrap => orderWrap.order?.userId === currentSession.value.userId)
  } catch (e) {
    console.error('获取订单失败', e)
    ElMessage.error('获取订单失败')
  }
}

const viewOrderDetail = (orderId) => {
  // 跳转到客服订单详情页
  router.push(`/cs/order-detail?orderId=${orderId}`)
}

const viewProduct = (productId) => {
  if (productId) {
    // 跳转到食品查阅页面并打开详情
    router.push(`/cs/products?productId=${productId}`)
  }
}

const getFullImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('http')) return url
  // 补充完整路径
  const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
  return baseUrl + (url.startsWith('/') ? url : '/' + url)
}

const previewImage = (url) => {
  if (url) {
    window.open(getFullImageUrl(url), '_blank')
  }
}

const markAsRead = async () => {
  if (!currentSession.value) return
  try {
    await request.post(`/chat/mark-read/${currentSession.value.id}`)
    currentSession.value.csUnreadCount = 0
    ElMessage.success('已标记为已读')
  } catch (e) {
    console.error('标记已读失败', e)
  }
}

const endCurrentSession = async () => {
  if (!currentSession.value) return
  try {
    await ElMessageBox.confirm('确定结束该会话吗？', '提示', { type: 'warning' })
    await request.post(`/chat/end/${currentSession.value.id}`)
    ElMessage.success('会话已结束')
    currentSession.value.status = 'ended'
    await loadSessions()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('操作失败')
    }
  }
}

const scrollToBottom = () => {
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

const formatTime = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  const oneDay = 24 * 60 * 60 * 1000

  if (diff < oneDay && date.getDate() === now.getDate()) {
    return `${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
  } else if (diff < 2 * oneDay) {
    return '昨天'
  } else {
    return `${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')}`
  }
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return `${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
}

const getStatusClass = (session) => {
  if (session.status === 'ended') return 'status-ended'
  if (session.csUnreadCount > 0) return 'status-pending'
  if (session.urgent) return 'status-urgent'
  return 'status-active'
}

const getStatusText = (session) => {
  if (session.status === 'ended') return '已结束'
  if (session.csUnreadCount > 0) return '待回复'
  if (session.urgent) return '紧急'
  return '进行中'
}

const getOrderStatusText = (status) => {
  const statusMap = {
    'pending_payment': '待付款',
    'pending_shipment': '待发货',
    'paid': '已付款',
    'processing': '处理中',
    'shipped': '已发货',
    'delivered': '已收货',
    'completed': '已完成',
    'cancelled': '已取消',
    'refunding': '退款中',
    'refunded': '已退款',
    'returning': '退货中'
  }
  return statusMap[status] || status
}

watch(activeFilter, () => {
  loadSessions()
})

onMounted(() => {
  loadSessions()
  // 启动轮询：每3秒刷新消息，每5秒刷新会话列表
  messageTimer = setInterval(() => {
    if (currentSession.value) {
      loadMessages(currentSession.value.id)
    }
  }, 3000)
  sessionTimer = setInterval(() => {
    loadSessions()
  }, 5000)
})

onUnmounted(() => {
  if (messageTimer) clearInterval(messageTimer)
  if (sessionTimer) clearInterval(sessionTimer)
})
</script>

<style scoped>
.chats-page {
  padding: 24px;
  height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.page-header {
  margin-bottom: 20px;
}

.page-title {
  font-size: 1.8rem;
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

.status-badge {
  font-size: 0.9rem;
  font-weight: 400;
  margin-left: 16px;
  background: #e6dcc8;
  padding: 4px 16px;
  border-radius: 30px;
  color: #5a4a30;
}

/* 主体布局 */
.chat-layout {
  display: flex;
  gap: 20px;
  flex: 1;
  min-height: 0;
  overflow: visible;
}

/* 左侧会话列表 */
.session-panel {
  width: 380px;
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(8px);
  border-radius: 24px;
  border: 1px solid rgba(170, 190, 140, 0.25);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.session-header {
  padding: 16px 14px 10px;
}

.filter-tabs {
  display: flex;
  gap: 6px;
  margin-bottom: 14px;
  flex-wrap: nowrap;
  overflow-x: auto;
}

.filter-tab {
  padding: 8px 14px;
  border-radius: 30px;
  font-size: 0.85rem;
  font-weight: 550;
  color: #2C5438;
  cursor: pointer;
  border: 1px solid transparent;
  background: rgba(255, 255, 245, 0.5);
  transition: all 0.2s;
  white-space: nowrap;
  flex-shrink: 0;
}

.filter-tab:hover {
  background: rgba(235, 220, 180, 0.5);
}

.filter-tab.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
}

.search-box {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 250, 0.7);
  border-radius: 40px;
  padding: 4px 4px 4px 18px;
  border: 1px solid #cbd6bc;
  flex-wrap: nowrap;
  overflow: hidden;
}

.search-box input {
  border: none;
  background: transparent;
  padding: 10px 8px;
  outline: none;
  width: 100%;
  font-family: inherit;
}

.search-box button {
  background: #D9B382;
  border: none;
  padding: 8px 16px;
  border-radius: 40px;
  color: #1F3A1F;
  cursor: pointer;
  font-weight: 550;
  white-space: nowrap;
  flex-shrink: 0;
}

.session-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 12px 12px;
}

.session-item {
  display: flex;
  gap: 14px;
  padding: 16px 12px;
  border-radius: 24px;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 4px;
  border: 1px solid transparent;
}

.session-item:hover {
  background: rgba(240, 235, 215, 0.5);
}

.session-item.active {
  background: rgba(235, 220, 180, 0.6);
  border-color: #c6af87;
}

.session-avatar {
  width: 48px;
  height: 48px;
  background: #c4d6b8;
  border-radius: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #2B542B;
  flex-shrink: 0;
  overflow: hidden;
}

.session-avatar .avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.session-info {
  flex: 1;
  min-width: 0;
}

.session-top {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}

.session-name {
  font-weight: 650;
  color: #1F4025;
  white-space: nowrap;
}

.session-time {
  font-size: 0.7rem;
  color: #6F8E6A;
  white-space: nowrap;
}

.session-preview {
  color: #3A623D;
  font-size: 0.85rem;
  margin: 4px 0 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.session-meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.unread-badge {
  background: #D97A3E;
  color: white;
  border-radius: 30px;
  padding: 2px 8px;
  font-size: 0.7rem;
}

.status-tag {
  background: #e6dcc8;
  padding: 2px 8px;
  border-radius: 30px;
  font-size: 0.7rem;
  color: #5a4a30;
}

.status-pending {
  background: #f3e1c2;
  color: #8a5e2e;
}

.status-urgent {
  background: #f0d8d4;
  color: #a05040;
}

.status-active {
  background: #e2f0e2;
  color: #4a7a4a;
}

.status-ended {
  background: #e8e8e8;
  color: #888;
}

.empty-list {
  text-align: center;
  padding: 40px 20px;
  color: #7F9A70;
}

.empty-list i {
  font-size: 3rem;
  margin-bottom: 12px;
  opacity: 0.5;
}

/* 头像图片 */
.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
}

/* 订单记录表格样式 */
:deep(.order-history-wrapper) {
  max-height: 500px;
  overflow-y: auto;
}

:deep(.order-history-table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.85rem;
}

:deep(.order-history-table th) {
  background: #f5f5f5;
  padding: 10px 8px;
  text-align: left;
  font-weight: 600;
  color: #666;
  border-bottom: 1px solid #e8e8e8;
  position: sticky;
  top: 0;
}

:deep(.order-history-table td) {
  padding: 10px 8px;
  border-bottom: 1px solid #f0f0f0;
  vertical-align: middle;
}

:deep(.order-history-table tr:hover td) {
  background: #fafafa;
}

:deep(.order-no-cell) {
  font-weight: 500;
  color: #333;
  white-space: nowrap;
}

:deep(.order-no) {
  font-size: 0.8rem;
}

:deep(.product-cell) {
  max-width: 150px;
}

:deep(.product-name) {
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

:deep(.spec-cell) {
  color: #888;
  font-size: 0.8rem;
  white-space: nowrap;
}

:deep(.text-gray) {
  color: #bbb;
}

:deep(.qty-cell) {
  color: #888;
  white-space: nowrap;
}

:deep(.price-cell) {
  color: #e74c3c;
  font-weight: 500;
  white-space: nowrap;
}

:deep(.status-cell) {
  white-space: nowrap;
}

:deep(.status-badge) {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 0.75rem;
  white-space: nowrap;
}

:deep(.time-cell) {
  color: #888;
  font-size: 0.8rem;
  white-space: nowrap;
}

:deep(.action-cell) {
  white-space: nowrap;
}

:deep(.status-pending_payment) { background: #fff3e0; color: #e65100; }
:deep(.status-pending_shipment) { background: #fff3e0; color: #e65100; }
:deep(.status-paid) { background: #e8f5e9; color: #2e7d32; }
:deep(.status-processing) { background: #e8f5e9; color: #2e7d32; }
:deep(.status-shipped) { background: #e3f2fd; color: #1565c0; }
:deep(.status-delivered) { background: #e3f2fd; color: #1565c0; }
:deep(.status-completed) { background: #e8f5e9; color: #2e7d32; }
:deep(.status-cancelled) { background: #f5f5f5; color: #999; }
:deep(.status-refunding) { background: #fff3e0; color: #e65100; }
:deep(.status-refunded) { background: #f5f5f5; color: #999; }
:deep(.status-returning) { background: #fff3e0; color: #e65100; }

:deep(.empty-orders) {
  text-align: center;
  padding: 60px 20px;
  color: #999;
}

:deep(.empty-orders i) {
  font-size: 3rem;
  margin-bottom: 16px;
  display: block;
}

:deep(.empty-orders p) {
  font-size: 0.9rem;
}

/* 右侧聊天区域 */
.chat-panel {
  flex: 1;
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  border: 1px solid rgba(170, 190, 140, 0.25);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.chat-panel.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-header {
  padding: 20px 24px;
  border-bottom: 1px solid #cbd6bc;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.chat-user-info {
  display: flex;
  align-items: center;
  gap: 14px;
}

.chat-avatar {
  width: 44px;
  height: 44px;
  background: #b6cfaa;
  border-radius: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1F4727;
  overflow: hidden;
}

.chat-avatar .avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.chat-user-name {
  font-weight: 650;
  color: #1F4025;
  white-space: nowrap;
}

.chat-user-desc {
  font-size: 0.8rem;
  color: #4F7350;
  white-space: nowrap;
}

.chat-actions {
  display: flex;
  gap: 12px;
  flex-shrink: 0;
}

.chat-action-btn {
  background: rgba(250, 245, 230, 0.7);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 8px 18px;
  color: #2A4E2A;
  cursor: pointer;
  font-size: 0.9rem;
  font-family: inherit;
  transition: all 0.2s;
  white-space: nowrap;
}

.chat-action-btn:hover {
  background: rgba(235, 220, 180, 0.6);
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.message-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.message-row.customer {
  align-items: flex-start;
}

.message-row.cs {
  align-items: flex-end;
}

.msg-sender-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 4px;
}

.msg-sender-info.cs-sender {
  flex-direction: row-reverse;
}

.msg-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
}

.msg-avatar-default {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #e0e0e0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 14px;
}

.msg-sender-name {
  font-size: 12px;
  color: #888;
}

.msg-bubble {
  max-width: 70%;
  padding: 14px 18px;
  border-radius: 24px;
  background: rgba(255, 255, 250, 0.9);
  border: 1px solid #d4e0c4;
}

.message-row.cs .msg-bubble {
  background: #e0dcc8;
  border-color: #c6b699;
}

.msg-text {
  color: #1F3A2C;
  line-height: 1.5;
  word-break: break-all;
}

.msg-image {
  max-width: 250px;
  max-height: 200px;
  border-radius: 12px;
  cursor: pointer;
}

.msg-time {
  font-size: 0.7rem;
  color: #6F8E6A;
  margin-top: 4px;
  text-align: right;
}

/* 食品咨询卡片消息 */
.product-card-wrapper {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-width: 300px;
}

.product-card-msg {
  display: flex;
  align-items: center;
  background: #f8f8f8;
  border: 1px solid #e8e8e8;
  border-radius: 12px;
  padding: 12px;
  gap: 10px;
  min-width: 0;
}

.product-card-img {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  background: #f0f0f0;
  flex-shrink: 0;
  object-fit: cover;
}

.product-card-content {
  flex: 1;
  overflow: hidden;
  min-width: 0;
}

.product-card-name {
  font-size: 14px;
  color: #333;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-card-price {
  font-size: 15px;
  color: #ff6b6b;
  font-weight: 600;
  margin-top: 4px;
}

.product-card-btn {
  background: #5F8B4C;
  color: #fff;
  font-size: 12px;
  padding: 5px 12px;
  border-radius: 14px;
  border: none;
  flex-shrink: 0;
  cursor: pointer;
}

.chat-input-area {
  padding: 20px 24px;
  border-top: 1px solid #cbd6bc;
  display: flex;
  gap: 12px;
  align-items: center;
}

.chat-input {
  flex: 1;
  background: rgba(255, 255, 250, 0.9);
  border: 1.5px solid #b6caa8;
  border-radius: 30px;
  padding: 14px 20px;
  outline: none;
  resize: none;
  font-family: inherit;
  font-size: 1rem;
}

.chat-input:focus {
  border-color: #8FBC8F;
}

.send-btn {
  background: #5F8B4C;
  border: none;
  width: 52px;
  height: 52px;
  border-radius: 30px;
  color: white;
  font-size: 1.3rem;
  cursor: pointer;
  border: 1px solid #a2bf91;
  transition: all 0.2s;
}

.send-btn:hover:not(:disabled) {
  background: #4a7a3c;
}

.send-btn:disabled {
  background: #a0a0a0;
  cursor: not-allowed;
}

.image-btn {
  background: rgba(255, 255, 250, 0.9);
  border: 1.5px solid #b6caa8;
  width: 52px;
  height: 52px;
  border-radius: 30px;
  color: #5F8B4C;
  font-size: 1.3rem;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
}

.image-btn:hover {
  background: #e0e8d8;
}

.image-preview {
  padding: 12px 24px;
  border-top: 1px solid #cbd6bc;
  position: relative;
  display: inline-block;
}

.image-preview img {
  max-width: 200px;
  max-height: 150px;
  border-radius: 12px;
}

.image-preview .remove-btn {
  position: absolute;
  top: 8px;
  right: 16px;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.5);
  color: white;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.empty-chat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #7F9A70;
  opacity: 0.7;
}

.empty-chat i {
  margin-bottom: 12px;
}

/* 滚动条 */
.session-list::-webkit-scrollbar,
.chat-messages::-webkit-scrollbar {
  width: 6px;
}

.session-list::-webkit-scrollbar-track,
.chat-messages::-webkit-scrollbar-track {
  background: #e2e9da;
  border-radius: 10px;
}

.session-list::-webkit-scrollbar-thumb,
.chat-messages::-webkit-scrollbar-thumb {
  background: #bbad8c;
  border-radius: 10px;
}
</style>
