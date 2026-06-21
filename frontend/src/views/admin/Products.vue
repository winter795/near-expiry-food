<template>
  <div class="products-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
    </div>

    <div class="page-content">
      <!-- 顶部栏 -->
      <header class="page-header">
        <div class="page-title">
          <i class="fas fa-box"></i> 食品管理
        </div>
        <div class="total-badge">
          <i class="fas fa-cube"></i> 共 {{ total }} 件食品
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
        <div class="filter-group">
          <span class="filter-label">商家：</span>
          <select v-model="filterMerchant" class="merchant-select" @change="loadProducts">
            <option value="">全部商家</option>
            <option v-for="m in merchantList" :key="m" :value="m">{{ m }}</option>
          </select>
        </div>
        <div class="filter-group">
          <span class="filter-label">分类：</span>
          <select v-model="filterCategory" class="merchant-select" @change="loadProducts">
            <option value="">全部分类</option>
            <option v-for="c in categoryList" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
        </div>
        <div class="filter-group">
          <span class="filter-label">排序：</span>
          <select v-model="sortBy" class="merchant-select" @change="handleSortChange">
            <option value="default">默认</option>
            <option value="stock_asc">库存升序</option>
            <option value="stock_desc">库存降序</option>
            <option value="price_asc">价格升序</option>
            <option value="price_desc">价格降序</option>
            <option value="created_desc">上架时间最新</option>
            <option value="created_asc">上架时间最旧</option>
          </select>
        </div>
        <div style="flex:1;"></div>
        <div class="search-box">
          <i class="fas fa-search" style="color:#7A9A70;"></i>
          <input v-model="keyword" type="text" placeholder="食品名称/ID" @keyup.enter="loadProducts" />
          <button @click="loadProducts">搜索</button>
        </div>
      </div>

      <!-- 食品列表 -->
      <div class="table-container">
        <table>
          <thead>
            <tr>
              <th>食品信息</th>
              <th>价格</th>
              <th>库存</th>
              <th>所属商家</th>
              <th>状态</th>
              <th>上架时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="products.length === 0">
              <td colspan="7" class="empty-cell">暂无食品</td>
            </tr>
            <tr v-for="product in products" :key="product.id">
              <td>
                <div class="product-cell">
                  <div class="product-img"><i class="fas fa-box"></i></div>
                  <span>{{ product.name }}</span>
                </div>
              </td>
              <td class="price">¥{{ product.currentPrice }}</td>
              <td>{{ product.stock }}</td>
              <td>{{ product.merchantName || '-' }}</td>
              <td>
                <span class="status-badge" :class="getStatusClass(product.status)">
                  {{ getStatusText(product.status) }}
                </span>
              </td>
              <td>{{ product.createdAt || '-' }}</td>
              <td>
                <span class="action-btn" @click="openDetailDrawer(product)">
                  <i class="fas fa-eye"></i> 详情
                </span>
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

    <!-- 食品详情抽屉 -->
    <div class="drawer-overlay" v-if="detailDrawerVisible" @click.self="closeDetailDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title">食品详情</span>
          <span class="close-btn" @click="closeDetailDrawer">&times;</span>
        </div>
        <div v-if="currentProduct" class="drawer-content">
          <!-- 食品信息 -->
          <div class="detail-section">
            <div class="section-title">食品信息</div>
            <div class="detail-row">
              <span class="detail-label">ID</span>
              <span class="detail-value">#{{ currentProduct.id }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">名称</span>
              <span class="detail-value">{{ currentProduct.name }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">品牌</span>
              <span class="detail-value">{{ currentProduct.manufacturer || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">规格单位</span>
              <span class="detail-value">{{ currentProduct.specUnit || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">价格</span>
              <span class="detail-value price">¥{{ currentProduct.currentPrice }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">库存</span>
              <span class="detail-value">{{ currentProduct.stock }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">描述</span>
              <span class="detail-value">{{ currentProduct.description || '暂无描述' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">商家</span>
              <span class="detail-value">{{ currentProduct.merchantName || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">分类</span>
              <span class="detail-value">{{ currentProduct.categoryName || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">状态</span>
              <span class="detail-value">
                <span class="status-badge" :class="getStatusClass(currentProduct.status)">
                  {{ getStatusText(currentProduct.status) }}
                </span>
              </span>
            </div>
          </div>

          <!-- 日期信息 -->
          <div class="detail-section">
            <div class="section-title">日期信息</div>
            <div class="detail-row">
              <span class="detail-label">生产日期</span>
              <span class="detail-value">{{ currentProduct.productionDate || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">剩余日期</span>
              <span class="detail-value" :class="{ 'expired': getDaysRemaining(currentProduct.expiryDate) <= 0 }">
                {{ getDaysRemaining(currentProduct.expiryDate) > 0 ? getDaysRemaining(currentProduct.expiryDate) + ' 天' : (getDaysRemaining(currentProduct.expiryDate) === 0 ? '今天过期' : '已过期') }}
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">过期日期</span>
              <span class="detail-value" :class="{ 'expired': isExpired(currentProduct.expiryDate) }">
                {{ currentProduct.expiryDate || '-' }}
                <span v-if="isExpired(currentProduct.expiryDate)" class="expired-tag">已过期</span>
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">上架时间</span>
              <span class="detail-value">{{ currentProduct.createdAt || '-' }}</span>
            </div>
          </div>

          <!-- 食品图片 -->
          <div class="detail-section">
            <div class="detail-label">食品图片</div>
            <div class="img-preview">
              <img
                v-if="currentProduct.image"
                :src="getImageUrl(currentProduct.image)"
                class="img-thumb"
                @click="previewImage(currentProduct.image)"
                alt="食品图片"
              />
              <div v-else class="img-placeholder no-image">
                <i class="fas fa-image"></i>
              </div>
            </div>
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
import request from '@/utils/request'

const loading = ref(false)
const products = ref([])
const merchantList = ref([])
const categoryList = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const filterStatus = ref('')
const filterMerchant = ref('')
const filterCategory = ref('')
const sortBy = ref('default')
const keyword = ref('')
const detailDrawerVisible = ref(false)
const currentProduct = ref(null)
const previewVisible = ref(false)
const previewUrl = ref('')

const statusTabs = [
  { label: '全部', value: '' },
  { label: '销售中', value: 'on_sale' },
  { label: '已下架', value: 'off_sale' }
]

const totalPages = computed(() => Math.ceil(total.value / pageSize.value) || 1)

const getStatusClass = (status) => {
  return status === 'on_sale' ? 'status-on' : 'status-off'
}

const getStatusText = (status) => {
  return status === 'on_sale' ? '销售中' : '已下架'
}

const isExpired = (date) => {
  if (!date) return false
  return new Date(date) < new Date()
}

const getDaysRemaining = (date) => {
  if (!date) return 0
  const now = new Date()
  now.setHours(0, 0, 0, 0)
  const expDate = new Date(date)
  expDate.setHours(0, 0, 0, 0)
  const diff = expDate - now
  return Math.ceil(diff / (1000 * 60 * 60 * 24))
}

const loadMerchants = async () => {
  try {
    const res = await request.get('/admin/merchants', { page: 1, pageSize: 100 })
    merchantList.value = res.data?.records?.map(m => m.shopName) || []
  } catch (e) {
    console.error('加载商家列表失败', e)
  }
}

const loadCategories = async () => {
  try {
    const res = await request.get('/admin/categories')
    categoryList.value = res.data || []
  } catch (e) {
    console.error('加载分类列表失败', e)
  }
}

const loadProducts = async () => {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (filterStatus.value) params.status = filterStatus.value
    if (filterMerchant.value) params.merchantName = filterMerchant.value
    if (filterCategory.value) params.categoryId = filterCategory.value
    if (keyword.value) params.keyword = keyword.value
    const res = await request.get('/admin/products', { params })
    let records = res.data?.records || []
    total.value = res.data?.total || 0

    // 客户端排序
    if (sortBy.value === 'stock_asc') {
      records.sort((a, b) => (a.stock || 0) - (b.stock || 0))
    } else if (sortBy.value === 'stock_desc') {
      records.sort((a, b) => (b.stock || 0) - (a.stock || 0))
    } else if (sortBy.value === 'price_asc') {
      records.sort((a, b) => (a.currentPrice || 0) - (b.currentPrice || 0))
    } else if (sortBy.value === 'price_desc') {
      records.sort((a, b) => (b.currentPrice || 0) - (a.currentPrice || 0))
    } else if (sortBy.value === 'created_asc') {
      records.sort((a, b) => new Date(a.createdAt || 0) - new Date(b.createdAt || 0))
    } else if (sortBy.value === 'created_desc') {
      records.sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
    }
    products.value = records
  } finally {
    loading.value = false
  }
}

const handleFilterChange = (status) => {
  filterStatus.value = status
  page.value = 1
  loadProducts()
}

const handleSortChange = () => {
  page.value = 1
  loadProducts()
}

const changePage = (delta) => {
  const newPage = page.value + delta
  if (newPage >= 1 && newPage <= totalPages.value) {
    page.value = newPage
    loadProducts()
  }
}

const goToPage = (p) => {
  if (p !== page.value) {
    page.value = p
    loadProducts()
  }
}

const openDetailDrawer = (product) => {
  currentProduct.value = product
  detailDrawerVisible.value = true
}

const closeDetailDrawer = () => {
  detailDrawerVisible.value = false
  currentProduct.value = null
}

const previewImage = (url) => {
  previewUrl.value = url
  previewVisible.value = true
}

const getImageUrl = (path) => {
  if (!path) return ''
  if (path.startsWith('http')) return path
  return `http://localhost:8080${path}`
}

onMounted(() => {
  loadMerchants()
  loadCategories()
  loadProducts()
})
</script>

<style scoped>
.products-page {
  padding: 24px 32px;
  max-height: calc(100vh - 32px);
  overflow-y: auto;
  box-sizing: border-box;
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

.merchant-select {
  padding: 8px 16px;
  border-radius: 40px;
  border: 1px solid #cdddc0;
  background: rgba(255, 255, 250, 0.7);
  color: #2C5438;
  font-size: 0.9rem;
  outline: none;
  cursor: pointer;
}

.merchant-select:focus {
  border-color: #b3894b;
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

.product-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.product-img {
  width: 44px;
  height: 44px;
  background: #d9e3cf;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #446A44;
}

.price {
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

.status-on {
  background: #d9e3cf;
  color: #3A6B3A;
}

.status-off {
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
}

.expired {
  color: #a05040;
}

.expired-tag {
  background: #f0d8d4;
  color: #a05040;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 0.75rem;
  margin-left: 8px;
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
}

.img-placeholder.no-image {
  cursor: default;
  color: #9ab88a;
}

.img-thumb {
  width: 80px;
  height: 80px;
  border-radius: 16px;
  object-fit: cover;
  cursor: pointer;
  border: 1px solid #d4e0c4;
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
