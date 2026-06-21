/**
 * 订单状态常量
 * 统一管理所有订单状态枚举
 */

// 订单主状态
const ORDER_STATUS = {
  PENDING_PAYMENT: 'pending_payment',    // 待付款
  PENDING_SHIPMENT: 'pending_shipment', // 待发货
  SHIPPED: 'shipped',                    // 已发货
  PENDING_RECEIPT: 'pending_receipt',   // 待收货/未签收
  COMPLETED: 'completed',                // 已完成
  CANCELLED: 'cancelled',                // 已取消
  REFUNDING: 'refunding',               // 退款中
  REFUNDED: 'refunded'                   // 已退款
}

// 退款/退货状态
const REFUND_STATUS = {
  PENDING: 'pending',      // 待商家审核
  APPROVED: 'approved',    // 已通过（待退货/待退款）
  RETURNING: 'returning',  // 退货中
  SUCCESS: 'success',      // 退货成功/退款成功
  COMPLETED: 'completed',  // 退货完成
  REFUNDED: 'refunded',    // 已退款
  REJECTED: 'rejected'     // 已拒绝
}



/**
 * 退款类型
 * refund: 仅退款（不退货）
 * return: 退货退款
 */
const REFUND_TYPE = {
  REFUND: 'refund',    // 仅退款
  RETURN: 'return'    // 退货退款
}

/**
 * 获取订单状态显示文本
 * @param {string} status 订单状态
 * @returns {object} { text, type }
 */
function getOrderStatusText(status) {
  const map = {
    [ORDER_STATUS.PENDING_PAYMENT]: { text: '待付款', type: 'warning' },
    [ORDER_STATUS.PENDING_SHIPMENT]: { text: '待发货', type: 'primary' },
    [ORDER_STATUS.SHIPPED]: { text: '已发货', type: 'primary' },
    [ORDER_STATUS.PENDING_RECEIPT]: { text: '未签收', type: 'primary' },
    [ORDER_STATUS.COMPLETED]: { text: '已完成', type: 'success' },
    [ORDER_STATUS.CANCELLED]: { text: '已取消', type: 'default' },
    [ORDER_STATUS.REFUNDING]: { text: '退款中', type: 'danger' },
    [ORDER_STATUS.REFUNDED]: { text: '已退款', type: 'danger' }
  }
  return map[status] || { text: status, type: 'default' }
}

/**
 * 获取退款状态显示文本
 * @param {string} status 退款状态
 * @param {string} refundType 退款类型（refund/return）
 * @returns {object} { text, type }
 */
function getRefundStatusText(status, refundType) {
  // 仅退款类型的文本映射
  const refundOnlyMap = {
    [REFUND_STATUS.PENDING]: { text: '待商家审核', type: 'warning' },
    [REFUND_STATUS.APPROVED]: { text: '待退款', type: 'warning' },  // 仅退款显示"待退款"
    [REFUND_STATUS.SUCCESS]: { text: '退款成功', type: 'success' },
    [REFUND_STATUS.COMPLETED]: { text: '退款完成', type: 'success' },
    [REFUND_STATUS.REFUNDED]: { text: '已退款', type: 'success' },
    [REFUND_STATUS.REJECTED]: { text: '已拒绝', type: 'danger' }
  }

  // 退货退款类型的文本映射
  const returnMap = {
    [REFUND_STATUS.PENDING]: { text: '待商家审核', type: 'warning' },
    [REFUND_STATUS.APPROVED]: { text: '待退货', type: 'warning' },  // 退货退款显示"待退货"
    [REFUND_STATUS.RETURNING]: { text: '退货中', type: 'warning' },
    [REFUND_STATUS.SUCCESS]: { text: '退货成功', type: 'success' },
    [REFUND_STATUS.COMPLETED]: { text: '退货完成', type: 'success' },
    [REFUND_STATUS.REFUNDED]: { text: '已退款', type: 'success' },
    [REFUND_STATUS.REJECTED]: { text: '已拒绝', type: 'danger' }
  }

  const map = refundType === REFUND_TYPE.REFUND ? refundOnlyMap : returnMap
  return map[status] || { text: status, type: 'default' }
}


/**
 * 获取状态标签类型
 * @param {string} status 状态
 * @returns {string} 标签类型
 */
function getStatusTagType(status) {
  const map = {
    [ORDER_STATUS.PENDING_PAYMENT]: 'warning',
    [ORDER_STATUS.PENDING_SHIPMENT]: 'primary',
    [ORDER_STATUS.SHIPPED]: 'primary',
    [ORDER_STATUS.PENDING_RECEIPT]: 'primary',
    [ORDER_STATUS.COMPLETED]: 'success',
    [ORDER_STATUS.CANCELLED]: 'default',
    [ORDER_STATUS.REFUNDING]: 'danger',
    [ORDER_STATUS.REFUNDED]: 'danger',
    [REFUND_STATUS.PENDING]: 'warning',
    [REFUND_STATUS.APPROVED]: 'warning',
    [REFUND_STATUS.RETURNING]: 'warning',
    [REFUND_STATUS.SUCCESS]: 'success',
    [REFUND_STATUS.COMPLETED]: 'success',
    [REFUND_STATUS.REFUNDED]: 'success',
    [REFUND_STATUS.REJECTED]: 'danger',
  }
  return map[status] || 'default'
}

/**
 * 判断是否需要填写物流单号
 * @param {string} refundType 退款类型
 * @param {string} refundStatus 退款状态
 * @returns {boolean}
 */
function need填写物流(refundType, refundStatus) {
  // 只有退货退款（return）类型且状态为 approved 时需要填写物流
  return refundType === REFUND_TYPE.RETURN && refundStatus === REFUND_STATUS.APPROVED
}

/**
 * 判断是否为有效售后状态
 * @param {string} status 退款/换货状态
 * @returns {boolean}
 */
function isActiveAfterSale(status) {
  if (!status) return false
  const activeRefundStatuses = [
    REFUND_STATUS.PENDING,
    REFUND_STATUS.APPROVED,
    REFUND_STATUS.RETURNING,
    REFUND_STATUS.SUCCESS
  ]
  return activeRefundStatuses.includes(status)
}

module.exports = {
  ORDER_STATUS,
  REFUND_STATUS,
  REFUND_TYPE,
  getOrderStatusText,
  getRefundStatusText,
  getStatusTagType,
  need填写物流,
  isActiveAfterSale
}