package com.simcloud.core.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record JobSubmitRequest(
        String jobKey,
        @NotBlank(message = "应用编码不能为空") String appCode,
        @NotBlank(message = "软件版本不能为空") String appVersion,
        Boolean consoleSupport,
        String submittedBy,
        Map<String, String> params
) {
}
