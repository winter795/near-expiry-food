// pages/orders/orders.js
const app = getApp()
const { ORDER_STATUS, REFUND_STATUS, REFUND_TYPE,
  getOrderStatusText, getRefundStatusText, need填写物流 } = require('../../utils/orderStatus.js')

Page({
  data: {
    orders: [],
    currentStatus: '',
    loading: false,
    cdnBaseUrl: '',
    boundOnOrderUpdate: null,
    page: 1,
    pageSize: 10,
    total: 0,
    hasMore: true,
    loadingMore: false,
    statusCounts: {
      pending_payment: 0,
      pending_shipment: 0,
      shipped: 0,
      refund: 0
    },
    statusRead: {
      pending_payment: false,
      pending_shipment: false,
      shipped: false,
      refund: false
    },
    statusShowDot: {
      pending_payment: false,
      pending_shipment: false,
      shipped: false,
      refund: false
    },
    statusList: [
      { value: '', label: '全部' },
      { value: 'pending_payment', label: '待付款' },
      { value: 'pending_shipment', label: '待发货' },
      { value: 'shipped', label: '已发货' },
      { value: 'completed', label: '已完成' },
      { value: 'refund', label: '退款/售后' }
    ],
    userBalance: 0,
    showPayDialog: false,
    showPaySuccess: false,
    payOrderInfo: { id: null, totalAmount: 0 },
    payMethod: 'alipay',
    paying: false,
    paymentPassword: '',
    showPasswordDialog: false,
    currentOrder: null,
    showRefundFormPopup: false,
    showChoosePopup: false,
    showReturnPopup: false,
    refundReason: '',
    refundDetail: '',
    refundType: '',
    returnLogistics: { trackingNo: '', companyIndex: '' },
    logisticsCompanies: [
      { name: '顺丰速运', value: 'sf' },
      { name: '圆通速递', value: 'yto' },
      { name: '中通快递', value: 'zto' },
      { name: '韵达快递', value: 'yd' },
      { name: '申通快递', value: 'st' },
      { name: '极兔速递', value: 'jt' },
      { name: '京东物流', value: 'jd' },
      { name: '邮政快递', value: 'yz' },
      { name: '德邦快递', value: 'db' },
      { name: '其他', value: 'other' }
    ],
    pendingPayOrderId: null
  },

  onLoad(options) {
    this.setData({ cdnBaseUrl: getApp().globalData.cdnBaseUrl })
    this.loadBalance()
    this.data.boundOnOrderUpdate = this.onOrderUpdate.bind(this)
    app.on('orderUpdate', this.data.boundOnOrderUpdate)
    this.loadReadStatus()
    if (options.pay === '1' && options.id) {
      this.setData({ pendingPayOrderId: options.id })
      this.loadSingleOrder(options.id)
    } else {
      const pendingOrderId = wx.getStorageSync('pendingPayOrderId')
      if (pendingOrderId) {
        this.setData({ pendingPayOrderId: pendingOrderId })
        wx.removeStorageSync('pendingPayOrderId')
        this.loadSingleOrder(pendingOrderId)
      } else {
        this.loadOrders()
      }
    }
  },

  onShow() {
    this.loadBalance()
    const pendingOrderId = wx.getStorageSync('pendingPayOrderId')
    if (pendingOrderId) {
      wx.removeStorageSync('pendingPayOrderId')
      this.loadSingleOrder(pendingOrderId)
    } else {
      this.loadOrders()
    }
  },

  async loadBalance() {
    try {
      const res = await app.get('/user/info')
      if (res && res.code === 200 && res.data) {
        const balance = res.data.balance != null ? Number(res.data.balance).toFixed(2) : '0.00'
        this.setData({ userBalance: balance })
        return
      }
    } catch (e) {}
    const userInfo = wx.getStorageSync('userInfo')
    const balance = userInfo && userInfo.balance ? Number(userInfo.balance).toFixed(2) : '0.00'
    this.setData({ userBalance: balance })
  },

  async loadSingleOrder(orderId) {
    try {
      const res = await app.get('/orders/' + orderId)
      if (res.code === 200 && res.data) {
        const order = res.data.order || res.data
        this.setData({
          showPayDialog: true,
          payOrderInfo: { id: order.id, totalAmount: order.totalAmount },
          payMethod: 'alipay'
        })
      } else {
        this.loadOrders()
      }
    } catch (err) {
      this.loadOrders()
    }
  },

  onUnload() {
    if (this.data.boundOnOrderUpdate) {
      app.off('orderUpdate', this.data.boundOnOrderUpdate)
    }
  },

  onOrderUpdate(data) {
    this.loadOrders(true)
    if (data.message || data.title) {
      wx.showToast({ title: data.message || data.title, icon: 'none' })
    }
  },

  onPullDownRefresh() {
    this.loadOrders(true).then(() => wx.stopPullDownRefresh()).catch(() => wx.stopPullDownRefresh())
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loadingMore) {
      this.loadOrders(false, true)
    }
  },

  goToOrderDetail(e) {
    const orderId = e.currentTarget.dataset.id
    if (orderId) wx.navigateTo({ url: '/pages/order-detail/order-detail?id=' + orderId })
  },

  goToProductDetail(e) {
    const productId = e.currentTarget.dataset.id
    if (productId) wx.navigateTo({ url: '/pages/detail/detail?id=' + productId })
  },

  loadReadStatus() {
    const token = wx.getStorageSync('token')
    if (!token) return
    const readStatus = wx.getStorageSync('order_tab_read_' + token) || {}
    this.setData({ statusRead: readStatus })
  },

  saveReadStatus() {
    const token = wx.getStorageSync('token')
    if (!token) return
    wx.setStorageSync('order_tab_read_' + token, this.data.statusRead)
  },

  updateShowDot() {
    const { statusCounts, statusRead, statusShowDot } = this.data
    const newShowDot = {
      pending_payment: statusCounts.pending_payment > 0 && !statusRead.pending_payment,
      pending_shipment: statusCounts.pending_shipment > 0 && !statusRead.pending_shipment,
      shipped: statusCounts.shipped > 0 && !statusRead.shipped,
      refund: statusCounts.refund > 0 && !statusRead.refund
    }
    if (JSON.stringify(newShowDot) !== JSON.stringify(statusShowDot)) {
      this.setData({ statusShowDot: newShowDot })
    }
  },

  markAsRead(status) {
    const readStatus = { ...this.data.statusRead }
    readStatus[status] = true
    this.setData({ statusRead: readStatus })
    this.saveReadStatus()
    this.updateShowDot()
    this.updateTabBarBadge()
  },

  updateTabBarBadge() {
    const { statusCounts, statusRead } = this.data
    let total = 0
    for (const key in statusCounts) {
      if (!statusRead[key]) total += statusCounts[key]
    }
    if (total > 0) {
      wx.setTabBarBadge({ index: 1, text: total.toString() })
    } else {
      wx.removeTabBarBadge({ index: 1 })
    }
  },

  switchTab(e) {
    const status = e.currentTarget.dataset.status
    this.setData({ currentStatus: status, page: 1 })
    this.markAsRead(status)
    this.loadOrders(true)
  },

  switchStatus(e) {
    const status = e.currentTarget.dataset.status || ''
    if (status === this.data.currentStatus) return
    this.setData({ currentStatus: status, orders: [], page: 1 })
    if (status) this.markAsRead(status)
    this.loadOrders()
  },

  async loadOrders(silent, isLoadMore) {
    if (isLoadMore) {
      if (this.data.loadingMore || !this.data.hasMore) return
      this.setData({ loadingMore: true })
    } else {
      this.setData({ loading: true })
    }
    try {
      const page = isLoadMore ? this.data.page + 1 : 1
      const statusParam = this.data.currentStatus
      const params = { page: page, pageSize: this.data.pageSize }
      if (statusParam && statusParam !== '') params.status = statusParam
      const res = await app.get('/orders', params)
      if (res.code === 200 && res.data) {
        const orders = res.data.records || res.data.list || []
        const total = res.data.total || 0
        const newOrders = isLoadMore ? [...this.data.orders, ...orders] : orders
        this.setData({
          orders: newOrders,
          total: total,
          page: page,
          hasMore: newOrders.length < total && orders.length > 0,
          loading: false,
          loadingMore: false
        })
        this.loadStatusCounts()
      } else {
        this.setData({ loading: false, loadingMore: false })
      }
    } catch (err) {
      console.error('加载订单失败:', err)
      this.setData({ loading: false, loadingMore: false })
    }
  },

  async loadStatusCounts() {
    try {
      const statuses = ['pending_payment', 'pending_shipment', 'shipped']
      const counts = { pending_payment: 0, pending_shipment: 0, shipped: 0, refund: 0 }
      const promises = statuses.map(s =>
        app.get('/orders', { page: 1, pageSize: 1, status: s }).then(res => {
          if (res.code === 200 && res.data) counts[s] = res.data.total || 0
        }).catch(() => {})
      )
      // 退款/售后计数：查询有退款状态的订单
      const refundPromise = app.get('/orders', { page: 1, pageSize: 1, status: 'refund' }).then(res => {
        if (res.code === 200 && res.data) counts.refund = res.data.total || 0
      }).catch(() => {})
      promises.push(refundPromise)
      await Promise.all(promises)
      this.setData({ statusCounts: counts })
      this.updateShowDot()
      this.updateTabBarBadge()
    } catch (e) {}
  },

  getStatusTagType(status) {
    const map = {
      pending_payment: 'warning', pending_shipment: 'primary',
      shipped: 'primary', pending_receipt: 'primary',
      completed: 'success', cancelled: 'default',
      refunding: 'danger', refunded: 'danger',
      approved: 'warning', returning: 'warning', success: 'success'
    }
    return map[status] || 'default'
  },

  getOrderStatus(order) {
    if (!order) return { text: '', type: 'default' }
    const refundStatus = order.refundStatus
    const orderStatus = order.status
    if (refundStatus && refundStatus !== 'completed' && refundStatus !== 'cancelled'
        && refundStatus !== 'success' && refundStatus !== 'refunded') {
      const refundType = order.refundType || REFUND_TYPE.RETURN
      return getRefundStatusText(refundStatus, refundType)
    }
    if (orderStatus === 'refunding') {
      return { text: '退款中', type: 'danger' }
    }
    return getOrderStatusText(orderStatus)
  },

  showReturnButton(order) {
    if (!order) return false
    return order.refundType === REFUND_TYPE.RETURN && order.refundStatus === REFUND_STATUS.APPROVED
  },

  getStatusText(status) {
    const refundMap = {
      approved: '待退货', returning: '退货中',
      success: '退货成功', completed: '退货完成', refunded: '已退款'
    }
    if (refundMap[status]) return refundMap[status]
    const map = {
      pending_payment: '待付款', pending_shipment: '待发货',
      shipped: '已发货', pending_receipt: '未签收',
      completed: '已签收', cancelled: '已取消', refunding: '退款中'
    }
    return map[status] || status
  },

  async cancelOrder(e) {
    const id = e.currentTarget.dataset.id
    wx.showModal({
      title: '提示', content: '确定要取消该订单吗？',
      success: async (res) => {
        if (res.confirm) {
          await app.put('/orders/' + id + '/cancel')
          wx.showToast({ title: '已取消' })
          this.loadOrders()
        }
      }
    })
  },

  async confirmReceive(e) {
    const item = e.currentTarget.dataset.item
    const order = item.order
    const id = order.id
    wx.showModal({
      title: '提示', content: '确认已收到食品吗？',
      success: async (res) => {
        if (res.confirm) {
          await app.put('/orders/' + id + '/confirm')
          wx.showToast({ title: '已确认收货' })
          this.loadOrders()
        }
      }
    })
  },

  async deleteOrder(e) {
    const id = e.currentTarget.dataset.id
    wx.showModal({
      title: '提示', content: '确定要删除该订单吗？',
      success: async (res) => {
        if (res.confirm) {
          await app.delete('/orders/' + id)
          wx.showToast({ title: '已删除' })
          this.loadOrders()
        }
      }
    })
  },

  openPayDialog(e) {
    const item = e.currentTarget.dataset.item
    let amount = item.order.totalAmount
    if (typeof amount === 'object' && amount !== null) {
      amount = parseFloat(amount.value || amount.toString() || 0)
    }
    this.setData({ showPayDialog: true, payOrderInfo: { id: item.order.id, totalAmount: amount }, payMethod: 'alipay' })
  },

  closePayDialog() { this.setData({ showPayDialog: false }) },
  selectPayMethod(e) { this.setData({ payMethod: e.currentTarget.dataset.method }) },
  onPasswordInput(e) { this.setData({ paymentPassword: e.detail.value }) },
  openPasswordDialog() { this.setData({ showPasswordDialog: true, paymentPassword: '' }) },
  closePasswordDialog() { this.setData({ showPasswordDialog: false, paymentPassword: '' }) },

  async confirmPaymentPassword() {
    const { paymentPassword, payOrderInfo, payMethod } = this.data
    if (!paymentPassword) { wx.showToast({ title: '请输入支付密码', icon: 'none' }); return }
    if (paymentPassword.length !== 6) { wx.showToast({ title: '支付密码必须为6位', icon: 'none' }); return }
    if (!payOrderInfo.id) { wx.showToast({ title: '订单信息错误', icon: 'none' }); return }
    this.setData({ showPasswordDialog: false, paying: true })
    try {
      await app.put('/orders/' + payOrderInfo.id + '/pay', { paymentMethod: payMethod })
      this.setData({ showPayDialog: false, showPaySuccess: true })
      this.loadOrders()
    } catch (err) { /* error shown by interceptor */ }
    finally { this.setData({ paying: false }) }
  },

  confirmPay() { this.setData({ showPasswordDialog: true }) },
  closePaySuccess() { this.setData({ showPaySuccess: false }) },

  showAfterSaleDialog(e) {
    const item = e.currentTarget.dataset.item
    this.setData({ currentOrder: item, showChoosePopup: true })
  },

  closeChoosePopup() { this.setData({ showChoosePopup: false }) },

  handleChooseRefund() {
    this.setData({ showChoosePopup: false, showRefundFormPopup: true, refundType: 'return' })
  },

  handleChooseRefundOnly() {
    this.setData({ showChoosePopup: false, showRefundFormPopup: true, refundType: 'refund' })
  },

  closeRefundFormPopup() { this.setData({ showRefundFormPopup: false, currentOrder: null }) },
  onRefundReasonChange(e) { this.setData({ refundReason: e.detail }) },
  onRefundDetailInput(e) { this.setData({ refundDetail: e.detail.value }) },

  async submitRefund() {
    const { currentOrder, refundReason, refundDetail, refundType } = this.data
    if (!refundReason) { wx.showToast({ title: '请选择退款原因', icon: 'none' }); return }
    wx.showLoading({ title: '提交中' })
    try {
      const apiPath = refundType === 'return'
        ? '/orders/' + currentOrder.id + '/return'
        : '/orders/' + currentOrder.id + '/refund'
      await app.post(apiPath, { reason: refundReason, detail: refundDetail })
      wx.showToast({ title: '申请已提交' })
      this.setData({ showRefundFormPopup: false, refundType: '' })
      this.loadOrders()
    } catch (err) {
      wx.showToast({ title: err.message || '提交失败', icon: 'none' })
    } finally { wx.hideLoading() }
  },

  showReturnDialog(e) {
    const item = e.currentTarget.dataset.item
    const order = item.order
    this.setData({ showReturnPopup: true, currentOrder: order, returnLogistics: { trackingNo: '', companyIndex: '' } })
  },

  closeReturnPopup() { this.setData({ showReturnPopup: false }) },
  onCompanyChange(e) { this.setData({ 'returnLogistics.companyIndex': e.detail.value }) },
  onTrackingNoInput(e) { this.setData({ 'returnLogistics.trackingNo': e.detail }) },

  async submitReturn() {
    const { currentOrder, returnLogistics, logisticsCompanies } = this.data
    const { trackingNo, companyIndex } = returnLogistics
    if (companyIndex === '' || companyIndex === null || companyIndex === undefined) {
      wx.showToast({ title: '请选择物流公司', icon: 'none' }); return
    }
    if (!(trackingNo || '').trim()) { wx.showToast({ title: '请输入快递单号', icon: 'none' }); return }
    const company = logisticsCompanies[companyIndex].name
    try {
      await app.put('/orders/' + currentOrder.id + '/return/shipping?shippingNo=' + encodeURIComponent(trackingNo) + '&shippingCompany=' + encodeURIComponent(company))
      wx.showToast({ title: '已提交寄回信息' })
      this.setData({ showReturnPopup: false })
      this.loadOrders()
    } catch (err) {
      wx.showToast({ title: err.message || '提交失败', icon: 'none' })
    }
  },

  async cancelAfterSale(e) {
    const item = e.currentTarget.dataset.item
    const order = item.order
    wx.showModal({
      title: '提示', content: '确定要取消售后申请吗？',
      success: async (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '处理中' })
          try {
            await app.put('/orders/' + order.id + '/refund/cancel')
            wx.showToast({ title: '已取消售后申请' })
            this.loadOrders()
          } catch (err) {
            wx.showToast({ title: err.message || '操作失败', icon: 'none' })
          } finally { wx.hideLoading() }
        }
      }
    })
  },

  viewReturnLogistics(e) {
    const item = e.currentTarget.dataset.item
    const order = item.order
    const trackingNo = order.refundShippingNo
    const company = order.refundShippingCompany
    wx.showModal({
      title: '退货物流信息',
      content: '快递公司：' + (company || '未知') + '\n快递单号：' + (trackingNo || '暂无'),
      showCancel: false
    })
  },

  viewOrderLogistics(e) {
    const item = e.currentTarget.dataset.item
    const order = item.order
    const trackingNo = order.shippingNo
    const company = order.expressCompany
    if (trackingNo) {
      wx.showModal({
        title: '物流信息',
        content: '快递公司：' + (company || '未知') + '\n快递单号：' + trackingNo,
        showCancel: false
      })
    } else {
      wx.showModal({ title: '物流信息', content: '暂无物流信息', showCancel: false })
    }
  }
})
