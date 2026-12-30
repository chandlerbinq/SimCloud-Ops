package com.simcloud.core.dto;

import com.simcloud.common.enums.SchedulerType;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record AiTemplateGenerateRequest(
        @NotBlank(message = "应用名称不能为空") String appName,
        String appCode,
        String category,
        SchedulerType schedulerType,
        List<String> versions,
        String installDir,
        String requirement
) {
}
