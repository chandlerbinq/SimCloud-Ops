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
 * LSF / JSS 风格模拟调度器适配器：
 * - 还原现场常见的 `jsubmit -J ... -q ... -n ...` 提交格式与 `Job <10001> is submitted to queue <cfd>` 正则提取逻辑
 * - 每次 sync 推进状态（QUEUED -> RUNNING -> SUCCEEDED；若作业名含 diverge/fail 则模拟发散或 License 超时失败，供阶段 4 AI 诊断）
 */
@Component
public class MockLsfSchedulerAdapter implements ClusterSchedulerAdapter {

    private static final Pattern LSF_JOB_ID_PATTERN = Pattern.compile("Job\\s+<(\\d+)>");
    private final AtomicLong idSeq = new AtomicLong(10000);
    private final Map<String, Integer> pollCounts = new ConcurrentHashMap<>();

    @Override
    public SchedulerType supportedType() {
        return SchedulerType.MOCK_LSF;
    }

    @Override
    public SchedulerSubmitResult submit(SimJob job) {
        long generatedId = idSeq.incrementAndGet();
        String spanOpt = "SMP".equalsIgnoreCase(job.getMemArch()) ? "-R span[hosts=1]" : "";
        String cmd = String.format("jsubmit -B -N -J %s -q %s -n %d %s -o %s submit.sh",
                job.getJobName(), job.getQueueName(), job.getNcpu(), spanOpt, job.getLogPath())
                .replaceAll("\\s+", " ").trim();
        String raw = String.format("Job <%d> is submitted to queue <%s>.", generatedId, job.getQueueName());
        String externalId = parseJobId(raw);
        pollCounts.put(externalId, 0);
        return new SchedulerSubmitResult(externalId, JobStatus.QUEUED, cmd, raw);
    }

    @Override
    public JobStatus queryStatus(SimJob job) {
        if (job.getStatus() != null && job.getStatus().isTerminal()) {
            return job.getStatus();
        }
        String extId = job.getExternalJobId();
        int step = pollCounts.merge(extId == null ? "" : extId, 1, Integer::sum);
        if (step == 1) {
            return JobStatus.RUNNING;
        }
        String name = job.getJobName() == null ? "" : job.getJobName().toLowerCase();
        if (name.contains("diverge") || name.contains("fail") || name.contains("license")) {
            return JobStatus.FAILED;
        }
        return JobStatus.SUCCEEDED;
    }

    @Override
    public boolean cancel(SimJob job) {
        return true;
    }

    @Override
    public List<String> tailLogLines(SimJob job, int maxLines) {
        String name = job.getJobName() == null ? "" : job.getJobName().toLowerCase();
        List<String> lines;
        if (name.contains("license")) {
            lines = List.of(
                    "[SimCloud-Ops] Launching " + job.getJobName() + " (" + job.getAppCode() + " " + job.getAppVersion() + ")",
                    "Allocating " + job.getNcpu() + " cores on queue " + job.getQueueName() + " (" + job.getMemArch() + ")",
                    "Checking FlexNet license server 1055@license-srv-01...",
                    "ERROR: Failover feature checkout failed: Connection timed out (-96,7)",
                    "FATAL: Solver exited with code 102 due to license unavailable."
            );
        } else if (name.contains("diverge") || name.contains("fail")) {
            lines = List.of(
                    "[SimCloud-Ops] Launching " + job.getJobName() + " (" + job.getAppCode() + " " + job.getAppVersion() + ")",
                    "MPI initialized with " + job.getNcpu() + " ranks (" + job.getMemArch() + ")",
                    "Time = 1, Courant Number mean: 0.42 max: 1.85",
                    "Time = 2, Courant Number mean: 12.6 max: 84.3",
                    "FOAM FATAL ERROR: Floating point exception (solution diverged, residual = NaN). Suggested action: reduce deltaT or check mesh quality."
            );
        } else {
            lines = List.of(
                    "[SimCloud-Ops] Launching " + job.getJobName() + " (" + job.getAppCode() + " " + job.getAppVersion() + ")",
                    "Isolated environment loaded: /opt/openfoam/" + job.getAppVersion() + "/etc/bashrc",
                    "Time = 10, Ux Initial residual = 0.0124, Final residual = 0.00081",
                    "Time = 50, Ux Initial residual = 0.00042, Final residual = 2.1e-05",
                    "Time = 100, SIMPLE solution converged in 100 iterations.",
                    "End"
            );
        }
        if (maxLines > 0 && lines.size() > maxLines) {
            return lines.subList(lines.size() - maxLines, lines.size());
        }
        return lines;
    }

    public String parseJobId(String rawOutput) {
        Matcher matcher = LSF_JOB_ID_PATTERN.matcher(rawOutput == null ? "" : rawOutput);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return String.valueOf(idSeq.incrementAndGet());
    }
}
