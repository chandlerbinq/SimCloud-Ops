package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.auth.AuthContext;
import com.simcloud.core.auth.AuthenticatedUser;
import com.simcloud.core.cae.SimJobService;
import com.simcloud.core.dto.JobSubmitRequest;
import com.simcloud.core.entity.SimJob;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Tag(name = "仿真作业调度与日志流", description = "作业幂等提交、外部调度器状态同步、取消与 SSE 实时日志推送")
@RestController
@RequestMapping("/api/v1/jobs")
public class SimJobController {

    private final SimJobService jobService;

    public SimJobController(SimJobService jobService) {
        this.jobService = jobService;
    }

    @Operation(summary = "查询仿真作业列表")
    @GetMapping
    public ApiResponse<List<SimJob>> listJobs() {
        return ApiResponse.ok(jobService.listAll());
    }

    @Operation(summary = "查看作业详情（含隔离启动脚本与参数）")
    @GetMapping("/{id}")
    public ApiResponse<SimJob> getJob(@PathVariable Long id) {
        return ApiResponse.ok(jobService.getRequired(id));
    }

    @Operation(summary = "幂等提交仿真作业（相同 jobKey 重复提交返回已有作业）")
    @PostMapping
    public ApiResponse<SimJob> submitJob(@Valid @RequestBody JobSubmitRequest request) {
        String submitter = AuthContext.currentUsernameOrDefault(request.submittedBy());
        JobSubmitRequest effective = new JobSubmitRequest(
                request.jobKey(), request.appCode(), request.appVersion(),
                request.consoleSupport(), submitter, request.params());
        return ApiResponse.ok("作业已提交至集群调度器", jobService.submit(effective));
    }

    @Operation(summary = "从外部调度器同步最新作业状态")
    @PostMapping("/{id}/sync")
    public ApiResponse<SimJob> syncJob(@PathVariable Long id) {
        return ApiResponse.ok(jobService.syncStatus(id));
    }

    @Operation(summary = "取消未完成的仿真作业（管理员或提交人本人）")
    @PostMapping("/{id}/cancel")
    public ApiResponse<SimJob> cancelJob(@PathVariable Long id) {
        AuthenticatedUser user = AuthContext.get();
        if (user != null && !user.isAdmin()) {
            SimJob job = jobService.getRequired(id);
            if (!user.username().equals(job.getSubmittedBy())) {
                throw new BusinessException(403, "权限不足：只能取消自己提交的仿真作业");
            }
        }
        return ApiResponse.ok("作业已取消", jobService.cancel(id));
    }

    @Operation(summary = "获取作业 .out 求解日志快照")
    @GetMapping("/{id}/logs")
    public ApiResponse<List<String>> getLogs(
            @PathVariable Long id,
            @RequestParam(defaultValue = "200") int maxLines) {
        return ApiResponse.ok(jobService.getLogLines(id, maxLines));
    }

    @Operation(summary = "SSE 实时推送求解器 .out 日志流（零额外依赖）")
    @GetMapping(value = "/{id}/logs/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamLogs(@PathVariable Long id) {
        List<String> lines = jobService.getLogLines(id, 200);
        SseEmitter emitter = new SseEmitter(30_000L);
        Thread.startVirtualThread(() -> {
            try {
                for (int i = 0; i < lines.size(); i++) {
                    emitter.send(SseEmitter.event()
                            .id(String.valueOf(i + 1))
                            .name("log")
                            .data(lines.get(i)));
                }
                emitter.send(SseEmitter.event().name("done").data("EOF"));
                emitter.complete();
            } catch (Exception ex) {
                emitter.completeWithError(ex);
            }
        });
        return emitter;
    }
}
