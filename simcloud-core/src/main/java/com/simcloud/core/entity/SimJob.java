package com.simcloud.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.simcloud.common.enums.JobStatus;
import com.simcloud.common.enums.SchedulerType;

import java.time.LocalDateTime;

@TableName("sim_job")
public class SimJob {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String jobKey;
    private String externalJobId;
    private String jobName;
    private String appCode;
    private String appVersion;
    private SchedulerType schedulerType;
    private String queueName;
    private Integer ncpu;
    private String memArch;
    private Boolean consoleSupport;
    private JobStatus status;
    private String paramsJson;
    private String renderedScript;
    private String workDir;
    private String logPath;
    private String submittedBy;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getJobKey() { return jobKey; }
    public void setJobKey(String jobKey) { this.jobKey = jobKey; }
    public String getExternalJobId() { return externalJobId; }
    public void setExternalJobId(String externalJobId) { this.externalJobId = externalJobId; }
    public String getJobName() { return jobName; }
    public void setJobName(String jobName) { this.jobName = jobName; }
    public String getAppCode() { return appCode; }
    public void setAppCode(String appCode) { this.appCode = appCode; }
    public String getAppVersion() { return appVersion; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }
    public SchedulerType getSchedulerType() { return schedulerType; }
    public void setSchedulerType(SchedulerType schedulerType) { this.schedulerType = schedulerType; }
    public String getQueueName() { return queueName; }
    public void setQueueName(String queueName) { this.queueName = queueName; }
    public Integer getNcpu() { return ncpu; }
    public void setNcpu(Integer ncpu) { this.ncpu = ncpu; }
    public String getMemArch() { return memArch; }
    public void setMemArch(String memArch) { this.memArch = memArch; }
    public Boolean getConsoleSupport() { return consoleSupport; }
    public void setConsoleSupport(Boolean consoleSupport) { this.consoleSupport = consoleSupport; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }
    public String getParamsJson() { return paramsJson; }
    public void setParamsJson(String paramsJson) { this.paramsJson = paramsJson; }
    public String getRenderedScript() { return renderedScript; }
    public void setRenderedScript(String renderedScript) { this.renderedScript = renderedScript; }
    public String getWorkDir() { return workDir; }
    public void setWorkDir(String workDir) { this.workDir = workDir; }
    public String getLogPath() { return logPath; }
    public void setLogPath(String logPath) { this.logPath = logPath; }
    public String getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(String submittedBy) { this.submittedBy = submittedBy; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
