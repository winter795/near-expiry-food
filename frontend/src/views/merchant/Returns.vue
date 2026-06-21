<template>
  <div class="returns-page">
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
          <i class="fas fa-rotate-left"></i>
          售后处理
          <span class="title-badge">待处理 {{ stats.pending }} 笔</span>
        </div>
      </div>

      <!-- 退款退货 -->
      <div class="tab-bar">
        <div
          class="tab-item active"
        >
          <i class="fas fa-money-bill-wave"></i> 退款退货
          <span class="tab-badge" v-if="hasNewRefunds">{{ stats.pending }}</span>
        </div>
      </div>

      <!-- ========== 退款退货部分 ========== -->
      <template v-if="currentTab === 'refund'">
        <!-- 快速统计 -->
        <div class="stats-row">
          <div class="stat-mini" :class="{ active: filterStatus === 'pending' }" @click="handleStatusFilter('pending')">
            <i class="fas fa-clock"></i> 待审核 <span class="num">{{ stats.pending }}</span>
          </div>
          <div class="stat-mini" :class="{ active: filterStatus === 'returning' }" @click="handleStatusFilter('returning')">
            <i class="fas fa-truck"></i> 待收货 <span class="num">{{ stats.returning }}</span>
          </div>
          <div class="stat-mini">
            <i class="fas fa-check-circle"></i> 今日处理 <span class="num">{{ stats.todayCompleted }}</span>
          </div>
        </div>

        <!-- 筛选栏 -->
        <div class="filter-bar">
          <div class="filter-tabs">
            <span
              v-for="tab in filterTabs"
              :key="tab.value"
              class="filter-tab"
              :class="{ active: currentFilter === tab.value }"
              @click="handleFilterChange(tab.value)"
            >
              {{ tab.label }}
            </span>
          </div>
          <div class="search-mini">
            <i class="fas fa-search"></i>
            <input
              v-model="keyword"
              type="text"
              placeholder="订单号/用户"
              @keyup.enter="handleSearch"
            />
            <button @click="handleSearch">搜索</button>
          </div>
        </div>

        <!-- 售后列表 -->
        <div class="returns-table-container">
          <table class="returns-table">
            <thead>
              <tr>
                <th>申请信息</th>
                <th>类型</th>
                <th>金额</th>
                <th>申请人</th>
                <th>状态</th>
                <th>申请时间</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="loading && returns.length === 0">
                <td colspan="7" class="loading-cell">
                  <i class="fas fa-spinner fa-spin"></i> 加载中...
                </td>
              </tr>
              <tr v-for="item in returns" :key="item.return.id">
                <td>
                  <span class="order-id">#{{ item.order?.orderNo || item.return.id }}</span>
                  <br />
                  <span class="product-preview" v-if="item.items && item.items.length">
                    {{ item.items[0]?.productName || '-' }}
                  </span>
                </td>
                <td>
                  <span class="type-badge" :class="item.return.type">
                    <i :class="item.return.type === 'refund' ? 'fas fa-money-bill' : 'fas fa-undo-alt'"></i>
                    {{ item.return.type === 'refund' ? '仅退款' : '退货退款' }}
                  </span>
                </td>
                <td class="amount-cell">¥{{ item.return.amount?.toFixed(2) || '0.00' }}</td>
                <td>{{ getUserName(item) }}</td>
                <td>
                  <span class="status-badge" :class="getStatusClass(item.return.status)">
                    {{ getStatusText(item.return.status) }}
                  </span>
                </td>
                <td class="time-cell">{{ formatTime(item.return.createdAt) }}</td>
                <td class="action-btns">
                  <template v-if="item.return.status === 'pending'">
                    <span class="action-btn primary" @click="openProcessDrawer(item)">处理</span>
                    <span class="action-btn" @click="openDetailDrawer(item)">详情</span>
                  </template>
                  <template v-else-if="item.return.status === 'returning'">
                    <span class="action-btn warning" @click="openConfirmDrawer(item)">确认收货</span>
                    <span class="action-btn" @click="openDetailDrawer(item)">物流</span>
                  </template>
                  <template v-else>
                    <span class="action-btn" @click="openDetailDrawer(item)">详情</span>
                  </template>
                </td>
              </tr>
              <tr v-if="!loading && returns.length === 0">
                <td colspan="7" class="empty-cell">
                  <i class="fas fa-inbox" style="font-size: 2rem; opacity: 0.3;"></i>
                  <p>暂无售后申请</p>
                </td>
              </tr>
            </tbody>
          </table>

          <!-- 分页 -->
          <div class="pagination" v-if="total > 0">
            <div class="page-item" :class="{ disabled: page <= 1 }" @click="handlePrevPage">
              <i class="fas fa-chevron-left"></i>
            </div>
            <div v-for="p in visiblePages" :key="p" class="page-item" :class="{ active: p === page }" @click="handlePageChange(p)">
              {{ p }}
            </div>
            <div class="page-item" :class="{ disabled: page >= totalPages }" @click="handleNextPage">
              <i class="fas fa-chevron-right"></i>
            </div>
          </div>
        </div>
      </template>

    <!-- ========== 退款退货抽屉 ========== -->

    <!-- 处理抽屉 (同意/拒绝) -->
    <div class="drawer-overlay" :class="{ show: processDrawerVisible }" @click.self="closeProcessDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title">
            {{ currentItem?.return?.type === 'refund' ? '处理仅退款申请' : '处理退货退款申请' }}
          </span>
          <span class="close-btn" @click="closeProcessDrawer">&times;</span>
        </div>
        <div class="drawer-body">
          <div class="detail-section">
            <div class="detail-row">
              <span class="detail-label">订单号</span>
              <span class="detail-value">#{{ currentItem?.order?.orderNo || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">申请人</span>
              <span class="detail-value">{{ getUserName(currentItem) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">食品</span>
              <span class="detail-value" v-if="currentItem?.items?.length">
                {{ currentItem.items[0]?.productName }}
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">金额</span>
              <span class="detail-value amount">¥{{ currentItem?.return?.amount?.toFixed(2) || '0.00' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">退款原因</span>
              <span class="detail-value">{{ currentItem?.return?.reason || '无' }}</span>
            </div>
          </div>

          <div class="detail-section" v-if="currentItem?.return?.type === 'return'">
            <div class="detail-label">退货收货地址</div>
            <div class="detail-value" style="margin-top: 8px;">
              {{ returnAddress || '上海市浦东新区XX路88号 临期食集仓库' }}
            </div>
          </div>

          <div class="remark-area">
            <label class="remark-label">审核备注 (可选)</label>
            <textarea
              v-model="processRemark"
              class="form-input"
              rows="3"
              placeholder="可填写拒绝理由或补充说明"
            ></textarea>
          </div>

          <div class="btn-group">
            <button class="btn-outline-full" @click="handleReject">拒绝</button>
            <button class="btn-full" @click="handleApprove">同意申请</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 确认收货抽屉 -->
    <div class="drawer-overlay" :class="{ show: confirmDrawerVisible }" @click.self="closeConfirmDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title">
            <i class="fas fa-check-double"></i> 确认收货
          </span>
          <span class="close-btn" @click="closeConfirmDrawer">&times;</span>
        </div>
        <div class="drawer-body">
          <div class="detail-section">
            <div class="detail-row">
              <span class="detail-label">订单号</span>
              <span class="detail-value">#{{ currentItem?.order?.orderNo || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">退货食品</span>
              <span class="detail-value" v-if="currentItem?.items?.length">
                {{ currentItem.items[0]?.productName }}
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">退货用户</span>
              <span class="detail-value">{{ getUserName(currentItem) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">物流公司</span>
              <span class="detail-value">{{ currentItem?.return?.shippingCompany || '暂无' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">物流单号</span>
              <span class="detail-value">{{ currentItem?.return?.shippingNo || '暂无物流信息' }}</span>
            </div>
          </div>

          <p class="confirm-tip">
            确认收到退货食品无误后，系统将自动退款给买家。
          </p>

          <button class="btn-full" @click="handleConfirmReceive">
            确认收货并退款
          </button>
        </div>
      </div>
    </div>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailDrawerVisible" title="售后详情" size="500px">
      <div v-if="currentItem" class="drawer-content">
        <div class="detail-section">
          <div class="section-title">
            <i class="fas fa-info-circle"></i> 售后信息
          </div>
          <div class="detail-row">
            <span class="detail-label">售后单号</span>
            <span class="detail-value">#{{ currentItem.return.id }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">关联订单</span>
            <span class="detail-value">#{{ currentItem.order?.orderNo || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">退款类型</span>
            <span class="detail-value">
              <span class="type-badge" :class="currentItem.return.type">
                {{ currentItem.return.type === 'refund' ? '仅退款' : '退货退款' }}
              </span>
            </span>
          </div>
          <div class="detail-row">
            <span class="detail-label">退款金额</span>
            <span class="detail-value amount">¥{{ currentItem.return.amount?.toFixed(2) || '0.00' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">申请状态</span>
            <span class="detail-value">
              <span class="status-badge" :class="getStatusClass(currentItem.return.status)">
                {{ getStatusText(currentItem.return.status) }}
              </span>
            </span>
          </div>
          <div class="detail-row">
            <span class="detail-label">申请时间</span>
            <span class="detail-value">{{ currentItem.return.createdAt }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-title">
            <i class="fas fa-comment-dots"></i> 退款原因
          </div>
          <div class="reason-content">
            {{ currentItem.return.reason || '无' }}
          </div>
        </div>

        <div class="detail-section" v-if="currentItem.return.remark">
          <div class="section-title">
            <i class="fas fa-sticky-note"></i> 商家备注
          </div>
          <div class="reason-content">
            {{ currentItem.return.remark }}
          </div>
        </div>

        <div class="detail-section" v-if="currentItem.items?.length">
          <div class="section-title">
            <i class="fas fa-box"></i> 食品清单
          </div>
          <div v-for="item in currentItem.items" :key="item.id" class="product-item">
            <div class="product-info">
              <span class="product-name">{{ item.productName }}</span>
              <span class="product-qty">x {{ item.quantity }}</span>
            </div>
            <span class="product-price">¥{{ (item.price * item.quantity).toFixed(2) }}</span>
          </div>
        </div>
      </div>
    </el-drawer>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const emit = defineEmits(['badge-cleared'])

// ========== Tab切换 ==========
const currentTab = ref('refund')

// 用时间戳判断未读：只显示"查看过之后"新产生的未读
const lastViewedRefunds = ref(0)

const switchTab = (tab) => {
  currentTab.value = tab
  if (tab === 'refund') {
    // 标记退款退货Tab为已读（记录当前时间戳）
    lastViewedRefunds.value = Date.now()
    localStorage.setItem('returns_refund_last_viewed', lastViewedRefunds.value.toString())
    loadReturns()
    loadStats()
  }
}

// ========== 退款退货相关 ==========
const loading = ref(false)
const returns = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const keyword = ref('')
const currentFilter = ref('')
const filterStatus = ref('')

const processDrawerVisible = ref(false)
const confirmDrawerVisible = ref(false)
const detailDrawerVisible = ref(false)
const currentItem = ref(null)
const processRemark = ref('')
const returnAddress = ref('')

const stats = reactive({
  pending: 0,
  returning: 0,
  todayCompleted: 0
})

const filterTabs = [
  { label: '全部申请', value: '' },
  { label: '待处理', value: 'pending' },
  { label: '仅退款', value: 'refund' },
  { label: '退货退款', value: 'return' },
  { label: '已完成', value: 'completed' }
]

const totalPages = computed(() => Math.ceil(total.value / pageSize.value))

const visiblePages = computed(() => {
  const pages = []
  const maxVisible = 5
  let start = Math.max(1, page.value - Math.floor(maxVisible / 2))
  let end = Math.min(totalPages.value, start + maxVisible - 1)
  if (end - start < maxVisible - 1) {
    start = Math.max(1, end - maxVisible + 1)
  }
  for (let i = start; i <= end; i++) {
    pages.push(i)
  }
  return pages
})

const hasNewRefunds = computed(() => {
  if (lastViewedRefunds.value === 0) return stats.pending > 0
  return false
})

// ========== 数据加载 ==========
const loadReturns = async () => {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (keyword.value) params.keyword = keyword.value
    if (currentFilter.value) params.type = currentFilter.value
    if (filterStatus.value) params.status = filterStatus.value
    const res = await request.get('/merchant/returns', { params })
    returns.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    ElMessage.error('加载售后列表失败')
  } finally {
    loading.value = false
  }
}

const loadStats = async () => {
  try {
    const [pendingRes, returningRes] = await Promise.all([
      request.get('/merchant/returns', { params: { status: 'pending', pageSize: 1 } }),
      request.get('/merchant/returns', { params: { status: 'returning', pageSize: 1 } })
    ])
    stats.pending = pendingRes.data?.total || 0
    stats.returning = returningRes.data?.total || 0
  } catch (e) { /* ignore */ }
}

const loadSettings = async () => {
  try {
    const res = await request.get('/merchant/settings')
    if (res.data) {
      returnAddress.value = [
        res.data.returnName, res.data.returnPhone, res.data.returnAddress
      ].filter(Boolean).join(' ')
    }
  } catch (e) { /* ignore */ }
}

// ========== 筛选 ==========
const handleStatusFilter = (status) => {
  filterStatus.value = filterStatus.value === status ? '' : status
  page.value = 1
  loadReturns()
}

const handleFilterChange = (value) => {
  currentFilter.value = value
  filterStatus.value = ''
  page.value = 1
  loadReturns()
}

const handleSearch = () => {
  page.value = 1
  loadReturns()
}

// ========== 分页 ==========
const handlePrevPage = () => {
  if (page.value > 1) { page.value--; loadReturns() }
}

const handleNextPage = () => {
  if (page.value < totalPages.value) { page.value++; loadReturns() }
}

const handlePageChange = (p) => {
  page.value = p
  loadReturns()
}

// ========== 工具方法 ==========
const formatTime = (time) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit'
  })
}

const getUserName = (item) => {
  if (!item) return '-'
  return item.user?.username || item.return?.userId || '-'
}

const getStatusClass = (status) => {
  const map = {
    pending: 'status-waiting',
    approved: 'status-approved',
    returning: 'status-processing',
    completed: 'status-completed',
    success: 'status-completed',
    rejected: 'status-rejected'
  }
  return map[status] || ''
}

const getStatusText = (status) => {
  const map = {
    pending: '待审核',
    approved: '已同意',
    returning: '退货中',
    completed: '已完成',
    success: '退款成功',
    rejected: '已拒绝'
  }
  return map[status] || status
}

// ========== 抽屉操作 ==========
const openProcessDrawer = (item) => {
  currentItem.value = item
  processRemark.value = ''
  processDrawerVisible.value = true
}

const closeProcessDrawer = () => {
  processDrawerVisible.value = false
  currentItem.value = null
}

const openConfirmDrawer = (item) => {
  currentItem.value = item
  confirmDrawerVisible.value = true
}

const closeConfirmDrawer = () => {
  confirmDrawerVisible.value = false
  currentItem.value = null
}

const openDetailDrawer = (item) => {
  currentItem.value = item
  detailDrawerVisible.value = true
}

// ========== 审核操作 ==========
const handleApprove = async () => {
  try {
    await request.put(`/merchant/returns/${currentItem.value.return.id}/process`, {
      status: 'approved',
      remark: processRemark.value
    })
    ElMessage.success('已同意申请')
    closeProcessDrawer()
    loadReturns()
    loadStats()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '操作失败')
  }
}

const handleReject = async () => {
  try {
    await request.put(`/merchant/returns/${currentItem.value.return.id}/process`, {
      status: 'rejected',
      remark: processRemark.value
    })
    ElMessage.success('已拒绝申请')
    closeProcessDrawer()
    loadReturns()
    loadStats()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '操作失败')
  }
}

const handleConfirmReceive = async () => {
  try {
    await request.put(`/merchant/returns/${currentItem.value.return.id}/confirm`)
    ElMessage.success('已确认收货，退款将自动处理')
    closeConfirmDrawer()
    loadReturns()
    loadStats()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '操作失败')
  }
}

onMounted(() => {
  lastViewedRefunds.value = parseInt(localStorage.getItem('returns_refund_last_viewed') || '0', 10)
  emit('badge-cleared', 'returns')
  loadReturns()
  loadStats()
  loadSettings()
})
</script>

<style scoped>
.returns-page {
  padding: 0;
  position: relative;
}

/* 背景装饰 */
.bg-deco {
  position: fixed; top: 0; left: 0; width: 100%; height: 100%;
  pointer-events: none; z-index: 0;
}
.leaf-big {
  position: absolute; top: -5%; right: -2%; width: 350px; height: 350px;
  background: radial-gradient(circle at 30% 30%, #bdd6af, #7ba07e);
  border-radius: 70% 30% 60% 40% / 40% 60% 30% 70%; opacity: 0.15; filter: blur(8px);
}
.leaf-small {
  position: absolute; bottom: 3%; left: 2%; width: 220px; height: 220px;
  background: #e6cfb3; border-radius: 40% 60% 30% 70% / 50% 40% 60% 50%;
  opacity: 0.2; filter: blur(6px); transform: rotate(25deg);
}
.vintage-line {
  position: absolute; top: 20%; left: 5%; width: 180px; height: 2px; background: #cfb595; opacity: 0.2;
  transform: rotate(-8deg);
}
.dot-group { position: absolute; bottom: 15%; right: 8%; display: flex; gap: 14px; opacity: 0.3; }
.dot { width: 10px; height: 10px; background: #b38b5e; border-radius: 50%; }
.dot:nth-child(2) { width: 18px; height: 18px; background: #95ab88; }

/* 页面内容 */
.page-content {
  position: relative; z-index: 5;
  max-width: 1300px; margin: 0 auto; padding: 0 4px;
  max-height: calc(100vh - 32px);
  overflow-y: auto;
}

.page-header {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 28px;
}
.page-title {
  font-size: 2rem; font-weight: 650; color: #1C4023;
  display: flex; align-items: center; gap: 12px;
}
.page-title i { color: #4F7A4C; }
.title-badge {
  font-size: 0.9rem; font-weight: 400; margin-left: 16px;
  background: #e6dcc8; padding: 4px 16px; border-radius: 30px; color: #5a4a30;
}

/* Tab切换 */
.tab-bar {
  display: flex; gap: 16px; margin-bottom: 24px;
  background: rgba(255, 255, 245, 0.5); backdrop-filter: blur(8px);
  border-radius: 48px; padding: 6px 12px; border: 1px solid #cdddc0;
}
.tab-item {
  flex: 1; display: flex; align-items: center; justify-content: center; gap: 8px;
  padding: 12px 24px; border-radius: 40px; font-weight: 550; color: #2C5438;
  cursor: pointer; transition: 0.2s; position: relative;
}
.tab-item:hover { background: rgba(220, 200, 170, 0.4); }
.tab-item.active {
  background: #D9B382; border-color: #b3894b; color: #1F2F1A;
  box-shadow: 0 4px 10px rgba(170, 130, 70, 0.15);
}
.tab-badge {
  position: absolute; top: -4px; right: -4px;
  background: #e74c3c; color: #fff;
  font-size: 0.7rem; padding: 2px 6px; border-radius: 20px;
  min-width: 18px; text-align: center;
}

/* 统计行 */
.stats-row {
  display: flex; gap: 16px; margin-bottom: 24px;
}
.stat-mini {
  background: rgba(255, 255, 245, 0.5); backdrop-filter: blur(8px);
  border-radius: 40px; padding: 8px 24px; border: 1px solid #cdddc0;
  display: flex; align-items: center; gap: 12px; cursor: pointer; transition: 0.2s;
}
.stat-mini:hover { background: rgba(255, 255, 245, 0.7); }
.stat-mini.active { border-color: #D9B382; background: rgba(235, 220, 180, 0.5); }
.stat-mini .num { font-weight: 700; color: #D97A3E; font-size: 1.3rem; }

/* 筛选栏 */
.filter-bar {
  display: flex; align-items: center; gap: 20px; margin-bottom: 24px;
  background: rgba(255, 255, 245, 0.5); backdrop-filter: blur(8px);
  padding: 6px 12px; border-radius: 48px; border: 1px solid #cdddc0;
}
.filter-tabs { display: flex; gap: 8px; }
.filter-tab {
  padding: 10px 22px; border-radius: 40px; font-weight: 550; color: #2C5438;
  cursor: pointer; transition: 0.2s; border: 1px solid transparent;
}
.filter-tab:hover { background: rgba(220, 200, 170, 0.4); }
.filter-tab.active {
  background: #D9B382; border-color: #b3894b; color: #1F2F1A;
  box-shadow: 0 4px 10px rgba(170, 130, 70, 0.15);
}
.search-mini {
  margin-left: auto; display: flex; align-items: center;
  background: rgba(255, 255, 255, 0.6); border-radius: 40px; padding: 4px 4px 4px 18px;
  border: 1px solid #cbd6bc;
}
.search-mini input {
  border: none; background: transparent; padding: 8px 8px; outline: none; width: 200px;
  color: #1F3A2C;
}
.search-mini input::placeholder { color: #a0b898; }
.search-mini button {
  background: #D9B382; border: none; padding: 8px 18px; border-radius: 40px; font-weight: 500;
  color: #1F3A1F; cursor: pointer; transition: 0.2s;
}
.search-mini button:hover { background: #c9a372; }

/* 列表容器 */
.returns-table-container {
  background: rgba(255, 255, 255, 0.4); backdrop-filter: blur(8px);
  border-radius: 32px; padding: 1.5rem;
  border: 1px solid rgba(170, 190, 140, 0.25);
}
.returns-table { width: 100%; border-collapse: collapse; }
.returns-table th {
  text-align: left; padding: 16px 12px; color: #2F5835; font-weight: 600;
  border-bottom: 2px solid #bed0ae; font-size: 0.9rem;
}
.returns-table td {
  padding: 18px 12px; border-bottom: 1px solid #d8e4cc; color: #1F3C20;
  vertical-align: middle;
}
.returns-table tr:hover td { background: rgba(240, 248, 230, 0.3); }

.order-id { font-weight: 600; color: #1F4A2A; }
.product-preview { font-size: 0.8rem; color: #5a7a50; }
.product-name { color: #1F3C20; }
.user-name { color: #1F3C20; font-weight: 500; }
.user-phone { font-size: 0.8rem; color: #5a7a50; }
.amount-cell { font-weight: 600; color: #B77F41; }
.time-cell { font-size: 0.9rem; color: #5a7a50; }
.reason-cell { max-width: 180px; }
.reason-text {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 0.85rem;
}

/* 标签 */
.type-badge {
  display: inline-block; padding: 4px 12px; border-radius: 30px;
  font-size: 0.75rem; font-weight: 600; background: #e6dcc8; color: #5D4A2E;
}
.status-badge {
  display: inline-block; padding: 6px 16px; border-radius: 30px;
  font-size: 0.8rem; font-weight: 500;
}
.status-waiting { background: #f3e1c2; color: #8a5e2e; }
.status-approved { background: #d9e3cf; color: #3A6B3A; }
.status-processing { background: #e3f2fd; color: #1565c0; }
.status-rejected { background: #f0d8d4; color: #a05040; }
.status-completed { background: #e0dcc8; color: #5D5D3A; }

/* 操作按钮 */
.action-btns { display: flex; gap: 8px; }
.action-btn {
  background: rgba(250, 245, 230, 0.7); border: 1px solid #bccdae; border-radius: 30px;
  padding: 6px 14px; font-size: 0.85rem; color: #2A4E2A; cursor: pointer;
  transition: 0.2s; backdrop-filter: blur(4px);
}
.action-btn:hover { background: #e4d6bd; }
.action-btn.primary { background: #D9B382; border-color: #b3894b; color: #1F3A1F; }
.action-btn.primary:hover { background: #c9a372; }
.action-btn.warning { background: #ecd5b0; color: #7a4e1e; border-color: #d4b896; }
.action-btn.warning:hover { background: #dcc8a0; }

.loading-cell, .empty-cell {
  text-align: center; padding: 40px; color: #6F8F6A;
}
.empty-cell p { margin-top: 10px; }

/* 分页 */
.pagination {
  display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px;
}
.page-item {
  width: 40px; height: 40px; display: flex; align-items: center; justify-content: center;
  border-radius: 20px; background: rgba(255, 255, 240, 0.6); border: 1px solid #b7c6a4;
  cursor: pointer; color: #2F5835; transition: 0.2s;
}
.page-item:hover { background: rgba(255, 255, 240, 0.9); }
.page-item.active { background: #D9B382; border-color: #b3894b; }
.page-item.disabled { opacity: 0.4; pointer-events: none; }

/* 抽屉 */
.drawer-overlay {
  position: fixed; top: 0; left: 0; width: 100%; height: 100%;
  background: rgba(0, 0, 0, 0.1); backdrop-filter: blur(3px);
  z-index: 100; display: none; align-items: center; justify-content: flex-end;
}
.drawer-overlay.show { display: flex; }

.drawer {
  width: 520px; max-width: 90%; height: 100vh;
  background: rgba(255, 255, 250, 0.98); backdrop-filter: blur(20px);
  box-shadow: -10px 0 30px rgba(30, 50, 10, 0.1); border-left: 1px solid #d4dec4;
  padding: 28px 24px; overflow-y: auto; display: flex; flex-direction: column;
}
.drawer-header {
  display: flex; justify-content: space-between; margin-bottom: 20px;
}
.drawer-title { font-size: 1.5rem; font-weight: 650; color: #1B4721; }
.close-btn { font-size: 1.8rem; cursor: pointer; color: #5F7E55; }
.drawer-body { flex: 1; display: flex; flex-direction: column; }

.detail-section {
  background: rgba(255, 255, 250, 0.5); border-radius: 24px; padding: 18px; margin-bottom: 20px;
  border: 1px solid #d4e0c4;
}
.section-title {
  font-weight: 600; margin-bottom: 14px; color: #2F5835;
  display: flex; align-items: center; gap: 8px;
}
.section-title i { color: #5F8B4C; }
.detail-row { display: flex; margin-bottom: 12px; }
.detail-label { width: 100px; color: #476A47; font-weight: 500; }
.detail-value { flex: 1; color: #1D3822; }
.detail-value.amount { font-weight: 600; color: #B77F41; }
.reason-content {
  background: rgba(255, 255, 250, 0.6); border-radius: 16px;
  padding: 14px; color: #2C5238; line-height: 1.6;
}
.product-item { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px dashed #b7caa8; }
.product-item:last-of-type { border-bottom: none; }
.product-info { display: flex; gap: 8px; }
.product-name { color: #1D3822; }
.product-qty { color: #6F8F6A; }
.product-price { font-weight: 500; color: #B77F41; }

.remark-area { margin-top: 16px; }
.remark-label { font-weight: 500; color: #2E5432; display: block; margin-bottom: 8px; }
textarea.form-input {
  border-radius: 24px; resize: vertical; padding: 14px 18px;
  background: rgba(255, 255, 250, 0.8); border: 1.5px solid #b6caa8; width: 100%; outline: none;
}
textarea.form-input:focus { border-color: #D9B382; }

.form-group { margin-bottom: 20px; }
.form-label { font-weight: 500; color: #2E5432; display: block; margin-bottom: 8px; }
.form-input {
  width: 100%; padding: 14px 18px;
  background: rgba(255, 255, 250, 0.8);
  border: 1.5px solid #b6caa8; border-radius: 30px;
  font-size: 1rem; outline: none; transition: 0.2s;
  color: #1F3A2C;
}
.form-input:focus { border-color: #D9B382; }
.form-input::placeholder { color: #a0b898; }

.btn-full {
  background: #5F8B4C; border: none; padding: 16px; border-radius: 48px; font-weight: 600;
  color: white; cursor: pointer; width: 100%; border: 1px solid #a2bf91;
  transition: 0.2s;
}
.btn-full:hover { background: #4f7a3e; }
.btn-group { display: flex; gap: 12px; margin-top: 16px; }
.btn-outline-full {
  background: transparent; border: 1.5px solid #b1c2a3; border-radius: 48px;
  padding: 14px; color: #3d6239; font-weight: 500; cursor: pointer; flex: 1;
  transition: 0.2s;
}
.btn-outline-full:hover { background: rgba(200, 220, 180, 0.2); }
.confirm-tip { color: #6F8E6A; margin: 16px 0; line-height: 1.6; }

/* Element Plus 覆盖 */
:deep(.el-drawer__header) {
  border-bottom: 1px solid #d4e0c4; margin-bottom: 0; padding: 20px 24px;
}
:deep(.el-drawer__title) { color: #1B4721; font-size: 1.4rem; font-weight: 650; }
:deep(.el-drawer__body) { padding: 20px 24px; }

.drawer-content { padding: 0 4px; }

@media (max-width: 768px) {
  .filter-bar { flex-wrap: wrap; }
  .filter-tabs { flex-wrap: wrap; }
  .search-mini { width: 100%; margin-left: 0; margin-top: 8px; }
  .stats-row { flex-wrap: wrap; }
}
</style>
