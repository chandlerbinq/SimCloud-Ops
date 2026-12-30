<template>
      <section class="st-workspace">
        <div class="st-container">
          <div class="st-section">
            <div class="st-grid-2">
              <div class="st-card">
                <div class="st-card-head">
                  <h2 class="st-card-title">配置作业参数</h2>
                  <span v-if="appForm" class="st-meta-tag">{{ appForm.schedulerType }}</span>
                </div>
                <el-form label-position="top">
                  <div class="st-grid-2" style="gap: 12px">
                    <el-form-item label="应用模板">
                      <el-select v-model="selectedAppCode" style="width: 100%" @change="loadAppForm">
                        <el-option v-for="app in apps" :key="app.appCode" :label="app.appName" :value="app.appCode" />
                      </el-select>
                    </el-form-item>
                    <el-form-item v-if="appForm" label="软件版本">
                      <el-select v-model="jobVersion" style="width: 100%">
                        <el-option v-for="v in appForm.versions" :key="v" :label="v" :value="v" />
                      </el-select>
                    </el-form-item>
                  </div>
                  <div v-if="appForm" class="st-grid-2" style="gap: 12px">
                    <el-form-item
                      v-for="p in appForm.parameters"
                      :key="p.id"
                      :label="p.label"
                      :required="p.required"
                      style="margin-bottom: 12px"
                    >
                      <el-select v-if="p.type === 'select'" v-model="jobParams[p.id]" style="width: 100%">
                        <el-option v-for="opt in p.options" :key="opt" :label="opt" :value="opt" />
                      </el-select>
                      <el-input v-else v-model="jobParams[p.id]" :placeholder="p.helpText || p.defaultValue" />
                    </el-form-item>
                  </div>
                  <el-form-item label="运行方式" style="margin-bottom: 0">
                    <el-switch v-model="jobConsoleSupport" active-text="图形交互模式" inactive-text="后台批处理" />
                  </el-form-item>
                </el-form>
              </div>

              <div class="st-card">
                <div class="st-card-head">
                  <h2 class="st-card-title">启动脚本预览</h2>
                  <span v-if="scriptPreview" class="st-status-pill ok"><span class="st-dot ok"></span>校验通过</span>
                </div>
                <div v-if="scriptPreview" class="st-mono" style="font-size: 12px; color: var(--st-ink-mute); margin-bottom: 10px">
                  提交命令：{{ scriptPreview.schedulerCommandPreview }}
                </div>
                <pre class="st-code" style="min-height: 235px">{{ scriptPreview ? scriptPreview.renderedScript : '# 点击右上角「预览启动脚本」\n# 系统将检查核数与参数合法性，并生成本次求解将要执行的启动脚本。' }}</pre>
              </div>
            </div>
          </div>

          <div class="st-section">
            <div class="st-sec-head">
              <div>
                <h2 class="st-sec-title">已提交作业（{{ jobs.length }}）</h2>
                <p class="st-sec-sub">点击作业行可展开实际提交脚本，支持实时查看求解日志</p>
              </div>
            </div>
            <div class="st-list-card">
              <div v-if="jobs.length === 0" style="padding: 36px; text-align: center; color: var(--st-ink-mute)">
                暂无作业记录，请配置参数后点击右上角「提交作业」。
              </div>
              <template v-for="job in jobs" :key="job.id">
                <div class="st-row clickable" @click="toggleExpandJob(job.id)">
                  <div class="st-row-left">
                    <div class="st-icon-badge" :class="job.status === 'SUCCEEDED' ? 'emerald' : job.status === 'FAILED' ? 'ruby' : ''">
                      #{{ job.id }}
                    </div>
                    <div>
                      <div style="font-weight: 600; display: flex; align-items: center; gap: 8px; flex-wrap: wrap">
                        <span>{{ job.jobName }}</span>
                        <span class="st-status-pill" :class="jobStatusClass(job.status)">
                          <span class="st-dot" :class="jobStatusClass(job.status)"></span>
                          {{ jobStatusText(job.status) }}
                        </span>
                        <span class="st-meta-tag st-tnum">{{ job.memArch }} · {{ job.ncpu }} 核</span>
                      </div>
                      <div class="st-row-sub st-tnum">
                        {{ job.appCode }} {{ job.appVersion }} · 队列：{{ job.queueName }} · 提交人：{{ job.submittedBy || '-' }} · 调度号：{{ job.externalJobId || '-' }}
                      </div>
                    </div>
                  </div>
                  <div style="display: flex; gap: 8px; flex-shrink: 0" @click.stop>
                    <button class="st-link" @click="handleSyncJob(job.id)">同步状态</button>
                    <button class="st-link" @click="openLogStream(job)">实时日志</button>
                    <button
                      class="st-link danger"
                      :disabled="['SUCCEEDED', 'FAILED', 'CANCELLED'].includes(job.status) || (!isAdmin && job.submittedBy !== currentUser?.username)"
                      @click="handleCancelJob(job.id)"
                    >
                      取消
                    </button>
                  </div>
                </div>
                <div v-if="expandedJobId === job.id" class="st-detail-panel">
                  <div style="font-size: 12.5px; color: var(--st-ink-mute); margin-bottom: 8px">作业启动脚本</div>
                  <pre class="st-code">{{ job.renderedScript }}</pre>
                </div>
              </template>
            </div>
          </div>
        </div>
      </section>
