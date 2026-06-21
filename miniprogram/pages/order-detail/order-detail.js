// pages/order-detail/order-detail.js
const app = getApp()
const { ORDER_STATUS, getOrderStatusText, getRefundStatusText } = require('../../utils/orderStatus.js')

Page({
  data: {
    order: null,
    timeline: [],
    loading: true,
    cdnBaseUrl: '',
    orderId: null,
    showReturnPopup: false,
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
    ]
  },

  onLoad(options) {
    this.setData({ cdnBaseUrl: getApp().globalData.cdnBaseUrl })
    if (options.id) {
      this.setData({ orderId: options.id })
      this.loadOrderDetail(options.id)
    } else {
      wx.showToast({ title: '订单不存在', icon: 'none' })
      setTimeout(() => {
        wx.navigateBack()
      }, 1500)
    }
  },

  onShow() {
    if (this.data.orderId) {
      this.loadOrderDetail(this.data.orderId)
    }
  },

  async loadOrderDetail(orderId) {
    this.setData({ loading: true })
    try {
      const res = await app.get(`/orders/${orderId}`)
      if (res.code === 200 && res.data) {
        const order = res.data.order || res.data
        const items = res.data.items || []
        const rawTimeline = res.data.timeline || []
        const timelineType = order.timelineType || 'normal'

        // 处理时间线数据 - 添加分隔标记
        let normalItems = []
        let refundItems = []

        rawTimeline.forEach((item, index) => {
          const formatted = {
            ...item,
            formattedTime: this.formatTime(item.time)
          }
          if (item.type === 'normal' || item.type === 'cancelled') {
            normalItems.push(formatted)
          } else if (item.type === 'refund') {
            refundItems.push(formatted)
          }
        })

        // 标记最后一个元素
        if (normalItems.length > 0) {
          normalItems[normalItems.length - 1].isLastNormal = true
        }
        if (refundItems.length > 0) {
          refundItems[refundItems.length - 1].isLastRefund = true
        }

        // 合并为单一 timeline 数组供模板使用
        const timeline = [...normalItems, ...refundItems]

        this.setData({
          order: order,
          items: items,
          timeline: timeline,
          loading: false
        })
      } else {
        wx.showToast({ title: '加载失败', icon: 'none' })
        this.setData({ loading: false })
      }
    } catch (err) {
      console.error('加载订单详情失败:', err)
      wx.showToast({ title: '加载失败', icon: 'none' })
      this.setData({ loading: false })
    }
  },

  formatTime(time) {
    if (!time) return ''
    const date = new Date(time)
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    const hour = String(date.getHours()).padStart(2, '0')
    const minute = String(date.getMinutes()).padStart(2, '0')
    return `${month}-${day} ${hour}:${minute}`
  },

  // 复制订单号
  copyOrderNo() {
    if (this.data.order && this.data.order.orderNo) {
      wx.setClipboardData({
        data: this.data.order.orderNo,
        success: () => {
          wx.showToast({ title: '已复制', icon: 'success' })
        }
      })
    }
  },

  // 查看物流
  viewLogistics() {
    const order = this.data.order
    if (!order || !order.shippingNo) return
    wx.showModal({
      title: '物流信息',
      content: `${order.expressCompany || '快递'}\n单号：${order.shippingNo}`,
      showCancel: false,
      confirmText: '知道了'
    })
  },

  // 确认收货
  confirmReceive() {
    const order = this.data.order
    wx.showModal({
      title: '提示',
      content: '确认已收到食品吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await app.put(`/orders/${order.id}/confirm`)
            wx.showToast({ title: '已确认收货', icon: 'success' })
            this.loadOrderDetail(order.id)
          } catch (err) {
            wx.showToast({ title: err.message || '操作失败', icon: 'none' })
          }
        }
      }
    })
  },

  // 再次购买
  repurchase() {
    const order = this.data.order
    wx.showLoading({ title: '加载中' })
    wx.navigateTo({
      url: `/pages/detail/detail?id=${order.items && order.items[0] ? order.items[0].productId : ''}`
    })
    wx.hideLoading()
  },

  // 显示填写物流弹窗
  showReturnDialog() {
    this.setData({ showReturnPopup: true, returnLogistics: { trackingNo: '', companyIndex: '' } })
  },

  // 关闭物流弹窗
  closeReturnPopup() {
    this.setData({ showReturnPopup: false })
  },

  // 物流公司选择
  onCompanyChange(e) {
    this.setData({ 'returnLogistics.companyIndex': e.detail.value })
  },

  // 物流单号输入
  onTrackingNoInput(e) {
    this.setData({ 'returnLogistics.trackingNo': e.detail })
  },

  // 提交物流信息
  async submitReturn() {
    const order = this.data.order
    const { trackingNo, companyIndex } = this.data.returnLogistics
    const logisticsCompanies = this.data.logisticsCompanies

    if (companyIndex === '' || companyIndex === null) {
      wx.showToast({ title: '请选择物流公司', icon: 'none' })
      return
    }

    if (!trackingNo || !trackingNo.trim()) {
      wx.showToast({ title: '请输入快递单号', icon: 'none' })
      return
    }

    const company = logisticsCompanies[companyIndex].name
    const companyValue = logisticsCompanies[companyIndex].value

    try {
      await app.put(`/orders/${order.id}/return/shipping?shippingNo=${encodeURIComponent(trackingNo)}&shippingCompany=${encodeURIComponent(company)}`)
      wx.showToast({ title: '已提交物流信息' })
      this.setData({ showReturnPopup: false })
      this.loadOrderDetail(order.id)
    } catch (err) {
      wx.showToast({ title: err.message || '提交失败', icon: 'none' })
    }
  },

  // 取消售后
  async cancelAfterSale() {
    const order = this.data.order
    wx.showModal({
      title: '提示',
      content: '确定要取消售后申请吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await app.put(`/orders/${order.id}/refund/cancel`)
            wx.showToast({ title: '已取消售后' })
            this.loadOrderDetail(order.id)
          } catch (err) {
            wx.showToast({ title: err.message || '操作失败', icon: 'none' })
          }
        }
      }
    })
  },

  // 跳转到食品详情页
  goToProductDetail(e) {
    const productId = e.currentTarget.dataset.id
    if (productId) {
      wx.navigateTo({
        url: `/pages/detail/detail?id=${productId}`
      })
    }
  },


})