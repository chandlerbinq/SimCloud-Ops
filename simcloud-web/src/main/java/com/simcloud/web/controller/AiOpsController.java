package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.core.ai.AiOpsAssistantService;
import com.simcloud.core.dto.AiDiagnoseRequest;
import com.simcloud.core.dto.AiDiagnoseResponse;
import com.simcloud.core.dto.AiTemplateGenerateRequest;
import com.simcloud.core.dto.AiTemplateGenerateResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AI 智能排障与模板生成", description = "DeepSeek / 本地 RAG 故障归因、MCP 工具编排与 CAE 集成模板自动生成")
@RestController
@RequestMapping("/api/v1/ai")
public class AiOpsController {

    private final AiOpsAssistantService aiOpsService;

    public AiOpsController(AiOpsAssistantService aiOpsService) {
        this.aiOpsService = aiOpsService;
    }

    @Operation(summary = "AI 一键故障诊断（自动调用节点巡检、作业日志与 RAG SOP，可选发起修复审批单）")
    @PostMapping("/diagnose")
    public ApiResponse<AiDiagnoseResponse> diagnose(@RequestBody AiDiagnoseRequest request) {
        return ApiResponse.ok(aiOpsService.diagnose(request));
    }

    @Operation(summary = "AI 辅助生成 CAE 应用集成模板（自动输出 YAML 表单 + 单版本隔离脚本并完成语法校验）")
    @PostMapping("/templates/generate")
    public ApiResponse<AiTemplateGenerateResponse> generateTemplate(@Valid @RequestBody AiTemplateGenerateRequest request) {
        return ApiResponse.ok(aiOpsService.generateAppTemplate(request));
    }
}
