import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { authStorage, simApi } from '../api/simcloud'
import router from '../router'

/* ===================== 0. Authentication & Role State ===================== */
const currentUser = ref(authStorage.getUser())
const hasToken = ref(Boolean(authStorage.getToken()))
const isAuthenticated = computed(() => hasToken.value && Boolean(currentUser.value))
const isAdmin = computed(() => currentUser.value?.role === 'ADMIN')

const loginForm = reactive({ username: '', password: '' })
const loggingIn = ref(false)

async function handleLogin() {
  if (!loginForm.username.trim() || !loginForm.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loggingIn.value = true
  try {
    const res = await simApi.login({
      username: loginForm.username.trim(),
      password: loginForm.password
    })
    authStorage.setSession(res)
    currentUser.value = authStorage.getUser()
    hasToken.value = true
    lastError.value = ''
    ElMessage.success(`欢迎回来，${res.displayName}`)
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message || '登录失败')
  } finally {
    loggingIn.value = false
  }
}

function handleLogout() {
  authStorage.clear()
  currentUser.value = null
  hasToken.value = false
  lastError.value = ''
  ElMessage.info('已退出登录')
}

function handleUnauthorized() {
  if (hasToken.value) {
    ElMessage.warning('登录状态已过期，请重新登录')
  }
  currentUser.value = null
  hasToken.value = false
}

/* ===================== 1. Routing Helpers ===================== */
export const ROUTE_MAP = {
  overview: '/overview',
  nodes: '/nodes',
  jobs: '/jobs',
  desktop: '/desktop',
  ai: '/ai',
  approvals: '/approvals'
}

export const navItems = [
  { key: 'overview', label: '总览' },
  { key: 'nodes', label: '集群节点' },
  { key: 'jobs', label: '仿真作业' },
  { key: 'desktop', label: '远程桌面' },
  { key: 'ai', label: '智能排障' },
  { key: 'approvals', label: '审批审计' }
]

export const workspaceMeta = {
  nodes: {
    title: '集群节点',
    desc: '查看计算与图形服务器负载、磁盘预警，并执行健康巡检与环境部署。'
  },
  jobs: {
    title: '仿真作业',
    desc: '按应用模板配置参数、预览启动脚本并提交求解任务，实时查看运行日志。'
  },
  desktop: {
    title: '远程桌面',
    desc: '为图形节点创建限时免插件浏览器桌面会话，支持会话续期与闲置回收。'
  },
  ai: {
    title: '智能排障',
    desc: '根据故障现象自动排查节点状态与作业日志，给出原因分析与修复建议。'
  },
  approvals: {
    title: '审批审计',
    desc: '复核智能排障生成的高风险修复单，并追溯所有部署与运维操作审计记录。'
  }
}

function navigateTo(tab) {
  if (!ROUTE_MAP[tab]) tab = 'overview'
  const targetPath = ROUTE_MAP[tab]
  if (router.currentRoute.value.path !== targetPath) {
    return router.push(targetPath)
  }
  return refreshAll()
}

/* ===================== 2. Core State & Derived Counts ===================== */
const overview = ref({})
const nodes = ref([])
const playbooks = ref([])
const apps = ref([])
const jobs = ref([])
const desktopSessions = ref([])
const approvals = ref([])

const refreshing = ref(false)
const lastRefreshedAt = ref(null)
const lastError = ref('')
const nowTick = ref(Date.now())
let tickTimer = null

const sysInfoDialogVisible = ref(false)
const expandedNodeId = ref(null)
const rawNodeJsonVisible = reactive({})
const expandedJobId = ref(null)
const expandedAuditId = ref(null)

const approvalFilter = ref('ALL')
const approvalFilterOptions = [
  { value: 'ALL', label: '全部' },
  { value: 'PENDING', label: '待审批' },
  { value: 'EXECUTED', label: '已执行' },
  { value: 'AUTO_APPROVED', label: '自动通过' },
  { value: 'REJECTED', label: '已驳回' }
]

const pendingApprovals = computed(() => approvals.value.filter((a) => a.status === 'PENDING'))
const pendingApprovalCount = computed(() => pendingApprovals.value.length)
const filteredApprovals = computed(() =>
  approvalFilter.value === 'ALL' ? approvals.value : approvals.value.filter((a) => a.status === approvalFilter.value)
)

const activeDesktopCount = computed(() => desktopSessions.value.filter((s) => s.status === 'ACTIVE').length)
const historyDesktopCount = computed(() => Math.max(0, desktopSessions.value.length - activeDesktopCount.value))

