<template>
  <div class="merchants-page">
    <!-- 顶部栏 -->
    <header class="top-bar">
      <div class="page-title">
        <i class="fas fa-store" style="margin-right: 12px; color:#4F7A4C;"></i>商家管理
        <span class="total-badge">共 {{ total }} 家</span>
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
        <input v-model="keyword" type="text" placeholder="店铺名称/账号搜索" @keyup.enter="loadMerchants" />
        <button @click="loadMerchants">搜索</button>
      </div>
    </div>

    <!-- 商家列表 -->
    <div class="table-card">
      <el-table :data="merchants" v-loading="loading" style="width: 100%" :header-cell-style="{ background: '#f5f0e8', color: '#5a4a2a', fontWeight: '600' }">
        <el-table-column label="店铺信息" min-width="220">
          <template #default="{ row }">
            <div class="merchant-cell">
              <div class="shop-icon">
                <i class="fas fa-store"></i>
              </div>
              <div class="shop-info">
                <div class="shop-name">{{ row.shopName || '未命名店铺' }}</div>
                <div class="shop-id">ID: {{ row.id }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="账号" width="120" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column prop="createdAt" label="入驻时间" width="160" />
        <el-table-column label="营业状态" width="100">
          <template #default="{ row }">
            <span class="status-badge" :class="row.status === 'active' ? 'status-active' : 'status-disabled'">
              {{ row.status === 'active' ? '营业中' : '已歇业' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'active'" class="action-btn" @click="handleDisable(row)">禁用</span>
            <span v-else class="action-btn" style="color: #67c23a;" @click="handleEnable(row)">启用</span>
            <span class="action-btn" @click="openDetailDrawer(row)">详情</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadMerchants"
        @current-change="loadMerchants"
        style="margin-top: 20px; justify-content: center;"
      />
    </div>

    <!-- 审核抽屉 -->
    <el-drawer v-model="auditDrawerVisible" title="" :size="420" direction="rtl">
      <template #title>
        <div class="drawer-title">
          <i class="fas fa-clipboard-check"></i> 商家入驻审核
        </div>
      </template>
      <div v-if="currentMerchant" class="drawer-content">
        <div class="detail-section">
          <div class="shop-header">
            <div class="shop-icon-lg"><i class="fas fa-store"></i></div>
            <div>
              <div class="shop-name-lg">{{ currentMerchant.shopName || '未命名店铺' }}</div>
              <div class="shop-id">ID: {{ currentMerchant.id }}</div>
            </div>
          </div>
        </div>

        <div class="detail-section">
          <div class="detail-title">基本信息</div>
          <div class="detail-row">
            <span class="detail-label">账号</span>
            <span class="detail-value">{{ currentMerchant.username || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">联系电话</span>
            <span class="detail-value">{{ currentMerchant.phone || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">邮箱</span>
            <span class="detail-value">{{ currentMerchant.email || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">店铺地址</span>
            <span class="detail-value">{{ currentMerchant.address || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">营业时间</span>
            <span class="detail-value">{{ currentMerchant.businessHours || '-' }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="detail-title">资质文件</div>
          <div class="detail-row">
            <span class="detail-label">营业执照</span>
            <span v-if="currentMerchant.licenseImage" class="detail-link" @click="previewImage(currentMerchant.licenseImage)">
              <i class="fas fa-image"></i> 查看
            </span>
            <span v-else class="detail-value">-</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">食品许可证</span>
            <span v-if="currentMerchant.foodPermitImage" class="detail-link" @click="previewImage(currentMerchant.foodPermitImage)">
              <i class="fas fa-image"></i> 查看
            </span>
            <span v-else class="detail-value">-</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">法人姓名</span>
            <span class="detail-value">{{ currentMerchant.legalName || '-' }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="detail-title">店铺描述</div>
          <div class="detail-desc">{{ currentMerchant.description || '暂无描述' }}</div>
        </div>

        <div class="action-buttons" v-if="currentMerchant.approvalStatus === 'pending'">
          <button class="btn-approve" @click="handleApprove(currentMerchant)">
            <i class="fas fa-check"></i> 通过审核
          </button>
          <button class="btn-reject" @click="handleReject(currentMerchant)">
            <i class="fas fa-times"></i> 拒绝
          </button>
        </div>
      </div>
    </el-drawer>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailDrawerVisible" title="" :size="420" direction="rtl">
      <template #title>
        <div class="drawer-title">
          <i class="fas fa-store"></i> 商家详情
        </div>
      </template>
      <div v-if="currentMerchant" class="drawer-content">
        <div class="detail-section">
          <div class="shop-header">
            <div class="shop-icon-lg">
              <i class="fas fa-store"></i>
            </div>
            <div>
              <div class="shop-name-lg">{{ currentMerchant.shopName || '未命名店铺' }}</div>
              <div class="shop-id">ID: {{ currentMerchant.id }}</div>
            </div>
          </div>
          <div class="status-row">
            <span class="status-badge" :class="getStatusClass(currentMerchant.approvalStatus)">
              {{ getStatusText(currentMerchant.approvalStatus) }}
            </span>
            <span class="status-badge" :class="currentMerchant.status === 'active' ? 'status-active' : 'status-disabled'">
              {{ currentMerchant.status === 'active' ? '营业中' : '已歇业' }}
            </span>
          </div>
        </div>

        <div class="detail-section">
          <div class="detail-title">基本信息</div>
          <div class="detail-row">
            <span class="detail-label">账号</span>
            <span class="detail-value">{{ currentMerchant.username || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">联系电话</span>
            <span class="detail-value">{{ currentMerchant.phone || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">邮箱</span>
            <span class="detail-value">{{ currentMerchant.email || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">店铺地址</span>
            <span class="detail-value">{{ currentMerchant.address || '-' }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">营业时间</span>
            <span class="detail-value">{{ currentMerchant.businessHours || '-' }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="detail-title">资质文件</div>
          <div class="detail-row">
            <span class="detail-label">营业执照</span>
            <span v-if="currentMerchant.licenseImage" class="detail-link" @click="previewImage(currentMerchant.licenseImage)">
              <i class="fas fa-image"></i> 查看
            </span>
            <span v-else class="detail-value">-</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">食品许可证</span>
            <span v-if="currentMerchant.foodPermitImage" class="detail-link" @click="previewImage(currentMerchant.foodPermitImage)">
              <i class="fas fa-image"></i> 查看
            </span>
            <span v-else class="detail-value">-</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">法人姓名</span>
            <span class="detail-value">{{ currentMerchant.legalName || '-' }}</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="detail-title">店铺描述</div>
          <div class="detail-desc">{{ currentMerchant.description || '暂无描述' }}</div>
        </div>

        <div class="action-buttons">
          <template v-if="currentMerchant.status === 'active'">
            <button class="btn-reject" style="flex:1;" @click="handleDisable(currentMerchant)">
              <i class="fas fa-ban"></i> 禁用商家
            </button>
          </template>
          <template v-else>
            <button class="btn-approve" style="flex:1;" @click="handleEnable(currentMerchant)">
              <i class="fas fa-check"></i> 启用商家
            </button>
          </template>
        </div>
      </div>
    </el-drawer>

    <!-- 图片预览 -->
    <el-image-viewer v-if="previewVisible" :url-list="[previewUrl]" @close="previewVisible = false" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const merchants = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const filterStatus = ref('')
const keyword = ref('')
const auditDrawerVisible = ref(false)
const detailDrawerVisible = ref(false)
const currentMerchant = ref(null)
const previewVisible = ref(false)
const previewUrl = ref('')

const filterTabs = [
  { label: '全部商家', value: '' },
  { label: '营业中', value: 'active' },
  { label: '已歇业', value: 'disabled' }
]

const getStatusClass = (status) => {
  const map = {
    pending: 'status-pending',
    approved: 'status-active',
    rejected: 'status-disabled'
  }
  return map[status] || 'status-pending'
}

const getStatusText = (status) => {
  const map = {
    pending: '待审核',
    approved: '已通过',
    rejected: '已拒绝'
  }
  return map[status] || status
}

const loadMerchants = async () => {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (filterStatus.value) params.businessStatus = filterStatus.value
    if (keyword.value) params.keyword = keyword.value
    const res = await request.get('/admin/merchants', params)
    merchants.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

const handleFilterChange = (status) => {
  filterStatus.value = status
  page.value = 1
  loadMerchants()
}

const openAuditDrawer = (merchant) => {
  currentMerchant.value = merchant
  auditDrawerVisible.value = true
}

const openDetailDrawer = (merchant) => {
  currentMerchant.value = merchant
  detailDrawerVisible.value = true
}

const previewImage = (url) => {
  previewUrl.value = url
  previewVisible.value = true
}

const handleApprove = async (merchant) => {
  try {
    await ElMessageBox.confirm('确定通过该商家入驻申请吗？', '审核确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'success'
    })
    await request.put(`/admin/merchants/${merchant.id}/approve`, { status: 'approved' })
    ElMessage.success('已通过')
    auditDrawerVisible.value = false
    loadMerchants()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const handleReject = async (merchant) => {
  try {
    await ElMessageBox.confirm('确定拒绝该商家入驻申请吗？', '审核确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await request.put(`/admin/merchants/${merchant.id}/approve`, { status: 'rejected' })
    ElMessage.success('已拒绝')
    auditDrawerVisible.value = false
    loadMerchants()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const handleDisable = async (merchant) => {
  try {
    await ElMessageBox.confirm('确定禁用该商家吗？禁用后商家将无法登录。', '操作确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
    })
    await request.put(`/admin/merchants/${merchant.id}/status`, { status: 'disabled' })
    ElMessage.success('已禁用')
    detailDrawerVisible.value = false
    loadMerchants()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const handleEnable = async (merchant) => {
  try {
    await ElMessageBox.confirm('确定启用该商家吗？', '操作确认', {
      confirmButtonText: '确定', cancelButtonText: '取消', type: 'success'
    })
    await request.put(`/admin/merchants/${merchant.id}/status`, { status: 'active' })
    ElMessage.success('已启用')
    detailDrawerVisible.value = false
    loadMerchants()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

onMounted(() => {
  loadMerchants()
})
</script>

<style scoped>
.merchants-page {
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

:deep(.el-pagination) {
  --el-pagination-button-bg-color: rgba(235, 220, 180, 0.4);
}

/* 商家信息单元格 */
.merchant-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.shop-icon {
  width: 42px;
  height: 42px;
  background: #c4d6b8;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #2B542B;
  font-size: 1rem;
}

.shop-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.shop-name {
  font-weight: 600;
  color: #1F3C20;
}

.shop-id {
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

.status-pending {
  background: #f3e1c2;
  color: #8a5e2e;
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
  padding: 6px 14px;
  font-size: 0.8rem;
  color: #2A4E2A;
  cursor: pointer;
  margin-right: 6px;
  transition: 0.2s;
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

.shop-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 12px;
}

.shop-icon-lg {
  width: 56px;
  height: 56px;
  background: #c4d6b8;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #2B542B;
  font-size: 1.4rem;
}

.shop-name-lg {
  font-size: 1.2rem;
  font-weight: 650;
  color: #1F3C20;
}

.status-row {
  display: flex;
  gap: 10px;
  margin-top: 8px;
}

.detail-title {
  font-weight: 600;
  color: #3A5A30;
  margin-bottom: 12px;
  font-size: 0.95rem;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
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
}

.detail-link {
  color: #5F8B4C;
  cursor: pointer;
  font-size: 0.9rem;
  display: flex;
  align-items: center;
  gap: 4px;
}

.detail-link:hover {
  color: #3a6a2c;
  text-decoration: underline;
}

.detail-desc {
  color: #4a5a3a;
  font-size: 0.9rem;
  line-height: 1.6;
}

/* 抽屉操作按钮 */
.action-buttons {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.btn-approve {
  flex: 1;
  background: #5F8B4C;
  border: none;
  padding: 14px;
  border-radius: 48px;
  font-weight: 600;
  color: white;
  cursor: pointer;
  font-size: 1rem;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: 0.2s;
}

.btn-approve:hover {
  background: #4a7a3c;
}

.btn-reject {
  flex: 1;
  background: transparent;
  border: 1.5px solid #b1c2a3;
  padding: 14px;
  border-radius: 48px;
  font-weight: 600;
  color: #3d6239;
  cursor: pointer;
  font-size: 1rem;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: 0.2s;
}

.btn-reject:hover {
  background: rgba(200,210,170,0.2);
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
}
</style>
