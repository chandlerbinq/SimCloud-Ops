package com.simcloud.core.auth;

public final class AuthContext {

    private static final ThreadLocal<AuthenticatedUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(AuthenticatedUser user) {
        HOLDER.set(user);
    }

    public static AuthenticatedUser get() {
        return HOLDER.get();
    }

    public static String currentUsernameOrDefault(String fallback) {
        AuthenticatedUser user = HOLDER.get();
        return user != null ? user.username() : fallback;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
