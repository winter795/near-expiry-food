// pages/shopInfo/shopInfo.js
const app = getApp()

Page({
  data: {
    merchantId: null,
    merchant: null,
    loading: true,
    cdnBaseUrl: ''
  },

  onLoad(options) {
    this.setData({ cdnBaseUrl: getApp().globalData.cdnBaseUrl })
    const { id } = options
    if (id) {
      this.setData({ merchantId: parseInt(id) })
      this.loadMerchantInfo()
    } else {
      wx.showToast({ title: '店铺信息不存在', icon: 'none' })
      wx.navigateBack()
    }
  },

  // 加载商家详细信息
  async loadMerchantInfo() {
    try {
      const res = await app.get(`/merchants/${this.data.merchantId}`)
      if (res.data) {
        // 格式化创建时间
        let createdAt = ''
        if (res.data.createdAt) {
          createdAt = res.data.createdAt.replace('T', ' ').substring(0, 19)
        }
        this.setData({
          merchant: {
            ...res.data,
            createdAt
          },
          loading: false
        })
      } else {
        this.setData({ loading: false })
        wx.showToast({ title: '店铺不存在', icon: 'none' })
      }
    } catch (err) {
      console.error('加载店铺信息失败:', err)
      this.setData({ loading: false })
      wx.showToast({ title: '加载失败', icon: 'none' })
    }
  },

  // 预览图片
  previewImage(e) {
    const src = e.currentTarget.dataset.src
    wx.previewImage({
      current: src,
      urls: [src]
    })
  }
})
