import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const service = axios.create({
  baseURL: '/api',
  timeout: 120000
})

const rawAxios = axios.create({
  baseURL: '/api',
  timeout: 30000
})

service.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

let refreshing = null

// 同类错误 2 秒内只提示一次，避免并发请求失败时提示刷屏
let lastError = { msg: '', at: 0 }
function notifyError(msg) {
  const text = msg || '请求失败'
  const now = Date.now()
  if (text === lastError.msg && now - lastError.at < 2000) {
    lastError.at = now
    return
  }
  lastError = { msg: text, at: now }
  ElMessage.error(text)
}

service.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code === 200) {
      return res.data
    }
    if (res.code === 401) {
      if (response.config.url.includes('/token/refresh')) {
        return Promise.reject(new Error(res.msg || '登录过期'))
      }
      return handle401(response)
    }
    notifyError(res.msg)
    return Promise.reject(new Error(res.msg || '请求失败'))
  },
  error => {
    if (error.response && error.response.status === 401) {
      if (!error.config.url.includes('/token/refresh')) {
        return handle401(error)
      }
    } else if (error.response && error.response.status === 403) {
      notifyError('权限不足')
    } else if (!error.response) {
      // 没有响应体，通常是后端未启动、重启中或网络中断
      notifyError('服务连接失败，请稍后重试（若刚重启过后端，刷新页面即可）')
    } else {
      notifyError('服务异常（' + error.response.status + '），请稍后重试')
    }
    return Promise.reject(error)
  }
)

async function handle401(origin) {
  if (!refreshing) {
    refreshing = doRefresh().finally(() => { refreshing = null })
  }
  await refreshing
  const token = localStorage.getItem('accessToken')
  if (token) {
    origin.config.headers.Authorization = 'Bearer ' + token
    return service(origin.config)
  }
  clearAuth()
  if (router.currentRoute.value.path !== '/login') {
    router.push('/login')
  }
  return Promise.reject(new Error('登录已过期'))
}

async function doRefresh() {
  const refreshToken = localStorage.getItem('refreshToken')
  if (!refreshToken) return false
  try {
    const res = await rawAxios.post('/user/token/refresh', { refreshToken })
    if (res.data.code === 200 && res.data.data && res.data.data.accessToken) {
      localStorage.setItem('accessToken', res.data.data.accessToken)
      return true
    }
  } catch (e) {
    // ignore
  }
  return false
}

function clearAuth() {
  localStorage.removeItem('accessToken')
  localStorage.removeItem('refreshToken')
  localStorage.removeItem('userInfo')
}

export default service
