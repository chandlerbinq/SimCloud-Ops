package com.simcloud.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.JobStatus;
import com.simcloud.common.enums.SchedulerType;
import com.simcloud.core.dto.AppTemplateSaveRequest;
import com.simcloud.core.dto.JobSubmitRequest;
import com.simcloud.core.scheduler.SlurmSchedulerAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "simcloud.auth.enabled=false")
@AutoConfigureMockMvc
class Phase3CaeJobTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SlurmSchedulerAdapter slurmAdapter;

    @Test
    void shouldParseYamlDescriptorForDynamicFrontendForm() throws Exception {
        mockMvc.perform(get("/api/v1/apps/openfoam-cfd/form"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.appCode").value("openfoam-cfd"))
                .andExpect(jsonPath("$.data.versions[0]").value("v2312"))
                .andExpect(jsonPath("$.data.parameters.length()").value(5))
                .andExpect(jsonPath("$.data.rules.length()").value(1));
    }

    @Test
    void shouldRejectInvalidCrossFieldRuleAndShellInjection() throws Exception {
        // 规则校验：DMP 并行架构不允许 NCPU=1
        JobSubmitRequest invalidRuleReq = new JobSubmitRequest(
                null, "openfoam-cfd", "v2312", false, "tester",
                Map.of("JOB_NAME", "bad_dmp", "NCPU", "1", "MEMARC", "DMP", "QUEUE", "cfd", "CASE_DIR", "/hpcdata/cases/a")
        );
        mockMvc.perform(post("/api/v1/apps/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRuleReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("SMP/DMP 并行模式要求核数至少为 2"));

        // 命令注入防护：JOB_NAME 含分号与 rm 命令应被拦截
        JobSubmitRequest injectionReq = new JobSubmitRequest(
                null, "openfoam-cfd", "v2312", false, "tester",
                Map.of("JOB_NAME", "demo; rm -rf /", "NCPU", "4", "MEMARC", "DMP", "QUEUE", "cfd", "CASE_DIR", "/hpcdata/cases/a")
        );
        mockMvc.perform(post("/api/v1/apps/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(injectionReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("非法 Shell 特殊字符")));
    }

    @Test
    void shouldSubmitIdempotentlySyncLifecycleAndStreamLogs() throws Exception {
        JobSubmitRequest submitReq = new JobSubmitRequest(
                "idem-key-001", "openfoam-cfd", "v2406", false, "lichao",
                Map.of("JOB_NAME", "wing_aero", "NCPU", "4", "MEMARC", "DMP", "QUEUE", "cfd", "CASE_DIR", "/hpcdata/cases/wing")
        );

        String firstBody = mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("QUEUED"))
                .andExpect(jsonPath("$.data.externalJobId").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        long firstId = objectMapper.readTree(firstBody).path("data").path("id").asLong();
        String firstExtId = objectMapper.readTree(firstBody).path("data").path("externalJobId").asText();

        // 使用相同 jobKey 重复提交，必须返回同一个作业（幂等性）
        String secondBody = mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(secondBody).path("data").path("id").asLong()).isEqualTo(firstId);
        assertThat(objectMapper.readTree(secondBody).path("data").path("externalJobId").asText()).isEqualTo(firstExtId);

        // 同步状态：QUEUED -> RUNNING -> SUCCEEDED
        mockMvc.perform(post("/api/v1/jobs/" + firstId + "/sync"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RUNNING"));
        mockMvc.perform(post("/api/v1/jobs/" + firstId + "/sync"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCEEDED"));

        // 拉取日志快照
        mockMvc.perform(get("/api/v1/jobs/" + firstId + "/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value(org.hamcrest.Matchers.containsString("wing_aero")));

        // 测试 SSE 实时日志流
        MvcResult asyncResult = mockMvc.perform(get("/api/v1/jobs/" + firstId + "/logs/stream"))
                .andExpect(request().asyncStarted())
                .andReturn();
        String sseText = mockMvc.perform(asyncDispatch(asyncResult))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(sseText).contains("event:log").contains("wing_aero").contains("event:done");
    }

    @Test
    void shouldRegisterCustomSlurmTemplateAndMapSlurmStates() throws Exception {
        AppTemplateSaveRequest slurmApp = new AppTemplateSaveRequest(
                "calculix-fem",
                "CalculiX Structural FEM",
                "FEM",
                SchedulerType.SLURM,
                """
                appCode: calculix-fem
                versions:
                  - "2.21"
                parameters:
                  - id: JOB_NAME
                    label: 作业名称
                    type: text
                    required: true
                    defaultValue: beam_stress
                  - id: NCPU
                    label: 核数
                    type: select
                    options: ["2", "4"]
                    defaultValue: "2"
                  - id: QUEUE
                    label: 分区
                    type: select
                    options: ["fem", "normal"]
                    defaultValue: "fem"
                """,
                "#!/usr/bin/env bash\nset -euo pipefail\necho \"Running CalculiX ${VERSION}\"\n${SOLVER_CMD}\n",
                true
        );

        mockMvc.perform(post("/api/v1/apps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(slurmApp)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schedulerType").value("SLURM"));

        JobSubmitRequest previewReq = new JobSubmitRequest(
                null, "calculix-fem", "2.21", false, "tester",
                Map.of("JOB_NAME", "bracket_test", "NCPU", "4", "QUEUE", "fem")
        );
        mockMvc.perform(post("/api/v1/apps/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(previewReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schedulerCommandPreview").value(org.hamcrest.Matchers.containsString("sbatch --job-name=bracket_test")));

        assertThat(slurmAdapter.parseSlurmJobId("Submitted batch job 88421")).isEqualTo("88421");
        assertThat(slurmAdapter.mapSlurmState("PD")).isEqualTo(JobStatus.QUEUED);
        assertThat(slurmAdapter.mapSlurmState("R")).isEqualTo(JobStatus.RUNNING);
        assertThat(slurmAdapter.mapSlurmState("CD")).isEqualTo(JobStatus.SUCCEEDED);
        assertThat(slurmAdapter.mapSlurmState("OOM")).isEqualTo(JobStatus.FAILED);

        // 清理测试新增模板，保持对阶段 1 断言无污染
        mockMvc.perform(delete("/api/v1/apps/calculix-fem")).andExpect(status().isOk());
    }
}
