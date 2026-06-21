<template>
  <div class="product-browse-page">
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
          <i class="fas fa-box-open"></i>
          食品查阅
          <span class="title-badge">共 {{ total }} 件食品</span>
        </div>
        <div class="view-toggle">
          <i class="fas fa-th-large" :class="{ active: viewMode === 'grid' }" @click="viewMode = 'grid'"></i>
          <i class="fas fa-list" :class="{ active: viewMode === 'list' }" @click="viewMode = 'list'"></i>
        </div>
      </div>

      <!-- 操作栏 -->
      <div class="action-bar">
        <div class="search-wrapper">
          <i class="fas fa-search"></i>
          <input
            v-model="keyword"
            type="text"
            placeholder="搜索食品名称..."
            @keyup.enter="handleSearch"
          />
          <button @click="handleSearch"><i class="fas fa-filter"></i> 搜索</button>
        </div>
        <el-select v-model="categoryId" placeholder="商品分类" clearable style="width: 140px;" @change="handleCategoryChange">
          <el-option label="全部分类" value="" />
          <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
        </el-select>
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
      </div>

      <!-- 卡片网格视图 -->
      <div v-if="viewMode === 'grid'" class="product-grid">
        <div
          v-for="product in products"
          :key="product.id"
          class="product-card"
          @click="openProductDetail(product)"
        >
          <div class="card-img">
            <el-image
              v-if="product.images && product.images.length > 0"
              :src="getFullImageUrl(product.images[0].imageUrl)"
              fit="cover"
              style="width: 100%; height: 100%; border-radius: 20px;"
            />
            <i v-else class="fas fa-box"></i>
          </div>
          <div class="product-title">{{ product.name }}</div>
          <div class="product-id">编号: {{ product.id }}</div>
          <div class="product-status">
            <span class="status-badge" :class="getStatusClass(product.status)">
              {{ getStatusText(product.status) }}
            </span>
            <span v-if="product.stock === 0" class="stock-danger">
              <i class="fas fa-times-circle"></i> 缺货
            </span>
          </div>
          <div class="card-actions">
            <div class="btn-icon" @click.stop="openProductDetail(product)">
              <i class="fas fa-eye"></i> 查看详情
            </div>
          </div>
        </div>
        <div v-if="products.length === 0 && !loading" class="empty-tip">
          <i class="fas fa-box-open" style="font-size: 3rem; opacity: 0.3;"></i>
          <p>暂无食品</p>
        </div>
      </div>

      <!-- 列表视图 -->
      <div v-else class="list-table-container">
        <el-table
          :data="products"
          v-loading="loading"
          style="width: 100%"
          :header-cell-style="{ background: 'rgba(180, 200, 150, 0.2)', color: '#2F5835' }"
          @row-click="openProductDetail"
        >
          <el-table-column prop="name" label="食品名称" min-width="180" />
          <el-table-column label="价格" width="120">
            <template #default="{ row }">
              <span class="price-text">¥{{ row.currentPrice }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="stock" label="库存" width="100">
            <template #default="{ row }">
              <span :class="{ 'stock-zero': row.stock === 0 }">{{ row.stock }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <span class="status-badge" :class="getStatusClass(row.status)">
                {{ getStatusText(row.status) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="manufacturer" label="厂家" width="150" />
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <i class="fas fa-eye action-icon view" @click.stop="openProductDetail(row)" title="查看详情"></i>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="products.length === 0 && !loading" class="empty-tip">
          <i class="fas fa-box-open" style="font-size: 3rem; opacity: 0.3;"></i>
          <p>暂无食品</p>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper" v-if="viewMode === 'grid'">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[12, 24, 48]"
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <!-- 食品详情弹窗 -->
    <el-dialog
      v-model="detailVisible"
      :title="currentProduct?.name || '食品详情'"
      width="700px"
      :close-on-click-modal="true"
      class="product-detail-dialog"
    >
      <div v-if="currentProduct" class="product-detail">
        <!-- 顶部：图片 + 规格选择 -->
        <div class="detail-header">
          <!-- 食品图片 -->
          <div class="detail-images" v-if="currentProduct.images && currentProduct.images.length > 0">
            <el-image
              v-for="(img, idx) in currentProduct.images"
              :key="idx"
              :src="getFullImageUrl(img.imageUrl)"
              fit="cover"
              style="width: 120px; height: 120px; border-radius: 12px; margin-right: 10px;"
              :preview-src-list="currentProduct.images.map(i => getFullImageUrl(i.imageUrl))"
            />
          </div>
          <div v-else class="detail-no-image">
            <i class="fas fa-image" style="font-size: 3rem; color: #ccc;"></i>
            <p>暂无图片</p>
          </div>

          <!-- 右侧：名称 + 规格选择 -->
          <div class="detail-right">
            <div class="detail-name">{{ currentProduct.name }}</div>
            <div class="detail-desc" v-if="currentProduct.description">{{ currentProduct.description }}</div>
            <!-- 规格选择 -->
            <div class="sku-select" v-if="currentProduct.skus && currentProduct.skus.length > 0">
              <span class="sku-select-label">选择规格：</span>
              <el-select v-model="selectedSkuId" placeholder="请选择规格" clearable style="flex: 1;" @change="onSkuChange" @clear="selectedSku = null">
                <el-option
                  v-for="sku in currentProduct.skus"
                  :key="sku.id"
                  :label="formatSkuOption(sku)"
                  :value="sku.id"
                />
              </el-select>
            </div>
          </div>
        </div>

        <!-- 选中规格的详细信息 -->
        <div v-if="selectedSku" class="sku-detail">
          <div class="detail-title">规格详情</div>
          <div class="info-row">
            <span class="info-label">规格：</span>
            <span class="info-value">{{ selectedSku.spec }}{{ selectedSku.specUnit || '' }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">品牌：</span>
            <span class="info-value">{{ selectedSku.manufacturer || '—' }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">厂家：</span>
            <span class="info-value">{{ selectedSku.factoryManufacturer || '—' }}</span>
          </div>
          <div class="info-row" v-if="selectedSku.productionDate">
            <span class="info-label">生产日期：</span>
            <span class="info-value">{{ selectedSku.productionDate }}</span>
          </div>
          <div class="info-row" v-if="selectedSku.expiryDate">
            <span class="info-label">过期日期：</span>
            <span class="info-value">{{ selectedSku.expiryDate }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">原价：</span>
            <span class="info-value original">¥{{ selectedSku.originalPrice }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">现价：</span>
            <span class="info-value current-price">¥{{ selectedSku.currentPrice }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">库存：</span>
            <span class="info-value" :class="{ 'stock-zero': selectedSku.stock === 0 }">{{ selectedSku.stock }}</span>
          </div>
        </div>
        <div v-else class="sku-empty-tip">
          <i class="fas fa-hand-point-down"></i> 请选择上方规格查看详情
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const products = ref([])
const categories = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(12)
const keyword = ref('')
const categoryId = ref('')
const filterStatus = ref('')
const viewMode = ref('grid')
const detailVisible = ref(false)
const currentProduct = ref(null)
const selectedSkuId = ref(null)
const selectedSku = ref(null)

const filterTabs = [
  { label: '全部', value: '' },
  { label: '在售', value: 'on_sale' },
  { label: '下架', value: 'off_sale' }
]

const loadProducts = async () => {
  loading.value = true
  try {
    const params = {
      page: page.value,
      pageSize: pageSize.value
    }
    if (keyword.value) params.keyword = keyword.value
    if (categoryId.value) params.categoryId = categoryId.value
    if (filterStatus.value) params.status = filterStatus.value

    const res = await request.get('/cs/products', { params })
    let records = res.data?.records || []

    products.value = records
    total.value = res.data?.total || records.length
  } catch (e) {
    console.error('加载食品失败', e)
    ElMessage.error('加载食品失败')
  } finally {
    loading.value = false
  }
}

const handleCategoryChange = () => {
  page.value = 1
  loadProducts()
}

const handleSearch = () => {
  page.value = 1
  loadProducts()
}

const handleFilterChange = (value) => {
  filterStatus.value = value
  page.value = 1
  loadProducts()
}

const handleSizeChange = () => {
  page.value = 1
  loadProducts()
}

const handlePageChange = () => {
  loadProducts()
}

const openProductDetail = async (productOrId) => {
  selectedSkuId.value = null
  selectedSku.value = null

  // 判断是食品对象还是ID
  let productId = typeof productOrId === 'object' ? productOrId.id : productOrId

  // 如果传入的是对象且包含基本数据，先显示
  if (typeof productOrId === 'object' && productOrId) {
    currentProduct.value = productOrId
  }

  detailVisible.value = true

  // 获取完整详情（包括SKU）
  try {
    const res = await request.get(`/cs/products/${productId}`)
    if (res.data) {
      currentProduct.value = res.data
      // 如果只有一个SKU，自动选中
      if (res.data.skus && res.data.skus.length === 1) {
        selectedSkuId.value = res.data.skus[0].id
        selectedSku.value = res.data.skus[0]
      }
    }
  } catch (e) {
    console.error('获取食品详情失败', e)
  }
}

const formatSkuOption = (sku) => {
  let option = sku.spec + (sku.specUnit || '')
  if (sku.manufacturer) {
    option += `、品牌: ${sku.manufacturer}`
  }
  if (sku.factoryManufacturer) {
    option += `| 厂家: ${sku.factoryManufacturer}`
  }
  return option
}

const onSkuChange = (skuId) => {
  if (currentProduct.value && currentProduct.value.skus) {
    selectedSku.value = currentProduct.value.skus.find(s => s.id === skuId) || null
  }
}

const getFullImageUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('http')) return url
  const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
  return baseUrl + (url.startsWith('/') ? url : '/' + url)
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

const getStatusClass = (status) => {
  if (status === 'on_sale') return 'status-on-sale'
  if (status === 'off_sale') return 'status-off-sale'
  return ''
}

const getStatusText = (status) => {
  if (status === 'on_sale') return '在售'
  if (status === 'off_sale') return '已下架'
  return status || '未知'
}

const calculateRemainingDays = (expiryDate) => {
  if (!expiryDate) return null
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const expiry = new Date(expiryDate)
  expiry.setHours(0, 0, 0, 0)
  const diff = expiry - today
  return Math.ceil(diff / (1000 * 60 * 60 * 24))
}

const getExpiryTierClass = (product) => {
  const days = calculateRemainingDays(product.expiryDate)
  if (days === null) return ''
  if (days <= 7) return 'tier-urgent'
  if (days <= 30) return 'tier-warning'
  if (days <= 90) return 'tier-normal'
  return 'tier-good'
}

const getExpiryTierLabel = (product) => {
  const days = calculateRemainingDays(product.expiryDate)
  if (days === null) return ''
  if (days <= 7) return '即将过期'
  if (days <= 30) return '临期'
  if (days <= 90) return '1-3个月'
  return '长期'
}

const getExpiryTierDesc = (product) => {
  const days = calculateRemainingDays(product.expiryDate)
  if (days === null) return '暂无过期日期'
  return `剩余 ${days} 天过期`
}

const loadCategories = async () => {
  try {
    const res = await request.get('/categories')
    categories.value = res.data || []
  } catch (e) {
    console.error('加载分类失败', e)
  }
}

onMounted(() => {
  loadCategories()
  loadProducts()

  // 检查URL参数是否有productId（有可能是从聊天页面跳转过来的）
  const productId = route.query.productId
  if (productId) {
    openProductDetail(parseInt(productId))
  }
})
</script>

<style scoped>
.product-browse-page {
  padding: 16px 20px;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.page-content {
  position: relative;
  z-index: 2;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  flex-shrink: 0;
}

.page-title {
  font-size: 1.8rem;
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

.title-badge {
  font-size: 0.9rem;
  font-weight: 400;
  margin-left: 8px;
  background: rgba(235, 220, 180, 0.5);
  padding: 4px 16px;
  border-radius: 30px;
  color: #5a4a30;
}

.view-toggle {
  display: flex;
  gap: 8px;
  background: rgba(255, 255, 255, 0.4);
  padding: 6px 12px;
  border-radius: 20px;
  border: 1px solid rgba(170, 190, 140, 0.2);
}

.view-toggle i {
  padding: 6px 12px;
  border-radius: 12px;
  cursor: pointer;
  color: #6F8F6A;
  transition: all 0.2s;
}

.view-toggle i.active {
  background: #D9B382;
  color: #1F3A1F;
}

.action-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
  flex-shrink: 0;
}

.search-wrapper {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.7);
  border-radius: 40px;
  padding: 4px 4px 4px 18px;
  border: 1px solid #cbd6bc;
  flex: 1;
  max-width: 400px;
}

.search-wrapper i {
  color: #7A9A70;
  margin-right: 8px;
}

.search-wrapper input {
  border: none;
  background: transparent;
  padding: 10px 8px;
  outline: none;
  width: 100%;
  font-family: inherit;
}

.search-wrapper button {
  background: #D9B382;
  border: none;
  padding: 8px 16px;
  border-radius: 40px;
  color: #1F3A1F;
  cursor: pointer;
  font-weight: 550;
  white-space: nowrap;
}

.filter-tabs {
  display: flex;
  gap: 6px;
}

.filter-tab {
  padding: 8px 14px;
  border-radius: 30px;
  font-size: 0.85rem;
  font-weight: 550;
  color: #2C5438;
  cursor: pointer;
  border: 1px solid transparent;
  background: rgba(255, 255, 245, 0.5);
  transition: all 0.2s;
  white-space: nowrap;
}

.filter-tab.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
}

/* 食品网格 */
.product-grid {
  flex: 1;
  overflow-y: auto;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
  padding: 4px;
  min-height: 0;
}

.product-card {
  background: rgba(255, 255, 255, 0.55);
  backdrop-filter: blur(8px);
  border-radius: 24px;
  padding: 16px;
  border: 1px solid rgba(170, 190, 140, 0.25);
  transition: all 0.2s;
  cursor: pointer;
  display: flex;
  flex-direction: column;
}

.product-card:hover {
  background: rgba(255, 255, 255, 0.7);
  transform: translateY(-2px);
  box-shadow: 0 8px 16px rgba(0, 0, 0, 0.08);
}

.card-img {
  width: 100%;
  height: 160px;
  background: rgba(240, 235, 215, 0.5);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #7F9A70;
  font-size: 3rem;
  margin-bottom: 12px;
  overflow: hidden;
}

.product-title {
  font-weight: 650;
  color: #1F4025;
  font-size: 0.95rem;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-id {
  font-size: 0.75rem;
  color: #999;
  margin-bottom: 6px;
}

.product-spec {
  font-size: 0.8rem;
  color: #6F8E6A;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-price {
  font-size: 1.1rem;
  font-weight: 700;
  color: #e74c3c;
  margin-bottom: 6px;
}

.original-price {
  font-size: 0.8rem;
  color: #999;
  text-decoration: line-through;
  margin-left: 6px;
  font-weight: 400;
}

.product-meta {
  display: flex;
  gap: 12px;
  font-size: 0.8rem;
  color: #6F8E6A;
  margin-bottom: 8px;
}

.product-status {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.status-badge {
  padding: 2px 10px;
  border-radius: 30px;
  font-size: 0.75rem;
}

.status-on-sale {
  background: #e2f0e2;
  color: #4a7a4a;
}

.status-off-sale {
  background: #e8e8e8;
  color: #888;
}

.stock-danger {
  color: #e74c3c;
  font-size: 0.8rem;
}

.stock-zero {
  color: #e74c3c;
}

.expiry-tier-wrapper {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
}

.expiry-tier-badge {
  padding: 2px 8px;
  border-radius: 8px;
  font-size: 0.7rem;
  font-weight: 500;
}

.tier-urgent {
  background: #f0d8d4;
  color: #a05040;
}

.tier-warning {
  background: #f3e1c2;
  color: #8a5e2e;
}

.tier-normal {
  background: #e2f0e2;
  color: #4a7a4a;
}

.tier-good {
  background: #d4e8f4;
  color: #2a6099;
}

.tier-info-icon {
  color: #6F8E6A;
  font-size: 0.9rem;
  cursor: help;
}

.card-actions {
  margin-top: auto;
  display: flex;
  gap: 8px;
}

.btn-icon {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 8px 12px;
  background: rgba(245, 235, 200, 0.5);
  border: 1px solid #cfbc9a;
  border-radius: 16px;
  color: #5a4a30;
  font-size: 0.85rem;
  font-weight: 500;
  transition: all 0.2s;
}

.btn-icon:hover {
  background: rgba(235, 220, 180, 0.6);
}

/* 列表视图 */
.list-table-container {
  flex: 1;
  overflow-y: auto;
  background: rgba(255, 255, 255, 0.4);
  border-radius: 20px;
  padding: 16px;
  min-height: 0;
}

.price-text {
  color: #e74c3c;
  font-weight: 600;
}

.action-icon {
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 8px;
  transition: all 0.2s;
}

.action-icon.view {
  color: #5F8B4C;
}

.action-icon.view:hover {
  background: rgba(95, 139, 76, 0.1);
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: center;
  padding: 16px;
  flex-shrink: 0;
}

.empty-tip {
  text-align: center;
  padding: 60px 20px;
  color: #6F8F6A;
}

/* 食品详情弹窗 */
.product-detail {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-header {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}

.detail-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-name {
  font-size: 1.2rem;
  font-weight: 700;
  color: #1F4025;
}

.detail-desc {
  font-size: 0.9rem;
  color: #6F8E6A;
}

.sku-select {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sku-select-label {
  color: #6F8E6A;
  font-size: 0.9rem;
  white-space: nowrap;
}

.sku-empty-tip {
  text-align: center;
  padding: 30px;
  color: #999;
  font-size: 0.9rem;
  background: rgba(240, 235, 215, 0.3);
  border-radius: 12px;
}

.sku-empty-tip i {
  margin-right: 8px;
}

.detail-title {
  font-size: 1rem;
  font-weight: 600;
  color: #2F5835;
  margin-bottom: 8px;
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(180, 200, 150, 0.3);
}

.detail-images {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.detail-no-image {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 150px;
  background: #f5f5f5;
  border-radius: 12px;
  color: #ccc;
  margin-bottom: 16px;
}

.detail-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.info-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.info-label {
  color: #6F8E6A;
  font-size: 0.9rem;
  min-width: 80px;
}

.info-value {
  color: #1F4025;
  font-size: 0.95rem;
}

.info-value.original {
  color: #999;
  text-decoration: line-through;
}

.info-value.current-price {
  color: #e74c3c;
  font-weight: 700;
  font-size: 1.1rem;
}

.sku-detail {
  margin-left: 88px;
  padding: 16px;
  background: rgba(240, 235, 215, 0.4);
  border-radius: 16px;
  margin-bottom: 12px;
}

/* 滚动条 */
.product-grid::-webkit-scrollbar,
.list-table-container::-webkit-scrollbar {
  width: 6px;
}

.product-grid::-webkit-scrollbar-track,
.list-table-container::-webkit-scrollbar-track {
  background: #e2e9da;
  border-radius: 10px;
}

.product-grid::-webkit-scrollbar-thumb,
.list-table-container::-webkit-scrollbar-thumb {
  background: #bbad8c;
  border-radius: 10px;
}
</style>