const alertNodes = computed(() =>
  nodes.value.filter((n) => n.status !== 'ONLINE' || (n.diskUsage || 0) >= 85)
)

const dataSourceInfo = computed(() => {
  if (nodes.value.length === 0) {
    return {
      label: '等待接入',
      pillClass: '',
      dotClass: 'neutral',
      hint: '尚未接入节点，可在「集群节点」中新增服务器'
    }
  }
  const mockCount = nodes.value.filter((n) => n.authMode === 'MOCK').length
  if (mockCount === nodes.value.length) {
    return {
      label: '演示数据',
      pillClass: 'warn',
      dotClass: 'warn',
      hint: '当前全部为模拟节点（演示环境），接入真实节点后自动切换为实时采集'
    }
  }
  if (mockCount === 0) {
    return {
      label: '实时采集',
      pillClass: 'ok',
      dotClass: 'ok',
      hint: '已连接真实节点，指标由服务器实时采集'
    }
  }
  return {
    label: '混合环境',
    pillClass: 'indigo',
    dotClass: 'indigo',
    hint: `含 ${nodes.value.length - mockCount} 台真实节点与 ${mockCount} 台演示节点`
  }
})

/* ===================== 3. Forms & Dialog State ===================== */
const inspecting = ref(false)
const lastBatchSummary = ref('')
const sessionSshKeyPath = ref('')
const hasPrivateKeyNodes = computed(() => nodes.value.some((n) => n.authMode === 'PRIVATE_KEY'))
const nodeDialogVisible = ref(false)
const newNodeEnableDesktop = ref(false)
const newNode = reactive({
  name: 'ubuntu-real-vm',
  host: '',
  sshPort: 22,
  sshUser: 'ubuntu',
  authMode: 'PRIVATE_KEY',
  nodeType: 'COMPUTE',
  osInfo: 'Ubuntu 26.04 LTS',
  desktopPort: 3389,
  desktopProtocol: 'RDP'
})

const deployDialogVisible = ref(false)
const deployTargetNode = ref(null)
const deployRunning = ref(false)
const deployForm = reactive({ playbookCode: 'CHECK_ENV_PREFLIGHT', dryRun: true, sshPassword: '', operator: 'admin' })
const deployResult = ref(null)

const selectedPlaybook = computed(() =>
  playbooks.value.find((p) => p.code === deployForm.playbookCode) || null
)

const selectedAppCode = ref('openfoam-cfd')
const appForm = ref(null)
const jobVersion = ref('')
const jobParams = reactive({})
const jobConsoleSupport = ref(false)
const scriptPreview = ref(null)

const logDrawerVisible = ref(false)
const currentLogJobName = ref('')
const logLines = ref([])

const desktopNodes = computed(() => nodes.value.filter((n) => n.desktopPort))
const desktopNodeId = ref(null)
const latestTicket = ref(null)

const diagnosing = ref(false)
const showDiagTrace = ref(false)
const diagForm = reactive({
  symptom: '求解器报错退出，提示许可证服务连接超时',
  nodeId: 1,
  jobId: null,
  proposeRemediation: true
})
const diagResult = ref(null)

const genForm = reactive({
  appName: 'CalculiX FEM',
  appCode: 'calculix-fem',
  category: 'FEM',
  schedulerType: 'SLURM',
  versions: ['2.21', '2.22'],
  installDir: '/opt/caeapps/calculix',
  requirement: '支持多核并行与版本隔离'
})
const genResult = ref(null)

/* ===================== 4. Time Formatting (Fixed Clock Skew / Zero-Minute Bug) ===================== */
function parseDate(val) {
  if (!val) return null
  if (val instanceof Date) return val
  const d = new Date(val)
  return Number.isNaN(d.getTime()) ? null : d
}

function pad2(n) {
  return String(n).padStart(2, '0')
}

function formatClockTime(val) {
  const d = parseDate(val)
  if (!d) return '-'
  return `${pad2(d.getHours())}:${pad2(d.getMinutes())}:${pad2(d.getSeconds())}`
}

