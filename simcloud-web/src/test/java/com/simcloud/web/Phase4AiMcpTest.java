package com.simcloud.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.ApprovalStatus;
import com.simcloud.common.enums.RiskLevel;
import com.simcloud.common.enums.SchedulerType;
import com.simcloud.core.dto.AiDiagnoseRequest;
import com.simcloud.core.dto.AiTemplateGenerateRequest;
import com.simcloud.core.dto.JobSubmitRequest;
import com.simcloud.core.entity.OpsApprovalAudit;
import com.simcloud.core.policy.ApprovalGatewayService;
import com.simcloud.core.policy.PolicyCheckRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "simcloud.auth.enabled=false")
@AutoConfigureMockMvc
class Phase4AiMcpTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ApprovalGatewayService approvalGateway;

    @Test
    void shouldRetrieveRelevantSopViaHybridRagSearch() throws Exception {
        mockMvc.perform(get("/api/v1/sops/search").param("q", "FlexNet License 连接超时端口"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].category").value("LICENSE"));

        mockMvc.perform(get("/api/v1/sops/search").param("q", "云桌面 xrdp 黑屏 Xauthority"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].category").value("RDP"));
    }

    @Test
    void shouldEnforcePolicyChainBlockingAndHumanApprovalFlow() throws Exception {
        // 1. 毁灭性命令直接被第 1 关硬拦截
        OpsApprovalAudit blocked = approvalGateway.evaluateAndRecord(new PolicyCheckRequest(
                "AI_AGENT", "deploy_playbook", "node:1", "rm -rf /", "malicious command"
        ));
        assertThat(blocked.getRiskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(blocked.getStatus()).isEqualTo(ApprovalStatus.REJECTED);

        // 2. 通过标准 MCP JSON-RPC 2.0 调用高危写工具 -> 挂起为 PENDING
        Map<String, Object> mcpCall = Map.of(
                "jsonrpc", "2.0",
                "id", 99,
                "method", "tools/call",
                "params", Map.of(
                        "name", "deploy_playbook",
                        "arguments", Map.of("nodeId", 1, "playbookCode", "CHECK_ENV_PREFLIGHT", "reason", "AI建议环境预检")
                )
        );
        String rpcResp = mockMvc.perform(post("/api/v1/mcp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mcpCall)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.structuredData.status").value("PENDING_APPROVAL"))
                .andReturn().getResponse().getContentAsString();

        long auditId = objectMapper.readTree(rpcResp).path("result").path("structuredData").path("auditId").asLong();

        // 3. 人工审批通过并自动执行
        mockMvc.perform(post("/api/v1/approvals/" + auditId + "/approve").param("reviewer", "lichao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EXECUTED"))
                .andExpect(jsonPath("$.data.reviewer").value("lichao"));
    }

    @Test
    void shouldExposeStandardMcpInitializeAndToolsList() throws Exception {
        mockMvc.perform(post("/api/v1/mcp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.serverInfo.name").value("simcloud-ops-mcp"));

        mockMvc.perform(post("/api/v1/mcp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.tools.length()").value(5));
    }

    @Test
    void shouldDiagnoseFailedLicenseJobAndGenerateValidatedTemplate() throws Exception {
        // 先提交一个会模拟 License 失败的作业
        JobSubmitRequest failJobReq = new JobSubmitRequest(
                "ai-diag-license-01", "openfoam-cfd", "v2406", false, "lichao",
                Map.of("JOB_NAME", "wing_license_fail", "NCPU", "4", "MEMARC", "DMP", "QUEUE", "cfd", "CASE_DIR", "/tmp/case")
        );
        String jobResp = mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(failJobReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long jobId = objectMapper.readTree(jobResp).path("data").path("id").asLong();

        // 推进状态直到 FAILED
        mockMvc.perform(post("/api/v1/jobs/" + jobId + "/sync")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/jobs/" + jobId + "/sync"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"));

        // 调用 AI 一键诊断并请求生成修复审批单
        AiDiagnoseRequest diagReq = new AiDiagnoseRequest("作业中途退出，请分析原因", 1L, jobId, true);
        mockMvc.perform(post("/api/v1/ai/diagnose")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(diagReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rootCause").value(containsString("License")))
                .andExpect(jsonPath("$.data.matchedSops[0].category").value("LICENSE"))
                .andExpect(jsonPath("$.data.pendingApprovalId").isNumber());

        // 测试 AI 辅助生成新 CAE 应用集成模板并自动通过 YAML 校验
        AiTemplateGenerateRequest genReq = new AiTemplateGenerateRequest(
                "Abaqus Solver", "abaqus-fem", "FEM", SchedulerType.SLURM,
                List.of("2022", "2024"), "/opt/caeapps/abaqus", "需要支持 DMP 并行与单版本隔离"
        );
        mockMvc.perform(post("/api/v1/ai/templates/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(genReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.syntaxValidated").value(true))
                .andExpect(jsonPath("$.data.schemaYaml").value(containsString("appCode: abaqus-fem")))
                .andExpect(jsonPath("$.data.scriptTemplate").value(containsString("/opt/caeapps/abaqus/${VERSION}")));
    }
}
