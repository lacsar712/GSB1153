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
            format="YYYY年MM月"
            value-format="YYYY-MM"
            style="width: 150px;"
            @change="fetchBudgets"
          />
          <el-button type="primary" @click="openDialog()">
            <el-icon><Plus /></el-icon> 新建预算
          </el-button>
        </div>
      </div>
      
      <el-table :data="budgets" v-loading="loading" stripe>
        <el-table-column label="交易分类" min-width="120">
          <template #default="{ row }">
            <div class="category-cell">
              <span class="category-tag">{{ row.category }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="预算月份" width="120">
          <template #default="{ row }">
            {{ row.budgetYear }}年{{ row.budgetMonth }}月
          </template>
        </el-table-column>
        <el-table-column label="预算上限" width="120">
          <template #default="{ row }">
            <span class="budget-limit">${{ formatNumber(row.budgetLimit) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="已用金额" width="120">
          <template #default="{ row }">
            <span :class="getStatusClass(row.usageRate)">${{ formatNumber(row.usedAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="剩余金额" width="120">
          <template #default="{ row }">
            <span :class="row.remainingAmount < 0 ? 'text-danger' : 'text-success'">
              ${{ formatNumber(row.remainingAmount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="使用率" min-width="250">
          <template #default="{ row }">
            <div class="progress-wrapper">
              <el-progress
                :percentage="Math.min(Number(row.usageRate), 100)"
                :color="getProgressColor(row.usageRate)"
                :stroke-width="18"
                :format="() => `${formatNumber(row.usageRate)}%`"
              />
              <el-tag
                v-if="row.usageRate >= 100"
                type="danger"
                size="small"
                effect="dark"
                class="status-tag"
              >
                已超支
              </el-tag>
              <el-tag
                v-else-if="row.usageRate >= 80"
                type="warning"
                size="small"
                effect="dark"
                class="status-tag"
              >
                预警
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <div v-if="!loading && budgets.length === 0" class="empty-state">
        <el-empty description="暂无预算数据，点击右上角「新建预算」开始设置" />
      </div>
    </div>
    
    <!-- 新建/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑预算' : '新建预算'"
      width="500px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="预算月份" prop="budgetMonth">
          <el-date-picker
            v-model="form.budgetMonth"
            type="month"
            placeholder="选择月份"
            format="YYYY年MM月"
            value-format="YYYY-MM"
            style="width: 100%;"
            :disabled="isEdit"
          />
        </el-form-item>
        <el-form-item label="交易分类" prop="category">
          <el-select
            v-model="form.category"
            placeholder="请选择或输入分类"
            filterable
            allow-create
            default-first-option
            style="width: 100%;"
          >
            <el-option
              v-for="cat in categoryOptions"
              :key="cat"
              :label="cat"
              :value="cat"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="预算上限(USD)" prop="budgetLimit">
          <el-input-number
            v-model="form.budgetLimit"
            :precision="2"
            :min="0.01"
            :step="100"
            style="width: 100%;"
            placeholder="请输入预算上限（美元）"
          />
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
import { ref, reactive, onMounted } from 'vue'
import { getBudgets, createBudget, updateBudget, deleteBudget } from '../api/budgets'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const budgets = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const selectedMonth = ref(dayjs().format('YYYY-MM'))

const categoryOptions = [
  '餐饮', '购物', '还款', '通讯', '住房', '交通', '娱乐',
  '医疗', '教育', '旅行', '服饰', '美容', '日用', '其他'
]

const form = reactive({
  budgetMonth: dayjs().format('YYYY-MM'),
  category: '',
  budgetLimit: 0
})

const rules = {
  budgetMonth: [{ required: true, message: '请选择预算月份', trigger: 'change' }],
  category: [{ required: true, message: '请选择或输入交易分类', trigger: 'change' }],
  budgetLimit: [{ required: true, message: '请输入预算上限', trigger: 'blur' }]
}

function formatNumber(num) {
  if (!num) return '0.00'
  return Number(num).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function getProgressColor(rate) {
  if (rate >= 100) return '#f56c6c'
  if (rate >= 80) return '#e6a23c'
  return '#67c23a'
}

function getStatusClass(rate) {
  if (rate >= 100) return 'text-danger'
  if (rate >= 80) return 'text-warning'
  return 'text-primary'
}

async function fetchBudgets() {
  loading.value = true
  try {
    const [year, month] = selectedMonth.value.split('-')
    const res = await getBudgets({ year: Number(year), month: Number(month) })
    if (res.code === 200) {
      budgets.value = res.data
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
      budgetMonth: `${row.budgetYear}-${String(row.budgetMonth).padStart(2, '0')}`,
      category: row.category,
      budgetLimit: row.budgetLimit
    })
  } else {
    Object.assign(form, {
      budgetMonth: selectedMonth.value,
      category: '',
      budgetLimit: 0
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
      const [year, month] = form.budgetMonth.split('-')
      const data = {
        category: form.category,
        budgetLimit: form.budgetLimit,
        budgetYear: Number(year),
        budgetMonth: Number(month)
      }
      
      if (isEdit.value) {
        const res = await updateBudget(editingId.value, data)
        if (res.code === 200) {
          ElMessage.success('更新成功')
          dialogVisible.value = false
          fetchBudgets()
        }
      } else {
        const res = await createBudget(data)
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
      `确定要删除"${row.category}"的预算吗？`,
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

.category-cell {
  display: flex;
  align-items: center;
}

.category-tag {
  padding: 4px 12px;
  background: #ecf5ff;
  color: #409eff;
  border-radius: 4px;
  font-size: 13px;
}

.budget-limit {
  font-weight: 600;
  color: #303133;
}

.progress-wrapper {
  display: flex;
  align-items: center;
  gap: 10px;
}

.status-tag {
  white-space: nowrap;
  flex-shrink: 0;
}

.empty-state {
  padding: 40px 0;
}

.text-danger {
  color: #f56c6c;
  font-weight: 600;
}

.text-warning {
  color: #e6a23c;
  font-weight: 600;
}

.text-success {
  color: #67c23a;
  font-weight: 600;
}

.text-primary {
  color: #409eff;
  font-weight: 600;
}

:deep(.el-progress-bar__outer) {
  border-radius: 9px;
}

:deep(.el-progress-bar__inner) {
  border-radius: 9px;
}

:deep(.el-progress__text) {
  font-size: 13px !important;
  color: #606266 !important;
}
</style>
