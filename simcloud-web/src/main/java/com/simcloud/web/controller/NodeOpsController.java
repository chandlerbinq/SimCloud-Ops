package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.common.enums.UserRole;
import com.simcloud.core.auth.AuthContext;
import com.simcloud.core.auth.RequireRole;
import com.simcloud.core.dto.BatchInspectResponse;
import com.simcloud.core.dto.NodeCreateRequest;
import com.simcloud.core.dto.NodeDeployRequest;
import com.simcloud.core.dto.NodeDeployResult;
import com.simcloud.core.dto.NodeInspectReport;
import com.simcloud.core.entity.ClusterNode;
import com.simcloud.core.ops.DeployPlaybook;
import com.simcloud.core.ops.NodeDeploymentService;
import com.simcloud.core.ops.NodeInspectionService;
import com.simcloud.core.ops.NodeManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "节点巡检与部署", description = "Java 21 虚拟线程并发巡检、SSH 远程探测与版本化剧本下发")
@RestController
@RequestMapping("/api/v1/nodes")
public class NodeOpsController {

    private final NodeManagementService nodeService;
    private final NodeInspectionService inspectionService;
    private final NodeDeploymentService deploymentService;

    public NodeOpsController(
            NodeManagementService nodeService,
            NodeInspectionService inspectionService,
            NodeDeploymentService deploymentService) {
        this.nodeService = nodeService;
        this.inspectionService = inspectionService;
        this.deploymentService = deploymentService;
    }

    @Operation(summary = "查询所有纳管节点")
    @GetMapping
    public ApiResponse<List<ClusterNode>> listNodes() {
        return ApiResponse.ok(nodeService.listAll());
    }

    @Operation(summary = "登记新计算/远程桌面节点（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @PostMapping
    public ApiResponse<ClusterNode> createNode(@Valid @RequestBody NodeCreateRequest request) {
        return ApiResponse.ok("节点登记成功", nodeService.create(request));
    }

    @Operation(summary = "删除节点（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteNode(@PathVariable Long id) {
        nodeService.delete(id);
        return ApiResponse.ok("节点已删除", null);
    }

    @Operation(summary = "单节点实时巡检（仅管理员，可选透传临时 SSH 凭据）")
    @RequireRole(UserRole.ADMIN)
    @PostMapping("/{id}/inspect")
    public ApiResponse<NodeInspectReport> inspectNode(
            @PathVariable Long id,
            @RequestHeader(value = "X-SSH-Credential", required = false) String sshCredential) {
        return ApiResponse.ok(inspectionService.inspectSingle(id, sshCredential));
    }

    @Operation(summary = "全集群虚拟线程并发巡检（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @PostMapping("/inspect-all")
    public ApiResponse<BatchInspectResponse> inspectAll(
            @RequestBody(required = false) Map<Long, String> nodeCredentials) {
        return ApiResponse.ok(inspectionService.inspectAll(nodeCredentials));
    }

    @Operation(summary = "查询内置部署剧本清单")
    @GetMapping("/playbooks")
    public ApiResponse<List<DeployPlaybook>> listPlaybooks() {
        return ApiResponse.ok(deploymentService.listPlaybooks());
    }

    @Operation(summary = "对目标节点下发部署剧本（仅管理员，支持 dryRun 预览）")
    @RequireRole(UserRole.ADMIN)
    @PostMapping("/{id}/deploy")
    public ApiResponse<NodeDeployResult> deployPlaybook(
            @PathVariable Long id,
            @Valid @RequestBody NodeDeployRequest request) {
        String operator = AuthContext.currentUsernameOrDefault(request.operator());
        NodeDeployRequest effective = new NodeDeployRequest(
                request.playbookCode(), request.dryRun(), request.sshPassword(), operator);
        return ApiResponse.ok(deploymentService.deploy(id, effective));
    }
}
