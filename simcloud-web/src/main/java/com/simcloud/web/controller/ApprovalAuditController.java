package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.UserRole;
import com.simcloud.core.auth.AuthContext;
import com.simcloud.core.auth.RequireRole;
import com.simcloud.core.entity.OpsApprovalAudit;
import com.simcloud.core.policy.ApprovalGatewayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "高危操作审批与审计网关", description = "查看审批待办、人工放行/驳回高危变更及全链路审计记录")
@RestController
@RequestMapping("/api/v1/approvals")
public class ApprovalAuditController {

    private final ApprovalGatewayService approvalGateway;

    public ApprovalAuditController(ApprovalGatewayService approvalGateway) {
        this.approvalGateway = approvalGateway;
    }

    @Operation(summary = "查询审批与审计记录（支持按状态筛选如 PENDING）")
    @GetMapping
    public ApiResponse<List<OpsApprovalAudit>> listAudits(
            @RequestParam(required = false) ApprovalStatus status) {
        return ApiResponse.ok(approvalGateway.listAudits(status));
    }

    @Operation(summary = "审批通过并触发远端执行（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @PostMapping("/{id}/approve")
    public ApiResponse<OpsApprovalAudit> approve(
            @PathVariable Long id,
            @RequestParam(defaultValue = "admin") String reviewer,
            @RequestHeader(value = "X-SSH-Credential", required = false) String sshPassword) {
        String actualReviewer = AuthContext.currentUsernameOrDefault(reviewer);
        return ApiResponse.ok("已审批通过并执行", approvalGateway.approveAndExecute(id, actualReviewer, sshPassword));
    }

    @Operation(summary = "驳回高危操作申请（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @PostMapping("/{id}/reject")
    public ApiResponse<OpsApprovalAudit> reject(
            @PathVariable Long id,
            @RequestParam(defaultValue = "admin") String reviewer,
            @RequestParam(required = false) String comment) {
        String actualReviewer = AuthContext.currentUsernameOrDefault(reviewer);
        return ApiResponse.ok("已驳回高危操作", approvalGateway.reject(id, actualReviewer, comment));
    }
}
