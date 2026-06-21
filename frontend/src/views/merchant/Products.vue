<template>
  <div class="products-page">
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
          食品管理
          <span class="title-badge">共 {{ total }} 件食品</span>
        </div>
        <div class="view-toggle">
          <i class="fas fa-th-large" :class="{ active: viewMode === 'grid' }" @click="handleViewChange('grid')"></i>
          <i class="fas fa-list" :class="{ active: viewMode === 'list' }" @click="handleViewChange('list')"></i>
        </div>
      </div>

      <!-- 操作栏 -->
      <div class="action-bar">
        <div class="search-wrapper">
          <i class="fas fa-search"></i>
          <input
            v-model="keyword"
            type="text"
            placeholder="搜索食品名称、规格编码..."
            @keyup.enter="handleSearch"
          />
          <button @click="handleSearch"><i class="fas fa-filter"></i> 搜索</button>
        </div>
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
        <el-select v-model="currentCategory" placeholder="食品类型" clearable style="width: 140px;">
          <el-option label="全部类型" value="" />
          <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
        </el-select>
        <el-select v-model="sortBy" placeholder="排序" clearable style="width: 140px;">
          <el-option label="默认排序" value="default" />
          <el-option label="库存升序" value="stock_asc" />
          <el-option label="库存降序" value="stock_desc" />
          <el-option label="价格升序" value="price_asc" />
          <el-option label="价格降序" value="price_desc" />
          <el-option label="上架时间最新" value="created_desc" />
          <el-option label="上架时间最旧" value="created_asc" />
        </el-select>
        <button class="btn-primary" @click="openAddDrawer">
          <i class="fas fa-plus-circle"></i> 添加食品
        </button>
      </div>

      <!-- 卡片网格视图 -->
      <div v-if="viewMode === 'grid'" class="product-grid">
        <div
          v-for="product in products"
          :key="product.id"
          class="product-card"
        >
          <div class="card-img">
            <el-image
              v-if="product.images && product.images.length > 0"
              :src="product.images[0].imageUrl"
              fit="cover"
              style="width: 100%; height: 100%; border-radius: 20px;"
            />
            <i v-else class="fas fa-box"></i>
          </div>
          <div class="product-title">{{ product.name }}</div>
          <div class="product-spec" v-if="product.spec || product.manufacturer">
            <span v-if="product.spec">{{ product.spec }}</span>
            <span v-if="product.spec && product.manufacturer"> / </span>
            <span v-if="product.manufacturer">{{ product.manufacturer }}</span>
          </div>
          <div class="product-price">
            ¥{{ product.currentPrice }}
            <span v-if="product.originalPrice > product.currentPrice" class="original-price">
              ¥{{ product.originalPrice }}
            </span>
          </div>
          <div class="product-meta">
            <span>库存: {{ product.stock }}</span>
            <span>销量: {{ product.sales || 0 }}</span>
          </div>
          <div class="product-status">
            <span class="status-badge" :class="getStatusClass(product.status)">
              {{ getStatusText(product.status) }}
            </span>
            <span v-if="product.stock === 0" class="stock-danger">
              <i class="fas fa-times-circle"></i> 缺货
            </span>
          </div>
          <!-- 效期分级标签 -->
          <div v-if="product.expiryDate" class="expiry-tier-wrapper">
            <span class="expiry-tier-badge" :class="getExpiryTierClass(product)">
              {{ getExpiryTierLabel(product) }}
            </span>
            <el-tooltip :content="getExpiryTierDesc(product)" placement="top" effect="dark">
              <i class="fas fa-info-circle tier-info-icon"></i>
            </el-tooltip>
          </div>
          <!-- 效期警告 -->
          <div v-if="getExpiryWarning(product)" class="expiry-warning">
            <i class="fas fa-exclamation-triangle"></i> {{ getExpiryWarning(product) }}
          </div>
          <div class="card-actions">
            <div class="btn-icon" @click="openEditDrawer(product)">
              <i class="fas fa-edit"></i> 编辑
            </div>
            <div class="btn-icon" @click="toggleProductStatus(product)">
              <i :class="product.status === 'on_sale' ? 'fas fa-toggle-on' : 'fas fa-toggle-off'"></i>
              {{ product.status === 'on_sale' ? '下架' : '上架' }}
            </div>
          </div>
        </div>
        <div v-if="products.length === 0 && !loading" class="empty-tip">
          <i class="fas fa-box-open" style="font-size: 3rem; opacity: 0.3;"></i>
          <p>暂无食品</p>
        </div>
      </div>

      <!-- 列表视图 - 规格维度 -->
      <div v-else class="list-table-container">
        <el-table
          :data="skuList"
          v-loading="loading"
          style="width: 100%"
          :header-cell-style="{ background: 'rgba(180, 200, 150, 0.2)', color: '#2F5835' }"
        >
          <el-table-column label="食品名称" min-width="180">
            <template #default="{ row }">
              <span class="product-name-cell">{{ row.productName }}</span>
            </template>
          </el-table-column>
          <el-table-column label="规格" width="120">
            <template #default="{ row }">
              <span class="sku-spec" :class="{ 'sku-diff': hasMultipleSpecs(row) }">{{ row.spec }}</span>
            </template>
          </el-table-column>
          <el-table-column label="品牌" width="140">
            <template #default="{ row }">
              <span class="sku-manufacturer" :class="{ 'sku-diff': hasMultipleManufacturers(row) }">{{ row.manufacturer }}</span>
            </template>
          </el-table-column>
          <el-table-column label="价格" width="180">
            <template #default="{ row }">
              <div class="price-input-cell">
                <span class="price-symbol">¥</span>
                <input
                  type="number"
                  class="price-input"
                  :value="row.currentPrice"
                  @change="handlePriceChange(row, $event)"
                  min="0"
                  step="0.01"
                />
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="stock" label="库存" width="100">
            <template #default="{ row }">
              <span :class="{ 'stock-zero': row.stock === 0 }">
                {{ row.stock }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="上下架" width="100">
            <template #default="{ row }">
              <el-switch
                :model-value="row.onSale"
                active-color="#67c23a"
                inactive-color="#909399"
                @change="handleSkuStatusChange(row)"
              />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <i class="fas fa-edit action-icon edit" @click="openEditDrawer(row)" title="编辑食品"></i>
              <i class="fas fa-trash-alt action-icon delete" @click="handleDeleteSku(row)" title="删除规格"></i>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="skuList.length === 0 && !loading" class="empty-tip">
          <i class="fas fa-box-open" style="font-size: 3rem; opacity: 0.3;"></i>
          <p>暂无规格</p>
        </div>
      </div>

      <!-- 分页 - 网格视图时显示 -->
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
      <!-- SKU统计 - 列表视图时显示 -->
      <div class="pagination-wrapper" v-else>
        <span class="sku-total">共 {{ skuList.length }} 个规格</span>
      </div>
    </div>

    <!-- 选择食品对话框（从库存中选择） -->
    <el-dialog
      v-model="showProductSelect"
      title="选择库存食品"
      width="800px"
      :close-on-click-modal="false"
      class="product-select-dialog"
    >
      <div class="product-select-tip">
        <i class="fas fa-info-circle"></i>
        请从库存管理中已入库的食品选择一个来完善食品信息
      </div>
      <div v-loading="loadingInventory" class="product-select-list">
        <div
          v-for="item in inventoryProducts"
          :key="item.skuId || item.id"
          class="product-select-card"
          :class="{ 'card-disabled': addedProductIds.has(item.skuId) }"
          @click="!addedProductIds.has(item.skuId) && handleSelectInventoryProduct(item)"
        >
          <div class="card-main">
            <div class="card-name">
              {{ item.name }}
              <span v-if="addedProductIds.has(item.skuId)" class="added-tag">已添加</span>
            </div>
            <div class="card-info">
              <span class="info-tag">
                <i class="fas fa-box"></i>
                规格: {{ item.spec || '' }}{{ item.specUnit || '' }}
              </span>
              <span class="info-tag">
                <i class="fas fa-industry"></i>
                品牌: {{ item.manufacturer || '-' }}
              </span>
              <span class="info-tag">
                <i class="fas fa-warehouse"></i>
                库存: {{ item.stock }}
              </span>
              <span class="info-tag">
                <i class="fas fa-calendar-alt"></i>
                过期: {{ item.expiryDate || '-' }}
              </span>
            </div>
          </div>
          <div class="card-action">
            <el-button
              type="primary"
              size="small"
              :disabled="addedProductIds.has(item.skuId)"
            >
              {{ addedProductIds.has(item.skuId) ? '已添加' : '选择' }}
            </el-button>
          </div>
        </div>
        <div v-if="inventoryProducts.length === 0 && !loadingInventory" class="empty-inventory">
          <i class="fas fa-box-open" style="font-size: 3rem; color: #bccdae;"></i>
          <p>暂无可选择的食品</p>
          <p class="tip-sub">请先在【库存管理】中入库食品</p>
        </div>
      </div>
    </el-dialog>

    <!-- 添加/编辑食品抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      :title="isEditing ? '编辑食品' : '添加食品'"
      size="480px"
      :before-close="handleDrawerClose"
    >
      <div class="drawer-form">
        <div class="form-group">
          <label class="form-label">食品名称 <span class="required">*</span></label>
          <el-input v-model="productForm.name" placeholder="请输入食品名称" />
        </div>

        <div class="form-group">
          <label class="form-label">商品分类</label>
          <el-select v-model="productForm.categoryId" placeholder="请选择商品分类" style="width: 100%">
            <el-option
              v-for="cat in categories"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            />
          </el-select>
        </div>

        <div class="form-group">
          <label class="form-label">食品描述</label>
          <el-input
            v-model="productForm.description"
            type="textarea"
            :rows="3"
            placeholder="请输入食品描述"
          />
        </div>

        <div class="form-row">
          <div class="form-group">
            <label class="form-label">原价 (元) <span class="required">*</span></label>
            <el-input-number
              v-model="productForm.originalPrice"
              :min="0"
              :precision="2"
              placeholder="原价"
              style="width: 100%"
            />
          </div>
          <div class="form-group">
            <label class="form-label">售价 (元) <span class="required">*</span></label>
            <el-input-number
              v-model="productForm.currentPrice"
              :min="0"
              :precision="2"
              placeholder="售价"
              style="width: 100%"
            />
          </div>
        </div>

        <div class="form-row">
          <div class="form-group">
            <label class="form-label">库存</label>
            <el-input
              v-model="productForm.stock"
              disabled
              placeholder="由规格库存汇总"
              style="width: 100%"
            />
            <span class="field-hint">库存由规格管理，请在【库存管理】中修改</span>
          </div>
        </div>

        <div class="form-row">
          <div class="form-group">
            <label class="form-label">生产日期</label>
            <el-date-picker
              v-model="productForm.manufactureDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 100%"
              @change="onDateChange"
            />
          </div>
          <div class="form-group">
            <label class="form-label">过期日期</label>
            <el-date-picker
              v-model="productForm.expiryDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 100%"
              @change="onDateChange"
            />
          </div>
        </div>

        <div class="form-row">
          <div class="form-group">
            <label class="form-label">总保质期（天）</label>
            <div class="display-value">{{ productForm.shelfLife || '—' }}</div>
            <span class="field-hint">根据生产日期和过期日期自动计算</span>
          </div>
          <div class="form-group">
            <label class="form-label">批次号</label>
            <el-input
              v-model="productForm.batchNumber"
              placeholder="根据日期自动生成"
              disabled
            />
            <span class="field-hint">入库时自动生成，不可更改</span>
          </div>
        </div>

        <div class="form-group">
          <label class="form-label">厂家</label>
          <el-input
            v-model="productForm.manufacturer"
            placeholder="请输入食品厂家/生产商"
          />
          <span class="field-hint">食品的生产商/厂家信息</span>
        </div>

        <div class="form-group">
          <label class="form-label">剩余日期（天）</label>
          <div class="display-value" :class="{ 'value-warning': remainingShipDaysWarning }">
            {{ productForm.remainingShipDays ?? '—' }}
          </div>
          <span class="field-hint">过期日期 - 当前日期 - 3天配送时间 = 实现可销售日期</span>
          <div class="field-warning" v-if="remainingShipDaysWarning">
            <i class="fas fa-exclamation-triangle"></i> {{ remainingShipDaysWarning }}
          </div>
        </div>

        <!-- 售价定价工具 -->
        <div v-if="productForm.shelfLife && productForm.expiryDate" class="pricing-calculator">
          <div class="calc-header">
            <i class="fas fa-calculator"></i> 售价定价工具
          </div>
          <div class="calc-rule">
            <div class="rule-title"><i class="fas fa-info-circle"></i> 定价规则</div>
            <div class="rule-text">{{ pricingCalc.ruleText }}</div>
          </div>
          <div class="calc-result">
            <div class="calc-info">
              <span class="calc-label">剩余</span>
              <span class="calc-value highlight">{{ pricingCalc.remainingDays }}</span>
              <span class="calc-label">天 / 总</span>
              <span class="calc-value">{{ productForm.shelfLife }}</span>
              <span class="calc-label">天</span>
            </div>
            <div class="calc-ratio">
              价格比例: <strong>{{ pricingCalc.priceRatio }}%</strong>
            </div>
          </div>
          <div class="calc-scenarios">
            <div
              v-for="s in pricingCalc.scenarios"
              :key="s.label"
              class="scenario-item"
              :class="{ active: productForm.currentPrice == s.price, disabled: s.price === '-' }"
              @click="s.price !== '-' && applyPricingScenario(s.price)"
            >
              <span class="scenario-label">{{ s.label }}</span>
              <span class="scenario-price">{{ s.price === '-' ? '-' : '¥' + s.price }}</span>
            </div>
          </div>
          <div class="calc-warning" v-if="pricingCalc.warning">
            <i class="fas fa-exclamation-triangle"></i> {{ pricingCalc.warning }}
          </div>
          <div class="calc-options">
            <el-checkbox v-model="productForm.useSuggestedPrice">自动应用建议价</el-checkbox>
          </div>
        </div>

        <div class="form-group">
          <label class="form-label">食品图片</label>
          <div class="upload-area" @click="triggerUpload">
            <i class="fas fa-cloud-upload-alt" style="font-size: 2rem;"></i>
            <p>点击或拖拽上传图片</p>
            <span class="upload-tip">支持多图，建议尺寸 800x800</span>
          </div>
          <input
            ref="fileInput"
            type="file"
            accept="image/*"
            multiple
            style="display: none"
            @change="handleFileChange"
          />
          <div v-if="uploadedImages.length > 0" class="uploaded-images">
            <div v-for="(img, idx) in uploadedImages" :key="idx" class="uploaded-item">
              <el-image :src="img" style="width: 60px; height: 60px; border-radius: 8px;" fit="cover" />
              <span class="remove-img" @click="removeImage(idx)"><i class="fas fa-times"></i></span>
            </div>
          </div>
        </div>
      </div>

      <div class="drawer-footer">
        <div class="footer-right">
          <el-button v-if="isEditing" type="danger" plain @click="handleDelete" :loading="submitting">
            <i class="fas fa-trash-alt"></i> 删除食品
          </el-button>
          <el-button @click="handleDrawerClose">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">
            {{ isEditing ? '保存修改' : '添加食品' }}
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const submitting = ref(false)
const products = ref([])
const categories = ref([])
const page = ref(1)
const pageSize = ref(12)
const total = ref(0)
const keyword = ref('')
const currentCategory = ref('')  // 当前分类筛选
const sortBy = ref('default')
const filterStatus = ref('all')
const viewMode = ref('grid')
const drawerVisible = ref(false)
const isEditing = ref(false)
const fileInput = ref(null)
const uploadedImages = ref([])
const originalProductData = ref(null)  // 编辑时存储原始数据，用于重置
// SKU列表数据
const skuList = ref([])
const skuLoading = ref(false)

// 食品选择对话框（从库存中选择）
const showProductSelect = ref(false)
const loadingInventory = ref(false)
const inventoryProducts = ref([])
// 已添加的食品ID集合（用于禁用选择列表中已添加的食品）
const addedProductIds = ref(new Set())

const filterTabs = [
  { label: '全部食品', value: 'all' },
  { label: '销售中', value: 'on_sale' },
  { label: '已下架', value: 'off_sale' },
  { label: '即将过期', value: 'expiring_urgent' },
  { label: '临期优惠', value: 'expiring_1month' }
]

const productForm = reactive({
  id: null,
  productId: null,  // 从库存选择时的食品ID
  name: '',
  description: '',
  originalPrice: 0,
  currentPrice: 0,
  stock: 0,
  categoryId: null,
  status: 'on_sale',
  manufactureDate: '',
  expiryDate: '',
  // 新增字段
  shelfLife: null,
  batchNumber: '',
  useSuggestedPrice: false,
  remainingShipDays: null,
  hasSkus: false,  // 是否有SKU（库存由规格管理）
  skuId: null,  // 当前编辑的SKU ID（用于隔离不同规格的价格更新）
  manufacturer: ''  // 厂家/生产商
})

const remainingShipDaysWarning = ref('')

const loadProducts = async () => {
  loading.value = true
  try {
    // 如果是列表视图，加载SKU数据
    if (viewMode.value === 'list') {
      skuLoading.value = true
      const params = {}
      if (keyword.value) params.keyword = keyword.value
      const catId = currentCategory.value
      if (catId && catId !== '') params.categoryId = catId
      const res = await request.get('/merchant/sku-list', { params })
      let records = res.data || []

      // 客户端筛选
      if (filterStatus.value === 'on_sale') {
        records = records.filter(r => r.onSale === true)
      } else if (filterStatus.value === 'off_sale') {
        records = records.filter(r => r.onSale === false)
      }

      // 排序
      records = applySorting(records)
      skuList.value = records
      total.value = records.length
    } else {
      // 网格视图加载食品数据
      const catId = currentCategory.value
      const params = {
        page: page.value,
        pageSize: pageSize.value
      }
      if (keyword.value) params.keyword = keyword.value
      if (catId && catId !== '') {
        params.categoryId = catId
      }

      const res = await request.get('/merchant/products', { params })
      let records = res.data?.records || []

      // 客户端筛选
      if (filterStatus.value === 'expiring_urgent') {
        // 即将过期：剩余≤7天
        records = records.filter(p => {
          if (!p.expiryDate) return false
          const days = calculateRemainingDays(p.expiryDate)
          return days <= 7 && days > 0
        })
        total.value = records.length
      } else if (filterStatus.value === 'expiring_1month') {
        // 临期：剩余8-30天
        records = records.filter(p => {
          if (!p.expiryDate) return false
          const days = calculateRemainingDays(p.expiryDate)
          return days > 7 && days <= 30
        })
        total.value = records.length
      } else if (filterStatus.value !== 'all') {
        records = records.filter(p => p.status === filterStatus.value)
        total.value = records.length
      } else {
        total.value = res.data?.total || 0
      }

      // 排序
      records = applySorting(records)
      products.value = records
    }
  } catch (e) {
    console.error('Failed to load products:', e)
    ElMessage.error('加载食品失败')
  } finally {
    loading.value = false
    skuLoading.value = false
  }
}

const loadCategories = async () => {
  try {
    const res = await request.get('/categories')
    categories.value = res.data || []
  } catch (e) {
    console.error('Failed to load categories:', e)
  }
}

const handleSearch = () => {
  page.value = 1
  loadProducts()
}

// 规格价格修改
const handlePriceChange = async (row, event) => {
  const newPrice = parseFloat(event.target.value)
  if (isNaN(newPrice) || newPrice < 0) {
    ElMessage.warning('请输入有效的价格')
    loadProducts()
    return
  }

  try {
    await request.put(`/merchant/skus/${row.id}`, {
      currentPrice: newPrice
    })
    ElMessage.success('价格已更新')
    row.currentPrice = newPrice
  } catch (e) {
    console.error('更新价格失败:', e)
    ElMessage.error('更新价格失败')
    loadProducts()
  }
}

// 规格上下架状态修改
const handleSkuStatusChange = async (row) => {
  try {
    await request.put(`/merchant/skus/${row.id}`, {
      onSale: !row.onSale
    })
    ElMessage.success(row.onSale ? '已下架' : '已上架')
    loadProducts()
  } catch (e) {
    console.error('更新状态失败:', e)
    ElMessage.error('操作失败')
  }
}

// 删除规格
const handleDeleteSku = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除规格「${row.spec || row.name || '-'}」？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await request.delete(`/merchant/skus/${row.id}`)
    ElMessage.success('删除成功')
    loadProducts()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 检查同一食品是否有多个不同规格（用于视觉区分）
const hasMultipleSpecs = (row) => {
  const sameProductSkus = skuList.value.filter(s => s.productId === row.productId)
  const specs = new Set(sameProductSkus.map(s => s.spec))
  return specs.size > 1
}

// 检查同一食品是否有多个不同品牌（用于视觉区分）
const hasMultipleManufacturers = (row) => {
  const sameProductSkus = skuList.value.filter(s => s.productId === row.productId)
  const manufacturers = new Set(sameProductSkus.map(s => s.manufacturer))
  return manufacturers.size > 1
}

// 切换视图模式
const handleViewChange = (mode) => {
  viewMode.value = mode
  loadProducts()
}

const handleFilterChange = (status) => {
  filterStatus.value = status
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

const openAddDrawer = () => {
  // 加载库存中的食品供选择
  loadInventoryProductsForSelect()
}

// 加载库存食品列表（用于选择）
const loadInventoryProductsForSelect = async () => {
  loadingInventory.value = true
  showProductSelect.value = true
  try {
    // 并行请求：SKU列表 + 已添加食品列表
    const [skuRes, productRes] = await Promise.all([
      request.get('/merchant/skus'),
      request.get('/merchant/products', { params: { page: 1, pageSize: 1000 } })
    ])

    // 获取已添加食品的ID集合
    const existingProducts = productRes.data?.records || []
    addedProductIds.value = new Set(existingProducts.map(p => p.id))

    const skuList = skuRes.data || []

    // 每个规格单独显示一行，不再合并同名食品
    inventoryProducts.value = skuList.map(sku => ({
      id: sku.productId,
      skuId: sku.skuId || sku.id,
      name: sku.name || sku.productName || `规格:${sku.spec || ''} 品牌:${sku.manufacturer || ''}`,
      stock: sku.stock || 0,
      expiryDate: sku.expiryDate,
      manufactureDate: sku.manufactureDate || sku.productionDate,
      originalPrice: sku.originalPrice,
      currentPrice: sku.currentPrice,
      categoryId: sku.categoryId,
      spec: sku.spec,
      specUnit: sku.specUnit,
      manufacturer: sku.manufacturer,
      factoryManufacturer: sku.factoryManufacturer
    }))
  } catch (e) {
    console.error('加载库存食品失败:', e)
    ElMessage.error('加载库存食品失败')
  } finally {
    loadingInventory.value = false
  }
}

// 选择库存食品后填充表单
const handleSelectInventoryProduct = (row) => {
  isEditing.value = false
  showProductSelect.value = false

  // 计算总保质期和剩余日期
  let shelfLife = row.shelfLife ?? null
  let remainingShipDays = row.remainingShipDays ?? null
  if (row.manufactureDate && row.expiryDate) {
    const manufacture = new Date(row.manufactureDate)
    const expiry = new Date(row.expiryDate)
    const diffTime = expiry - manufacture
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24))
    if (diffDays > 0) {
      shelfLife = diffDays
    }
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    const expiryShip = new Date(row.expiryDate)
    expiryShip.setHours(0, 0, 0, 0)
    const remaining = Math.ceil((expiryShip - today) / (1000 * 60 * 60 * 24)) - 3
    remainingShipDays = remaining > 0 ? remaining : 0
  }

  // 用选中的食品填充表单
  Object.assign(productForm, {
    id: row.id,
    productId: row.id,  // 标记为从库存选择
    name: row.name || '',
    description: '',
    originalPrice: row.originalPrice || 0,
    currentPrice: row.currentPrice || row.originalPrice || 0,
    stock: row.stock || 0,
    categoryId: row.categoryId,
    status: 'on_sale',
    manufactureDate: row.manufactureDate || row.productionDate || '',
    expiryDate: row.expiryDate || '',
    shelfLife: shelfLife,
    batchNumber: row.batchNumber || '',
    useSuggestedPrice: false,
    remainingShipDays: remainingShipDays,
    hasSkus: !!row.skuId  // 如果有skuId则是规格食品
  })
  uploadedImages.value = []
  drawerVisible.value = true
}

