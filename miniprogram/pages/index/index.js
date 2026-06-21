// pages/index/index.js
const app = getApp()

Page({
  data: {
    products: [],
    categories: [],
    currentCategory: '',
    searchKeyword: '',
    page: 1,
    pageSize: 10,
    loading: false,
    hasMore: true,
    banners: [],
    announcements: [],
    latestAnnouncement: null,
    showAnnouncementPopup: false,
    lastAnnouncementId: null,
    // 搜索相关
    showSearchPanel: false,
    searchHistory: [],
    hotSearchList: ['饼干', '薯片', '方便面', '牛奶', '零食', '糖果'],
    // 筛选相关
    showFilter: false,
    expiryFilter: '',  // ''=全部, urgent=即将过期(≤7天), expiring=临期(≤30天)
    sortBy: 'default',  // default=默认, expiry=临期优先, price=价格低到高
    priceRange: '',  // ''=全部, low=0-20, mid=20-50, high=50+
    // 加入购物车SKU弹窗
    showAddCartPopup: false,
    addCartProduct: null,
    addCartCombinations: [],
    addCartSelectedIndex: 0,
    addCartSkuId: null,
    addCartPrice: 0,
    addCartStock: 0,
    addCartQuantity: 1,
    addCartTotalPrice: 0
  },

  onLoad() {
    // 获取上次已读的公告ID
    const lastReadId = wx.getStorageSync('lastReadAnnouncementId')
    this.setData({ lastAnnouncementId: lastReadId })

    this.loadBanners()
    this.loadAnnouncements()
    this.loadCategories()
    this.loadProducts()

    // 定时刷新公告（每30秒）
    this.announcementTimer = setInterval(() => {
      this.loadAnnouncements()
    }, 30000)
  },

  onUnload() {
    // 清除定时器
    if (this.announcementTimer) {
      clearInterval(this.announcementTimer)
    }
  },

  onShow() {
    this.checkNewAnnouncements()
    this.updateCartCount()
    this.loadBanners()
    this.loadAnnouncements()
    this.loadCategories()
    this.loadProducts()
  },

  // 加载分类
  async loadCategories() {
    try {
      const res = await app.get('/categories')
      const categories = res.data || []
      this.setData({ categories })
    } catch (err) {
      console.error('加载分类失败:', err)
    }
  },

  // 加载轮播图
  async loadBanners() {
    try {
      const res = await app.get('/banners')

      let banners = []
      if (res.data) {
        if (Array.isArray(res.data)) {
          banners = res.data
        } else if (Array.isArray(res.data.list)) {
          banners = res.data.list
        } else if (Array.isArray(res.data.records)) {
          banners = res.data.records
        }
      }

      // 规范化字段名（后端返回imageUrl/linkUrl，前端使用image/link）
      banners = banners.map(banner => ({
        id: banner.id,
        title: banner.title,
        image: banner.imageUrl,  // 映射 imageUrl -> image
        link: banner.linkUrl    // 映射 linkUrl -> link
      }))

      this.setData({ banners })
    } catch (err) {
      console.error('加载轮播图失败:', err)
    }
  },

  // 加载公告 - 取多条用于轮播滚动
  async loadAnnouncements() {
    try {
      const res = await app.get('/announcements')
      // 取最多3条用于轮播显示
      const announcements = (res.data || []).slice(0, 3)
      const latest = announcements.length > 0 ? announcements[0] : null

      // 更新公告栏显示
      this.setData({
        announcements: announcements,
        latestAnnouncement: latest
      })

      // 检查是否需要弹出公告弹窗
      if (latest && latest.id !== this.data.lastAnnouncementId) {
        this.setData({
          showAnnouncementPopup: true,
          latestAnnouncement: latest
        })
      }
    } catch (err) {
      console.error('加载公告失败:', err)
    }
  },

  // 检查新公告（每次onShow时调用）
  async checkNewAnnouncements() {
    try {
      const res = await app.get('/announcements')
      // 取最多3条用于轮播显示
      const announcements = (res.data || []).slice(0, 3)
      if (announcements.length > 0) {
        const latest = announcements[0]
        this.setData({
          announcements: announcements,
          latestAnnouncement: latest
        })

        // 如果是未读的新公告，弹出弹窗
        if (latest.id !== this.data.lastAnnouncementId) {
          this.setData({
            showAnnouncementPopup: true,
            latestAnnouncement: latest
          })
        }
      } else {
        this.setData({
          announcements: [],
          latestAnnouncement: null
        })
      }
    } catch (err) {
      console.error('检查公告失败:', err)
    }
  },

  // 跳转到公告列表页
  gotoNoticeList() {
    wx.navigateTo({ url: '/pages/announcements/announcements' })
  },

  // 关闭公告弹窗
  closeAnnouncementPopup() {
    const latest = this.data.latestAnnouncement
    if (latest) {
      // 记录已读的公告ID
      wx.setStorageSync('lastReadAnnouncementId', latest.id)
      this.setData({
        lastAnnouncementId: latest.id
      })
    }
    this.setData({ showAnnouncementPopup: false })
  },

  // 加载食品列表
  async loadProducts() {
    if (this.data.loading || !this.data.hasMore) return

    this.setData({ loading: true })

    try {
      const params = {
        page: this.data.page,
        pageSize: this.data.pageSize
      }

      // 只在有搜索关键词时传递
      const keyword = (this.data.searchKeyword || '').trim()
      if (keyword) {
        params.keyword = keyword
      }

      // 添加分类筛选参数
      if (this.data.currentCategory) {
        params.categoryId = this.data.currentCategory
      }

      // 添加保质期筛选参数
      if (this.data.expiryFilter) {
        params.expiryFilter = this.data.expiryFilter
      }

      // 添加排序参数
      if (this.data.sortBy && this.data.sortBy !== 'default') {
        params.sortBy = this.data.sortBy
      }

      // 添加价格区间筛选参数
      if (this.data.priceRange && this.data.priceRange !== '') {
        params.priceRange = this.data.priceRange
      }

      const res = await app.get('/products', params)

      const records = res.data.records || []
      const products = this.data.page === 1 ? records : [...this.data.products, ...records]

      this.setData({
        products: products.map(p => ({
          ...p,
          price: p.currentPrice || p.price,
          originalPrice: p.originalPrice || p.price * 1.5,
          image: p.images && p.images.length > 0 ? (app.globalData.cdnBaseUrl + p.images[0].imageUrl) : (p.image || ''),
          expiredDays: p.expiredDays || 0,
          remainingDays: p.remainingDays || null,
          remainingShipDays: p.remainingShipDays || null,
          discountRate: p.discountRate || null,
          expiryTier: p.expiryTier || '',
          shelfLife: p.shelfLife || null
        })),
        hasMore: records.length >= this.data.pageSize,
        loading: false
      })
    } catch (err) {
      this.setData({ loading: false })
      console.error('加载食品失败:', err)
    }
  },

  // 搜索输入
  onSearchInput(e) {
    const value = e.detail.value || ''
    this.setData({ searchKeyword: value })

    // 显示搜索面板
    if (value.length > 0) {
      this.setData({ showSearchPanel: true })
    }
  },

  // 聚焦时显示搜索面板
  onSearchFocus() {
    this.loadSearchHistory()
    this.setData({ showSearchPanel: true })
  },

  // 失去焦点时隐藏搜索面板
  onSearchBlur() {
    setTimeout(() => {
      this.setData({ showSearchPanel: false })
    }, 200)
  },

  // 加载搜索历史
  loadSearchHistory() {
    const history = wx.getStorageSync('searchHistory') || []
    this.setData({ searchHistory: history })
  },

  // 清空搜索历史
  clearSearchHistory() {
    wx.removeStorageSync('searchHistory')
    this.setData({ searchHistory: [] })
  },

  // 执行搜索
  onSearch() {
    const keyword = String(this.data.searchKeyword || '').trim()
    if (!keyword) {
      this.setData({ showSearchPanel: false, page: 1, hasMore: true, products: [], searchKeyword: '' })
      this.loadProducts()
      return
    }

    // 保存搜索历史
    this.saveSearchHistory(keyword)

    this.setData({
      showSearchPanel: false,
      page: 1,
      hasMore: true,
      products: []
    })
    this.loadProducts()
  },

  // 保存搜索历史
  saveSearchHistory(keyword) {
    let history = wx.getStorageSync('searchHistory') || []
    // 移除已存在的相同关键词
    history = history.filter(item => item !== keyword)
    // 添加到最前面
    history.unshift(keyword)
    // 最多保存10条
    history = history.slice(0, 10)
    wx.setStorageSync('searchHistory', history)
  },

  // 点击搜索历史或热门搜索
  onSearchItemTap(e) {
    const keyword = e.currentTarget.dataset.keyword
    this.setData({ searchKeyword: keyword, showSearchPanel: false })
    this.onSearch()
  },

  // 分类切换
  onCategoryChange(e) {
    const categoryId = e.currentTarget.dataset.id
    this.setData({
      currentCategory: categoryId,
      page: 1,
      hasMore: true,
      products: [],
      searchKeyword: ''
    })
    this.loadProducts()
  },

  // 去食品详情
  goToDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({
      url: `/pages/detail/detail?id=${id}`
    })
  },

  // 添加到购物车 - 弹出SKU选择弹窗
  async addToCart(e) {
    const productId = e.currentTarget.dataset.id
    const token = wx.getStorageSync('token')

    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }

    try {
      wx.showLoading({ title: '加载中' })
      const res = await app.get(`/products/${productId}`)
      wx.hideLoading()
      if (!res.data) return

      const product = res.data
      const image = product.images && product.images.length > 0
        ? (app.globalData.cdnBaseUrl + product.images[0].imageUrl)
        : (product.image || '')

      // 从SKU矩阵构建规格组合列表（平铺形式）
      let combinations = []
      let defaultSkuId = null
      let defaultPrice = product.currentPrice || product.price || 0
      let defaultStock = product.stock || 0

      if (product.skuMatrix) {
        for (const spec of Object.keys(product.skuMatrix)) {
          const mfMap = product.skuMatrix[spec]
          if (mfMap) {
            for (const mf of Object.keys(mfMap)) {
              const sku = mfMap[mf]
              if (sku && sku.onSale !== false) {
                combinations.push({
                  spec,
                  manufacturer: mf,
                  skuId: sku.skuId,
                  price: sku.price,
                  stock: sku.stock,
                  specUnit: sku.specUnit || '',
                  productionDate: sku.productionDate || '',
                  expiryDate: sku.expiryDate || '',
                  remainingDays: sku.remainingDays !== undefined ? sku.remainingDays : null
                })
              }
            }
          }
        }
        // 默认选中最低价的规格组合
        if (combinations.length > 0) {
          combinations.sort((a, b) => a.price - b.price)
          defaultSkuId = combinations[0].skuId
          defaultPrice = combinations[0].price
          defaultStock = combinations[0].stock
        }
      }

      this.setData({
        showAddCartPopup: true,
        addCartProduct: { ...product, image },
        addCartCombinations: combinations,
        addCartSelectedIndex: 0,
        addCartSkuId: defaultSkuId,
        addCartPrice: defaultPrice,
        addCartStock: defaultStock,
        addCartQuantity: 1,
        addCartTotalPrice: defaultPrice
      })
    } catch (err) {
      wx.hideLoading()
      console.error('加载食品失败:', err)
      wx.showToast({ title: '加载失败', icon: 'none' })
    }
  },

  // 关闭加入购物车弹窗
  closeAddCartPopup() {
    this.setData({ showAddCartPopup: false, addCartProduct: null })
  },

  // 弹窗内选择规格组合
  onAddCartSkuSelect(e) {
    const index = e.currentTarget.dataset.index
    const { addCartCombinations, addCartQuantity } = this.data
    const combo = addCartCombinations[index]
    if (!combo) return
    // 确保数量不超过新库存，且不低于1
    const newStock = combo.stock || 0
    const validQuantity = Math.max(1, Math.min(addCartQuantity, newStock > 0 ? newStock : addCartQuantity))
    this.setData({
      addCartSelectedIndex: index,
      addCartSkuId: combo.skuId,
      addCartPrice: combo.price,
      addCartStock: newStock,
      addCartQuantity: validQuantity,
      addCartTotalPrice: (combo.price * validQuantity).toFixed(2)
    })
  },

  // 弹窗内数量变化
  onAddCartQuantityChange(e) {
    const quantity = e.detail
    const { addCartPrice } = this.data
    this.setData({
      addCartQuantity: quantity,
      addCartTotalPrice: (addCartPrice * quantity).toFixed(2)
    })
  },

  // 确认加入购物车
  async confirmAddToCart() {
    const { addCartProduct, addCartCombinations, addCartSelectedIndex, addCartSkuId, addCartQuantity } = this.data
    const combo = addCartCombinations.length > 0 ? addCartCombinations[addCartSelectedIndex] : null
    wx.hideToast()
    try {
      const cartData = { productId: addCartProduct.id, quantity: addCartQuantity }
      if (addCartSkuId) {
        cartData.skuId = addCartSkuId
        cartData.spec = combo ? combo.spec : ''
        cartData.manufacturer = combo ? combo.manufacturer : ''
      }
      await app.postForm('/cart', cartData)
      this.setData({ showAddCartPopup: false })
      wx.showToast({ title: '已加入购物车', icon: 'success', duration: 1000 })
      this.updateCartCount()
    } catch (err) {
      console.error('加入购物车失败:', err)
      wx.showToast({ title: err.message || '加入失败', icon: 'none', duration: 1000 })
    }
  },

  // 更新购物车数量
  async updateCartCount() {
    const token = wx.getStorageSync('token')
    if (!token) return

    try {
      const res = await app.get('/cart/count')
      const count = res.data.count || 0

      if (count > 0) {
        wx.setTabBarBadge({ index: 1, text: String(count) })
      } else {
        wx.removeTabBarBadge({ index: 1 })
      }
    } catch (err) {
      console.error('获取购物车数量失败:', err)
    }
  },

  // 轮播图点击
  onBannerClick(e) {
    const url = e.currentTarget.dataset.url
    if (url) {
      // 如果是食品详情链接
      if (url.includes('/pages/detail/detail')) {
        const id = url.split('=')[1]
        wx.navigateTo({ url: `/pages/detail/detail?id=${id}` })
      } else {
        // 其他链接
        wx.navigateTo({ url })
      }
    }
  },

  // 公告点击
  onAnnouncementClick(e) {
    const item = e.currentTarget.dataset.item
    if (item && item.content) {
      wx.showModal({
        title: item.title,
        content: item.content,
        showCancel: false
      })
    }
  },

  // 下拉刷新
  onPullDownRefresh() {
    this.setData({ page: 1, hasMore: true, products: [], searchKeyword: '' })
    Promise.all([
      this.loadBanners(),
      this.loadAnnouncements(),
      this.loadCategories(),
      this.loadProducts()
    ]).then(() => wx.stopPullDownRefresh())
  },

  // 上拉加载更多
  onReachBottom() {
    if (this.data.hasMore) {
      this.setData({ page: this.data.page + 1 })
      this.loadProducts()
    }
  },

  // 显示筛选弹窗
  showFilterPopup() {
    this.setData({ showFilter: true })
  },

  // 关闭筛选弹窗
  closeFilterPopup() {
    this.setData({ showFilter: false })
  },

  // 选择保质期筛选
  selectExpiryFilter(e) {
    const value = e.currentTarget.dataset.value
    this.setData({ expiryFilter: value })
  },

  // 选择排序方式
  selectSortBy(e) {
    const value = e.currentTarget.dataset.value
    this.setData({ sortBy: value })
  },

  // 选择价格区间
  selectPriceRange(e) {
    const value = e.currentTarget.dataset.value
    this.setData({ priceRange: value })
  },

  // 重置筛选
  resetFilter() {
    this.setData({
      expiryFilter: '',
      sortBy: 'default',
      priceRange: ''
    })
  },

  // 应用筛选
  applyFilter() {
    this.setData({
      page: 1,
      hasMore: true,
      products: [],
      showFilter: false
    })
    this.loadProducts()
  },

  // 清除筛选条件（回到初始状态）
  clearAllFilters() {
    this.setData({
      currentCategory: '',
      searchKeyword: '',
      expiryFilter: '',
      sortBy: 'default',
      priceRange: '',
      page: 1,
      hasMore: true,
      products: []
    })
    this.loadProducts()
  }
})
