package com.simcloud.core.policy;

import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.RiskLevel;

public record PolicyDecision(
        boolean decided,
        RiskLevel riskLevel,
        ApprovalStatus status,
        String message
) {
    public static PolicyDecision pass() {
        return new PolicyDecision(false, RiskLevel.LOW, ApprovalStatus.AUTO_APPROVED, "");
    }

    public static PolicyDecision decide(RiskLevel riskLevel, ApprovalStatus status, String message) {
        return new PolicyDecision(true, riskLevel, status, message);
    }
}