const openEditDrawer = (product) => {
  isEditing.value = true
  originalProductData.value = { ...product }
  // 如果是规格食品，id应该是productId（真正的食品ID），而不是skuId
  const productId = product.hasSkus ? product.productId : product.id

  // 计算总保质期和剩余日期
  let shelfLife = product.shelfLife ?? null
  let remainingShipDays = product.remainingShipDays ?? null
  if (product.manufactureDate && product.expiryDate) {
    const manufacture = new Date(product.manufactureDate)
    const expiry = new Date(product.expiryDate)
    const diffTime = expiry - manufacture
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24))
    if (diffDays > 0) {
      shelfLife = diffDays
    }
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    const expiryShip = new Date(product.expiryDate)
    expiryShip.setHours(0, 0, 0, 0)
    const remaining = Math.ceil((expiryShip - today) / (1000 * 60 * 60 * 24)) - 3
    remainingShipDays = remaining > 0 ? remaining : 0
  }

  Object.assign(productForm, {
    id: productId,
    name: product.name,
    description: product.description || '',
    originalPrice: product.originalPrice || 0,
    currentPrice: product.currentPrice || 0,
    stock: product.stock || 0,
    categoryId: product.categoryId,
    status: product.status || 'on_sale',
    manufactureDate: product.manufactureDate || '',
    expiryDate: product.expiryDate || '',
    shelfLife: shelfLife,
    batchNumber: product.batchNumber || '',
    useSuggestedPrice: product.useSuggestedPrice || false,
    remainingShipDays: remainingShipDays,
    hasSkus: product.hasSkus || false,
    skuId: product.skuId || null,
    manufacturer: product.factoryManufacturer || product.manufacturer || ''
  })
  uploadedImages.value = product.images?.map(i => i.imageUrl) || []
  drawerVisible.value = true
}

