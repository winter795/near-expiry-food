// pages/announcements/announcements.js
const app = getApp()

Page({
  data: {
    announcements: [],
    loading: false
  },

  onLoad() {
    this.loadAnnouncements()
  },

  async loadAnnouncements() {
    this.setData({ loading: true })
    try {
      const res = await app.get('/announcements', {})
      this.setData({
        announcements: res.data || [],
        loading: false
      })
    } catch (err) {
      console.error('加载公告失败:', err)
      this.setData({ loading: false })
    }
  },

  onPullDownRefresh() {
    this.loadAnnouncements().then(() => {
      wx.stopPullDownRefresh()
    })
  }
})
