package com.simcloud.core.dto;

import java.time.LocalDateTime;

public record NodeDeployResult(
        Long nodeId,
        String nodeName,
        String playbookCode,
        boolean dryRun,
        boolean success,
        int exitCode,
        String scriptPreview,
        String rollbackPreview,
        String output,
        Long auditId,
        LocalDateTime executedAt
) {
}
