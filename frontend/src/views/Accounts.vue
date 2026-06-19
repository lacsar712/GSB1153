<template>
  <div class="page-container">
    <div class="card">
      <div class="card-header">
        <div class="card-title">账户管理</div>
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon> 新建账户
        </el-button>
      </div>
      
      <el-table :data="accounts" v-loading="loading" stripe>
        <el-table-column label="账户名称" min-width="150">
          <template #default="{ row }">
            <div class="account-name">
              <span 
                class="category-dot" 
                :style="{ background: row.categoryColor || '#409eff' }"
              ></span>
              <span>{{ row.name }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="所属分类" prop="categoryName" width="120" />
        <el-table-column label="币种" prop="currency" width="80" />
        <el-table-column label="余额" width="150">
          <template #default="{ row }">
            <span :class="row.balance >= 0 ? 'text-income' : 'text-expense'">
              {{ formatCurrency(row.balance, row.currency) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="描述" prop="description" show-overflow-tooltip />
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewTransactions(row)">明细</el-button>
            <el-button type="primary" link @click="openDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    
    <!-- 新建/编辑对话框 -->
    <el-dialog 
      v-model="dialogVisible" 
      :title="isEdit ? '编辑账户' : '新建账户'"
      width="500px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="账户名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入账户名称" />
        </el-form-item>
        <el-form-item label="所属分类">
          <el-select v-model="form.categoryId" placeholder="请选择分类" clearable style="width: 100%;">
            <el-option 
              v-for="cat in categories" 
              :key="cat.id" 
              :label="cat.name" 
              :value="cat.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="币种">
          <el-select v-model="form.currency" style="width: 100%;">
            <el-option label="人民币 (CNY)" value="CNY" />
            <el-option label="美元 (USD)" value="USD" />
            <el-option label="欧元 (EUR)" value="EUR" />
            <el-option label="英镑 (GBP)" value="GBP" />
            <el-option label="日元 (JPY)" value="JPY" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="!isEdit" label="初始余额">
          <el-input-number 
            v-model="form.balance" 
            :precision="2" 
            :step="100"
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
        <el-form-item label="状态">
          <el-switch 
            v-model="form.status" 
            :active-value="1" 
            :inactive-value="0"
            active-text="启用"
            inactive-text="禁用"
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
import { useRouter } from 'vue-router'
import { getAccounts, createAccount, updateAccount, deleteAccount } from '../api/accounts'
import { getCategories } from '../api/categories'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()
const accounts = ref([])
const categories = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const currencySymbols = {
  CNY: '¥',
  USD: '$',
  EUR: '€',
  GBP: '£',
  JPY: '¥'
}

const form = reactive({
  name: '',
  categoryId: null,
  currency: 'CNY',
  balance: 0,
  description: '',
  status: 1
})

const rules = {
  name: [{ required: true, message: '请输入账户名称', trigger: 'blur' }]
}

function formatDate(date) {
  return date ? dayjs(date).format('YYYY-MM-DD HH:mm') : '-'
}

function formatCurrency(amount, currency = 'CNY') {
  const symbol = currencySymbols[currency] || ''
  const value = Number(amount || 0).toLocaleString('zh-CN', { 
    minimumFractionDigits: 2, 
    maximumFractionDigits: 2 
  })
  return `${symbol}${value}`
}

async function fetchData() {
  loading.value = true
  try {
    const [accountsRes, categoriesRes] = await Promise.all([
      getAccounts(),
      getCategories()
    ])
    
    if (accountsRes.code === 200) {
      accounts.value = accountsRes.data
    }
    if (categoriesRes.code === 200) {
      categories.value = categoriesRes.data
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
      name: row.name,
      categoryId: row.categoryId,
      currency: row.currency,
      balance: row.balance,
      description: row.description,
      status: row.status
    })
  } else {
    Object.assign(form, {
      name: '',
      categoryId: null,
      currency: 'CNY',
      balance: 0,
      description: '',
      status: 1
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
        const res = await updateAccount(editingId.value, form)
        if (res.code === 200) {
          ElMessage.success('更新成功')
          dialogVisible.value = false
          fetchData()
        }
      } else {
        const res = await createAccount(form)
        if (res.code === 200) {
          ElMessage.success('创建成功')
          dialogVisible.value = false
          fetchData()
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
      `确定要删除账户"${row.name}"吗？`,
      '删除确认',
      { type: 'warning' }
    )
    
    const res = await deleteAccount(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      fetchData()
    }
  } catch {}
}

function viewTransactions(row) {
  router.push({ path: '/transactions', query: { accountId: row.id } })
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.account-name {
  display: flex;
  align-items: center;
  gap: 8px;
}

.category-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
</style>
