<template>
  <div class="page-container">
    <div class="card">
      <div class="card-header">
        <div class="card-title">月度分类预算</div>
        <div class="header-actions">
          <el-date-picker
            v-model="selectedMonth"
            type="month"
            value-format="YYYY-MM"
            placeholder="选择月份"
            :clearable="false"
            @change="fetchBudgets"
            style="width: 160px; margin-right: 12px;"
          />
          <el-button type="primary" @click="openDialog()">
            <el-icon><Plus /></el-icon> 新建预算
          </el-button>
        </div>
      </div>

      <div class="summary-bar">
        <div class="summary-item">
          <div class="summary-label">预算总额（USD）</div>
          <div class="summary-value">{{ formatUsd(totalBudget) }}</div>
        </div>
        <div class="summary-item">
          <div class="summary-label">已用总额（USD）</div>
          <div class="summary-value text-expense">{{ formatUsd(totalUsed) }}</div>
        </div>
        <div class="summary-item">
          <div class="summary-label">剩余总额（USD）</div>
          <div class="summary-value" :class="totalRemaining >= 0 ? 'text-income' : 'text-expense'">
            {{ formatUsd(totalRemaining) }}
          </div>
        </div>
      </div>

      <el-table :data="budgets" v-loading="loading" stripe>
        <el-table-column label="账户分类" min-width="160">
          <template #default="{ row }">
            <div class="category-name">
              <span
                class="category-dot"
                :style="{ background: row.categoryColor || '#409eff' }"
              ></span>
              <el-icon v-if="row.categoryIcon" class="category-icon">
                <component :is="row.categoryIcon" />
              </el-icon>
              <span>{{ row.categoryName || '-' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="预算月份" prop="budgetMonth" width="110" />
        <el-table-column label="预算上限 (USD)" width="150">
          <template #default="{ row }">
            <span>{{ formatUsd(row.amountUsd) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="已用金额 (USD)" width="150">
          <template #default="{ row }">
            <span class="text-expense">{{ formatUsd(row.usedAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="剩余金额 (USD)" width="150">
          <template #default="{ row }">
            <span :class="Number(row.remainingAmount) >= 0 ? 'text-income' : 'text-expense'">
              {{ formatUsd(row.remainingAmount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="使用率" min-width="220">
          <template #default="{ row }">
            <div class="progress-cell">
              <el-progress
                :percentage="progressPercentage(row.usageRate)"
                :color="progressColor(row.status)"
                :stroke-width="14"
                :format="() => `${formatRate(row.usageRate)}%`"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新建/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑预算' : '新建预算'"
      width="500px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="账户分类" prop="categoryId">
          <el-select
            v-model="form.categoryId"
            placeholder="请选择账户分类"
            style="width: 100%;"
          >
            <el-option
              v-for="cat in categories"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="预算月份" prop="budgetMonth">
          <el-date-picker
            v-model="form.budgetMonth"
            type="month"
            value-format="YYYY-MM"
            placeholder="请选择月份"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="预算上限" prop="amountUsd">
          <el-input-number
            v-model="form.amountUsd"
            :min="0.01"
            :precision="2"
            :step="100"
            controls-position="right"
            style="width: 100%;"
          />
          <span class="form-tip">单位：美元 (USD)</span>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { getBudgets, createBudget, updateBudget, deleteBudget } from '../api/budgets'
import { getCategories } from '../api/categories'

const budgets = ref([])
const categories = ref([])
const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const selectedMonth = ref(dayjs().format('YYYY-MM'))

const form = reactive({
  categoryId: null,
  budgetMonth: dayjs().format('YYYY-MM'),
  amountUsd: 100
})

const rules = {
  categoryId: [{ required: true, message: '请选择账户分类', trigger: 'change' }],
  budgetMonth: [{ required: true, message: '请选择预算月份', trigger: 'change' }],
  amountUsd: [{ required: true, message: '请输入预算金额', trigger: 'blur' }]
}

const totalBudget = computed(() =>
  budgets.value.reduce((sum, b) => sum + Number(b.amountUsd || 0), 0)
)
const totalUsed = computed(() =>
  budgets.value.reduce((sum, b) => sum + Number(b.usedAmount || 0), 0)
)
const totalRemaining = computed(() => totalBudget.value - totalUsed.value)

function formatUsd(value) {
  const n = Number(value || 0)
  return `$${n.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

function formatRate(rate) {
  const n = Number(rate || 0)
  return n.toFixed(2)
}

function progressPercentage(rate) {
  const n = Number(rate || 0)
  return Math.min(100, Math.max(0, Number(n.toFixed(2))))
}

function progressColor(status) {
  if (status === 'OVER') return '#f56c6c'
  if (status === 'WARNING') return '#e6a23c'
  return '#67c23a'
}

function statusTagType(status) {
  if (status === 'OVER') return 'danger'
  if (status === 'WARNING') return 'warning'
  return 'success'
}

function statusLabel(status) {
  if (status === 'OVER') return '已超支'
  if (status === 'WARNING') return '预警'
  return '正常'
}

async function fetchBudgets() {
  loading.value = true
  try {
    const res = await getBudgets({ month: selectedMonth.value })
    if (res.code === 200) {
      budgets.value = res.data || []
    }
  } finally {
    loading.value = false
  }
}

async function fetchCategories() {
  const res = await getCategories()
  if (res.code === 200) {
    categories.value = res.data || []
  }
}

function openDialog(row = null) {
  isEdit.value = !!row
  editingId.value = row?.id || null

  if (row) {
    Object.assign(form, {
      categoryId: row.categoryId,
      budgetMonth: row.budgetMonth,
      amountUsd: Number(row.amountUsd)
    })
  } else {
    Object.assign(form, {
      categoryId: null,
      budgetMonth: selectedMonth.value,
      amountUsd: 100
    })
  }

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
          ElMessage.success('更新成功')
          dialogVisible.value = false
          fetchBudgets()
        }
      } else {
        const res = await createBudget(form)
        if (res.code === 200) {
          ElMessage.success('创建成功')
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
      `确定要删除"${row.categoryName}" ${row.budgetMonth} 的预算吗？`,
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
  fetchCategories()
  fetchBudgets()
})
</script>

<style scoped>
.header-actions {
  display: flex;
  align-items: center;
}

.summary-bar {
  display: flex;
  gap: 24px;
  padding: 16px 0;
  margin-bottom: 16px;
  border-bottom: 1px dashed #ebeef5;
}

.summary-item {
  flex: 1;
  padding: 12px 16px;
  background: #f8fafc;
  border-radius: 8px;
}

.summary-label {
  color: #909399;
  font-size: 13px;
  margin-bottom: 6px;
}

.summary-value {
  color: #303133;
  font-size: 20px;
  font-weight: 600;
}

.text-income {
  color: #67c23a;
}

.text-expense {
  color: #f56c6c;
}

.category-name {
  display: flex;
  align-items: center;
  gap: 8px;
}

.category-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.category-icon {
  font-size: 16px;
}

.progress-cell {
  padding-right: 16px;
}

.form-tip {
  margin-left: 8px;
  color: #909399;
  font-size: 12px;
}
</style>
