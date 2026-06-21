<template>
  <div class="inventory-page">
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
    </div>

    <div class="page-content">
      <!-- 页面标题 -->
      <div class="page-header">
        <div class="page-title">
          <i class="fas fa-warehouse"></i> 库存管理 · 多规格多品牌
        </div>
        <div class="shop-name">
          <i class="fas fa-store"></i> {{ merchantName }}
        </div>
      </div>

      <!-- 统计卡片 -->
      <div class="stats-grid">
        <div class="stat-card">
          <div class="stat-icon"><i class="fas fa-cubes"></i></div>
          <div class="stat-info">
            <h3>总库存食品</h3>
            <div class="stat-number">{{ stats.totalProducts }}</div>
          </div>
        </div>
      </div>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <div class="filter-group">
          <span class="filter-label">状态：</span>
          <div class="filter-tabs">
            <span
              v-for="tab in statusTabs"
              :key="tab.value"
              class="filter-tab"
              :class="{ active: currentStatus === tab.value }"
              @click="changeStatus(tab.value)"
            >
              {{ tab.label }}
            </span>
          </div>
        </div>
        <div class="filter-group">
          <span class="filter-label">分类：</span>
          <el-select v-model="currentCategory" placeholder="全部" size="default" style="width: 140px;">
            <el-option label="全部" value="" />
            <el-option v-for="cat in categories" :key="cat.id" :label="cat.name" :value="cat.id" />
          </el-select>
        </div>
        <div class="search-box">
          <i class="fas fa-search search-icon"></i>
          <input
            v-model="searchKeyword"
            type="text"
            placeholder="规格 / 品牌 / 规格编码 / 批次"
            @keyup.enter="loadInventory"
          />
          <button @click="loadInventory">搜索</button>
        </div>
      </div>

      <!-- 操作栏 -->
      <div class="action-bar">
        <button class="btn-primary" @click="openInDrawer">
          <i class="fas fa-arrow-down"></i> 入库
        </button>
        <button class="btn-outline" @click="openOutDrawer">
          <i class="fas fa-arrow-up"></i> 出库
        </button>
      </div>

      <!-- 表格 - 批次维度显示 -->
      <div class="table-wrapper">
        <table>
          <thead>
            <tr>
              <th class="col-index">序号</th>
              <th class="col-name">食品名称</th>
              <th class="col-spec">规格</th>
              <th class="col-brand">品牌</th>
              <th class="col-batch">批次号</th>
              <th class="col-mfg">生产日期</th>
              <th class="col-exp">保质期至</th>
              <th class="col-stock">库存</th>
              <th class="col-action">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(item, index) in inventoryList" :key="item.id">
              <td class="col-index index-cell">{{ (currentPage - 1) * pageSize + index + 1 }}</td>
              <td class="col-name">
                <div class="product-cell">
                  <div class="product-img">
                    <i class="fas fa-box"></i>
                  </div>
                  <span>{{ item.name }}</span>
                </div>
              </td>
              <td class="col-spec">
                <span :class="['spec-text', { 'spec-diff': hasMultipleSpecs(item) }]">
                  {{ item.spec || '-' }}{{ item.specUnit || '' }}
                </span>
              </td>
              <td class="col-brand">
                <span :class="['manufacturer-text', { 'manufacturer-diff': hasMultipleManufacturers(item) }]">
                  {{ item.manufacturer || '-' }}
                </span>
              </td>
              <td class="col-batch">{{ item.batchNumber || '-' }}</td>
              <td class="col-mfg">{{ item.manufactureDate || '-' }}</td>
              <td class="col-exp">
                <div class="expiry-cell">
                  <span>{{ item.expiryDate || '-' }}</span>
                </div>
              </td>
              <td class="col-stock">
                <strong :class="['stock-num', getStockClass(item)]">{{ item.stock }}</strong>
              </td>
              <td class="col-action">
                <div class="action-group">
                  <span class="btn-action" @click="openDetailDrawer(item)">
                    <i class="fas fa-eye"></i>详情
                  </span>
                  <span class="btn-action" @click="openOutDrawerForItem(item)">
                    <i class="fas fa-minus"></i>出库
                  </span>
                  <span class="btn-action text-danger" @click="handleDeleteItem(item)">
                    <i class="fas fa-trash-alt"></i>删除
                  </span>
                </div>
              </td>
            </tr>
            <tr v-if="inventoryList.length === 0">
              <td colspan="9" class="empty-cell">暂无数据</td>
            </tr>
          </tbody>
        </table>

        <!-- 分页 -->
        <div class="pagination" v-if="total > 0">
          <div
            v-for="p in totalPages"
            :key="p"
            class="page-item"
            :class="{ active: currentPage === p }"
            @click="changePage(p)"
          >
            {{ p }}
          </div>
        </div>
      </div>
    </div>

    <!-- 入库/出库抽屉 -->
    <div class="drawer-overlay" :class="{ show: showDrawer }" @click="closeDrawer">
      <div class="drawer" @click.stop>
        <div class="drawer-header">
          <span class="drawer-title">{{ isInBound ? '入库登记' : '出库登记' }}</span>
          <span class="close-btn" @click="closeDrawer">&times;</span>
        </div>
        <div class="drawer-body">
          <!-- 入库模式切换：选择食品 vs 新建食品档案 -->
          <template v-if="isInBound">
            <div class="form-item">
              <div class="mode-toggle">
                <span class="toggle-label">入库模式：</span>
                <span
                  class="toggle-btn"
                  :class="{ active: !isCreatingNewProduct }"
                  @click="isCreatingNewProduct = false"
                >
                  选择已有食品
                </span>
                <span
                  class="toggle-btn"
                  :class="{ active: isCreatingNewProduct }"
                  @click="isCreatingNewProduct = true; ioForm.productId = null; ioForm.name = ''"
                >
                  新建食品档案
                </span>
              </div>
            </div>

            <!-- 选择已有食品 -->
            <div v-if="!isCreatingNewProduct" class="form-item">
              <label>选择食品</label>
              <el-select v-model="ioForm.productId" placeholder="请选择食品" filterable style="width: 100%;" @change="onProductSelectForSku">
                <el-option
                  v-for="p in productOptions"
                  :key="p.id"
                  :label="p.name"
                  :value="p.id"
                />
              </el-select>
            </div>

            <!-- 新建食品档案 -->
            <div v-else class="create-product-form">
              <div class="form-item">
                <label>食品名称 <span class="required">*</span></label>
                <input v-model="ioForm.name" class="form-input" placeholder="输入食品名称" />
              </div>
              <div class="form-item">
                <label>商品分类</label>
                <el-select v-model="ioForm.categoryId" placeholder="选择分类（可选）" clearable style="width: 100%;">
                  <el-option
                    v-for="cat in categories"
                    :key="cat.id"
                    :label="cat.name"
                    :value="cat.id"
                  />
                </el-select>
              </div>
              <div class="form-tip">
                <i class="fas fa-info-circle"></i>
                新建食品将自动同步至【食品管理】模块
              </div>
              <div class="form-tip batch-tip">
                <i class="fas fa-barcode"></i>
                批次号将在入库完成后由系统自动生成
              </div>
            </div>
          </template>

          <!-- 出库模式：只能选择已有食品 -->
          <template v-else>
            <div class="form-item">
              <label>选择食品</label>
              <el-select v-model="ioForm.productId" placeholder="请选择食品" filterable style="width: 100%;" @change="onProductSelectForSku">
                <el-option
                  v-for="p in productOptions"
                  :key="p.id"
                  :label="p.name"
                  :value="p.id"
                />
              </el-select>
            </div>
            <!-- SKU选择（如果食品有SKU） -->
            <div v-if="skuOptions.length > 0" class="form-item">
              <label>选择规格</label>
              <el-select v-model="ioForm.skuId" placeholder="请选择具体SKU" filterable style="width: 100%;">
                <el-option
                  v-for="sku in skuOptions"
                  :key="sku.id"
                  :label="`${sku.spec || ''}${sku.specUnit || ''} / ${sku.manufacturer || ''} (库存: ${sku.stock})`"
                  :value="sku.id"
                />
              </el-select>
            </div>
          </template>

          <div class="form-item">
            <label>生产日期</label>
            <el-date-picker
              v-model="ioForm.manufactureDate"
              type="date"
              placeholder="选择生产日期"
              style="width: 100%;"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
            />
          </div>
          <div class="form-item">
            <label>过期日期 <span v-if="isInBound && isCreatingNewProduct" class="required">*</span></label>
            <el-date-picker
              v-model="ioForm.expiryDate"
              type="date"
              placeholder="选择过期日期"
              style="width: 100%;"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
            />
          </div>
          <!-- SKU相关字段 -->
          <div class="form-row" style="display: flex; gap: 12px;" v-if="isCreatingNewProduct">
            <div class="form-item" style="flex: 1;">
              <label>规格</label>
              <div style="display: flex; gap: 8px;">
                <input v-model="ioForm.spec" class="form-input" placeholder="如：500" style="flex: 1;" />
                <select v-model="ioForm.specUnit" class="form-input" style="width: 90px;">
                  <option value="" disabled>单位</option>
                  <option value="袋">袋</option>
                  <option value="盒">盒</option>
                  <option value="瓶">瓶</option>
                  <option value="罐">罐</option>
                  <option value="桶">桶</option>
                  <option value="个">个</option>
                  <option value="提">提</option>
                  <option value="排">排</option>
                  <option value="件">件</option>
                  <option value="套">套</option>
                  <option value="包">包</option>
                  <option value="箱">箱</option>
                </select>
              </div>
            </div>
            <div class="form-item" style="flex: 1;" v-if="isCreatingNewProduct">
              <label>品牌</label>
              <input v-model="ioForm.manufacturer" class="form-input" placeholder="如：伊利、蒙牛" />
            </div>
          </div>
          <div class="form-item" v-if="isCreatingNewProduct">
            <label>厂家</label>
            <input v-model="ioForm.factoryManufacturer" class="form-input" placeholder="请输入厂家/生产商" style="width: 100%;" />
          </div>
          <div class="form-item">
            <label>{{ isInBound ? '入库' : '出库' }}数量</label>
            <input
              v-model.number="ioForm.quantity"
              type="number"
              class="form-input"
              :placeholder="isInBound ? '入库数量' : '出库数量'"
              min="1"
            />
          </div>
          <button class="btn-primary" style="width: 100%; margin-top: 16px;" @click="submitIO">
            确认{{ isInBound ? '入库' : '出库' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 详情抽屉 -->
    <div class="drawer-overlay" :class="{ show: showDetailDrawer }" @click="closeDetailDrawer">
      <div class="drawer detail-drawer" @click.stop>
        <div class="drawer-header">
          <span class="drawer-title"><i class="fas fa-info-circle"></i> 批次详情</span>
          <div class="drawer-header-actions">
            <button v-if="!isEditingDetail" class="btn-edit" @click="startEditDetail">
              <i class="fas fa-edit"></i> 编辑
            </button>
            <template v-else>
              <button class="btn-cancel" @click="cancelEditDetail">
                <i class="fas fa-times"></i> 取消
              </button>
              <button class="btn-save" @click="saveEditDetail">
                <i class="fas fa-check"></i> 保存
              </button>
            </template>
            <span class="close-btn" @click="closeDetailDrawer">&times;</span>
          </div>
        </div>
        <div class="drawer-body" v-if="detailItem">
          <!-- 基本信息区 -->
          <div class="detail-section">
            <div class="detail-section-title">基本信息</div>
            <div class="detail-row">
              <span class="detail-label">食品名称</span>
              <input v-if="isEditingDetail" v-model="editForm.name" class="detail-input" placeholder="食品名称" />
              <span v-else class="detail-value">{{ detailItem.name }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">规格</span>
              <input v-if="isEditingDetail" v-model="editForm.spec" class="detail-input" placeholder="规格（如：500）" />
              <span v-else class="detail-value">{{ detailItem.spec || '-' }}{{ detailItem.specUnit || '' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">规格单位</span>
              <input v-if="isEditingDetail" v-model="editForm.specUnit" class="detail-input" placeholder="单位（如：g、ml）" />
              <span v-else class="detail-value">{{ detailItem.specUnit || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">品牌</span>
              <input v-if="isEditingDetail" v-model="editForm.manufacturer" class="detail-input" placeholder="品牌" />
              <span v-else class="detail-value">{{ detailItem.manufacturer || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">厂家</span>
              <input v-if="isEditingDetail" v-model="editForm.factoryManufacturer" class="detail-input" placeholder="厂家" />
              <span v-else class="detail-value">{{ detailItem.factoryManufacturer || '-' }}</span>
            </div>
          </div>

          <!-- 批次信息区 -->
          <div class="detail-section">
            <div class="detail-section-title">批次信息</div>
            <div class="detail-row">
              <span class="detail-label">批次号</span>
              <span class="detail-value">{{ detailItem.batchNumber || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">生产日期</span>
              <input v-if="isEditingDetail" v-model="editForm.manufactureDate" type="date" class="detail-input" />
              <span v-else class="detail-value">{{ detailItem.manufactureDate || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">保质期至</span>
              <input v-if="isEditingDetail" v-model="editForm.expiryDate" type="date" class="detail-input" />
              <span v-else class="detail-value">{{ detailItem.expiryDate || '-' }}</span>
            </div>
            <div class="detail-row" v-if="detailItem.remainingDays !== null && detailItem.remainingDays !== undefined">
              <span class="detail-label">剩余效期</span>
              <span class="detail-value" :class="getRemainingDaysClass(detailItem.remainingDays)">
                {{ detailItem.remainingDays > 0 ? `${detailItem.remainingDays}天` : '已过期' }}
              </span>
            </div>
          </div>

          <!-- 库存信息区 -->
          <div class="detail-section">
            <div class="detail-section-title">库存信息</div>
            <div class="detail-row">
              <span class="detail-label">当前库存</span>
              <input v-if="isEditingDetail" v-model.number="editForm.stock" type="number" class="detail-input" min="0" />
              <span v-else class="detail-value stock-value" :class="getStockClass(detailItem)">{{ detailItem.stock }}</span>
            </div>
          </div>

          <!-- 价格信息区 -->
          <div class="detail-section" v-if="detailItem.originalPrice || detailItem.currentPrice || isEditingDetail">
            <div class="detail-section-title">价格信息</div>
            <div class="detail-row">
              <span class="detail-label">原价</span>
              <input v-if="isEditingDetail" v-model.number="editForm.originalPrice" type="number" step="0.01" class="detail-input" placeholder="原价" />
              <span v-else class="detail-value price-original">¥{{ detailItem.originalPrice || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">现价</span>
              <input v-if="isEditingDetail" v-model.number="editForm.currentPrice" type="number" step="0.01" class="detail-input" placeholder="现价" />
              <span v-else class="detail-value price-current">¥{{ detailItem.currentPrice || '-' }}</span>
            </div>
          </div>

          <!-- 时间信息区 -->
          <div class="detail-section">
            <div class="detail-section-title">时间信息</div>
            <div class="detail-row">
              <span class="detail-label">创建时间</span>
              <span class="detail-value">{{ detailItem.createdAt || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">最后更新</span>
              <span class="detail-value">{{ detailItem.updatedAt || '-' }}</span>
            </div>
          </div>

          <!-- 操作按钮 -->
          <div class="detail-actions" v-if="!isEditingDetail">
            <button class="btn-outline" @click="closeDetailDrawer">关闭</button>
            <button class="btn-danger" @click="handleDeleteFromDetail">删除</button>
          </div>
          <div class="detail-actions" v-else>
            <button class="btn-outline" @click="cancelEditDetail">取消</button>
            <button class="btn-primary" @click="saveEditDetail">
              <i class="fas fa-check"></i> 保存
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

// 状态选项
const statusTabs = [
  { label: '全部', value: 'all' }
]

// 数据
const inventoryList = ref([])
const categories = ref([])
const productOptions = ref([])
const skuOptions = ref([])  // 食品的SKU列表
const stats = ref({
  totalProducts: 0,
  expiringCount: 0,
  turnoverRate: 0,
  warningCount: 0
})
const merchantName = ref('')

// 筛选
const currentStatus = ref('all')
const currentCategory = ref('')
const searchKeyword = ref('')

// 分页
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 抽屉
const showDrawer = ref(false)
const isInBound = ref(true)
const isCreatingNewProduct = ref(false)  // 入库时是否新建食品档案
const ioForm = ref({
  productId: null,
  skuId: null,       // SKU ID（出库时选择具体SKU）
  name: '',          // 新建食品时使用
  categoryId: null,  // 新建食品时使用
  batchNumber: '',
  manufactureDate: '',
  expiryDate: '',
  quantity: 0,
  remark: '',
  spec: '',          // 规格值
  specUnit: '',      // 规格单位
  manufacturer: '',  // 品牌
  factoryManufacturer: ''   // 厂家
})

// 详情抽屉
const showDetailDrawer = ref(false)
const detailItem = ref(null)
const isEditingDetail = ref(false)
const editForm = ref({
  name: '',
  spec: '',
  specUnit: '',
  manufacturer: '',
  factoryManufacturer: '',
  originalPrice: null,
  currentPrice: null
})

// 用于追踪同一食品的不同规格/品牌（用于高亮显示）
const productSpecsMap = ref({})
const productManufacturersMap = ref({})

const totalPages = computed(() => Math.ceil(total.value / pageSize.value))

// 获取库存样式
const getStockClass = (item) => {
  if (item.stock <= 0) return 'stock-danger'
  if (item.stock <= item.stockWarning) return 'stock-warning'
  return 'stock-normal'
}

// 获取剩余天数样式
const getRemainingDaysClass = (days) => {
  if (days <= 0) return 'text-danger'
  if (days <= 7) return 'text-warning'
  if (days <= 30) return 'text-muted'
  return 'text-normal'
}

// 判断是否有多个规格（用于高亮同一食品的不同规格）
const hasMultipleSpecs = (item) => {
  const specs = productSpecsMap.value[item.productId]
  return specs && specs > 1
}

// 判断是否有多个品牌（用于高亮同一食品的不同品牌）
const hasMultipleManufacturers = (item) => {
  const manufacturers = productManufacturersMap.value[item.productId]
  return manufacturers && manufacturers > 1
}

// 加载库存数据（基于SKU的批次数据）
const loadInventory = async () => {
  try {
    const params = {
      page: currentPage.value,
      pageSize: pageSize.value
    }
    if (currentStatus.value !== 'all') {
      params.status = currentStatus.value
    }
    if (currentCategory.value) {
      params.categoryId = Number(currentCategory.value)
    }
    if (searchKeyword.value) {
      params.keyword = searchKeyword.value
    }

    // 同时加载SKU列表（用于批次维度展示）
    const res = await request.get('/merchant/sku-list', { params })
    if (res.data && Array.isArray(res.data)) {
      inventoryList.value = res.data || []
      // 计算总数（如果API不返回总数，使用列表长度）
      total.value = res.data.length || 0
    } else if (res.data && res.data.records) {
      inventoryList.value = res.data.records || []
      total.value = res.data.total || 0
    }

    // 统计同食品的不同规格/品牌数量（用于高亮）
    buildSpecManufacturerMap()
  } catch (e) {
    console.error('加载库存失败:', e)
    // 如果SKU接口失败，尝试用旧接口
    try {
      const fallbackParams = {
        page: currentPage.value,
        pageSize: pageSize.value
      }
      if (currentStatus.value !== 'all') {
        fallbackParams.status = currentStatus.value
      }
      if (currentCategory.value) {
        fallbackParams.categoryId = currentCategory.value
      }
      if (searchKeyword.value) {
        fallbackParams.keyword = searchKeyword.value
      }
      const fallbackRes = await request.get('/merchant/inventory', { params: fallbackParams })
      if (fallbackRes.data) {
        inventoryList.value = fallbackRes.data.records || []
        total.value = fallbackRes.data.total || 0
      }
    } catch (e2) {
      console.error('备用库存接口也失败:', e2)
    }
  }
}

// 构建规格/品牌数量映射（用于高亮显示）
const buildSpecManufacturerMap = () => {
  const specsMap = {}
  const manufacturersMap = {}

  inventoryList.value.forEach(item => {
    if (item.productId) {
      // 统计规格
      if (item.spec) {
        const key = `${item.productId}_spec_${item.spec}`
        specsMap[key] = (specsMap[key] || 0) + 1
      }
      // 统计品牌
      if (item.manufacturer) {
        const key = `${item.productId}_manufacturer_${item.manufacturer}`
        manufacturersMap[key] = (manufacturersMap[key] || 0) + 1
      }
    }
  })

  // 合并统计（计算每个食品每种规格/品牌的出现次数）
  productSpecsMap.value = {}
  productManufacturersMap.value = {}

  inventoryList.value.forEach(item => {
    if (item.productId && item.spec) {
      const specKey = `${item.productId}_${item.spec}`
      productSpecsMap.value[specKey] = (productSpecsMap.value[specKey] || 0) + 1
    }
    if (item.productId && item.manufacturer) {
      const mfrKey = `${item.productId}_${item.manufacturer}`
      productManufacturersMap.value[mfrKey] = (productManufacturersMap.value[mfrKey] || 0) + 1
    }
  })
}

// 加载统计数据
const loadStats = async () => {
  try {
    const res = await request.get('/merchant/inventory/stats')
    if (res.data) {
      stats.value = { ...stats.value, ...res.data }
    }
  } catch (e) {
    console.error('加载统计失败:', e)
  }
}

// 加载分类
const loadCategories = async () => {
  try {
    const res = await request.get('/categories')
    categories.value = res.data || []
  } catch (e) {
    console.error('加载分类失败:', e)
  }
}

// 加载食品选项（按名称去重，同名称只保留一个）
const loadProductOptions = async () => {
  try {
    const res = await request.get('/merchant/products', { params: { page: 1, pageSize: 100 } })
    const records = res.data?.records || []
    // 按食品名称去重，同名称只保留一个
    // 注意：有SKU的食品返回的id是SKU的ID，需要用productId作为食品唯一标识
    const uniqueMap = new Map()
    records.forEach(p => {
      // 有SKU的食品用productId作为唯一标识，无SKU的用id
      const key = p.hasSkus ? p.productId : p.id
      // 只有当该食品ID尚未存在时才添加（避免同一食品有多个SKU时重复添加）
      if (!uniqueMap.has(key)) {
        uniqueMap.set(key, {
          id: p.productId || p.id,  // 确保选项的id是食品ID
          name: p.name,
          productId: p.productId || p.id,  // 保留productId
          hasSkus: p.hasSkus
        })
      }
    })
    productOptions.value = Array.from(uniqueMap.values())
  } catch (e) {
    console.error('加载食品失败:', e)
  }
}

// 食品选择后加载对应的SKU列表
const onProductSelectForSku = async (productId) => {
  if (!productId) {
    skuOptions.value = []
    return
  }
  try {
    const res = await request.get(`/merchant/sku-list/product/${productId}`)
    skuOptions.value = res.data || []
  } catch (e) {
    console.error('加载SKU列表失败:', e)
    skuOptions.value = []
  }
}

// 状态切换
const changeStatus = (status) => {
  currentStatus.value = status
  currentPage.value = 1
  loadInventory()
}

// 分页切换
const changePage = (page) => {
  currentPage.value = page
  loadInventory()
}

// 入库抽屉
const openInDrawer = () => {
  isInBound.value = true
  resetIOForm()
  loadProductOptions()
  showDrawer.value = true
}

// 出库抽屉
const openOutDrawer = () => {
  isInBound.value = false
  resetIOForm()
  loadProductOptions()
  showDrawer.value = true
}

// 为特定食品打开入库
const openInDrawerForItem = (item) => {
  isInBound.value = true
  resetIOForm()
  ioForm.value.productId = item.productId || item.id
  ioForm.value.spec = item.spec || ''
  ioForm.value.specUnit = item.specUnit || ''
  ioForm.value.manufacturer = item.manufacturer || ''
  ioForm.value.batchNumber = item.batchNumber || ''
  ioForm.value.manufactureDate = item.manufactureDate || ''
  ioForm.value.expiryDate = item.expiryDate || ''
  loadProductOptions()
  showDrawer.value = true
}

// 为特定食品打开出库
const openOutDrawerForItem = (item) => {
  isInBound.value = false
  resetIOForm()
  ioForm.value.productId = item.productId || item.id
  ioForm.value.skuId = item.id  // SKU ID
  ioForm.value.spec = item.spec || ''
  ioForm.value.specUnit = item.specUnit || ''
  ioForm.value.manufacturer = item.manufacturer || ''
  loadProductOptions()
  // 如果有SKU，加载SKU列表
  if (item.productId) {
    onProductSelectForSku(item.productId)
  }
  showDrawer.value = true
}

// 打开详情抽屉
const openDetailDrawer = (item) => {
  detailItem.value = { ...item }
  showDetailDrawer.value = true
}

// 从详情页打开入库
const openInDrawerForDetail = () => {
  closeDetailDrawer()
  openInDrawerForItem(detailItem.value)
}

// 从详情页删除
const handleDeleteFromDetail = async () => {
  closeDetailDrawer()
  await handleDeleteItem(detailItem.value)
}

// 关闭详情抽屉
const closeDetailDrawer = () => {
  showDetailDrawer.value = false
  detailItem.value = null
  isEditingDetail.value = false
}

// 开始编辑详情
const startEditDetail = () => {
  editForm.value = {
    name: detailItem.value.name || '',
    spec: detailItem.value.spec || '',
    specUnit: detailItem.value.specUnit || '',
    manufacturer: detailItem.value.manufacturer || '',
    factoryManufacturer: detailItem.value.factoryManufacturer || '',
    originalPrice: detailItem.value.originalPrice || null,
    currentPrice: detailItem.value.currentPrice || null,
    stock: detailItem.value.stock || 0,
    manufactureDate: detailItem.value.manufactureDate || '',
    expiryDate: detailItem.value.expiryDate || ''
  }
  isEditingDetail.value = true
}

// 取消编辑
const cancelEditDetail = () => {
  isEditingDetail.value = false
}

// 保存编辑
const saveEditDetail = async () => {
  try {
    const data = {
      name: editForm.value.name,
      spec: editForm.value.spec,
      specUnit: editForm.value.specUnit,
      manufacturer: editForm.value.manufacturer,
      factoryManufacturer: editForm.value.factoryManufacturer,
      originalPrice: editForm.value.originalPrice,
      currentPrice: editForm.value.currentPrice,
      stock: editForm.value.stock,
      productionDate: editForm.value.manufactureDate,
      expiryDate: editForm.value.expiryDate
    }
    await request.put(`/merchant/skus/${detailItem.value.id}`, data)

    // 更新本地数据
    detailItem.value = {
      ...detailItem.value,
      name: data.name,
      spec: data.spec,
      specUnit: data.specUnit,
      manufacturer: data.manufacturer,
      factoryManufacturer: data.factoryManufacturer,
      originalPrice: data.originalPrice,
      currentPrice: data.currentPrice,
      stock: data.stock,
      manufactureDate: data.productionDate,
      expiryDate: data.expiryDate
    }
    isEditingDetail.value = false
    ElMessage.success('修改成功')

    // 刷新列表
    loadInventory()
  } catch (e) {
    console.error('修改失败:', e)
    ElMessage.error('修改失败')
  }
}

// 删除SKU/食品
const handleDeleteItem = async (item) => {
  const itemName = item.name || '该食品'
  const specInfo = item.spec || item.manufacturer ? ` (${item.spec || ''} / ${item.manufacturer || ''})` : ''

  try {
    await ElMessageBox.confirm(
      `确定删除「${itemName}」${specInfo}？此操作将删除该规格批次且不可恢复！`,
      '删除确认',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    // 调用SKU删除接口
    if (item.id) {
      await request.delete(`/merchant/sku-list/${item.id}`)
      ElMessage.success('删除成功')
    } else {
      // 降级到食品删除
      await request.delete(`/merchant/products/${item.id}`)
      ElMessage.success('删除成功')
    }
    loadInventory()
    loadStats()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '删除失败')
    }
  }
}

// 关闭抽屉
const closeDrawer = () => {
  showDrawer.value = false
  skuOptions.value = []
}

// 重置表单
const resetIOForm = () => {
  ioForm.value = {
    productId: null,
    skuId: null,
    name: '',
    categoryId: null,
    batchNumber: '',
    manufactureDate: '',
    expiryDate: '',
    quantity: 0,
    remark: '',
    spec: '',
    specUnit: '',
    manufacturer: '',
    factoryManufacturer: ''
  }
  skuOptions.value = []
  isCreatingNewProduct.value = false
}

// 提交入库/出库
const submitIO = async () => {
  // 入库时验证
  if (isInBound.value) {
    if (isCreatingNewProduct.value) {
      // 新建食品档案模式
      if (!ioForm.value.name || !ioForm.value.name.trim()) {
        ElMessage.warning('请输入食品名称')
        return
      }
      if (!ioForm.value.expiryDate) {
        ElMessage.warning('请选择过期日期')
        return
      }
    } else {
      // 选择已有食品模式
      if (!ioForm.value.productId) {
        ElMessage.warning('请选择食品')
        return
      }
    }
    // 如果填写了规格，必须选择单位
    if (ioForm.value.spec && !ioForm.value.specUnit) {
      ElMessage.warning('请选择规格单位')
      return
    }
  } else {
    // 出库时验证
    if (!ioForm.value.productId) {
      ElMessage.warning('请选择食品')
      return
    }
  }

  // 数量校验
  if (!ioForm.value.quantity || ioForm.value.quantity <= 0) {
    ElMessage.warning('请输入有效的' + (isInBound.value ? '入库' : '出库') + '数量')
    return
  }

  // 入库时生产日期必填
  if (isInBound.value && !ioForm.value.manufactureDate) {
    ElMessage.warning('请选择生产日期')
    return
  }

  try {
    const url = isInBound.value ? '/merchant/inventory/in' : '/merchant/inventory/out'
    await request.post(url, { ...ioForm.value })
    if (isInBound.value) {
      ElMessageBox.alert('商品已成功入库', '入库成功', {
        confirmButtonText: '确定',
        type: 'success'
      })
    } else {
      ElMessage.success('出库成功')
      closeDrawer()
    }
    loadInventory()
    loadStats()
  } catch (e) {
    ElMessage.error(e.message || (isInBound.value ? '入库失败' : '出库失败'))
  }
}

// 获取商家名称
const loadMerchantInfo = async () => {
  try {
    const res = await request.get('/merchant/info')
    if (res.data) {
      merchantName.value = res.data.shopName || '新鲜食集'
    }
  } catch (e) {
    merchantName.value = '新鲜食集'
  }
}

onMounted(() => {
  loadInventory()
  loadStats()
  loadCategories()
  loadMerchantInfo()
})

// 监听分类变化
watch(currentCategory, () => {
  currentPage.value = 1
  loadInventory()
})
</script>

<style scoped>
.inventory-page {
  position: relative;
  min-height: 100vh;
  overflow-x: hidden;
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
  max-width: 1500px;
  margin: 0 auto;
  padding: 16px 24px;
  max-height: calc(100vh - 80px);
  overflow-y: auto;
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
  display: flex;
  align-items: center;
  gap: 12px;
}

.shop-name {
  color: #4F7350;
}

/* 统计卡片 */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
  margin-bottom: 28px;
}

.stat-card {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(8px);
  border-radius: 28px;
  padding: 1.3rem 1.5rem;
  border: 1px solid rgba(160, 180, 130, 0.3);
  box-shadow: 0 10px 20px -8px rgba(50, 70, 20, 0.08);
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  width: 52px;
  height: 52px;
  background: rgba(235, 220, 180, 0.4);
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.8rem;
  color: #7F9A70;
}

.stat-icon.warning {
  background: rgba(243, 225, 194, 0.4);
  color: #D9985E;
}

.stat-icon.danger {
  background: rgba(240, 216, 212, 0.4);
  color: #A05040;
}

.stat-icon.success {
  background: rgba(214, 231, 207, 0.4);
  color: #5F8B4C;
}

.stat-info h3 {
  font-size: 0.9rem;
  font-weight: 500;
  color: #4A6F4A;
  margin-bottom: 6px;
}

.stat-number {
  font-size: 2rem;
  font-weight: 700;
  color: #1F4A2A;
}

/* 筛选栏 */
.filter-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px 16px;
  margin-bottom: 22px;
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
  white-space: nowrap;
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
  font-size: 0.9rem;
  white-space: nowrap;
  transition: all 0.2s;
}

.filter-tab:hover {
  background: rgba(235, 220, 180, 0.4);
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
  padding: 2px 2px 2px 16px;
  border: 1px solid #cbd6bc;
  margin-left: auto;
}

.search-box input {
  border: none;
  background: transparent;
  padding: 8px 4px;
  outline: none;
  width: 180px;
}

.search-icon {
  color: #7F9A70;
  margin-right: 4px;
}

.search-box button {
  background: #D9B382;
  border: none;
  padding: 6px 18px;
  border-radius: 40px;
  font-weight: 600;
  color: #1F3A1F;
  cursor: pointer;
  white-space: nowrap;
}

/* 操作栏 */
.action-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.btn-primary {
  background: #5F8B4C;
  border: 1px solid #a2bf91;
  border-radius: 40px;
  padding: 10px 24px;
  font-weight: 600;
  color: white;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  box-shadow: 0 8px 16px -6px #60834e;
}

.btn-outline {
  background: transparent;
  border: 1.5px solid #b1c2a3;
  border-radius: 40px;
  padding: 10px 22px;
  color: #3d6239;
  font-weight: 500;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

/* 表格 */
.table-wrapper {
  width: 100%;
  overflow-x: auto;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(8px);
  padding: 1.2rem 1.5rem;
  border: 1px solid rgba(170, 190, 140, 0.25);
}

table {
  width: 100%;
  border-collapse: collapse;
}

th {
  text-align: left;
  padding: 16px 12px;
  color: #2F5835;
  border-bottom: 2px solid #bed0ae;
  font-weight: 600;
  font-size: 0.9rem;
  box-sizing: border-box;
}

/* 列宽统一定义 - 确保数据不换行，标签根据内容自适应 */
.col-index { width: 70px; text-align: center; white-space: nowrap; }
.col-name { white-space: nowrap; }
.col-spec { white-space: nowrap; }
.col-brand { white-space: nowrap; }
.col-batch { white-space: nowrap; }
.col-mfg { white-space: nowrap; }
.col-exp { white-space: nowrap; }
.col-stock { width: 70px; text-align: center; white-space: nowrap; }
.col-status { white-space: nowrap; }
.col-action { white-space: nowrap; }

td {
  padding: 14px 12px;
  border-bottom: 1px solid #d8e4cc;
  color: #1F3C20;
  vertical-align: middle;
  box-sizing: border-box;
}

.index-cell {
  text-align: center;
  color: #888;
  font-size: 0.9rem;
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

.batch-info {
  line-height: 1.4;
}

.batch-expiry {
  font-size: 0.75rem;
  color: #6F8E6A;
  display: block;
}

.badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 500;
}

.badge-normal {
  background: #d9e3cf;
  color: #3A6B3A;
}

.badge-warning {
  background: #f3e1c2;
  color: #8a5e2e;
}

.badge-danger {
  background: #f0d8d4;
  color: #a05040;
}

.action-group {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.btn-action {
  background: rgba(250, 245, 230, 0.7);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 6px 12px;
  font-size: 0.8rem;
  color: #2A4E2A;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
  transition: all 0.2s;
}

.btn-action:hover {
  background: #D9B382;
  border-color: #b3894b;
}

.btn-action.text-danger {
  color: #c03030;
  border-color: #e8a0a0;
}

.btn-action.text-danger:hover {
  background: #fff0f0;
  border-color: #c03030;
}

.empty-cell {
  text-align: center;
  color: #999;
  padding: 40px !important;
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 24px;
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
  transition: all 0.2s;
}

.page-item:hover {
  background: rgba(235, 220, 180, 0.4);
}

.page-item.active {
  background: #D9B382;
  border-color: #b3894b;
}

/* 抽屉 */
.drawer-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(3px);
  z-index: 200;
  display: none;
  align-items: center;
  justify-content: flex-end;
  transition: opacity 0.3s;
}

.drawer-overlay.show {
  display: flex;
}

.drawer {
  width: 520px;
  max-width: 95%;
  height: 100vh;
  background: rgba(255, 255, 250, 0.96);
  backdrop-filter: blur(20px);
  box-shadow: -10px 0 30px rgba(30, 50, 10, 0.15);
  border-left: 1px solid #d4dec4;
  padding: 28px 24px;
  overflow-y: auto;
}

.drawer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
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

.close-btn:hover {
  color: #1B4721;
}

.drawer-body {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.form-item {
  margin-bottom: 8px;
}

.form-item label {
  display: block;
  color: #3A623D;
  font-weight: 500;
  margin-bottom: 6px;
  font-size: 0.9rem;
}

.form-input {
  width: 100%;
  padding: 12px 16px;
  background: rgba(255, 255, 250, 0.9);
  border: 1.5px solid #b6caa8;
  border-radius: 20px;
  font-size: 0.95rem;
  outline: none;
  transition: border-color 0.2s;
}

.form-input:focus {
  border-color: #5F8B4C;
}

/* 下拉框禁用选项样式 */
select.form-input option:disabled {
  background-color: #e8e8e8;
  color: #999;
}

/* 入库模式切换 */
.mode-toggle {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.toggle-label {
  color: #3A623D;
  font-weight: 500;
  font-size: 0.9rem;
}

.toggle-btn {
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 0.85rem;
  font-weight: 500;
  cursor: pointer;
  background: rgba(255, 255, 250, 0.6);
  border: 1px solid #b6caa8;
  color: #5A7A50;
  transition: all 0.2s;
}

.toggle-btn:hover {
  background: rgba(220, 235, 210, 0.6);
}

.toggle-btn.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
}

.create-product-form {
  background: rgba(245, 240, 225, 0.4);
  border-radius: 20px;
  padding: 12px 16px;
  margin-bottom: 12px;
  border: 1px dashed #c4b896;
}

.required {
  color: #c0392b;
  font-weight: normal;
}

.form-tip {
  font-size: 0.8rem;
  color: #6F8E6A;
  margin-top: 4px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.batch-tip {
  color: #8B7355;
  background: rgba(255, 243, 224, 0.5);
  padding: 6px 10px;
  border-radius: 12px;
  margin-top: 8px;
}

/* 详情抽屉样式 */
.detail-drawer {
  width: 480px;
}

.detail-section {
  background: rgba(255, 255, 250, 0.5);
  border-radius: 20px;
  padding: 16px 18px;
  margin-bottom: 16px;
  border: 1px solid #d4e0c4;
}

.detail-section-title {
  font-weight: 650;
  color: #1F4A2A;
  margin-bottom: 12px;
  font-size: 1rem;
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-section-title::before {
  content: '';
  display: inline-block;
  width: 4px;
  height: 16px;
  background: #5F8B4C;
  border-radius: 2px;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px dashed #d8e4cc;
}

.detail-row:last-child {
  border-bottom: none;
}

.detail-label {
  color: #5A7A50;
  font-size: 0.9rem;
}

.detail-value {
  color: #1F3C20;
  font-weight: 500;
  font-size: 0.95rem;
}

.stock-value {
  font-size: 1.2rem;
  font-weight: 700;
}

.price-original {
  text-decoration: line-through;
  color: #999;
}

.price-current {
  color: #e67e22;
  font-weight: 700;
}

.detail-input {
  border: 1px solid #d4e0c4;
  border-radius: 8px;
  padding: 6px 12px;
  font-size: 0.9rem;
  width: 160px;
  background: white;
  color: #1F3C20;
}

.detail-input:focus {
  outline: none;
  border-color: #5F8B4C;
  box-shadow: 0 0 0 2px rgba(95, 139, 76, 0.1);
}

.drawer-header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  justify-content: flex-end;
}

.btn-edit {
  background: #5F8B4C;
  border: 1px solid #4A6F3C;
  border-radius: 20px;
  padding: 6px 16px;
  font-size: 0.85rem;
  color: white;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.btn-edit:hover {
  background: #4A6F3C;
}

.btn-save {
  background: #27ae60;
  border: 1px solid #1e8449;
  border-radius: 20px;
  padding: 6px 16px;
  font-size: 0.85rem;
  color: white;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.btn-save:hover {
  background: #1e8449;
}

.btn-cancel {
  background: #95a5a6;
  border: 1px solid #7f8c8d;
  border-radius: 20px;
  padding: 6px 16px;
  font-size: 0.85rem;
  color: white;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.btn-cancel:hover {
  background: #7f8c8d;
}

.detail-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #d4dec4;
}

.btn-danger {
  background: #e74c3c;
  border: 1px solid #c0392b;
  border-radius: 40px;
  padding: 10px 24px;
  font-weight: 600;
  color: white;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.btn-danger:hover {
  background: #c0392b;
}

/* 表格新增样式 */
.spec-text,
.manufacturer-text {
  font-size: 0.85rem;
  color: #1F3C20;
}

.spec-diff {
  color: #8B6914;
  font-weight: 600;
}

.manufacturer-diff {
  color: #6B8E23;
  font-weight: 600;
}

.expiry-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.remaining-days {
  font-size: 0.75rem;
  padding: 2px 8px;
  border-radius: 10px;
  display: inline-block;
}

.stock-num {
  font-size: 1.1rem;
}

.stock-normal {
  color: #2E7D32;
}

.stock-warning {
  color: #E65100;
}

.stock-danger {
  color: #C62828;
}

.text-danger {
  color: #C62828;
  background: rgba(198, 40, 40, 0.1);
}

.text-warning {
  color: #E65100;
  background: rgba(230, 81, 0, 0.1);
}

.text-muted {
  color: #795548;
  background: rgba(121, 85, 72, 0.1);
}

.text-normal {
  color: #2E7D32;
  background: rgba(46, 125, 50, 0.1);
}

/* 响应式 */
@media (max-width: 1200px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }

  .filter-bar {
    flex-direction: column;
    align-items: stretch;
  }

  .search-box {
    margin-left: 0;
    width: 100%;
  }

  .detail-drawer {
    width: 100%;
  }
}
</style>
