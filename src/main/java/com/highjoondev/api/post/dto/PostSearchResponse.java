package com.highjoondev.api.post.dto;

import com.highjoondev.api.post.entity.Post;
import io.swagger.v3.oas.annotations.media.Schema;

public record PostSearchResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String slug,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title,
        @Schema(nullable = true) PostSearchCategory category) {
    public static PostSearchResponse from(Post post) {
        return new PostSearchResponse(post.getSlug(), post.getTitle(), PostSearchCategory.from(post.getCategory()));
    }
}
