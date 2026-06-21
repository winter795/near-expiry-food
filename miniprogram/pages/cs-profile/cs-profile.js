// pages/cs-profile/cs-profile.js
const app = getApp()

Page({
  data: {
    loading: true,
    csProfile: null,
    skills: [],
    cdnBaseUrl: ''
  },

  onLoad(options) {
    this.setData({ cdnBaseUrl: getApp().globalData.cdnBaseUrl })
    if (options.csId) {
      this.loadCsProfile(options.csId)
    } else {
      wx.showToast({ title: '参数错误', icon: 'none' })
      setTimeout(() => wx.navigateBack(), 1500)
    }
  },

  async loadCsProfile(csId) {
    this.setData({ loading: true })
    try {
      const res = await app.get(`/user/cs-profile/${csId}`)
      if (res.code === 200 || res.code === 0) {
        const data = res.data
        let skills = []
        if (data.skills) {
          try {
            skills = JSON.parse(data.skills)
          } catch (e) {
            skills = []
          }
        }
        this.setData({
          csProfile: data,
          skills: skills,
          loading: false
        })
      } else {
        wx.showToast({ title: res.message || '加载失败', icon: 'none' })
        this.setData({ loading: false })
      }
    } catch (err) {
      wx.showToast({ title: err.message || '加载失败', icon: 'none' })
      this.setData({ loading: false })
    }
  },

  contactCs() {
    const csProfile = this.data.csProfile
    if (!csProfile || !csProfile.id) {
      wx.showToast({ title: '客服信息无效', icon: 'none' })
      return
    }
    // 跳转到客服聊天页面
    wx.navigateTo({
      url: `/pages/customer_chat/customer_chat?csId=${csProfile.id}&csName=${csProfile.nickname || '客服'}`
    })
  }
})
