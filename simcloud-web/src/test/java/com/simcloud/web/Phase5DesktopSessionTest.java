package com.simcloud.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.DesktopProtocol;
import com.simcloud.core.dto.DesktopSessionCreateRequest;
import com.simcloud.core.entity.DesktopSession;
import com.simcloud.core.mapper.DesktopSessionMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "simcloud.auth.enabled=false")
@AutoConfigureMockMvc
class Phase5DesktopSessionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DesktopSessionMapper sessionMapper;

    @Test
    void shouldIssueSignedGuacamoleTicketHeartbeatAndRevoke() throws Exception {
        DesktopSessionCreateRequest req = new DesktopSessionCreateRequest(2L, DesktopProtocol.RDP, "lichao", 60);
        String resp = mockMvc.perform(post("/api/v1/desktops/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.protocol").value("RDP"))
                .andExpect(jsonPath("$.data.guacamoleToken").isNotEmpty())
                .andExpect(jsonPath("$.data.launchUrl").value(containsString("/guacamole/#/?token=")))
                .andReturn().getResponse().getContentAsString();

        long id = objectMapper.readTree(resp).path("data").path("id").asLong();
        String sessionKey = objectMapper.readTree(resp).path("data").path("sessionKey").asText();
        String rawToken = objectMapper.readTree(resp).path("data").path("guacamoleToken").asText();

        // 验证数据库只存 SHA-256 摘要，不存明文令牌
        DesktopSession saved = sessionMapper.selectById(id);
        assertThat(saved.getTokenHash()).hasSize(64);
        assertThat(saved.getTokenHash()).isNotEqualTo(rawToken);

        // 心跳续期
        mockMvc.perform(post("/api/v1/desktops/sessions/" + sessionKey + "/heartbeat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        // 手动回收会话
        mockMvc.perform(post("/api/v1/desktops/sessions/" + sessionKey + "/revoke"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVOKED"));
    }

    @Test
    void shouldReapExpiredDesktopSessions() throws Exception {
        DesktopSession expired = new DesktopSession();
        expired.setSessionKey("desk-expired-001");
        expired.setNodeId(2L);
        expired.setProtocol(DesktopProtocol.RDP);
        expired.setOwnerUser("tester");
        expired.setStatus("ACTIVE");
        expired.setTokenHash("0".repeat(64));
        expired.setExpiresAt(LocalDateTime.now().minusMinutes(5));
        expired.setLastHeartbeatAt(LocalDateTime.now().minusMinutes(40));
        expired.setCreatedAt(LocalDateTime.now().minusHours(2));
        sessionMapper.insert(expired);

        mockMvc.perform(post("/api/v1/desktops/sessions/reap"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reapedCount").value(1));

        assertThat(sessionMapper.selectById(expired.getId()).getStatus()).isEqualTo("EXPIRED");
    }
}
