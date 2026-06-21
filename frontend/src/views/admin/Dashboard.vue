<template>
  <div class="dashboard">
    <!-- 顶部栏 -->
    <header class="top-bar">
      <div class="page-title">
        <i class="fas fa-tachometer-alt" style="margin-right: 12px; color:#4F7A4C;"></i>仪表盘
      </div>
      <div class="top-actions">
        <div class="admin-profile">
          <div class="avatar"><i class="fas fa-user-cog"></i></div>
          <span style="font-weight:600;">{{ authStore.userInfo?.nickname || authStore.userInfo?.username }} <i class="fas fa-chevron-down" style="margin-left:6px;"></i></span>
        </div>
      </div>
    </header>

    <!-- 指标切换标签 -->
    <div class="metric-tabs">
      <div
        v-for="m in metricList"
        :key="m.key"
        :class="['metric-tab', { active: selectedMetric === m.key }]"
        @click="selectMetric(m.key)"
      >
        <div class="metric-icon" :style="m.iconStyle">
          <i :class="m.icon"></i>
        </div>
        <div class="metric-info">
          <div class="metric-label">{{ m.label }}</div>
          <div class="metric-value">
            <span v-if="m.key === 'orders'">{{ stats.todayOrders || 0 }}</span>
            <span v-else-if="m.key === 'sales'">¥{{ stats.todaySales || 0 }}</span>
            <span v-else-if="m.key === 'customers'">{{ stats.totalCustomers || 0 }}</span>
            <span v-else-if="m.key === 'merchants'">{{ stats.totalMerchants || 0 }}</span>
            <span v-else-if="m.key === 'cs'">{{ stats.totalCs || 0 }}</span>
          </div>
          <div class="metric-trend">
            <template v-if="m.key === 'orders'">
              较昨日 <span :style="{ color: stats.orderTrend >= 0 ? '#67c23a' : '#f56c6c' }">{{ stats.orderTrend >= 0 ? '+' : '' }}{{ stats.orderTrend || 0 }}%</span>
            </template>
            <template v-else-if="m.key === 'sales'">
              较昨日 <span :style="{ color: stats.salesTrend >= 0 ? '#67c23a' : '#f56c6c' }">{{ stats.salesTrend >= 0 ? '+' : '' }}{{ stats.salesTrend || 0 }}%</span>
            </template>
            <template v-else-if="m.key === 'customers'">
              新增 {{ stats.newUsers || 0 }} 人
            </template>
            <template v-else-if="m.key === 'merchants'">
              已认证店铺
            </template>
            <template v-else-if="m.key === 'cs'">
              客服人员
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- 图表行 -->
    <div class="chart-row">
      <div class="chart-card">
        <div class="card-header">
          <span><i class="fas fa-chart-line"></i> 近{{ selectedDays }}日趋势</span>
          <div class="time-btns">
            <button
              v-for="d in timeRanges"
              :key="d"
              :class="['time-btn', { active: selectedDays === d }]"
              @click="changeTimeRange(d)"
            >{{ d }}日</button>
            <button
              :class="['time-btn', { active: selectedDays === 0 }]"
              @click="toggleCustomRange"
            >自定义</button>
          </div>
        </div>
        <div v-if="showCustomRange" class="custom-date-range">
          <input type="date" v-model="customStartDate" class="date-input" @change="applyCustomRange" />
          <span>—</span>
          <input type="date" v-model="customEndDate" class="date-input" @change="applyCustomRange" />
        </div>
        <div ref="salesChartRef" style="height: 320px; width: 100%;"></div>
      </div>
      <div class="chart-card">
        <div class="card-header">
          <span><i class="fas fa-chart-pie"></i> 商品分类占比</span>
          <span class="badge">按销售额</span>
        </div>
        <div ref="categoryChartRef" style="height: 280px; width: 100%;"></div>
      </div>
    </div>

    <!-- 待办审核 -->
    <div class="pending-card">
      <div class="card-header">
        <span><i class="fas fa-tasks"></i> 待处理审核</span>
        <span class="view-all" style="color:#A67B44; cursor:pointer;" @click="$router.push('/admin/register-applications')">
          全部 <i class="fas fa-arrow-right"></i>
        </span>
      </div>
      <div class="pending-list">
        <div class="pending-item">
          <span><i class="fas fa-store"></i> 商家入驻申请 <span class="pending-tag">{{ stats.pendingMerchants || 0 }}</span></span>
          <span class="btn-sm" @click="$router.push('/admin/register-applications')">去审核</span>
        </div>
      </div>
      <div class="quick-links">
        <span class="quick-link" @click="$router.push('/admin/announcements')"><i class="fas fa-bullhorn"></i> 发布公告</span>
        <span class="quick-link" @click="$router.push('/admin/logs')"><i class="fas fa-history"></i> 系统日志</span>
      </div>
    </div>

    <!-- 临期食品预警 -->
    <div class="pending-card" style="margin-bottom: 0;">
      <div class="card-header">
        <span><i class="fas fa-exclamation-triangle"></i> 临期食品预警 <span style="font-size:0.85rem; color:#D97A3E; font-weight:400;">（7天内即将过期）</span></span>
        <span class="view-all" style="color:#A67B44; cursor:pointer;" @click="$router.push('/admin/products')">
          查看全部 <i class="fas fa-arrow-right"></i>
        </span>
      </div>
      <div class="pending-list">
        <div v-if="expiringItems.length === 0" style="padding: 20px; text-align: center; color: #6F8E6A;">
          <i class="fas fa-check-circle" style="font-size: 2rem; margin-bottom: 8px;"></i>
          <p>暂无临期食品，食品状态良好</p>
        </div>
        <div v-for="item in expiringItems" :key="item.id" class="pending-item">
          <span><i class="fas fa-box"></i> {{ item.name }}</span>
          <span style="color:#6F8E6A;">剩余 {{ item.daysLeft }} 天</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { useAuthStore } from '@/stores/auth'
