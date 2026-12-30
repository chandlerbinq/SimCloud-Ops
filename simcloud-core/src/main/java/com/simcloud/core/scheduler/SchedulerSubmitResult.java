package com.simcloud.core.scheduler;

import com.simcloud.common.enums.JobStatus;

public record SchedulerSubmitResult(
        String externalJobId,
        JobStatus initialStatus,
        String submitCommand,
        String rawResponse
) {
}
