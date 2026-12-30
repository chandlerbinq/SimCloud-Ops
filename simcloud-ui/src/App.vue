<template>
  <!-- ===================== LOGIN VIEW (Same Stripe Console Aesthetic) ===================== -->
  <div v-if="!isAuthenticated" class="st-page is-login">
    <div class="st-guides" aria-hidden="true"><span></span><span></span><span></span><span></span></div>

    <div class="st-mesh-backdrop" aria-hidden="true">
      <svg class="st-mesh-svg" viewBox="0 0 1440 460" preserveAspectRatio="none">
        <defs>
          <filter id="st-login-blur" x="-25%" y="-25%" width="150%" height="150%">
            <feGaussianBlur stdDeviation="68" />
          </filter>
        </defs>
        <rect width="1440" height="460" fill="#f5e9d4" />
        <g filter="url(#st-login-blur)">
          <ellipse cx="220" cy="100" rx="420" ry="230" fill="#ff9f68" opacity="0.72" />
          <ellipse cx="640" cy="60" rx="460" ry="240" fill="#ea2261" opacity="0.56" />
          <ellipse cx="990" cy="130" rx="430" ry="240" fill="#f96bee" opacity="0.52" />
          <ellipse cx="1290" cy="90" rx="440" ry="260" fill="#533afd" opacity="0.76" />
          <ellipse cx="420" cy="310" rx="380" ry="190" fill="#00d4ff" opacity="0.4" />
        </g>
      </svg>
    </div>

    <header class="st-nav-wrap">
      <div class="st-nav">
        <div class="st-brand" style="cursor: default">
          <span class="st-brand-dot">SC</span>
          <span>SimCloud-Ops</span>
        </div>
        <div class="st-nav-actions">
          <span class="st-meta-tag">云桌面与工业仿真运维平台</span>
          <a href="http://localhost:8080/swagger-ui.html" target="_blank" class="st-link" style="text-decoration: none">
            接口文档 →
          </a>
        </div>
      </div>
    </header>

    <main class="st-login-main">
      <div class="st-container">
        <div class="st-login-grid">
          <!-- Left Editorial Brand & Capabilities -->
          <div>
            <div class="st-eyebrow">
              <span class="st-dot ok"></span>
              <span>安全访问控制</span>
              <span style="opacity: 0.4">·</span>
              <span>分角色权限隔离</span>
            </div>
            <h1 class="st-hero-title">
              云桌面与工业仿真<br />
              <strong>一体化运维控制台</strong>
            </h1>
            <p class="st-hero-desc">
              统一纳管计算与图形服务器、编排仿真求解作业、分配限时远程桌面，让每一次巡检、变更与排障都清晰可控。
            </p>

            <div class="st-login-pillars">
              <div class="st-login-pillar">
                <div class="st-login-pillar-icon">01</div>
                <div>
                  <div style="font-weight: 600; font-size: 14px; color: var(--st-ink)">实时巡检与变更预览</div>
                  <div style="font-size: 12.5px; color: var(--st-ink-mute); margin-top: 2px">
                    快速采集节点负载、磁盘与桌面服务状态，部署剧本支持先预览再执行。
                  </div>
                </div>
              </div>
              <div class="st-login-pillar">
                <div class="st-login-pillar-icon">02</div>
                <div>
                  <div style="font-weight: 600; font-size: 14px; color: var(--st-ink)">模板化仿真作业与实时日志</div>
                  <div style="font-size: 12.5px; color: var(--st-ink-mute); margin-top: 2px">
                    参数前置校验、单版本隔离脚本生成，求解日志即时推送至控制台。
                  </div>
                </div>
              </div>
              <div class="st-login-pillar">
                <div class="st-login-pillar-icon">03</div>
                <div>
                  <div style="font-weight: 600; font-size: 14px; color: var(--st-ink)">角色边界与操作审计</div>
                  <div style="font-size: 12.5px; color: var(--st-ink-mute); margin-top: 2px">
                    管理员与仿真工程师职责分离，所有关键操作自动留痕、全程可追溯。
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- Right Floating Stripe-Style Sign-In Card -->
          <div class="st-login-card">
            <div class="st-mockup-bar">
              <div>
                <div style="font-size: 16.5px; font-weight: 600; color: var(--st-ink)">账号登录</div>
                <div style="font-size: 12.5px; color: var(--st-ink-mute); margin-top: 2px">请输入您的控制台账号与密码</div>
              </div>
              <span class="st-status-pill indigo">
                <span class="st-dot indigo"></span>安全会话
              </span>
            </div>

            <el-form label-position="top" @submit.prevent="handleLogin">
              <el-form-item label="用户名">
                <el-input
                  v-model="loginForm.username"
                  placeholder="请输入用户名"
                  autocomplete="username"
                />
              </el-form-item>
              <el-form-item label="密码">
                <el-input
                  v-model="loginForm.password"
                  type="password"
                  show-password
                  placeholder="请输入密码"
                  autocomplete="current-password"
                  @keyup.enter="handleLogin"
                />
              </el-form-item>
              <button
                type="button"
                class="st-btn-primary st-login-submit"
                :disabled="loggingIn"
                @click="handleLogin"
              >
                {{ loggingIn ? '正在验证身份...' : '登录控制台 →' }}
              </button>
            </el-form>

            <div class="st-login-footnote">
              <span>如需开通账号或变更权限，请联系平台管理员</span>
              <span class="st-tnum">JWT · 12h</span>
            </div>
          </div>
        </div>
      </div>
    </main>

    <footer class="st-footer">
      <div class="st-container" style="display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap">
        <div>
          <strong style="color: var(--st-ink); margin-right: 10px">SimCloud-Ops</strong>
          <span>云桌面与工业仿真运维控制台 · 执行前预览，操作可追溯</span>
        </div>
        <span>内部运维安全访问入口</span>
      </div>
    </footer>
  </div>

  <!-- ===================== MAIN CONSOLE (Authenticated) ===================== -->
  <div v-else class="st-page" :class="{ 'is-overview': activeTab === 'overview' }">
    <!-- Subtle Architectural Guide Rails -->
    <div class="st-guides" aria-hidden="true"><span></span><span></span><span></span><span></span></div>

    <!-- Top Navigation -->
    <header class="st-nav-wrap">
      <div class="st-nav">
        <div class="st-brand" @click="navigateTo('overview')">
          <span class="st-brand-dot">SC</span>
          <span>SimCloud-Ops</span>
        </div>

        <nav class="st-nav-links" aria-label="工作区导航">
          <button
            v-for="item in navItems"
            :key="item.key"
            class="st-nav-link"
            :class="{ active: activeTab === item.key }"
            @click="navigateTo(item.key)"
          >
            <span>{{ item.label }}</span>
            <span v-if="item.key === 'approvals' && pendingApprovalCount > 0" class="st-nav-badge st-tnum">
              {{ pendingApprovalCount }}
            </span>
          </button>
        </nav>

        <div class="st-nav-actions">
          <button class="st-btn-ghost" @click="sysInfoDialogVisible = true">系统信息</button>
          <button class="st-btn-secondary" :disabled="refreshing" @click="refreshAll">
            {{ refreshing ? '刷新中...' : '刷新数据' }}
          </button>
          <div class="st-user-chip" :title="`当前账号：${currentUser?.username}`">
            <span style="font-weight: 500">{{ currentUser?.displayName || currentUser?.username }}</span>
            <span class="st-status-pill" :class="isAdmin ? 'indigo' : 'ok'" style="height: 20px; font-size: 11px">
              {{ isAdmin ? '管理员' : '工程师' }}
            </span>
          </div>
          <button class="st-btn-ghost" style="color: var(--st-ruby)" @click="handleLogout">退出</button>
        </div>
      </div>
    </header>

    <!-- Persistent Refresh / Collection Error Banner -->
    <div v-if="lastError" class="st-error-banner">
      <div class="st-container st-error-banner-inner">
        <span><strong>数据刷新或采集失败：</strong>{{ lastError }}</span>
        <div style="display: flex; gap: 10px; align-items: center; flex-shrink: 0">
          <button class="st-btn-secondary st-btn-sm" @click="refreshAll">立即重试</button>
          <button class="st-link danger" @click="lastError = ''">忽略</button>
        </div>
      </div>
    </div>

    <main class="st-main">
      <section v-if="activeTab !== 'overview'" class="st-ws-header">
        <div class="st-container st-ws-header-inner">
          <div>
            <div class="st-ws-title-row">
              <h1 class="st-ws-title">{{ workspaceMeta[activeTab].title }}</h1>
              <span class="st-status-pill" :class="dataSourceInfo.pillClass" :title="dataSourceInfo.hint">
                <span class="st-dot" :class="dataSourceInfo.dotClass"></span>
                {{ dataSourceInfo.label }}
              </span>
              <span
                v-if="lastRefreshedAt"
                class="st-tnum"
                style="font-size: 12.5px; color: var(--st-ink-subtle)"
                :title="formatFullTime(lastRefreshedAt)"
              >
                最近刷新：{{ formatRelativeTime(lastRefreshedAt) }}
              </span>
            </div>
            <p class="st-ws-desc">{{ workspaceMeta[activeTab].desc }}</p>
          </div>

          <div class="st-ws-actions">
            <template v-if="activeTab === 'nodes'">
              <button v-if="isAdmin" class="st-btn-secondary" @click="nodeDialogVisible = true">+ 新增节点</button>
              <button v-if="isAdmin" class="st-btn-primary" :disabled="inspecting" @click="handleInspectAll">
                {{ inspecting ? '巡检中...' : '巡检全部节点' }}
              </button>
              <span v-else class="st-meta-tag">工程师只读视图</span>
            </template>

            <template v-if="activeTab === 'jobs'">
              <button class="st-btn-secondary" @click="handlePreviewScript">预览启动脚本</button>
              <button class="st-btn-primary" @click="handleSubmitJob">提交作业</button>
            </template>

            <template v-if="activeTab === 'desktop'">
              <button v-if="isAdmin" class="st-btn-secondary" @click="handleReapSessions">清理过期会话</button>
              <button class="st-btn-primary" @click="handleIssueDesktop">新建远程桌面会话</button>
            </template>

            <template v-if="activeTab === 'ai'">
              <button class="st-btn-secondary" @click="handleGenerateTemplate">生成应用模板</button>
              <button class="st-btn-primary" :disabled="diagnosing" @click="handleDiagnose">
                {{ diagnosing ? '诊断中...' : '开始诊断' }}
              </button>
            </template>

            <template v-if="activeTab === 'approvals'">
              <div class="st-filter-pills">
                <button
                  v-for="item in approvalFilterOptions"
                  :key="item.value"
                  class="st-filter-pill"
                  :class="{ active: approvalFilter === item.value }"
                  @click="approvalFilter = item.value"
                >
                  {{ item.label }}
                </button>
              </div>
            </template>
          </div>
        </div>
      </section>
      <router-view />
    </main>


    <!-- Minimal Footer -->
    <footer class="st-footer">
      <div class="st-container" style="display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap">
        <div>
          <strong style="color: var(--st-ink); margin-right: 10px">SimCloud-Ops</strong>
          <span>云桌面与工业仿真运维控制台 · 执行前预览，操作可追溯</span>
        </div>
        <div style="display: flex; gap: 16px; align-items: center">
          <button class="st-link" style="padding: 0; height: auto" @click="sysInfoDialogVisible = true">系统信息与技术说明</button>
          <a href="http://localhost:8080/swagger-ui.html" target="_blank" style="color: var(--st-primary); text-decoration: none; font-weight: 500">
            接口文档 →
          </a>
        </div>
      </div>
    </footer>

    <!-- SSE Live Log Drawer -->
    <el-drawer v-model="logDrawerVisible" :title="`作业实时日志 · ${currentLogJobName}`" size="46%">
      <pre class="st-code" style="min-height: 440px; color: #5eead4">{{ logLines.join('\n') }}</pre>
    </el-drawer>

    <!-- System Info Dialog -->
    <el-dialog v-model="sysInfoDialogVisible" title="系统信息与技术说明" width="520px">
      <div class="st-dialog-summary">
        <div class="st-dialog-summary-grid">
          <div><span style="color: var(--st-ink-mute)">运行环境：</span><strong>{{ (overview.envMode || 'dev-h2').toUpperCase() }}</strong></div>
          <div><span style="color: var(--st-ink-mute)">Java 版本：</span><strong class="st-tnum">{{ overview.javaVersion || '21' }}</strong></div>
          <div><span style="color: var(--st-ink-mute)">数据源状态：</span><strong>{{ dataSourceInfo.label }}</strong></div>
          <div><span style="color: var(--st-ink-mute)">最近刷新：</span><strong class="st-tnum">{{ lastRefreshedAt ? formatFullTime(lastRefreshedAt) : '-' }}</strong></div>
        </div>
        <div style="color: var(--st-ink-secondary); font-size: 12.5px; line-height: 1.6; padding-top: 8px; border-top: 1px solid var(--st-hairline)">
          底层基于 Java 21 虚拟线程并发巡检、JSch 远程执行、声明式 YAML 作业引擎、HMAC-SHA256 短期远程桌面鉴权、MCP JSON-RPC 2.0 诊断工具链与责任链高危审批网关构建。
        </div>
      </div>
      <div style="display: flex; justify-content: space-between; align-items: center; font-size: 13px">
        <span style="color: var(--st-ink-mute)">开发接口与调试文档</span>
        <a href="http://localhost:8080/swagger-ui.html" target="_blank" style="color: var(--st-primary); text-decoration: none; font-weight: 500">
          打开 OpenAPI / Swagger →
        </a>
      </div>
      <template #footer>
        <button class="st-btn-primary" @click="sysInfoDialogVisible = false">关闭</button>
      </template>
    </el-dialog>

    <!-- Register Node Dialog -->
    <el-dialog v-model="nodeDialogVisible" title="新增纳管节点" width="540px">
      <el-form label-position="top">
        <div class="st-grid-2" style="gap: 12px">
          <el-form-item label="节点名称"><el-input v-model="newNode.name" placeholder="例如：ubuntu-vm-01" /></el-form-item>
          <el-form-item label="主机地址 (IP)"><el-input v-model="newNode.host" placeholder="例如：192.0.2.10" /></el-form-item>
          <el-form-item label="登录用户名"><el-input v-model="newNode.sshUser" placeholder="ubuntu" /></el-form-item>
          <el-form-item label="SSH 端口"><el-input-number v-model="newNode.sshPort" :min="1" :max="65535" style="width: 100%" /></el-form-item>
          <el-form-item label="接入方式">
            <el-select v-model="newNode.authMode" style="width: 100%">
              <el-option label="密钥连接（本机 OpenSSH 私钥）" value="PRIVATE_KEY" />
              <el-option label="密码连接（每次按需输入密码）" value="PASSWORD" />
              <el-option label="模拟节点（离线演示）" value="MOCK" />
            </el-select>
          </el-form-item>
          <el-form-item label="节点用途">
            <el-select v-model="newNode.nodeType" style="width: 100%">
              <el-option label="计算节点" value="COMPUTE" />
              <el-option label="图形桌面节点" value="DESKTOP" />
              <el-option label="许可服务器" value="LICENSE" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item
          v-if="newNode.authMode === 'PRIVATE_KEY'"
          label="本机私钥文件路径（仅保留在当前浏览器会话用于巡检与部署，不入库）"
        >
          <el-input
            v-model="sessionSshKeyPath"
            placeholder="例如：D:\ssh_keys\ubuntu.pem（浏览器限制无法自动读取完整盘符路径，请粘贴绝对路径）"
            clearable
          />
        </el-form-item>
        <div class="st-grid-2" style="gap: 12px; align-items: center">
          <el-form-item label="是否巡检远程桌面端口" style="margin-bottom: 0">
            <el-switch v-model="newNodeEnableDesktop" active-text="检查桌面端口" inactive-text="纯 Linux 节点" />
          </el-form-item>
          <el-form-item v-if="newNodeEnableDesktop" label="桌面端口" style="margin-bottom: 0">
            <el-input-number v-model="newNode.desktopPort" :min="1" :max="65535" style="width: 100%" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <button class="st-btn-secondary" @click="nodeDialogVisible = false">取消</button>
        <button class="st-btn-primary" @click="handleCreateNode">保存节点</button>
      </template>
    </el-dialog>

    <!-- Deploy Playbook Dialog (Option A: Honest Alignment with Direct Execute + Audit & High-Risk Safeguard) -->
    <el-dialog v-model="deployDialogVisible" :title="`部署剧本 · ${deployTargetNode?.name || ''}`" width="600px">
      <el-form label-position="top">
        <el-form-item label="选择剧本">
          <el-select v-model="deployForm.playbookCode" style="width: 100%">
            <el-option
              v-for="pb in playbooks"
              :key="pb.code"
              :label="`${pb.name}（${riskLabel(pb.riskLevel)}）`"
              :value="pb.code"
            />
          </el-select>
        </el-form-item>

        <!-- Playbook & Target Scope Summary -->
        <div v-if="selectedPlaybook" class="st-dialog-summary">
          <div class="st-dialog-summary-grid">
            <div>
              <span style="color: var(--st-ink-mute)">目标节点：</span>
              <strong>{{ deployTargetNode?.name }}</strong>
              <span class="st-mono" style="font-size: 12px; color: var(--st-ink-mute)"> ({{ deployTargetNode?.host }})</span>
            </div>
            <div>
              <span style="color: var(--st-ink-mute)">剧本版本：</span>
              <strong class="st-mono">{{ selectedPlaybook.version }}</strong>
              <span class="st-risk-badge" :class="riskClass(selectedPlaybook.riskLevel)" style="margin-left: 6px">
                {{ riskLabel(selectedPlaybook.riskLevel) }}
              </span>
            </div>
          </div>
          <div style="color: var(--st-ink-secondary); line-height: 1.55">
            <span style="color: var(--st-ink-mute)">影响范围：</span>{{ selectedPlaybook.description }}
          </div>
        </div>

        <!-- Explicit Radio Choice: Preview vs Live Execute -->
        <el-form-item label="运行方式">
          <div class="st-mode-grid">
            <div
              class="st-mode-card"
              :class="{ active: deployForm.dryRun }"
              role="radio"
              :aria-checked="deployForm.dryRun"
              tabindex="0"
              @click="deployForm.dryRun = true"
            >
              <div class="st-mode-title">
                <span class="st-radio-dot"></span>
                <span>预览变更</span>
              </div>
              <p class="st-mode-desc">仅生成待执行脚本与回滚方案，不会改动目标节点。</p>
            </div>

            <div
              class="st-mode-card is-live"
              :class="{ active: !deployForm.dryRun }"
              role="radio"
              :aria-checked="!deployForm.dryRun"
              tabindex="0"
              @click="deployForm.dryRun = false"
            >
              <div class="st-mode-title">
                <span class="st-radio-dot"></span>
                <span>正式执行</span>
              </div>
              <p class="st-mode-desc">管理员直接下发到节点执行，完成后自动写入审计记录（不进入审批队列）。</p>
            </div>
          </div>
        </el-form-item>

        <!-- Explicit High-Risk Direct Execution Notice -->
        <div
          v-if="!deployForm.dryRun && (selectedPlaybook?.riskLevel === 'HIGH' || selectedPlaybook?.riskLevel === 'CRITICAL')"
          class="st-risk-notice"
        >
          <strong>高风险操作提醒：</strong>当前为高风险剧本，点击「执行部署」后将直接作用于节点
          <strong>{{ deployTargetNode?.name }}</strong> 并记录审计日志（如需二次复核，请先切换为「预览变更」核对脚本；本剧本已附带回滚命令）。
        </div>

        <el-form-item
          v-if="deployTargetNode?.authMode === 'PASSWORD' && !deployForm.dryRun"
          label="节点登录密码（仅本次使用，不会保存）"
        >
          <el-input v-model="deployForm.sshPassword" type="password" show-password placeholder="请输入目标节点 SSH 密码" />
        </el-form-item>
        <el-form-item
          v-if="deployTargetNode?.authMode === 'PRIVATE_KEY' && !deployForm.dryRun"
          label="本机私钥文件路径（仅本次透传，留空则使用默认 SSH 配置或环境变量）"
        >
          <el-input v-model="deployForm.sshPassword" placeholder="例如：D:\ssh_keys\ubuntu.pem" clearable />
        </el-form-item>
      </el-form>

      <div v-if="deployResult" style="margin-top: 12px">
        <div style="font-size: 12.5px; font-weight: 600; color: var(--st-ink-secondary); margin-bottom: 6px">
          {{ deployResult.dryRun ? '变更脚本预览（未改动目标节点）' : '正式执行结果（已写入操作审计）' }}
        </div>
        <pre class="st-code" style="max-height: 220px">{{ deployResult.scriptPreview }}&#10;&#10;--- 输出结果 ---&#10;{{ deployResult.output }}</pre>
      </div>

      <template #footer>
        <button class="st-btn-secondary" @click="deployDialogVisible = false">关闭</button>
        <button
          :class="!deployForm.dryRun && (selectedPlaybook?.riskLevel === 'HIGH' || selectedPlaybook?.riskLevel === 'CRITICAL') ? 'st-btn-danger' : 'st-btn-primary'"
          :disabled="deployRunning"
          @click="handleRunDeploy"
        >
          {{ deployRunning ? '处理中...' : (deployForm.dryRun ? '生成预览' : '执行部署') }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useOps } from './stores/ops'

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

const route = useRoute()
const activeTab = computed(() => route.name || 'overview')

function updateDocumentTitle(tab) {
  const item = navItems.find((i) => i.key === tab)
  document.title = item ? `${item.label} · SimCloud-Ops` : 'SimCloud-Ops'
}

watch(
  () => route.name,
  (tab) => {
    updateDocumentTitle(tab || 'overview')
    if (isAuthenticated.value) refreshAll()
  }
)

onMounted(async () => {
  updateDocumentTitle(activeTab.value)
  window.addEventListener('simcloud:unauthorized', handleUnauthorized)
  startClock()
  await initSession()
})

onBeforeUnmount(() => {
  window.removeEventListener('simcloud:unauthorized', handleUnauthorized)
  stopClock()
})
</script>