import request from '@/utils/request'
import * as echarts from 'echarts'

const authStore = useAuthStore()
const salesChartRef = ref()
const categoryChartRef = ref()

const stats = reactive({
  todayOrders: 0,
  todaySales: 0,
  newUsers: 0,
  totalCustomers: 0,
  totalMerchants: 0,
  totalCs: 0,
  pendingProducts: 0,
  pendingMerchants: 0,
  pendingWorkOrders: 0,
  pendingReturns: 0,
  orderTrend: 0,
  salesTrend: 0,
  userTrend: 0
})

const expiringItems = ref([])
const chartDataStore = ref({})
let salesChart = null
let categoryChart = null

// 指标切换相关
const metricList = [
  {
    key: 'orders',
    label: '今日订单',
    icon: 'fas fa-shopping-bag',
    iconStyle: { background: 'rgba(180, 200, 160, 0.5)', color: '#5a8a4a' }
  },
  {
    key: 'sales',
    label: '今日销售额',
    icon: 'fas fa-coins',
    iconStyle: { background: 'rgba(220, 240, 200, 0.5)', color: '#5a8a4a' }
  },
  {
    key: 'customers',
    label: '顾客总数',
    icon: 'fas fa-user-plus',
    iconStyle: { background: 'rgba(255, 230, 200, 0.5)', color: '#c08a4a' }
  },
  {
    key: 'merchants',
    label: '店铺总数',
    icon: 'fas fa-store',
    iconStyle: { background: 'rgba(200, 220, 255, 0.5)', color: '#4a7ac0' }
  },
  {
    key: 'cs',
    label: '客服总数',
    icon: 'fas fa-headset',
    iconStyle: { background: 'rgba(200, 255, 220, 0.5)', color: '#4ac07a' }
  }
]
const selectedMetric = ref('sales')

// 时间范围
const timeRanges = [7, 15, 30]
const selectedDays = ref(30)
const showCustomRange = ref(false)
const customStartDate = ref('')
const customEndDate = ref('')

const toggleCustomRange = () => {
  showCustomRange.value = !showCustomRange.value
  if (showCustomRange.value) {
    selectedDays.value = 0
  }
}

const applyCustomRange = () => {
  if (customStartDate.value && customEndDate.value) {
    selectedDays.value = 0
    loadStats()
  }
}

const selectMetric = (key) => {
  selectedMetric.value = key
  nextTick(() => updateSalesChart())
}

const changeTimeRange = (days) => {
  selectedDays.value = days
  if (days > 0) {
    showCustomRange.value = false
  }
  loadStats()
}

