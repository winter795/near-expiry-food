<template>
  <div class="applications-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
    </div>

    <div class="page-content">
      <!-- 顶部栏 -->
      <header class="page-header">
        <div class="page-title">
          <i class="fas fa-file-signature"></i> 注册申请审核
        </div>
        <div class="pending-alert" v-if="pendingCount > 0">
          <i class="fas fa-clock"></i> 待审核 <strong>{{ pendingCount }}</strong> 项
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
              :class="{ active: status === tab.value }"
              @click="handleStatusChange(tab.value)"
            >{{ tab.label }}</span>
          </div>
        </div>
        <div style="flex:1;"></div>
        <div class="search-box">
          <i class="fas fa-search" style="color:#7A9A70;"></i>
          <input v-model="keyword" type="text" placeholder="申请人/店铺/ID" @keyup.enter="loadApplications" />
          <button @click="loadApplications">搜索</button>
        </div>
      </div>

      <!-- 表格 -->
      <div class="table-container">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>类型</th>
              <th>名称/姓名</th>
              <th>详细信息</th>
              <th>申请人账号</th>
              <th>联系电话</th>
              <th>状态</th>
              <th>申请时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="applications.length === 0">
              <td colspan="9" class="empty-cell">暂无申请记录</td>
            </tr>
            <tr v-for="app in applications" :key="app.id">
              <td>#{{ app.id }}</td>
              <td>
                <span class="type-badge" :class="app.type === 'merchant' ? 'type-merchant' : 'type-cs'">
                  {{ app.type === 'merchant' ? '商家入驻' : '客服申请' }}
                </span>
              </td>
              <td><strong>{{ app.type === 'merchant' ? app.shopName : app.realName }}</strong></td>
              <td>
                <span v-if="app.type === 'merchant'" class="detail-text">{{ app.description || '暂无描述' }}</span>
                <span v-else class="detail-text">身份证: {{ app.idCard || '-' }} | {{ app.experience || '暂无经验' }}</span>
              </td>
              <td>{{ app.username }}</td>
              <td>{{ app.phone }}</td>
              <td>
                <span class="status-badge" :class="getStatusClass(app.approvalStatus)">
                  {{ getStatusText(app.approvalStatus) }}
                </span>
              </td>
              <td>{{ app.createdAt }}</td>
              <td class="action-btns">
                <template v-if="app.approvalStatus === 'pending'">
                  <span class="action-btn primary" @click="openAuditModal(app)">通过</span>
                  <span class="action-btn" @click="openAuditModal(app, 'reject')">拒绝</span>
                </template>
                <template v-else-if="app.approvalStatus === 'rejected'">
                  <span class="action-btn danger" @click="handleDelete(app)">
                    <i class="fas fa-trash"></i> 删除
                  </span>
                </template>
                <span class="action-btn" @click="openDetailDrawer(app)">
                  <i class="fas fa-eye"></i> 详情
                </span>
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

    <!-- 审核弹窗 -->
    <div class="modal-overlay" v-if="auditModalVisible" @click.self="closeAuditModal">
      <div class="modal">
        <div class="modal-title">{{ auditModalTitle }}</div>
        <div class="modal-detail">
          <div><strong>类型：</strong>{{ currentApp?.type === 'merchant' ? '商家入驻' : '客服申请' }}</div>
          <div><strong>申请人：</strong>{{ currentApp?.type === 'merchant' ? currentApp?.shopName : currentApp?.realName }}</div>
          <div><strong>详细信息：</strong>
            <span v-if="currentApp?.type === 'merchant'">{{ currentApp?.description || '暂无描述' }}</span>
            <span v-else>身份证: {{ currentApp?.idCard || '-' }} | {{ currentApp?.experience || '暂无经验' }}</span>
          </div>
        </div>
        <div class="form-group">
          <label>审核备注（可选）</label>
          <textarea v-model="auditRemark" rows="2" placeholder="可填写通过/拒绝理由"></textarea>
        </div>
        <div class="modal-actions">
          <button class="btn-modal secondary" @click="submitAudit('rejected')">
            <i class="fas fa-times"></i> 拒绝
          </button>
          <button class="btn-modal" @click="submitAudit('approved')">
            <i class="fas fa-check"></i> 通过
          </button>
        </div>
      </div>
    </div>

    <!-- 详情抽屉 -->
    <div class="drawer-overlay" v-if="detailDrawerVisible" @click.self="closeDetailDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title"><i class="fas fa-info-circle"></i> 申请详情</span>
          <span class="close-btn" @click="closeDetailDrawer">&times;</span>
        </div>
        <div v-if="currentApp" class="drawer-content">
          <!-- 基本信息 -->
          <div class="detail-section">
            <div class="section-title">基本信息</div>
            <template v-if="currentApp.type === 'merchant'">
              <div class="detail-row">
                <span class="detail-label">店铺名称</span>
                <span class="detail-value">{{ currentApp.shopName }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">店铺描述</span>
                <span class="detail-value">{{ currentApp.description || '暂无' }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">店铺地址</span>
                <span class="detail-value">{{ currentApp.address || '未填写' }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">账号</span>
                <span class="detail-value">{{ currentApp.username }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">联系方式</span>
                <span class="detail-value">{{ currentApp.phone }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">法人姓名</span>
                <span class="detail-value">{{ currentApp.legalName || '未提供' }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">身份证号</span>
                <span class="detail-value">{{ currentApp.idCard || '未提供' }}</span>
              </div>
            </template>
            <template v-else>
              <div class="detail-row">
                <span class="detail-label">姓名</span>
                <span class="detail-value">{{ currentApp.realName }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">身份证号</span>
                <span class="detail-value">{{ currentApp.idCard || '未提供' }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">工作经验</span>
                <span class="detail-value">{{ currentApp.experience || '暂无' }}</span>
              </div>
              <div class="detail-row">
                <span class="detail-label">联系电话</span>
                <span class="detail-value">{{ currentApp.phone }}</span>
              </div>
            </template>
          </div>

          <!-- 资质文件 -->
          <div class="detail-section">
            <div class="section-title">资质文件</div>
            <template v-if="currentApp.type === 'merchant'">
              <div class="detail-label">营业执照</div>
              <div class="img-preview">
                <img
                  v-if="currentApp.licenseImage"
                  :src="currentApp.licenseImage"
                  class="license-thumb"
                  @click="previewImage(currentApp.licenseImage)"
                />
                <div v-else class="no-image-tip">
                  <i class="fas fa-image"></i> 未上传
                </div>
              </div>
              <div class="detail-label" style="margin-top: 12px;">食品经营许可证</div>
              <div class="img-preview">
                <img
                  v-if="currentApp.foodPermitImage"
                  :src="currentApp.foodPermitImage"
                  class="license-thumb"
                  @click="previewImage(currentApp.foodPermitImage)"
                />
                <div v-else class="no-image-tip">
                  <i class="fas fa-image"></i> 未上传
                </div>
              </div>
            </template>
            <template v-else>
              <div class="detail-label">资质文件图片</div>
              <div class="img-preview">
                <img
                  v-if="currentApp.photo"
                  :src="currentApp.photo"
                  class="license-thumb"
                  @click="previewImage(currentApp.photo)"
                />
                <div v-else class="no-image-tip">
                  <i class="fas fa-id-card"></i> 未上传
                </div>
              </div>
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- 图片预览 -->
    <el-image-viewer v-if="previewVisible" :url-list="[previewUrl]" @close="previewVisible = false" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const applications = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const status = ref('')
const type = ref('')
const keyword = ref('')
const auditModalVisible = ref(false)
const detailDrawerVisible = ref(false)
const currentApp = ref(null)
const auditRemark = ref('')
const previewVisible = ref(false)
const previewUrl = ref('')

const typeTabs = [
  { label: '全部类型', value: '' },
  { label: '商家入驻', value: 'merchant' },
]


const statusTabs = [
  { label: '全部状态', value: '' },
  { label: '待审核', value: 'pending' },
  { label: '已通过', value: 'approved' },
  { label: '已拒绝', value: 'rejected' }
]

const totalPages = computed(() => Math.ceil(total.value / pageSize.value) || 1)

const pendingCount = computed(() => {
  return applications.value.filter(a => a.approvalStatus === 'pending').length
})

const getStatusClass = (status) => {
  const map = {
    pending: 'status-pending',
    approved: 'status-approved',
    rejected: 'status-rejected'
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

const getScaleText = (scale) => {
  const map = {
    individual: '个体经营',
    chain: '小型连锁',
    brand: '品牌供应商'
  }
  return map[scale] || scale || '未填写'
}

const auditModalTitle = computed(() => `审核 ${currentApp.value?.type === 'merchant' ? '商家入驻' : '客服申请'}`)

const loadApplications = async () => {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (status.value) params.status = status.value
    if (type.value) params.role = type.value
    if (keyword.value) params.keyword = keyword.value
    const res = await request.get('/admin/register-applications', params)
    applications.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

const handleTypeChange = (val) => {
  type.value = val
  page.value = 1
  loadApplications()
}

const handleStatusChange = (val) => {
  status.value = val
  page.value = 1
  loadApplications()
}

const changePage = (delta) => {
  const newPage = page.value + delta
  if (newPage >= 1 && newPage <= totalPages.value) {
    page.value = newPage
    loadApplications()
  }
}

const goToPage = (p) => {
  if (p !== page.value) {
    page.value = p
    loadApplications()
  }
}

const openAuditModal = (app, mode) => {
  currentApp.value = app
  auditRemark.value = ''
  auditModalVisible.value = true
}

const closeAuditModal = () => {
  auditModalVisible.value = false
  currentApp.value = null
  auditRemark.value = ''
}

const submitAudit = async (auditStatus) => {
  if (!currentApp.value) return
  // 确保只接受 'approved' 或 'rejected'
  const status = auditStatus === 'approved' ? 'approved' : 'rejected'
  try {
    const remark = encodeURIComponent(auditRemark.value || '')
    await request.put(`/admin/register-applications/${currentApp.value.type}/${currentApp.value.id}/approve?status=${status}&remark=${remark}`)
    ElMessage.success(status === 'approved' ? '已通过' : '已拒绝')
    closeAuditModal()
    loadApplications()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const handleDelete = async (app) => {
  try {
    await request.delete(`/admin/register-applications/${app.type}/${app.id}`)
    ElMessage.success('删除成功')
    loadApplications()
  } catch (e) {
    ElMessage.error('删除失败: ' + (e.message || '未知错误'))
  }
}

const openDetailDrawer = (app) => {
  currentApp.value = app
  detailDrawerVisible.value = true
}

const closeDetailDrawer = () => {
  detailDrawerVisible.value = false
  currentApp.value = null
}

const previewImage = (url) => {
  previewUrl.value = url
  previewVisible.value = true
}

onMounted(() => {
  loadApplications()
})
</script>

<style scoped>
.applications-page {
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
  overflow-x: hidden;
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

.pending-alert {
  background: #f3e1c2;
  border-radius: 40px;
  padding: 8px 22px;
  color: #8a5e2e;
  font-weight: 600;
  border: 1px solid #d9b382;
  display: flex;
  align-items: center;
  gap: 8px;
}

.pending-alert strong {
  color: #d97706;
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
  margin-right: 4px;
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
  -webkit-overflow-scrolling: touch;
}

/* 滚动条样式 */
.table-container::-webkit-scrollbar {
  height: 6px;
}

.table-container::-webkit-scrollbar-track {
  background: #e2e9da;
  border-radius: 10px;
}

.table-container::-webkit-scrollbar-thumb {
  background: #bbad8c;
  border-radius: 10px;
}

table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
  min-width: 900px;
}

th:nth-child(1) { width: 60px; }
th:nth-child(2) { width: 90px; }
th:nth-child(3) { width: 120px; }
th:nth-child(4) { width: 180px; }
th:nth-child(5) { width: 100px; }
th:nth-child(6) { width: 110px; }
th:nth-child(7) { width: 80px; }
th:nth-child(8) { width: 140px; }
th:nth-child(9) { width: 140px; }

th {
  text-align: left;
  padding: 14px 8px;
  color: #2F5835;
  border-bottom: 2px solid #bed0ae;
  font-weight: 600;
  font-size: 0.85rem;
  white-space: nowrap;
}

td {
  padding: 14px 8px;
  color: #1F3A20;
  vertical-align: middle;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  border-bottom: none;
}

tbody tr {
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

.type-badge {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 600;
  vertical-align: middle;
  line-height: 1.4;
  white-space: nowrap;
}

.type-merchant {
  background: #d9e3cf;
  color: #3A6B3A;
}

.type-cs {
  background: #e0dcc8;
  color: #5D5D3A;
}

.status-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 500;
  vertical-align: middle;
  line-height: 1.4;
  white-space: nowrap;
}

.status-pending {
  background: #f3e1c2;
  color: #8a5e2e;
}

.status-approved {
  background: #d9e3cf;
  color: #3A6B3A;
}

.status-rejected {
  background: #f0d8d4;
  color: #a05040;
}

.detail-text {
  color: #666;
  font-size: 0.85rem;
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
  padding: 5px 10px;
  font-size: 0.75rem;
  color: #2A4E2A;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 3px;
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

.action-btn.danger {
  color: #a05040;
  border-color: #d4b4b0;
}

.action-btn.danger:hover {
  background: rgba(220, 160, 150, 0.3);
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 20px;
  flex-wrap: wrap;
}

.page-item {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 18px;
  background: rgba(255, 255, 240, 0.6);
  border: 1px solid #b7c6a4;
  cursor: pointer;
  color: #2F5835;
  transition: 0.2s;
  font-size: 0.9rem;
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

/* 审核弹窗 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(4px);
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: center;
}

.modal {
  width: 440px;
  background: rgba(255, 255, 250, 0.95);
  backdrop-filter: blur(20px);
  border-radius: 40px;
  padding: 28px;
  border: 1px solid #d0dfc0;
}

.modal-title {
  font-size: 1.3rem;
  font-weight: 650;
  color: #1B4721;
  margin-bottom: 16px;
}

.modal-detail {
  background: #f5f2e8;
  border-radius: 24px;
  padding: 16px;
  margin-bottom: 20px;
}

.modal-detail div {
  margin-bottom: 6px;
  color: #3A5A30;
}

.modal-detail div:last-child {
  margin-bottom: 0;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  font-weight: 500;
  color: #2E5432;
}

.form-group textarea {
  width: 100%;
  padding: 12px;
  border-radius: 24px;
  border: 1.5px solid #b6caa8;
  background: rgba(255, 255, 250, 0.8);
  margin-top: 6px;
  outline: none;
  resize: none;
  font-family: inherit;
}

.form-group textarea:focus {
  border-color: #9ab88a;
}

.modal-actions {
  display: flex;
  gap: 12px;
}

.btn-modal {
  flex: 1;
  padding: 14px;
  border-radius: 48px;
  background: #D9B382;
  border: none;
  color: #1F3A1F;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  transition: 0.2s;
}

.btn-modal:hover {
  background: #c9a372;
}

.btn-modal.secondary {
  background: transparent;
  border: 1.5px solid #b1c2a3;
  color: #3d6239;
}

.btn-modal.secondary:hover {
  background: rgba(200, 210, 170, 0.2);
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
  z-index: 110;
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
}

.detail-row {
  display: flex;
  margin-bottom: 10px;
}

.detail-row:last-child {
  margin-bottom: 0;
}

.detail-label {
  width: 120px;
  color: #476A47;
  font-weight: 500;
  font-size: 0.9rem;
  white-space: nowrap;
}

.detail-value {
  flex: 1;
  color: #1D3822;
  font-size: 0.9rem;
}

.img-preview {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}

.img-placeholder {
  width: 80px;
  height: 80px;
  background: #dee8d4;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #5F7E55;
  cursor: pointer;
  border: 1px solid #bdd0af;
  font-size: 0.8rem;
  gap: 4px;
  transition: 0.2s;
}

.img-placeholder:hover:not(.no-image) {
  background: #d0e0c4;
}

.img-placeholder.no-image {
  cursor: default;
  color: #9ab88a;
  background: #e8efe2;
}

.no-image-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #a0a0a0;
  font-size: 0.9rem;
  padding: 20px 0;
}

.license-thumb {
  width: 120px;
  height: 80px;
  object-fit: cover;
  border-radius: 12px;
  cursor: pointer;
  border: 1px solid #bdd0af;
  transition: 0.2s;
}

.license-thumb:hover {
  transform: scale(1.02);
  box-shadow: 0 4px 12px rgba(30, 50, 10, 0.15);
}

/* 统一表格单元格垂直对齐 */
table td {
  vertical-align: middle;
}

/* 确保徽章与文字垂直居中 */
.badge, .status-badge, .type-badge {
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
