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
            @change="fetchBudgets"
            style="width: 140px; margin-right: 12px;"
          />
          <el-button type="primary" @click="openDialog()">
            <el-icon><Plus /></el-icon> 新建预算
          </el-button>
        </div>
      </div>

      <el-table :data="budgets" v-loading="loading" stripe>
        <el-table-column label="分类" min-width="160">
          <template #default="{ row }">
            <div class="category-info">
              <span
                class="category-dot"
                :style="{ background: row.categoryColor || '#409eff' }"
              ></span>
              <el-icon v-if="row.categoryIcon" class="category-icon">
                <component :is="row.categoryIcon" />
              </el-icon>
              <span>{{ row.categoryName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="预算月份" prop="budgetMonth" width="110" />
        <el-table-column label="预算上限($)" width="120">
          <template #default="{ row }">
            <span class="amount-text">{{ Number(row.budgetLimit).toFixed(2) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="已用金额($)" width="120">
          <template #default="{ row }">
            <span :class="['amount-text', getStatusClass(row.status)]">
              {{ Number(row.usedAmount).toFixed(2) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="剩余金额($)" width="120">
          <template #default="{ row }">
            <span :class="['amount-text', row.remainingAmount < 0 ? 'text-danger' : 'text-success']">
              {{ Number(row.remainingAmount).toFixed(2) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="使用率" min-width="220">
          <template #default="{ row }">
            <div class="progress-wrapper">
              <el-progress
                :percentage="Math.min(Number(row.usageRate), 100)"
                :color="getProgressColor(row.status)"
                :stroke-width="10"
              />
              <span class="rate-text">{{ Number(row.usageRate).toFixed(1) }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusTagType(row.status)" effect="dark">
              {{ getStatusText(row.status) }}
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

      <el-empty v-if="!loading && budgets.length === 0" description="暂无预算数据" />
    </div>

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
            format="YYYY-MM"
            value-format="YYYY-MM"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="账户分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%;">
            <el-option
              v-for="cat in categories"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            >
              <div class="select-category">
                <span
                  class="category-dot"
                  :style="{ background: cat.color || '#409eff' }"
                ></span>
                <span>{{ cat.name }}</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="预算上限($)" prop="budgetLimit">
          <el-input-number
            v-model="form.budgetLimit"
            :min="0.01"
            :precision="2"
            :step="100"
            placeholder="请输入预算上限(美元)"
            style="width: 100%;"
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
import { getCategories } from '../api/categories'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const budgets = ref([])
const categories = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const selectedMonth = ref(dayjs().format('YYYY-MM'))

const form = reactive({
  categoryId: null,
  budgetMonth: '',
  budgetLimit: null
})

const rules = {
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  budgetMonth: [{ required: true, message: '请选择月份', trigger: 'change' }],
  budgetLimit: [{ required: true, message: '请输入预算上限', trigger: 'blur' }]
}

function getStatusClass(status) {
  if (status === 'overspent') return 'text-danger'
  if (status === 'warning') return 'text-warning'
  return 'text-normal'
}

function getProgressColor(status) {
  if (status === 'overspent') return '#F56C6C'
  if (status === 'warning') return '#E6A23C'
  return '#67C23A'
}

function getStatusTagType(status) {
  if (status === 'overspent') return 'danger'
  if (status === 'warning') return 'warning'
  return 'success'
}

function getStatusText(status) {
  if (status === 'overspent') return '已超支'
  if (status === 'warning') return '预警'
  return '正常'
}

async function fetchBudgets() {
  loading.value = true
  try {
    const res = await getBudgets(selectedMonth.value)
    if (res.code === 200) {
      budgets.value = res.data
    }
  } finally {
    loading.value = false
  }
}

async function fetchCategories() {
  try {
    const res = await getCategories()
    if (res.code === 200) {
      categories.value = res.data
    }
  } catch {}
}

function openDialog(row = null) {
  isEdit.value = !!row
  editingId.value = row?.id || null

  if (row) {
    Object.assign(form, {
      categoryId: row.categoryId,
      budgetMonth: row.budgetMonth,
      budgetLimit: Number(row.budgetLimit)
    })
  } else {
    Object.assign(form, {
      categoryId: null,
      budgetMonth: selectedMonth.value,
      budgetLimit: null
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
      `确定要删除"${row.categoryName}"的预算吗？`,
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

.category-info {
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

.amount-text {
  font-weight: 500;
  font-family: 'Courier New', monospace;
}

.text-normal {
  color: #67C23A;
}

.text-warning {
  color: #E6A23C;
}

.text-danger {
  color: #F56C6C;
}

.text-success {
  color: #67C23A;
}

.progress-wrapper {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rate-text {
  font-size: 13px;
  color: #606266;
  min-width: 55px;
  font-family: 'Courier New', monospace;
}

.select-category {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
