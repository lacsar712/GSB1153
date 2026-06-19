<template>
  <div class="page-container">
    <el-row :gutter="20">
      <!-- 用户信息 -->
      <el-col :xs="24" :lg="8">
        <div class="card profile-card">
          <div class="profile-header">
            <el-avatar :size="80" class="profile-avatar">
              {{ user?.nickname?.charAt(0) || user?.username?.charAt(0) || 'U' }}
            </el-avatar>
            <h2>{{ user?.nickname || user?.username }}</h2>
            <p class="username">@{{ user?.username }}</p>
            <el-tag v-if="user?.role === 1" type="danger" size="small">管理员</el-tag>
          </div>
          <div class="profile-info">
            <div class="info-item">
              <el-icon><Message /></el-icon>
              <span>{{ user?.email || '未设置邮箱' }}</span>
            </div>
            <div class="info-item">
              <el-icon><Calendar /></el-icon>
              <span>注册于 {{ formatDate(user?.createdAt) }}</span>
            </div>
          </div>
        </div>
      </el-col>
      
      <!-- 编辑表单 -->
      <el-col :xs="24" :lg="16">
        <div class="card">
          <div class="card-header">
            <div class="card-title">编辑资料</div>
          </div>
          <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="80px">
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="profileForm.nickname" placeholder="请输入昵称" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="profileLoading" @click="handleUpdateProfile">
                保存修改
              </el-button>
            </el-form-item>
          </el-form>
        </div>
        
        <div class="card" style="margin-top: 20px;">
          <div class="card-header">
            <div class="card-title">修改密码</div>
          </div>
          <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="100px">
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input 
                v-model="passwordForm.oldPassword" 
                type="password" 
                placeholder="请输入当前密码"
                show-password
              />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input 
                v-model="passwordForm.newPassword" 
                type="password" 
                placeholder="请输入新密码 (6-20字符)"
                show-password
              />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input 
                v-model="passwordForm.confirmPassword" 
                type="password" 
                placeholder="请再次输入新密码"
                show-password
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="passwordLoading" @click="handleChangePassword">
                修改密码
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

const userStore = useUserStore()
const user = computed(() => userStore.user)

const profileFormRef = ref(null)
const passwordFormRef = ref(null)
const profileLoading = ref(false)
const passwordLoading = ref(false)

const profileForm = reactive({
  nickname: '',
  email: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateEmail = (rule, value, callback) => {
  if (!value) {
    callback()
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) {
    callback(new Error('邮箱格式不正确'))
  } else {
    callback()
  }
}

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const profileRules = {
  email: [{ validator: validateEmail, trigger: 'blur' }]
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需在6-20个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

function formatDate(date) {
  return date ? dayjs(date).format('YYYY年MM月DD日') : '-'
}

function initProfileForm() {
  if (user.value) {
    profileForm.nickname = user.value.nickname || ''
    profileForm.email = user.value.email || ''
  }
}

async function handleUpdateProfile() {
  if (!profileFormRef.value) return
  
  await profileFormRef.value.validate(async (valid) => {
    if (!valid) return
    
    profileLoading.value = true
    try {
      const success = await userStore.updateProfileAction(profileForm)
      if (success) {
        ElMessage.success('资料更新成功')
      }
    } finally {
      profileLoading.value = false
    }
  })
}

async function handleChangePassword() {
  if (!passwordFormRef.value) return
  
  await passwordFormRef.value.validate(async (valid) => {
    if (!valid) return
    
    passwordLoading.value = true
    try {
      const success = await userStore.changePasswordAction({
        oldPassword: passwordForm.oldPassword,
        newPassword: passwordForm.newPassword
      })
      if (success) {
        ElMessage.success('密码修改成功')
        passwordForm.oldPassword = ''
        passwordForm.newPassword = ''
        passwordForm.confirmPassword = ''
      }
    } finally {
      passwordLoading.value = false
    }
  })
}

onMounted(() => {
  initProfileForm()
})
</script>

<style scoped>
.profile-card {
  text-align: center;
  padding: 40px 24px;
}

.profile-header {
  margin-bottom: 24px;
}

.profile-avatar {
  background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
  color: #fff;
  font-size: 32px;
  font-weight: 600;
  margin-bottom: 16px;
}

.profile-header h2 {
  font-size: 20px;
  color: #303133;
  margin-bottom: 4px;
}

.username {
  color: #909399;
  font-size: 14px;
  margin-bottom: 8px;
}

.profile-info {
  border-top: 1px solid #ebeef5;
  padding-top: 24px;
}

.info-item {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #606266;
  padding: 8px 0;
}

.info-item .el-icon {
  color: #909399;
}
</style>
