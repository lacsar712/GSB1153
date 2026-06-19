<template>
  <div class="page-container">
    <!-- 日期筛选 -->
    <div class="card filter-card">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        format="YYYY-MM-DD"
        value-format="YYYY-MM-DD"
        @change="fetchStats"
      />
      <el-button type="primary" @click="fetchStats">查询</el-button>
    </div>
    
    <!-- 统计概览 -->
    <el-row :gutter="20" class="overview-row">
      <el-col :xs="24" :sm="8">
        <div class="overview-card income-card">
          <div class="overview-label">总收入</div>
          <div class="overview-value">¥{{ formatNumber(rangeStats.totalIncome) }}</div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="8">
        <div class="overview-card expense-card">
          <div class="overview-label">总支出</div>
          <div class="overview-value">¥{{ formatNumber(rangeStats.totalExpense) }}</div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="8">
        <div class="overview-card balance-card">
          <div class="overview-label">净收入</div>
          <div class="overview-value">¥{{ formatNumber(rangeStats.netIncome) }}</div>
        </div>
      </el-col>
    </el-row>
    
    <!-- 图表区域 -->
    <el-row :gutter="20">
      <el-col :xs="24" :lg="12">
        <div class="card">
          <div class="card-header">
            <div class="card-title">收支趋势</div>
          </div>
          <div ref="trendChartRef" class="chart-container"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="12">
        <div class="card">
          <div class="card-header">
            <div class="card-title">
              <el-radio-group v-model="categoryType" size="small" @change="fetchCategoryStats">
                <el-radio-button :value="1">收入分类</el-radio-button>
                <el-radio-button :value="2">支出分类</el-radio-button>
              </el-radio-group>
            </div>
          </div>
          <div ref="categoryChartRef" class="chart-container"></div>
        </div>
      </el-col>
    </el-row>
    
    <!-- 分类明细 -->
    <div class="card">
      <div class="card-header">
        <div class="card-title">分类明细</div>
      </div>
      <el-table :data="categoryDetails" stripe>
        <el-table-column label="分类" prop="category" />
        <el-table-column label="金额" width="180">
          <template #default="{ row }">
            <span :class="categoryType === 1 ? 'text-income' : 'text-expense'">
              ¥{{ formatNumber(row.total) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="笔数" prop="count" width="100" />
        <el-table-column label="占比" width="200">
          <template #default="{ row }">
            <el-progress 
              :percentage="row.percentage" 
              :color="categoryType === 1 ? '#67c23a' : '#f56c6c'"
            />
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getByCategory, getMonthlyStats, getByDateRange } from '../api/statistics'
import dayjs from 'dayjs'

const dateRange = ref([
  dayjs().subtract(30, 'day').format('YYYY-MM-DD'),
  dayjs().format('YYYY-MM-DD')
])
const categoryType = ref(2)
const categoryDetails = ref([])
const rangeStats = reactive({
  totalIncome: 0,
  totalExpense: 0,
  netIncome: 0
})

const trendChartRef = ref(null)
const categoryChartRef = ref(null)
let trendChart = null
let categoryChart = null

function formatNumber(num) {
  if (!num) return '0.00'
  return Number(num).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function fetchStats() {
  try {
    // 获取日期范围统计
    if (dateRange.value && dateRange.value.length === 2) {
      const res = await getByDateRange(dateRange.value[0], dateRange.value[1])
      if (res.code === 200) {
        rangeStats.totalIncome = res.data.totalIncome || 0
        rangeStats.totalExpense = res.data.totalExpense || 0
        rangeStats.netIncome = (res.data.totalIncome || 0) - (res.data.totalExpense || 0)
      }
    }
    
    // 获取月度统计
    const monthlyRes = await getMonthlyStats(6)
    if (monthlyRes.code === 200) {
      renderTrendChart(monthlyRes.data)
    }
    
    // 获取分类统计
    await fetchCategoryStats()
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

async function fetchCategoryStats() {
  try {
    const res = await getByCategory(categoryType.value)
    if (res.code === 200) {
      const categories = res.data.categories || []
      const total = categories.reduce((sum, item) => sum + Number(item.total || 0), 0)
      
      categoryDetails.value = categories.map(item => ({
        category: item.category || '其他',
        total: item.total,
        count: item.count,
        percentage: total > 0 ? Math.round((Number(item.total) / total) * 100) : 0
      }))
      
      renderCategoryChart(categories)
    }
  } catch (error) {
    console.error('获取分类统计失败:', error)
  }
}

function renderTrendChart(data) {
  if (!trendChartRef.value) return
  
  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value)
  }
  
  const months = data.map(item => item.month)
  const incomes = data.map(item => Number(item.income) || 0)
  const expenses = data.map(item => Number(item.expense) || 0)
  
  const option = {
    tooltip: {
      trigger: 'axis'
    },
    legend: {
      data: ['收入', '支出'],
      bottom: 0
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '15%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: months,
      boundaryGap: false
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        formatter: val => val >= 10000 ? (val / 10000) + 'w' : val
      }
    },
    series: [
      {
        name: '收入',
        type: 'line',
        data: incomes,
        smooth: true,
        itemStyle: { color: '#67c23a' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(103, 194, 58, 0.3)' },
            { offset: 1, color: 'rgba(103, 194, 58, 0.05)' }
          ])
        }
      },
      {
        name: '支出',
        type: 'line',
        data: expenses,
        smooth: true,
        itemStyle: { color: '#f56c6c' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(245, 108, 108, 0.3)' },
            { offset: 1, color: 'rgba(245, 108, 108, 0.05)' }
          ])
        }
      }
    ]
  }
  
  trendChart.setOption(option)
}

