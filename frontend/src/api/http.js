import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('sl_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number') {
      if (body.code === 0) {
        return body.data
      }
      return Promise.reject(new Error(body.msg || '操作失败'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    let message = error.response?.data?.msg
    if (!message) {
      if (error.code === 'ECONNABORTED') {
        message = '请求超时，请稍后重试'
      } else if (!error.response) {
        message = '无法连接服务器，请确认后端服务已启动'
      } else if (status >= 500) {
        message = '服务暂时不可用，请稍后重试'
      } else {
        message = error.message || '网络异常，请稍后重试'
      }
    }
    if (status === 401) {
      localStorage.removeItem('sl_token')
      localStorage.removeItem('sl_user')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    return Promise.reject(new Error(message))
  }
)

export default http
