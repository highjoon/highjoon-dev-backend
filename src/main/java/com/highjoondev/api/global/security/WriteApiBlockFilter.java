package com.highjoondev.api.global.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.highjoondev.api.global.exception.CommonErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** 인증 기능 구현 전까지 쓰기 요청을 막는 임시 필터 */
@Slf4j
@Component
@Order(2) // 차단된 요청도 로그에 남도록 RequestLoggingFilter 다음에 실행
@RequiredArgsConstructor
@ConditionalOnProperty(name = "highjoon-dev.write-api.enabled", havingValue = "false", matchIfMissing = true)
public class WriteApiBlockFilter extends OncePerRequestFilter {
    private static final Set<String> BLOCKED_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private static final Pattern VIEW_PATH = Pattern.compile("^/api/v1/posts/[^/]+/views$");

    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean isWriteMethod = BLOCKED_METHODS.contains(request.getMethod());
        boolean isViewRequest = VIEW_PATH.matcher(path).matches();

        return !isWriteMethod || isViewRequest;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        log.warn("쓰기 요청 차단: {} {}", request.getMethod(), request.getRequestURI());

        CommonErrorCode errorCode = CommonErrorCode.WRITE_NOT_ALLOWED;
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(errorCode.status(), errorCode.message());
        problem.setProperty("code", errorCode.code());

        response.setStatus(problem.getStatus());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), problem);
    }
}