const handleDrawerClose = () => {
  drawerVisible.value = false
  resetForm()
}

const resetForm = () => {
  productForm.id = null
  productForm.productId = null  // 从库存选择时的食品ID
  productForm.name = ''
  productForm.description = ''
  productForm.originalPrice = 0
  productForm.currentPrice = 0
  productForm.stock = 0
  productForm.categoryId = null
  productForm.status = 'on_sale'
  productForm.manufactureDate = ''
  productForm.expiryDate = ''
  productForm.shelfLife = null
  productForm.batchNumber = ''
  productForm.useSuggestedPrice = false
  productForm.remainingShipDays = null
  productForm.hasSkus = false
  productForm.skuId = null
  uploadedImages.value = []
  remainingShipDaysWarning.value = ''
}

// 日期变化时自动计算总保质期和剩余日期
const onDateChange = () => {
  if (productForm.manufactureDate && productForm.expiryDate) {
    const manufacture = new Date(productForm.manufactureDate)
    const expiry = new Date(productForm.expiryDate)
    const diffTime = expiry - manufacture
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24))
    if (diffDays > 0) {
      productForm.shelfLife = diffDays
    }
  }
  // 自动计算剩余可发货天数 = 过期日期 - 当前日期 - 3天配送
  if (productForm.expiryDate) {
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    const expiry = new Date(productForm.expiryDate)
    expiry.setHours(0, 0, 0, 0)
    const diffTime = expiry - today
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24)) - 3
    productForm.remainingShipDays = diffDays > 0 ? diffDays : 0
    onRemainingShipDaysChange(productForm.remainingShipDays)
  }
}

