package com.simcloud.core.dto;

import com.simcloud.common.enums.DesktopProtocol;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record DesktopSessionCreateRequest(
        @NotNull(message = "目标节点 ID 不能为空") Long nodeId,
        DesktopProtocol protocol,
        String ownerUser,
        @Min(5) @Max(480) Integer ttlMinutes
) {
}
