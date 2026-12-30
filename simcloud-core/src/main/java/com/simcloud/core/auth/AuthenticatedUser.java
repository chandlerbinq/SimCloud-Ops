package com.simcloud.core.auth;

import com.simcloud.common.enums.UserRole;

public record AuthenticatedUser(
        Long userId,
        String username,
        String displayName,
        UserRole role
) {
    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
