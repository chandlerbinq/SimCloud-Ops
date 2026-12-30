package com.simcloud.core.dto;

import java.util.List;

public record AiDiagnoseRequest(
        String symptom,
        Long nodeId,
        Long jobId,
        boolean proposeRemediation
) {
}
