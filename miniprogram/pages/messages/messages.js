// pages/messages/messages.js
const app = getApp()

Page({
  data: {
    currentTab: 'announcement',
    messages: [],
    // 各分类未读数量
    unreadCounts: {
      announcement: 0,
      cs: 0
    },
    // 存储 bound 方法，用于移除事件监听
    boundOnNewMessage: null,
    boundOnSessionEnded: null
  },

  onLoad() {
    this.loadUnreadCount()
    // 保存 bound 方法
    this.data.boundOnNewMessage = this.onNewMessage.bind(this)
    this.data.boundOnSessionEnded = this.onSessionEnded.bind(this)
    // 监听新消息
    app.on('newMessage', this.data.boundOnNewMessage)
    // 监听会话结束
    app.on('sessionEnded', this.data.boundOnSessionEnded)
  },

  onShow() {
    this.loadMessages()
    this.loadUnreadCount()
  },

  onUnload() {
    // 移除事件监听
    if (this.data.boundOnNewMessage) {
      app.off('newMessage', this.data.boundOnNewMessage)
    }
    if (this.data.boundOnSessionEnded) {
      app.off('sessionEnded', this.data.boundOnSessionEnded)
    }
  },

  // WebSocket 会话结束回调
  onSessionEnded(data) {
    this.loadMessages()
  },

  // WebSocket 新消息回调
  onNewMessage(data) {
    this.loadUnreadCount()
    this.loadMessages()
    // 同时更新TabBar徽章
    app.checkUnreadMessages()
  },

  onTabChange(e) {
    this.setData({ currentTab: e.detail.name })
    this.loadMessages()
  },

  // 点击客服消息条目进入聊天页面
  goToChat(e) {
    const sessionId = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/customer_chat/customer_chat?sessionId=${sessionId}` })
  },

  async loadUnreadCount() {
    const token = wx.getStorageSync('token')
    if (!token) return

    try {
      const res = await app.get('/messages/unread-count-by-category')
      if (res.data) {
        this.setData({
          unreadCounts: {
            announcement: res.data.announcement || 0,
            cs: res.data.cs || 0
          }
        })
        // 更新 TabBar 徽标（系统消息 + 客服消息 + 订单消息）
        const total = (res.data.announcement || 0) + (res.data.cs || 0) + (res.data.order || 0)
        this.updateTabBarBadge(total)
      }
    } catch (err) {
      console.error('加载未读数失败:', err)
    }
  },

  // 更新 TabBar 徽章
  updateTabBarBadge(total = 0) {
    if (total > 0) {
      wx.setTabBarBadge({
        index: 3,
        text: String(total > 99 ? '99+' : total)
      })
    } else {
      wx.removeTabBarBadge({
        index: 3
      })
    }
  },

  async loadMessages() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }

    wx.showLoading({ title: '加载中' })

    // 保存当前消息数据，用于失败时恢复
    const originalMessages = this.data.messages

    try {
      let res
      const { currentTab } = this.data

      if (currentTab === 'announcement') {
        // 系统消息
        res = await app.get('/messages', {})
      } else if (currentTab === 'cs') {
        // 客服消息：获取会话列表
        res = await app.get('/chat/sessions')
      }

      let messages = []
      // 检查 res 结构
      if (res && res.data) {
        if (Array.isArray(res.data)) {
          messages = res.data
        } else if (Array.isArray(res.data.list)) {
          messages = res.data.list
        } else if (res.data.records && Array.isArray(res.data.records)) {
          messages = res.data.records
        } else if (res.data.data && Array.isArray(res.data.data)) {
          messages = res.data.data
        }
      } else if (res && Array.isArray(res)) {
        messages = res
      }

      // 预处理客服头像URL
      const baseUrl = getApp().globalData.cdnBaseUrl
      messages = messages.map(msg => ({
        ...msg,
        csAvatar: msg.csAvatar ? (msg.csAvatar.startsWith('http') ? msg.csAvatar : baseUrl + msg.csAvatar) : ''
      }))

      // 如果返回空数据但原来有数据，保留原数据
      const finalMessages = (messages.length === 0 && originalMessages.length > 0)
        ? originalMessages
        : messages
      this.setData({ messages: finalMessages })
    } catch (err) {
      // 失败时恢复原有数据
      console.error('加载消息失败:', err)
      this.setData({ messages: originalMessages })
    } finally {
      wx.hideLoading()
    }
  },

  // 标记指定分类为已读
  async markCategoryAsRead(category) {
    if (!category || category === 'chat') return

    try {
      await app.put(`/messages/read-by-category?category=${category}`)
      // 更新本地未读计数
      this.loadUnreadCount()
    } catch (err) {
      console.error('标记已读失败:', err)
    }
  },

  viewDetail(e) {
    const item = e.currentTarget.dataset.item

    // 标记单条消息已读（如果是未读的话）
    if (item.isRead === 'unread') {
      // 先更新本地状态，立即反映已读效果
      const messages = this.data.messages.map(msg => {
        if (msg.id === item.id) {
          return { ...msg, isRead: 'read' }
        }
        return msg
      })
      this.setData({ messages })

      // 再调用后端接口
      this.markSingleAsRead(item.id)
    }

    // 显示详细内容
    wx.showModal({
      title: item.title,
      content: item.content,
      showCancel: false
    })
  },

  async markSingleAsRead(messageId) {
    try {
      await app.put(`/messages/${messageId}/read`)
      this.loadUnreadCount()
      app.checkUnreadMessages()
    } catch (err) {
      console.error('标记已读失败:', err)
    }
  },

  // 一键已读 - 标记当前分类
  async markAllRead() {
    wx.showLoading({ title: '处理中' })

    const { currentTab } = this.data

    try {
      if (currentTab === 'chat') {
        // 客服消息单独处理
        await app.put('/chat/messages/read-all')
      } else if (currentTab === 'announcement') {
        // 系统消息：同时标记 announcement 和 order 为已读
        await app.put('/messages/read-by-category?category=announcement')
        await app.put('/messages/read-by-category?category=order')
      }

      // 更新本地消息状态
      const messages = this.data.messages.map(item => ({
        ...item,
        isRead: 'read'
      }))
      this.setData({ messages })

      // 更新未读数量并同步TabBar徽章
      this.loadUnreadCount()
      app.checkUnreadMessages()

      wx.showToast({ title: '已标记已读', duration: 1000 })
    } catch (err) {
      console.error('一键已读失败:', err)
      wx.showToast({ title: '操作失败', icon: 'none', duration: 1000 })
    } finally {
      wx.hideLoading()
    }
  },

  onPullDownRefresh() {
    this.loadMessages()
    this.loadUnreadCount().then(() => {
      wx.stopPullDownRefresh()
    })
  },

})
