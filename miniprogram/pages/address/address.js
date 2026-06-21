// pages/address/address.js
const app = getApp()
const { computeDisplayAddress } = require('../../utils/util')

Page({
  data: {
    addresses: [],
    loading: false,
    selectMode: false,
    selectedAddressId: null,
    showDrawer: false,
    editingId: null,
    formData: {
      name: '',
      phone: '',
      province: '',
      city: '',
      district: '',
      detail: '',
      isDefault: false,
      region: []
    }
  },

  onLoad(options) {
    const fromCart = wx.getStorageSync('selectAddressFromCart')
    if (fromCart) {
      wx.removeStorageSync('selectAddressFromCart')
      this.setData({ selectMode: true })
    }
    this.loadAddresses()
  },

  onShow() {
    const fromCart = wx.getStorageSync('selectAddressFromCart')
    if (fromCart) {
      wx.removeStorageSync('selectAddressFromCart')
      this.setData({ selectMode: true })
    } else {
      // 非选择模式下，始终重置为 false
      this.setData({ selectMode: false })
    }
    this.loadAddresses()
  },

  async loadAddresses() {
    const token = wx.getStorageSync('token')
    if (!token) {
      wx.navigateTo({ url: '/pages/login/login' })
      return
    }

    this.setData({ loading: true })

    try {
      const res = await app.get('/addresses', {})
      let addressData = []
      if (res.data) {
        if (Array.isArray(res.data)) {
          addressData = res.data
        } else if (Array.isArray(res.data.data)) {
          addressData = res.data.data
        }
      }

      // 映射字段：后端address字段 -> 前端detail字段，并计算显示用地址
      addressData = addressData.map(addr => ({
        ...addr,
        detail: addr.address || '',
        id: String(addr.id),  // 确保ID是字符串类型，便于比较
        // 计算显示用地址，避免省市区重复
        displayAddress: computeDisplayAddress(addr)
      }))

      // 从存储恢复已选中的地址ID（无论选择模式还是管理模式都恢复）
      let selectedId = this.data.selectedAddressId
      if (!selectedId) {
        const savedAddress = wx.getStorageSync('selectedAddressFromList')
        if (savedAddress) {
          selectedId = String(savedAddress.id)
        }
      }

      this.setData({
        addresses: addressData,
        loading: false,
        selectedAddressId: selectedId
      })
      console.log('addresses loaded, count:', addressData.length, 'selectedId:', selectedId)
    } catch (err) {
      console.error('加载地址失败:', err)
      this.setData({ loading: false })
    }
  },

  // 点击地址卡片（选择模式下选中地址，管理模式下也选中地址）
  onCardTap(e) {
    const id = String(e.currentTarget.dataset.id)
    this.selectAddress(id)
  },

  // 点击圆形选择器
  onSelectAddress(e) {
    const id = String(e.currentTarget.dataset.id)
    this.selectAddress(id)
  },

  // 选中地址
  selectAddress(id) {
    const strId = String(id)
    const address = this.data.addresses.find(a => String(a.id) === strId)
    if (!address) return

    // 立即更新选中状态
    this.setData({ selectedAddressId: strId }, () => {
      const normalizedAddress = {
        id: address.id,
        name: address.receiverName || address.name,
        phone: address.phone,
        province: address.province || '',
        city: address.city || '',
        district: address.district || '',
        detail: address.detail || address.address || '',
        isDefault: address.isDefault,
        // 计算显示用地址，避免省市区重复
        displayAddress: computeDisplayAddress(address)
      }

      wx.setStorageSync('selectedAddressFromList', normalizedAddress)

      // 选择后显示提示
      wx.showToast({ title: '已选择地址', icon: 'success' })
    })
  },


  // 打开抽屉（新增或编辑）
  openDrawer(e) {
    const id = e && e.currentTarget ? e.currentTarget.dataset.id : null
    if (id) {
      // 编辑
      const item = this.data.addresses.find(a => a.id === id)
      if (!item) return
      this.setData({
        editingId: id,
        showDrawer: true,
        formData: {
          name: item.receiverName || item.name || '',
          phone: item.phone || '',
          province: item.province || '',
          city: item.city || '',
          district: item.district || '',
          detail: item.detail || item.address || '',
          isDefault: item.isDefault === 1,
          region: [item.province || '', item.city || '', item.district || '']
        }
      })
    } else {
      // 新增
      this.setData({
        editingId: null,
        showDrawer: true,
        formData: {
          name: '',
          phone: '',
          province: '',
          city: '',
          district: '',
          detail: '',
          isDefault: false,
          region: []
        }
      })
    }
  },

  // 关闭抽屉
  closeDrawer() {
    this.setData({ showDrawer: false })
  },

  // 阻止冒泡
  stopProp() {},

  onRegionChange(e) {
    const region = e.detail.value
    this.setData({
      'formData.region': region,
      'formData.province': region[0],
      'formData.city': region[1],
      'formData.district': region[2]
    })
  },

  onNameInput(e) {
    this.setData({ 'formData.name': e.detail.value })
  },

  onPhoneInput(e) {
    this.setData({ 'formData.phone': e.detail.value })
  },

  onDetailInput(e) {
    this.setData({ 'formData.detail': e.detail.value })
  },

  toggleDefault() {
    this.setData({ 'formData.isDefault': !this.data.formData.isDefault })
  },

  // 验证手机号
  validatePhone(phone) {
    return /^1[3-9]\d{9}$/.test(phone)
  },

  // 保存地址
  async saveAddress() {
    const { formData, editingId } = this.data
    if (!formData.name || !formData.phone || !formData.detail) {
      wx.showToast({ title: '请填写完整信息', icon: 'none' })
      return
    }
    if (!this.validatePhone(formData.phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' })
      return
    }

    const dataToSend = {
      receiverName: formData.name,
      phone: formData.phone,
      province: formData.province,
      city: formData.city,
      district: formData.district,
      address: formData.detail,
      isDefault: formData.isDefault ? 1 : 0
    }

    try {
      if (editingId) {
        await app.put(`/addresses/${editingId}`, dataToSend)
        // 如果设置了默认，单独调用 setDefault 接口（后端会取消其他默认）
        if (formData.isDefault) {
          await app.put(`/addresses/${editingId}/default`, {})
        }
      } else {
        await app.post('/addresses', dataToSend)
      }
      wx.showToast({ title: '保存成功', icon: 'success' })
      this.closeDrawer()
      this.loadAddresses()
    } catch (err) {
      wx.showToast({ title: '保存失败', icon: 'none' })
    }
  },

  // 删除地址
  async deleteAddress() {
    const { editingId } = this.data
    if (!editingId) return

    const res = await new Promise((resolve) => {
      wx.showModal({
        title: '提示',
        content: '确定删除该地址吗？',
        success: (m) => resolve(m)
      })
    })

    if (!res.confirm) return

    try {
      await app.delete(`/addresses/${editingId}`)
      wx.showToast({ title: '删除成功', icon: 'success' })
      this.closeDrawer()
      this.loadAddresses()
    } catch (err) {
      wx.showToast({ title: '删除失败', icon: 'none' })
    }
  }
})