function formatFullTime(val) {
  const d = parseDate(val)
  if (!d) return String(val || '-')
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())} ${formatClockTime(d)}`
}

function formatRelativeTime(val) {
  const d = parseDate(val)
  if (!d) return '-'
  const now = new Date(Math.max(nowTick.value, Date.now()))
  const diffSec = Math.round((now.getTime() - d.getTime()) / 1000)

  // Handle slight clock skew and recent refreshes cleanly
  if (Math.abs(diffSec) < 45) return '刚刚'

  if (diffSec < 0) {
    const absMin = Math.max(1, Math.ceil(Math.abs(diffSec) / 60))
    if (absMin < 60) return `${absMin} 分钟后`
    return formatFullTime(d)
  }

  if (diffSec < 3600) return `${Math.max(1, Math.floor(diffSec / 60))} 分钟前`

  const isSameDay =
    now.getFullYear() === d.getFullYear() &&
    now.getMonth() === d.getMonth() &&
    now.getDate() === d.getDate()
  if (isSameDay) return `今天 ${formatClockTime(d)}`

  return `${pad2(d.getMonth() + 1)}-${pad2(d.getDate())} ${pad2(d.getHours())}:${pad2(d.getMinutes())}`
}

function parseInspectReport(jsonStr) {
  if (!jsonStr) return null
  try {
    return JSON.parse(jsonStr)
  } catch {
    return null
  }
}

function getNodeDetail(node) {
  const r = parseInspectReport(node.lastInspectJson)
  const alerts = Array.isArray(r?.alerts) ? [...r.alerts] : []
  if (alerts.length === 0 && (node.diskUsage || 0) >= 85) {
    alerts.push(`系统磁盘占用已达 ${node.diskUsage}%，请及时清理以免影响远程桌面登录或作业写入。`)
  }
  let desktopStatus = '未配置桌面端口'
  if (node.desktopPort) {
    if (r) {
      if (r.desktopServiceActive && r.desktopPortReachable) {
        desktopStatus = `服务正常（端口 ${node.desktopPort} 可达）`
      } else if (r.desktopServiceActive) {
        desktopStatus = `服务已运行，但端口 ${node.desktopPort} 不可达`
      } else {
        desktopStatus = `服务未运行（端口 ${node.desktopPort}）`
      }
    } else {
      desktopStatus = `已配置端口 ${node.desktopPort}（待巡检确认）`
    }
  }

  return {
    durationText: r && typeof r.durationMs === 'number' ? `${r.durationMs} ms` : '-',
    gpu: r?.gpuSummary || node.gpuSummary || '仅 CPU（无独立显卡）',
    desktopStatus,
    alerts
  }
}

function formatJsonPretty(raw) {
  if (!raw) return '// 暂无巡检报文，点击「立即巡检」获取最新采集结果'
  try {
    return JSON.stringify(JSON.parse(raw), null, 2)
  } catch {
    return raw
  }
}

/* ===================== 5. Human-Friendly Labels & Tag Classes ===================== */
function nodeTypeShort(t) {
  return t === 'DESKTOP' ? '桌面' : t === 'LICENSE' ? '许可' : '计算'
}
function nodeStatusText(s) {
  return s === 'ONLINE' ? '在线' : s === 'DEGRADED' ? '告警' : '离线'
}
function nodeStatusClass(s) {
  return s === 'ONLINE' ? 'ok' : s === 'DEGRADED' ? 'ruby' : 'warn'
}
function authModeText(m) {
  return m === 'MOCK' ? '模拟节点' : m === 'PASSWORD' ? '密码连接' : '密钥连接'
}
function riskLabel(r) {
  const map = { LOW: '低风险', MEDIUM: '中风险', HIGH: '高风险', CRITICAL: '极高风险' }
  return map[r] || r
}
function riskShort(r) {
  const map = { LOW: '低', MEDIUM: '中', HIGH: '高', CRITICAL: '危' }
  return map[r] || '中'
}
function riskClass(r) {
  return (r || 'low').toLowerCase()
}
function jobStatusText(s) {
  const map = {
    PENDING: '排队中',
    SUBMITTED: '已提交',
    RUNNING: '运行中',
    SUCCEEDED: '已完成',
    FAILED: '失败',
    CANCELLED: '已取消'
  }
  return map[s] || s
}
function jobStatusClass(s) {
  return s === 'SUCCEEDED' ? 'ok' : s === 'FAILED' ? 'ruby' : s === 'CANCELLED' ? 'warn' : 'indigo'
}
function sessionStatusText(s) {
  return s === 'ACTIVE' ? '连接中' : s === 'EXPIRED' ? '已过期' : '已回收'
}
function approvalStatusText(s) {
  const map = {
    PENDING: '待审批',
    EXECUTED: '已执行',
    AUTO_APPROVED: '自动通过',
    REJECTED: '已驳回',
    BLOCKED: '已拦截'
  }
  return map[s] || s
}
function approvalStatusClass(s) {
  return s === 'PENDING' ? 'warn' : s === 'EXECUTED' || s === 'AUTO_APPROVED' ? 'ok' : 'ruby'
}
function actionSourceText(src) {
  const map = { AI_AGENT: '智能排障建议', HUMAN: '手动操作', MANUAL: '手动操作', PLAYBOOK: '部署剧本', MCP: '诊断工具' }
  return map[src] || src
}
function diagProviderText(mode) {
  return mode === 'DEEPSEEK' ? '在线大模型分析' : '本地规则与知识库分析'
}

/* ===================== 6. Actions & API Calls ===================== */
function toggleExpandNode(id) {
  expandedNodeId.value = expandedNodeId.value === id ? null : id
}
function toggleNodeRaw(id) {
  rawNodeJsonVisible[id] = !rawNodeJsonVisible[id]
}
function toggleExpandJob(id) {
  expandedJobId.value = expandedJobId.value === id ? null : id
}
function toggleExpandAudit(id) {
  expandedAuditId.value = expandedAuditId.value === id ? null : id
}

async function refreshAll() {
  if (!isAuthenticated.value) return
  refreshing.value = true
  try {
    const [ov, ns, pbs, appList, jobList, sessList, auditList] = await Promise.all([
      simApi.getOverview(),
      simApi.listNodes(),
      simApi.listPlaybooks(),
      simApi.listApps(),
      simApi.listJobs(),
      simApi.listDesktopSessions(),
      simApi.listApprovals()
    ])
    overview.value = ov
    nodes.value = ns
    playbooks.value = pbs
    apps.value = appList
    jobs.value = jobList
    desktopSessions.value = sessList
    approvals.value = auditList

    const now = Date.now()
    nowTick.value = now
    lastRefreshedAt.value = new Date(now)
    lastError.value = ''

    if (!desktopNodeId.value && desktopNodes.value.length > 0) {
      desktopNodeId.value = desktopNodes.value[0].id
    }
    if (apps.value.length > 0 && !appForm.value) {
      selectedAppCode.value = apps.value[0].appCode
      await loadAppForm(selectedAppCode.value)
    }
  } catch (e) {
    lastError.value = e.message || '无法连接后端服务，请确认 8080 端口服务已启动'
  } finally {
    refreshing.value = false
  }
}

async function handleInspectAll() {
  inspecting.value = true
  try {
    const creds = {}
    if (sessionSshKeyPath.value.trim()) {
      nodes.value
        .filter((n) => n.authMode === 'PRIVATE_KEY')
        .forEach((n) => {
          creds[n.id] = sessionSshKeyPath.value.trim()
        })
    }
    const res = await simApi.inspectAll(creds)
    lastBatchSummary.value = `已完成 ${res.totalNodes} 台节点巡检（耗时 ${res.totalDurationMs} ms，在线 ${res.onlineCount} 台，告警 ${res.degradedCount} 台）`
    ElMessage.success('全部节点巡检完成')
    await refreshAll()
  } catch (e) {
    lastError.value = `全集群巡检失败：${e.message}`
    ElMessage.error(e.message)
  } finally {
    inspecting.value = false
  }
}

async function handleSingleInspect(row) {
  try {
    const cred = row.authMode === 'PRIVATE_KEY' ? sessionSshKeyPath.value.trim() : ''
    const r = await simApi.inspectNode(row.id, cred || undefined)
    ElMessage.success(`节点 ${r.nodeName} 巡检完成：${nodeStatusText(r.status)}（磁盘 ${r.diskUsage}%）`)
    await refreshAll()
  } catch (e) {
    lastError.value = `节点 ${row.name} 巡检失败：${e.message}`
    ElMessage.error(e.message)
  }
}

async function handleCreateNode() {
  try {
    const payload = {
      ...newNode,
      desktopPort: newNodeEnableDesktop.value ? newNode.desktopPort : null,
      desktopProtocol: newNodeEnableDesktop.value ? newNode.desktopProtocol : null
    }
    await simApi.createNode(payload)
    ElMessage.success('节点已添加')
    nodeDialogVisible.value = false
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleDeleteNode(row) {
  try {
    await ElMessageBox.confirm(
      `确定移除节点「${row.name}」（${row.host}）？此操作仅从控制台移除纳管记录，不会影响远端服务器。`,
      '确认删除节点',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    await simApi.deleteNode(row.id)
    if (expandedNodeId.value === row.id) expandedNodeId.value = null
    ElMessage.success(`节点 ${row.name} 已移除`)
    await refreshAll()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') {
      ElMessage.error(e.message || '删除节点失败')
    }
  }
}

function openDeployDialog(row) {
  deployTargetNode.value = row
  deployForm.dryRun = true
  deployForm.sshPassword = row.authMode === 'PRIVATE_KEY' ? sessionSshKeyPath.value.trim() : ''
  deployResult.value = null
  deployDialogVisible.value = true
}

function openDeployDialogWithPlaybook(row, playbookCode) {
  deployForm.playbookCode = playbookCode
  openDeployDialog(row)
}

async function handleRunDeploy() {
  const isHighRiskLive =
    !deployForm.dryRun &&
    (selectedPlaybook.value?.riskLevel === 'HIGH' || selectedPlaybook.value?.riskLevel === 'CRITICAL')

  if (isHighRiskLive) {
    try {
      await ElMessageBox.confirm(
        `确定在节点「${deployTargetNode.value?.name}」上直接执行高风险剧本「${selectedPlaybook.value?.name}」？执行完成后将自动写入操作审计。`,
        '确认执行高风险部署',
        {
          confirmButtonText: '确认执行部署',
          cancelButtonText: '先取消',
          type: 'warning'
        }
      )
    } catch {
      return
    }
  }

  deployRunning.value = true
  try {
    deployResult.value = await simApi.deployPlaybook(deployTargetNode.value.id, { ...deployForm })
    ElMessage.success(deployForm.dryRun ? '变更预览已生成（未改动节点）' : '剧本部署已执行并写入审计')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    deployRunning.value = false
  }
}

async function loadAppForm(appCode) {
  try {
    const form = await simApi.getAppForm(appCode)
    appForm.value = form
    jobVersion.value = form.versions?.[0] || ''
    Object.keys(jobParams).forEach((k) => delete jobParams[k])
    ;(form.parameters || []).forEach((p) => {
      jobParams[p.id] = p.defaultValue || ''
    })
    scriptPreview.value = null
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handlePreviewScript() {
  try {
    scriptPreview.value = await simApi.previewScript({
      appCode: selectedAppCode.value,
      appVersion: jobVersion.value,
      consoleSupport: jobConsoleSupport.value,
      params: { ...jobParams }
    })
    ElMessage.success('参数校验通过，启动脚本预览已生成')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleSubmitJob() {
  try {
    await simApi.submitJob({
      appCode: selectedAppCode.value,
      appVersion: jobVersion.value,
      consoleSupport: jobConsoleSupport.value,
      submittedBy: currentUser.value?.username || 'admin',
      params: { ...jobParams }
    })
    ElMessage.success('仿真作业已提交')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleSyncJob(id) {
  await simApi.syncJob(id)
  await refreshAll()
}

async function handleCancelJob(id) {
  try {
    await simApi.cancelJob(id)
    ElMessage.success('作业已取消')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function openLogStream(job) {
  currentLogJobName.value = `${job.jobName} (#${job.id})`
  logLines.value = ['正在连接实时日志流...']
  logDrawerVisible.value = true
  const token = authStorage.getToken()
  const streamUrl = `/api/v1/jobs/${job.id}/logs/stream` + (token ? `?token=${encodeURIComponent(token)}` : '')
  const es = new EventSource(streamUrl)
  es.addEventListener('log', (evt) => {
    logLines.value.push(evt.data)
  })
  es.addEventListener('done', () => {
    logLines.value.push('--- 日志传输完成 ---')
    es.close()
  })
  es.onerror = () => {
    es.close()
  }
}

