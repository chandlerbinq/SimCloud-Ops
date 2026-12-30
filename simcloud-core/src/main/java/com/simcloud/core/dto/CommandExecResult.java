package com.simcloud.core.dto;

public record CommandExecResult(
        boolean success,
        int exitCode,
        String stdout,
        String stderr,
        long durationMs,
        boolean truncated
) {
    public static CommandExecResult fail(String stderr, long durationMs) {
        return new CommandExecResult(false, -1, "", stderr, durationMs, false);
    }
}
