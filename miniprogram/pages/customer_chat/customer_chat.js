// pages/customer_chat/customer_chat.js
const app = getApp()
const { formatAvatar } = require('../../utils/util')

Page({
  data: {
    messages: [],
    inputText: '',
    sessionId: null,
    loading: false,
    sending: false,
    customerUnreadCount: 0,
    timer: null,
    // 存储 bound 方法，用于移除事件监听
    boundOnChatMessage: null,
    boundOnSessionEnded: null,
    // 客服信息
    csId: null,
    csAvatar: '',
    csNickname: '',
    csMerchantName: '',
    // 用户信息
    userAvatar: '',
    // 图片基础路径
    baseUrl: getApp().globalData.cdnBaseUrl,
    // 待发送的图片
    pendingImage: null,
    // 从食品详情页分享的食品信息
    sharedProduct: null
  },

  onLoad(options) {
    // 保存 bound 方法
    this.data.boundOnChatMessage = this.onNewMessage.bind(this)
    this.data.boundOnSessionEnded = this.onSessionEnded.bind(this)
    // 监听新消息
    app.on('chatMessage', this.data.boundOnChatMessage)
    // 监听会话结束事件
    app.on('sessionEnded', this.data.boundOnSessionEnded)

    // 解析食品信息（从食品详情页传递）
    let sharedProduct = null
    if (options.productInfo) {
      try {
        sharedProduct = JSON.parse(decodeURIComponent(options.productInfo))
      } catch (e) {
        console.error('解析食品信息失败:', e)
      }
    }

    // 如果有sessionId参数，直接使用
    if (options.sessionId) {
      this.setData({
        sessionId: parseInt(options.sessionId),
        merchantId: options.merchantId ? parseInt(options.merchantId) : null,
        sharedProduct
      })
      this.loadMessages()
      this.loadSessionInfo()
    } else {
      this.setData({ sharedProduct })
      this.loadChatSession(options.merchantId ? parseInt(options.merchantId) : null)
    }
    // 启动消息轮询（作为 WebSocket 的备用）
    this.startPolling()
  },

  // 加载会话信息（获取客服ID等）
  async loadSessionInfo() {
    const { sessionId } = this.data
    if (!sessionId) return

    try {
      const res = await app.get(`/chat/session-status?sessionId=${sessionId}`)
      console.log('loadSessionInfo 返回数据:', JSON.stringify(res.data))
      if (res.data) {
        const userInfo = wx.getStorageSync('userInfo') || {}
        const baseUrl = this.data.baseUrl.replace('/api', '')
        console.log('设置 csAvatar:', res.data.csAvatar)
        console.log('设置 csNickname:', res.data.csNickname)
        console.log('设置 csMerchantName:', res.data.csMerchantName)
        this.setData({
          csId: res.data.csId || null,
          csAvatar: res.data.csAvatar ? (res.data.csAvatar.startsWith('http') ? res.data.csAvatar : baseUrl + res.data.csAvatar) : '',
          csNickname: res.data.csNickname || '客服',
          csMerchantName: res.data.csMerchantName || '',
          userAvatar: userInfo.avatar ? (userInfo.avatar.startsWith('http') ? userInfo.avatar : baseUrl + userInfo.avatar) : ''
        })
      }
    } catch (err) {
      console.error('加载会话信息失败:', err)
    }
  },

  onUnload() {
    // 停止轮询
    this.stopPolling()
    // 移除事件监听
    if (this.data.boundOnChatMessage) {
      app.off('chatMessage', this.data.boundOnChatMessage)
    }
    if (this.data.boundOnSessionEnded) {
      app.off('sessionEnded', this.data.boundOnSessionEnded)
    }
  },

  // WebSocket 新消息回调
  onNewMessage(data) {
    // 如果是当前会话的消息，刷新
    if (data.sessionId === this.data.sessionId || !this.data.sessionId) {
      this.loadMessages()
    }
    // 更新未读数
    this.loadChatSession()
  },

  // 会话结束回调（客服结束会话时触发）
  onSessionEnded(data) {
    // 检查是否是当前会话
    if (data && data.sessionId === this.data.sessionId) {
      wx.showToast({ title: '会话已结束', icon: 'none' })
    }
  },

  // 启动消息轮询
  startPolling() {
    this.timer = setInterval(() => {
      if (this.data.sessionId) {
        this.loadMessages()
        // 同时检查会话状态，看是否已被客服结束
        this.checkSessionEndStatus()
      }
    }, 3000) // 每3秒刷新一次
  },

  // 检查会话是否已结束
  async checkSessionEndStatus() {
    const { sessionId } = this.data
    if (!sessionId) return

    try {
      const res = await app.get('/chat/session-status', { sessionId })
      if (res.data && res.data.status === 'ended') {
        wx.showToast({ title: '会话已结束', icon: 'none' })
        this.stopPolling()
      }
    } catch (e) {
      // ignore
    }
  },

  // 停止轮询
  stopPolling() {
    if (this.timer) {
      clearInterval(this.timer)
      this.timer = null
    }
  },

  onShow() {
    this.loadMessages()
    this.markAsRead()
  },

  async loadChatSession(merchantId) {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }

    this.setData({ loading: true, merchantId: merchantId || null })

    try {
      // 获取或创建聊天会话，传递 merchantId
      const res = await app.post('/chat/session', { merchantId: merchantId || null })

      // 检查是否返回错误（没有客服）
      if (res.code !== 200 || res.data.noCs) {
        wx.showModal({
          title: '提示',
          content: res.data?.message || '当前商家还没有客服，请稍后再试',
          showCancel: false,
          success: () => {
            wx.navigateBack()
          }
        })
        return
      }

      if (res.data && (res.data.id || res.data.sessionId)) {
        const userInfo = wx.getStorageSync('userInfo') || {}
        const baseUrl = this.data.baseUrl.replace('/api', '')
        this.setData({
          sessionId: res.data.id || res.data.sessionId,
          csId: res.data.csId || null,
          customerUnreadCount: res.data.customerUnreadCount || 0,
          csAvatar: res.data.csAvatar ? (res.data.csAvatar.startsWith('http') ? res.data.csAvatar : baseUrl + res.data.csAvatar) : '',
          csNickname: res.data.csNickname || '客服',
          csMerchantName: res.data.csMerchantName || '',
          userAvatar: userInfo.avatar ? (userInfo.avatar.startsWith('http') ? userInfo.avatar : baseUrl + userInfo.avatar) : ''
        })
        this.loadMessages()
      }
    } catch (err) {
      console.error('获取聊天会话失败:', err)
      if (err.message && err.message.includes('没有客服')) {
        wx.showModal({
          title: '提示',
          content: '当前商家还没有客服，请稍后再试',
          showCancel: false,
          success: () => {
            wx.navigateBack()
          }
        })
      }
    } finally {
      this.setData({ loading: false })
    }
  },

  async loadMessages() {
    const { sessionId } = this.data
    if (!sessionId) return

    try {
      const res = await app.get(`/chat/messages/${sessionId}`)

      if (res.data && Array.isArray(res.data)) {
        const baseUrl = this.data.baseUrl.replace('/api', '')
        // 处理消息，添加时间戳格式化和头像URL格式化
        const messages = res.data.map(msg => ({
          ...msg,
          time: this.formatTime(msg.createdAt),
          // 格式化发送者头像URL
          senderAvatar: msg.senderAvatar ? (msg.senderAvatar.startsWith('http') ? msg.senderAvatar : baseUrl + msg.senderAvatar) : '',
          // 格式化图片URL
          imageUrl: msg.imageUrl ? (msg.imageUrl.startsWith('http') ? msg.imageUrl : baseUrl + msg.imageUrl) : ''
        }))
        this.setData({ messages })

        // 滚动到底部
        this.scrollToBottom()
      }
    } catch (err) {
      console.error('加载消息失败:', err)
    }
  },

  async sendMessage() {
    const { inputText, sessionId, sending, pendingImage } = this.data

    if (!inputText.trim() && !pendingImage) {
      wx.showToast({ title: '请输入内容或选择图片', icon: 'none' })
      return
    }

    if (sending) return

    if (!sessionId) {
      wx.showToast({ title: '会话不存在', icon: 'none' })
      return
    }

    this.setData({ sending: true })

    try {
      let imageUrl = null

      // 如果有待发送的图片，先上传
      if (pendingImage) {
        const uploadRes = await app.uploadFile('/upload', pendingImage, 'file')
        if (uploadRes.code === 200 || uploadRes.code === 0) {
          imageUrl = uploadRes.data?.url || uploadRes.data
        } else {
          wx.showToast({ title: '图片上传失败', icon: 'none' })
          this.setData({ sending: false })
          return
        }
      }

      const res = await app.post('/chat/send', {
        sessionId: sessionId,
        content: inputText.trim() || (imageUrl ? '[图片]' : ''),
        messageType: imageUrl ? 'image' : 'text',
        imageUrl: imageUrl
      })

      // 清空输入框和待发送图片并刷新消息
      this.setData({ inputText: '', pendingImage: null })
      this.loadMessages()
      // 发送消息后更新TabBar徽章
      app.checkUnreadMessages()
    } catch (err) {
      console.error('发送消息失败:', err)
      wx.showToast({ title: '发送失败', icon: 'none' })
    } finally {
      this.setData({ sending: false })
    }
  },

  async markAsRead() {
    const { sessionId } = this.data
    if (!sessionId) return

    try {
      await app.post(`/chat/mark-read/${sessionId}`, {})
      // 标记已读后立即更新TabBar徽章
      app.checkUnreadMessages()
    } catch (err) {
      console.error('标记已读失败:', err)
    }
  },

  onInputChange(e) {
    this.setData({ inputText: e.detail.value })
  },

  onSendTap() {
    this.sendMessage()
  },

  scrollToBottom() {
    wx.createSelectorQuery().select('#message-list')
      .boundingClientRect((rect) => {
        if (rect) {
          wx.pageScrollTo({
            scrollTop: rect.height,
            duration: 0
          })
        }
      }).exec()
  },

  formatTime(dateStr) {
    if (!dateStr) return ''
    const date = new Date(dateStr)
    const hours = String(date.getHours()).padStart(2, '0')
    const minutes = String(date.getMinutes()).padStart(2, '0')
    return `${hours}:${minutes}`
  },


  // 选择图片
  chooseImage() {
    wx.chooseMessageFile({
      count: 1,
      type: 'image',
      success: (res) => {
        console.log('chooseMessageFile success:', res)
        if (res.tempFiles && res.tempFiles.length > 0) {
          const filePath = res.tempFiles[0].path
          this.setData({ pendingImage: filePath })
          wx.showToast({ title: '已选择图片', icon: 'success', duration: 1000 })
        }
      },
      fail: (err) => {
        console.log('chooseMessageFile fail:', err)
        if (err.errMsg && err.errMsg.includes('cancel')) {
          return
        }
        wx.showToast({ title: '选择图片失败', icon: 'none' })
      }
    })
  },

  // 删除待发送图片
  removePendingImage() {
    this.setData({ pendingImage: null })
  },

  // 点击食品卡片 - 跳转到食品详情
  onProductCardTap() {
    const { sharedProduct } = this.data
    if (sharedProduct && sharedProduct.id) {
      wx.navigateTo({
        url: `/pages/detail/detail?id=${sharedProduct.id}`
      })
    }
  },

  // 快捷发送食品信息给客服
  async sendWithProduct() {
    const { sessionId, sharedProduct, sending } = this.data
    if (!sessionId || !sharedProduct || sending) return

    this.setData({ sending: true })

    try {
      const res = await app.post('/chat/send', {
        sessionId: sessionId,
        content: `[食品咨询] ${sharedProduct.name}`,
        messageType: 'product',
        productId: sharedProduct.id,
        productName: sharedProduct.name,
        productPrice: sharedProduct.price,
        productImage: sharedProduct.image
      })

      if (res.code === 200 || res.code === 0) {
        // 清空食品卡片
        this.setData({ sharedProduct: null })
        this.loadMessages()
      } else {
        wx.showToast({ title: '发送失败', icon: 'none' })
      }
    } catch (err) {
      console.error('发送食品信息失败:', err)
      wx.showToast({ title: '发送失败', icon: 'none' })
    } finally {
      this.setData({ sending: false })
    }
  },

  // 查看食品卡片（点击食品消息跳转详情）
  viewProductCard(e) {
    const productId = e.currentTarget.dataset.id
    if (productId) {
      wx.navigateTo({
        url: `/pages/detail/detail?id=${productId}`
      })
    }
  },

  // 预览图片
  previewImage(e) {
    const url = e.currentTarget.dataset.url
    if (url) {
      wx.previewImage({
        urls: [url],
        current: url
      })
    }
  },

  onPullDownRefresh() {
    this.loadMessages().then(() => {
      wx.stopPullDownRefresh()
    })
  },

  // 打开评价弹窗
  // 查看客服资料
  async viewCsProfile() {
    let { csId, sessionId } = this.data

    // 如果csId为空但有sessionId，尝试从会话信息获取
    if (!csId && sessionId) {
      try {
        const res = await app.get(`/chat/session-status?sessionId=${sessionId}`)
        if (res.data && res.data.csId) {
          wx.navigateTo({
            url: `/pages/cs-profile/cs-profile?csId=${res.data.csId}`
          })
          return
        }
      } catch (err) {
        console.error('获取客服信息失败:', err)
      }
    }

    // 如果csId已设置，直接跳转
    if (csId) {
      wx.navigateTo({
        url: `/pages/cs-profile/cs-profile?csId=${csId}`
      })
      return
    }

    wx.showToast({ title: '客服信息无效', icon: 'none' })
  },

})
