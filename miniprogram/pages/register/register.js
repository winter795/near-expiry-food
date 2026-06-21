// pages/register/register.js
const app = getApp()

Page({
  data: {
    phone: '',
    username: '',
    password: '',
    confirmPassword: '',
    showPassword: false,
    showConfirmPassword: false,
    registering: false
  },

  onPhoneInput(e) {
    this.setData({ phone: e.detail.value })
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value })
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value })
  },

  onConfirmPasswordInput(e) {
    this.setData({ confirmPassword: e.detail.value })
  },

  togglePassword() {
    this.setData({ showPassword: !this.data.showPassword })
  },

  toggleConfirmPassword() {
    this.setData({ showConfirmPassword: !this.data.showConfirmPassword })
  },

  // 验证手机号格式
  validatePhone(phone) {
    const phoneReg = /^1[3-9]\d{9}$/
    return phoneReg.test(phone)
  },

  // 注册
  async handleRegister() {
    const { phone, username, password, confirmPassword } = this.data

    if (!phone) {
      wx.showToast({
        title: '请输入手机号',
        icon: 'none'
      })
      return
    }

    if (!this.validatePhone(phone)) {
      wx.showToast({
        title: '请输入正确的手机号',
        icon: 'none'
      })
      return
    }

    if (!username) {
      wx.showToast({
        title: '请输入用户名',
        icon: 'none'
      })
      return
    }

    if (!password) {
      wx.showToast({
        title: '请输入密码',
        icon: 'none'
      })
      return
    }

    if (password.length < 6) {
      wx.showToast({
        title: '密码至少6位',
        icon: 'none'
      })
      return
    }

    if (password !== confirmPassword) {
      wx.showToast({
        title: '两次密码不一致',
        icon: 'none'
      })
      return
    }

    this.setData({ registering: true })

    try {
      await app.request({
        url: '/auth/register',
        method: 'POST',
        data: {
          username: username,
          password: password,
          phone: phone,
          role: 'customer'
        }
      })

      wx.showToast({
        title: '注册成功',
        icon: 'success'
      })

      // 注册成功后跳转到登录页
      setTimeout(() => {
        wx.navigateTo({
          url: '/pages/login/login'
        })
      }, 1500)
    } catch (err) {
      console.error('注册失败:', err)
    } finally {
      this.setData({ registering: false })
    }
  },

  // 去登录
  goToLogin() {
    wx.navigateBack({ delta: 1 })
  }
})
