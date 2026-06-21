// pages/detail/detail.js
const app = getApp()
const { formatAvatar, computeDisplayAddress } = require('../../utils/util')

Page({
  data: {
    product: null,
    loading: true,
    cdnBaseUrl: '',
    quantity: 1,
    showSkuPopup: false,
    selectedSku: null,
    // SKU选择
    selectedSpec: '',
    selectedSpecUnit: '',
    selectedManufacturer: '',
    currentSkuId: null,
    currentSkuPrice: null,
    currentSkuStock: null,
    // SKU组合列表（用于确认订单页面）
    skuCombinations: [],
    selectedSkuIndex: 0,
    specTipIndex: null,  // 当前显示提示的规格索引
    // 确认订单弹窗
    showConfirmPopup: false,
    confirmAddress: null,
    confirmRemark: '',
    confirmPayMethod: 'wechat',
    currentTotalPrice: 0,
    // 规格选择弹窗
    showSpecPopup: false,
    availableManufacturers: [],
    // 支付弹窗
    showPayDialog: false,
    currentOrderId: null,
    // 支付密码
    paymentPassword: '',
    showPasswordDialog: false,
    userBalance: 0,
    // 加入购物车弹窗（独立于立即购买弹窗）
    showAddCartPopup: false,
    addCartQuantity: 1,
    addCartTotalPrice: 0,
    // 计算显示用地址，避免省市区重复
    confirmDisplayAddress: ''
  },

  onLoad(options) {
    this.setData({ cdnBaseUrl: getApp().globalData.cdnBaseUrl })
    this.loadBalance()
    const productId = options.id || options.productId
    if (!productId) {
      wx.showToast({ title: '食品不存在', icon: 'none' })
      setTimeout(() => wx.navigateBack(), 1500)
      return
    }
    this.loadProduct(productId)
  },

  onShow() {
    this.loadBalance()

    // 检查是否从地址选择页面返回，如果是则更新地址
    const selectedAddressFromList = wx.getStorageSync('selectedAddressFromList')
    if (selectedAddressFromList && this.data.showConfirmPopup) {
      this.setData({
        confirmAddress: selectedAddressFromList,
        confirmDisplayAddress: selectedAddressFromList.displayAddress || computeDisplayAddress(selectedAddressFromList)
      })
    }
  },

  // 加载当前余额
  async loadBalance() {
    try {
      const res = await app.get('/user/info')
      if (res && res.code === 200 && res.data) {
        const balance = res.data.balance != null ? Number(res.data.balance).toFixed(2) : '0.00'
        this.setData({ userBalance: balance })
        return
      }
    } catch (e) {
      // 接口失败时降级用本地缓存
    }
    const userInfo = wx.getStorageSync('userInfo')
    const balance = userInfo && userInfo.balance ? Number(userInfo.balance).toFixed(2) : '0.00'
    this.setData({ userBalance: balance })
  },

  async loadProduct(id) {
    this.setData({ loading: true })
    try {
      const res = await app.get(`/products/${id}`)
      if (res.data) {
        const product = res.data
        // 计算保质期已用百分比
        let shelfLifeUsedPercent = 0
        if (product.shelfLife && product.remainingDays !== undefined && product.shelfLife > 0) {
          const usedDays = product.shelfLife - product.remainingDays
          shelfLifeUsedPercent = Math.round((usedDays / product.shelfLife) * 100)
        }

        // 如果有SKU矩阵，构建SKU组合列表并选中最低价的规格
        let skuCombinations = []
        let selectedSkuIndex = 0
        let selectedSpec = ''
        let selectedSpecUnit = ''
        let selectedManufacturer = ''
        let currentSkuId = null
        let currentSkuPrice = product.currentPrice || product.price
        let currentSkuStock = product.stock

        if (product.skuMatrix) {
          // 构建SKU组合列表
          const specKeys = Object.keys(product.skuMatrix)
          for (const spec of specKeys) {
            const manufacturerMap = product.skuMatrix[spec]
            if (manufacturerMap) {
              const manufacturers = Object.keys(manufacturerMap)
              for (const manufacturer of manufacturers) {
                const skuDetail = manufacturerMap[manufacturer]
                skuCombinations.push({
                  spec: spec,
                  manufacturer: manufacturer,
                  factoryManufacturer: skuDetail.factoryManufacturer || '',
                  skuId: skuDetail.skuId,
                  price: skuDetail.price,
                  stock: skuDetail.stock,
                  specUnit: skuDetail.specUnit || '',
                  productionDate: skuDetail.productionDate || '',
                  expiryDate: skuDetail.expiryDate || '',
                  remainingDays: skuDetail.remainingDays !== undefined ? skuDetail.remainingDays : null
                })
              }
            }
          }

          // 如果有SKU组合，选中最低价的那个
          if (skuCombinations.length > 0) {
            let minPrice = skuCombinations[0].price
            let minIndex = 0
            for (let i = 1; i < skuCombinations.length; i++) {
              if (skuCombinations[i].price < minPrice) {
                minPrice = skuCombinations[i].price
                minIndex = i
              }
            }
            selectedSkuIndex = minIndex
            const minComb = skuCombinations[minIndex]
            selectedSpec = minComb.spec
            selectedSpecUnit = minComb.specUnit || ''
            selectedManufacturer = minComb.manufacturer
            currentSkuId = minComb.skuId
            currentSkuPrice = minComb.price
            currentSkuStock = minComb.stock
          }
        }

        this.setData({
          product: product,
          shelfLifeUsedPercent,
          selectedSpec,
          selectedSpecUnit,
          selectedManufacturer,
          currentSkuId,
          currentSkuPrice,
          currentSkuStock,
          skuCombinations,
          selectedSkuIndex,
          loading: false
        })
      } else {
        this.setData({ loading: false })
        wx.showToast({ title: '食品不存在', icon: 'none' })
      }
    } catch (err) {
      console.error('加载食品失败:', err)
      this.setData({ loading: false })
      wx.showToast({ title: '加载失败', icon: 'none' })
    }
  },

  // 选择规格
  onSpecSelect(e) {
    const spec = e.currentTarget.dataset.spec
    const { product } = this.data
    this.setData({ selectedSpec: spec })
    // 更新当前SKU信息
    this.updateSkuInfo()
  },

  // 选择厂家
  onManufacturerSelect(e) {
    const manufacturer = e.currentTarget.dataset.manufacturer
    this.setData({ selectedManufacturer: manufacturer })
    // 更新当前SKU信息
    this.updateSkuInfo()
  },

  // 更新SKU信息（根据已选的spec和manufacturer）
  updateSkuInfo() {
    const { product, selectedSpec, selectedManufacturer } = this.data
    if (!product.skuMatrix || !selectedSpec || !selectedManufacturer) return

    const specMap = product.skuMatrix[selectedSpec]
    if (specMap && specMap[selectedManufacturer]) {
      const skuDetail = specMap[selectedManufacturer]
      this.setData({
        selectedSpecUnit: skuDetail.specUnit || '',
        currentSkuId: skuDetail.skuId,
        currentSkuPrice: skuDetail.price,
        currentSkuStock: skuDetail.stock
      })
    }
  },

  // 跳转到商家详情页
  goToShopDetail() {
    const { product } = this.data
    if (product && product.merchantId) {
      wx.navigateTo({
        url: `/pages/shopdetail/shopdetail?id=${product.merchantId}`
      })
    }
  },


  onQuantityChange(e) {
    this.setData({ quantity: e.detail.value })
  },

  async addToCart() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }

    const { product, skuCombinations, currentSkuPrice } = this.data

    // 如果有SKU选项，弹出规格选择弹窗
    if (skuCombinations && skuCombinations.length > 0) {
      const unitPrice = currentSkuPrice || product.currentPrice || product.price || 0
      this.setData({
        showAddCartPopup: true,
        addCartQuantity: 1,
        addCartTotalPrice: unitPrice
      })
      return
    }

    // 无SKU直接加入购物车
    await this._doAddToCart(product.id, null, '', '', 1)
  },

  // 关闭加入购物车弹窗
  closeAddCartPopup() {
    this.setData({ showAddCartPopup: false })
  },

  // 弹窗内数量变化
  onAddCartQuantityChange(e) {
    const quantity = e.detail
    const { currentSkuPrice, product } = this.data
    const unitPrice = currentSkuPrice || product.currentPrice || product.price || 0
    this.setData({
      addCartQuantity: quantity,
      addCartTotalPrice: (unitPrice * quantity).toFixed(2)
    })
  },

  // 弹窗内确认加入购物车
  async confirmAddToCart() {
    const { product, currentSkuId, selectedSpec, selectedManufacturer, addCartQuantity } = this.data
    this.setData({ showAddCartPopup: false })
    await this._doAddToCart(product.id, currentSkuId, selectedSpec, selectedManufacturer, addCartQuantity)
  },

  // 内部实际执行加入购物车
  async _doAddToCart(productId, skuId, spec, manufacturer, quantity) {
    try {
      const cartData = { productId, quantity }
      if (skuId) {
        cartData.skuId = skuId
        cartData.spec = spec
        cartData.manufacturer = manufacturer
      }
      await app.postForm('/cart', cartData)
      wx.showToast({ title: '已加入购物车', icon: 'success' })
    } catch (err) {
      wx.showToast({ title: '加入失败', icon: 'none' })
    }
  },

  // 联系客服
  goToCustomerService() {
    const { product, currentSkuPrice } = this.data
    if (!product || !product.merchantId) {
      wx.showToast({ title: '无法联系客服', icon: 'none' })
      return
    }
    // 将食品信息URL编码后传递给聊天页面
    const productInfo = {
      id: product.id,
      name: product.name,
      price: currentSkuPrice || product.currentPrice || product.price,
      image: (product.images && product.images[0] && product.images[0].imageUrl)
        ? product.images[0].imageUrl
        : (product.imageUrl || product.image || '')
    }
    const encoded = encodeURIComponent(JSON.stringify(productInfo))
    wx.navigateTo({
      url: `/pages/customer_chat/customer_chat?merchantId=${product.merchantId}&productInfo=${encoded}`
    })
  },


  // 立即购买 - 弹出确认订单弹窗
  async goToCart() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }

    const { product, quantity, currentSkuPrice, selectedSpec, selectedManufacturer, skuCombinations } = this.data

    // 计算总价（使用当前SKU价格）
    const unitPrice = currentSkuPrice || product.currentPrice || product.price || 0
    const totalPrice = (unitPrice * quantity).toFixed(2)

    // 获取默认地址
    try {
      const addressRes = await app.get('/addresses/default')
      const addr = addressRes.data || null
      this.setData({
        showConfirmPopup: true,
        confirmAddress: addr,
        confirmDisplayAddress: addr ? computeDisplayAddress(addr) : '',
        confirmRemark: '',
        confirmPayMethod: 'wechat',
        currentTotalPrice: totalPrice
      })
    } catch (err) {
      this.setData({
        showConfirmPopup: true,
        confirmAddress: null,
        confirmDisplayAddress: '',
        confirmRemark: '',
        confirmPayMethod: 'wechat',
        currentTotalPrice: totalPrice
      })
    }
  },

  // 选择SKU组合（从平铺列表中选择）
  onSkuCombinationSelect(e) {
    const index = e.currentTarget.dataset.index
    const { skuCombinations } = this.data
    const selectedComb = skuCombinations[index]
    if (!selectedComb) return

    this.setData({
      selectedSkuIndex: index,
      selectedSpec: selectedComb.spec,
      selectedSpecUnit: selectedComb.specUnit || '',
      selectedManufacturer: selectedComb.manufacturer,
      currentSkuId: selectedComb.skuId,
      currentSkuPrice: selectedComb.price,
      currentSkuStock: selectedComb.stock
    })
    // 重新计算总价
    this.recalculateTotalPrice()
  },

  // radio变化处理
  onSkuRadioChange(e) {
    const index = parseInt(e.detail.value)
    const { skuCombinations } = this.data
    const selectedComb = skuCombinations[index]
    if (!selectedComb) return

    this.setData({
      selectedSkuIndex: index,
      selectedSpec: selectedComb.spec,
      selectedSpecUnit: selectedComb.specUnit || '',
      selectedManufacturer: selectedComb.manufacturer,
      currentSkuId: selectedComb.skuId,
      currentSkuPrice: selectedComb.price,
      currentSkuStock: selectedComb.stock
    })
    // 重新计算总价
    this.recalculateTotalPrice()
  },

  // 点击规格项（用于非radio区域）
  selectSkuItem(e) {
    const index = e.currentTarget.dataset.index
    const { skuCombinations, addCartQuantity } = this.data
    const selectedComb = skuCombinations[index]
    if (!selectedComb) return

    // 确保数量不超过新库存，且不低于1
    const newStock = selectedComb.stock || 0
    const validQuantity = Math.max(1, Math.min(addCartQuantity, newStock > 0 ? newStock : addCartQuantity))

    this.setData({
      selectedSkuIndex: index,
      selectedSpec: selectedComb.spec,
      selectedSpecUnit: selectedComb.specUnit || '',
      selectedManufacturer: selectedComb.manufacturer,
      currentSkuId: selectedComb.skuId,
      currentSkuPrice: selectedComb.price,
      currentSkuStock: newStock,
      specTipIndex: null,  // 选择规格时关闭提示
      addCartQuantity: validQuantity,
      addCartTotalPrice: (selectedComb.price * validQuantity).toFixed(2)
    })
  },

  // 显示/切换规格详情提示（生产日期/到期日期）
  showSpecTip(e) {
    const index = e.currentTarget.dataset.index
    const { specTipIndex } = this.data
    // 如果已经显示，则隐藏；否则显示
    if (specTipIndex === index) {
      this.setData({ specTipIndex: null })
    } else {
      this.setData({ specTipIndex: index })
    }
  },

  // 隐藏规格详情提示
  hideSpecTip() {
    this.setData({ specTipIndex: null })
  },

  // 点击确认订单容器空白区域时关闭提示
  onConfirmContainerTap() {
    const { specTipIndex } = this.data
    if (specTipIndex !== null) {
      this.setData({ specTipIndex: null })
    }
  },

  // 增加数量
  increaseQuantity() {
    const { quantity, currentSkuStock } = this.data
    const maxStock = currentSkuStock || 99
    if (quantity < maxStock && quantity < 99) {
      this.setData({ quantity: quantity + 1 })
      this.recalculateTotalPrice()
    } else {
      wx.showToast({ title: '已达最大购买数量', icon: 'none' })
    }
  },

  // 减少数量
  decreaseQuantity() {
    const { quantity } = this.data
    if (quantity > 1) {
      this.setData({ quantity: quantity - 1 })
      this.recalculateTotalPrice()
    }
  },

  // 关闭确认订单弹窗
  closeConfirmPopup() {
    this.setData({ showConfirmPopup: false, showSpecPopup: false })
  },

  // 选择地址
  selectConfirmAddress() {
    wx.setStorageSync('selectAddressFromCart', true)
    wx.navigateTo({ url: '/pages/address/address' })
  },

  // 备注输入
  onConfirmRemarkInput(e) {
    this.setData({ confirmRemark: e.detail.value })
  },

  // 选择支付方式
  selectConfirmPayMethod(e) {
    this.setData({ confirmPayMethod: e.currentTarget.dataset.method })
  },

  // 打开规格选择弹窗
  openSpecPopup() {
    const { product, selectedSpec, selectedManufacturer } = this.data
    // 计算当前可选的品牌列表
    let availableManufacturers = []
    if (product.skuMatrix && selectedSpec) {
      const specMap = product.skuMatrix[selectedSpec]
      if (specMap) {
        availableManufacturers = Object.keys(specMap)
      }
    } else if (product.manufacturerOptions) {
      availableManufacturers = product.manufacturerOptions
    }
    this.setData({
      showSpecPopup: true,
      availableManufacturers: availableManufacturers
    })
  },

  // 关闭规格选择弹窗
  closeSpecPopup() {
    this.setData({ showSpecPopup: false })
  },

  // 弹窗内选择规格
  onPopupSpecSelect(e) {
    const spec = e.currentTarget.dataset.spec
    const { product, selectedManufacturer } = this.data

    this.setData({ selectedSpec: spec })

    // 更新可选品牌
    let availableManufacturers = []
    if (product.skuMatrix && spec) {
      const specMap = product.skuMatrix[spec]
      if (specMap) {
        availableManufacturers = Object.keys(specMap)
      }
    }
    // 如果当前选的品牌不在新列表中，清空选择
    let newManufacturer = selectedManufacturer
    if (availableManufacturers.length > 0 && !availableManufacturers.includes(selectedManufacturer)) {
      newManufacturer = availableManufacturers[0]
    }
    this.setData({ availableManufacturers, selectedManufacturer: newManufacturer })

    // 更新SKU信息
    this.updateSkuInfo()
    // 更新总价
    this.recalculateTotalPrice()
  },

  // 弹窗内选择品牌
  onPopupManufacturerSelect(e) {
    const manufacturer = e.currentTarget.dataset.manufacturer
    this.setData({ selectedManufacturer: manufacturer })
    // 更新SKU信息
    this.updateSkuInfo()
    // 更新总价
    this.recalculateTotalPrice()
  },

  // 确认规格选择
  confirmSpecChange() {
    const { currentSkuPrice, product, quantity } = this.data
    const unitPrice = currentSkuPrice || product.currentPrice || product.price || 0
    const totalPrice = (unitPrice * quantity).toFixed(2)
    this.setData({
      showSpecPopup: false,
      currentTotalPrice: totalPrice
    })
  },

  // 重新计算总价
  recalculateTotalPrice() {
    const { product, selectedSpec, selectedManufacturer, quantity } = this.data
    let unitPrice = product.currentPrice || product.price || 0

    // 如果有SKU矩阵，尝试获取对应规格的价格
    if (product.skuMatrix && selectedSpec && selectedManufacturer) {
      const specMap = product.skuMatrix[selectedSpec]
      if (specMap && specMap[selectedManufacturer]) {
        unitPrice = specMap[selectedManufacturer].price || unitPrice
      }
    }

    const totalPrice = (unitPrice * quantity).toFixed(2)
    this.setData({ currentTotalPrice: totalPrice })
  },

  // 提交订单
  async confirmOrder() {
    const { product, quantity, confirmAddress, confirmRemark, currentTotalPrice, currentSkuId, selectedSpec, selectedManufacturer } = this.data

    if (!confirmAddress) {
      wx.showToast({ title: '请选择收货地址', icon: 'none' })
      return
    }

    wx.showLoading({ title: '提交订单' })

    try {
      // 使用displayAddress避免重复，如果没有则用原有逻辑
      const fullAddress = this.data.confirmDisplayAddress || ((confirmAddress.province || '') + (confirmAddress.city || '') + (confirmAddress.district || '') + (confirmAddress.address || ''))
      const orderItem = { productId: product.id, quantity: quantity }
      // 如果有SKU选择，传递SKU信息
      if (currentSkuId) {
        orderItem.skuId = currentSkuId
        orderItem.spec = selectedSpec
        orderItem.manufacturer = selectedManufacturer
      }
      const res = await app.post('/orders', {
        items: [orderItem],
        shippingAddress: fullAddress,
        contactName: confirmAddress.receiverName || confirmAddress.name,
        contactPhone: confirmAddress.phone,
        remark: confirmRemark
      })

      wx.hideLoading()

      if (res.code === 200 || res.code === 0) {
        const raw = res.data
        const orderId = (raw && typeof raw === 'object') ? ((raw.subOrders && raw.subOrders[0] && raw.subOrders[0].subOrderId) || raw.id || raw.orderId) : raw
        if (orderId) {
          this.setData({
            showConfirmPopup: false,
            showPayDialog: true,
            currentOrderId: orderId
          })
        } else {
          wx.showToast({ title: '订单创建失败', icon: 'none' })
        }
      } else {
        wx.showToast({ title: res.message || '创建订单失败', icon: 'none' })
      }
    } catch (err) {
      wx.hideLoading()
      // 错误提示已在请求拦截器中展示
    }
  },

  // 关闭支付弹窗
  closePayDialog() {
    this.setData({ showPayDialog: false })
  },

  // 输入支付密码
  onPasswordInput(e) {
    this.setData({ paymentPassword: e.detail.value })
  },

  // 打开密码输入弹窗
  openPasswordDialog() {
    this.setData({
      showPasswordDialog: true,
      paymentPassword: ''
    })
  },

  // 关闭密码输入弹窗
  closePasswordDialog() {
    this.setData({
      showPasswordDialog: false,
      paymentPassword: ''
    })
  },

  // 确认支付密码并完成支付
  async confirmPaymentPassword() {
    const { paymentPassword, currentOrderId, confirmPayMethod } = this.data

    if (!paymentPassword) {
      wx.showToast({ title: '请输入支付密码', icon: 'none' })
      return
    }
    if (paymentPassword.length !== 6) {
      wx.showToast({ title: '支付密码必须为6位', icon: 'none' })
      return
    }

    this.setData({ showPasswordDialog: false })

    wx.showLoading({ title: '支付中' })
    try {
      const res = await app.put(`/orders/${currentOrderId}/pay`, {
        paymentMethod: confirmPayMethod
      })
      wx.hideLoading()
      if (res && (res.code === 200 || res.code === 0)) {
        this.setData({ showPayDialog: false })
        wx.showToast({ title: '支付成功', icon: 'success' })
        setTimeout(() => wx.switchTab({ url: '/pages/orders/orders' }), 1500)
      }
    } catch (err) {
      wx.hideLoading()
    }
  },

  // 确认支付
  confirmPayDialog() {
    this.setData({ showPasswordDialog: true })
  },

  onShareAppMessage() {
    const { product } = this.data
    return {
      title: product.name,
      path: `/pages/detail/detail?id=${product.id}`,
      imageUrl: product.image
    }
  },
})
