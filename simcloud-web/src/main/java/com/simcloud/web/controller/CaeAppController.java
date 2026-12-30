package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.common.enums.UserRole;
import com.simcloud.core.auth.RequireRole;
import com.simcloud.core.cae.AppSchemaDescriptor;
import com.simcloud.core.cae.AppTemplateEngineService;
import com.simcloud.core.dto.AppTemplateSaveRequest;
import com.simcloud.core.dto.JobSubmitRequest;
import com.simcloud.core.dto.ScriptPreviewResult;
import com.simcloud.core.entity.CaeAppTemplate;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "CAE 应用集成模板", description = "声明式 YAML 表单解析、参数规则校验与环境隔离脚本 Dry-Run 预览")
@RestController
@RequestMapping("/api/v1/apps")
public class CaeAppController {

    private final AppTemplateEngineService templateEngine;

    public CaeAppController(AppTemplateEngineService templateEngine) {
        this.templateEngine = templateEngine;
    }

    @Operation(summary = "查询所有已集成的 CAE 应用模板")
    @GetMapping
    public ApiResponse<List<CaeAppTemplate>> listApps() {
        return ApiResponse.ok(templateEngine.listAll());
    }

    @Operation(summary = "解析应用 YAML 返回动态表单 Schema（前端直接据此渲染提交表单）")
    @GetMapping("/{appCode}/form")
    public ApiResponse<AppSchemaDescriptor> getFormDescriptor(@PathVariable String appCode) {
        CaeAppTemplate template = templateEngine.getByAppCode(appCode);
        return ApiResponse.ok(templateEngine.parseDescriptor(template));
    }

    @Operation(summary = "新增或更新 CAE 应用集成模板（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @PostMapping
    public ApiResponse<CaeAppTemplate> saveOrUpdate(@Valid @RequestBody AppTemplateSaveRequest request) {
        return ApiResponse.ok("应用模板保存成功", templateEngine.saveOrUpdate(request));
    }

    @Operation(summary = "删除指定应用模板（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @DeleteMapping("/{appCode}")
    public ApiResponse<Void> deleteApp(@PathVariable String appCode) {
        templateEngine.deleteByAppCode(appCode);
        return ApiResponse.ok("应用模板已删除", null);
    }

    @Operation(summary = "Dry-Run 预览：参数规则校验 + 渲染单版本隔离启动脚本 + 预览调度命令")
    @PostMapping("/preview")
    public ApiResponse<ScriptPreviewResult> previewScript(@Valid @RequestBody JobSubmitRequest request) {
        return ApiResponse.ok(templateEngine.validateAndRender(request));
    }
}
