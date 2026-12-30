package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.core.ai.SopKnowledgeService;
import com.simcloud.core.dto.SopCreateRequest;
import com.simcloud.core.dto.SopSearchHit;
import com.simcloud.core.entity.SopKnowledge;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "排障 SOP 知识库 (RAG)", description = "私有排障文档管理与混合语义检索")
@RestController
@RequestMapping("/api/v1/sops")
public class SopKnowledgeController {

    private final SopKnowledgeService sopService;

    public SopKnowledgeController(SopKnowledgeService sopService) {
        this.sopService = sopService;
    }

    @Operation(summary = "列出所有排障 SOP")
    @GetMapping
    public ApiResponse<List<SopKnowledge>> listAll() {
        return ApiResponse.ok(sopService.listAll());
    }

    @Operation(summary = "新增排障 SOP 文档")
    @PostMapping
    public ApiResponse<SopKnowledge> create(@Valid @RequestBody SopCreateRequest request) {
        return ApiResponse.ok("SOP 文档已入库", sopService.create(request));
    }

    @Operation(summary = "删除排障 SOP")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sopService.delete(id);
        return ApiResponse.ok("SOP 文档已删除", null);
    }

    @Operation(summary = "混合语义检索排障知识库")
    @GetMapping("/search")
    public ApiResponse<List<SopSearchHit>> search(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "3") int topK) {
        return ApiResponse.ok(sopService.search(query, topK));
    }
}