</template>

<script setup>
import { useOps } from '../stores/ops'

const {
  ROUTE_MAP, navItems, workspaceMeta,
  currentUser,
  hasToken,
  isAuthenticated,
  isAdmin,
  loginForm,
  loggingIn,
  handleLogin,
  handleLogout,
  handleUnauthorized,
  navigateTo,
  overview,
  nodes,
  playbooks,
  apps,
  jobs,
  desktopSessions,
  approvals,
  refreshing,
  lastRefreshedAt,
  lastError,
  nowTick,
  sysInfoDialogVisible,
  expandedNodeId,
  rawNodeJsonVisible,
  expandedJobId,
  expandedAuditId,
  approvalFilter,
  approvalFilterOptions,
  pendingApprovals,
  pendingApprovalCount,
  filteredApprovals,
  activeDesktopCount,
  historyDesktopCount,
  alertNodes,
  dataSourceInfo,
  inspecting,
  lastBatchSummary,
  sessionSshKeyPath,
  hasPrivateKeyNodes,
  nodeDialogVisible,
  newNodeEnableDesktop,
  newNode,
  deployDialogVisible,
  deployTargetNode,
  deployRunning,
  deployForm,
  deployResult,
  selectedPlaybook,
  selectedAppCode,
  appForm,
  jobVersion,
  jobParams,
  jobConsoleSupport,
  scriptPreview,
  logDrawerVisible,
  currentLogJobName,
  logLines,
  desktopNodes,
  desktopNodeId,
  latestTicket,
  diagnosing,
  showDiagTrace,
  diagForm,
  diagResult,
  genForm,
  genResult,
  parseDate,
  pad2,
  formatClockTime,
  formatFullTime,
  formatRelativeTime,
  parseInspectReport,
  getNodeDetail,
  formatJsonPretty,
  nodeTypeShort,
  nodeStatusText,
  nodeStatusClass,
  authModeText,
  riskLabel,
  riskShort,
  riskClass,
  jobStatusText,
  jobStatusClass,
  sessionStatusText,
  approvalStatusText,
  approvalStatusClass,
  actionSourceText,
  diagProviderText,
  toggleExpandNode,
  toggleNodeRaw,
  toggleExpandJob,
  toggleExpandAudit,
  refreshAll,
  handleInspectAll,
  handleSingleInspect,
  handleCreateNode,
  handleDeleteNode,
  openDeployDialog,
  openDeployDialogWithPlaybook,
  handleRunDeploy,
  loadAppForm,
  handlePreviewScript,
  handleSubmitJob,
  handleSyncJob,
  handleCancelJob,
  openLogStream,
  handleIssueDesktop,
  handleHeartbeat,
  handleRevoke,
  handleReapSessions,
  handleDiagnose,
  handleGenerateTemplate,
  handleSaveGeneratedTemplate,
  handleApprove,
  handleReject,
  initSession,
  startClock,
  stopClock
} = useOps()
</script>