async function handleIssueDesktop() {
  if (!desktopNodeId.value) {
    ElMessage.warning('请先选择一个图形节点')
    return
  }
  try {
    latestTicket.value = await simApi.issueDesktopSession({
      nodeId: desktopNodeId.value,
      protocol: 'RDP',
      ownerUser: currentUser.value?.username || 'admin',
      ttlMinutes: 60
    })
    ElMessage.success('远程桌面会话已创建')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleHeartbeat(sessionKey) {
  await simApi.heartbeatDesktopSession(sessionKey)
  ElMessage.success('会话已续期')
  await refreshAll()
}

async function handleRevoke(sessionKey) {
  await simApi.revokeDesktopSession(sessionKey)
  ElMessage.success('会话已结束并回收')
  await refreshAll()
}

async function handleReapSessions() {
  const res = await simApi.reapExpiredSessions()
  ElMessage.info(`本次共清理 ${res.reapedCount} 个过期会话`)
  await refreshAll()
}

async function handleDiagnose() {
  diagnosing.value = true
  showDiagTrace.value = false
  try {
    diagResult.value = await simApi.diagnose({ ...diagForm })
    ElMessage.success('故障诊断完成')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    diagnosing.value = false
  }
}

async function handleGenerateTemplate() {
  try {
    genResult.value = await simApi.generateTemplate({ ...genForm })
    ElMessage.success('应用模板已生成并通过校验')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleSaveGeneratedTemplate() {
  try {
    await simApi.saveAppTemplate({
      appCode: genResult.value.appCode,
      appName: genResult.value.appName,
      category: genResult.value.category,
      schedulerType: genResult.value.schedulerType,
      schemaYaml: genResult.value.schemaYaml,
      scriptTemplate: genResult.value.scriptTemplate,
      enabled: true
    })
    ElMessage.success('新应用模板已保存并启用')
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleApprove(id) {
  try {
    await simApi.approveAudit(id, currentUser.value?.username || 'admin')
    ElMessage.success(`审批单 #${id} 已批准并执行`)
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleReject(id) {
  try {
    await simApi.rejectAudit(id, currentUser.value?.username || 'admin', '人工复核驳回')
    ElMessage.warning(`审批单 #${id} 已驳回`)
    await refreshAll()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function initSession() {
  if (!authStorage.getToken()) return Promise.resolve()
  return simApi
    .getMe()
    .then((me) => {
      authStorage.setUser(me)
      currentUser.value = me
      hasToken.value = true
      return refreshAll()
    })
    .catch(() => {
      authStorage.clear()
      currentUser.value = null
      hasToken.value = false
    })
}

function startClock() {
  stopClock()
  tickTimer = window.setInterval(() => {
    nowTick.value = Date.now()
  }, 30000)
}

function stopClock() {
  if (tickTimer) {
    window.clearInterval(tickTimer)
    tickTimer = null
  }
}

const ops = {
  currentUser, hasToken, isAuthenticated, isAdmin, loginForm, loggingIn,
  handleLogin, handleLogout, handleUnauthorized,
  ROUTE_MAP, navItems, workspaceMeta, navigateTo,
  overview, nodes, playbooks, apps, jobs, desktopSessions, approvals,
  refreshing, lastRefreshedAt, lastError, nowTick,
  sysInfoDialogVisible, expandedNodeId, rawNodeJsonVisible, expandedJobId, expandedAuditId,
  approvalFilter, approvalFilterOptions, pendingApprovals, pendingApprovalCount, filteredApprovals,
  activeDesktopCount, historyDesktopCount, alertNodes, dataSourceInfo,
  inspecting, lastBatchSummary, sessionSshKeyPath, hasPrivateKeyNodes,
  nodeDialogVisible, newNodeEnableDesktop, newNode,
  deployDialogVisible, deployTargetNode, deployRunning, deployForm, deployResult, selectedPlaybook,
  selectedAppCode, appForm, jobVersion, jobParams, jobConsoleSupport, scriptPreview,
  logDrawerVisible, currentLogJobName, logLines,
  desktopNodes, desktopNodeId, latestTicket,
  diagnosing, showDiagTrace, diagForm, diagResult, genForm, genResult,
  parseDate, pad2, formatClockTime, formatFullTime, formatRelativeTime,
  parseInspectReport, getNodeDetail, formatJsonPretty,
  nodeTypeShort, nodeStatusText, nodeStatusClass, authModeText,
  riskLabel, riskShort, riskClass, jobStatusText, jobStatusClass,
  sessionStatusText, approvalStatusText, approvalStatusClass,
  actionSourceText, diagProviderText,
  toggleExpandNode, toggleNodeRaw, toggleExpandJob, toggleExpandAudit,
  refreshAll, handleInspectAll, handleSingleInspect, handleCreateNode, handleDeleteNode,
  openDeployDialog, openDeployDialogWithPlaybook, handleRunDeploy,
  loadAppForm, handlePreviewScript, handleSubmitJob, handleSyncJob, handleCancelJob, openLogStream,
  handleIssueDesktop, handleHeartbeat, handleRevoke, handleReapSessions,
  handleDiagnose, handleGenerateTemplate, handleSaveGeneratedTemplate,
  handleApprove, handleReject,
  initSession, startClock, stopClock
}

export function useOps() {
  return ops
}

