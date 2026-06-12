import axios from 'axios'
import { ElMessage } from 'element-plus'
import i18n from '../locales'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = 'Bearer ' + token
  const locale = localStorage.getItem('locale') || 'zh-CN'
  config.headers['Accept-Language'] = locale
  return config
})

http.interceptors.response.use(
  response => {
    if (response.config.responseType === 'blob') return response
    const data = response.data
    if (data && typeof data === 'object' && 'code' in data) {
      if (data.code === 200) return data
      const t = i18n.global.t
      const msg = data.errorCode
        ? t(`error.${data.errorCode}`, data.message)
        : data.message || t('error.REQUEST_FAILED')
      ElMessage.error(msg)
      return Promise.reject(data)
    }
    return data
  },
  error => {
    const t = i18n.global.t
    const status = error?.response?.status
    const errorCode = error?.response?.data?.errorCode
    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      ElMessage.error(t('error.LOGIN_EXPIRED'))
      setTimeout(() => { window.location.href = '/login' }, 600)
    } else {
      const msg = errorCode ? t(`error.${errorCode}`) : t('error.NETWORK_ERROR')
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export default http
