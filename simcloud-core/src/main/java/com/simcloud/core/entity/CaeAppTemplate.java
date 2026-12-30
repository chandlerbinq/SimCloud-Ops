package com.simcloud.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.simcloud.common.enums.SchedulerType;

import java.time.LocalDateTime;

@TableName("cae_app_template")
public class CaeAppTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String appCode;
    private String appName;
    private String category;
    private SchedulerType schedulerType;
    private String schemaYaml;
    private String scriptTemplate;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAppCode() { return appCode; }
    public void setAppCode(String appCode) { this.appCode = appCode; }
    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public SchedulerType getSchedulerType() { return schedulerType; }
    public void setSchedulerType(SchedulerType schedulerType) { this.schedulerType = schedulerType; }
    public String getSchemaYaml() { return schemaYaml; }
    public void setSchemaYaml(String schemaYaml) { this.schemaYaml = schemaYaml; }
    public String getScriptTemplate() { return scriptTemplate; }
    public void setScriptTemplate(String scriptTemplate) { this.scriptTemplate = scriptTemplate; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
