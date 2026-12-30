<template>
      <section class="st-workspace">
        <div class="st-container">
          <div class="st-list-card">
            <div v-if="filteredApprovals.length === 0" style="padding: 36px; text-align: center; color: var(--st-ink-mute)">
              当前筛选条件下暂无审计记录。
            </div>
            <template v-for="a in filteredApprovals" :key="a.id">
              <div class="st-row clickable" @click="toggleExpandAudit(a.id)">
                <div class="st-row-left">
                  <div class="st-icon-badge" :class="a.riskLevel === 'CRITICAL' || a.riskLevel === 'HIGH' ? 'ruby' : a.riskLevel === 'MEDIUM' ? 'amber' : 'emerald'">
                    {{ riskShort(a.riskLevel) }}
                  </div>
                  <div>
                    <div style="font-weight: 600; display: flex; align-items: center; gap: 8px; flex-wrap: wrap">
                      <span>#{{ a.id }} {{ a.reason }}</span>
                      <span class="st-status-pill" :class="approvalStatusClass(a.status)">
                        <span class="st-dot" :class="approvalStatusClass(a.status)"></span>
                        {{ approvalStatusText(a.status) }}
                      </span>
                      <span class="st-risk-badge" :class="riskClass(a.riskLevel)">{{ riskLabel(a.riskLevel) }}</span>
                      <span class="st-meta-tag">{{ actionSourceText(a.actionSource) }}</span>
                    </div>
                    <div class="st-row-sub">
                      目标：{{ a.targetRef }} · 操作项：{{ a.toolName }}
                    </div>
                  </div>
                </div>
                <div style="display: flex; gap: 8px; align-items: center; flex-shrink: 0" @click.stop>
                  <template v-if="a.status === 'PENDING' && isAdmin">
                    <button class="st-btn-primary st-btn-sm" @click="handleApprove(a.id)">批准执行</button>
                    <button class="st-link danger" @click="handleReject(a.id)">驳回</button>
                  </template>
                  <span v-else-if="a.status === 'PENDING'" style="font-size: 12.5px; color: var(--st-amber)">等待管理员复核</span>
                  <span v-else style="font-size: 12.5px; color: var(--st-ink-mute)">处理人：{{ a.reviewer || '系统' }}</span>
                </div>
              </div>
              <div v-if="expandedAuditId === a.id" class="st-detail-panel">
                <div style="font-size: 12.5px; color: var(--st-ink-mute); margin-bottom: 8px">待执行命令与执行结果</div>
                <pre class="st-code">命令预览：{{ a.commandPreview }}&#10;&#10;执行输出：&#10;{{ a.executionOutput || '(暂无输出)' }}</pre>
              </div>
            </template>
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