const loadStats = async () => {
  try {
    const params = {}
    if (selectedDays.value === 0) {
      // 自定义日期范围
      if (customStartDate.value) params.startDate = customStartDate.value
      if (customEndDate.value) params.endDate = customEndDate.value
    } else {
      params.days = selectedDays.value
    }
    const res = await request.get('/admin/dashboard/stats', { params })
    const data = res.data?.stats || {}
    const chartData = res.data || {}

    // 保存图表数据供切换类型使用
    chartDataStore.value = chartData

    // 更新统计数据
    stats.todayOrders = data.todayOrders || 0
    stats.todaySales = data.todaySales || 0
    stats.newUsers = data.newUsers || 0
    stats.totalCustomers = data.totalCustomers || 0
    stats.totalMerchants = data.totalMerchants || 0
    stats.totalCs = data.totalCs || 0
    stats.pendingProducts = data.pendingProducts || 0
    stats.pendingMerchants = data.pendingMerchants || 0
    stats.pendingReturns = data.pendingReturns || 0
    stats.orderTrend = data.orderTrend || 0
    stats.salesTrend = data.salesTrend || 0
    stats.userTrend = data.userTrend || 0

    // 更新临期食品列表
    expiringItems.value = chartData.expiringItems || []

    // 初始化图表
    await nextTick()
    initSalesChart(chartData)
    initCategoryChart(chartData)
  } catch (e) {
    console.error('加载统计数据失败:', e)
  }
}

const initSalesChart = (data) => {
  if (!salesChartRef.value) return

  if (salesChart) {
    salesChart.dispose()
  }
  salesChart = echarts.init(salesChartRef.value)

  const salesData = data.salesTrendData || []
  const orderData = data.orderTrendData || []

  salesChart.setOption({
    grid: { left: '5%', right: '5%', top: 60, bottom: 80 },
    tooltip: { trigger: 'axis' },
    legend: {
      data: ['销售额(千元)', '订单量'],
      textStyle: { color: '#345E38' }
    },
    xAxis: {
      type: 'category',
      data: salesData.map(d => d.date),
      axisLabel: { color: '#3A623D', fontSize: 11, rotate: 45, interval: 0 },
      axisLine: { lineStyle: { color: '#b7c6a8' } }
    },
    yAxis: [
      {
        type: 'value',
        name: '销售额',
        axisLabel: { color: '#3A623D', fontSize: 11 },
        splitLine: { lineStyle: { color: '#e2e9da' } }
      },
      {
        type: 'value',
        name: '订单量',
        axisLabel: { color: '#3A623D', fontSize: 11, formatter: '{value}' },
        splitLine: { show: false },
        minInterval: 1
      }
    ],
    series: [
      {
        name: '销售额(千元)',
        type: 'bar',
        data: salesData.map(d => d.value),
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#8DB37E' },
            { offset: 1, color: '#bdd6af' }
          ]),
          borderRadius: [6, 6, 0, 0]
        },
        barWidth: '50%'
      },
      {
        name: '订单量',
        type: 'line',
        smooth: true,
        yAxisIndex: 1,
        data: orderData.map(d => d.value),
        lineStyle: { color: '#D9B382', width: 3 },
        symbol: 'circle',
        symbolSize: 6,
        itemStyle: { color: '#D9B382' }
      }
    ]
  })
}

