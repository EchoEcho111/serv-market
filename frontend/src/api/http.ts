import axios from 'axios'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('cqpb_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (res) => {
    const payload = res.data as ApiResponse<unknown>
    if (payload && typeof payload.code === 'number' && payload.code !== 200) {
      return Promise.reject(new Error(payload.message || '请求失败'))
    }
    return res
  },
  (err) => {
    if (err?.response?.status === 401) {
      localStorage.removeItem('cqpb_token')
      localStorage.removeItem('cqpb_user')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    const msg = err?.response?.data?.message || err.message || '网络异常'
    return Promise.reject(new Error(msg))
  }
)

export default http
