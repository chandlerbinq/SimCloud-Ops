package com.simcloud.core.policy;

import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.RiskLevel;

public record PolicyCheckRequest(
        String actionSource,
        String toolName,
        String targetRef,
        String commandPreview,
        String reason
) {
}
