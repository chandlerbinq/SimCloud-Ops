package com.simcloud.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.DesktopProtocol;
import com.simcloud.common.enums.NodeType;
import com.simcloud.core.dto.DesktopSessionCreateRequest;
import com.simcloud.core.dto.JobSubmitRequest;
import com.simcloud.core.dto.LoginRequest;
import com.simcloud.core.dto.NodeCreateRequest;
import com.simcloud.core.dto.NodeDeployRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "simcloud.auth.enabled=true")
@AutoConfigureMockMvc
class Phase6AuthRbacTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        String resp = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp).path("data").path("token").asText();
    }

    @Test
    void shouldRejectUnauthenticatedAndInvalidTokensWith401() throws Exception {
        mockMvc.perform(get("/api/v1/nodes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        mockMvc.perform(get("/api/v1/nodes")
                        .header("Authorization", "Bearer invalid.jwt.signature"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin", "wrongpass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void shouldEnforceEngineerRoleBoundariesAndRecordRealSubmitter() throws Exception {
        String engToken = loginAndGetToken("engineer", "eng123");

        // Engineer can query identity, overview, nodes
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + engToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("engineer"))
                .andExpect(jsonPath("$.data.role").value("ENGINEER"));

        mockMvc.perform(get("/api/v1/nodes").header("Authorization", "Bearer " + engToken))
                .andExpect(status().isOk());

        // Engineer submitting job automatically binds submittedBy=engineer (ignoring spoofed "admin")
        JobSubmitRequest jobReq = new JobSubmitRequest(
                "rbac-eng-job-001",
                "openfoam-cfd",
                "v2312",
                false,
                "admin",
                Map.of(
                        "JOB_NAME", "eng_wing_case",
                        "MEMARC", "DMP",
                        "NCPU", "4",
                        "QUEUE", "normal",
                        "CASE_DIR", "/tmp/simcloud-hpcdata/cases/eng"
                )
        );
        mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.submittedBy").value("engineer"));

        // Engineer cannot perform ADMIN-only operations (expect HTTP 403)
        NodeCreateRequest createNode = new NodeCreateRequest(
                "forbidden-node", "10.0.0.99", 22, "ubuntu", "MOCK", NodeType.COMPUTE, "Ubuntu", null, null);
        mockMvc.perform(post("/api/v1/nodes")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createNode)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(post("/api/v1/nodes/inspect-all")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/nodes/1/deploy")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new NodeDeployRequest("CHECK_ENV_PREFLIGHT", true, null, "engineer"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/desktops/sessions/reap")
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/auth/users")
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminOperationsAndProtectOtherUsersDesktopSessions() throws Exception {
        String adminToken = loginAndGetToken("admin", "admin123");
        String engToken = loginAndGetToken("engineer", "eng123");

        // Admin can list users and inspect nodes
        mockMvc.perform(get("/api/v1/auth/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(post("/api/v1/nodes/inspect-all")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // Admin creates a desktop session -> engineer cannot revoke admin's session (403)
        DesktopSessionCreateRequest sessReq = new DesktopSessionCreateRequest(2L, DesktopProtocol.RDP, "spoofed", 30);
        String sessResp = mockMvc.perform(post("/api/v1/desktops/sessions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sessReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ownerUser").value("admin"))
                .andReturn().getResponse().getContentAsString();
        String sessionKey = objectMapper.readTree(sessResp).path("data").path("sessionKey").asText();

        mockMvc.perform(post("/api/v1/desktops/sessions/" + sessionKey + "/revoke")
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(post("/api/v1/desktops/sessions/" + sessionKey + "/revoke")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
