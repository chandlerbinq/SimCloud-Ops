<template>
        <section class="st-hero-shell">
          <div class="st-mesh-backdrop" aria-hidden="true">
            <svg class="st-mesh-svg" viewBox="0 0 1440 460" preserveAspectRatio="none">
              <defs>
                <filter id="st-blur" x="-25%" y="-25%" width="150%" height="150%">
                  <feGaussianBlur stdDeviation="68" />
                </filter>
              </defs>
              <rect width="1440" height="460" fill="#f5e9d4" />
              <g filter="url(#st-blur)">
                <ellipse cx="220" cy="100" rx="420" ry="230" fill="#ff9f68" opacity="0.72" />
                <ellipse cx="640" cy="60" rx="460" ry="240" fill="#ea2261" opacity="0.56" />
                <ellipse cx="990" cy="130" rx="430" ry="240" fill="#f96bee" opacity="0.52" />
                <ellipse cx="1290" cy="90" rx="440" ry="260" fill="#533afd" opacity="0.76" />
                <ellipse cx="420" cy="310" rx="380" ry="190" fill="#00d4ff" opacity="0.4" />
              </g>
            </svg>
          </div>

          <div class="st-container">
            <div class="st-hero-grid">
              <div>
                <div class="st-eyebrow">
                  <span class="st-dot" :class="dataSourceInfo.dotClass"></span>
                  <span>{{ dataSourceInfo.label }}</span>
                  <span style="opacity: 0.4">·</span>
                  <span class="st-tnum" :title="lastRefreshedAt ? formatFullTime(lastRefreshedAt) : ''">
                    {{ lastRefreshedAt ? `刷新于 ${formatRelativeTime(lastRefreshedAt)}` : '正在加载' }}
                  </span>
                </div>
                <h1 class="st-hero-title">
                  云桌面与工业仿真<br />
                  <strong>一体化运维控制台</strong>
                </h1>
                <p class="st-hero-desc">
                  集中管理计算与图形节点、提交仿真作业、分配安全远程桌面，并在执行前预览变更，让每一次排障与操作都清晰可追溯。
                </p>
                <div class="st-hero-cta-row">
                  <button v-if="isAdmin" class="st-btn-primary" :disabled="inspecting" @click="handleInspectAll">
                    {{ inspecting ? '巡检中...' : '巡检全部节点' }}
                  </button>
                  <button :class="isAdmin ? 'st-btn-secondary' : 'st-btn-primary'" @click="navigateTo('jobs')">提交仿真作业</button>
                  <button class="st-btn-secondary" @click="navigateTo('desktop')">新建远程桌面会话</button>
                </div>
              </div>

              <!-- Floating Overview Summary Card -->
              <div class="st-mockup-card">
                <div class="st-mockup-bar">
                  <div style="display: flex; align-items: center; gap: 8px">
                    <strong style="font-size: 14px">平台运行概览</strong>
                    <span class="st-status-pill" :class="dataSourceInfo.pillClass">
                      <span class="st-dot" :class="dataSourceInfo.dotClass"></span>
                      {{ dataSourceInfo.label }}
                    </span>
                  </div>
                  <span
                    class="st-tnum"
                    style="font-size: 12px; color: var(--st-ink-mute)"
                    :title="lastRefreshedAt ? formatFullTime(lastRefreshedAt) : ''"
                  >
                    {{ refreshing ? '正在刷新...' : (lastRefreshedAt ? formatClockTime(lastRefreshedAt) : '-') }}
                  </span>
                </div>

                <div class="st-kpi-grid-6">
                  <div class="st-kpi-tile" @click="navigateTo('nodes')">
                    <div class="st-kpi-k"><span>集群节点</span><span>→</span></div>
                    <div class="st-kpi-v st-tnum">
                      <span>{{ overview.nodeCount ?? 0 }}</span>
                      <span v-if="alertNodes.length > 0" class="st-kpi-sub" style="color: var(--st-ruby)">{{ alertNodes.length }} 告警</span>
                    </div>
                  </div>
                  <div class="st-kpi-tile" @click="navigateTo('jobs')">
                    <div class="st-kpi-k"><span>应用模板</span><span>→</span></div>
                    <div class="st-kpi-v st-tnum">{{ overview.appTemplateCount ?? 0 }}</div>
                  </div>
                  <div class="st-kpi-tile" @click="navigateTo('jobs')">
                    <div class="st-kpi-k"><span>仿真作业</span><span>→</span></div>
                    <div class="st-kpi-v st-tnum">{{ overview.jobCount ?? 0 }}</div>
                  </div>
                  <div
                    class="st-kpi-tile"
                    :title="`当前连接中 ${activeDesktopCount} 条，历史记录 ${historyDesktopCount} 条`"
                    @click="navigateTo('desktop')"
                  >
                    <div class="st-kpi-k"><span>当前会话</span><span>→</span></div>
                    <div class="st-kpi-v st-tnum">
                      <span>{{ activeDesktopCount }}</span>
                      <span class="st-kpi-sub">历史 {{ historyDesktopCount }}</span>
                    </div>
                  </div>
                  <div class="st-kpi-tile" @click="navigateTo('ai')">
                    <div class="st-kpi-k"><span>排障知识</span><span>→</span></div>
                    <div class="st-kpi-v st-tnum">{{ overview.sopCount ?? 0 }}</div>
                  </div>
                  <div class="st-kpi-tile" @click="navigateTo('approvals')">
                    <div class="st-kpi-k"><span>待审批单</span><span>→</span></div>
                    <div class="st-kpi-v st-tnum">
                      <span>{{ pendingApprovalCount }}</span>
                      <span class="st-kpi-sub">审计 {{ overview.approvalAuditCount ?? 0 }}</span>
                    </div>
                  </div>
                </div>

                <div style="margin-top: 14px; padding-top: 11px; border-top: 1px solid var(--st-hairline); display: flex; justify-content: space-between; align-items: center; gap: 10px; font-size: 12.5px; color: var(--st-ink-mute)">
                  <span>{{ lastBatchSummary || dataSourceInfo.hint }}</span>
                  <button class="st-link" style="font-size: 12.5px; padding: 0; height: auto; flex-shrink: 0" @click="navigateTo('approvals')">
                    查看审计 →
                  </button>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- Overview Attention & Clean Quick Workspaces -->
        <section class="st-workspace" style="background: var(--st-canvas-soft); border-top: 1px solid var(--st-hairline)">
          <div class="st-container">
            <div class="st-section">
              <div class="st-sec-head">
                <div>
                  <h2 class="st-sec-title">当前待关注</h2>
                  <p class="st-sec-sub">优先查看告警节点与待人工审批的高风险操作</p>
                </div>
              </div>
              <div class="st-grid-2">
                <div class="st-card">
                  <div class="st-card-head">
                    <h3 class="st-card-title">节点健康告警（{{ alertNodes.length }}）</h3>
                    <button class="st-link" @click="navigateTo('nodes')">查看全部节点 →</button>
                  </div>
                  <div v-if="alertNodes.length === 0" class="st-ok-box" style="margin-bottom: 0">
                    当前所有纳管节点运行正常，暂无磁盘或连接告警。
                  </div>
                  <div v-else style="display: flex; flex-direction: column; gap: 10px">
                    <div
                      v-for="n in alertNodes"
                      :key="n.id"
                      style="display: flex; justify-content: space-between; align-items: center; padding: 10px 12px; background: var(--st-canvas-subtle); border: 1px solid var(--st-hairline); border-radius: 8px"
                    >
                      <div>
                        <div style="font-weight: 600; font-size: 14px; display: flex; align-items: center; gap: 8px">
                          <span>{{ n.name }}</span>
                          <span class="st-status-pill ruby">
                            <span class="st-dot ruby"></span>{{ nodeStatusText(n.status) }}
                          </span>
                        </div>
                        <div class="st-tnum" style="font-size: 12.5px; color: var(--st-ink-mute); margin-top: 3px">
                          {{ n.host }} · 磁盘占用 {{ n.diskUsage ?? 0 }}%
                        </div>
                      </div>
                      <button class="st-link" @click="navigateTo('nodes'); expandedNodeId = n.id">查看详情</button>
                    </div>
                  </div>
                </div>

                <div class="st-card">
                  <div class="st-card-head">
                    <h3 class="st-card-title">待审批操作（{{ pendingApprovalCount }}）</h3>
                    <button class="st-link" @click="navigateTo('approvals')">进入审批中心 →</button>
                  </div>
                  <div v-if="pendingApprovals.length === 0" class="st-ok-box" style="margin-bottom: 0">
                    当前没有待人工复核的审批单。
                  </div>
                  <div v-else style="display: flex; flex-direction: column; gap: 10px">
                    <div
                      v-for="a in pendingApprovals.slice(0, 3)"
                      :key="a.id"
                      style="display: flex; justify-content: space-between; align-items: center; padding: 10px 12px; background: var(--st-canvas-subtle); border: 1px solid var(--st-hairline); border-radius: 8px; gap: 10px"
                    >
                      <div style="min-width: 0">
                        <div style="font-weight: 600; font-size: 14px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap">
                          <span>#{{ a.id }} {{ a.reason }}</span>
                          <span class="st-risk-badge" :class="riskClass(a.riskLevel)">{{ riskLabel(a.riskLevel) }}</span>
                        </div>
                        <div style="font-size: 12.5px; color: var(--st-ink-mute); margin-top: 3px">
                          目标：{{ a.targetRef }}
                        </div>
                      </div>
                      <button class="st-btn-primary st-btn-sm" style="flex-shrink: 0" @click="navigateTo('approvals')">
                        去复核
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <div class="st-section">
              <div class="st-sec-head">
                <div>
                  <h2 class="st-sec-title">快捷工作区</h2>
                  <p class="st-sec-sub">选择下方模块快速进入对应运维与仿真工作台</p>
                </div>
              </div>
              <div class="st-grid-3">
                <div class="st-quick-card" @click="navigateTo('nodes')">
                  <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px">
                    <strong style="font-size: 15px">集群节点</strong>
                    <span class="st-quick-arrow">→</span>
                  </div>
                  <p style="margin: 0; font-size: 13px; color: var(--st-ink-mute); line-height: 1.55">
                    查看服务器负载、磁盘预警，执行健康巡检与环境部署。
                  </p>
                </div>

                <div class="st-quick-card" @click="navigateTo('jobs')">
                  <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px">
                    <strong style="font-size: 15px">仿真作业</strong>
                    <span class="st-quick-arrow">→</span>
                  </div>
                  <p style="margin: 0; font-size: 13px; color: var(--st-ink-mute); line-height: 1.55">
                    配置仿真参数、预览启动脚本、提交求解并查看实时日志。
                  </p>
                </div>

                <div class="st-quick-card" @click="navigateTo('desktop')">
                  <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px">
                    <strong style="font-size: 15px">远程桌面</strong>
                    <span class="st-quick-arrow">→</span>
                  </div>
                  <p style="margin: 0; font-size: 13px; color: var(--st-ink-mute); line-height: 1.55">
                    为工程师创建限时图形桌面会话，支持续期与闲置回收。
                  </p>
                </div>

                <div class="st-quick-card" @click="navigateTo('ai')">
                  <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px">
                    <strong style="font-size: 15px">智能排障</strong>
                    <span class="st-quick-arrow">→</span>
                  </div>
                  <p style="margin: 0; font-size: 13px; color: var(--st-ink-mute); line-height: 1.55">
                    描述故障现象，自动关联节点与作业日志给出原因与修复步骤。
                  </p>
                </div>

                <div class="st-quick-card" @click="navigateTo('approvals')">
                  <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px">
                    <strong style="font-size: 15px">审批审计</strong>
                    <span class="st-quick-arrow">→</span>
                  </div>
                  <p style="margin: 0; font-size: 13px; color: var(--st-ink-mute); line-height: 1.55">
                    复核待执行的高风险修复单，追溯每一次操作指令与结果。
                  </p>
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
