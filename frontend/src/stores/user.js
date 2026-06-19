import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login, register, getUserInfo, updateProfile, changePassword } from '../api/auth'
import { ElMessage } from 'element-plus'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(JSON.parse(localStorage.getItem('user') || 'null'))

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => user.value?.role === 1)

  async function loginAction(credentials) {
    const res = await login(credentials)
    if (res.code === 200) {
      token.value = res.data.token
      user.value = res.data.user
      localStorage.setItem('token', res.data.token)
      localStorage.setItem('user', JSON.stringify(res.data.user))
      return true
    }
    return false
  }

  async function registerAction(data) {
    const res = await register(data)
    if (res.code === 200) {
      ElMessage.success('注册成功，请登录')
      return true
    }
    return false
  }

  async function fetchUserInfo() {
    const res = await getUserInfo()
    if (res.code === 200) {
      user.value = res.data
      localStorage.setItem('user', JSON.stringify(res.data))
    }
  }

  async function updateProfileAction(data) {
    const res = await updateProfile(data)
    if (res.code === 200) {
      user.value = res.data
      localStorage.setItem('user', JSON.stringify(res.data))
      return true
    }
    return false
  }

  async function changePasswordAction(data) {
    const res = await changePassword(data)
    return res.code === 200
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  return {
    token,
    user,
    isLoggedIn,
    isAdmin,
    loginAction,
    registerAction,
    fetchUserInfo,
    updateProfileAction,
    changePasswordAction,
    logout
  }
})
