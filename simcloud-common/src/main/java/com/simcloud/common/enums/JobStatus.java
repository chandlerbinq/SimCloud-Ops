package com.simcloud.common.enums;

public enum JobStatus {
    PENDING,
    QUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED;

    public boolean isTerminal() {
        return this == SUCCEEDED || this == FAILED || this == CANCELLED;
    }

    public boolean canTransitionTo(JobStatus target) {
        if (this == target) {
            return true;
        }
        return switch (this) {
            case PENDING -> target == QUEUED || target == RUNNING || target == FAILED || target == CANCELLED;
            case QUEUED -> target == RUNNING || target == SUCCEEDED || target == FAILED || target == CANCELLED;
            case RUNNING -> target == SUCCEEDED || target == FAILED || target == CANCELLED;
            case SUCCEEDED, FAILED, CANCELLED -> false;
        };
    }
}