const updateSalesChart = () => {
  if (!salesChart || !chartDataStore.value.salesTrendData) return

  const salesData = chartDataStore.value.salesTrendData || []
  const orderData = chartDataStore.value.orderTrendData || []

  let legendData = []
  let yAxisConfigs = []
  let seriesConfigs = []

  if (selectedMetric.value === 'sales') {
    legendData = ['销售额(千元)', '订单量']
    yAxisConfigs = [
      {
        type: 'value',
        name: '销售额',
        axisLabel: { color: '#3A623D', fontSize: 11 },
        splitLine: { lineStyle: { color: '#e2e9da' } }
      },
      {
        type: 'value',
        name: '订单量',
        axisLabel: { color: '#3A623D', fontSize: 11 },
        splitLine: { show: false },
        minInterval: 1
      }
    ]
    seriesConfigs = [
      {
        name: '销售额(千元)',
        type: 'bar',
        data: salesData.map(d => d.value),
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#8DB37E' },
            { offset: 1, color: '#bdd6af' }
          ]),
          borderRadius: [6, 6, 0, 0]
        },
        barWidth: '50%',
        yAxisIndex: 0
      },
      {
        name: '订单量',
        type: 'line',
        smooth: true,
        yAxisIndex: 1,
        data: orderData.map(d => d.value),
        lineStyle: { color: '#D9B382', width: 3 },
        symbol: 'circle',
        symbolSize: 6,
        itemStyle: { color: '#D9B382' }
      }
    ]
  } else {
    legendData = ['订单量']
    yAxisConfigs = [
      {
        type: 'value',
        name: '订单量',
        axisLabel: { color: '#3A623D', fontSize: 11 },
        splitLine: { lineStyle: { color: '#e2e9da' } },
        minInterval: 1
      }
    ]
    seriesConfigs = [
      {
        name: '订单量',
        type: 'bar',
        data: orderData.map(d => d.value),
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#D9B382' },
            { offset: 1, color: '#E8C99B' }
          ]),
          borderRadius: [6, 6, 0, 0]
        },
        barWidth: '50%'
      }
    ]
  }

  salesChart.setOption({
    grid: { left: '5%', right: '5%', top: 60, bottom: 80 },
    tooltip: { trigger: 'axis' },
    legend: { data: legendData, textStyle: { color: '#345E38' } },
    xAxis: {
      type: 'category',
      data: salesData.map(d => d.date),
      axisLabel: { color: '#3A623D', fontSize: 11, rotate: 45, interval: 0 },
      axisLine: { lineStyle: { color: '#b7c6a8' } }
    },
    yAxis: yAxisConfigs,
    series: seriesConfigs
  }, true)
}

const initCategoryChart = (data) => {
  if (!categoryChartRef.value) return

  if (categoryChart) {
    categoryChart.dispose()
  }
  categoryChart = echarts.init(categoryChartRef.value)

  const categoryData = data.categoryData || []
  const colors = ['#8DB37E', '#C2A87A', '#D9B382', '#A67B44', '#7F9A70', '#bdd6af']

  categoryChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: ¥{c} ({d}%)' },
    legend: {
      orient: 'vertical',
      left: 'left',
      textStyle: { color: '#345E38' },
      itemWidth: 12,
      itemHeight: 12
    },
    series: [{
      type: 'pie',
      radius: ['45%', '70%'],
      avoidLabelOverlap: true,
      label: {
        show: false,
        emphasis: {
          show: true,
          textStyle: { color: '#1F4A2A', fontWeight: 'bold' }
        }
      },
      labelLine: { show: false },
      data: categoryData.map((item, index) => ({
        ...item,
        itemStyle: {
          color: colors[index % colors.length],
          borderRadius: 8,
          borderColor: '#F5FAF0',
          borderWidth: 2
        }
      }))
    }]
  })
}

const handleResize = () => {
  if (salesChart) salesChart.resize()
  if (categoryChart) categoryChart.resize()
}

onMounted(() => {
  loadStats()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (salesChart) salesChart.dispose()
  if (categoryChart) categoryChart.dispose()
})
</script>

<style scoped>
.dashboard {
  padding: 0 0 24px 0;
  max-height: calc(100vh - 32px);
  overflow-y: auto;
}

/* 顶部栏 */
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255,255,255,0.45);
  backdrop-filter: blur(10px);
  padding: 14px 28px;
  border-radius: 48px;
  margin-bottom: 24px;
  border: 1px solid rgba(170,190,140,0.3);
  box-shadow: 0 8px 16px -8px rgba(30,50,20,0.06);
}

.page-title {
  font-size: 1.8rem;
  font-weight: 650;
  color: #1C4023;
  letter-spacing: -0.5px;
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 20px;
}

.msg-badge {
  position: relative;
  color: #527A4E;
  font-size: 1.5rem;
  cursor: pointer;
  padding: 8px;
  border-radius: 50%;
  transition: 0.2s;
}

.msg-badge:hover {
  background: rgba(255,255,255,0.5);
}

.admin-profile {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 16px;
  background: rgba(255,255,255,0.5);
  border-radius: 40px;
  border: 1px solid rgba(200,210,170,0.4);
}

