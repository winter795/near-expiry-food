// pages/settings/settings.js
const app = getApp()

Page({
  data: {
    userInfo: null,
    showAbout: false
  },

  onLoad() {
    this.loadUserInfo()
  },

  loadUserInfo() {
    const userInfo = wx.getStorageSync('userInfo')
    this.setData({ userInfo })
  },

  logout() {
    wx.showModal({
      title: '提示',
      content: '确定退出登录吗？',
      success: (res) => {
        if (res.confirm) {
          wx.clearStorageSync()
          wx.reLaunch({ url: '/pages/index/index' })
        }
      }
    })
  },

  showAboutPopup() {
    this.setData({ showAbout: true })
  },

  closeAboutPopup() {
    this.setData({ showAbout: false })
  }
})
