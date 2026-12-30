package com.simcloud.core.dto;

import com.simcloud.common.enums.DesktopProtocol;

import java.time.LocalDateTime;

public record DesktopSessionTicket(
        Long id,
        String sessionKey,
        Long nodeId,
        String nodeName,
        DesktopProtocol protocol,
        String ownerUser,
        String status,
        String guacamoleToken,
        String launchUrl,
        LocalDateTime expiresAt,
        LocalDateTime lastHeartbeatAt
) {
}
