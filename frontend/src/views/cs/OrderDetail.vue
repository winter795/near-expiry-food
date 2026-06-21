<template>
  <div class="order-detail-page">
    <div class="page-header">
      <div class="header-left">
        <i class="fas fa-arrow-left" @click="goBack"></i>
        <h2>订单详情</h2>
      </div>
    </div>

    <div class="detail-content" v-if="order">
      <!-- 订单状态 -->
      <div class="status-card">
        <div class="status-info">
          <span class="status-badge" :class="'status-' + order.status">{{ getStatusText(order.status) }}</span>
          <span class="order-no">订单号: {{ order.orderNo }}</span>
        </div>
        <div class="timeline" v-if="timeline.length > 0">
          <div v-for="(item, idx) in timeline" :key="idx" class="timeline-item" :class="{ completed: item.completed }">
            <div class="timeline-dot"></div>
            <div class="timeline-content">
              <span class="timeline-desc">{{ item.desc }}</span>
              <span class="timeline-time" v-if="item.time">{{ formatDateTime(item.time) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 食品信息 -->
      <div class="section-card">
        <div class="section-title">
          <i class="fas fa-box"></i> 食品清单
        </div>
        <div v-for="item in items" :key="item.id" class="product-item">
          <div class="product-info">
            <div class="product-name">{{ item.productName }}</div>
            <div class="product-specs" v-if="item.spec || item.manufacturer">
              <span v-if="item.spec" class="spec-tag">{{ item.spec }}</span>
              <span v-if="item.manufacturer" class="spec-tag">{{ item.manufacturer }}</span>
            </div>
            <div class="product-expiry" v-if="item.remainingDays !== undefined && item.remainingDays !== null">
              <span class="expiry-tag" :class="getExpiryClass(item.remainingDays)">
                剩余 {{ item.remainingDays }} 天
              </span>
            </div>
          </div>
          <div class="product-right">
            <span class="product-qty">x{{ item.quantity }}</span>
            <span class="product-price">¥{{ item.price }}</span>
          </div>
        </div>
        <div class="order-total-row">
          <span>订单总额</span>
          <span class="total-amount">¥{{ order.totalAmount }}</span>
        </div>
      </div>

      <!-- 收货信息 -->
      <div class="section-card">
        <div class="section-title">
          <i class="fas fa-map-marker-alt"></i> 收货信息
        </div>
        <div class="info-row">
          <span class="label">收货人</span>
          <span class="value">{{ order.contactName }}</span>
        </div>
        <div class="info-row">
          <span class="label">联系电话</span>
          <span class="value">{{ order.contactPhone }}</span>
        </div>
        <div class="info-row">
          <span class="label">收货地址</span>
          <span class="value">{{ order.shippingAddress }}</span>
        </div>
        <div class="info-row">
          <span class="label">支付方式</span>
          <span class="value">{{ getPayMethodText(order.paymentMethod) }}</span>
        </div>
        <div class="info-row" v-if="order.remark">
          <span class="label">订单备注</span>
          <span class="value">{{ order.remark }}</span>
        </div>
      </div>

      <!-- 退款/售后信息 -->
      <div class="section-card" v-if="order.refundStatus">
        <div class="section-title">
          <i class="fas fa-undo"></i> 售后信息
        </div>
        <div class="info-row" v-if="order.refundStatus">
          <span class="label">退款状态</span>
          <span class="value refund-status" :class="'refund-' + order.refundStatus">{{ getRefundStatusText(order.refundStatus) }}</span>
        </div>
      </div>

      <!-- 物流信息 -->
      <div class="section-card" v-if="order.shippingNo">
        <div class="section-title">
          <i class="fas fa-truck"></i> 物流信息
        </div>
        <div class="info-row">
          <span class="label">快递公司</span>
          <span class="value">{{ order.expressCompany || '-' }}</span>
        </div>
        <div class="info-row">
          <span class="label">快递单号</span>
          <span class="value">{{ order.shippingNo }}</span>
        </div>
      </div>

      <!-- 订单时间线 -->
      <div class="section-card">
        <div class="section-title">
          <i class="fas fa-clock"></i> 订单时间
        </div>
        <div class="info-row">
          <span class="label">下单时间</span>
          <span class="value">{{ formatDateTime(order.createdAt) }}</span>
        </div>
        <div class="info-row" v-if="order.paidAt">
          <span class="label">支付时间</span>
          <span class="value">{{ formatDateTime(order.paidAt) }}</span>
        </div>
        <div class="info-row" v-if="order.shippedAt">
          <span class="label">发货时间</span>
          <span class="value">{{ formatDateTime(order.shippedAt) }}</span>
        </div>
        <div class="info-row" v-if="order.receivedAt">
          <span class="label">收货时间</span>
          <span class="value">{{ formatDateTime(order.receivedAt) }}</span>
        </div>
      </div>
    </div>

    <div class="loading" v-else>
      <i class="fas fa-spinner fa-spin"></i> 加载中...
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const order = ref(null)
const items = ref([])
const timeline = ref([])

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

const refundStatusMap = {
  'pending': '待处理',
  'approved': '已通过',
  'rejected': '已拒绝',
  'returning': '退货中',
  'success': '退款成功',
  'completed': '已完成',
  'refunded': '已退款'
}

const payMethodMap = {
  'wechat': '微信支付',
  'alipay': '支付宝',
  'balance': '余额支付'
}

const getStatusText = (status) => statusMap[status] || status
const getRefundStatusText = (status) => refundStatusMap[status] || status
const getPayMethodText = (method) => payMethodMap[method] || method || '-'

const getExpiryClass = (days) => {
  if (days <= 7) return 'urgent'
  if (days <= 30) return 'soon'
  return 'normal'
}

const formatDateTime = (datetime) => {
  if (!datetime) return '-'
  const date = new Date(datetime)
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const min = String(date.getMinutes()).padStart(2, '0')
  return `${month}-${day} ${hour}:${min}`
}

const goBack = () => {
  router.back()
}

const loadOrderDetail = async () => {
  const orderId = route.query.orderId
  if (!orderId) {
    ElMessage.error('订单ID不存在')
    router.back()
    return
  }

  try {
    const res = await request.get(`/orders/${orderId}`)
    if (res.data) {
      order.value = res.data.order
      items.value = res.data.items || []
      timeline.value = res.data.timeline || []
    }
  } catch (e) {
    console.error('加载订单详情失败', e)
    ElMessage.error('加载订单详情失败')
  }
}

onMounted(() => {
  loadOrderDetail()
})
</script>

<style scoped>
.order-detail-page {
  padding: 20px;
  max-width: 800px;
  margin: 0 auto;
  height: calc(100vh - 120px);
  overflow-y: auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #eee;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-left i {
  cursor: pointer;
  font-size: 1.2rem;
  color: #666;
}

.header-left i:hover {
  color: #4F7A4C;
}

.header-left h2 {
  font-size: 1.4rem;
  color: #333;
  margin: 0;
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.status-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.status-info {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.status-badge {
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 0.85rem;
  font-weight: 500;
}

.status-pending_payment { background: #fff3e0; color: #e65100; }
.status-pending_shipment { background: #fff3e0; color: #e65100; }
.status-paid { background: #e8f5e9; color: #2e7d32; }
.status-processing { background: #e8f5e9; color: #2e7d32; }
.status-shipped { background: #e3f2fd; color: #1565c0; }
.status-delivered { background: #e3f2fd; color: #1565c0; }
.status-completed { background: #e8f5e9; color: #2e7d32; }
.status-cancelled { background: #f5f5f5; color: #999; }
.status-refunding { background: #fff3e0; color: #e65100; }
.status-refunded { background: #f5f5f5; color: #999; }
.status-returning { background: #fff3e0; color: #e65100; }

.order-no {
  color: #666;
  font-size: 0.9rem;
}

.timeline {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-left: 8px;
}

.timeline-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  position: relative;
}

.timeline-item:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 5px;
  top: 16px;
  width: 2px;
  height: calc(100% + 8px);
  background: #e0e0e0;
}

.timeline-item.completed:not(:last-child)::before {
  background: #4F7A4C;
}

.timeline-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #ccc;
  flex-shrink: 0;
  margin-top: 4px;
}

.timeline-item.completed .timeline-dot {
  background: #4F7A4C;
}

.timeline-content {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.timeline-desc {
  color: #333;
  font-size: 0.9rem;
}

.timeline-item:not(.completed) .timeline-desc {
  color: #999;
}

.timeline-time {
  color: #999;
  font-size: 0.8rem;
}

.section-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.section-title {
  font-size: 1rem;
  font-weight: 600;
  color: #333;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.section-title i {
  color: #4F7A4C;
}

.product-item {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 12px 0;
  border-bottom: 1px solid #f0f0f0;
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
  color: #333;
  font-weight: 500;
}

.product-specs {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.spec-tag {
  background: #f5f5f5;
  color: #666;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 0.75rem;
}

.expiry-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 0.75rem;
}

.expiry-tag.urgent { background: #ffebee; color: #c62828; }
.expiry-tag.soon { background: #fff8e1; color: #f57c00; }
.expiry-tag.normal { background: #e8f5e9; color: #2e7d32; }

.product-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.product-qty {
  color: #888;
  font-size: 0.9rem;
}

.product-price {
  color: #e74c3c;
  font-weight: 500;
}

.order-total-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 16px;
  margin-top: 8px;
  border-top: 1px solid #eee;
  font-weight: 600;
}

.total-amount {
  color: #e74c3c;
  font-size: 1.2rem;
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px solid #f5f5f5;
}

.info-row:last-child {
  border-bottom: none;
}

.info-row .label {
  color: #888;
  font-size: 0.9rem;
}

.info-row .value {
  color: #333;
  font-size: 0.9rem;
  text-align: right;
  max-width: 70%;
}

.refund-status.refund-pending { color: #f57c00; }
.refund-status.refund-approved { color: #2e7d32; }
.refund-status.refund-rejected { color: #c62828; }

.loading {
  text-align: center;
  padding: 60px 20px;
  color: #999;
}

.loading i {
  font-size: 2rem;
  margin-bottom: 16px;
  display: block;
}
</style>
