/**
 * 统一错误处理和工具函数
 */

/**
 * 显示错误提示
 * @param {string|object} message 错误信息或错误对象
 */
function showError(message) {
  let msg = '操作失败'
  if (typeof message === 'string') {
    msg = message
  } else if (message && message.message) {
    msg = message.message
  } else if (message && message.msg) {
    msg = message.msg
  } else if (message && message.errMsg) {
    msg = message.errMsg
  }

  wx.showToast({
    title: msg,
    icon: 'none',
    duration: 2000
  })
}

/**
 * 显示成功提示
 * @param {string} message 成功信息
 */
function showSuccess(message) {
  wx.showToast({
    title: message || '操作成功',
    icon: 'success',
    duration: 1500
  })
}

/**
 * 显示加载中
 * @param {string} title 加载提示
 */
function showLoading(title = '加载中') {
  wx.showLoading({
    title,
    mask: true
  })
}

/**
 * 隐藏加载中
 */
function hideLoading() {
  wx.hideLoading()
}

/**
 * 确认对话框
 * @param {string} title 标题
 * @param {string} content 内容
 * @returns {Promise<boolean>}
 */
function confirm(title, content) {
  return new Promise((resolve) => {
    wx.showModal({
      title,
      content,
      success: (res) => {
        resolve(res.confirm)
      },
      fail: () => {
        resolve(false)
      }
    })
  })
}

/**
 * 格式化金额
 * @param {number|string} amount 金额
 * @returns {string}
 */
function formatPrice(amount) {
  if (!amount) return '0.00'
  const num = parseFloat(amount)
  if (isNaN(num)) return '0.00'
  return num.toFixed(2)
}

/**
 * 格式化日期
 * @param {string|Date} date 日期
 * @param {string} format 格式
 * @returns {string}
 */
function formatDate(date, format = 'YYYY-MM-DD HH:mm:ss') {
  if (!date) return ''

  const d = new Date(date)
  if (isNaN(d.getTime())) return ''

  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hour = String(d.getHours()).padStart(2, '0')
  const minute = String(d.getMinutes()).padStart(2, '0')
  const second = String(d.getSeconds()).padStart(2, '0')

  return format
    .replace('YYYY', year)
    .replace('MM', month)
    .replace('DD', day)
    .replace('HH', hour)
    .replace('mm', minute)
    .replace('ss', second)
}

/**
 * 格式化时间相对描述
 * @param {string|Date} date 日期
 * @returns {string}
 */
function formatRelativeTime(date) {
  if (!date) return ''

  const d = new Date(date)
  if (isNaN(d.getTime())) return ''

  const now = new Date()
  const diff = now.getTime() - d.getTime()
  const seconds = Math.floor(diff / 1000)
  const minutes = Math.floor(seconds / 60)
  const hours = Math.floor(minutes / 60)
  const days = Math.floor(hours / 24)

  if (seconds < 60) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`

  return formatDate(date, 'MM-DD')
}

/**
 * 验证手机号
 * @param {string} phone 手机号
 * @returns {boolean}
 */
function validatePhone(phone) {
  return /^1[3-9]\d{9}$/.test(phone)
}

/**
 * 验证邮箱
 * @param {string} email 邮箱
 * @returns {boolean}
 */
function validateEmail(email) {
  return /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/.test(email)
}

/**
 * 防抖函数
 * @param {function} fn 函数
 * @param {number} delay 延迟（毫秒）
 * @returns {function}
 */
function debounce(fn, delay = 300) {
  let timer = null
  return function (...args) {
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => {
      fn.apply(this, args)
    }, delay)
  }
}

/**
 * 节流函数
 * @param {function} fn 函数
 * @param {number} delay 延迟（毫秒）
 * @returns {function}
 */
function throttle(fn, delay = 300) {
  let lastTime = 0
  return function (...args) {
    const now = Date.now()
    if (now - lastTime >= delay) {
      lastTime = now
      fn.apply(this, args)
    }
  }
}

/**
 * 生成唯一ID
 * @returns {string}
 */
function generateId() {
  return Date.now().toString(36) + Math.random().toString(36).substr(2)
}

/**
 * 存储操作
 */
const storage = {
  get(key, defaultValue = null) {
    try {
      const value = wx.getStorageSync(key)
      return value !== '' ? value : defaultValue
    } catch (e) {
      return defaultValue
    }
  },

  set(key, value) {
    try {
      wx.setStorageSync(key, value)
      return true
    } catch (e) {
      console.error('存储失败:', e)
      return false
    }
  },

  remove(key) {
    try {
      wx.removeStorageSync(key)
      return true
    } catch (e) {
      return false
    }
  },

  clear() {
    try {
      wx.clearStorageSync()
      return true
    } catch (e) {
      return false
    }
  }
}

/**
 * 验证登录状态
 * @returns {boolean}
 */
function checkLogin() {
  const token = wx.getStorageSync('token')
  if (!token) {
    wx.navigateTo({ url: '/pages/login/login' })
    return false
  }
  return true
}

/**
 * 退出登录
 */
function logout() {
  storage.remove('token')
  storage.remove('userInfo')
  wx.reLaunch({ url: '/pages/index/index' })
}

/**
 * 格式化头像URL，自动补全CDN前缀
 * @param {string} avatar 头像路径
 * @param {string} baseUrl CDN基础路径
 * @param {string} defaultAvatar 默认头像
 * @returns {string}
 */
function formatAvatar(avatar, baseUrl, defaultAvatar) {
  if (!avatar) return defaultAvatar || '/assets/icons/default-avatar.png'
  if (avatar.startsWith('http')) return avatar
  return baseUrl + avatar
}

/**
 * 地址去重展示（省份/城市/区县可能重复嵌套）
 * @param {object} addr 地址对象 { province, city, district, detail }
 * @returns {string} 拼接后的完整地址
 */
function computeDisplayAddress(addr) {
  if (!addr) return ''
  const parts = []
  const seen = new Set()
  for (const key of ['province', 'city', 'district']) {
    const val = (addr[key] || '').trim()
    if (val && !seen.has(val)) {
      seen.add(val)
      parts.push(val)
    }
  }
  const detail = (addr.detail || addr.fullAddress || '').trim()
  if (detail) {
    if (!seen.has(detail)) {
      parts.push(detail)
    }
  } else if (addr.address) {
    const addrStr = addr.address.trim()
    if (addrStr && !seen.has(addrStr)) {
      parts.push(addrStr)
    }
  }
  return parts.join('')
}

module.exports = {
  showError,
  showSuccess,
  showLoading,
  hideLoading,
  confirm,
  formatPrice,
  formatDate,
  formatRelativeTime,
  validatePhone,
  validateEmail,
  debounce,
  throttle,
  generateId,
  storage,
  checkLogin,
  logout,
  formatAvatar,
  computeDisplayAddress
}