.avatar {
  width: 36px;
  height: 36px;
  background: #b6cfaa;
  border-radius: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1F4727;
  font-size: 0.9rem;
}

/* 指标切换标签 */
.metric-tabs {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
  margin-bottom: 28px;
}

.metric-tab {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(8px);
  border-radius: 24px;
  padding: 1.2rem 1.4rem;
  border: 2px solid rgba(180, 200, 150, 0.3);
  cursor: pointer;
  transition: all 0.25s;
  display: flex;
  align-items: center;
  gap: 14px;
}

.metric-tab:hover {
  background: rgba(255, 255, 250, 0.7);
}

.metric-tab.active {
  background: rgba(255, 255, 255, 0.8);
  border-color: #5F8B4C;
  box-shadow: 0 8px 20px -8px rgba(80, 120, 60, 0.2);
}

.metric-icon {
  width: 52px;
  height: 52px;
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.5rem;
}

.metric-info {
  flex: 1;
}

.metric-label {
  font-size: 0.9rem;
  color: #5F7E55;
  margin-bottom: 4px;
}

.metric-value {
  font-size: 1.8rem;
  font-weight: 700;
  color: #2C5238;
  margin-bottom: 2px;
}

.metric-trend {
  font-size: 0.78rem;
  color: #7A9A70;
}

/* 图表行 */
.chart-row {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 20px;
  margin-bottom: 28px;
}

.chart-card {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 1.6rem 1.5rem;
  border: 1px solid rgba(170,190,140,0.25);
  min-height: 440px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
  color: #234B2B;
  font-weight: 600;
}

.badge {
  background: #e6dcc8;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.8rem;
  font-weight: 500;
  color: #6F5A3A;
}

/* 待办审核卡片 */
.pending-card {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 1.6rem 1.5rem;
  border: 1px solid rgba(170,190,140,0.25);
  margin-bottom: 28px;
}

.pending-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.pending-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px solid #d4e0c4;
  color: #2C5238;
}

.pending-item:last-child {
  border-bottom: none;
}

.pending-tag {
  background: #D97A3E;
  color: white;
  border-radius: 30px;
  padding: 2px 10px;
  font-size: 0.75rem;
  margin-left: 10px;
}

.btn-sm {
  background: rgba(250,245,230,0.8);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 6px 16px;
  color: #2A4E2A;
  cursor: pointer;
  font-size: 0.85rem;
  transition: 0.2s;
}

.btn-sm:hover {
  background: #e6dcc8;
  border-color: #c6af87;
}

.view-all {
  font-size: 0.9rem;
}

/* 快捷入口 */
.quick-links {
  display: flex;
  gap: 16px;
  margin-top: 16px;
}

.quick-link {
  background: rgba(235, 220, 180, 0.3);
  border: 1px solid #c6af87;
  border-radius: 40px;
  padding: 8px 20px;
  color: #1F4A2A;
  cursor: pointer;
  font-size: 0.9rem;
  transition: 0.2s;
  display: flex;
  align-items: center;
  gap: 8px;
}

.quick-link:hover {
  background: rgba(220, 200, 160, 0.5);
}

/* 响应式 */
@media (max-width: 1200px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .chart-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
  .top-bar {
    flex-direction: column;
    gap: 12px;
    padding: 16px;
  }
}
</style>

<style scoped>
/* 图表切换按钮 */
.card-header {
  flex-wrap: wrap;
  gap: 8px;
}

.chart-controls {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.chart-type-btns,
.time-btns {
  display: flex;
  gap: 4px;
}

.type-btn,
.time-btn {
  padding: 4px 10px;
  border: 1px solid #b7c6a8;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.5);
  color: #3A623D;
  font-size: 0.78rem;
  cursor: pointer;
  transition: all 0.2s;
}

.type-btn:hover,
.time-btn:hover {
  background: rgba(180, 200, 150, 0.3);
}

.type-btn.active,
.time-btn.active {
  background: #4F7A4C;
  color: #fff;
  border-color: #4F7A4C;
}

.custom-date-range {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.5);
  border-radius: 12px;
}

.date-input {
  padding: 4px 8px;
  border: 1px solid #b7c6a8;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.8);
  color: #3A623D;
  font-size: 0.85rem;
}

.date-input:focus {
  outline: none;
  border-color: #5F8B4C;
}
</style>
