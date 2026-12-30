package com.simcloud.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.RiskLevel;

import java.time.LocalDateTime;

@TableName("ops_approval_audit")
public class OpsApprovalAudit {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String actionSource;
    private String toolName;
    private String targetRef;
    private RiskLevel riskLevel;
    private String commandPreview;
    private String reason;
    private ApprovalStatus status;
    private String reviewer;
    private String executionOutput;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getActionSource() { return actionSource; }
    public void setActionSource(String actionSource) { this.actionSource = actionSource; }
    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }
    public String getTargetRef() { return targetRef; }
    public void setTargetRef(String targetRef) { this.targetRef = targetRef; }
    public RiskLevel getRiskLevel() { return riskLevel; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }
    public String getCommandPreview() { return commandPreview; }
    public void setCommandPreview(String commandPreview) { this.commandPreview = commandPreview; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public ApprovalStatus getStatus() { return status; }
    public void setStatus(ApprovalStatus status) { this.status = status; }
    public String getReviewer() { return reviewer; }
    public void setReviewer(String reviewer) { this.reviewer = reviewer; }
    public String getExecutionOutput() { return executionOutput; }
    public void setExecutionOutput(String executionOutput) { this.executionOutput = executionOutput; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
}
