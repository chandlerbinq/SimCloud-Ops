package com.simcloud.core.ops;

import com.simcloud.common.enums.RiskLevel;

public record DeployPlaybook(
        String code,
        String name,
        String version,
        RiskLevel riskLevel,
        String description,
        String script,
        String rollbackScript
) {
}
