package com.simcloud.core.policy;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.NodeDeployRequest;
import com.simcloud.core.dto.NodeDeployResult;
import com.simcloud.core.entity.OpsApprovalAudit;
import com.simcloud.core.mapper.OpsApprovalAuditMapper;
import com.simcloud.core.ops.NodeDeploymentService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 审批与审计网关服务：
 * 串联责任链规则进行风险分级，记录每笔 AI/人工操作，并在人工审批通过后真正触发远端执行。
 */
@Service
public class ApprovalGatewayService {

    private final List<PolicyRuleHandler> handlers;
    private final OpsApprovalAuditMapper auditMapper;
    private final NodeDeploymentService deploymentService;

    public ApprovalGatewayService(
            List<PolicyRuleHandler> handlers,
            OpsApprovalAuditMapper auditMapper,
            NodeDeploymentService deploymentService) {
        this.handlers = handlers.stream()
                .sorted(Comparator.comparingInt(PolicyRuleHandler::order))
                .toList();
        this.auditMapper = auditMapper;
        this.deploymentService = deploymentService;
    }

    public OpsApprovalAudit evaluateAndRecord(PolicyCheckRequest request) {
        PolicyDecision decision = PolicyDecision.pass();
        for (PolicyRuleHandler handler : handlers) {
            PolicyDecision res = handler.evaluate(request);
            if (res.decided()) {
                decision = res;
                break;
            }
        }

        OpsApprovalAudit audit = new OpsApprovalAudit();
        audit.setActionSource(request.actionSource() == null ? "AI_AGENT" : request.actionSource());
        audit.setToolName(request.toolName());
        audit.setTargetRef(request.targetRef());
        audit.setRiskLevel(decision.riskLevel());
        audit.setCommandPreview(request.commandPreview());
        audit.setReason(request.reason() != null ? request.reason() : decision.message());
        audit.setStatus(decision.status());
        audit.setExecutionOutput(decision.message());
        LocalDateTime now = LocalDateTime.now();
        audit.setCreatedAt(now);
        if (decision.status() != ApprovalStatus.PENDING) {
            audit.setReviewedAt(now);
            audit.setReviewer("POLICY_ENGINE");
        }
        auditMapper.insert(audit);
        return audit;
    }

    public List<OpsApprovalAudit> listAudits(ApprovalStatus status) {
        LambdaQueryWrapper<OpsApprovalAudit> qw = new LambdaQueryWrapper<OpsApprovalAudit>()
                .orderByDesc(OpsApprovalAudit::getId);
        if (status != null) {
            qw.eq(OpsApprovalAudit::getStatus, status);
        }
        return auditMapper.selectList(qw);
    }

    public OpsApprovalAudit getRequired(Long id) {
        OpsApprovalAudit audit = auditMapper.selectById(id);
        if (audit == null) {
            throw new BusinessException(404, "审批记录不存在: id=" + id);
        }
        return audit;
    }

    public OpsApprovalAudit approveAndExecute(Long auditId, String reviewer, String sshPassword) {
        OpsApprovalAudit audit = getRequired(auditId);
        if (audit.getStatus() != ApprovalStatus.PENDING) {
            throw new BusinessException("当前审批单状态为 " + audit.getStatus() + "，不可重复审批");
        }
        String reviewerName = (reviewer == null || reviewer.isBlank()) ? "admin" : reviewer.trim();
        audit.setReviewer(reviewerName);
        audit.setReviewedAt(LocalDateTime.now());

        // 若为 deploy_playbook 类型的待审批工单，审批通过后自动回调部署引擎真正执行
        if ("deploy_playbook".equals(audit.getToolName()) && audit.getTargetRef() != null
                && audit.getTargetRef().contains(":")) {
            String[] parts = audit.getTargetRef().split(":", 2);
            try {
                Long nodeId = Long.parseLong(parts[0].trim());
                String playbookCode = parts[1].trim();
                NodeDeployResult result = deploymentService.deploy(
                        nodeId,
                        new NodeDeployRequest(playbookCode, false, sshPassword, reviewerName)
                );
                audit.setStatus(result.success() ? ApprovalStatus.EXECUTED : ApprovalStatus.FAILED);
                audit.setExecutionOutput(result.output());
            } catch (Exception ex) {
                audit.setStatus(ApprovalStatus.FAILED);
                audit.setExecutionOutput("审批通过后执行失败: " + ex.getMessage());
            }
        } else {
            audit.setStatus(ApprovalStatus.EXECUTED);
            audit.setExecutionOutput("已由 " + reviewerName + " 审批通过并完成安全执行回执。");
        }

        auditMapper.updateById(audit);
        return audit;
    }

    public OpsApprovalAudit reject(Long auditId, String reviewer, String comment) {
        OpsApprovalAudit audit = getRequired(auditId);
        if (audit.getStatus() != ApprovalStatus.PENDING) {
            throw new BusinessException("当前审批单状态为 " + audit.getStatus() + "，无法驳回");
        }
        audit.setStatus(ApprovalStatus.REJECTED);
        audit.setReviewer(reviewer == null || reviewer.isBlank() ? "admin" : reviewer.trim());
        audit.setExecutionOutput(comment == null || comment.isBlank() ? "人工驳回高危操作" : comment);
        audit.setReviewedAt(LocalDateTime.now());
        auditMapper.updateById(audit);
        return audit;
    }
}
