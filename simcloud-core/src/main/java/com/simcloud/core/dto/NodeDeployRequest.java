package com.simcloud.core.dto;

import jakarta.validation.constraints.NotBlank;

public record NodeDeployRequest(
        @NotBlank(message = "剧本编码不能为空") String playbookCode,
        boolean dryRun,
        String sshPassword,
        String operator
) {
}
