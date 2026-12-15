/**
 * utils/request.js
 * 统一网络请求封装 (uni.request)
 * - 支持 BaseURL 与 Header Token 拦截
 * - 统一统一错误处理与业务状态码解析 (1001号源不足, 1002预约冲突, 1003爽约限制, 1004病历已冻结)
 * - 全局 Loading 防重
 */

export const BASE_URL = import.meta.env.VITE_API_BASE_URL || (typeof window !== 'undefined' ? '/api/v1' : 'http://localhost:8080/api/v1')

let activeLoadingCount = 0

function showLoading(title = '加载中...') {
  if (activeLoadingCount === 0) {
    uni.showLoading({ title, mask: true })
  }
  activeLoadingCount++
}

function hideLoading() {
  if (activeLoadingCount > 0) {
    activeLoadingCount--
    if (activeLoadingCount === 0) {
      uni.hideLoading()
    }
  }
}

/**
 * 核心请求函数
 * @param {Object} options 请求配置
 * @returns {Promise}
 */
export function request(options = {}) {
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('petclinic_token')

    // 构建完整 URL
    let url = options.url || ''
    if (!url.startsWith('http://') && !url.startsWith('https://')) {
      url = BASE_URL + (url.startsWith('/') ? '' : '/') + url
    }

    // 处理 GET 请求 query params
    if (options.params) {
      const queryArr = []
      Object.keys(options.params).forEach(key => {
        const val = options.params[key]
        if (val !== undefined && val !== null) {
          queryArr.push(`${encodeURIComponent(key)}=${encodeURIComponent(val)}`)
        }
      })
      if (queryArr.length > 0) {
        url += (url.includes('?') ? '&' : '?') + queryArr.join('&')
      }
    }

    // 设置请求头
    const header = {
      'Content-Type': 'application/json;charset=UTF-8',
      ...options.header
    }
    if (token) {
      header['Authorization'] = `Bearer ${token}`
    }

    // 是否展示 loading (默认展示，除非显式设置 false)
    const needLoading = options.showLoading !== false
    if (needLoading) {
      showLoading(options.loadingText)
    }

    uni.request({
      url,
      method: (options.method || 'GET').toUpperCase(),
      data: options.data || {},
      header,
      timeout: options.timeout || 10000,
      success: (res) => {
        const { statusCode, data } = res

        if (statusCode === 200) {
          // 业务响应体规范: { code, message, data }
          if (data && data.code === 200) {
            resolve(data.data !== undefined ? data.data : data)
          } else if (data && data.code === 401) {
            // 401: 未认证 / Token 过期
            handleUnauthorized()
            reject(new Error(data.message || '未认证或登录已失效'))
          } else {
            // 业务异常提示 (如 1001, 1002, 1003, 1004)
            const errMsg = (data && data.message) || '业务请求失败'
            if (!options.silent) {
              uni.showToast({
                title: errMsg,
                icon: 'none',
                duration: 2500
              })
            }
            reject(data || new Error(errMsg))
          }
        } else if (statusCode === 401) {
          handleUnauthorized()
          reject(new Error('未认证或登录已过期'))
        } else if (statusCode === 403) {
          uni.showToast({ title: '无权操作该资源', icon: 'none' })
          reject(new Error('无权访问'))
        } else if (statusCode === 404) {
          uni.showToast({ title: '请求资源不存在 (404)', icon: 'none' })
          reject(new Error('资源不存在'))
        } else if (statusCode >= 500) {
          uni.showToast({ title: '服务器开小差了，请稍后再试', icon: 'none' })
          reject(new Error('服务器内部错误'))
        } else {
          uni.showToast({ title: `网络请求失败 (${statusCode})`, icon: 'none' })
          reject(new Error(`HTTP ${statusCode}`))
        }
      },
      fail: (err) => {
        console.error('[Request Fail]', url, err)
        if (!options.silent) {
          uni.showToast({
            title: '网络连接异常，请检查网络或后端服务',
            icon: 'none',
            duration: 2500
          })
        }
        reject(err)
      },
      complete: () => {
        if (needLoading) {
          hideLoading()
        }
      }
    })
  })
}

/**
 * 401 处理：清除本地凭据并去重引导登录（防止并发请求重复弹 toast 与跳转）
 */
let isHandling401 = false

function handleUnauthorized() {
  uni.removeStorageSync('petclinic_token')
  uni.removeStorageSync('petclinic_user')

  if (typeof window !== 'undefined' && window.location?.hash?.includes('/pages/login/login')) {
    return
  }
  if (isHandling401) {
    return
  }
  isHandling401 = true
  uni.showToast({
    title: '登录状态已失效，请重新登录',
    icon: 'none',
    duration: 1800
  })
  setTimeout(() => {
    isHandling401 = false
    uni.reLaunch({
      url: '/pages/login/login'
    })
  }, 600)
}

// 便捷请求方法导出
export default {
  get: (url, params, options = {}) => request({ url, method: 'GET', params, ...options }),
  post: (url, data, options = {}) => request({ url, method: 'POST', data, ...options }),
  put: (url, data, options = {}) => request({ url, method: 'PUT', data, ...options }),
  delete: (url, params, options = {}) => request({ url, method: 'DELETE', params, ...options })
}
