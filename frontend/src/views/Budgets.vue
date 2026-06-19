<template>
  <div class="page-container">
    <div class="card">
      <div class="card-header">
        <div class="card-title">月度分类预算</div>
        <div class="header-actions">
          <el-date-picker
            v-model="selectedMonth"
            type="month"
            placeholder="选择月份"
            format="YYYY-MM"
            value-format="YYYY-MM"
            style="width: 150px;"
            @change="fetchBudgets"
          />
          <el-button type="primary" @click="openDialog()">
            <el-icon><Plus /></el-icon> 新增预算
          </el-button>
        </div>
      </div>

      <div class="summary-bar">
        <div class="summary-item">
          <div class="summary-label">总预算</div>
          <div class="summary-value">${{ formatNumber(totalBudget) }}</div>
        </div>
        <div class="summary-item">
          <div class="summary-label">已支出</div>
          <div class="summary-value text-expense">${{ formatNumber(totalUsed) }}</div>
        </div>
        <div class="summary-item">
          <div class="summary-label">剩余可用</div>
          <div class="summary-value" :class="totalRemaining >= 0 ? 'text-income' : 'text-expense'">
            ${{ formatNumber(totalRemaining) }}
          </div>
        </div>
        <div class="summary-item">
          <div class="summary-label">整体使用率</div>
          <div class="summary-value">
            <span :class="overallStatusClass">{{ overallUsageRate }}%</span>
          </div>
        </div>
      </div>

      <el-table :data="budgets" v-loading="loading" stripe>
        <el-table-column label="分类" min-width="180">
          <template #default="{ row }">
            <div class="category-cell">
              <span
                class="category-dot"
                :style="{ background: row.categoryColor || '#409eff' }"
              ></span>
              <el-icon v-if="row.categoryIcon" class="category-icon">
                <component :is="row.categoryIcon" />
              </el-icon>
              <span class="category-name">{{ row.categoryName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="预算金额（$）" width="130">
          <template #default="{ row }">
            <span class="amount budget-amount">${{ formatNumber(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="已用金额（$）" width="130">
          <template #default="{ row }">
            <span class="amount" :class="getStatusClass(row)">${{ formatNumber(row.usedAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="剩余金额（$）" width="130">
          <template #default="{ row }">
            <span class="amount" :class="row.remainingAmount >= 0 ? 'text-income' : 'text-expense'">
              ${{ formatNumber(row.remainingAmount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="使用率" min-width="220">
          <template #default="{ row }">
            <div class="progress-wrapper">
              <el-progress
                :percentage="Math.min(Number(row.usageRate), 100)"
                :color="getProgressColor(row)"
                :stroke-width="14"
                :format="() => `${row.usageRate}%`"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag
              :type="getStatusTagType(row)"
              size="small"
              effect="dark"
            >
              {{ getStatusText(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="!loading && budgets.length === 0" class="empty-tip">
        <el-empty description="当月暂无预算，点击右上角「新增预算」开始设置" />
      </div>

      <div v-if="!loading && availableCategories.length > 0" class="quick-add-section">
        <div class="quick-add-title">
          <span>未设置预算的分类</span>
        </div>
        <div class="quick-add-list">
          <div
            v-for="cat in availableCategories"
            :key="cat.id"
            class="quick-add-item"
            @click="quickAddBudget(cat)"
          >
            <span
              class="category-dot"
              :style="{ background: cat.color || '#409eff' }"
            ></span>
            <span>{{ cat.name }}</span>
            <el-icon class="add-icon"><Plus /></el-icon>
          </div>
        </div>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑预算' : '新增预算'"
      width="480px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="预算月份" prop="budgetMonth">
          <el-date-picker
            v-model="form.budgetMonth"
            type="month"
            placeholder="选择月份"
            format="YYYY-MM"
            value-format="YYYY-MM"
            style="width: 100%;"
            :disabled="isEdit"
          />
        </el-form-item>
        <el-form-item label="账户分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%;" :disabled="isEdit">
            <el-option
              v-for="cat in categoryOptions"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            >
              <div class="select-option">
                <span
                  class="category-dot"
                  :style="{ background: cat.color || '#409eff' }"
                ></span>
                <el-icon v-if="cat.icon" style="margin-right: 4px;">
                  <component :is="cat.icon" />
                </el-icon>
                <span>{{ cat.name }}</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="预算金额" prop="amount">
          <el-input-number
            v-model="form.amount"
            :precision="2"
            :min="0.01"
            :step="100"
            controls-position="right"
            style="width: 100%;"
            placeholder="请输入预算金额（美元）"
          />
          <div class="form-tip">金额单位：美元（USD）</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { getBudgets, createBudget, updateBudget, deleteBudget } from '../api/budgets'
import { getCategories } from '../api/categories'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const budgets = ref([])
const allCategories = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const selectedMonth = ref(dayjs().format('YYYY-MM'))

const form = reactive({
  categoryId: null,
  budgetMonth: dayjs().format('YYYY-MM'),
  amount: 0
})

const rules = {
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  budgetMonth: [{ required: true, message: '请选择预算月份', trigger: 'change' }],
  amount: [{ required: true, message: '请输入预算金额', trigger: 'blur' }]
}

const totalBudget = computed(() => {
  return budgets.value.reduce((sum, b) => sum + Number(b.amount || 0), 0)
})

const totalUsed = computed(() => {
  return budgets.value.reduce((sum, b) => sum + Number(b.usedAmount || 0), 0)
})

const totalRemaining = computed(() => {
  return totalBudget.value - totalUsed.value
})

const overallUsageRate = computed(() => {
  if (totalBudget.value <= 0) return 0
  return ((totalUsed.value / totalBudget.value) * 100).toFixed(1)
})

const overallStatusClass = computed(() => {
  const rate = Number(overallUsageRate.value)
  if (rate >= 100) return 'text-over'
  if (rate >= 80) return 'text-warning'
  return 'text-income'
})

const availableCategories = computed(() => {
  const usedIds = new Set(budgets.value.map(b => b.categoryId))
  return allCategories.value.filter(c => !usedIds.has(c.id))
})

const categoryOptions = computed(() => {
  if (isEdit.value) {
    const currentCat = allCategories.value.find(c => c.id === form.categoryId)
    const others = allCategories.value.filter(c => {
      const budget = budgets.value.find(b => b.categoryId === c.id)
      return !budget || c.id === form.categoryId
    })
    return others
  }
  return availableCategories.value.length > 0
    ? availableCategories.value
    : allCategories.value
})

function formatNumber(num) {
  if (num === null || num === undefined) return '0.00'
  return Number(num).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

function getProgressColor(row) {
  const rate = Number(row.usageRate)
  if (rate >= 100) return '#F56C6C'
  if (rate >= 80) return '#E6A23C'
  return '#67C23A'
}

function getStatusClass(row) {
  if (row.status === 'over') return 'text-over'
  if (row.status === 'warning') return 'text-warning'
  return ''
}

function getStatusTagType(row) {
  if (row.status === 'over') return 'danger'
  if (row.status === 'warning') return 'warning'
  return 'success'
}

function getStatusText(row) {
  if (row.status === 'over') return '已超支'
  if (row.status === 'warning') return '预警'
  return '正常'
}

async function fetchBudgets() {
  loading.value = true
  try {
    const [budgetsRes, categoriesRes] = await Promise.all([
      getBudgets(selectedMonth.value),
      getCategories()
    ])
    if (budgetsRes.code === 200) {
      budgets.value = budgetsRes.data
    }
    if (categoriesRes.code === 200) {
      allCategories.value = categoriesRes.data
    }
  } finally {
    loading.value = false
  }
}

function openDialog(row = null) {
  isEdit.value = !!row
  editingId.value = row?.id || null

  if (row) {
    Object.assign(form, {
      categoryId: row.categoryId,
      budgetMonth: row.budgetMonth,
      amount: row.amount
    })
  } else {
    Object.assign(form, {
      categoryId: null,
      budgetMonth: selectedMonth.value,
      amount: 0
    })
  }

  dialogVisible.value = true
}

function quickAddBudget(cat) {
  isEdit.value = false
  editingId.value = null
  Object.assign(form, {
    categoryId: cat.id,
    budgetMonth: selectedMonth.value,
    amount: 0
  })
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    submitting.value = true
    try {
      if (isEdit.value) {
        const res = await updateBudget(editingId.value, form)
        if (res.code === 200) {
          ElMessage.success('预算更新成功')
          dialogVisible.value = false
          fetchBudgets()
        }
      } else {
        const res = await createBudget(form)
        if (res.code === 200) {
          ElMessage.success('预算创建成功')
          dialogVisible.value = false
          fetchBudgets()
        }
      }
    } finally {
      submitting.value = false
    }
  })
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定要删除分类"${row.categoryName}"的${row.budgetMonth}月预算吗？`,
      '删除确认',
      { type: 'warning' }
    )

    const res = await deleteBudget(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      fetchBudgets()
    }
  } catch {}
}

onMounted(() => {
  fetchBudgets()
})
</script>

<style scoped>
.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.summary-bar {
  display: flex;
  gap: 24px;
  padding: 20px;
  margin-bottom: 20px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4e8ed 100%);
  border-radius: 8px;
}

.summary-item {
  flex: 1;
  text-align: center;
}

.summary-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}

.summary-value {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
}

.amount {
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.budget-amount {
  color: #303133;
}

.category-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.category-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.category-icon {
  font-size: 16px;
  color: #606266;
}

.category-name {
  font-weight: 500;
}

.progress-wrapper {
  padding-right: 10px;
}

.text-income {
  color: #67c23a;
}

.text-expense {
  color: #f56c6c;
}

.text-warning {
  color: #e6a23c;
}

.text-over {
  color: #f56c6c;
}

.empty-tip {
  padding: 40px 0;
}

.quick-add-section {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}

.quick-add-title {
  font-size: 14px;
  color: #606266;
  margin-bottom: 12px;
}

.quick-add-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.quick-add-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  background: #f5f7fa;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  color: #606266;
  transition: all 0.2s;
}

.quick-add-item:hover {
  background: #ecf5ff;
  border-color: #409eff;
  color: #409eff;
}

.add-icon {
  font-size: 14px;
  margin-left: 2px;
}

.select-option {
  display: flex;
  align-items: center;
  gap: 4px;
}

.form-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

:deep(.el-progress__text) {
  font-size: 12px !important;
  font-weight: 600;
}
</style>
