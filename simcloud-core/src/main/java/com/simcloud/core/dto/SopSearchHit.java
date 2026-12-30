package com.simcloud.core.dto;

public record SopSearchHit(
        Long id,
        String title,
        String category,
        String tags,
        String content,
        double score
) {
}
