<template>
  <div class="page-container">
    <div class="card">
      <div class="card-header">
        <div class="card-title">账户分类管理</div>
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon> 新建分类
        </el-button>
      </div>
      
      <el-table :data="categories" v-loading="loading" stripe>
        <el-table-column label="分类名称" min-width="150">
          <template #default="{ row }">
            <div class="category-name">
              <span 
                class="category-dot" 
                :style="{ background: row.color || '#409eff' }"
              ></span>
              <el-icon v-if="row.icon" class="category-icon">
                <component :is="row.icon" />
              </el-icon>
              <span>{{ row.name }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="图标" prop="icon" width="100" />
        <el-table-column label="颜色" width="100">
          <template #default="{ row }">
            <div class="color-preview" :style="{ background: row.color }"></div>
          </template>
        </el-table-column>
        <el-table-column label="描述" prop="description" show-overflow-tooltip />
        <el-table-column label="排序" prop="sortOrder" width="80" />
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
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
      :title="isEdit ? '编辑分类' : '新建分类'"
      width="500px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="图标">
          <el-select v-model="form.icon" placeholder="请选择图标" clearable>
            <el-option 
              v-for="icon in iconOptions" 
              :key="icon" 
              :label="icon" 
              :value="icon"
            >
              <el-icon><component :is="icon" /></el-icon>
              <span style="margin-left: 8px;">{{ icon }}</span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="颜色">
          <el-color-picker v-model="form.color" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input 
            v-model="form.description" 
            type="textarea" 
            :rows="3"
            placeholder="请输入描述" 
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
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
import { getCategories, createCategory, updateCategory, deleteCategory } from '../api/categories'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const categories = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const iconOptions = [
  'Wallet', 'CreditCard', 'Money', 'Coin', 'TrendCharts',
  'Cellphone', 'House', 'ShoppingCart', 'Goods', 'Collection',
  'Star', 'Box', 'Ticket', 'Present', 'Trophy'
]

const form = reactive({
  name: '',
  icon: '',
  color: '#409EFF',
  description: '',
  sortOrder: 0
})

const rules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
}

function formatDate(date) {
  return date ? dayjs(date).format('YYYY-MM-DD HH:mm') : '-'
}

async function fetchCategories() {
  loading.value = true
  try {
    const res = await getCategories()
    if (res.code === 200) {
      categories.value = res.data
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
      icon: row.icon,
      color: row.color || '#409EFF',
      description: row.description,
      sortOrder: row.sortOrder
    })
  } else {
    Object.assign(form, {
      name: '',
      icon: '',
      color: '#409EFF',
      description: '',
      sortOrder: 0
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
        const res = await updateCategory(editingId.value, form)
        if (res.code === 200) {
          ElMessage.success('更新成功')
          dialogVisible.value = false
          fetchCategories()
        }
      } else {
        const res = await createCategory(form)
        if (res.code === 200) {
          ElMessage.success('创建成功')
          dialogVisible.value = false
          fetchCategories()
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
      `确定要删除分类"${row.name}"吗？`,
      '删除确认',
      { type: 'warning' }
    )
    
    const res = await deleteCategory(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      fetchCategories()
    }
  } catch {}
}

onMounted(() => {
  fetchCategories()
})
</script>

<style scoped>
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

.color-preview {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}
</style>
