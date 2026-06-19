<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-cards">
      <el-col :xs="24" :sm="12" :lg="6">
        <div class="stat-card income">
          <div class="stat-icon">
            <el-icon :size="32"><TrendCharts /></el-icon>
          </div>
          <div class="stat-content">
            <div class="stat-value">¥{{ formatNumber(overview.totalIncome) }}</div>
            <div class="stat-label">总收入</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <div class="stat-card expense">
          <div class="stat-icon">
            <el-icon :size="32"><Goods /></el-icon>
          </div>
          <div class="stat-content">
            <div class="stat-value">¥{{ formatNumber(overview.totalExpense) }}</div>
            <div class="stat-label">总支出</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <div class="stat-card balance">
          <div class="stat-icon">
            <el-icon :size="32"><Wallet /></el-icon>
          </div>
          <div class="stat-content">
            <div class="stat-value">¥{{ formatNumber(overview.totalBalance) }}</div>
            <div class="stat-label">净资产</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <div class="stat-card accounts">
          <div class="stat-icon">
            <el-icon :size="32"><CreditCard /></el-icon>
          </div>
          <div class="stat-content">
            <div class="stat-value">{{ overview.accountCount || 0 }}</div>
            <div class="stat-label">账户数量</div>
          </div>
        </div>
      </el-col>
    </el-row>
    
    <!-- 本月统计 -->
    <el-row :gutter="20" class="month-stats">
      <el-col :xs="24" :sm="12">
        <div class="card month-card">
          <div class="month-icon income-icon">
            <el-icon :size="24"><Top /></el-icon>
          </div>
          <div class="month-content">
            <div class="month-label">本月收入</div>
            <div class="month-value text-income">¥{{ formatNumber(overview.monthIncome) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12">
        <div class="card month-card">
          <div class="month-icon expense-icon">
            <el-icon :size="24"><Bottom /></el-icon>
          </div>
          <div class="month-content">
            <div class="month-label">本月支出</div>
            <div class="month-value text-expense">¥{{ formatNumber(overview.monthExpense) }}</div>
          </div>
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
            <div class="card-title">支出分类</div>
          </div>
          <div ref="categoryChartRef" class="chart-container"></div>
        </div>
      </el-col>
    </el-row>
    
    <!-- 最近交易 -->
    <div class="card">
      <div class="card-header">
        <div class="card-title">最近交易</div>
        <el-button type="primary" text @click="$router.push('/transactions')">
          查看全部 <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>
      <el-table :data="recentTransactions" stripe>
        <el-table-column label="日期" prop="transactionDate" width="120" />
        <el-table-column label="账户" prop="accountName" />
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag :type="row.type === 1 ? 'success' : 'danger'" size="small">
              {{ row.type === 1 ? '收入' : '支出' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="分类" prop="category" />
        <el-table-column label="金额" width="140">
          <template #default="{ row }">
            <span :class="row.type === 1 ? 'text-income' : 'text-expense'">
              {{ row.type === 1 ? '+' : '-' }}¥{{ formatNumber(row.amount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="美元金额" width="120">
          <template #default="{ row }">
            <span v-if="row.amountUsd" class="text-primary">
              ${{ formatNumber(row.amountUsd) }}
            </span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="描述" prop="description" show-overflow-tooltip />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getOverview, getByCategory, getMonthlyStats } from '../api/statistics'
import { getTransactions } from '../api/transactions'

const overview = reactive({
  totalIncome: 0,
  totalExpense: 0,
  totalBalance: 0,
  accountCount: 0,
  monthIncome: 0,
  monthExpense: 0
})

const recentTransactions = ref([])
const trendChartRef = ref(null)
const categoryChartRef = ref(null)
let trendChart = null
let categoryChart = null

function formatNumber(num) {
  if (!num) return '0.00'
  return Number(num).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function fetchData() {
  try {
    // 获取概览数据
    const overviewRes = await getOverview()
    if (overviewRes.code === 200) {
      Object.assign(overview, overviewRes.data)
    }
    
    // 获取最近交易
    const transRes = await getTransactions()
    if (transRes.code === 200) {
      recentTransactions.value = transRes.data.slice(0, 5)
    }
    
    // 获取月度统计
    const monthlyRes = await getMonthlyStats(6)
    if (monthlyRes.code === 200) {
      renderTrendChart(monthlyRes.data)
    }
    
    // 获取分类统计
    const categoryRes = await getByCategory(2)
    if (categoryRes.code === 200) {
      renderCategoryChart(categoryRes.data.categories)
    }
  } catch (error) {
    console.error('获取数据失败:', error)
  }
}

function renderTrendChart(data) {
  if (!trendChartRef.value) return
  
  trendChart = echarts.init(trendChartRef.value)
  
  const months = data.map(item => item.month)
  const incomes = data.map(item => Number(item.income) || 0)
  const expenses = data.map(item => Number(item.expense) || 0)
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' }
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
      data: months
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
        type: 'bar',
        data: incomes,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#67c23a' },
            { offset: 1, color: '#95d475' }
          ]),
          borderRadius: [4, 4, 0, 0]
        }
      },
      {
        name: '支出',
        type: 'bar',
        data: expenses,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#f56c6c' },
            { offset: 1, color: '#fab6b6' }
          ]),
          borderRadius: [4, 4, 0, 0]
        }
      }
    ]
  }
  
  trendChart.setOption(option)
}

function renderCategoryChart(data) {
  if (!categoryChartRef.value) return
  
  categoryChart = echarts.init(categoryChartRef.value)
  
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
        name: '支出分类',
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['35%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 8,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false
        },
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
    color: ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399', '#a855f7', '#06b6d4', '#ec4899']
  }
  
  categoryChart.setOption(option)
}

function handleResize() {
  trendChart?.resize()
  categoryChart?.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  categoryChart?.dispose()
})
</script>

<style scoped>
.dashboard {
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}

.stat-cards {
  margin-bottom: 20px;
}

.stat-cards .el-col {
  margin-bottom: 20px;
}

.stat-card {
  border-radius: 16px;
  padding: 24px;
  color: #fff;
  display: flex;
  align-items: center;
  gap: 20px;
  position: relative;
  overflow: hidden;
}

.stat-card::before {
  content: '';
  position: absolute;
  top: -50%;
  right: -50%;
  width: 100%;
  height: 100%;
  background: radial-gradient(circle, rgba(255,255,255,0.15) 0%, transparent 70%);
  pointer-events: none;
}

.stat-card.income {
  background: linear-gradient(135deg, #11998e 0%, #38ef7d 100%);
}

.stat-card.expense {
  background: linear-gradient(135deg, #eb3349 0%, #f45c43 100%);
}

.stat-card.balance {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.stat-card.accounts {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.stat-icon {
  width: 60px;
  height: 60px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  opacity: 0.9;
}

.month-stats {
  margin-bottom: 20px;
}

.month-stats .el-col {
  margin-bottom: 20px;
}

.month-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 24px;
}

.month-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.income-icon {
  background: linear-gradient(135deg, #67c23a 0%, #95d475 100%);
}

.expense-icon {
  background: linear-gradient(135deg, #f56c6c 0%, #fab6b6 100%);
}

.month-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 4px;
}

.month-value {
  font-size: 24px;
  font-weight: 600;
}

.chart-container {
  height: 300px;
}

.text-muted {
  color: #c0c4cc;
}
</style>
