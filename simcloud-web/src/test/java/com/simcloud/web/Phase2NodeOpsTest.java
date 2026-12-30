package com.simcloud.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.NodeStatus;
import com.simcloud.common.enums.NodeType;
import com.simcloud.core.dto.BatchInspectResponse;
import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.dto.NodeCreateRequest;
import com.simcloud.core.dto.NodeDeployRequest;
import com.simcloud.core.dto.NodeInspectReport;
import com.simcloud.core.entity.ClusterNode;
import com.simcloud.core.mapper.OpsApprovalAuditMapper;
import com.simcloud.core.ops.NodeInspectionService;
import com.simcloud.core.remote.JschRemoteCommandExecutor;
import com.simcloud.core.remote.OpenSshRemoteCommandExecutor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "simcloud.auth.enabled=false")
@AutoConfigureMockMvc
class Phase2NodeOpsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private NodeInspectionService inspectionService;

    @Autowired
    private OpsApprovalAuditMapper auditMapper;

    @Autowired
    private JschRemoteCommandExecutor jschExecutor;

    @Autowired
    private OpenSshRemoteCommandExecutor openSshExecutor;

    @Test
    void shouldInspectAllNodesConcurrentlyWithVirtualThreads() {
        BatchInspectResponse response = inspectionService.inspectAll(null);
        assertThat(response.totalNodes()).isGreaterThanOrEqualTo(3);
        assertThat(response.reports()).allSatisfy(report -> {
            assertThat(report.executedByThread()).startsWith("virtual:");
            assertThat(report.inspectedAt()).isNotNull();
        });
    }

    @Test
    void shouldDetectDegradedAlertWhenRootDiskIsNearlyFull() throws Exception {
        NodeCreateRequest createReq = new NodeCreateRequest(
                "ubuntu-diskfull-test",
                "192.168.56.201",
                22,
                "ubuntu",
                "MOCK",
                NodeType.DESKTOP,
                "Ubuntu 26.04 (10G Disk)",
                3389,
                "RDP"
        );

        String body = mockMvc.perform(post("/api/v1/nodes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();

        long nodeId = objectMapper.readTree(body).path("data").path("id").asLong();
        NodeInspectReport report = inspectionService.inspectSingle(nodeId, null);

        assertThat(report.status()).isEqualTo(NodeStatus.DEGRADED);
        assertThat(report.diskUsage()).isGreaterThanOrEqualTo(85.0);
        assertThat(report.alerts()).anyMatch(msg -> msg.contains("Xauthority"));

        mockMvc.perform(delete("/api/v1/nodes/" + nodeId)).andExpect(status().isOk());
    }

    @Test
    void shouldSupportDeployDryRunAndAuditRealExecution() throws Exception {
        mockMvc.perform(get("/api/v1/nodes/playbooks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4));

        long auditBefore = auditMapper.selectCount(null);

        NodeDeployRequest dryReq = new NodeDeployRequest("SETUP_CAE_ENV_DIRS", true, null, "tester");
        mockMvc.perform(post("/api/v1/nodes/1/deploy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dryReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dryRun").value(true))
                .andExpect(jsonPath("$.data.auditId").isEmpty());
        assertThat(auditMapper.selectCount(null)).isEqualTo(auditBefore);

        NodeDeployRequest execReq = new NodeDeployRequest("SETUP_CAE_ENV_DIRS", false, null, "tester");
        mockMvc.perform(post("/api/v1/nodes/1/deploy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(execReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dryRun").value(false))
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.auditId").isNumber());
        assertThat(auditMapper.selectCount(null)).isEqualTo(auditBefore + 1);
    }

    @Test
    void shouldRejectMissingPasswordSafelyInJschExecutor() {
        ClusterNode sshNode = new ClusterNode();
        sshNode.setName("real-vm");
        sshNode.setHost("127.0.0.1");
        sshNode.setSshPort(22);
        sshNode.setSshUser("ubuntu");
        sshNode.setAuthMode("PASSWORD");

        CommandExecResult result = jschExecutor.execute(sshNode, "", "uname -a", 3);
        assertThat(result.success()).isFalse();
        assertThat(result.stderr()).contains("SSH 密码未提供");
    }

    @Test
    void shouldRejectMissingPrivateKeySafelyInOpenSshExecutor() {
        ClusterNode keyNode = new ClusterNode();
        keyNode.setName("real-key-vm");
        keyNode.setHost("127.0.0.1");
        keyNode.setSshPort(22);
        keyNode.setSshUser("ubuntu");
        keyNode.setAuthMode("PRIVATE_KEY");

        assertThat(openSshExecutor.supports("PRIVATE_KEY")).isTrue();
        assertThat(jschExecutor.supports("PRIVATE_KEY")).isFalse();

        CommandExecResult result = openSshExecutor.execute(keyNode, "Z:/nonexistent/simcloud_missing_key.pem", "uname -a", 3);
        assertThat(result.success()).isFalse();
        assertThat(result.stderr()).contains("SSH 私钥文件不存在");
    }
}
