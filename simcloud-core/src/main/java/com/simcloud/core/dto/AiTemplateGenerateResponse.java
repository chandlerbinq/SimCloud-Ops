package com.simcloud.core.dto;

import com.simcloud.common.enums.SchedulerType;

public record AiTemplateGenerateResponse(
        String providerMode,
        String appCode,
        String appName,
        String category,
        SchedulerType schedulerType,
        String schemaYaml,
        String scriptTemplate,
        boolean syntaxValidated
) {
}
