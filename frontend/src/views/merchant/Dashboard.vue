<template>
  <div class="dashboard-page">
    <!-- 指标切换标签 -->
    <div class="metric-tabs">
      <div
        v-for="m in metricList"
        :key="m.key"
        :class="['metric-tab', { active: selectedMetric === m.key }]"
        @click="selectMetric(m.key)"
      >
        <div class="metric-label">{{ m.label }}</div>
        <div class="metric-value">
          <span v-if="m.key === 'sales'">¥{{ stats.todaySales?.toLocaleString() || '0' }}</span>
          <span v-else-if="m.key === 'orders'">{{ stats.todayOrders || 0 }}</span>
          <span v-else-if="m.key === 'avg'">¥{{ stats.avgOrderValue?.toFixed(1) || '0' }}</span>

        </div>
        <div class="metric-trend" :class="getTrendClass(m.key)">
          <template v-if="m.key === 'sales'">
            较昨日 {{ stats.salesTrend >= 0 ? '+' : '' }}{{ stats.salesTrend }}%
          </template>
          <template v-else-if="m.key === 'orders'">
            待发货 {{ stats.pendingShipments || 0 }} 单
          </template>
          <template v-else-if="m.key === 'avg'">平均每单金额</template>

        </div>
      </div>
    </div>

    <!-- 图表行 -->
    <div class="chart-row">
      <div class="chart-card">
        <div class="card-header">
          <span>
            <i class="fas fa-chart-line" style="margin-right: 8px;"></i>近{{ selectedDays === 0 ? '自定义' : selectedDays + '日' }}趋势
          </span>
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
        <div id="trendChart" style="height: 280px; width: 100%;"></div>
      </div>
      <div class="chart-card">
        <div class="card-header">
          <span><i class="fas fa-chart-pie"></i> 订单状态分布</span>
          <span class="badge">实时</span>
        </div>
        <div id="pieChart" style="height: 280px; width: 100%;"></div>
      </div>
    </div>

    <!-- 热销食品 -->
    <div class="hot-table">
      <div class="card-header" style="margin-bottom: 0.8rem;">
        <span><i class="fas fa-fire" style="color:#c07c4a;"></i> 热销食品 TOP 6</span>
      </div>
      <el-table :data="hotProducts" style="width: 100%" v-loading="loadingProducts">
        <el-table-column prop="name" label="食品" min-width="200">
          <template #default="{ row }">
            <div class="product-cell">
              <span class="product-name">{{ row.name }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="sales" label="销量" width="120" align="center">
          <template #default="{ row }">{{ row.sales?.toLocaleString() || 0 }}</template>
        </el-table-column>
        <el-table-column label="趋势" width="100" align="center">
          <template #default>
            <span class="trend-up"><i class="fas fa-arrow-up"></i> 正常</span>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loadingProducts && hotProducts.length === 0" class="empty-tip">
        暂无销售数据
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import request from '@/utils/request'

const stats = reactive({
  todaySales: 0,
  todayOrders: 0,
  pendingShipments: 0,
  avgOrderValue: 0,
  salesTrend: 0,

})

const hotProducts = ref([])
const loadingProducts = ref(false)

let trendChart = null
let pieChart = null

// 指标切换相关
const metricList = [
  { key: 'sales', label: '今日销售额' },
  { key: 'orders', label: '订单总数' },
  { key: 'avg', label: '客单价' },

]
const selectedMetric = ref('sales')

// 时间范围
const timeRanges = [7, 15, 30]
const selectedDays = ref(7)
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
    loadSalesTrend()
  }
}

const selectMetric = (key) => {
  selectedMetric.value = key
  // 切换图表
  nextTick(() => updateTrendChart())
}

const getTrendClass = (key) => {
  if (key === 'sales') {
    return stats.salesTrend >= 0 ? 'trend-up' : 'trend-down'
  }
  return ''
}

const changeTimeRange = (days) => {
  selectedDays.value = days
  if (days > 0) {
    showCustomRange.value = false
  }
  loadSalesTrend()
}

const loadStats = async () => {
  try {
    const res = await request.get('/merchant/stats/summary')
    const data = res.data || {}
    Object.assign(stats, data)
  } catch (e) {
    console.error('Failed to load stats:', e)
  }
}

