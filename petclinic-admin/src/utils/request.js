import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

// NProgress 配置
NProgress.configure({ showSpinner: false })

// 创建 axios 实例
const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json;charset=utf-8'
  }
})

// 业务错误码字典映射
const businessErrorMap = {
  1001: '号源已售罄或预约已满',
  1002: '预约时段冲突，请重新选择',
  1003: '爽约次数已达上限（2次），已被限制预约7天',
  1004: '病历已提交归档，不可直接修改，请使用追加记录'
}

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    NProgress.start()
    const token = localStorage.getItem('petclinic_token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    NProgress.done()
    console.error('[Request Error]', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    NProgress.done()
    const res = response.data

    // 如果是二进制文件流导出
    if (response.request.responseType === 'blob' || response.request.responseType === 'arraybuffer') {
      return response
    }

    // 统一处理后端数据结构 { code, message, data }
    if (res.code !== 200) {
      const errorMsg = businessErrorMap[res.code] || res.message || '系统开小差了，请稍后重试'

      // 401 未登录或 Token 过期
      if (res.code === 401) {
        ElMessageBox.confirm('登录状态已失效，请重新登录', '认证失效', {
          confirmButtonText: '去登录',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          localStorage.removeItem('petclinic_token')
          localStorage.removeItem('petclinic_user')
          window.location.href = '/login'
        }).catch(() => {})
      } else {
        ElMessage.error({
          message: errorMsg,
          duration: 3500
        })
      }

      return Promise.reject(new Error(errorMsg))
    }

    return res.data
  },
  (error) => {
    NProgress.done()
    console.error('[Response Error]', error)
    let message = '网络连接异常，请检查网络或后端服务'

    if (error.response) {
      const status = error.response.status
      const responseData = error.response.data

      // 若为 Vite 开发代理到后端 8080 的 ECONNREFUSED 错误（后端未启动或断连）
      const isProxyError = typeof responseData === 'string' && (responseData.includes('proxy error') || responseData.includes('ECONNREFUSED'))
      if (isProxyError) {
        message = '后端 API 服务 (localhost:8080) 不可达，请确认 Spring Boot 服务已启动'
        ElMessage.error({ message, duration: 4000 })
        return Promise.reject(error)
      }

      switch (status) {
        case 400:
          message = responseData?.message || '请求参数有误'
          break
        case 401:
          message = '登录身份已过期，请重新登录'
          localStorage.removeItem('petclinic_token')
          localStorage.removeItem('petclinic_user')
          if (window.location.pathname !== '/login') {
            window.location.href = '/login'
          }
          break
        case 403:
          message = '当前账号无权执行该操作'
          break
        case 404:
          message = '请求的资源不存在'
          break
        case 500:
          message = responseData?.message || '服务器内部错误'
          break
        default:
          message = `服务异常(${status})`
      }
    }

    ElMessage.error({
      message,
      duration: 3500
    })

    return Promise.reject(error)
  }
)

export default service
