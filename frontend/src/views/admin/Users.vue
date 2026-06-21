<template>
  <div class="users-page">
    <!-- 顶部栏 -->
    <header class="top-bar">
      <div class="page-title">
        <i class="fas fa-users" style="margin-right: 12px; color:#4F7A4C;"></i>用户管理
        <span class="total-badge">共 {{ total }} 人</span>
      </div>
    </header>

    <!-- 筛选工具栏 -->
    <div class="filter-bar">
      <div class="filter-tabs">
        <span
          v-for="tab in filterTabs"
          :key="tab.value"
          class="filter-tab"
          :class="{ active: filterStatus === tab.value }"
          @click="handleFilterChange(tab.value)"
        >
          {{ tab.label }}
        </span>
      </div>
      <div style="flex:1;"></div>
      <div class="search-box">
        <i class="fas fa-search" style="color: #7a9a6a;"></i>
        <input v-model="keyword" type="text" placeholder="搜索用户名/手机号" @keyup.enter="loadUsers" />
        <button @click="loadUsers">搜索</button>
      </div>
    </div>

    <!-- 用户列表 -->
    <div class="table-card">
      <el-table :data="users" v-loading="loading" style="width: 100%" :header-cell-style="{ background: '#f5f0e8', color: '#5a4a2a', fontWeight: '600' }">
        <el-table-column label="用户信息" min-width="200">
          <template #default="{ row }">
            <div class="user-cell">
              <div class="user-avatar">
                <i class="fas fa-user"></i>
              </div>
              <div class="user-info">
                <div class="user-name">{{ row.nickname || row.username || '未设置昵称' }}</div>
                <div class="user-id">ID: {{ row.id }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="email" label="邮箱" width="180" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="注册时间" width="160" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="status-badge" :class="row.status === 1 ? 'status-active' : 'status-disabled'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 1" class="action-btn" @click="handleDisable(row)">
              <i class="fas fa-ban"></i> 禁用
            </span>
            <span v-else class="action-btn" style="color: #67c23a;" @click="handleEnable(row)">
              <i class="fas fa-check"></i> 启用
            </span>
            <span class="action-btn primary" @click="openDetailDrawer(row)">
              <i class="fas fa-eye"></i> 详情
            </span>
            <span class="action-btn" style="color: #f56c6c;" @click="handleDelete(row)">
              <i class="fas fa-trash"></i>
            </span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadUsers"
        @current-change="loadUsers"
        style="margin-top: 20px; justify-content: center;"
      />
    </div>

    <!-- 用户详情抽屉 -->
    <el-drawer v-model="detailDrawerVisible" title="" :size="480" direction="rtl">
      <template #title>
        <div class="drawer-title">
          <i class="fas fa-user-circle"></i> 用户详情
        </div>
      </template>
      <div v-if="currentUser" class="drawer-content">
        <!-- 基本信息 -->
        <div class="detail-section">
          <div class="section-header">
            <i class="fas fa-id-card"></i> 基本信息
          </div>
          <div class="detail-row">
            <span class="detail-label">用户名</span>
            <span class="detail-value">{{ currentUser.nickname || currentUser.username || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">账号</span>
            <span class="detail-value">{{ currentUser.username || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">手机号</span>
            <span class="detail-value">{{ currentUser.phone || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">邮箱</span>
            <span class="detail-value">{{ currentUser.email || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">注册日期</span>
            <span class="detail-value">{{ formatDate(currentUser.createdAt) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">账户状态</span>
            <span class="status-badge" :class="currentUser.status === 1 ? 'status-active' : 'status-disabled'">
              {{ currentUser.status === 1 ? '启用' : '禁用' }}
            </span>
          </div>
        </div>

        <!-- 消费统计 -->
        <div class="detail-section">
          <div class="section-header">
            <i class="fas fa-chart-bar"></i> 消费统计
          </div>
          <div class="stats-grid">
            <div class="stat-item">
              <div class="stat-value">{{ userStats.orderCount || 0 }}</div>
              <div class="stat-label">累计订单</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">¥{{ userStats.totalSpent || 0 }}</div>
              <div class="stat-label">消费总额</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">¥{{ userStats.avgOrder || 0 }}</div>
              <div class="stat-label">平均客单</div>
            </div>
          </div>
        </div>

        <!-- 最近订单 -->
        <div class="detail-section">
          <div class="section-header">
            <i class="fas fa-shopping-bag"></i> 最近订单
          </div>
          <div v-if="userOrders.length === 0" class="empty-tip">
            暂无订单记录
          </div>
          <div v-else class="order-list">
            <div v-for="order in userOrders" :key="order.id" class="order-item">
              <div class="order-info">
                <div class="order-id">{{ order.orderNo }}</div>
                <div class="order-date">{{ formatDate(order.createdAt) }}</div>
              </div>
              <div class="order-right">
                <div class="order-amount">¥{{ order.totalAmount || 0 }}</div>
                <span class="order-status-badge" :class="getOrderStatusClass(order.status)">
                  {{ getOrderStatusText(order.status) }}
                </span>
              </div>
            </div>
          </div>
          <div v-if="userOrders.length > 0" class="view-more" @click="$router.push('/admin/orders')">
            查看全部订单 <i class="fas fa-arrow-right"></i>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const users = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const keyword = ref('')
const filterStatus = ref('')
const detailDrawerVisible = ref(false)
const currentUser = ref(null)
const userStats = ref({})
const userOrders = ref([])

const filterTabs = [
  { label: '全部用户', value: '' },
  { label: '启用', value: '1' },
  { label: '禁用', value: '0' }
]

const formatDate = (date) => {
  if (!date) return '-'
  const d = new Date(date)
  return d.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
}

const getOrderStatusClass = (status) => {
  const map = {
    pending: 'status-pending',
    paid: 'status-paid',
    shipped: 'status-shipped',
    completed: 'status-completed',
    cancelled: 'status-cancelled'
  }
  return map[status] || 'status-pending'
}

const getOrderStatusText = (status) => {
  const map = {
    pending: '待付款',
    paid: '已付款',
    shipped: '待收货',
    completed: '已完成',
    cancelled: '已取消'
  }
  return map[status] || status
}

const loadUsers = async () => {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (keyword.value) params.keyword = keyword.value
    if (filterStatus.value) params.status = filterStatus.value
    const res = await request.get('/admin/users', params)
    users.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

const handleFilterChange = (status) => {
  filterStatus.value = status
  page.value = 1
  loadUsers()
}

const openDetailDrawer = async (user) => {
  currentUser.value = user
  detailDrawerVisible.value = true
  await loadUserStats(user.id)
  await loadUserOrders(user.id)
}

const loadUserStats = async (userId) => {
  try {
    const res = await request.get(`/admin/users/${userId}/stats`)
    userStats.value = res.data || {}
  } catch (e) {
    userStats.value = { orderCount: 0, totalSpent: 0, avgOrder: 0 }
  }
}

const loadUserOrders = async (userId) => {
  try {
    const res = await request.get(`/admin/users/${userId}/orders`)
    userOrders.value = res.data?.records || []
  } catch (e) {
    userOrders.value = []
  }
}

const handleDisable = async (user) => {
  try {
    await ElMessageBox.confirm('确定禁用该用户吗？禁用后用户将无法登录。', '操作确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await request.put(`/admin/users/${user.id}/status`, { status: 0 })
    ElMessage.success('已禁用')
    loadUsers()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const handleEnable = async (user) => {
  try {
    await ElMessageBox.confirm('确定启用该用户吗？', '操作确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'success'
    })
    await request.put(`/admin/users/${user.id}/status`, { status: 1 })
    ElMessage.success('已启用')
    loadUsers()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const handleDelete = async (user) => {
  try {
    await ElMessageBox.confirm('确定删除该用户吗？此操作不可恢复！', '危险操作', {
      confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'error'
    })
    await request.delete(`/admin/users/${user.id}`)
    ElMessage.success('已删除')
    loadUsers()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

onMounted(() => {
  loadUsers()
})
</script>

<style scoped>
.users-page {
  padding: 0;
}

/* 顶部栏 */
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255,255,255,0.45);
  backdrop-filter: blur(10px);
  padding: 14px 28px;
  border-radius: 48px;
  margin-bottom: 20px;
  border: 1px solid rgba(170,190,140,0.3);
  box-shadow: 0 8px 16px -8px rgba(30,50,20,0.06);
}

.page-title {
  font-size: 1.6rem;
  font-weight: 650;
  color: #1C4023;
  letter-spacing: -0.5px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.total-badge {
  font-size: 0.85rem;
  background: #e6dcc8;
  padding: 4px 16px;
  border-radius: 30px;
  font-weight: 500;
  color: #6a5a3a;
}

/* 筛选工具栏 */
.filter-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
  background: rgba(255,255,255,0.5);
  backdrop-filter: blur(8px);
  padding: 6px 12px;
  border-radius: 48px;
  border: 1px solid rgba(200,210,170,0.4);
}

.filter-tabs {
  display: flex;
  gap: 8px;
}

.filter-tab {
  padding: 10px 22px;
  border-radius: 40px;
  font-weight: 550;
  color: #2C5438;
  cursor: pointer;
  border: 1px solid transparent;
  transition: 0.2s;
  font-size: 0.9rem;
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
  background: rgba(255,255,255,0.7);
  border-radius: 40px;
  padding: 4px 4px 4px 16px;
  border: 1px solid rgba(180,200,160,0.4);
}

.search-box input {
  border: none;
  background: transparent;
  padding: 10px 8px;
  outline: none;
  width: 180px;
  color: #1F3C20;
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
  font-size: 0.9rem;
  transition: 0.2s;
}

.search-box button:hover {
  background: #c9a372;
}

/* 表格卡片 */
.table-card {
  background: rgba(255,255,255,0.45);
  backdrop-filter: blur(8px);
  border-radius: 28px;
  padding: 20px;
  border: 1px solid rgba(170,190,140,0.25);
}

:deep(.el-table) {
  --el-table-border-color: rgba(200, 210, 170, 0.3);
  border-radius: 16px;
  overflow: hidden;
}

:deep(.el-table th.el-table__cell) {
  background: #f5f0e8 !important;
  font-weight: 600;
  color: #5a4a2a;
}

:deep(.el-table tr) {
  background: rgba(255,255,255,0.5);
}

:deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
  background: rgba(245, 240, 230, 0.5);
}

:deep(.el-table td.el-table__cell) {
  border-bottom: 1px solid rgba(200, 210, 170, 0.2);
}

/* 用户信息单元格 */
.user-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-avatar {
  width: 42px;
  height: 42px;
  background: #c4d6b8;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #2B542B;
  font-size: 1rem;
}

.user-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.user-name {
  font-weight: 600;
  color: #1F3C20;
}

.user-id {
  font-size: 0.8rem;
  color: #7a9a6a;
}

/* 状态标签 */
.status-badge {
  display: inline-block;
  padding: 4px 14px;
  border-radius: 30px;
  font-size: 0.8rem;
  font-weight: 500;
}

.status-active {
  background: #d9e3cf;
  color: #3A6B3A;
}

.status-disabled {
  background: #f0d8d4;
  color: #a05040;
}

/* 操作按钮 */
.action-btn {
  background: rgba(250,245,230,0.7);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 6px 12px;
  font-size: 0.8rem;
  color: #2A4E2A;
  cursor: pointer;
  margin-right: 6px;
  transition: 0.2s;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.action-btn:hover {
  background: #e6dcc8;
}

.action-btn.primary {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F3A1F;
}

.action-btn.primary:hover {
  background: #c9a372;
}

/* 抽屉样式 */
.drawer-title {
  font-size: 1.3rem;
  font-weight: 650;
  color: #1B4721;
  display: flex;
  align-items: center;
  gap: 10px;
}

.drawer-content {
  padding: 0 4px;
}

.detail-section {
  background: rgba(255,255,250,0.6);
  border-radius: 24px;
  padding: 18px;
  margin-bottom: 16px;
  border: 1px solid rgba(200,210,170,0.3);
}

.section-header {
  font-weight: 600;
  color: #3A5A30;
  margin-bottom: 14px;
  font-size: 1rem;
  display: flex;
  align-items: center;
  gap: 8px;
}

.section-header i {
  color: #5F8B4C;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px dashed rgba(200,210,170,0.3);
}

.detail-row:last-child {
  border-bottom: none;
}

.detail-label {
  color: #6a7a5a;
  font-size: 0.9rem;
}

.detail-value {
  color: #1F3C20;
  font-weight: 500;
  font-size: 0.9rem;
}

/* 消费统计 */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.stat-item {
  background: rgba(245, 240, 230, 0.5);
  border-radius: 16px;
  padding: 14px;
  text-align: center;
}

.stat-value {
  font-size: 1.4rem;
  font-weight: 700;
  color: #1F3C20;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 0.8rem;
  color: #6a7a5a;
}

/* 订单列表 */
.order-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.order-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  background: rgba(255,255,250,0.5);
  border-radius: 12px;
  margin-bottom: 8px;
}

.order-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.order-id {
  font-weight: 600;
  color: #1F3C20;
  font-size: 0.9rem;
}

.order-date {
  font-size: 0.8rem;
  color: #7a9a6a;
}

.order-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.order-amount {
  font-weight: 600;
  color: #1F3C20;
}

.order-status-badge {
  padding: 3px 10px;
  border-radius: 30px;
  font-size: 0.75rem;
  background: #e6dcc8;
  color: #5D4A2E;
}

.status-pending { background: #f3e1c2; color: #8a5e2e; }
.status-paid { background: #d9e3cf; color: #3A6B3A; }
.status-shipped { background: #dce8f3; color: #2a4a6a; }
.status-completed { background: #d9e3cf; color: #3A6B3A; }
.status-cancelled { background: #f0d8d4; color: #a05040; }

.empty-tip {
  text-align: center;
  padding: 24px;
  color: #7a9a6a;
  font-size: 0.9rem;
}

.view-more {
  text-align: right;
  margin-top: 12px;
  color: #A67B44;
  cursor: pointer;
  font-size: 0.9rem;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 6px;
}

.view-more:hover {
  color: #8a6034;
  text-decoration: underline;
}

/* 响应式 */
@media (max-width: 768px) {
  .filter-bar {
    flex-direction: column;
    gap: 12px;
    padding: 12px;
    border-radius: 24px;
  }
  .filter-tabs {
    flex-wrap: wrap;
    justify-content: center;
  }
  .search-box {
    width: 100%;
  }
  .search-box input {
    width: 100%;
  }
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
