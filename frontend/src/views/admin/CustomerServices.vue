<template>
  <div class="cs-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
    </div>

    <div class="page-content">
      <!-- 顶部栏 -->
      <header class="page-header">
        <div class="page-title">
          <i class="fas fa-headset"></i> 客服管理
          <span class="total-badge">共 {{ total }} 人</span>
        </div>
      </header>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <div class="filter-tabs">
          <span
            v-for="tab in filterTabs"
            :key="tab.value"
            class="filter-tab"
            :class="{ active: filterStatus === tab.value }"
            @click="handleFilterChange(tab.value)"
          >{{ tab.label }}</span>
        </div>
        <div style="flex:1;"></div>
        <div class="search-box">
          <i class="fas fa-search" style="color:#7A9A70;"></i>
          <input v-model="keyword" type="text" placeholder="搜索工号/姓名/手机号" @keyup.enter="loadCustomerServices" />
          <button @click="loadCustomerServices">搜索</button>
        </div>
      </div>

      <!-- 客服列表 -->
      <div class="table-container">
        <table>
          <thead>
            <tr>
              <th>工号</th>
              <th>姓名</th>
              <th>联系电话</th>
              <th>服务商家</th>
              <th>状态</th>
              <th>注册时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="customerServices.length === 0">
              <td colspan="7" class="empty-cell">暂无客服记录</td>
            </tr>
            <tr v-for="cs in customerServices" :key="cs.id">
              <td>{{ cs.csNumber || ('CS' + String(cs.id).padStart(5, '0')) }}</td>
              <td>
                <div class="cs-cell">
                  <div class="cs-avatar"><i class="fas fa-user-headset"></i></div>
                  <span>{{ cs.realName || cs.username }}</span>
                </div>
              </td>
              <td>{{ cs.phone || '-' }}</td>
              <td>{{ cs.merchantName || '-' }}</td>
              <td>
                <span class="status-badge" :class="getStatusClass(cs.status)">
                  {{ cs.status === 1 ? '启用' : '禁用' }}
                </span>
              </td>
              <td>{{ cs.createdAt || '-' }}</td>
              <td class="action-btns">
                <span v-if="cs.status === 1" class="action-btn" @click="handleToggleStatus(cs)">禁用</span>
                <span v-else class="action-btn" style="color: #67c23a;" @click="handleToggleStatus(cs)">启用</span>
                <span class="action-btn primary" @click="openDetailDrawer(cs)">详情</span>
              </td>
            </tr>
          </tbody>
        </table>

        <div class="pagination" v-if="totalPages > 1">
          <div class="page-item" :class="{ disabled: page <= 1 }" @click="changePage(-1)">
            <i class="fas fa-chevron-left"></i>
          </div>
          <template v-for="p in totalPages" :key="p">
            <div v-if="p <= 5 || p > totalPages - 3 || Math.abs(p - page) <= 1" class="page-item" :class="{ active: page === p }" @click="goToPage(p)">{{ p }}</div>
            <span v-else-if="p === 6 && page > 7" class="page-ellipsis">...</span>
          </template>
          <div class="page-item" :class="{ disabled: page >= totalPages }" @click="changePage(1)">
            <i class="fas fa-chevron-right"></i>
          </div>
        </div>
      </div>
    </div>

    <!-- 详情抽屉 -->
    <div class="drawer-overlay" v-if="detailDrawerVisible" @click.self="closeDetailDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title"><i class="fas fa-user-headset"></i> 客服详情</span>
          <span class="close-btn" @click="closeDetailDrawer">&times;</span>
        </div>
        <div v-if="currentCs" class="drawer-content">
          <!-- 基本信息 -->
          <div class="detail-section">
            <div class="section-title"><i class="fas fa-id-card"></i> 基本信息</div>
            <div class="detail-row">
              <span class="detail-label">工号</span>
              <span class="detail-value">{{ currentCs.csNumber || ('CS' + String(currentCs.id).padStart(5, '0')) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">姓名</span>
              <span class="detail-value">{{ currentCs.realName || currentCs.username }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">手机号</span>
              <span class="detail-value">{{ currentCs.phone || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">邮箱</span>
              <span class="detail-value">{{ currentCs.email || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">入职日期</span>
              <span class="detail-value">{{ currentCs.createdAt || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">状态</span>
              <span class="detail-value">
                <span class="status-badge" :class="getStatusClass(currentCs.status)">
                  {{ currentCs.status === 1 ? '启用' : '禁用' }}
                </span>
              </span>
            </div>
          </div>

          <!-- 服务信息 -->
          <div class="detail-section">
            <div class="section-title"><i class="fas fa-store"></i> 服务信息</div>
            <div class="detail-row">
              <span class="detail-label">服务商家</span>
              <span class="detail-value">{{ currentCs.merchantName || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">工作经验</span>
              <span class="detail-value">{{ currentCs.experience || '暂无' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">擅长领域</span>
              <div class="detail-value">
                <div class="skill-tags">
                  <span v-if="currentCs.skills && currentCs.skills.length > 0" v-for="skill in currentCs.skills" :key="skill" class="skill-tag">{{ skill }}</span>
                  <span v-else class="skill-tag">暂无</span>
                </div>
              </div>
            </div>
          </div>

          <!-- 服务统计 -->
          <div class="detail-section">
            <div class="section-title"><i class="fas fa-chart-bar"></i> 服务统计</div>
            <div class="detail-row">
              <span class="detail-label">总会话数</span>
              <span class="detail-value">{{ currentCs.totalSessions || 0 }} 次</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">满意度</span>
              <span class="detail-value">{{ currentCs.satisfaction || '0%' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">平均响应</span>
              <span class="detail-value">{{ currentCs.avgResponse || '-' }}</span>
            </div>
          </div>

          <!-- 操作按钮 -->
          <div class="action-buttons" v-if="currentCs">
            <template v-if="currentCs.status === 1">
              <button class="btn-action secondary" style="flex:1;" @click="handleToggleStatus(currentCs)">
                <i class="fas fa-ban"></i> 禁用客服
              </button>
            </template>
            <template v-else>
              <button class="btn-action" style="flex:1;" @click="handleToggleStatus(currentCs)">
                <i class="fas fa-check"></i> 启用客服
              </button>
            </template>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const customerServices = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const filterStatus = ref('')
const keyword = ref('')
const detailDrawerVisible = ref(false)
const currentCs = ref(null)

const filterTabs = [
  { label: '全部客服', value: '' },
  { label: '启用', value: '1' },
  { label: '禁用', value: '0' }
]

const totalPages = computed(() => Math.ceil(total.value / pageSize.value) || 1)

const getStatusClass = (status) => {
  return status === 1 ? 'status-active' : 'status-disabled'
}

const loadCustomerServices = async () => {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (filterStatus.value) params.status = filterStatus.value
    if (keyword.value) params.keyword = keyword.value
    const res = await request.get('/admin/customer-services', params)
    customerServices.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

const handleFilterChange = (status) => {
  filterStatus.value = status
  page.value = 1
  loadCustomerServices()
}

const changePage = (delta) => {
  const newPage = page.value + delta
  if (newPage >= 1 && newPage <= totalPages.value) {
    page.value = newPage
    loadCustomerServices()
  }
}

const goToPage = (p) => {
  if (p !== page.value) {
    page.value = p
    loadCustomerServices()
  }
}

const openDetailDrawer = (cs) => {
  currentCs.value = cs
  detailDrawerVisible.value = true
}

const closeDetailDrawer = () => {
  detailDrawerVisible.value = false
  currentCs.value = null
}

const handleToggleStatus = async (cs) => {
  const action = cs.status === 1 ? '禁用' : '启用'
  const newStatus = cs.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(`确定${action}该客服吗？`, '操作确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: action === '禁用' ? 'warning' : 'success'
    })
    await request.put(`/admin/customer-services/${cs.id}/status`, { status: newStatus })
    ElMessage.success(`已${action}`)
    closeDetailDrawer()
    loadCustomerServices()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

onMounted(() => {
  loadCustomerServices()
})
</script>

<style scoped>
.cs-page {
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

.total-badge {
  font-size: 0.9rem;
  background: #e6dcc8;
  padding: 4px 16px;
  border-radius: 30px;
  font-weight: 500;
  color: #6a5a3a;
}

/* 筛选栏 */
.filter-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
  background: rgba(255, 255, 245, 0.5);
  backdrop-filter: blur(8px);
  padding: 6px 12px;
  border-radius: 48px;
  border: 1px solid #cdddc0;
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
  width: 240px;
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
  min-width: 800px;
}

thead tr {
  display: flex;
}

th {
  text-align: left;
  padding: 12px 8px;
  color: #2F5835;
  border-bottom: 2px solid #bed0ae;
  font-weight: 600;
  font-size: 0.85rem;
  white-space: nowrap;
  flex: 1;
}

td {
  padding: 12px 8px;
  color: #1F3C20;
  vertical-align: middle;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  border-bottom: none;
  flex: 1;
}

tbody tr {
  display: flex;
  position: relative;
}

tbody tr::after {
  content: '';
  position: absolute;
  left: 0;
  bottom: 0;
  width: 100%;
  height: 1px;
  background: #d8e4cc;
}

.empty-cell {
  text-align: center;
  padding: 40px;
  color: #7a9a6a;
}

.cs-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cs-avatar {
  width: 40px;
  height: 40px;
  background: #c4d6b8;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #2B542B;
}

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

.action-btns {
  display: flex;
  gap: 6px;
  flex-wrap: nowrap;
}

.action-btn {
  background: rgba(250, 245, 230, 0.7);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 4px 10px;
  font-size: 0.75rem;
  color: #2A4E2A;
  cursor: pointer;
  white-space: nowrap;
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

.page-ellipsis {
  color: #6F8E6A;
  padding: 0 8px;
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
  width: 520px;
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

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
}

.skill-tag {
  background: #e0dcc8;
  padding: 4px 14px;
  border-radius: 30px;
  font-size: 0.8rem;
  color: #5D5D3A;
}

.action-buttons {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.btn-action {
  padding: 14px;
  border-radius: 48px;
  font-weight: 600;
  cursor: pointer;
  font-size: 1rem;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: 0.2s;
  border: none;
}

.btn-action:not(.secondary) {
  background: #5F8B4C;
  color: white;
}

.btn-action:not(.secondary):hover {
  background: #4a7a3c;
}

.btn-action.secondary {
  background: transparent;
  border: 1.5px solid #b1c2a3;
  color: #3d6239;
}

.btn-action.secondary:hover {
  background: rgba(200, 210, 170, 0.2);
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
