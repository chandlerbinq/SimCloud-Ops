package com.simcloud.web;

import com.simcloud.common.enums.JobStatus;
import com.simcloud.core.mapper.CaeAppTemplateMapper;
import com.simcloud.core.mapper.ClusterNodeMapper;
import com.simcloud.core.mapper.SopKnowledgeMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "simcloud.auth.enabled=false")
@AutoConfigureMockMvc
class Phase1FoundationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClusterNodeMapper nodeMapper;

    @Autowired
    private CaeAppTemplateMapper templateMapper;

    @Autowired
    private SopKnowledgeMapper sopMapper;

    @Test
    void shouldLoadSchemaAndSeedDataAcrossTables() {
        assertThat(nodeMapper.selectCount(null)).isGreaterThanOrEqualTo(3);
        assertThat(templateMapper.selectCount(null)).isGreaterThanOrEqualTo(1);
        assertThat(sopMapper.selectCount(null)).isGreaterThanOrEqualTo(3);
    }

    @Test
    void shouldExposeSystemOverviewApi() throws Exception {
        mockMvc.perform(get("/api/v1/system/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.platform").value("SimCloud-Ops"))
                .andExpect(jsonPath("$.data.nodeCount").value(3))
                .andExpect(jsonPath("$.data.appTemplateCount").value(1))
                .andExpect(jsonPath("$.data.sopCount").value(3));
    }

    @Test
    void shouldEnforceJobStatusStateMachineRules() {
        assertThat(JobStatus.PENDING.canTransitionTo(JobStatus.QUEUED)).isTrue();
        assertThat(JobStatus.QUEUED.canTransitionTo(JobStatus.RUNNING)).isTrue();
        assertThat(JobStatus.QUEUED.canTransitionTo(JobStatus.SUCCEEDED)).isTrue();
        assertThat(JobStatus.RUNNING.canTransitionTo(JobStatus.SUCCEEDED)).isTrue();
        assertThat(JobStatus.SUCCEEDED.canTransitionTo(JobStatus.RUNNING)).isFalse();
        assertThat(JobStatus.FAILED.isTerminal()).isTrue();
    }
}
