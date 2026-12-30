package com.simcloud.web.controller;

import com.simcloud.core.ai.McpToolRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "标准 MCP Server (JSON-RPC 2.0)", description = "供外部 AI Coding Agent 或内部主控调用的标准 MCP 协议端点")
@RestController
@RequestMapping("/api/v1/mcp")
public class McpServerController {

    private final McpToolRegistry mcpRegistry;

    public McpServerController(McpToolRegistry mcpRegistry) {
        this.mcpRegistry = mcpRegistry;
    }

    @Operation(summary = "MCP JSON-RPC 2.0 统一入口（支持 initialize / tools/list / tools/call）")
    @PostMapping
    public Map<String, Object> handleRpc(@RequestBody Map<String, Object> request) {
        return mcpRegistry.handleJsonRpc(request);
    }

    @Operation(summary = "便捷查看已注册的 MCP Tools 元数据")
    @GetMapping("/tools")
    public List<Map<String, Object>> listTools() {
        return mcpRegistry.listToolDefinitions();
    }
}
