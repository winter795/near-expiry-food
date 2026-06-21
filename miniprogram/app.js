// app.js
const config = require('./config')

App({
  globalData: {
    userInfo: null,
    token: null,
    baseUrl: config.baseUrl,
    cdnBaseUrl: config.baseUrl.replace(/\/api$/, ''),  // 图片等静态资源的根URL
    unreadMessageTimer: null,  // 消息轮询定时器
    announcementTimer: null,    // 公告轮询定时器
    eventListeners: {},         // 事件监听器
    selectAddressFromCart: false, // 地址选择模式标记
    // WebSocket 相关
    wsConnection: null,
    wsStatus: 'disconnected',
    wsReconnectTimer: null,
    wsHeartbeatTimer: null,
    wsReconnectAttempts: 0,     // 重连次数
    wsMaxReconnectAttempts: 5,  // 最大重连次数
    wsBaseReconnectDelay: 1000, // 基础重连延迟（毫秒）
    offlineMessages: []         // 离线消息缓存
  },

  onLaunch() {
    this.checkLoginStatus()
    this.startMessagePolling()
    this.startAnnouncementPolling()
  },

  onShow() {
    this.startMessagePolling()
    this.startAnnouncementPolling()
    this.connectWebSocket()
    // 应用进入前台时立即检查未读消息，更新TabBar徽章
    this.checkUnreadMessages()
  },

  onHide() {
    this.stopMessagePolling()
    this.stopAnnouncementPolling()
  },

  // 启动公告轮询（每10秒检查一次新公告）
  startAnnouncementPolling() {
    if (this.globalData.announcementTimer) {
      return
    }

    const token = wx.getStorageSync('token')
    if (!token) return

    // 每10秒检查一次新公告
    this.globalData.announcementTimer = setInterval(() => {
      this.checkNewAnnouncements()
    }, 10000)

    // 立即检查一次
    this.checkNewAnnouncements()
  },

  // 停止公告轮询
  stopAnnouncementPolling() {
    if (this.globalData.announcementTimer) {
      clearInterval(this.globalData.announcementTimer)
      this.globalData.announcementTimer = null
    }
  },

  // 检查新公告
  async checkNewAnnouncements() {
    const token = this.globalData.token
    if (!token) return

    try {
      const res = await this.get('/announcements')
      const announcements = res.data || []

      if (announcements.length > 0) {
        const latest = announcements[0]
        const lastReadId = wx.getStorageSync('lastReadAnnouncementId')

        // 如果是新公告，触发事件
        if (latest.id !== lastReadId) {
          // 触发全局事件
          this.emit('newAnnouncement', latest)

          // 通知首页刷新
          const pages = getCurrentPages()
          const homePage = pages.find(p => p.route === 'pages/index/index')
          if (homePage && homePage.checkNewAnnouncements) {
            homePage.checkNewAnnouncements()
          }

          // 显示新公告提示
          wx.showToast({
            title: '收到新公告',
            icon: 'none',
            duration: 2000
          })
        }
      }
    } catch (err) {
      // 忽略错误
    }
  },

  // 启动消息轮询
  startMessagePolling() {
    // 如果已有定时器，先清除
    if (this.globalData.unreadMessageTimer) {
      return
    }

    const token = wx.getStorageSync('token')
    if (!token) return

    // 每5秒检查一次未读消息（改为更短的间隔提升实时性）
    this.globalData.unreadMessageTimer = setInterval(() => {
      this.checkUnreadMessages()
    }, 5000)

    // 立即检查一次
    this.checkUnreadMessages()
  },

  // 停止消息轮询
  stopMessagePolling() {
    if (this.globalData.unreadMessageTimer) {
      clearInterval(this.globalData.unreadMessageTimer)
      this.globalData.unreadMessageTimer = null
    }
  },

  // 检查未读消息数量
  async checkUnreadMessages() {
    const token = this.globalData.token
    if (!token) return

    try {
      const res = await this.get('/messages/unread-count-by-category')
      const data = res.data || {}

      // 计算总未读数
      const total = (data.order || 0) + (data.announcement || 0) + (data.cs || 0)

      // 更新TabBar徽章（消息是第4个tab，索引从0开始：首页0,购物车1,订单2,消息3）
      if (total > 0) {
        wx.setTabBarBadge({ index: 3, text: String(total > 99 ? '99+' : total) })
      } else {
        wx.removeTabBarBadge({ index: 3 })
      }
    } catch (err) {
      // 忽略错误
    }
  },

  // 检查特定分类的未读数（用于消息页面）
  async checkCategoryUnreadCount(category) {
    const token = this.globalData.token
    if (!token) return 0

    try {
      const res = await this.get('/messages/unread-count-by-category')
      return res.data?.[category] || 0
    } catch (err) {
      return 0
    }
  },

  // 事件发布-订阅系统
  on(event, callback) {
    if (!this.globalData.eventListeners[event]) {
      this.globalData.eventListeners[event] = []
    }
    this.globalData.eventListeners[event].push(callback)
  },

  off(event, callback) {
    if (!this.globalData.eventListeners[event]) return
    if (callback) {
      const index = this.globalData.eventListeners[event].indexOf(callback)
      if (index > -1) {
        this.globalData.eventListeners[event].splice(index, 1)
      }
    } else {
      this.globalData.eventListeners[event] = []
    }
  },

  emit(event, data) {
    if (!this.globalData.eventListeners[event]) return
    this.globalData.eventListeners[event].forEach(callback => {
      try {
        callback(data)
      } catch (e) {
        console.log('事件回调错误:', e)
      }
    })
  },

  // WebSocket 连接
  connectWebSocket() {
    const token = wx.getStorageSync('token')
    if (!token) return

    const userInfo = wx.getStorageSync('userInfo')
    if (!userInfo || !userInfo.id) return

    // 如果已有连接且状态正常，不重复连接
    if (this.globalData.wsConnection && this.globalData.wsStatus === 'connected') {
      return
    }

    // 关闭现有连接
    if (this.globalData.wsConnection) {
      try {
        this.globalData.wsConnection.close({
          success: () => {
            console.log('WebSocket connection closed')
          },
          fail: (err) => {
            // 忽略关闭错误（连接可能已不存在）
            console.log('WebSocket close error (ignored):', err)
          }
        })
      } catch (e) {
        // 忽略异常
        console.log('WebSocket close exception (ignored):', e)
      }
      this.globalData.wsConnection = null
    }

    const wsUrl = config.wsUrl
    const socket = wx.connectSocket({ url: wsUrl })

    this.globalData.wsConnection = socket
    this.globalData.wsStatus = 'connecting'

    socket.onOpen(() => {
      console.log('WebSocket connected')
      this.globalData.wsStatus = 'connected'
      this.globalData.wsReconnectAttempts = 0  // 重连成功后重置计数
      // 订阅个人消息队列
      this.subscribeQueue(userInfo.id)
      // 启动心跳
      this.startHeartbeat()
      // 发送离线缓存的消息
      this.sendOfflineMessages()
    })

    socket.onMessage((res) => {
      this.handleWebSocketMessage(res.data)
    })

    socket.onClose(() => {
      console.log('WebSocket closed')
      this.globalData.wsStatus = 'disconnected'
      this.stopHeartbeat()
      // 自动重连
      this.scheduleReconnect()
    })

    socket.onError((err) => {
      console.error('WebSocket error:', err)
      this.globalData.wsStatus = 'error'
    })
  },

  // 订阅消息队列
  subscribeQueue(userId) {
    const socket = this.globalData.wsConnection
    if (!socket) return
    // 发送 STOMP CONNECT 帧
    const connectFrame = `CONNECT\naccept-version:1.2\nhost:localhost\n\n\u0000`
    socket.send({ data: connectFrame })
    // 延迟发送订阅请求，等待 CONNECT 确认
    setTimeout(() => {
      const subscribeFrame = `SUBSCRIBE\nid:sub-1\ndestination:/queue/${userId}\n\n\u0000`
      socket.send({ data: subscribeFrame })
      console.log('WebSocket subscribed to /queue/' + userId)
    }, 100)
  },

  // 处理 WebSocket 消息
  handleWebSocketMessage(data) {
    // 解析 STOMP 消息帧
    if (data.includes('MESSAGE')) {
      // 提取 JSON body
      const bodyMatch = data.match(/body\n([\s\S]*?)\u0000/)
      if (bodyMatch) {
        try {
          const message = JSON.parse(bodyMatch[1])
          const type = message.type
          const messageData = message.data || message

          console.log('WebSocket 收到消息:', type, messageData)

          // 通过 eventBus 分发
          if (type === 'order') {
            this.emit('orderUpdate', messageData)
          } else if (type === 'logistics') {
            this.emit('logisticsUpdate', messageData)
          } else if (type === 'chat' || type === 'notification') {
            this.emit('chatMessage', messageData)
            this.emit('newMessage', messageData)
            // 收到新消息时，立即更新未读数和TabBar徽章
            this.checkUnreadMessages()
          } else if (type === 'session_ended') {
            // 客服结束会话
            this.emit('sessionEnded', messageData)
            // 同时更新未读数
            this.checkUnreadMessages()
          } else if (type === 'system') {
            // 系统消息也立即更新未读数
            this.checkUnreadMessages()
          }

          // 显示系统通知
          if (messageData.title) {
            wx.showToast({ title: messageData.title, icon: 'none' })
          }
        } catch (e) {
          console.error('解析 WebSocket 消息失败:', e)
        }
      }
    }
  },

  // 启动心跳
  startHeartbeat() {
    this.stopHeartbeat()
    this.globalData.wsHeartbeatTimer = setInterval(() => {
      if (this.globalData.wsConnection && this.globalData.wsStatus === 'connected') {
        this.globalData.wsConnection.send({ data: '\n' })
      }
    }, 15000) // 心跳间隔改为15秒
  },

  // 停止心跳
  stopHeartbeat() {
    if (this.globalData.wsHeartbeatTimer) {
      clearInterval(this.globalData.wsHeartbeatTimer)
      this.globalData.wsHeartbeatTimer = null
    }
  },

  // 安排重连（指数退避）
  scheduleReconnect() {
    if (this.globalData.wsReconnectTimer) return

    // 检查是否超过最大重连次数
    if (this.globalData.wsReconnectAttempts >= this.globalData.wsMaxReconnectAttempts) {
      console.log('WebSocket: 达到最大重连次数，停止重连')
      this.globalData.wsReconnectAttempts = 0
      return
    }

    // 指数退避：延迟 = 基础延迟 * 2^重连次数
    const delay = this.globalData.wsBaseReconnectDelay * Math.pow(2, this.globalData.wsReconnectAttempts)
    const actualDelay = Math.min(delay, 30000) // 最大30秒

    console.log(`WebSocket: ${actualDelay}ms 后进行第 ${this.globalData.wsReconnectAttempts + 1} 次重连`)

    this.globalData.wsReconnectTimer = setTimeout(() => {
      this.globalData.wsReconnectTimer = null
      this.globalData.wsReconnectAttempts++

      if (wx.getStorageSync('token')) {
        this.connectWebSocket()
      }
    }, actualDelay)
  },

  // 发送消息（支持离线缓存）
  sendWebSocketMessage(data) {
    const socket = this.globalData.wsConnection
    if (socket && this.globalData.wsStatus === 'connected') {
      socket.send({ data: JSON.stringify(data) })
    } else {
      // 离线时缓存消息
      this.globalData.offlineMessages.push(data)
      console.log('WebSocket: 离线消息已缓存', this.globalData.offlineMessages.length)
    }
  },

  // 发送离线缓存的消息
  sendOfflineMessages() {
    if (this.globalData.offlineMessages.length > 0 && this.globalData.wsStatus === 'connected') {
      console.log('WebSocket: 发送离线缓存的消息', this.globalData.offlineMessages.length)
      this.globalData.offlineMessages.forEach(msg => {
        this.globalData.wsConnection.send({ data: JSON.stringify(msg) })
      })
      this.globalData.offlineMessages = []
    }
  },

  // 检查WebSocket连接状态
  checkWsConnection() {
    return this.globalData.wsStatus === 'connected' && this.globalData.wsConnection
  },

  // 关闭 WebSocket 连接
  closeWebSocket() {
    this.stopHeartbeat()
    if (this.globalData.wsReconnectTimer) {
      clearTimeout(this.globalData.wsReconnectTimer)
      this.globalData.wsReconnectTimer = null
    }
    if (this.globalData.wsConnection) {
      this.globalData.wsConnection.close()
      this.globalData.wsConnection = null
      this.globalData.wsStatus = 'disconnected'
    }
  },

  checkLoginStatus() {
    const token = wx.getStorageSync('token')
    const userInfo = wx.getStorageSync('userInfo')
    if (token) {
      this.globalData.token = token
      this.globalData.userInfo = userInfo
    }
  },

  // 封装请求方法 - 自动处理JSON和表单参数
  request(options) {
    return new Promise((resolve, reject) => {
      const token = this.globalData.token
      const isFormData = options.contentType === 'form'

      wx.request({
        url: this.globalData.baseUrl + options.url,
        method: options.method || 'GET',
        data: options.data || {},
        header: {
          'Content-Type': isFormData ? 'application/x-www-form-urlencoded' : 'application/json',
          'Authorization': token ? `Bearer ${token}` : '',
          ...options.header
        },
        success: (res) => {
          if (res.data.code === 200) {
            resolve(res.data)
          } else if (res.data.code === 401) {
            wx.removeStorageSync('token')
            wx.removeStorageSync('userInfo')
            this.globalData.token = null
            this.globalData.userInfo = null
            wx.redirectTo({ url: '/pages/login/login' })
            reject(res.data)
          } else {
            wx.showToast({
              title: res.data.message || '请求失败',
              icon: 'none'
            })
            reject(res.data)
          }
        },
        fail: (err) => {
          wx.showToast({
            title: '网络请求失败',
            icon: 'none'
          })
          reject(err)
        }
      })
    })
  },

  // GET 请求
  get(url, data) {
    return this.request({ url, method: 'GET', data })
  },

  // POST 请求 - JSON格式
  post(url, data) {
    return this.request({ url, method: 'POST', data })
  },

  // POST 请求 - 表单格式（用于@RequestParam接口）
  postForm(url, data) {
    return this.request({ url, method: 'POST', data, contentType: 'form' })
  },

  // 文件上传
  uploadFile(url, filePath, name = 'file') {
    return new Promise((resolve, reject) => {
      const token = wx.getStorageSync('token')
      wx.uploadFile({
        url: this.globalData.baseUrl + url,
        filePath: filePath,
        name: name,
        header: {
          'Authorization': token ? `Bearer ${token}` : ''
        },
        success: (res) => {
          try {
            const data = JSON.parse(res.data)
            resolve(data)
          } catch (e) {
            reject(new Error('解析响应失败'))
          }
        },
        fail: (err) => {
          reject(err)
        }
      })
    })
  },

  // PUT 请求
  put(url, data) {
    return this.request({ url, method: 'PUT', data })
  },

  // PUT 请求 - 表单格式（用于@RequestParam接口）
  putForm(url, data) {
    return this.request({ url, method: 'PUT', data, contentType: 'form' })
  },

  // DELETE 请求
  delete(url, data) {
    return this.request({ url, method: 'DELETE', data })
  }
})
