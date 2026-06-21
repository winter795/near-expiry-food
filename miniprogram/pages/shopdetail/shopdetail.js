// pages/shopdetail/shopdetail.js
const app = getApp()

Page({
  data: {
    merchantId: null,
    merchant: null,
    products: [],
    categories: [],
    currentCategory: '',
    page: 1,
    pageSize: 20,
    loading: false,
    hasMore: true,
    loadingMerchant: true,
    cdnBaseUrl: ''
  },

  onLoad(options) {
    this.setData({ cdnBaseUrl: getApp().globalData.cdnBaseUrl })
    const { id } = options
    if (id) {
      this.setData({ merchantId: parseInt(id) })
      this.loadMerchantInfo()
      this.loadCategories()
      this.loadProducts()
    } else {
      wx.showToast({ title: '商家信息不存在', icon: 'none' })
      wx.navigateBack()
    }
  },

  // 加载商家信息
  async loadMerchantInfo() {
    try {
      const res = await app.get(`/merchants/${this.data.merchantId}`)
      if (res.data) {
        this.setData({
          merchant: res.data,
          loadingMerchant: false
        })
      } else {
        this.setData({ loadingMerchant: false })
        wx.showToast({ title: '商家不存在', icon: 'none' })
      }
    } catch (err) {
      console.error('加载商家信息失败:', err)
      this.setData({ loadingMerchant: false })
    }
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

  // 加载商家食品列表
  async loadProducts() {
    if (this.data.loading || !this.data.hasMore) return

    this.setData({ loading: true })

    try {
      const params = {
        page: this.data.page,
        pageSize: this.data.pageSize,
        merchantId: this.data.merchantId
      }

      if (this.data.currentCategory) {
        params.categoryId = this.data.currentCategory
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
          expiryTier: p.expiryTier || ''
        })),
        hasMore: records.length >= this.data.pageSize,
        loading: false
      })
    } catch (err) {
      console.error('加载食品失败:', err)
      this.setData({ loading: false })
    }
  },

  // 分类切换
  onCategoryChange(e) {
    const categoryId = e.currentTarget.dataset.id
    this.setData({
      currentCategory: categoryId || '',
      page: 1,
      hasMore: true,
      products: []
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

  // 去店铺详细信息页
  goToShopInfo() {
    const { merchantId } = this.data
    wx.navigateTo({
      url: `/pages/shopInfo/shopInfo?id=${merchantId}`
    })
  },

  // 返回
  onBack() {
    wx.navigateBack()
  },

  // 分享
  onShare() {
    wx.showShareMenu({
      withShareTicket: true
    })
  },

  // 下拉刷新
  onPullDownRefresh() {
    this.setData({ page: 1, hasMore: true, products: [] })
    Promise.all([
      this.loadMerchantInfo(),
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
  }
})
