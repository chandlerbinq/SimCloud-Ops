package com.simcloud.core.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.core.cae.SimJobService;
import com.simcloud.core.entity.OpsApprovalAudit;
import com.simcloud.core.ops.NodeInspectionService;
import com.simcloud.core.ops.NodeManagementService;
import com.simcloud.core.policy.ApprovalGatewayService;
import com.simcloud.core.policy.PolicyCheckRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 标准 MCP (Model Context Protocol) JSON-RPC 2.0 工具注册中心与分发器：
 * - 支持外部 AI 客户端（如 Claude Code / Cursor / Antigravity）通过 initialize、tools/list、tools/call 接入
 * - 所有工具调用均经过 ApprovalGatewayService 责任链策略网关：只读自动放行，高危写操作挂起待人工审批
 */
@Service
public class McpToolRegistry {

    private final NodeManagementService nodeService;
    private final NodeInspectionService inspectionService;
    private final SimJobService jobService;
    private final SopKnowledgeService sopService;
    private final ApprovalGatewayService approvalGateway;
    private final ObjectMapper objectMapper;

    public McpToolRegistry(
            NodeManagementService nodeService,
            NodeInspectionService inspectionService,
            SimJobService jobService,
            SopKnowledgeService sopService,
            ApprovalGatewayService approvalGateway,
            ObjectMapper objectMapper) {
        this.nodeService = nodeService;
        this.inspectionService = inspectionService;
        this.jobService = jobService;
        this.sopService = sopService;
        this.approvalGateway = approvalGateway;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> handleJsonRpc(Map<String, Object> rpcRequest) {
        Object id = rpcRequest.get("id");
        String method = String.valueOf(rpcRequest.getOrDefault("method", ""));
        @SuppressWarnings("unchecked")
        Map<String, Object> params = rpcRequest.get("params") instanceof Map<?, ?> m
                ? (Map<String, Object>) m
                : Map.of();

        return switch (method) {
            case "initialize" -> okRpc(id, Map.of(
                    "protocolVersion", "2024-11-05",
                    "serverInfo", Map.of("name", "simcloud-ops-mcp", "version", "1.0.0"),
                    "capabilities", Map.of("tools", Map.of("listChanged", false))
            ));
            case "tools/list" -> okRpc(id, Map.of("tools", listToolDefinitions()));
            case "tools/call" -> okRpc(id, callTool(params));
            default -> Map.of(
                    "jsonrpc", "2.0",
                    "id", id == null ? 0 : id,
                    "error", Map.of("code", -32601, "message", "Method not found: " + method)
            );
        };
    }

    public List<Map<String, Object>> listToolDefinitions() {
        return List.of(
                toolDef("list_nodes", "列出所有纳管的计算节点、远程桌面节点与许可节点（只读）", Map.of()),
                toolDef("inspect_node", "对指定节点执行实时状态巡检，采集 CPU/内存/磁盘/GPU 与桌面端口状态（只读）",
                        Map.of("nodeId", Map.of("type", "integer", "description", "节点 ID"))),
                toolDef("get_job_logs", "拉取指定仿真作业的求解器 .out 日志尾部行（只读）",
                        Map.of("jobId", Map.of("type", "integer", "description", "作业 ID"),
                                "maxLines", Map.of("type", "integer", "description", "最大行数"))),
                toolDef("search_sop", "在私有排障知识库中检索云桌面/MPI/License 相关 SOP（只读 RAG）",
                        Map.of("query", Map.of("type", "string", "description", "故障现象或报错关键词"))),
                toolDef("deploy_playbook", "对目标节点下发运维/部署剧本（高危写操作：自动进入人工审批网关挂起）",
                        Map.of("nodeId", Map.of("type", "integer", "description", "目标节点 ID"),
                                "playbookCode", Map.of("type", "string", "description", "剧本编码"),
                                "reason", Map.of("type", "string", "description", "变更原因")))
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> callTool(Map<String, Object> params) {
        String name = String.valueOf(params.getOrDefault("name", ""));
        Map<String, Object> args = params.get("arguments") instanceof Map<?, ?> m
                ? (Map<String, Object>) m
                : Map.of();

        String targetRef = buildTargetRef(name, args);
        String commandPreview = buildCommandPreview(name, args);
        String reason = String.valueOf(args.getOrDefault("reason", "MCP 工具调用: " + name));

        OpsApprovalAudit audit = approvalGateway.evaluateAndRecord(
                new PolicyCheckRequest("MCP_AGENT", name, targetRef, commandPreview, reason)
        );

        if (audit.getStatus() == ApprovalStatus.REJECTED) {
            return mcpTextResult(true, Map.of(
                    "status", "BLOCKED",
                    "auditId", audit.getId(),
                    "message", audit.getExecutionOutput()
            ));
        }
        if (audit.getStatus() == ApprovalStatus.PENDING) {
            return mcpTextResult(false, Map.of(
                    "status", "PENDING_APPROVAL",
                    "auditId", audit.getId(),
                    "riskLevel", audit.getRiskLevel().name(),
                    "message", "高危写操作已挂起，请管理员通过 POST /api/v1/approvals/" + audit.getId() + "/approve 放行"
            ));
        }

        try {
            Object data = switch (name) {
                case "list_nodes" -> nodeService.listAll();
                case "inspect_node" -> inspectionService.inspectSingle(asLong(args.get("nodeId")), null);
                case "get_job_logs" -> jobService.getLogLines(asLong(args.get("jobId")), asInt(args.get("maxLines"), 100));
                case "search_sop" -> sopService.search(String.valueOf(args.getOrDefault("query", "")), 3);
                default -> throw new IllegalArgumentException("未知 MCP 工具: " + name);
            };
            return mcpTextResult(false, data);
        } catch (Exception ex) {
            return mcpTextResult(true, Map.of("error", ex.getMessage()));
        }
    }

    private String buildTargetRef(String toolName, Map<String, Object> args) {
        if ("deploy_playbook".equals(toolName)) {
            return args.getOrDefault("nodeId", "0") + ":" + args.getOrDefault("playbookCode", "");
        }
        if (args.containsKey("nodeId")) {
            return "node:" + args.get("nodeId");
        }
        if (args.containsKey("jobId")) {
            return "job:" + args.get("jobId");
        }
        return "cluster";
    }

    private String buildCommandPreview(String toolName, Map<String, Object> args) {
        if (args.containsKey("command")) {
            return String.valueOf(args.get("command"));
        }
        return toolName + "(" + args + ")";
    }

    private Map<String, Object> toolDef(String name, String description, Map<String, Object> properties) {
        return Map.of(
                "name", name,
                "description", description,
                "inputSchema", Map.of("type", "object", "properties", properties)
        );
    }

    private Map<String, Object> mcpTextResult(boolean isError, Object payload) {
        String text;
        try {
            text = objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            text = String.valueOf(payload);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("isError", isError);
        result.put("content", List.of(Map.of("type", "text", "text", text)));
        result.put("structuredData", payload);
        return result;
    }

    private Map<String, Object> okRpc(Object id, Object result) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("jsonrpc", "2.0");
        resp.put("id", id == null ? 0 : id);
        resp.put("result", result);
        return resp;
    }

    private Long asLong(Object val) {
        if (val == null) {
            throw new IllegalArgumentException("缺少必需的整型参数");
        }
        return Long.parseLong(String.valueOf(val));
    }

    private int asInt(Object val, int defaultVal) {
        if (val == null) {
            return defaultVal;
        }
        return Integer.parseInt(String.valueOf(val));
    }
}
