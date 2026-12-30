package com.simcloud.core.cae;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.JobStatus;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.JobSubmitRequest;
import com.simcloud.core.dto.ScriptPreviewResult;
import com.simcloud.core.entity.SimJob;
import com.simcloud.core.mapper.SimJobMapper;
import com.simcloud.core.scheduler.ClusterSchedulerAdapter;
import com.simcloud.core.scheduler.SchedulerAdapterRouter;
import com.simcloud.core.scheduler.SchedulerSubmitResult;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 仿真作业全生命周期服务：
 * - 基于 jobKey 的幂等提交防重（进程内锁 + 数据库唯一索引双保险）
 * - 严格的 JobStatus 状态机流转守卫（禁止终态回退）
 * - 委托策略模式调度器完成提交、状态同步、取消与日志读取
 */
@Service
public class SimJobService {

    private final SimJobMapper jobMapper;
    private final AppTemplateEngineService templateEngine;
    private final SchedulerAdapterRouter schedulerRouter;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, Object> idempotencyLocks = new ConcurrentHashMap<>();

    public SimJobService(
            SimJobMapper jobMapper,
            AppTemplateEngineService templateEngine,
            SchedulerAdapterRouter schedulerRouter,
            ObjectMapper objectMapper) {
        this.jobMapper = jobMapper;
        this.templateEngine = templateEngine;
        this.schedulerRouter = schedulerRouter;
        this.objectMapper = objectMapper;
    }

    public List<SimJob> listAll() {
        return jobMapper.selectList(new LambdaQueryWrapper<SimJob>().orderByDesc(SimJob::getId));
    }

    public SimJob getRequired(Long id) {
        SimJob job = jobMapper.selectById(id);
        if (job == null) {
            throw new BusinessException(404, "仿真作业不存在: id=" + id);
        }
        return job;
    }

    public SimJob submit(JobSubmitRequest request) {
        String jobKey = (request.jobKey() == null || request.jobKey().isBlank())
                ? "job-" + UUID.randomUUID().toString().substring(0, 8)
                : request.jobKey().trim();

        Object lock = idempotencyLocks.computeIfAbsent(jobKey, k -> new Object());
        try {
            synchronized (lock) {
                SimJob existing = jobMapper.selectOne(new LambdaQueryWrapper<SimJob>()
                        .eq(SimJob::getJobKey, jobKey));
                if (existing != null) {
                    return existing;
                }

                ScriptPreviewResult preview = templateEngine.validateAndRender(request);
                String jobName = preview.resolvedParams().getOrDefault("JOB_NAME", preview.appCode() + "_run");
                String queue = preview.resolvedParams().getOrDefault("QUEUE", "normal");
                String memArch = preview.resolvedParams().getOrDefault("MEMARC", "Sequential");
                int ncpu = parseIntOrDefault(preview.resolvedParams().get("NCPU"), 1);
                String workDir = preview.resolvedParams().getOrDefault("CASE_DIR", "/tmp/simcloud-hpcdata/cases/" + jobKey);

                SimJob job = new SimJob();
                job.setJobKey(jobKey);
                job.setJobName(jobName);
                job.setAppCode(preview.appCode());
                job.setAppVersion(preview.appVersion());
                job.setSchedulerType(preview.schedulerType());
                job.setQueueName(queue);
                job.setNcpu(ncpu);
                job.setMemArch(memArch);
                job.setConsoleSupport(Boolean.TRUE.equals(request.consoleSupport()));
                job.setStatus(JobStatus.PENDING);
                job.setRenderedScript(preview.renderedScript());
                job.setWorkDir(workDir);
                job.setLogPath(workDir + "/" + jobName + ".out");
                job.setSubmittedBy(request.submittedBy() == null || request.submittedBy().isBlank() ? "admin" : request.submittedBy());
                try {
                    job.setParamsJson(objectMapper.writeValueAsString(preview.resolvedParams()));
                } catch (Exception ignored) {
                    job.setParamsJson("{}");
                }
                LocalDateTime now = LocalDateTime.now();
                job.setCreatedAt(now);
                job.setUpdatedAt(now);
                jobMapper.insert(job);

                ClusterSchedulerAdapter adapter = schedulerRouter.resolve(job.getSchedulerType());
                SchedulerSubmitResult submitResult = adapter.submit(job);
                job.setExternalJobId(submitResult.externalJobId());
                transitionStatus(job, submitResult.initialStatus(), null);
                return job;
            }
        } finally {
            idempotencyLocks.remove(jobKey, lock);
        }
    }

    public SimJob syncStatus(Long id) {
        SimJob job = getRequired(id);
        if (job.getStatus().isTerminal()) {
            return job;
        }
        ClusterSchedulerAdapter adapter = schedulerRouter.resolve(job.getSchedulerType());
        JobStatus remoteStatus = adapter.queryStatus(job);
        String errMsg = remoteStatus == JobStatus.FAILED
                ? "调度器回报作业失败，请查看 .out 求解日志或调用 AI 排障助手分析根因"
                : null;
        transitionStatus(job, remoteStatus, errMsg);
        return job;
    }

    public SimJob cancel(Long id) {
        SimJob job = getRequired(id);
        if (job.getStatus().isTerminal()) {
            throw new BusinessException("作业已处于终态 (" + job.getStatus() + ")，无法取消");
        }
        ClusterSchedulerAdapter adapter = schedulerRouter.resolve(job.getSchedulerType());
        adapter.cancel(job);
        transitionStatus(job, JobStatus.CANCELLED, "用户手动取消作业");
        return job;
    }

    public List<String> getLogLines(Long id, int maxLines) {
        SimJob job = getRequired(id);
        ClusterSchedulerAdapter adapter = schedulerRouter.resolve(job.getSchedulerType());
        return adapter.tailLogLines(job, maxLines);
    }

    private void transitionStatus(SimJob job, JobStatus target, String errorMessage) {
        JobStatus current = job.getStatus();
        if (!current.canTransitionTo(target)) {
            throw new BusinessException("非法作业状态迁移: " + current + " -> " + target);
        }
        job.setStatus(target);
        if (errorMessage != null) {
            job.setErrorMessage(errorMessage);
        }
        job.setUpdatedAt(LocalDateTime.now());
        jobMapper.updateById(job);
    }

    private int parseIntOrDefault(String raw, int defaultVal) {
        if (raw == null || raw.isBlank()) {
            return defaultVal;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return defaultVal;
        }
    }
}