const loadSalesTrend = async () => {
  try {
    const params = { days: selectedDays.value }
    if (selectedDays.value === 0) {
      // 自定义日期范围
      if (customStartDate.value) params.startDate = customStartDate.value
      if (customEndDate.value) params.endDate = customEndDate.value
    }
    const res = await request.get('/merchant/stats/sales-trend', { params })
    const data = res.data || {}

    // 保存数据供切换图表类型使用
    trendData.value = data

    await nextTick()
    initTrendChart()
  } catch (e) {
    console.error('Failed to load sales trend:', e)
  }
}

// 存储趋势数据供切换类型使用
const trendData = ref({})

const initTrendChart = () => {
  const chartDom = document.getElementById('trendChart')
  if (!chartDom || !trendData.value) return

  if (!trendChart) {
    trendChart = echarts.init(chartDom)
  }

  // 转换日期格式
  const dates = (trendData.value.dates || []).map(d => {
    const date = new Date(d)
    return `${date.getMonth() + 1}-${date.getDate()}`
  })

  // 根据类型获取数据
  let chartData = []
  let yAxisName = ''
  let tooltipFormatter = ''

  if (selectedMetric.value === 'sales') {
    chartData = trendData.value.sales || []
    yAxisName = '销售额(元)'
    tooltipFormatter = (params) => {
      const p = params[0]
      return `${p.name}<br/>销售额: ¥${p.value?.toLocaleString() || 0}`
    }
  } else if (selectedMetric.value === 'orders') {
    chartData = trendData.value.orderCounts || []
    yAxisName = '订单量(单)'
    tooltipFormatter = (params) => {
      const p = params[0]
      return `${p.name}<br/>订单量: ${p.value || 0} 单`
    }
  } else if (selectedMetric.value === 'avg') {
    chartData = trendData.value.avgPrices || []
    yAxisName = '客单价(元)'
    tooltipFormatter = (params) => {
      const p = params[0]
      return `${p.name}<br/>客单价: ¥${p.value?.toLocaleString() || 0}`
    }
  }

  trendChart.setOption({
    grid: {
      left: '5%',
      right: '5%',
      top: 50,
      bottom: 50,
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: dates,
      axisLabel: { color: '#3A623D' },
      axisLine: { lineStyle: { color: '#c0d0b8' } }
    },
    yAxis: {
      type: 'value',
      name: yAxisName,
      nameTextStyle: { color: '#3A623D', fontSize: 11 },
      axisLabel: { color: '#3A623D' },
      splitLine: { lineStyle: { color: '#d0dec4', type: 'dashed' } },
      axisLine: { show: false }
    },
    series: [{
      data: chartData,
      type: 'line',
      smooth: true,
      lineStyle: { color: '#5F8B4C', width: 3 },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(100, 140, 80, 0.3)' },
          { offset: 1, color: 'rgba(100, 140, 80, 0.05)' }
        ])
      },
      symbol: 'circle',
      symbolSize: 8,
      itemStyle: { color: '#B07D44' }
    }],
    tooltip: {
      trigger: 'axis',
      formatter: tooltipFormatter
    }
  }, true)
}

const updateTrendChart = () => {
  if (trendData.value && Object.keys(trendData.value).length > 0) {
    initTrendChart()
  }
}

const loadOrderStatus = async () => {
  try {
    const res = await request.get('/merchant/stats/order-status')
    const data = res.data || {}

    await nextTick()

    const chartDom = document.getElementById('pieChart')
    if (!chartDom) return

    pieChart = echarts.init(chartDom)

    pieChart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} 单 ({d}%)'
      },
      legend: {
        orient: 'vertical',
        left: '5%',
        top: 'center',
        textStyle: { color: '#345E38' }
      },
      series: [{
        type: 'pie',
        radius: ['40%', '65%'],
        center: ['60%', '50%'],
        avoidLabelOverlap: true,
        label: { show: false },
        emphasis: {
          scale: true,
          scaleSize: 8
        },
        data: [
          { value: data.pendingPayment || 0, name: '待付款', itemStyle: { color: '#D9B382' } },
          { value: data.pendingShipment || 0, name: '待发货', itemStyle: { color: '#8DB37E' } },
          { value: data.returning || 0, name: '退货中', itemStyle: { color: '#C2A87A' } },
          { value: data.completed || 0, name: '已完成', itemStyle: { color: '#5F8B4C' } },
          { value: data.cancelled || 0, name: '已取消', itemStyle: { color: '#a0a0a0' } }
        ],
        itemStyle: {
          borderRadius: 8,
          borderColor: '#F5FAF0',
          borderWidth: 2
        }
      }]
    })
  } catch (e) {
    console.error('Failed to load order status:', e)
  }
}

