package com.simcloud.core.dto;

import java.util.List;

public record AiDiagnoseResponse(
        String providerMode,
        String summary,
        String rootCause,
        List<String> remediationSteps,
        List<SopSearchHit> matchedSops,
        List<String> toolTrace,
        Long pendingApprovalId
) {
}
