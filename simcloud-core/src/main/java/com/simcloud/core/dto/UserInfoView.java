package com.simcloud.core.dto;

import com.simcloud.common.enums.UserRole;

import java.time.LocalDateTime;

public record UserInfoView(
        Long id,
        String username,
        String displayName,
        UserRole role,
        Boolean enabled,
        LocalDateTime createdAt
) {
}
