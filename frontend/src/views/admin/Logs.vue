<template>
  <div class="logs-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
    </div>

    <div class="page-content">
      <!-- 顶部栏 -->
      <header class="page-header">
        <div class="page-title">
          <i class="fas fa-history"></i> 日志管理
        </div>
        <div class="total-badge">
          <i class="far fa-clock"></i> 共 {{ total }} 条记录
        </div>
      </header>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <div class="filter-group">
          <span class="filter-label">操作模块：</span>
          <select v-model="filterModule" class="filter-select" @change="handleFilterChange">
            <option value="">全部模块</option>
            <option value="login">登录日志</option>
            <option value="user">用户管理</option>
            <option value="merchant">商家管理</option>
            <option value="cs">客服管理</option>
            <option value="product">食品管理</option>
            <option value="order">订单管理</option>
            <option value="announcement">公告管理</option>
            <option value="permission">权限管理</option>
            <option value="cart">购物车</option>
            <option value="favorite">收藏</option>
            <option value="address">地址管理</option>
            <option value="category">分类管理</option>
            <option value="system">系统管理</option>
          </select>
        </div>
        <div class="filter-group">
          <span class="filter-label">操作类型：</span>
          <select v-model="filterAction" class="filter-select" @change="handleFilterChange">
            <option value="">全部操作</option>
            <option value="登录系统">登录系统</option>
            <option value="退出系统">退出系统</option>
            <option value="新增">新增</option>
            <option value="编辑">编辑</option>
            <option value="删除">删除</option>
            <option value="审核通过">审核通过</option>
            <option value="审核拒绝">审核拒绝</option>
            <option value="启用">启用</option>
            <option value="禁用">禁用</option>
          </select>
        </div>
        <div class="filter-group date-range">
          <span class="filter-label">时间：</span>
          <input type="date" v-model="startDate" class="date-input" @change="handleFilterChange" />
          <span>—</span>
          <input type="date" v-model="endDate" class="date-input" @change="handleFilterChange" />
        </div>
        <div style="flex:1;"></div>
        <div class="search-box">
          <i class="fas fa-search" style="color:#7A9A70;"></i>
          <input v-model="keyword" type="text" placeholder="操作人 / 内容" @keyup.enter="handleFilterChange" />
          <button @click="handleFilterChange">搜索</button>
        </div>
      </div>

      <!-- 日志表格 -->
      <div class="table-container">
        <table>
          <thead>
            <tr>
              <th>时间</th>
              <th>操作人</th>
              <th>角色</th>
              <th>模块</th>
              <th>操作</th>
              <th>内容</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="logs.length === 0">
              <td colspan="7" class="empty-cell">暂无日志记录</td>
            </tr>
            <tr v-for="log in logs" :key="log.id">
              <td>{{ formatTime(log.createdAt) }}</td>
              <td>{{ log.username || '-' }}</td>
              <td>{{ getRoleText(log.role) }}</td>
              <td>
                <span class="module-badge" :class="getModuleClass(log.module)">
                  {{ getModuleText(log.module) }}
                </span>
              </td>
              <td>
                <span class="action-badge" :class="getActionClass(log.action)">
                  {{ getErrorTypeText(log.action) }}
                </span>
              </td>
              <td class="content-cell" :title="cleanContent(log.content)">{{ cleanContent(log.content) || '-' }}</td>
              <td>
                <span class="action-btn" @click="openDetail(log)">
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

    <!-- 日志详情抽屉 -->
    <div class="drawer-overlay" v-if="detailDrawerVisible" @click.self="closeDetailDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title"><i class="fas fa-info-circle"></i> 日志详情</span>
          <span class="close-btn" @click="closeDetailDrawer">&times;</span>
        </div>
        <div v-if="currentLog" class="drawer-content">
          <div class="detail-section">
            <div class="section-title">基本信息</div>
            <div class="detail-row">
              <span class="detail-label">日志ID</span>
              <span class="detail-value">#{{ currentLog.id }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">操作时间</span>
              <span class="detail-value">{{ formatTime(currentLog.createdAt) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">操作人</span>
              <span class="detail-value">{{ currentLog.username || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">用户角色</span>
              <span class="detail-value">{{ getRoleText(currentLog.role) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">用户ID</span>
              <span class="detail-value">{{ currentLog.userId || '-' }}</span>
            </div>
          </div>

          <div class="detail-section">
            <div class="section-title">操作信息</div>
            <div class="detail-row">
              <span class="detail-label">模块</span>
              <span class="detail-value">
                <span class="module-badge" :class="getModuleClass(currentLog.module)">
                  {{ getModuleText(currentLog.module) }}
                </span>
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">操作</span>
              <span class="detail-value">
                <span class="action-badge" :class="getActionClass(currentLog.action)">
                  {{ getErrorTypeText(currentLog.action) }}
                </span>
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">详情内容</span>
              <span class="detail-value">{{ cleanContent(currentLog.content) || '-' }}</span>
            </div>
          </div>

        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const logs = ref([])
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const filterModule = ref('')
const filterAction = ref('')
const startDate = ref('')
const endDate = ref('')
const keyword = ref('')
const detailDrawerVisible = ref(false)
const currentLog = ref(null)

const totalPages = computed(() => Math.ceil(total.value / pageSize.value) || 1)

// 模块映射
const getModuleClass = (module) => {
  const map = {
    login: 'module-login',
    user: 'module-user',
    merchant: 'module-merchant',
    cs: 'module-cs',
    product: 'module-product',
    order: 'module-order',
    announcement: 'module-announcement',
    permission: 'module-permission',
    auth: 'module-auth'
  }
  return map[module] || 'module-default'
}

const getModuleText = (module) => {
  const map = {
    login: '登录日志',
    user: '用户管理',
    users: '用户管理',
    merchant: '商家管理',
    merchants: '商家管理',
    cs: '客服管理',
    customer_service: '客服管理',
    product: '食品管理',
    products: '食品管理',
    order: '订单管理',
    orders: '订单管理',
    announcement: '公告管理',
    announcements: '公告管理',
    permission: '权限管理',
    permissions: '权限管理',
    system: '系统管理',
    category: '分类管理',
    categories: '分类管理',
    cart: '购物车',
    favorite: '收藏',
    favorites: '收藏',
    address: '地址管理',
    addresses: '地址管理',
    auth: '认证授权'
  }
  return map[module] || module || '未知'
}

// 错误类型映射
const getErrorTypeText = (action) => {
  const map = {
    SYSTEM_ERROR: '系统错误',
    NULL_POINTER: '空指针错误',
    INVALID_ARGUMENT: '参数错误',
    TYPE_MISMATCH: '类型错误',
    ACCESS_DENIED: '权限不足',
    NOT_FOUND: '未找到',
    BUSINESS_ERROR: '业务错误'
  }
  return map[action] || action || '未知'
}

// 角色映射
const getRoleText = (role) => {
  const map = {
    admin: '系统管理员',
    merchant: '商家',
    cs: '客服',
    customer: '用户',
    user: '用户'
  }
  return map[role] || role || '未知'
}

// 操作类型映射
const getActionClass = (action) => {
  if (!action) return 'action-default'
  if (action.includes('登录') || action.includes('启用')) return 'action-success'
  if (action.includes('退出') || action.includes('禁用')) return 'action-warning'
  if (action.includes('拒绝') || action.includes('删除')) return 'action-danger'
  if (action.includes('通过') || action.includes('新增')) return 'action-success'
  return 'action-default'
}

const formatTime = (time) => {
  if (!time) return '-'
  const date = new Date(time)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })
}


// 清理内容中的接口路径和错误代码，只保留用户操作描述
const cleanContent = (content) => {
  if (!content) return content
  let cleaned = content
  // 移除接口路径，如 /api/xxx, /admin/xxx 等
  cleaned = cleaned.replace(/\/api\/[^\s]*/g, '')
  cleaned = cleaned.replace(/\/admin\/[^\s]*/g, '')
  // 移除HTTP方法
  cleaned = cleaned.replace(/\b(GET|POST|PUT|DELETE|PATCH)\b\s*/gi, '')
  // 移除错误代码如 code: 500, code: 401 等
  cleaned = cleaned.replace(/code[:\s]*\d+/gi, '')
  cleaned = cleaned.replace(/error[:\s]*/gi, '')
  // 移除堆栈跟踪信息
  cleaned = cleaned.replace(/at\s+[a-zA-Z0-9$._]+\s*\([^)]*\)/g, '')
  // 移除多余空格
  cleaned = cleaned.replace(/\s+/g, ' ').trim()
  return cleaned
}

const loadLogs = async () => {
  loading.value = true
  try {
    const params = {
      page: page.value,
      pageSize: pageSize.value
    }
    if (filterModule.value) params.module = filterModule.value
    if (filterAction.value) params.action = filterAction.value
    if (startDate.value) params.startTime = startDate.value
    if (endDate.value) params.endTime = endDate.value
    if (keyword.value) params.keyword = keyword.value

    const res = await request.get('/admin/logs', params)
    logs.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    ElMessage.error('加载日志失败: ' + (e.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

const handleFilterChange = () => {
  page.value = 1
  loadLogs()
}

const changePage = (delta) => {
  const newPage = page.value + delta
  if (newPage >= 1 && newPage <= totalPages.value) {
    page.value = newPage
    loadLogs()
  }
}

const goToPage = (p) => {
  if (p !== page.value) {
    page.value = p
    loadLogs()
  }
}

const openDetail = (log) => {
  currentLog.value = log
  detailDrawerVisible.value = true
}

const closeDetailDrawer = () => {
  detailDrawerVisible.value = false
  currentLog.value = null
}

onMounted(() => {
  loadLogs()
})
</script>

<style scoped>
.logs-page {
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
  max-height: calc(100vh - 48px);
  overflow-y: auto;
  padding-bottom: 24px;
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

.page-title i {
  color: #4F7A4C;
}

.total-badge {
  background: #e6dcc8;
  border-radius: 40px;
  padding: 8px 22px;
  color: #1F3A2C;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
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

.filter-select {
  padding: 8px 16px;
  border-radius: 40px;
  border: 1px solid #cdddc0;
  background: rgba(255, 255, 250, 0.7);
  color: #2C5438;
  font-size: 0.9rem;
  outline: none;
  cursor: pointer;
}

.date-range {
  display: flex;
  align-items: center;
  gap: 6px;
}

.date-input {
  padding: 8px 12px;
  border-radius: 30px;
  border: 1px solid #cdddc0;
  background: rgba(255, 255, 250, 0.7);
  font-size: 0.9rem;
  outline: none;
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
  font-size: 0.85rem;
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
  color: #6F8E6A;
}

.content-cell {
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.module-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 500;
  line-height: 1.4;
}

.module-login { background: #e0dcf0; color: #5D3A6B; }
.module-user { background: #d9e3cf; color: #3A6B3A; }
.module-merchant { background: #e3d9cf; color: #6B5A3A; }
.module-cs { background: #cfd9e3; color: #3A5A6B; }
.module-product { background: #f3e1c2; color: #8a5e2e; }
.module-order { background: #d9e3cf; color: #3A6B3A; }
.module-announcement { background: #f0d8d4; color: #a05040; }
.module-permission { background: #e0dcf0; color: #5D3A6B; }
.module-auth { background: #e0dcf0; color: #5D3A6B; }
.module-default { background: #e8e8e8; color: #555; }

.action-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 500;
  line-height: 1.4;
}

.action-success { background: #d9e3cf; color: #3A6B3A; }
.action-warning { background: #f3e1c2; color: #8a5e2e; }
.action-danger { background: #f0d8d4; color: #a05040; }
.action-default { background: #e8e8e8; color: #555; }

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
  width: 500px;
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
  width: 100px;
  color: #476A47;
  font-weight: 500;
}

.detail-value {
  flex: 1;
  color: #1D3822;
  word-break: break-all;
}

.json-view {
  background: #f5f2e8;
  border-radius: 16px;
  padding: 14px;
  font-family: monospace;
  font-size: 0.85rem;
  max-height: 300px;
  overflow: auto;
}

.json-view pre {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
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
