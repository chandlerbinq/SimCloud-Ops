package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.core.mapper.CaeAppTemplateMapper;
import com.simcloud.core.mapper.ClusterNodeMapper;
import com.simcloud.core.mapper.DesktopSessionMapper;
import com.simcloud.core.mapper.OpsApprovalAuditMapper;
import com.simcloud.core.mapper.SimJobMapper;
import com.simcloud.core.mapper.SopKnowledgeMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@Tag(name = "系统概览", description = "平台运行环境与六大核心表资产统计")
@RestController
@RequestMapping("/api/v1/system")
public class SystemOverviewController {

    private final ClusterNodeMapper nodeMapper;
    private final CaeAppTemplateMapper templateMapper;
    private final SimJobMapper jobMapper;
    private final DesktopSessionMapper sessionMapper;
    private final SopKnowledgeMapper sopMapper;
    private final OpsApprovalAuditMapper auditMapper;
    private final String envMode;

    public SystemOverviewController(
            ClusterNodeMapper nodeMapper,
            CaeAppTemplateMapper templateMapper,
            SimJobMapper jobMapper,
            DesktopSessionMapper sessionMapper,
            SopKnowledgeMapper sopMapper,
            OpsApprovalAuditMapper auditMapper,
            @Value("${simcloud.env-mode:dev-h2}") String envMode) {
        this.nodeMapper = nodeMapper;
        this.templateMapper = templateMapper;
        this.jobMapper = jobMapper;
        this.sessionMapper = sessionMapper;
        this.sopMapper = sopMapper;
        this.auditMapper = auditMapper;
        this.envMode = envMode;
    }

    @Operation(summary = "获取平台概览与运行状态")
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("platform", "SimCloud-Ops");
        result.put("envMode", envMode);
        result.put("javaVersion", System.getProperty("java.version"));
        result.put("virtualThreadActive", Thread.currentThread().isVirtual());
        result.put("nodeCount", nodeMapper.selectCount(null));
        result.put("appTemplateCount", templateMapper.selectCount(null));
        result.put("jobCount", jobMapper.selectCount(null));
        result.put("desktopSessionCount", sessionMapper.selectCount(null));
        result.put("sopCount", sopMapper.selectCount(null));
        result.put("approvalAuditCount", auditMapper.selectCount(null));
        return ApiResponse.ok(result);
    }
}
