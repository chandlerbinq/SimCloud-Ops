package com.simcloud.core.dto;

import com.simcloud.common.enums.NodeStatus;

import java.time.LocalDateTime;
import java.util.List;

public record NodeInspectReport(
        Long nodeId,
        String nodeName,
        String host,
        NodeStatus status,
        String osInfo,
        double cpuUsage,
        double memUsage,
        double diskUsage,
        String gpuSummary,
        boolean desktopPortReachable,
        boolean desktopServiceActive,
        List<String> alerts,
        long durationMs,
        String executedByThread,
        LocalDateTime inspectedAt
) {
}