const loadHotProducts = async () => {
  loadingProducts.value = true
  try {
    const res = await request.get('/merchant/stats/hot-products')
    hotProducts.value = res.data?.products || []
  } catch (e) {
    console.error('Failed to load hot products:', e)
    hotProducts.value = []
  } finally {
    loadingProducts.value = false
  }
}

const handleResize = () => {
  trendChart?.resize()
  pieChart?.resize()
}

onMounted(async () => {
  await loadStats()
  await Promise.all([loadSalesTrend(), loadOrderStatus(), loadHotProducts()])
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
})
</script>

<style scoped>
.dashboard-page {
  padding: 0;
  overflow-y: auto;
  overflow-x: hidden;
  height: calc(100vh - 120px);
}

/* 指标切换标签 */
.metric-tabs {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.metric-tab {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(8px);
  border-radius: 24px;
  padding: 1.2rem 1.4rem;
  border: 2px solid rgba(180, 200, 150, 0.3);
  cursor: pointer;
  transition: all 0.25s;
  text-align: center;
}

.metric-tab:hover {
  background: rgba(255, 255, 250, 0.7);
}

.metric-tab.active {
  background: rgba(255, 255, 255, 0.8);
  border-color: #5F8B4C;
  box-shadow: 0 8px 20px -8px rgba(80, 120, 60, 0.2);
}

.metric-label {
  color: #5F7E55;
  font-size: 0.9rem;
  margin-bottom: 6px;
}

.metric-value {
  font-size: 1.8rem;
  font-weight: 700;
  color: #2C5238;
  margin-bottom: 4px;
}

.metric-trend {
  font-size: 0.78rem;
  color: #7A9A70;
}

.metric-trend.trend-up {
  color: #67c23a;
}

.metric-trend.trend-down {
  color: #f56c6c;
}

.stat-title {
  color: #3E653F;
  font-weight: 500;
  font-size: 1rem;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stat-number {
  font-size: 2.5rem;
  font-weight: 700;
  color: #1A4121;
  margin: 8px 0 4px;
  font-family: 'Inter', sans-serif;
}

.stat-trend {
  color: #6F8F6A;
  font-size: 0.9rem;
}

.stat-trend.trend-up {
  color: #C07C4A;
}

.stat-trend.trend-down {
  color: #c05050;
}

/* 图表行 */
.chart-row {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 20px;
  margin-bottom: 24px;
}

.chart-card {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 1.6rem 1.5rem;
  border: 1px solid rgba(170, 190, 140, 0.25);
  min-height: 420px;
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
  background: #dccbb0;
  padding: 2px 10px;
  border-radius: 30px;
  font-size: 0.8rem;
  color: #7a6040;
}

/* 热销表格 */
.hot-table {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 1.6rem 1.5rem;
  border: 1px solid rgba(170, 190, 140, 0.25);
}

.product-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.product-name {
  color: #1C3B1E;
  font-weight: 500;
}

.trend-up {
  color: #C07C4A;
  background: #f3e2d0;
  padding: 2px 10px;
  border-radius: 20px;
  font-size: 0.8rem;
  display: inline-block;
}

.empty-tip {
  text-align: center;
  padding: 30px;
  color: #6F8F6A;
}

/* 响应式 */
@media (max-width: 1200px) {
  .dashboard-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .chart-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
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

<style>
/* Element Plus 覆盖样式 */
.el-table {
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(180, 200, 150, 0.2);
}

.el-table th.el-table__cell {
  background: rgba(180, 200, 150, 0.15) !important;
  color: #3E653F;
  font-weight: 600;
}

.el-table td.el-table__cell {
  border-bottom: 1px solid rgba(200, 210, 180, 0.3) !important;
}

.el-table__row:hover > td {
  background: rgba(235, 245, 220, 0.3) !important;
}
</style>
