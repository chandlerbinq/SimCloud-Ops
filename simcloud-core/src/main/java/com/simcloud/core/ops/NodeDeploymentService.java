package com.simcloud.core.ops;

import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.RiskLevel;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.dto.NodeDeployRequest;
import com.simcloud.core.dto.NodeDeployResult;
import com.simcloud.core.entity.ClusterNode;
import com.simcloud.core.entity.OpsApprovalAudit;
import com.simcloud.core.mapper.OpsApprovalAuditMapper;
import com.simcloud.core.remote.RemoteCommandExecutor;
import com.simcloud.core.remote.RemoteExecutorRouter;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 版本化部署剧本引擎：
 * - 所有剧本针对 Ubuntu 26.04 (2C8G / 10G 磁盘) 做轻量化与幂等设计
 * - 支持 dryRun 预检预览，实际下发自动写入 ops_approval_audit 审计日志
 */
@Service
public class NodeDeploymentService {

    private final Map<String, DeployPlaybook> playbooks = new LinkedHashMap<>();
    private final NodeManagementService nodeService;
    private final RemoteExecutorRouter executorRouter;
    private final OpsApprovalAuditMapper auditMapper;

    public NodeDeploymentService(
            NodeManagementService nodeService,
            RemoteExecutorRouter executorRouter,
            OpsApprovalAuditMapper auditMapper) {
        this.nodeService = nodeService;
        this.executorRouter = executorRouter;
        this.auditMapper = auditMapper;
        registerBuiltinPlaybooks();
    }

    private void registerBuiltinPlaybooks() {
        register(new DeployPlaybook(
                "CHECK_ENV_PREFLIGHT",
                "Ubuntu 部署环境预检",
                "v1.0.0",
                RiskLevel.LOW,
                "检查内核版本、CPU/内存、10G 根分区剩余空间及常用端口状态（只读安全）",
                """
                        set -euo pipefail
                        echo "=== Host & Kernel ===" && uname -a
                        echo "=== Memory ===" && free -h
                        echo "=== Disk (Warn if >85%) ===" && df -h /
                        echo "=== Listening Ports ===" && ss -tlnp 2>/dev/null | head -n 20 || true
                        """,
                "# 只读预检剧本，无需回滚"
        ));

        register(new DeployPlaybook(
                "SETUP_CAE_ENV_DIRS",
                "标准化 CAE 共享数据目录初始化",
                "v1.0.0",
                RiskLevel.MEDIUM,
                "创建规范的 /tmp/simcloud-hpcdata/{apps,cases,logs,scripts} 目录结构并设置权限（不占大空间）",
                """
                        set -euo pipefail
                        BASE_DIR="/tmp/simcloud-hpcdata"
                        mkdir -p "$BASE_DIR/apps" "$BASE_DIR/cases" "$BASE_DIR/logs" "$BASE_DIR/scripts"
                        chmod -R 755 "$BASE_DIR"
                        ls -la "$BASE_DIR"
                        """,
                "rm -rf /tmp/simcloud-hpcdata"
        ));

        register(new DeployPlaybook(
                "INSTALL_XRDP_LIGHTWEIGHT",
                "轻量 Linux RDP 远程桌面部署 (xrdp)",
                "v1.0.0",
                RiskLevel.HIGH,
                "在 Ubuntu 节点安装轻量 xrdp 服务并开放 3389 端口，便于对接 Guacamole 无插件远程访问",
                """
                        set -euo pipefail
                        sudo apt-get update -y
                        sudo DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends xrdp xorgxrdp
                        sudo systemctl enable --now xrdp
                        sudo systemctl is-active xrdp
                        """,
                "sudo systemctl disable --now xrdp && sudo apt-get remove -y xrdp"
        ));

        register(new DeployPlaybook(
                "VERIFY_DOCKER_LIGHT",
                "检查 Docker 与 10G 磁盘清理安全边界",
                "v1.0.0",
                RiskLevel.LOW,
                "验证 Docker 引擎可用性与镜像磁盘占用，防止 10G 虚拟机磁盘打满",
                """
                        set -euo pipefail
                        if command -v docker >/dev/null 2>&1; then
                          docker --version
                          docker system df
                        else
                          echo "Docker not installed yet."
                        fi
                        """,
                "# 只读检查，无需回滚"
        ));
    }

    private void register(DeployPlaybook playbook) {
        playbooks.put(playbook.code(), playbook);
    }

    public List<DeployPlaybook> listPlaybooks() {
        return List.copyOf(playbooks.values());
    }

    public NodeDeployResult deploy(Long nodeId, NodeDeployRequest request) {
        ClusterNode node = nodeService.getRequired(nodeId);
        DeployPlaybook playbook = playbooks.get(request.playbookCode());
        if (playbook == null) {
            throw new BusinessException("未找到部署剧本: " + request.playbookCode());
        }

        if (request.dryRun()) {
            return new NodeDeployResult(
                    node.getId(),
                    node.getName(),
                    playbook.code(),
                    true,
                    true,
                    0,
                    playbook.script(),
                    playbook.rollbackScript(),
                    "[DRY-RUN] 剧本校验通过，未在目标节点执行。",
                    null,
                    LocalDateTime.now()
            );
        }

        RemoteCommandExecutor executor = executorRouter.resolve(node.getAuthMode());
        CommandExecResult exec = executor.execute(node, request.sshPassword(), playbook.script(), 60);

        OpsApprovalAudit audit = new OpsApprovalAudit();
        audit.setActionSource("HUMAN");
        audit.setToolName("deploy:" + playbook.code());
        audit.setTargetRef(node.getName() + "(" + node.getHost() + ")");
        audit.setRiskLevel(playbook.riskLevel());
        audit.setCommandPreview(playbook.script());
        audit.setReason("执行部署剧本 " + playbook.name() + " " + playbook.version());
        audit.setStatus(exec.success() ? ApprovalStatus.EXECUTED : ApprovalStatus.FAILED);
        audit.setReviewer(request.operator() == null || request.operator().isBlank() ? "admin" : request.operator());
        String combinedOutput = exec.stdout() + (exec.stderr().isBlank() ? "" : "\n[STDERR]\n" + exec.stderr());
        audit.setExecutionOutput(combinedOutput);
        LocalDateTime now = LocalDateTime.now();
        audit.setCreatedAt(now);
        audit.setReviewedAt(now);
        auditMapper.insert(audit);

        return new NodeDeployResult(
                node.getId(),
                node.getName(),
                playbook.code(),
                false,
                exec.success(),
                exec.exitCode(),
                playbook.script(),
                playbook.rollbackScript(),
                combinedOutput,
                audit.getId(),
                now
        );
    }
}