// 剩余发货日期变化时校验
const onRemainingShipDaysChange = (val) => {
  if (val !== null && val !== undefined) {
    if (val <= 7) {
      remainingShipDaysWarning.value = '【警告】剩余发货日期过短（≤7天），可能导致无法在过期前完成配送'
    } else {
      remainingShipDaysWarning.value = ''
    }
  } else {
    remainingShipDaysWarning.value = ''
  }
}

const triggerUpload = () => {
  fileInput.value?.click()
}

const handleFileChange = (e) => {
  const files = e.target.files
  if (files) {
    for (const file of files) {
      const reader = new FileReader()
      reader.onload = (res) => {
        uploadedImages.value.push(res.target.result)
      }
      reader.readAsDataURL(file)
    }
  }
  e.target.value = ''
}

const removeImage = (index) => {
  uploadedImages.value.splice(index, 1)
}

const handleSubmit = async () => {
  if (!productForm.name) {
    ElMessage.warning('请输入食品名称')
    return
  }
  if (productForm.currentPrice <= 0) {
    ElMessage.warning('请输入有效的售价')
    return
  }

  submitting.value = true
  try {
    // 先创建/更新食品
    const data = { ...productForm }
    // 如果食品有SKU（库存由规格管理），则不提交stock字段
    if (data.hasSkus) {
      delete data.stock
    }

    // 如果是编辑模式，且status没有改变，则不传递status避免触发上架验证
    if (isEditing.value && originalProductData.value) {
      if (data.status === originalProductData.value.status) {
        delete data.status
      }
      // 如果原状态是上架状态但表单状态被用户改了，才会传递status
      if (data.status === 'on_sale' && originalProductData.value.status === 'off_sale') {
        // 用户想把食品上架，会触发验证，这是正确的
      }
    }

    let productId = productForm.id

    if (isEditing.value) {
      await request.put(`/merchant/products/${productForm.id}`, data)
      productId = productForm.id
    } else {
      const res = await request.post('/merchant/products', data)
      productId = res.data?.id || res.data
    }

    // 上传新图片（base64格式的）
    const newImages = uploadedImages.value.filter(img => img.startsWith('data:'))
    for (const base64 of newImages) {
      // base64转成Blob
      const base64Data = base64.split(',')[1]
      const mimeType = base64.match(/data:([^;]+);/)?.[1] || 'image/jpeg'
      const byteCharacters = atob(base64Data)
      const byteNumbers = new Array(byteCharacters.length)
      for (let i = 0; i < byteCharacters.length; i++) {
        byteNumbers[i] = byteCharacters.charCodeAt(i)
      }
      const byteArray = new Uint8Array(byteNumbers)
      const blob = new Blob([byteArray], { type: mimeType })
      const file = new File([blob], 'image.jpg', { type: mimeType })

      const formData = new FormData()
      formData.append('file', file)
      await request.post(`/merchant/products/${productId}/upload-image`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
    }

    ElMessage.success(isEditing.value ? '食品更新成功' : '食品添加成功')
    handleDrawerClose()
    loadProducts()
  } catch (e) {
    console.error('Submit error:', e)
    ElMessage.error(isEditing.value ? '更新失败' : '添加失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async () => {
  try {
    await ElMessageBox.confirm(`确定删除食品「${productForm.name}」？此操作不可恢复！`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    submitting.value = true
    await request.delete(`/merchant/products/${productForm.id}`)
    ElMessage.success('删除成功')
    drawerVisible.value = false
    loadProducts()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  } finally {
    submitting.value = false
  }
}

const toggleProductStatus = async (product) => {
  const newStatus = product.status === 'on_sale' ? 'off_sale' : 'on_sale'
  try {
    // 如果是规格食品，调用SKU接口；否则调用食品接口
    if (product.hasSkus && product.skuId) {
      await request.put(`/merchant/skus/${product.skuId}`, { onSale: newStatus === 'on_sale' })
    } else {
      await request.put(`/merchant/products/${product.id}`, { status: newStatus })
    }
    ElMessage.success(newStatus === 'on_sale' ? '上架成功' : '下架成功')
    loadProducts()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const getStatusClass = (status) => {
  return status === 'on_sale' ? 'status-on-sale' : 'status-off-sale'
}

const getStatusText = (status) => {
  return status === 'on_sale' ? '销售中' : '已下架'
}

// 计算剩余天数
const calculateRemainingDays = (expiryDate) => {
  if (!expiryDate) return 0
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const expiry = new Date(expiryDate)
  expiry.setHours(0, 0, 0, 0)
  const diff = expiry - today
  return Math.ceil(diff / (1000 * 60 * 60 * 24))
}

// 排序通用函数
const applySorting = (records) => {
  if (sortBy.value === 'default') return records
  const sorted = [...records]
  if (sortBy.value === 'stock_asc') {
    sorted.sort((a, b) => (a.stock || 0) - (b.stock || 0))
  } else if (sortBy.value === 'stock_desc') {
    sorted.sort((a, b) => (b.stock || 0) - (a.stock || 0))
  } else if (sortBy.value === 'price_asc') {
    sorted.sort((a, b) => (a.currentPrice || 0) - (b.currentPrice || 0))
  } else if (sortBy.value === 'price_desc') {
    sorted.sort((a, b) => (b.currentPrice || 0) - (a.currentPrice || 0))
  } else if (sortBy.value === 'created_asc') {
    sorted.sort((a, b) => new Date(a.createdAt || 0) - new Date(b.createdAt || 0))
  } else if (sortBy.value === 'created_desc') {
    sorted.sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
  }
  return sorted
}

// 获取效期分级标签
const getExpiryTierLabel = (product) => {
  if (!product.expiryDate) return ''
  const days = calculateRemainingDays(product.expiryDate)
  if (days <= 7) return '即将过期（≤7天）'
  if (days <= 30) return '1个月内（8-30天）'
  if (days <= 90) return '1-3个月（31-90天）'
  return '充足（>90天）'
}

// 获取效期分级说明
const getExpiryTierDesc = (product) => {
  if (!product.expiryDate) return ''
  const days = calculateRemainingDays(product.expiryDate)
  if (days <= 7) return '剩余天数≤7天，食品即将过期，请尽快处理'
  if (days <= 30) return '剩余天数8-30天，食品进入临期阶段'
  if (days <= 90) return '剩余天数31-90天，食品保质期充足，可正常销售'
  return '剩余天数超过90天，保质期充足'
}

// 获取效期分级样式类
const getExpiryTierClass = (product) => {
  if (!product.expiryDate) return ''
  const days = calculateRemainingDays(product.expiryDate)
  if (days <= 7) return 'tier-urgent'
  if (days <= 30) return 'tier-1month'
  if (days <= 90) return 'tier-1-3months'
  return 'tier-long'
}

// 获取效期警告信息
const getExpiryWarning = (product) => {
  if (!product.expiryDate) return null
  const days = calculateRemainingDays(product.expiryDate)
  if (days <= 0) return '【已过期】请立即下架'
  if (days <= 3) return '【紧急】系统将在7天内自动下架'
  if (days <= 7) return '【即将过期】剩余' + days + '天'
  return null
}

// 效期定价计算器
const pricingCalc = computed(() => {
  if (!productForm.shelfLife || !productForm.expiryDate || !productForm.originalPrice) {
    return {
      remainingDays: calculateRemainingDays(productForm.expiryDate),
      priceRatio: 0,
      scenarios: [
        { label: '7折', price: '-' },
        { label: '8折', price: '-' },
        { label: '9折', price: '-' }
      ],
      warning: null,
      ruleText: '请先输入食品原价，系统将自动计算折扣方案'
    }
  }

  const remainingDays = calculateRemainingDays(productForm.expiryDate)
  if (remainingDays <= 0) {
    return { remainingDays: 0, priceRatio: 0, scenarios: [], warning: '食品已过期，无法定价' }
  }

  const ratio = Math.min((remainingDays / productForm.shelfLife) * 100, 100)
  const minPrice = productForm.originalPrice * 0.3
  const basePrice = productForm.originalPrice * (remainingDays / productForm.shelfLife) * 1.5

  // 生成多个折扣场景
  const scenarios = []
  const discounts = [7, 8, 9]
  for (const d of discounts) {
    const multiplier = d / 10
    const price = Math.max(basePrice * multiplier, minPrice * multiplier)
    scenarios.push({
      label: d + '折',
      price: price.toFixed(2)
    })
  }

  // 警告信息
  let warning = null
  if (remainingDays <= 7) {
    warning = '【即将过期】系统将在7天内自动下架'
  }

  // 定价规则说明
  const ruleText = `计算公式：售价 = 原价 × (剩余天数 / 总保质期) × 1.5
• 最低售价不低于原价的30%
• 剩余${remainingDays}天 / 总保质期${productForm.shelfLife}天 = ${ratio.toFixed(1)}%
• 建议价 = ¥${basePrice.toFixed(2)}（原价${productForm.originalPrice} × ${ratio.toFixed(1)}% × 1.5）`

  return {
    remainingDays,
    priceRatio: ratio.toFixed(1),
    scenarios,
    warning,
    ruleText
  }
})

// 应用定价场景
const applyPricingScenario = (price) => {
  if (price === '-' || price == null) return
  productForm.currentPrice = parseFloat(price)
}

onMounted(() => {
  loadProducts()
  loadCategories()
})

// 监听分类变化
watch(currentCategory, () => {
  page.value = 1
  loadProducts()
})

watch(sortBy, () => {
  page.value = 1
  loadProducts()
})
</script>

<style scoped>
.products-page {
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

.view-toggle {
  display: flex;
  gap: 12px;
  background: rgba(255,255,255,0.5);
  padding: 8px 14px;
  border-radius: 30px;
  border: 1px solid #cbd6bc;
}

.view-toggle i {
  padding: 6px 12px;
  border-radius: 20px;
  cursor: pointer;
  color: #6F8F6A;
  transition: all 0.2s;
}

.view-toggle i.active {
  background: #D9B382;
  color: #1F3A1F;
}

/* 操作栏 */
.action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 16px;
}

.search-wrapper {
  display: flex;
  align-items: center;
  background: rgba(255,255,255,0.6);
  backdrop-filter: blur(8px);
  border-radius: 48px;
  padding: 4px 4px 4px 20px;
  border: 1px solid #cbd6bc;
  min-width: 320px;
}

.search-wrapper i {
  color: #7A9A70;
}

.search-wrapper input {
  border: none;
  background: transparent;
  padding: 12px 10px;
  font-size: 1rem;
  outline: none;
  min-width: 200px;
  color: #1F3A2C;
}

.search-wrapper button {
  background: #D9B382;
  border: none;
  padding: 10px 20px;
  border-radius: 40px;
  font-weight: 600;
  color: #1F3A1F;
  cursor: pointer;
  transition: 0.2s;
  display: flex;
  align-items: center;
  gap: 6px;
}

.search-wrapper button:hover {
  background: #c9a372;
}

.filter-tabs {
  display: flex;
  gap: 10px;
}

.filter-tab {
  padding: 8px 18px;
  background: rgba(255,255,245,0.6);
  border-radius: 40px;
  border: 1px solid #b7c6a4;
  color: #2C5438;
  cursor: pointer;
  transition: 0.2s;
  font-weight: 500;
  font-size: 0.9rem;
}

.filter-tab:hover {
  background: rgba(220, 200, 170, 0.5);
}

.filter-tab.active {
  background: #cbb288;
  border-color: #b28b5a;
  color: #1F2F1A;
}

.btn-primary {
  background: #5F8B4C;
  border: none;
  padding: 12px 24px;
  border-radius: 40px;
  font-weight: 600;
  color: white;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.2s;
  border: 1px solid #a2bf91;
}

.btn-primary:hover {
  background: #4f7a3e;
  box-shadow: 0 6px 12px -4px #60834e;
}

/* 食品卡片网格 */
.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.product-card {
  background: rgba(255, 255, 255, 0.55);
  backdrop-filter: blur(8px);
  border-radius: 28px;
  padding: 1.2rem;
  border: 1px solid rgba(160, 180, 130, 0.3);
  box-shadow: 0 12px 20px -10px rgba(40, 70, 20, 0.08);
  transition: all 0.2s;
  display: flex;
  flex-direction: column;
}

.product-card:hover {
  background: rgba(255,255,250,0.7);
  transform: translateY(-3px);
  box-shadow: 0 16px 28px -10px rgba(40, 70, 20, 0.12);
}

.card-img {
  height: 150px;
  background: linear-gradient(145deg, #e2ecda, #cbdcc0);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #446A44;
  font-size: 2.8rem;
  margin-bottom: 14px;
  border: 1px solid #bdd0af;
  overflow: hidden;
}

.product-title {
  font-weight: 700;
  font-size: 1.1rem;
  color: #1F4025;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.product-spec {
  font-size: 0.85rem;
  color: #7A8F6E;
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.product-price {
  color: #B77F41;
  font-weight: 700;
  font-size: 1.3rem;
  margin: 4px 0;
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.original-price {
  font-size: 0.85rem;
  text-decoration: line-through;
  color: #7A8F6E;
  font-weight: 400;
}

.product-meta {
  display: flex;
  justify-content: space-between;
  color: #4A6F4A;
  font-size: 0.85rem;
  margin: 6px 0;
}

.product-status {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.status-badge {
  background: #e6d5b8;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.8rem;
  color: #5a4a30;
}

.status-badge.status-on-sale {
  background: #d4e8cb;
  color: #3a5a2a;
}

.status-badge.status-off-sale {
  background: #e0d8cc;
  color: #6a5a4a;
}

.stock-warning {
  color: #c07c4a;
  font-size: 0.8rem;
}

.stock-danger {
  color: #c05050;
  font-size: 0.8rem;
}

/* 效期分级标签 */
.expiry-tier-wrapper {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 6px;
}

.expiry-tier-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 0.75rem;
  font-weight: 600;
  white-space: nowrap;
}

.tier-info-icon {
  color: #888;
  cursor: pointer;
  font-size: 0.85rem;
}

.tier-info-icon:hover {
  color: #4a6a4a;
}

.expiry-tier-badge.tier-urgent {
  background: #ffe0e0;
  color: #c03030;
}

.expiry-tier-badge.tier-1month {
  background: #fff3e0;
  color: #c07030;
}

.expiry-tier-badge.tier-1-3months {
  background: #fff8e0;
  color: #a08020;
}

.expiry-tier-badge.tier-long {
  background: #e8f5e0;
  color: #508030;
}

/* 效期警告 */
.expiry-warning {
  margin-top: 6px;
  padding: 6px 10px;
  background: #fff3e0;
  border-radius: 8px;
  color: #c05020;
  font-size: 0.75rem;
}

.card-actions {
  display: flex;
  gap: 10px;
  margin-top: auto;
}

.btn-icon {
  flex: 1;
  padding: 8px;
  border-radius: 30px;
  border: 1px solid #bccdae;
  background: rgba(250, 245, 230, 0.7);
  color: #2A4E2A;
  cursor: pointer;
  text-align: center;
  transition: 0.2s;
  font-size: 0.85rem;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.btn-icon:hover {
  background: #e4d6bd;
}

/* 食品选择对话框 */
.product-select-dialog :deep(.el-dialog__body) {
  padding: 20px;
}

.product-select-tip {
  background: rgba(220, 235, 210, 0.5);
  border-radius: 16px;
  padding: 12px 16px;
  margin-bottom: 16px;
  color: #3A623D;
  font-size: 0.9rem;
  display: flex;
  align-items: center;
  gap: 8px;
}

.product-select-tip i {
  color: #5F8B4C;
}

.product-select-list {
  max-height: 500px;
  overflow-y: auto;
}

.product-select-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  background: #fff;
  border: 1px solid #e8e4dc;
  border-radius: 16px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.product-select-card:hover {
  border-color: #27ae60;
  background: #f8faf6;
  box-shadow: 0 4px 12px rgba(39, 174, 96, 0.15);
}

.product-select-card.card-disabled {
  opacity: 0.6;
  cursor: not-allowed;
  background: #f5f5f5;
}

.product-select-card.card-disabled:hover {
  border-color: #e8e4dc;
  background: #f5f5f5;
  box-shadow: none;
}

.added-tag {
  display: inline-block;
  margin-left: 8px;
  padding: 2px 8px;
  background: #e0e0e0;
  color: #888;
  border-radius: 10px;
  font-size: 0.75rem;
  font-weight: normal;
  vertical-align: middle;
}

.card-main {
  flex: 1;
}

.card-name {
  font-size: 1.1rem;
  font-weight: 600;
  color: #2C3E2D;
  margin-bottom: 8px;
}

.card-info {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.info-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 0.85rem;
  color: #6B7B6B;
  background: #f5f7f2;
  padding: 4px 10px;
  border-radius: 8px;
}

.info-tag i {
  color: #8BA88B;
  font-size: 0.8rem;
}

.card-action {
  margin-left: 20px;
}

.empty-inventory {
  text-align: center;
  padding: 60px 20px;
  color: #6F8F6A;
}

.empty-inventory i {
  display: block;
  margin-bottom: 16px;
}

.empty-inventory .tip-sub {
  font-size: 0.85rem;
  color: #95ab88;
  margin-top: 8px;
}

.empty-tip {
  grid-column: 1 / -1;
  text-align: center;
  padding: 60px 20px;
  color: #6F8F6A;
}

/* 列表视图 */
.list-table-container {
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(8px);
  border-radius: 28px;
  padding: 1.5rem;
  border: 1px solid rgba(170,190,140,0.2);
  margin-bottom: 24px;
}

.product-info-cell {
  display: flex;
  align-items: center;
}

.no-image-icon {
  width: 50px;
  height: 50px;
  background: #d9e3cf;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 10px;
  color: #446A44;
}

.product-name-cell {
  font-weight: 500;
  color: #1F4025;
}

.price-cell {
  color: #B77F41;
  font-weight: 600;
}

.original-price-cell {
  color: #7A8F6E;
  text-decoration: line-through;
  font-size: 0.85rem;
  margin-left: 6px;
}

/* SKU列表样式 */
.sku-spec,
.sku-manufacturer {
  color: #1F4025;
  font-size: 0.9rem;
}

.sku-spec.sku-diff,
.sku-manufacturer.sku-diff {
  color: #B77F41;
  font-weight: 600;
}

.price-input-cell {
  display: flex;
  align-items: center;
  gap: 4px;
}

.price-symbol {
  color: #B77F41;
  font-weight: 600;
}

.price-input {
  width: 80px;
  padding: 4px 8px;
  border: 1px solid #d4c8a8;
  border-radius: 8px;
  background: rgba(255, 255, 250, 0.6);
  font-size: 0.9rem;
  color: #1F4025;
  text-align: center;
}

.price-input:focus {
  outline: none;
  border-color: #B77F41;
  background: #fff;
}

.stock-low {
  color: #c07c4a;
}

.stock-zero {
  color: #c05050;
}

.action-icon {
  margin-right: 16px;
  cursor: pointer;
  color: #5F8B4C;
  font-size: 1.1rem;
  transition: color 0.2s;
}

.action-icon:hover {
  color: #3a6a2a;
}

.action-icon.delete {
  color: #c05050;
}

.action-icon.delete:hover {
  color: #a03030;
}

.action-icon.edit {
  color: #5F8B4C;
}

.action-icon.edit:hover {
  color: #3a6a2a;
}

/* 分页 */
.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0;
}

.sku-total {
  color: #6F8F6A;
  font-size: 0.9rem;
}

/* 抽屉表单 */
.drawer-form {
  padding: 0 20px;
}

.form-group {
  margin-bottom: 20px;
}

.form-row {
  display: flex;
  gap: 16px;
}

.form-row .form-group {
  flex: 1;
}

.form-label {
  font-weight: 600;
  color: #2E5432;
  display: block;
  margin-bottom: 8px;
  font-size: 0.9rem;
}

.required {
  color: #c05050;
}

.field-hint {
  display: block;
  margin-top: 4px;
  font-size: 0.75rem;
  color: #8a9a7a;
}

.expiry-tip {
  margin-top: 8px;
  padding: 10px 12px;
  background: #f0f7ff;
  border: 1px solid #b3d4fc;
  border-radius: 6px;
  font-size: 0.8rem;
  color: #56739a;
  line-height: 1.5;
}

.expiry-tip i {
  margin-right: 4px;
  color: #409eff;
}

.display-value {
  padding: 10px 16px;
  background: rgba(255, 255, 250, 0.6);
  border: 1.5px solid #b6caa8;
  border-radius: 24px;
  font-size: 0.95rem;
  color: #1F3C20;
  min-height: 18px;
}

.display-value.value-warning {
  border-color: #e6a23c;
  background: rgba(255, 245, 230, 0.6);
  color: #b26400;
}

.field-warning {
  margin-top: 8px;
  padding: 8px 12px;
  background: #fff3e0;
  border-radius: 8px;
  color: #c05020;
  font-size: 0.8rem;
  display: flex;
  align-items: center;
  gap: 6px;
}

/* 售价定价工具 */
.pricing-calculator {
  background: linear-gradient(145deg, #f5f2eb, #e8e4d8);
  border-radius: 20px;
  padding: 16px;
  margin-bottom: 20px;
  border: 1px solid #d4c8a8;
}

.calc-header {
  font-weight: 600;
  color: #5a4a30;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.calc-rule {
  background: rgba(255,255,255,0.5);
  border-radius: 12px;
  padding: 10px 14px;
  margin-bottom: 12px;
}

.rule-title {
  font-weight: 600;
  color: #5a4a30;
  margin-bottom: 6px;
  font-size: 0.85rem;
  display: flex;
  align-items: center;
  gap: 6px;
}

.rule-text {
  font-size: 0.8rem;
  color: #6a5a4a;
  white-space: pre-line;
  line-height: 1.6;
}

.calc-result {
  background: rgba(255,255,255,0.6);
  border-radius: 12px;
  padding: 12px;
  margin-bottom: 12px;
}

.calc-info {
  display: flex;
  align-items: baseline;
  gap: 4px;
  flex-wrap: wrap;
}

.calc-label {
  color: #6a5a4a;
  font-size: 0.9rem;
}

.calc-value {
  font-weight: 600;
  color: #4a3a2a;
}

.calc-value.highlight {
  font-size: 1.4rem;
  color: #B77F41;
}

.calc-ratio {
  margin-top: 8px;
  color: #7a6a5a;
  font-size: 0.85rem;
}

.calc-ratio strong {
  color: #B77F41;
}

.calc-scenarios {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.scenario-item {
  flex: 1;
  min-width: 70px;
  background: rgba(255,255,255,0.7);
  border: 1px solid #c8b898;
  border-radius: 12px;
  padding: 8px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
}

.scenario-item:hover {
  background: #e8e0c8;
  border-color: #b8a878;
}

.scenario-item.active {
  background: #D9B382;
  border-color: #b89060;
}

.scenario-item.disabled {
  cursor: default;
  opacity: 0.5;
}

.scenario-item.disabled:hover {
  background: rgba(255,255,255,0.7);
  border-color: #c8b898;
}

.scenario-label {
  display: block;
  font-size: 0.8rem;
  color: #6a5a4a;
}

.scenario-price {
  display: block;
  font-weight: 700;
  color: #4a3a2a;
  font-size: 0.95rem;
  margin-top: 4px;
}

.calc-warning {
  margin-top: 12px;
  padding: 8px 12px;
  background: #fff3e0;
  border-radius: 8px;
  color: #c05020;
  font-size: 0.85rem;
}

.calc-options {
  margin-top: 12px;
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.upload-area {
  border: 2px dashed #a6bb94;
  border-radius: 16px;
  padding: 24px;
  text-align: center;
  background: #f1f5ea;
  color: #4F7350;
  cursor: pointer;
  transition: all 0.2s;
}

.upload-area:hover {
  border-color: #8db384;
  background: #e8f0e2;
}

.upload-tip {
  font-size: 0.8rem;
  color: #7a9a6a;
  margin-top: 8px;
  display: block;
}

.uploaded-images {
  display: flex;
  gap: 10px;
  margin-top: 12px;
  flex-wrap: wrap;
}

.uploaded-item {
  position: relative;
}

.remove-img {
  position: absolute;
  top: -6px;
  right: -6px;
  width: 18px;
  height: 18px;
  background: #c05050;
  color: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 0.7rem;
}

.drawer-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 20px;
  border-top: 1px solid #e8e4d8;
}

.drawer-footer .footer-right {
  display: flex;
  gap: 12px;
}

/* Element Plus 覆盖 */
:deep(.el-table) {
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
}

:deep(.el-table th.el-table__cell) {
  background: rgba(180, 200, 150, 0.15) !important;
  font-weight: 600;
}

:deep(.el-table td.el-table__cell) {
  border-bottom: 1px solid rgba(200, 210, 180, 0.3) !important;
}

:deep(.el-table__row:hover > td) {
  background: rgba(235, 245, 220, 0.3) !important;
}

:deep(.el-pagination) {
  justify-content: flex-end;
}

:deep(.el-pagination button),
:deep(.el-pager li) {
  background: rgba(255,255,240,0.6);
  border: 1px solid #b7c6a4;
  border-radius: 20px;
}

:deep(.el-pager li.is-active) {
  background: #D9B382 !important;
  border-color: #b3894b !important;
}

@media (max-width: 768px) {
  .action-bar {
    flex-direction: column;
    align-items: stretch;
  }

  .search-wrapper {
    min-width: unset;
    width: 100%;
  }

  .filter-tabs {
    flex-wrap: wrap;
  }

  .product-grid {
    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  }
}
</style>
