package com.simcloud.core.dto;

import jakarta.validation.constraints.NotBlank;

public record SopCreateRequest(
        @NotBlank(message = "标题不能为空") String title,
        @NotBlank(message = "分类不能为空") String category,
        String tags,
        @NotBlank(message = "排障正文不能为空") String content
) {
}
