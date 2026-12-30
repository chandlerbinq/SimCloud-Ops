package com.simcloud.core.scheduler;

import com.simcloud.common.enums.JobStatus;
import com.simcloud.common.enums.SchedulerType;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.entity.ClusterNode;
import com.simcloud.core.entity.SimJob;
import com.simcloud.core.remote.RemoteCommandExecutor;
import com.simcloud.core.remote.RemoteExecutorRouter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Slurm 调度器适配器，支持两种运行模式：
 * - mock：内存模拟，用于离线开发与自动化测试（默认）
 * - ssh：通过 OpenSSH 在真实 Slurm 控制器上执行 sbatch / sacct / squeue / scancel / tail
 */
@Component
public class SlurmSchedulerAdapter implements ClusterSchedulerAdapter {

    private static final Pattern SLURM_JOB_ID_PATTERN = Pattern.compile("Submitted batch job\\s+(\\d+)");
    private static final Pattern PARSEABLE_JOB_ID_PATTERN = Pattern.compile("^(\\d+)(?:;.*)?$");

    private final AtomicLong seq = new AtomicLong(20000);
    private final Map<String, Integer> pollCounts = new ConcurrentHashMap<>();

    private final String mode;
    private final String host;
    private final int port;
    private final String user;
    private final String keyPath;
    private final String defaultPartition;
    private final String defaultWorkDir;
    private final int commandTimeoutSeconds;
    private final RemoteExecutorRouter remoteExecutorRouter;

    public SlurmSchedulerAdapter(
            @Value("${simcloud.scheduler.slurm.mode:mock}") String mode,
            @Value("${simcloud.scheduler.slurm.host:}") String host,
            @Value("${simcloud.scheduler.slurm.port:22}") int port,
            @Value("${simcloud.scheduler.slurm.user:root}") String user,
            @Value("${simcloud.scheduler.slurm.key-path:}") String keyPath,
            @Value("${simcloud.scheduler.slurm.partition:batch}") String defaultPartition,
            @Value("${simcloud.scheduler.slurm.work-dir:/data/slurm-smoke}") String defaultWorkDir,
            @Value("${simcloud.scheduler.slurm.command-timeout-seconds:30}") int commandTimeoutSeconds,
            RemoteExecutorRouter remoteExecutorRouter) {
        this.mode = mode == null ? "mock" : mode.trim().toLowerCase(Locale.ROOT);
        this.host = host == null ? "" : host.trim();
        this.port = port <= 0 ? 22 : port;
        this.user = (user == null || user.isBlank()) ? "root" : user.trim();
        this.keyPath = keyPath == null ? "" : keyPath.trim();
        this.defaultPartition = (defaultPartition == null || defaultPartition.isBlank()) ? "batch" : defaultPartition.trim();
        this.defaultWorkDir = (defaultWorkDir == null || defaultWorkDir.isBlank()) ? "/data/slurm-smoke" : defaultWorkDir.trim();
        this.commandTimeoutSeconds = Math.max(commandTimeoutSeconds, 5);
        this.remoteExecutorRouter = remoteExecutorRouter;
    }

    public boolean isSshMode() {
        return "ssh".equals(mode);
    }

    @Override
    public SchedulerType supportedType() {
        return SchedulerType.SLURM;
    }

