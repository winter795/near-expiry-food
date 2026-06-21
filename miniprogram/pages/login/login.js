// pages/login/login.js
const app = getApp()

Page({
  data: {
    phone: '',
    password: '',
    showPassword: false,
    logging: false
  },

  onLoad() {
    // 清空输入框
    this.setData({
      phone: '',
      password: ''
    })
  },

  onPhoneInput(e) {
    this.setData({ phone: e.detail.value })
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value })
  },

  togglePassword() {
    this.setData({ showPassword: !this.data.showPassword })
  },

  // 登录
  async handleLogin() {
    const { phone, password } = this.data

    if (!phone) {
      wx.showToast({ title: '请输入手机号', icon: 'none' })
      return
    }

    if (!password) {
      wx.showToast({ title: '请输入密码', icon: 'none' })
      return
    }

    this.setData({ logging: true })

    try {
      const res = await app.post('/auth/login', {
        phone: phone,
        password: password,
        role: 'customer'
      })

      // 保存登录信息
      wx.setStorageSync('token', res.data.token)
      wx.setStorageSync('userInfo', {
        username: res.data.username,
        userId: res.data.userId,
        role: res.data.role,
        nickname: res.data.nickname || '',
        avatar: res.data.avatar || '',
        phone: res.data.phone || phone
      })

      // 更新 app globalData
      app.globalData.token = res.data.token
      app.globalData.userInfo = res.data

      wx.showToast({ title: '登录成功', icon: 'success' })

      // 跳转到首页
      setTimeout(() => {
        wx.switchTab({ url: '/pages/index/index' })
      }, 1500)
    } catch (err) {
      console.error('登录失败:', err)
      // 显示登录失败提示，不清空已输入的手机号和密码
      wx.showToast({
        title: '登录失败，账号或密码错误',
        icon: 'none'
      })
    } finally {
      this.setData({ logging: false })
    }
  },

  // 去注册
  goToRegister() {
    wx.navigateTo({ url: '/pages/register/register' })
  },

  // 游客先逛逛
  goToHome() {
    wx.switchTab({ url: '/pages/index/index' })
  }
})
