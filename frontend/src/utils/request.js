import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      if (res.code === 401) {
        localStorage.clear()
        router.push('/')
      }
      return Promise.reject(res)
    }
    return res
  },
  error => {
    console.error('Request interceptor error:', error)
    console.error('error.response:', error.response)
    console.error('error.response?.data:', error.response?.data)
    console.error('error.message:', error.message)
    ElMessage.error(error.message || '网络错误')
    return Promise.reject(error)
  }
)

export default request
