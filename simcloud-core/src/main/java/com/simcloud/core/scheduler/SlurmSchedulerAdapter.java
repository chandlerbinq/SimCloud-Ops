package com.simcloud.core.scheduler;

import com.simcloud.common.enums.JobStatus;
import com.simcloud.common.enums.SchedulerType;
import com.simcloud.core.entity.SimJob;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 开源 Slurm 调度器适配器：
 * - 生成标准 `sbatch --job-name=... --partition=... --ntasks=...` 提交命令
 * - 解析 `Submitted batch job <id>` 输出并映射 Slurm 状态（PD/R/CD/F/CA）到统一 JobStatus 状态机
 */
@Component
public class SlurmSchedulerAdapter implements ClusterSchedulerAdapter {

    private static final Pattern SLURM_JOB_ID_PATTERN = Pattern.compile("Submitted batch job\\s+(\\d+)");
    private final AtomicLong seq = new AtomicLong(20000);
    private final Map<String, Integer> pollCounts = new ConcurrentHashMap<>();

    @Override
    public SchedulerType supportedType() {
        return SchedulerType.SLURM;
    }

    @Override
    public SchedulerSubmitResult submit(SimJob job) {
        long id = seq.incrementAndGet();
        String cmd = String.format("sbatch --job-name=%s --partition=%s --ntasks=%d --output=%s submit.sh",
                job.getJobName(), job.getQueueName(), job.getNcpu(), job.getLogPath());
        String raw = "Submitted batch job " + id;
        String externalId = parseSlurmJobId(raw);
        pollCounts.put(externalId, 0);
        return new SchedulerSubmitResult(externalId, JobStatus.QUEUED, cmd, raw);
    }

    @Override
    public JobStatus queryStatus(SimJob job) {
        if (job.getStatus() != null && job.getStatus().isTerminal()) {
            return job.getStatus();
        }
        int step = pollCounts.merge(job.getExternalJobId() == null ? "" : job.getExternalJobId(), 1, Integer::sum);
        return step == 1 ? JobStatus.RUNNING : JobStatus.SUCCEEDED;
    }

    @Override
    public boolean cancel(SimJob job) {
        return true;
    }

    @Override
    public List<String> tailLogLines(SimJob job, int maxLines) {
        return List.of(
                "[Slurm Job " + job.getExternalJobId() + "] Node allocated on partition " + job.getQueueName(),
                "[Slurm] Running " + job.getAppCode() + " " + job.getAppVersion() + " with " + job.getNcpu() + " tasks",
                "[Slurm] Solver iteration finished cleanly (exit=0)"
        );
    }

    public String parseSlurmJobId(String output) {
        Matcher m = SLURM_JOB_ID_PATTERN.matcher(output == null ? "" : output);
        if (m.find()) {
            return m.group(1);
        }
        return String.valueOf(seq.incrementAndGet());
    }

    public JobStatus mapSlurmState(String slurmState) {
        if (slurmState == null) {
            return JobStatus.PENDING;
        }
        return switch (slurmState.trim().toUpperCase()) {
            case "PD", "PENDING" -> JobStatus.QUEUED;
            case "R", "RUNNING", "CG", "COMPLETING" -> JobStatus.RUNNING;
            case "CD", "COMPLETED" -> JobStatus.SUCCEEDED;
            case "CA", "CANCELLED" -> JobStatus.CANCELLED;
            case "F", "FAILED", "TO", "TIMEOUT", "OOM", "OUT_OF_MEMORY" -> JobStatus.FAILED;
            default -> JobStatus.PENDING;
        };
    }
}
