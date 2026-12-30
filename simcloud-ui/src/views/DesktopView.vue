<template>
      <section class="st-workspace">
        <div class="st-container">
          <div class="st-section">
            <div class="st-card">
              <div class="st-card-head">
                <h2 class="st-card-title">新建远程桌面会话</h2>
                <span v-if="latestTicket" class="st-status-pill ok"><span class="st-dot ok"></span>连接地址已生成</span>
              </div>
              <div style="display: flex; gap: 12px; align-items: center; flex-wrap: wrap; margin-bottom: 14px">
                <span style="font-size: 13.5px; font-weight: 500; color: var(--st-ink-secondary)">选择图形节点：</span>
                <el-select v-model="desktopNodeId" placeholder="请选择支持桌面的节点" style="width: 300px">
                  <el-option
                    v-for="n in desktopNodes"
                    :key="n.id"
                    :label="`${n.name} (${n.host}:${n.desktopPort})`"
                    :value="n.id"
                  />
                </el-select>
                <button class="st-btn-primary" @click="handleIssueDesktop">生成连接地址</button>
                <span v-if="latestTicket" class="st-tnum" style="font-size: 12.5px; color: var(--st-ink-mute)">
                  有效期至：{{ formatFullTime(latestTicket.expiresAt) }}
                </span>
              </div>
              <pre class="st-code">{{ latestTicket ? latestTicket.launchUrl : '// 选择图形节点并点击「生成连接地址」，即可获取限时免插件浏览器桌面连接链接。' }}</pre>
            </div>
          </div>

          <div class="st-section">
            <div class="st-sec-head">
              <div>
                <h2 class="st-sec-title">桌面会话列表</h2>
                <p class="st-sec-sub st-tnum">
                  当前连接中 {{ activeDesktopCount }} 条 · 历史记录 {{ historyDesktopCount }} 条（共 {{ desktopSessions.length }} 条）
                </p>
              </div>
            </div>
            <div class="st-list-card">
              <div v-if="desktopSessions.length === 0" style="padding: 36px; text-align: center; color: var(--st-ink-mute)">
                暂无远程桌面会话。
              </div>
              <div v-for="s in desktopSessions" :key="s.id" class="st-row">
                <div class="st-row-left">
                  <div class="st-icon-badge" :class="s.status === 'ACTIVE' ? 'emerald' : 'navy'">{{ s.protocol }}</div>
                  <div>
                    <div style="font-weight: 600; display: flex; align-items: center; gap: 8px; flex-wrap: wrap">
                      <span class="st-mono">{{ s.sessionKey }}</span>
                      <span class="st-status-pill" :class="s.status === 'ACTIVE' ? 'ok' : 'warn'">
                        <span class="st-dot" :class="s.status === 'ACTIVE' ? 'ok' : 'neutral'"></span>
                        {{ sessionStatusText(s.status) }}
                      </span>
                      <span class="st-meta-tag">{{ s.protocol }}</span>
                    </div>
                    <div class="st-row-sub st-tnum">
                      节点 #{{ s.nodeId }} · 使用人：{{ s.ownerUser }} · 过期时间：
                      <span :title="formatFullTime(s.expiresAt)">{{ formatRelativeTime(s.expiresAt) }}</span>
                    </div>
                  </div>
                </div>
                <div style="display: flex; gap: 8px">
                  <button
                    class="st-link"
                    :disabled="s.status !== 'ACTIVE' || (!isAdmin && s.ownerUser !== currentUser?.username)"
                    @click="handleHeartbeat(s.sessionKey)"
                  >
                    续期
                  </button>
                  <button
                    class="st-link danger"
                    :disabled="s.status !== 'ACTIVE' || (!isAdmin && s.ownerUser !== currentUser?.username)"
                    @click="handleRevoke(s.sessionKey)"
                  >
                    结束会话
                  </button>
                </div>
              </div>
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
