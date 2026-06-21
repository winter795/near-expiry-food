// pages/mine/mine.js
const app = getApp()

Page({
  data: {
    userInfo: null,
    stats: {
      orderCount: 0,
      totalSpent: 0,
      totalRefunded: 0
    },
    unreadCount: 0,
    cdnBaseUrl: '',
    // 充值相关
    showRechargeDialog: false,
    rechargeAmount: '',
    rechargePassword: '',
    showRechargePasswordDialog: false,
    showPaymentMethodDialog: false,
    selectedPaymentMethod: ''
  },

  onShow() {
    this.setData({ cdnBaseUrl: getApp().globalData.cdnBaseUrl })
    this.checkLogin()
  },

  // 检查登录状态
  async checkLogin() {
    const token = wx.getStorageSync('token')
    let userInfo = wx.getStorageSync('userInfo')

    // 保存当前数据，用于失败时恢复
    const originalStats = this.data.stats
    const originalUnreadCount = this.data.unreadCount

    if (token && userInfo) {
      // 先用本地数据显示
      this.setData({ userInfo })

      try {
        // 从后端获取最新用户信息
        const res = await app.get('/user/info')
        if (res && res.code === 200) {
          let latestUserInfo = res.data
          // 如果 data 是对象且包含 balance 字段，直接使用
          // 否则可能需要从其他字段获取
          if (!latestUserInfo || typeof latestUserInfo !== 'object') {
            latestUserInfo = {}
          }
          // 更新本地存储和页面数据
          wx.setStorageSync('userInfo', latestUserInfo)
          this.setData({ userInfo: latestUserInfo })
        }
      } catch (err) {
        console.error('获取用户信息失败:', err)
      }

      this.loadStats().catch(err => {
        // 失败时恢复原有数据
        console.error('加载统计数据失败:', err)
        this.setData({ stats: originalStats })
      })
      this.loadUnreadCount().catch(err => {
        console.error('加载未读数失败:', err)
        this.setData({ unreadCount: originalUnreadCount })
      })
    } else {
      this.setData({
        userInfo: null,
        stats: { orderCount: 0, totalSpent: 0, totalRefunded: 0 },
        unreadCount: 0
      })
    }
  },

  // 加载统计数据
  async loadStats() {
    try {
      const res = await app.get('/user/stats')
      const data = res.data || {}

      this.setData({
        stats: {
          orderCount: data.orderCount || 0,
          totalSpent: data.totalSpent || '0',
          totalRefunded: data.totalRefunded || '0'
        }
      })
    } catch (err) {
      console.error('加载统计数据失败:', err)
      // Fallback: 尝试从订单数据计算
      try {
        const res = await app.get('/orders')
        const orders = res.data.data || res.data.records || []
        let totalSpent = 0
        let totalRefunded = 0

        orders.forEach(order => {
          const amount = order.order?.totalAmount || 0
          if (order.order?.status === 'refunded' || order.order?.refundStatus === 'success') {
            totalRefunded += amount
          } else if (order.order?.status === 'completed') {
            totalSpent += amount
          }
        })

        this.setData({
          stats: {
            orderCount: orders.length,
            totalSpent: totalSpent.toFixed(2),
            totalRefunded: totalRefunded.toFixed(2)
          }
        })
      } catch (e) {
        console.error('备用方案也失败:', e)
      }
    }
  },

  // 加载未读消息
  async loadUnreadCount() {
    try {
      // 使用正确的API
      const res = await app.get('/messages/unread-count-by-category')
      const data = res.data || {}
      // 总未读数 = 系统消息 + 订单消息 + 客服消息
      const count = (data.order || 0) + (data.announcement || 0) + (data.cs || 0)
      this.setData({ unreadCount: count })

      if (count > 0) {
        wx.setTabBarBadge({ index: 3, text: String(count > 99 ? '99+' : count) })
      } else {
        wx.removeTabBarBadge({ index: 3 })
      }
    } catch (err) {
      console.error('加载未读消息失败:', err)
      this.setData({ unreadCount: 0 })
    }
  },

  // 去登录
  goToLogin() {
    wx.navigateTo({ url: '/pages/login/login' })
  },

  // 去订单列表
  goToOrders() {
    wx.switchTab({ url: '/pages/orders/orders' })
  },

  // 去消息中心（TabBar页面使用switchTab）
  goToMessages() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }
    wx.switchTab({ url: '/pages/messages/messages' })
  },

  // 去地址管理
  goToAddress() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }
    wx.setStorageSync('selectAddressFromCart', true)
    wx.navigateTo({ url: '/pages/address/address' })
  },

  // 去设置
  goToSettings() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }
    wx.navigateTo({ url: '/pages/settings/settings' })
  },

  // 退出登录
  logout() {
    wx.showModal({
      title: '提示',
      content: '确定要退出登录吗？',
      success: (res) => {
        if (res.confirm) {
          // 清除存储
          wx.removeStorageSync('token')
          wx.removeStorageSync('userInfo')

          // 清除globalData
          const app = getApp()
          if (app.globalData) {
            app.globalData.token = null
          }

          // 刷新当前页面显示未登录状态
          this.setData({ userInfo: null })

          // 跳转到登录页面
          wx.reLaunch({ url: '/pages/login/login' })
        }
      }
    })
  },

  // 更换头像
  changeAvatar() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }

    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: async (res) => {
        const tempFilePath = res.tempFiles[0].tempFilePath
        wx.showLoading({ title: '上传中' })

        try {
          // 上传头像文件 - 使用 Promise 包装
          const uploadRes = await new Promise((resolve, reject) => {
            wx.uploadFile({
              url: `${app.globalData.baseUrl}/user/avatar`,
              filePath: tempFilePath,
              name: 'file',
              header: {
                'Authorization': 'Bearer ' + token
              },
              success: resolve,
              fail: reject
            })
          })

          console.log('上传响应:', uploadRes)
          console.log('statusCode:', uploadRes.statusCode)
          console.log('data:', uploadRes.data)

          // 处理响应数据
          let uploadData
          if (typeof uploadRes.data === 'string') {
            try {
              uploadData = JSON.parse(uploadRes.data)
            } catch (e) {
              console.error('JSON解析失败:', uploadRes.data)
              uploadData = { code: 500, message: '解析失败' }
            }
          } else {
            uploadData = uploadRes.data
          }

          // 检查业务状态码
          if (uploadData.code === 200 && uploadData.data && uploadData.data.url) {
            const avatarUrl = uploadData.data.url

            // 更新用户信息
            const userInfo = { ...this.data.userInfo, avatar: avatarUrl }
            wx.setStorageSync('userInfo', userInfo)
            this.setData({ userInfo })
            wx.showToast({ title: '头像更新成功', icon: 'success' })
          } else {
            console.error('上传失败:', uploadData)
            wx.showToast({ title: uploadData.message || '上传失败', icon: 'none' })
          }
        } catch (err) {
          console.error('上传头像失败:', err)
          wx.showToast({ title: err.message || '上传失败', icon: 'none' })
        } finally {
          wx.hideLoading()
        }
      }
    })
  },

  // 更改昵称
  changeNickname() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }

    wx.showModal({
      title: '修改昵称',
      editable: true,
      placeholderText: '请输入新昵称',
      success: async (res) => {
        if (res.confirm && res.content && res.content.trim()) {
          const newNickname = res.content.trim()
          wx.showLoading({ title: '保存中' })

          try {
            await app.put('/user/info', {
              nickname: newNickname
            })

            const userInfo = { ...this.data.userInfo, nickname: newNickname }
            wx.setStorageSync('userInfo', userInfo)
            this.setData({ userInfo })
            wx.showToast({ title: '昵称更新成功', icon: 'success' })
          } catch (err) {
            console.error('更新昵称失败:', err)
            wx.showToast({ title: '更新失败', icon: 'none' })
          } finally {
            wx.hideLoading()
          }
        }
      }
    })
  },

  onPullDownRefresh() {
    this.checkLogin().then(() => {
      wx.stopPullDownRefresh()
    }).catch(() => {
      wx.stopPullDownRefresh()
    })
  },

  // 充值相关
  openRechargeDialog() {
    this.setData({
      showRechargeDialog: true,
      rechargeAmount: ''
    })
  },

  closeRechargeDialog() {
    this.setData({
      showRechargeDialog: false,
      rechargeAmount: ''
    })
  },

  onRechargeAmountInput(e) {
    this.setData({ rechargeAmount: e.detail.value })
  },

  // 选择充值金额
  selectRechargeAmount(e) {
    const amount = e.currentTarget.dataset.amount
    this.setData({ rechargeAmount: String(amount) })
  },

  // 打开充值密码输入弹窗
  openRechargePasswordDialog() {
    const { rechargeAmount } = this.data

    if (!rechargeAmount || isNaN(Number(rechargeAmount)) || Number(rechargeAmount) <= 0) {
      wx.showToast({ title: '请输入正确的充值金额', icon: 'none' })
      return
    }

    this.setData({
      showRechargeDialog: false,
      showPaymentMethodDialog: true,
      selectedPaymentMethod: ''
    })
  },

  // 关闭支付方式选择弹窗
  closePaymentMethodDialog() {
    this.setData({
      showPaymentMethodDialog: false,
      rechargeAmount: '',
      selectedPaymentMethod: ''
    })
  },

  // 选择支付方式
  selectPaymentMethod(e) {
    const method = e.currentTarget.dataset.method
    this.setData({ selectedPaymentMethod: method })
  },

  // 确认支付方式，打开密码输入
  confirmPaymentMethod() {
    const { selectedPaymentMethod } = this.data

    if (!selectedPaymentMethod) {
      wx.showToast({ title: '请选择支付方式', icon: 'none' })
      return
    }

    this.setData({
      showPaymentMethodDialog: false,
      showRechargePasswordDialog: true,
      rechargePassword: ''
    })
  },

  // 关闭充值密码输入弹窗
  closeRechargePasswordDialog() {
    this.setData({
      showRechargePasswordDialog: false,
      rechargePassword: '',
      selectedPaymentMethod: ''
    })
  },

  // 输入充值密码
  onRechargePasswordInput(e) {
    this.setData({ rechargePassword: e.detail.value })
  },

  // 密码弹窗打开时强制清空上次的密码
  onRechargePasswordDialogOpen() {
    this.setData({ rechargePassword: '' })
  },

  // 确认充值
  async confirmRecharge() {
    const { rechargeAmount, rechargePassword, selectedPaymentMethod } = this.data

    // 验证支付密码（模拟校验：6位数字）
    if (!rechargePassword) {
      wx.showToast({ title: '请输入支付密码', icon: 'none' })
      return
    }

    if (rechargePassword.length !== 6) {
      wx.showToast({ title: '支付密码必须为6位', icon: 'none' })
      return
    }

    wx.showLoading({ title: '充值中' })

    try {
      const res = await app.post('/user/recharge', {
        amount: Number(rechargeAmount),
        paymentMethod: selectedPaymentMethod
      })

      wx.hideLoading()

      if (res && (res.code === 200 || res.code === 0)) {
        this.setData({
          showRechargePasswordDialog: false,
          showRechargeDialog: false,
          rechargeAmount: '',
          rechargePassword: '',
          selectedPaymentMethod: ''
        })

        // 刷新用户信息
        await this.checkLogin()

        wx.showToast({ title: '充值成功', icon: 'success' })
      } else {
        wx.showToast({ title: res.message || '充值失败', icon: 'none' })
      }
    } catch (err) {
      wx.hideLoading()
      console.error('充值失败:', err)
      wx.showToast({ title: '充值失败', icon: 'none' })
    }
  }
})