function renderCategoryChart(data) {
  if (!categoryChartRef.value) return
  
  if (!categoryChart) {
    categoryChart = echarts.init(categoryChartRef.value)
  }
  
  const chartData = data.map(item => ({
    name: item.category || '其他',
    value: Number(item.total) || 0
  }))
  
  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: ¥{c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      right: '5%',
      top: 'center'
    },
    series: [
      {
        name: categoryType.value === 1 ? '收入分类' : '支出分类',
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['35%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 8,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: { show: false },
        emphasis: {
          label: {
            show: true,
            fontSize: 14,
            fontWeight: 'bold'
          }
        },
        data: chartData
      }
    ],
    color: categoryType.value === 1 
      ? ['#67c23a', '#95d475', '#b3e19d', '#d1efc6', '#e8f5e2', '#409eff', '#79bbff', '#a0cfff']
      : ['#f56c6c', '#f78989', '#f9a7a7', '#fbc4c4', '#fde0e0', '#e6a23c', '#eebe6e', '#f5d8a1']
  }
  
  categoryChart.setOption(option)
}

function handleResize() {
  trendChart?.resize()
  categoryChart?.resize()
}

onMounted(() => {
  fetchStats()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  categoryChart?.dispose()
})
</script>

<style scoped>
.filter-card {
  display: flex;
  gap: 16px;
  align-items: center;
  flex-wrap: wrap;
}

.overview-row {
  margin-bottom: 20px;
}

.overview-row .el-col {
  margin-bottom: 20px;
}

.overview-card {
  border-radius: 16px;
  padding: 24px;
  color: #fff;
  text-align: center;
}

.income-card {
  background: linear-gradient(135deg, #11998e 0%, #38ef7d 100%);
}

.expense-card {
  background: linear-gradient(135deg, #eb3349 0%, #f45c43 100%);
}

.balance-card {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.overview-label {
  font-size: 14px;
  opacity: 0.9;
  margin-bottom: 8px;
}

.overview-value {
  font-size: 28px;
  font-weight: 700;
}

.chart-container {
  height: 300px;
}
</style>
