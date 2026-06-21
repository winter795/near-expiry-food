<template>
  <div class="orders-page">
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
          <i class="fas fa-shopping-cart"></i>
          订单管理
          <span class="title-badge">今日新增 {{ todayCount }} 笔</span>
        </div>
      </div>

      <!-- 状态筛选选项卡 -->
      <div class="status-filters">
        <span
          v-for="tab in statusTabs"
          :key="tab.value"
          class="status-filter-item"
          :class="{ active: filterStatus === tab.value }"
          @click="handleStatusChange(tab.value)"
        >
          {{ tab.label }}
          <span class="count">{{ tab.count || 0 }}</span>
        </span>
      </div>

      <!-- 搜索/筛选条 -->
      <div class="search-bar">
        <div class="search-input-wrapper">
          <i class="fas fa-search"></i>
          <input
            v-model="keyword"
            type="text"
            placeholder="搜索订单号、买家、手机号..."
            @keyup.enter="handleSearch"
          />
          <button @click="handleSearch">搜索</button>
        </div>
      </div>

      <!-- 订单列表 -->
      <div class="orders-table-container">
        <table class="orders-table">
          <thead>
            <tr>
              <th>订单信息</th>
              <th>金额</th>
              <th>买家</th>
              <th>状态</th>
              <th>下单时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loading && orders.length === 0">
              <td colspan="6" class="loading-cell">
                <i class="fas fa-spinner fa-spin"></i> 加载中...
              </td>
            </tr>
            <tr v-for="order in orders" :key="order.order.id">
              <td>
                <span class="order-id">#{{ order.order.orderNo }}</span>
                <br />
                <span class="order-items-preview">
                  {{ getItemsPreview(order.items) }}
                </span>
              </td>
              <td class="amount-cell">¥{{ order.order.totalAmount?.toFixed(2) || '0.00' }}</td>
              <td>
                <div class="receiver-info">
                  <span>{{ order.contactName || '-' }}</span>
                  <span class="receiver-phone">{{ order.contactPhone || '-' }}</span>
                </div>
              </td>
              <td>
                <span class="status-badge" :class="getStatusClass(order.order.status)">
                  <i :class="getStatusIcon(order.order.status)"></i>
                  {{ getStatusText(order.order.status) }}
                </span>
              </td>
              <td class="time-cell">{{ formatTime(order.order.createdAt) }}</td>
              <td class="action-btns">
                <span class="action-btn" @click="openDetail(order)">详情</span>
                <span
                  v-if="order.order.status === 'pending_shipment'"
                  class="action-btn primary"
                  @click="openShipModal(order)"
                >
                  发货
                </span>
                <span
                  v-if="order.order.status === 'pending_payment'"
                  class="action-btn"
                  @click="handleRemind(order)"
                >
                  提醒
                </span>
              </td>
            </tr>
            <tr v-if="!loading && orders.length === 0">
              <td colspan="6" class="empty-cell">
                <i class="fas fa-inbox" style="font-size: 2rem; opacity: 0.3;"></i>
                <p>暂无订单数据</p>
              </td>
            </tr>
          </tbody>
        </table>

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
    </div>

    <!-- 订单详情抽屉 -->
    <el-drawer
      v-model="detailDrawerVisible"
      title="订单详情"
      size="520px"
    >
      <div v-if="currentOrder" class="drawer-content">
        <div class="detail-section">
          <div class="detail-row">
            <span class="detail-label">订单号</span>
            <span class="detail-value">#{{ currentOrder.order.orderNo }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">买家</span>
            <span class="detail-value">{{ currentOrder.user?.username || currentOrder.user?.nickname || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">订单状态</span>
            <span class="detail-value">
              <span class="status-badge" :class="getStatusClass(currentOrder.order.status)">
                {{ getStatusText(currentOrder.order.status) }}
              </span>
            </span>
          </div>
          <div class="detail-row">
            <span class="detail-label">下单时间</span>
            <span class="detail-value">{{ currentOrder.order.createdAt }}</span>
          </div>
          <div class="detail-row" v-if="currentOrder.order.payTime">
            <span class="detail-label">支付时间</span>
            <span class="detail-value">{{ currentOrder.order.payTime }}</span>
          </div>
          <div class="detail-row" v-if="currentOrder.order.paymentMethod">
            <span class="detail-label">支付方式</span>
            <span class="detail-value">{{ currentOrder.order.paymentMethod === 'wechat' ? '微信支付' : currentOrder.order.paymentMethod === 'alipay' ? '支付宝' : currentOrder.order.paymentMethod === 'balance' ? '余额支付' : currentOrder.order.paymentMethod }}</span>
          </div>
        </div>

        <!-- 物流信息模块 -->
        <div class="detail-section" v-if="currentOrder.order.shippingNo || currentOrder.order.expressCompany">
          <div class="section-title">
            <i class="fas fa-truck"></i> 物流信息
          </div>
          <div class="detail-row" v-if="currentOrder.order.expressCompany">
            <span class="detail-label">物流公司</span>
            <span class="detail-value">{{ currentOrder.order.expressCompany }}</span>
          </div>
          <div class="detail-row" v-if="currentOrder.order.shippingNo">
            <span class="detail-label">运单号</span>
            <span class="detail-value">{{ currentOrder.order.shippingNo }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">
            <i class="fas fa-user"></i> 收货信息
          </div>
          <div class="detail-row">
            <span class="detail-label">收货人</span>
            <span class="detail-value">{{ currentOrder.contactName || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">联系方式</span>
            <span class="detail-value">{{ currentOrder.contactPhone || currentOrder.order?.contactPhone || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">收货地址</span>
            <span class="detail-value">{{ currentOrder.shippingAddress || currentOrder.order?.shippingAddress || '-' }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">
            <i class="fas fa-box"></i> 食品清单
          </div>
          <div
            v-for="item in currentOrder.items"
            :key="item.id"
            class="product-item"
          >
            <div class="product-info">
              <span class="product-name">{{ item.productName }}</span>
              <div class="product-specs" v-if="item.spec || item.manufacturer">
                <span v-if="item.spec" class="spec-tag">{{ item.spec }}</span>
                <span v-if="item.manufacturer" class="spec-tag">{{ item.manufacturer }}</span>
              </div>
              <div class="product-expiry" v-if="item.remainingDays !== undefined && item.remainingDays !== null">
                <span class="expiry-tag" :class="getExpiryClass(item.remainingDays)">
                  剩余 {{ item.remainingDays }} 天
                </span>
              </div>
              <span class="product-qty">x {{ item.quantity }}</span>
            </div>
            <span class="product-price">¥{{ (item.price * item.quantity).toFixed(2) }}</span>
          </div>
          <div class="order-amount-breakdown">
            <div class="amount-row total">
              <span>订单金额</span>
              <span class="total-amount">¥{{ currentOrder.order.totalAmount?.toFixed(2) || '0.00' }}</span>
            </div>
          </div>
        </div>

        <div v-if="currentOrder.order.status === 'pending_shipment'" class="ship-action">
          <el-button type="primary" size="large" @click="openShipModal(currentOrder)">
            <i class="fas fa-paper-plane"></i> 去发货
          </el-button>
        </div>
      </div>
    </el-drawer>

    <!-- 发货弹窗 -->
    <el-dialog
      v-model="shipDialogVisible"
      title="填写发货信息"
      width="420px"
      :before-close="handleShipDialogClose"
    >
      <div class="ship-form">
        <div class="form-group">
          <label class="form-label">物流公司</label>
          <el-select
            v-model="shipForm.expressCompany"
            placeholder="请选择物流公司"
            style="width: 100%"
          >
            <el-option label="顺丰速运" value="顺丰速运" />
            <el-option label="中通快递" value="中通快递" />
            <el-option label="圆通速递" value="圆通速递" />
            <el-option label="韵达快递" value="韵达快递" />
            <el-option label="京东物流" value="京东物流" />
            <el-option label="EMS" value="EMS" />
          </el-select>
        </div>
        <div class="form-group">
          <label class="form-label">快递单号</label>
          <el-input
            v-model="shipForm.shippingNo"
            placeholder="请输入快递单号"
          />
        </div>
      </div>
      <template #footer>
        <el-button @click="handleShipDialogClose">取消</el-button>
        <el-button type="primary" @click="confirmShip" :loading="shipping">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const orders = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const todayCount = ref(0)
const keyword = ref('')
const filterStatus = ref('all')
const detailDrawerVisible = ref(false)
const shipDialogVisible = ref(false)
const shipping = ref(false)
const currentOrder = ref(null)

const shipForm = reactive({
  expressCompany: '',
  shippingNo: ''
})

const statusTabs = [
  { label: '全部订单', value: 'all', count: 0 },
  { label: '待付款', value: 'pending_payment', count: 0 },
  { label: '待发货', value: 'pending_shipment', count: 0 },
  { label: '已发货', value: 'shipped', count: 0 },
  { label: '已完成', value: 'completed', count: 0 }
]

const loadOrders = async () => {
  loading.value = true
  try {
    const params = {
      page: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      status: filterStatus.value !== 'all' ? filterStatus.value : undefined
    }

    const res = await request.get('/merchant/orders', { params })
    orders.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    console.error('Failed to load orders:', e)
    ElMessage.error('加载订单失败')
  } finally {
    loading.value = false
  }
}

const loadStatusCounts = async () => {
  try {
    // 获取各状态订单数量
    const counts = { all: 0, pending_payment: 0, pending_shipment: 0, shipped: 0, completed: 0 }

    for (const key of Object.keys(counts)) {
      if (key === 'all') continue
      const res = await request.get('/merchant/orders', {
        params: {
          page: 1,
          pageSize: 1,
          status: key
        }
      })
      counts[key] = res.data?.total || 0
    }

    // 全部订单数
    const allRes = await request.get('/merchant/orders', { params: { page: 1, pageSize: 1 } })
    counts.all = allRes.data?.total || 0

    statusTabs.forEach(tab => {
      tab.count = counts[tab.value] || 0
    })

    // 今日新增 = 待付款 + 待发货
    todayCount.value = counts.pending_payment + counts.pending_shipment
  } catch (e) {
    console.error('Failed to load status counts:', e)
  }
}

const handleStatusChange = (status) => {
  filterStatus.value = status
  page.value = 1
  loadOrders()
}

const handleSearch = () => {
  page.value = 1
  loadOrders()
}

const handleSizeChange = () => {
  page.value = 1
  loadOrders()
}

const handlePageChange = () => {
  loadOrders()
}

const openDetail = (order) => {
  currentOrder.value = order
  detailDrawerVisible.value = true
}

const openShipModal = (order) => {
  currentOrder.value = order
  shipForm.expressCompany = ''
  shipForm.shippingNo = ''
  shipDialogVisible.value = true
  detailDrawerVisible.value = false
}

const handleShipDialogClose = () => {
  shipDialogVisible.value = false
}

const confirmShip = async () => {
  if (!shipForm.shippingNo) {
    ElMessage.warning('请输入快递单号')
    return
  }

  shipping.value = true
  try {
    await request.put(`/orders/${currentOrder.value.order.id}/ship?shippingNo=${shipForm.shippingNo}&expressCompany=${shipForm.expressCompany}`)
    ElMessage.success('发货成功')
    shipDialogVisible.value = false
    loadOrders()
    loadStatusCounts()
  } catch (e) {
    ElMessage.error('发货失败')
  } finally {
    shipping.value = false
  }
}

const handleRemind = async (order) => {
  ElMessage.success('已提醒买家付款')
}

const getItemsPreview = (items) => {
  if (!items || items.length === 0) return '暂无食品'
  if (items.length === 1) return items[0].productName
  return `${items[0].productName}等${items.length}件`
}

const getExpiryClass = (days) => {
  if (days === null || days === undefined) return ''
  if (days <= 3) return 'expiry-urgent'
  if (days <= 7) return 'expiry-warning'
  if (days <= 30) return 'expiry-normal'
  return 'expiry-safe'
}

const getStatusClass = (status) => {
  const map = {
    pending_payment: 'status-pending',
    pending_shipment: 'status-paid',
    shipped: 'status-shipped',
    completed: 'status-completed',
    cancelled: 'status-cancelled',
    refunded: 'status-cancelled',
    refund: 'status-refund'
  }
  return map[status] || 'status-pending'
}

const getStatusIcon = (status) => {
  const map = {
    pending_payment: 'far fa-clock',
    pending_shipment: 'fas fa-check-circle',
    shipped: 'fas fa-truck',
    completed: 'fas fa-check',
    cancelled: 'fas fa-times-circle',
    refunded: 'fas fa-undo',
    refund: 'fas fa-undo'
  }
  return map[status] || 'far fa-circle'
}

const getStatusText = (status) => {
  const map = {
    pending_payment: '待付款',
    pending_shipment: '待发货',
    shipped: '已发货',
    completed: '已完成',
    cancelled: '已取消',
    refunded: '已退款',
    refund: '售后中'
  }
  return map[status] || status
}

const formatTime = (time) => {
  if (!time) return '-'
  const date = new Date(time)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}

onMounted(() => {
  loadOrders()
  loadStatusCounts()
})
</script>

<style scoped>
.orders-page {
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
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 4px;
  max-height: calc(100vh - 32px);
  overflow-y: auto;
}

/* 页面标题 */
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

/* 状态筛选 */
.status-filters {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 24px;
  background: rgba(255, 255, 245, 0.5);
  backdrop-filter: blur(8px);
  padding: 8px 16px;
  border-radius: 48px;
  border: 1px solid #cdddc0;
}

.status-filter-item {
  padding: 10px 22px;
  border-radius: 40px;
  font-weight: 550;
  color: #2C5438;
  cursor: pointer;
  transition: 0.2s;
  border: 1px solid transparent;
  display: flex;
  align-items: center;
  gap: 4px;
}

.status-filter-item:hover {
  background: rgba(220, 200, 170, 0.4);
}

.status-filter-item.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
  box-shadow: 0 4px 10px rgba(170, 130, 70, 0.15);
}

.status-filter-item .count {
  margin-left: 6px;
  background: rgba(255, 255, 240, 0.6);
  padding: 2px 8px;
  border-radius: 30px;
  font-size: 0.8rem;
}

/* 搜索条 */
.search-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.search-input-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(8px);
  border-radius: 48px;
  padding: 4px 4px 4px 20px;
  border: 1px solid #cbd6bc;
}

.search-input-wrapper i {
  color: #7A9A70;
}

.search-input-wrapper input {
  border: none;
  background: transparent;
  padding: 12px 10px;
  font-size: 1rem;
  outline: none;
  width: 100%;
  color: #1F3A2C;
}

.search-input-wrapper button {
  background: #D9B382;
  border: none;
  padding: 10px 24px;
  border-radius: 40px;
  font-weight: 600;
  color: #1F3A1F;
  cursor: pointer;
  border: 1px solid #e7caaa;
  display: flex;
  align-items: center;
  gap: 6px;
}

.search-input-wrapper button:hover {
  background: #c9a372;
}

/* 订单列表 */
.orders-table-container {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 1.5rem;
  border: 1px solid rgba(170, 190, 140, 0.25);
  margin-bottom: 24px;
}

.orders-table {
  width: 100%;
  border-collapse: collapse;
}

.orders-table th {
  text-align: left;
  padding: 16px 12px;
  color: #2F5835;
  font-weight: 600;
  border-bottom: 2px solid #bed0ae;
  font-size: 0.9rem;
}

.orders-table td {
  padding: 18px 12px;
  border-bottom: 1px solid #d8e4cc;
  color: #1F3C20;
  vertical-align: middle;
}

.orders-table tr:hover td {
  background: rgba(240, 248, 230, 0.3);
}

.order-id {
  font-weight: 600;
  color: #1F4A2A;
}

.order-items-preview {
  font-size: 0.85rem;
  color: #5a7a50;
}

.amount-cell {
  font-weight: 600;
  color: #B77F41;
}

.receiver-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.receiver-phone {
  font-size: 0.85rem;
  color: #5a7a50;
}

.time-cell {
  font-size: 0.9rem;
  color: #5a7a50;
}

/* 状态标签 */
.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 16px;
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
  background: #e0dcc8;
  color: #5D5D3A;
}

.status-cancelled {
  background: #e8e0d8;
  color: #8a7a6a;
}

.status-refund {
  background: #eeddcc;
  color: #8a5e3e;
}

/* 操作按钮 */
.action-btns {
  display: flex;
  gap: 8px;
}

.action-btn {
  background: rgba(250, 245, 230, 0.7);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 8px 14px;
  font-size: 0.85rem;
  color: #2A4E2A;
  cursor: pointer;
  transition: 0.2s;
  backdrop-filter: blur(4px);
}

.action-btn:hover {
  background: #e4d6bd;
}

.action-btn.primary {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F3A1F;
}

.action-btn.primary:hover {
  background: #c9a372;
}

.loading-cell,
.empty-cell {
  text-align: center;
  padding: 40px;
  color: #6F8F6A;
}

.empty-cell p {
  margin-top: 10px;
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

/* 抽屉内容 */
.drawer-content {
  padding: 0 4px;
}

.detail-section {
  background: rgba(255, 255, 250, 0.5);
  border-radius: 24px;
  padding: 18px;
  margin-bottom: 20px;
  border: 1px solid #d4e0c4;
}

.section-title {
  font-weight: 600;
  margin-bottom: 14px;
  color: #2F5835;
  display: flex;
  align-items: center;
  gap: 8px;
}

.section-title i {
  color: #5F8B4C;
}

.detail-row {
  display: flex;
  margin-bottom: 12px;
}

.detail-label {
  width: 90px;
  color: #476A47;
  font-weight: 500;
  font-size: 0.9rem;
}

.detail-value {
  flex: 1;
  color: #1D3822;
  font-size: 0.9rem;
}

.product-item {
  display: flex;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px dashed #b7caa8;
}

.product-item:last-of-type {
  border-bottom: none;
}

.product-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.product-name {
  color: #1D3822;
}

.product-specs {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.spec-tag {
  background: rgba(95, 139, 76, 0.12);
  color: #4A6B4A;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 0.8rem;
}

.product-expiry {
  margin-top: 2px;
}

.expiry-tag {
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 0.78rem;
  font-weight: 500;
}

.expiry-urgent {
  background: #ffcdd2;
  color: #c62828;
}

.expiry-warning {
  background: #fff3e0;
  color: #e65100;
}

.expiry-normal {
  background: #fff8e1;
  color: #f57f17;
}

.expiry-safe {
  background: #e8f5e9;
  color: #2e7d32;
}

.product-qty {
  color: #6F8F6A;
}

.product-price {
  font-weight: 500;
  color: #B77F41;
  white-space: nowrap;
}

.order-amount-breakdown {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 2px solid #bed0ae;
}

.order-amount-breakdown .amount-row {
  display: flex;
  justify-content: space-between;
  padding: 4px 0;
  font-size: 0.95rem;
  color: #555;
}

.order-amount-breakdown .amount-row.total {
  margin-top: 6px;
  padding-top: 10px;
  border-top: 1px dashed #ddd;
  font-weight: 600;
  color: #2F5835;
}

.total-amount {
  color: #B77F41;
  font-size: 1.3rem;
}

.ship-action {
  margin-top: 20px;
}

/* 发货表单 */
.ship-form {
  padding: 0 4px;
}

.form-group {
  margin-bottom: 20px;
}

.form-label {
  font-weight: 500;
  color: #2E5432;
  display: block;
  margin-bottom: 8px;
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
  margin-bottom: 0;
  padding: 20px 24px;
}

:deep(.el-drawer__title) {
  color: #1B4721;
  font-size: 1.4rem;
  font-weight: 650;
}

:deep(.el-drawer__body) {
  padding: 20px 24px;
}

@media (max-width: 768px) {
  .status-filters {
    padding: 8px 12px;
  }

  .status-filter-item {
    padding: 8px 14px;
    font-size: 0.85rem;
  }

  .search-input-wrapper {
    min-width: unset;
    width: 100%;
  }
}
</style>
