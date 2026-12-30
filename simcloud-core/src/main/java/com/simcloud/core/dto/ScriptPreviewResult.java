package com.simcloud.core.dto;

import com.simcloud.common.enums.SchedulerType;

import java.util.List;
import java.util.Map;

public record ScriptPreviewResult(
        boolean valid,
        String appCode,
        String appVersion,
        SchedulerType schedulerType,
        Map<String, String> resolvedParams,
        String renderedScript,
        String schedulerCommandPreview,
        List<String> warnings
) {
}
