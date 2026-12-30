import axios from 'axios'

const TOKEN_KEY = 'simcloud_auth_token'
const USER_KEY = 'simcloud_auth_user'

export const authStorage = {
  getToken: () => localStorage.getItem(TOKEN_KEY) || '',
  getUser: () => {
    try {
      const raw = localStorage.getItem(USER_KEY)
      return raw ? JSON.parse(raw) : null
    } catch {
      return null
    }
  },
  setSession: (loginResp) => {
    localStorage.setItem(TOKEN_KEY, loginResp.token)
    localStorage.setItem(
      USER_KEY,
      JSON.stringify({
        userId: loginResp.userId,
        username: loginResp.username,
        displayName: loginResp.displayName,
        role: loginResp.role
      })
    )
  },
  setUser: (user) => {
    localStorage.setItem(USER_KEY, JSON.stringify(user))
  },
  clear: () => {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }
}

export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 30000
})

http.interceptors.request.use((config) => {
  const token = authStorage.getToken()
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (resp) => {
    const body = resp.data
    if (body && typeof body.code === 'number' && body.code !== 0) {
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body?.data ?? body
  },
  (err) => {
    const status = err?.response?.status
    const url = err?.config?.url || ''
    if (status === 401 && !url.includes('/auth/login')) {
      authStorage.clear()
      window.dispatchEvent(new CustomEvent('simcloud:unauthorized'))
    }
    const msg =
      err?.response?.data?.message ||
      (status === 403 ? '权限不足：当前角色无权执行此操作' : err.message || '网络请求异常')
    return Promise.reject(new Error(msg))
  }
)

export const simApi = {
  // 认证与角色
  login: (data) => http.post('/auth/login', data),
  getMe: () => http.get('/auth/me'),
  listUsers: () => http.get('/auth/users'),

  // 系统概览
  getOverview: () => http.get('/system/overview'),

  // 节点巡检与部署
  listNodes: () => http.get('/nodes'),
  createNode: (data) => http.post('/nodes', data),
  deleteNode: (id) => http.delete(`/nodes/${id}`),
  inspectAll: (nodeCredentials = {}) => http.post('/nodes/inspect-all', nodeCredentials),
  inspectNode: (id, sshCredential) =>
    http.post(`/nodes/${id}/inspect`, null, {
      headers: sshCredential ? { 'X-SSH-Credential': sshCredential } : {}
    }),
  listPlaybooks: () => http.get('/nodes/playbooks'),
  deployPlaybook: (id, data) => http.post(`/nodes/${id}/deploy`, data),

  // CAE 应用模板与仿真作业
  listApps: () => http.get('/apps'),
  getAppForm: (appCode) => http.get(`/apps/${appCode}/form`),
  saveAppTemplate: (data) => http.post('/apps', data),
  previewScript: (data) => http.post('/apps/preview', data),
  listJobs: () => http.get('/jobs'),
  submitJob: (data) => http.post('/jobs', data),
  syncJob: (id) => http.post(`/jobs/${id}/sync`),
  cancelJob: (id) => http.post(`/jobs/${id}/cancel`),
  getJobLogs: (id) => http.get(`/jobs/${id}/logs`),

  // 远程桌面会话 (Guacamole)
  listDesktopSessions: () => http.get('/desktops/sessions'),
  issueDesktopSession: (data) => http.post('/desktops/sessions', data),
  heartbeatDesktopSession: (sessionKey) => http.post(`/desktops/sessions/${sessionKey}/heartbeat`),
  revokeDesktopSession: (sessionKey) => http.post(`/desktops/sessions/${sessionKey}/revoke`),
  reapExpiredSessions: () => http.post('/desktops/sessions/reap'),

  // AI 排障、SOP 知识库与高危审批
  listSops: () => http.get('/sops'),
  searchSops: (q) => http.get('/sops/search', { params: { q } }),
  diagnose: (data) => http.post('/ai/diagnose', data),
  generateTemplate: (data) => http.post('/ai/templates/generate', data),
  listApprovals: (status) => http.get('/approvals', { params: status ? { status } : {} }),
  approveAudit: (id, reviewer = 'admin') => http.post(`/approvals/${id}/approve`, null, { params: { reviewer } }),
  rejectAudit: (id, reviewer = 'admin', comment = '人工驳回') =>
    http.post(`/approvals/${id}/reject`, null, { params: { reviewer, comment } })
}
