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
      <!-- ===================== TAB 0: OVERVIEW ===================== -->
      <template v-if="activeTab === 'overview'">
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

      <!-- ===================== COMPACT WORKSPACE HEADER ===================== -->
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

      <!-- ===================== TAB 1: CLUSTER NODES & PLAYBOOKS ===================== -->
      <section v-if="activeTab === 'nodes'" class="st-workspace">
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

      <!-- ===================== TAB 2: CAE SIMULATION JOBS ===================== -->
      <section v-if="activeTab === 'jobs'" class="st-workspace">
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

      <!-- ===================== TAB 3: REMOTE DESKTOP ===================== -->
      <section v-if="activeTab === 'desktop'" class="st-workspace">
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

      <!-- ===================== TAB 4: AI TROUBLESHOOTING & TEMPLATE GENERATOR ===================== -->
      <section v-if="activeTab === 'ai'" class="st-workspace">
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

      <!-- ===================== TAB 5: APPROVALS & AUDIT ===================== -->
      <section v-if="activeTab === 'approvals'" class="st-workspace">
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
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { authStorage, simApi } from './api/simcloud'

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

/* ===================== 1. Native History API Routing ===================== */
const ROUTE_MAP = {
  overview: '/overview',
  nodes: '/nodes',
  jobs: '/jobs',
  desktop: '/desktop',
  ai: '/ai',
  approvals: '/approvals'
}

const navItems = [
  { key: 'overview', label: '总览' },
  { key: 'nodes', label: '集群节点' },
  { key: 'jobs', label: '仿真作业' },
  { key: 'desktop', label: '远程桌面' },
  { key: 'ai', label: '智能排障' },
  { key: 'approvals', label: '审批审计' }
]

const workspaceMeta = {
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

function resolveTabFromPath(pathname) {
  const clean = (pathname || '/').replace(/\/+$/, '') || '/'
  const entry = Object.entries(ROUTE_MAP).find(([, path]) => path === clean)
  return entry ? entry[0] : 'overview'
}

const activeTab = ref(resolveTabFromPath(window.location.pathname))

function updateDocumentTitle(tab) {
  const item = navItems.find((i) => i.key === tab)
  document.title = item ? `${item.label} · SimCloud-Ops` : 'SimCloud-Ops'
}

function navigateTo(tab, pushHistory = true) {
  if (!ROUTE_MAP[tab]) tab = 'overview'
  activeTab.value = tab
  updateDocumentTitle(tab)
  const targetPath = ROUTE_MAP[tab]
  if (pushHistory && window.location.pathname !== targetPath) {
    window.history.pushState({ tab }, '', targetPath)
  }
  refreshAll()
}

function handlePopState() {
  const nextTab = resolveTabFromPath(window.location.pathname)
  activeTab.value = nextTab
  updateDocumentTitle(nextTab)
  refreshAll()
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

onMounted(async () => {
  const normalizedPath = ROUTE_MAP[activeTab.value]
  if (window.location.pathname !== normalizedPath) {
    window.history.replaceState({ tab: activeTab.value }, '', normalizedPath)
  }
  updateDocumentTitle(activeTab.value)
  window.addEventListener('popstate', handlePopState)
  window.addEventListener('simcloud:unauthorized', handleUnauthorized)
  tickTimer = window.setInterval(() => {
    nowTick.value = Date.now()
  }, 30000)

  if (authStorage.getToken()) {
    try {
      const me = await simApi.getMe()
      authStorage.setUser(me)
      currentUser.value = me
      hasToken.value = true
      await refreshAll()
    } catch {
      authStorage.clear()
      currentUser.value = null
      hasToken.value = false
    }
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('popstate', handlePopState)
  window.removeEventListener('simcloud:unauthorized', handleUnauthorized)
  if (tickTimer) window.clearInterval(tickTimer)
})
</script>
