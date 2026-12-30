package com.simcloud.core.dto;

import com.simcloud.common.enums.UserRole;

public record LoginResponse(
        String token,
        long expiresInSeconds,
        Long userId,
        String username,
        String displayName,
        UserRole role
) {
}
