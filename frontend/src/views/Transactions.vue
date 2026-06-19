<template>
  <div class="page-container">
    <div class="card">
      <div class="card-header">
        <div class="card-title">收支明细</div>
        <div class="header-actions">
          <el-button type="success" @click="openDialog(1)">
            <el-icon><Plus /></el-icon> 记收入
          </el-button>
          <el-button type="danger" @click="openDialog(2)">
            <el-icon><Minus /></el-icon> 记支出
          </el-button>
        </div>
      </div>
      
      <!-- 筛选区 -->
      <div class="filter-bar">
        <el-select v-model="filters.accountId" placeholder="选择账户" clearable style="width: 150px;">
          <el-option 
            v-for="acc in accounts" 
            :key="acc.id" 
            :label="acc.name" 
            :value="acc.id"
          />
        </el-select>
        <el-select v-model="filters.type" placeholder="收支类型" clearable style="width: 120px;">
          <el-option label="收入" :value="1" />
          <el-option label="支出" :value="2" />
        </el-select>
        <el-date-picker
          v-model="filters.dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          style="width: 280px;"
        />
        <el-button type="primary" @click="fetchTransactions">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>
      
      <el-table :data="transactions" v-loading="loading" stripe>
        <el-table-column label="日期" width="120">
          <template #default="{ row }">
            {{ row.transactionDate }}
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag :type="row.type === 1 ? 'success' : 'danger'" size="small">
              {{ row.type === 1 ? '收入' : '支出' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="账户" prop="accountName" />
        <el-table-column label="分类" prop="category" />
        <el-table-column label="金额" width="140">
          <template #default="{ row }">
            <span :class="row.type === 1 ? 'text-income' : 'text-expense'" class="amount">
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
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEditDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    
    <!-- 新建/编辑对话框 -->
    <el-dialog 
      v-model="dialogVisible" 
      :title="dialogTitle"
      width="500px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="类型">
          <el-radio-group v-model="form.type" :disabled="isEdit">
            <el-radio :value="1">收入</el-radio>
            <el-radio :value="2">支出</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="账户" prop="accountId">
          <el-select v-model="form.accountId" placeholder="请选择账户" style="width: 100%;">
            <el-option 
              v-for="acc in accounts" 
              :key="acc.id" 
              :label="`${acc.name} (${acc.currency})`" 
              :value="acc.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="金额" prop="amount">
          <el-input-number 
            v-model="form.amount" 
            :precision="2" 
            :min="0.01"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="form.category" placeholder="请输入分类，如：餐饮、工资等" />
        </el-form-item>
        <el-form-item label="日期" prop="transactionDate">
          <el-date-picker
            v-model="form.transactionDate"
            type="date"
            placeholder="选择日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="描述">
          <el-input 
            v-model="form.description" 
            type="textarea" 
            :rows="3"
            placeholder="请输入描述" 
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
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getTransactions, createTransaction, updateTransaction, deleteTransaction } from '../api/transactions'
import { getAccounts } from '../api/accounts'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const route = useRoute()
const transactions = ref([])
const accounts = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const filters = reactive({
  accountId: null,
  type: null,
  dateRange: null
})

const form = reactive({
  type: 2,
  accountId: null,
  amount: 0,
  category: '',
  transactionDate: dayjs().format('YYYY-MM-DD'),
  description: ''
})

const rules = {
  accountId: [{ required: true, message: '请选择账户', trigger: 'change' }],
  amount: [{ required: true, message: '请输入金额', trigger: 'blur' }],
  transactionDate: [{ required: true, message: '请选择日期', trigger: 'change' }]
}

const dialogTitle = computed(() => {
  if (isEdit.value) return '编辑交易记录'
  return form.type === 1 ? '记录收入' : '记录支出'
})

function formatNumber(num) {
  if (!num) return '0.00'
  return Number(num).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function fetchData() {
  loading.value = true
  try {
    const accountsRes = await getAccounts()
    if (accountsRes.code === 200) {
      accounts.value = accountsRes.data
    }
    
    await fetchTransactions()
  } finally {
    loading.value = false
  }
}

async function fetchTransactions() {
  loading.value = true
  try {
    const params = {}
    if (filters.accountId) params.accountId = filters.accountId
    
    const res = await getTransactions(params)
    if (res.code === 200) {
      let data = res.data
      
      // 前端筛选
      if (filters.type) {
        data = data.filter(t => t.type === filters.type)
      }
      if (filters.dateRange && filters.dateRange.length === 2) {
        const [start, end] = filters.dateRange
        data = data.filter(t => t.transactionDate >= start && t.transactionDate <= end)
      }
      
      transactions.value = data
    }
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.accountId = null
  filters.type = null
  filters.dateRange = null
  fetchTransactions()
}

function openDialog(type) {
  isEdit.value = false
  editingId.value = null
  
  Object.assign(form, {
    type,
    accountId: filters.accountId || null,
    amount: 0,
    category: '',
    transactionDate: dayjs().format('YYYY-MM-DD'),
    description: ''
  })
  
  dialogVisible.value = true
}

function openEditDialog(row) {
  isEdit.value = true
  editingId.value = row.id
  
  Object.assign(form, {
    type: row.type,
    accountId: row.accountId,
    amount: row.amount,
    category: row.category,
    transactionDate: row.transactionDate,
    description: row.description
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
        const res = await updateTransaction(editingId.value, form)
        if (res.code === 200) {
          ElMessage.success('更新成功')
          dialogVisible.value = false
          fetchTransactions()
        }
      } else {
        const res = await createTransaction(form)
        if (res.code === 200) {
          ElMessage.success('记录成功')
          dialogVisible.value = false
          fetchTransactions()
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
      '确定要删除这条交易记录吗？',
      '删除确认',
      { type: 'warning' }
    )
    
    const res = await deleteTransaction(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      fetchTransactions()
    }
  } catch {}
}

onMounted(() => {
  // 从URL参数获取筛选条件
  if (route.query.accountId) {
    filters.accountId = Number(route.query.accountId)
  }
  fetchData()
})
</script>

<style scoped>
.header-actions {
  display: flex;
  gap: 12px;
}

.filter-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.amount {
  font-weight: 600;
}

.text-muted {
  color: #c0c4cc;
}
</style>
