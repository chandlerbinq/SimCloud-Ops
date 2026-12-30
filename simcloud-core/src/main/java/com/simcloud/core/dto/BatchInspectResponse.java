package com.simcloud.core.dto;

import java.util.List;

public record BatchInspectResponse(
        int totalNodes,
        int onlineCount,
        int degradedCount,
        int offlineCount,
        long totalDurationMs,
        List<NodeInspectReport> reports
) {
}