    @Override
    public SchedulerSubmitResult submit(SimJob job) {
        if (!isSshMode()) {
            return submitMock(job);
        }

        String partition = isBlank(job.getQueueName()) ? defaultPartition : job.getQueueName().trim();
        String workDir = isBlank(job.getWorkDir()) ? defaultWorkDir : job.getWorkDir().trim();
        String jobName = isBlank(job.getJobName()) ? "simcloud-job" : job.getJobName().trim();
        String logPath = isBlank(job.getLogPath())
                ? workDir + "/" + jobName + ".out"
                : job.getLogPath().trim();
        String scriptPath = workDir + "/.simcloud-job-" + (job.getId() == null ? System.currentTimeMillis() : job.getId()) + ".sh";
        int ncpu = job.getNcpu() == null || job.getNcpu() < 1 ? 1 : job.getNcpu();

        String script = job.getRenderedScript() == null ? "" : job.getRenderedScript();
        String scriptB64 = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_8));

        String submitCommand = "sbatch --parsable --job-name=" + sh(jobName)
                + " --partition=" + sh(partition)
                + " --ntasks=1 --cpus-per-task=" + ncpu
                + " --chdir=" + sh(workDir)
                + " --output=" + sh(logPath)
                + " " + sh(scriptPath);

        String remoteScript = String.join("\n",
                "set -euo pipefail",
                "mkdir -p " + sh(workDir),
                "printf '%s' " + sh(scriptB64) + " | base64 -d > " + sh(scriptPath),
                "chmod +x " + sh(scriptPath),
                "cd " + sh(workDir),
                submitCommand
        );

        CommandExecResult result = executeRemote(remoteScript, "提交 Slurm 作业");
        if (result == null || !result.success()) {
            throw new BusinessException("Slurm 作业提交失败: " + failureDetail(result));
        }
        String raw = result.stdout() == null ? "" : result.stdout().trim();
        String externalId = extractSlurmJobId(raw);
        if (externalId == null) {
            throw new BusinessException("无法从 Slurm 输出解析作业号: " + raw);
        }
        pollCounts.put(externalId, 0);
        return new SchedulerSubmitResult(externalId, JobStatus.QUEUED, submitCommand, raw);
    }

    private SchedulerSubmitResult submitMock(SimJob job) {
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
        if (!isSshMode()) {
            if (job.getStatus() != null && job.getStatus().isTerminal()) {
                return job.getStatus();
            }
            int step = pollCounts.merge(job.getExternalJobId() == null ? "" : job.getExternalJobId(), 1, Integer::sum);
            return step == 1 ? JobStatus.RUNNING : JobStatus.SUCCEEDED;
        }

        String externalId = job.getExternalJobId();
        if (isBlank(externalId)) {
            return job.getStatus() == null ? JobStatus.PENDING : job.getStatus();
        }
        String idArg = sh(externalId.trim());
        String remoteScript = "state=$(sacct -j " + idArg
                + " -n -P --format=State 2>/dev/null | head -n 1 | cut -d'|' -f1 | tr -d ' +')\n"
                + "if [ -z \"$state\" ]; then state=$(squeue -h -j " + idArg
                + " -o %T 2>/dev/null | head -n 1 | tr -d ' '); fi\n"
                + "printf '%s' \"$state\"";

        CommandExecResult result = executeRemote(remoteScript, "查询 Slurm 作业状态");
        if (result == null || !result.success()) {
            throw new BusinessException("Slurm 状态查询失败: " + failureDetail(result));
        }
        String rawState = result.stdout() == null ? "" : result.stdout().trim();
        if (rawState.isBlank()) {
            return job.getStatus() == null ? JobStatus.PENDING : job.getStatus();
        }
        return mapSlurmState(normalizeState(rawState));
    }

    @Override
    public boolean cancel(SimJob job) {
        if (!isSshMode()) {
            return true;
        }
        if (isBlank(job.getExternalJobId())) {
            return true;
        }
        CommandExecResult result = executeRemote("scancel " + sh(job.getExternalJobId().trim()), "取消 Slurm 作业");
        if (result == null || !result.success()) {
            throw new BusinessException("Slurm 取消作业失败: " + failureDetail(result));
        }
        return true;
    }

    @Override
    public List<String> tailLogLines(SimJob job, int maxLines) {
        if (!isSshMode()) {
            return List.of(
                    "[Slurm Job " + job.getExternalJobId() + "] Node allocated on partition " + job.getQueueName(),
                    "[Slurm] Running " + job.getAppCode() + " " + job.getAppVersion() + " with " + job.getNcpu() + " tasks",
                    "[Slurm] Solver iteration finished cleanly (exit=0)"
            );
        }
        if (isBlank(job.getLogPath())) {
            return List.of();
        }
        int lines = Math.max(1, maxLines);
        String remoteScript = "if [ -f " + sh(job.getLogPath().trim()) + " ]; then tail -n " + lines + " "
                + sh(job.getLogPath().trim()) + "; fi";
        CommandExecResult result = executeRemote(remoteScript, "读取 Slurm 作业日志");
        if (result == null || !result.success()) {
            return List.of("读取 Slurm 日志失败: " + failureDetail(result));
        }
        String out = result.stdout() == null ? "" : result.stdout();
        if (out.isBlank()) {
            return List.of();
        }
        return List.of(out.split("\\R"));
    }

    private CommandExecResult executeRemote(String command, String action) {
        if (isBlank(host)) {
            throw new BusinessException(action + "失败：未配置 Slurm SSH 主机（simcloud.scheduler.slurm.host / SIMCLOUD_SLURM_HOST）");
        }
        ClusterNode node = new ClusterNode();
        node.setName("slurm-controller");
        node.setHost(host);
        node.setSshPort(port);
        node.setSshUser(user);
        node.setAuthMode("PRIVATE_KEY");
        try {
            RemoteCommandExecutor executor = remoteExecutorRouter.resolve("PRIVATE_KEY");
            return executor.execute(node, keyPath, command, commandTimeoutSeconds);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(action + "失败: " + ex.getMessage());
        }
    }

    private String failureDetail(CommandExecResult result) {
        if (result == null) {
            return "远端执行无返回";
        }
        String detail = result.stderr();
        if (isBlank(detail)) {
            detail = result.stdout();
        }
        if (isBlank(detail)) {
            detail = "exitCode=" + result.exitCode();
        }
        detail = detail.trim();
        return detail.length() > 500 ? detail.substring(0, 500) : detail;
    }

    private String normalizeState(String raw) {
        String s = raw.trim().toUpperCase(Locale.ROOT);
        int nl = s.indexOf('\n');
        if (nl >= 0) {
            s = s.substring(0, nl).trim();
        }
        if (s.endsWith("+")) {
            s = s.substring(0, s.length() - 1);
        }
        int space = s.indexOf(' ');
        if (space > 0) {
            s = s.substring(0, space);
        }
        return s;
    }

    private String extractSlurmJobId(String output) {
        if (output == null) {
            return null;
        }
        for (String line : output.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Matcher parseable = PARSEABLE_JOB_ID_PATTERN.matcher(trimmed);
            if (parseable.matches()) {
                return parseable.group(1);
            }
            Matcher matcher = SLURM_JOB_ID_PATTERN.matcher(trimmed);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return null;
    }

    public String parseSlurmJobId(String output) {
        String parsed = extractSlurmJobId(output);
        return parsed != null ? parsed : String.valueOf(seq.incrementAndGet());
    }

    public JobStatus mapSlurmState(String slurmState) {
        if (slurmState == null || slurmState.isBlank()) {
            return JobStatus.PENDING;
        }
        String state = normalizeState(slurmState);
        if (state.startsWith("CANCELLED")) {
            return JobStatus.CANCELLED;
        }
        if (state.startsWith("COMPLETED")) {
            return JobStatus.SUCCEEDED;
        }
        return switch (state) {
            case "PD", "PENDING", "REQUEUED", "RESV_DEL_HOLD", "REQUEUE_HOLD" -> JobStatus.QUEUED;
            case "R", "RUNNING", "CG", "COMPLETING", "S", "SUSPENDED", "ST", "CONFIGURING" -> JobStatus.RUNNING;
            case "CD" -> JobStatus.SUCCEEDED;
            case "CA" -> JobStatus.CANCELLED;
            case "F", "FAILED", "TO", "TIMEOUT", "OOM", "OUT_OF_MEMORY",
                 "BF", "BOOT_FAIL", "DL", "DEADLINE", "NF", "NODE_FAIL",
                 "PR", "PREEMPTED", "RV", "REVOKED", "SE", "SPECIAL_EXIT" -> JobStatus.FAILED;
            default -> JobStatus.PENDING;
        };
    }

    private String sh(String value) {
        String v = value == null ? "" : value;
        return "'" + v.replace("'", "'\\''") + "'";
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
