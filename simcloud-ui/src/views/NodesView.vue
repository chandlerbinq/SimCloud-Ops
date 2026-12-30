<template>
      <section class="st-workspace">
        <div class="st-container">
          <div v-if="!isAdmin" class="st-role-banner">
            <span>当前以 <strong>仿真工程师</strong> 身份登录：可查看集群节点健康状态，新增/删除节点、触发巡检与下发部署剧本仅管理员可操作。</span>
          </div>
          <div class="st-section">
            <div class="st-sec-head">
              <div>
                <h2 class="st-sec-title">节点列表（{{ nodes.length }}）</h2>
                <p class="st-sec-sub">{{ lastBatchSummary || '点击任意节点行展开健康摘要、桌面服务状态与告警详情' }}</p>
              </div>
              <div v-if="isAdmin && hasPrivateKeyNodes" style="display: flex; align-items: center; gap: 8px; flex-wrap: wrap">
                <span style="font-size: 12.5px; color: var(--st-ink-mute)">本机私钥路径（仅本次透传，不落库）：</span>
                <el-input
                  v-model="sessionSshKeyPath"
                  size="small"
                  style="width: 280px"
                  placeholder="留空则使用默认 SSH 配置或环境变量"
                  clearable
                />
              </div>
            </div>

            <div class="st-list-card">
              <div v-if="nodes.length === 0" style="padding: 36px; text-align: center; color: var(--st-ink-mute)">
                暂无纳管节点，请点击右上角「新增节点」接入服务器。
              </div>
              <template v-for="node in nodes" :key="node.id">
                <div class="st-row clickable" @click="toggleExpandNode(node.id)">
                  <div class="st-row-left">
                    <div class="st-icon-badge" :class="node.status === 'ONLINE' ? 'emerald' : node.status === 'DEGRADED' ? 'ruby' : 'navy'">
                      {{ nodeTypeShort(node.nodeType) }}
                    </div>
                    <div style="min-width: 0">
                      <div style="font-weight: 600; font-size: 14.5px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap">
                        <span>{{ node.name }}</span>
                        <span class="st-status-pill" :class="nodeStatusClass(node.status)">
                          <span class="st-dot" :class="nodeStatusClass(node.status)"></span>
                          {{ nodeStatusText(node.status) }}
                        </span>
                        <span class="st-meta-tag">{{ authModeText(node.authMode) }}</span>
                      </div>
                      <div class="st-row-sub st-tnum">
                        <span class="st-mono">{{ node.host }}:{{ node.sshPort }}</span> · {{ node.osInfo || 'Linux' }}
                        <span v-if="node.desktopPort"> · 桌面端口 {{ node.desktopPort }}</span>
                      </div>
                    </div>
                  </div>

                  <div class="st-gauge-group st-tnum st-mono">
                    <div class="st-gauge-item">
                      <span>CPU {{ node.cpuUsage ?? 0 }}%</span>
                      <span class="st-bar"><span class="st-bar-fill" :style="{ width: Math.min(node.cpuUsage || 0, 100) + '%' }"></span></span>
                    </div>
                    <div class="st-gauge-item">
                      <span>内存 {{ node.memUsage ?? 0 }}%</span>
                      <span class="st-bar"><span class="st-bar-fill" :style="{ width: Math.min(node.memUsage || 0, 100) + '%' }"></span></span>
                    </div>
                    <div class="st-gauge-item">
                      <span :style="{ color: (node.diskUsage || 0) >= 85 ? 'var(--st-ruby)' : 'inherit', fontWeight: (node.diskUsage || 0) >= 85 ? 600 : 500 }">
                        磁盘 {{ node.diskUsage ?? 0 }}%
                      </span>
                      <span class="st-bar"><span class="st-bar-fill" :class="(node.diskUsage || 0) >= 85 ? 'ruby' : 'ok'" :style="{ width: Math.min(node.diskUsage || 0, 100) + '%' }"></span></span>
                    </div>
                  </div>

                  <div v-if="isAdmin" style="display: flex; gap: 6px; flex-shrink: 0" @click.stop>
                    <button class="st-link" @click="handleSingleInspect(node)">立即巡检</button>
                    <button class="st-link" @click="openDeployDialog(node)">部署剧本</button>
                    <button class="st-link danger" @click="handleDeleteNode(node)">删除</button>
                  </div>
                </div>

                <!-- Structured Node Details -->
                <div v-if="expandedNodeId === node.id" class="st-detail-panel">
                  <div class="st-detail-grid">
                    <div class="st-detail-item">
                      <div class="st-detail-k">最近巡检时间</div>
                      <div
                        class="st-detail-v st-tnum"
                        :title="node.lastInspectAt ? formatFullTime(node.lastInspectAt) : '尚未巡检'"
                      >
                        {{ node.lastInspectAt ? formatRelativeTime(node.lastInspectAt) : '尚未巡检' }}
                      </div>
                    </div>
                    <div class="st-detail-item">
                      <div class="st-detail-k">巡检耗时</div>
                      <div class="st-detail-v st-tnum">{{ getNodeDetail(node).durationText }}</div>
                    </div>
                    <div class="st-detail-item">
                      <div class="st-detail-k">显卡 / GPU</div>
                      <div class="st-detail-v">{{ getNodeDetail(node).gpu }}</div>
                    </div>
                    <div class="st-detail-item">
                      <div class="st-detail-k">远程桌面服务</div>
                      <div class="st-detail-v">{{ getNodeDetail(node).desktopStatus }}</div>
                    </div>
                    <div class="st-detail-item">
                      <div class="st-detail-k">登录账号与方式</div>
                      <div class="st-detail-v">{{ node.sshUser }} · {{ authModeText(node.authMode) }}</div>
                    </div>
                  </div>

                  <div v-if="getNodeDetail(node).alerts.length > 0" class="st-alert-box">
                    <strong>发现 {{ getNodeDetail(node).alerts.length }} 项告警：</strong>
                    <ul>
                      <li v-for="(alert, idx) in getNodeDetail(node).alerts" :key="idx">{{ alert }}</li>
                    </ul>
                  </div>
                  <div v-else class="st-ok-box">
                    最近一次检查未发现磁盘、端口或服务异常告警。
                  </div>

                  <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 4px">
                    <button class="st-raw-toggle" @click="toggleNodeRaw(node.id)">
                      {{ rawNodeJsonVisible[node.id] ? '收起原始响应 ▴' : '查看原始响应 ▾' }}
                    </button>
                    <span v-if="node.lastInspectAt" class="st-tnum" style="font-size: 12px; color: var(--st-ink-subtle)">
                      采集时间：{{ formatFullTime(node.lastInspectAt) }}
                    </span>
                  </div>

                  <pre v-if="rawNodeJsonVisible[node.id]" class="st-code" style="margin-top: 10px">{{ formatJsonPretty(node.lastInspectJson) }}</pre>
                </div>
              </template>
            </div>
          </div>

          <div class="st-section">
            <div class="st-sec-head">
              <div>
                <h2 class="st-sec-title">常用部署剧本</h2>
                <p class="st-sec-sub">执行前可预览变更脚本，管理员正式下发将直接执行并写入操作审计</p>
              </div>
            </div>
            <div class="st-grid-2">
              <div v-for="pb in playbooks" :key="pb.code" class="st-card">
                <div style="display: flex; justify-content: space-between; align-items: center; gap: 10px; margin-bottom: 8px">
                  <span style="font-weight: 600; font-size: 15px">{{ pb.name }}</span>
                  <span class="st-risk-badge" :class="riskClass(pb.riskLevel)">{{ riskLabel(pb.riskLevel) }}</span>
                </div>
                <p style="margin: 0 0 14px; font-size: 13.5px; color: var(--st-ink-secondary); line-height: 1.55">{{ pb.description }}</p>
                <div style="display: flex; justify-content: space-between; align-items: center">
                  <span class="st-meta-tag st-mono">{{ pb.version }}</span>
                  <button
                    v-if="isAdmin && nodes.length > 0"
                    class="st-link"
                    @click="openDeployDialogWithPlaybook(nodes[0], pb.code)"
                  >
                    选择节点并下发 →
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
