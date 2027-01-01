package com.highjoondev.api.post.dto;

import com.highjoondev.api.category.entity.Category;
import io.swagger.v3.oas.annotations.media.Schema;

public record PostSearchCategory(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String slug,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title) {
    public static PostSearchCategory from(Category category) {
        if (category == null) {
            return null;
        }

        return new PostSearchCategory(category.getSlug(), category.getTitle());
    }
}
