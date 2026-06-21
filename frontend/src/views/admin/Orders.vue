<template>
  <div class="orders-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
    </div>

    <div class="page-content">
      <!-- 顶部栏 -->
      <header class="page-header">
        <div class="page-title">
          <i class="fas fa-shopping-cart"></i> 订单管理
        </div>
      </header>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <div class="filter-group">
          <span class="filter-label">状态：</span>
          <div class="filter-tabs">
            <span
              v-for="tab in statusTabs"
              :key="tab.value"
              class="filter-tab"
              :class="{ active: filterStatus === tab.value }"
              @click="handleFilterChange(tab.value)"
            >{{ tab.label }}</span>
          </div>
        </div>
        <div style="flex:1;"></div>
        <div class="search-box">
          <i class="fas fa-search" style="color:#7A9A70;"></i>
          <input v-model="keyword" type="text" placeholder="订单号/用户" @keyup.enter="loadOrders" />
          <button @click="loadOrders">搜索</button>
        </div>
      </div>

      <!-- 订单列表 -->
      <div class="table-container">
        <table>
          <thead>
            <tr>
              <th>订单号</th>
              <th>用户</th>
              <th>金额</th>
              <th>状态</th>
              <th>下单时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="orders.length === 0">
              <td colspan="6" class="empty-cell">暂无订单记录</td>
            </tr>
            <tr v-for="order in orders" :key="order.id">
              <td>#{{ order.orderNo }}</td>
              <td>{{ order.userName || ('用户' + order.userId) }}</td>
              <td class="amount">¥{{ order.totalAmount }}</td>
              <td>
                <span class="status-badge" :class="getStatusClass(order.status)">
                  {{ getStatusText(order.status) }}
                </span>
              </td>
              <td>{{ order.createdAt }}</td>
              <td>
                <span class="action-btn primary" @click="openDetailDrawer(order)">详情</span>
              </td>
            </tr>
          </tbody>
        </table>

        <div class="pagination">
          <div class="page-item" :class="{ disabled: page <= 1 }" @click="changePage(-1)">
            <i class="fas fa-chevron-left"></i>
          </div>
          <div
            v-for="p in totalPages"
            :key="p"
            class="page-item"
            :class="{ active: page === p }"
            @click="goToPage(p)"
          >{{ p }}</div>
          <div class="page-item" :class="{ disabled: page >= totalPages }" @click="changePage(1)">
            <i class="fas fa-chevron-right"></i>
          </div>
        </div>
      </div>
    </div>

    <!-- 订单详情抽屉 -->
    <div class="drawer-overlay" v-if="detailDrawerVisible" @click.self="closeDetailDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title"><i class="fas fa-file-alt"></i> 订单详情</span>
          <span class="close-btn" @click="closeDetailDrawer">&times;</span>
        </div>
        <div v-if="currentOrder" class="drawer-content">
          <!-- 订单信息 -->
          <div class="detail-section">
            <div class="section-title"><i class="fas fa-info-circle"></i> 订单信息</div>
            <div class="detail-row">
              <span class="detail-label">订单号</span>
              <span class="detail-value">{{ currentOrder.orderNo }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">订单状态</span>
              <span class="detail-value">
                <span class="status-badge" :class="getStatusClass(currentOrder.status)">
                  {{ getStatusText(currentOrder.status) }}
                </span>
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">订单金额</span>
              <span class="detail-value amount">¥{{ currentOrder.totalAmount }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">下单时间</span>
              <span class="detail-value">{{ currentOrder.createdAt }}</span>
            </div>
          </div>

          <!-- 食品明细 -->
          <div class="detail-section">
            <div class="section-title"><i class="fas fa-box-open"></i> 食品明细</div>
            <div v-if="orderItems.length > 0" class="items-list">
              <div v-for="item in orderItems" :key="item.id" class="item-row">
                <div class="item-info">
                  <span class="item-name">{{ item.productName }}</span>
                  <span class="item-qty">x{{ item.quantity }}</span>
                </div>
                <span class="item-price">¥{{ (item.price * item.quantity).toFixed(2) }}</span>
              </div>
            </div>
            <div v-else class="empty-text">暂无食品信息</div>
          </div>

          <!-- 收货信息 -->
          <div class="detail-section">
            <div class="section-title"><i class="fas fa-map-marker-alt"></i> 收货信息</div>
            <div class="detail-row">
              <span class="detail-label">收货地址</span>
              <span class="detail-value">{{ currentOrder.shippingAddress || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">联系电话</span>
              <span class="detail-value">{{ currentOrder.contactPhone || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">收货人</span>
              <span class="detail-value">{{ currentOrder.contactName || '-' }}</span>
            </div>
          </div>

          <!-- 物流信息 -->
          <div v-if="currentOrder.shippingNo" class="detail-section">
            <div class="section-title"><i class="fas fa-truck"></i> 物流信息</div>
            <div class="detail-row" v-if="currentOrder.expressCompany">
              <span class="detail-label">物流公司</span>
              <span class="detail-value">{{ currentOrder.expressCompany }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">运单号</span>
              <span class="detail-value">{{ currentOrder.shippingNo }}</span>
            </div>
          </div>

          <!-- 订单时间线 -->
          <div v-if="orderTimeline.length > 0" class="detail-section">
            <div class="section-title"><i class="fas fa-history"></i> 订单时间线</div>
            <div class="timeline">
              <div v-for="(event, index) in orderTimeline" :key="index" class="timeline-item">
                <div class="timeline-dot"></div>
                <div class="timeline-content">
                  <div class="timeline-title">{{ event.status }}</div>
                  <div class="timeline-time">{{ event.time }}</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/request'

const loading = ref(false)
const orders = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const filterStatus = ref('')
const keyword = ref('')
const detailDrawerVisible = ref(false)
const currentOrder = ref(null)
const orderItems = ref([])
const orderTimeline = ref([])

const statusTabs = [
  { label: '全部', value: '' },
  { label: '待付款', value: 'pending_payment' },
  { label: '待发货', value: 'pending_shipment' },
  { label: '已发货', value: 'shipped' },
  { label: '已完成', value: 'completed' }
]

const totalPages = computed(() => Math.ceil(total.value / pageSize.value) || 1)

const getStatusClass = (status) => {
  const map = {
    pending_payment: 'status-pending',
    pending_shipment: 'status-paid',
    shipped: 'status-shipped',
    completed: 'status-completed',
    cancelled: 'status-rejected'
  }
  return map[status] || 'status-pending'
}

const getStatusText = (status) => {
  const map = {
    pending_payment: '待付款',
    pending_shipment: '待发货',
    shipped: '已发货',
    completed: '已完成',
    cancelled: '已取消'
  }
  return map[status] || status
}

const loadOrders = async () => {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (filterStatus.value) params.status = filterStatus.value
    if (keyword.value) params.keyword = keyword.value
    const res = await request.get('/admin/orders', params)
    orders.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

const loadOrderDetail = async (order) => {
  try {
    const res = await request.get(`/admin/orders/${order.id}`)
    if (res.data) {
      orderItems.value = res.data.items || []
      orderTimeline.value = res.data.timeline || []
    }
  } catch (e) {
    orderItems.value = []
    orderTimeline.value = []
  }
}

const handleFilterChange = (status) => {
  filterStatus.value = status
  page.value = 1
  loadOrders()
}

const changePage = (delta) => {
  const newPage = page.value + delta
  if (newPage >= 1 && newPage <= totalPages.value) {
    page.value = newPage
    loadOrders()
  }
}

const goToPage = (p) => {
  if (p !== page.value) {
    page.value = p
    loadOrders()
  }
}

const openDetailDrawer = async (order) => {
  currentOrder.value = order
  detailDrawerVisible.value = true
  await loadOrderDetail(order)
}

const closeDetailDrawer = () => {
  detailDrawerVisible.value = false
  currentOrder.value = null
  orderItems.value = []
  orderTimeline.value = []
}

onMounted(() => {
  loadOrders()
})
</script>

<style scoped>
.orders-page {
  position: relative;
  min-height: 100vh;
  padding: 24px 32px;
}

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
  opacity: 0.12;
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
  opacity: 0.18;
  filter: blur(6px);
  transform: rotate(25deg);
}

.page-content {
  position: relative;
  z-index: 5;
  width: 100%;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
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

/* 筛选栏 */
.filter-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 24px;
  background: rgba(255, 255, 245, 0.5);
  backdrop-filter: blur(8px);
  padding: 8px 20px;
  border-radius: 48px;
  border: 1px solid #cdddc0;
}

.filter-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-label {
  color: #3A623D;
  font-weight: 500;
}

.filter-tabs {
  display: flex;
  gap: 6px;
}

.filter-tab {
  padding: 8px 18px;
  border-radius: 40px;
  font-weight: 550;
  color: #2C5438;
  cursor: pointer;
  border: 1px solid transparent;
  background: rgba(255, 255, 250, 0.4);
  transition: 0.2s;
}

.filter-tab:hover {
  background: rgba(235, 220, 180, 0.3);
}

.filter-tab.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
}

.search-box {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.7);
  border-radius: 40px;
  padding: 4px 4px 4px 20px;
  border: 1px solid #cbd6bc;
}

.search-box input {
  border: none;
  background: transparent;
  padding: 10px 8px;
  outline: none;
  width: 200px;
}

.search-box input::placeholder {
  color: #8a9a7a;
}

.search-box button {
  background: #D9B382;
  border: none;
  padding: 8px 20px;
  border-radius: 40px;
  font-weight: 600;
  color: #1F3A1F;
  cursor: pointer;
}

/* 表格 */
.table-container {
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 1.5rem;
  border: 1px solid rgba(170, 190, 140, 0.25);
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
  min-width: 1000px;
}

th {
  text-align: left;
  padding: 12px 8px;
  color: #2F5835;
  border-bottom: 2px solid #bed0ae;
  font-weight: 600;
  white-space: nowrap;
}

td {
  padding: 12px 8px;
  border-bottom: 1px solid #d8e4cc;
  color: #1F3C20;
  vertical-align: middle;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.empty-cell {
  text-align: center;
  padding: 40px;
  color: #7a9a6a;
}

.amount {
  color: #e67e22;
  font-weight: 600;
}

.status-badge {
  display: inline-block;
  padding: 4px 14px;
  border-radius: 30px;
  font-size: 0.8rem;
  font-weight: 500;
}

.status-pending {
  background: #f3e1c2;
  color: #8a5e2e;
}

.status-paid {
  background: #d9e3cf;
  color: #3A6B3A;
}

.status-shipped {
  background: #cbdcc0;
  color: #2B5E2B;
}

.status-completed {
  background: #d9e3cf;
  color: #3A6B3A;
}

.status-rejected {
  background: #f0d8d4;
  color: #a05040;
}

.action-btn {
  background: rgba(250, 245, 230, 0.7);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 6px 14px;
  font-size: 0.8rem;
  color: #2A4E2A;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.action-btn:hover {
  background: rgba(220, 200, 160, 0.4);
}

.action-btn.primary {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F3A1F;
}

.action-btn.primary:hover {
  background: #c9a372;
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
  transition: 0.2s;
}

.page-item:hover:not(.disabled) {
  background: rgba(220, 200, 160, 0.4);
}

.page-item.active {
  background: #D9B382;
  border-color: #b3894b;
}

.page-item.disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* 详情抽屉 */
.drawer-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(3px);
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

.drawer {
  width: 540px;
  max-width: 90%;
  height: 100vh;
  background: rgba(255, 255, 250, 0.95);
  backdrop-filter: blur(20px);
  box-shadow: -10px 0 30px rgba(30, 50, 10, 0.1);
  border-left: 1px solid #d4dec4;
  padding: 28px 24px;
  overflow-y: auto;
}

.drawer-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
}

.drawer-title {
  font-size: 1.5rem;
  font-weight: 650;
  color: #1B4721;
  display: flex;
  align-items: center;
  gap: 8px;
}

.close-btn {
  font-size: 1.8rem;
  cursor: pointer;
  color: #5F7E55;
  line-height: 1;
}

.close-btn:hover {
  color: #3a5a2c;
}

.drawer-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-section {
  background: rgba(255, 255, 250, 0.5);
  border-radius: 24px;
  padding: 18px;
}

.section-title {
  font-weight: 600;
  color: #3A5A30;
  margin-bottom: 16px;
  font-size: 1rem;
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-row {
  display: flex;
  margin-bottom: 10px;
}

.detail-row:last-child {
  margin-bottom: 0;
}

.detail-label {
  width: 100px;
  color: #476A47;
  font-weight: 500;
  font-size: 0.9rem;
}

.detail-value {
  flex: 1;
  color: #1D3822;
  font-size: 0.9rem;
}

.items-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.item-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px dashed rgba(200, 210, 170, 0.3);
}

.item-row:last-child {
  border-bottom: none;
}

.item-info {
  display: flex;
  gap: 8px;
  align-items: center;
}

.item-name {
  color: #1D3822;
}

.item-qty {
  color: #6a7a5a;
  font-size: 0.85rem;
}

.item-price {
  color: #e67e22;
  font-weight: 500;
}

.empty-text {
  color: #7a9a6a;
  text-align: center;
  padding: 20px;
}

/* 时间线 */
.timeline {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.timeline-item {
  display: flex;
  gap: 12px;
  padding: 8px 0;
  position: relative;
}

.timeline-item:not(:last-child)::after {
  content: '';
  position: absolute;
  left: 5px;
  top: 24px;
  bottom: -8px;
  width: 2px;
  background: #d8e4cc;
}

.timeline-dot {
  width: 12px;
  height: 12px;
  background: #D9B382;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 4px;
}

.timeline-content {
  flex: 1;
}

.timeline-title {
  color: #1D3822;
  font-weight: 500;
}

.timeline-time {
  color: #6a7a5a;
  font-size: 0.8rem;
  margin-top: 2px;
}

/* 统一表格单元格垂直对齐 */
table td {
  vertical-align: middle;
}

/* 确保徽章与文字垂直居中 */
.badge, .status-badge {
  display: inline-block;
  vertical-align: middle;
  line-height: 1.4;
}

/* 按钮组内元素对齐 */
.action-btns {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: nowrap;
}

/* 食品/用户信息单元格内的头像与文字对齐 */
.product-cell, .user-cell, .merchant-cell, .cs-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
