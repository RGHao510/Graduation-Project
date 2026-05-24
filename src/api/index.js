import axios from 'axios'
import { getToken, logout } from '@/utils/auth'

// 创建axios实例
const api = axios.create({
  baseURL: '/api',
  timeout: 600000 // 增加到600秒，AI API调用可能需要较长时间
})

// 请求拦截器
api.interceptors.request.use(
  config => {
    const token = getToken()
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
api.interceptors.response.use(
  response => {
    return response.data
  },
  error => {
    if (error?.response?.status === 401) {
      logout()
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  }
)

// 规则提取相关接口
export const ruleApi = {
  // 提取规则
  // 注意：不要手动设置 Content-Type，否则 FormData 的 boundary 可能丢失
  extract: (data) => api.post('/rule/extract', data),
  // 获取规则列表
  list: (params) => api.get('/rule/list', { params }),
  // 获取检测领域（来源：已启用规则分类）
  detectFields: () => api.get('/rule/detect-fields'),
  // 新增规则
  add: (data) => api.post('/rule/add', data),
  // 编辑规则
  update: (data) => api.put('/rule/update', data),
  // 删除规则
  delete: (id) => api.delete(`/rule/delete/${id}`),
  // 更新规则状态
  updateStatus: (id, status) => api.put(`/rule/status/${id}`, null, { params: { status } })
}

// 合规检测相关接口
export const detectApi = {
  // 检测合规性
  // 注意：不要手动设置 Content-Type，否则 FormData 的 boundary 可能丢失
  check: (data) => api.post('/detect/check', data),
  // 获取检测记录
  list: (params) => api.get('/detect/list', { params }),
  // 获取检测详情
  detail: (id) => api.get(`/detect/detail/${id}`),
  // 导出检测报告
  export: (id) => api.get(`/detect/export/${id}`, { responseType: 'blob' }),
  // 导出记录（Excel）
  exportRecords: (ids) => api.post('/detect/export-records', { ids }, { responseType: 'blob' }),
  // 删除检测记录
  deleteRecord: (id) => api.delete(`/detect/delete/${id}`),
  // 批量删除检测记录
  deleteRecordsBatch: (ids) => api.post('/detect/delete/batch', { ids })
}

// 用户相关接口
export const userApi = {
  captcha: () => api.get('/user/captcha'),
  login: (data) => api.post('/user/login', data),
  register: (data) => api.post('/user/register', data),
  // 获取用户信息
  info: () => api.get('/user/info'),
  // 更新用户信息
  update: (data) => api.put('/user/update', data),
  // 修改密码
  changePassword: (data) => api.put('/user/password', data),

  // 管理员用户管理
  adminListUsers: () => api.get('/user/admin/users'),
  adminCreateUser: (data) => api.post('/user/admin/users', data),
  adminUpdateUser: (id, data) => api.put(`/user/admin/users/${id}`, data),
  adminDeleteUser: (id) => api.delete(`/user/admin/users/${id}`),

  // 用户企业绑定（合规检测企业下拉）
  listEnterpriseBindings: (params) => api.get('/user/enterprise-bindings', { params }),
  addEnterpriseBinding: (data) => api.post('/user/enterprise-bindings', data),
  updateEnterpriseBinding: (id, data) => api.put(`/user/enterprise-bindings/${id}`, data),
  deleteEnterpriseBinding: (id) => api.delete(`/user/enterprise-bindings/${id}`)
}

export default api