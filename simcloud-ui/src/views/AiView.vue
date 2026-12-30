<template>
      <section class="st-workspace">
        <div class="st-container">
          <div class="st-section">
            <div class="st-grid-2">
              <div class="st-card">
                <div class="st-card-head">
                  <h2 class="st-card-title">故障信息输入</h2>
                </div>
                <el-form label-position="top">
                  <el-form-item label="故障现象描述">
                    <el-input
                      v-model="diagForm.symptom"
                      type="textarea"
                      :rows="3"
                      placeholder="例：作业提交后报错许可证超时，或远程桌面登录后黑屏"
                    />
                  </el-form-item>
                  <div class="st-grid-2" style="gap: 12px">
                    <el-form-item label="关联节点（可选）">
                      <el-select v-model="diagForm.nodeId" clearable style="width: 100%" placeholder="选择相关节点">
                        <el-option v-for="n in nodes" :key="n.id" :label="n.name" :value="n.id" />
                      </el-select>
                    </el-form-item>
                    <el-form-item label="关联作业（可选）">
                      <el-select v-model="diagForm.jobId" clearable style="width: 100%" placeholder="选择相关作业">
                        <el-option v-for="j in jobs" :key="j.id" :label="`#${j.id} ${j.jobName}`" :value="j.id" />
                      </el-select>
                    </el-form-item>
                  </div>
                  <el-form-item style="margin-bottom: 0">
                    <el-switch v-model="diagForm.proposeRemediation" active-text="诊断后生成修复建议并提交人工审批" />
                  </el-form-item>
                </el-form>
              </div>

              <div class="st-card">
                <div class="st-card-head">
                  <h2 class="st-card-title">诊断结果与修复建议</h2>
                  <span v-if="diagResult" class="st-meta-tag">{{ diagProviderText(diagResult.providerMode) }}</span>
                </div>
                <template v-if="diagResult">
                  <div style="font-size: 14.5px; line-height: 1.65; color: var(--st-ink); margin-bottom: 12px">
                    <strong>可能原因：</strong>{{ diagResult.rootCause }}
                  </div>
                  <div style="font-size: 13.5px; color: var(--st-ink-secondary); line-height: 1.75; margin-bottom: 12px">
                    <div v-for="(s, idx) in diagResult.remediationSteps" :key="idx">{{ s }}</div>
                  </div>
                  <div style="margin-bottom: 10px">
                    <button class="st-raw-toggle" @click="showDiagTrace = !showDiagTrace">
                      {{ showDiagTrace ? '收起排查过程 ▴' : '查看自动排查步骤 ▾' }}
                    </button>
                  </div>
                  <pre v-if="showDiagTrace" class="st-code" style="margin-bottom: 12px">{{ diagResult.toolTrace.map((t, i) => `0${i + 1}  ${t}`).join('\n') }}</pre>
                  <div
                    v-if="diagResult.pendingApprovalId"
                    style="padding-top: 12px; border-top: 1px solid var(--st-hairline); display: flex; justify-content: space-between; align-items: center"
                  >
                    <span style="color: var(--st-amber); font-size: 13px; font-weight: 500">
                      已创建待审批修复单 #{{ diagResult.pendingApprovalId }}
                    </span>
                    <button class="st-btn-primary st-btn-sm" @click="navigateTo('approvals')">前往审批中心 →</button>
                  </div>
                </template>
                <div v-else style="padding: 26px 8px; color: var(--st-ink-mute); font-size: 13.5px; line-height: 1.7">
                  输入故障现象后点击右上角「开始诊断」，系统将自动检查节点资源、作业报错日志和历史排障经验，给出处理建议。
                </div>
              </div>
            </div>
          </div>

          <div class="st-section">
            <div class="st-sec-head">
              <div>
                <h2 class="st-sec-title">辅助生成应用模板</h2>
                <p class="st-sec-sub">填写仿真软件基本信息，自动生成并校验新应用的表单与启动配置</p>
              </div>
              <div style="display: flex; gap: 10px; align-items: center">
                <button class="st-btn-secondary" @click="handleGenerateTemplate">生成并校验</button>
                <button v-if="genResult && isAdmin" class="st-btn-primary" @click="handleSaveGeneratedTemplate">保存并启用</button>
                <span v-else-if="genResult && !isAdmin" class="st-meta-tag">校验通过（需管理员入库）</span>
              </div>
            </div>
            <div class="st-grid-2">
              <div class="st-card">
                <el-form label-position="top">
                  <div class="st-grid-2" style="gap: 12px">
                    <el-form-item label="软件名称"><el-input v-model="genForm.appName" /></el-form-item>
                    <el-form-item label="应用标识"><el-input v-model="genForm.appCode" /></el-form-item>
                    <el-form-item label="调度系统" style="margin-bottom: 0">
                      <el-select v-model="genForm.schedulerType" style="width: 100%">
                        <el-option label="SLURM" value="SLURM" />
                        <el-option label="LSF（演示）" value="MOCK_LSF" />
                      </el-select>
                    </el-form-item>
                    <el-form-item label="安装路径" style="margin-bottom: 0"><el-input v-model="genForm.installDir" /></el-form-item>
                  </div>
                </el-form>
              </div>
              <div class="st-card">
                <div class="st-card-head">
                  <h3 class="st-card-title">模板配置预览</h3>
                  <span v-if="genResult" class="st-status-pill ok"><span class="st-dot ok"></span>语法校验通过</span>
                </div>
                <pre class="st-code" style="min-height: 190px">{{ genResult ? genResult.schemaYaml : '# 点击「生成并校验」，此处将展示生成的应用配置内容。' }}</pre>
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
