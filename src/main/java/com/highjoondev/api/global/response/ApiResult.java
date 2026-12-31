package com.highjoondev.api.global.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "공통 응답 양식")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResult<T>(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean success,
        @Schema(nullable = true) T data,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant timestamp) {
    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(true, data, Instant.now());
    }
}
