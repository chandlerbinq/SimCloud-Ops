package com.simcloud.core.dto;

import com.simcloud.common.enums.SchedulerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AppTemplateSaveRequest(
        @NotBlank(message = "应用编码不能为空") String appCode,
        @NotBlank(message = "应用名称不能为空") String appName,
        @NotBlank(message = "应用分类不能为空") String category,
        @NotNull(message = "调度器类型不能为空") SchedulerType schedulerType,
        @NotBlank(message = "YAML 表单描述不能为空") String schemaYaml,
        @NotBlank(message = "脚本模板不能为空") String scriptTemplate,
        Boolean enabled
) {
}
