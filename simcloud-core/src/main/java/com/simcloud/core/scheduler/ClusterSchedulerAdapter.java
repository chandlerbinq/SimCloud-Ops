package com.simcloud.core.scheduler;

import com.simcloud.common.enums.JobStatus;
import com.simcloud.common.enums.SchedulerType;
import com.simcloud.core.entity.SimJob;

import java.util.List;

/**
 * 集群调度器策略接口：
 * 屏蔽 Slurm / LSF / JSS / PBS 底层命令与状态码差异，上层作业服务完全面向接口编程。
 */
public interface ClusterSchedulerAdapter {

    SchedulerType supportedType();

    SchedulerSubmitResult submit(SimJob job);

    JobStatus queryStatus(SimJob job);

    boolean cancel(SimJob job);

    List<String> tailLogLines(SimJob job, int maxLines);
}
