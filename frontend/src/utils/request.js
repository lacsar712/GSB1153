import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

// 用于消息去重
const recentMessages = new Set()

const showError = (message) => {
  if (recentMessages.has(message)) return
  recentMessages.add(message)
  setTimeout(() => recentMessages.delete(message), 2000)
  ElMessage.error({ message, grouping: true })
}

const request = axios.create({
  baseURL: '/api',
  timeout: 30000
})

// 请求拦截器
request.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  response => {
    const res = response.data
    
    // 业务错误
    if (res.code !== 200) {
      showError(res.message || '请求失败')
      const error = new Error(res.message)
      error._isBusinessError = true
      return Promise.reject(error)
    }
    
    return res
  },
  error => {
    // 已处理的业务错误，跳过
    if (error._isBusinessError) {
      return Promise.reject(error)
    }
    
    let message = '请求失败'
    
    if (error.response) {
      const { status, data } = error.response
      
      switch (status) {
        case 401:
          message = '登录已过期，请重新登录'
          localStorage.removeItem('token')
          localStorage.removeItem('user')
          router.push('/login')
          break
        case 403:
          message = '没有权限访问'
          break
        case 404:
          message = '请求的资源不存在'
          break
        case 500:
          message = data?.message || '服务器错误，请稍后重试'
          break
        default:
          message = data?.message || `请求失败 (${status})`
      }
    } else if (error.code === 'ECONNABORTED') {
      message = '请求超时，请检查网络'
    } else if (!navigator.onLine) {
      message = '网络错误，请检查网络连接'
    }
    
    showError(message)
    return Promise.reject(error)
  }
)

export default request
