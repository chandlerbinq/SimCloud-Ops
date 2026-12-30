package com.simcloud.web.security;

import com.simcloud.common.enums.UserRole;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.auth.AuthContext;
import com.simcloud.core.auth.AuthenticatedUser;
import com.simcloud.core.auth.JwtTokenService;
import com.simcloud.core.auth.RequireRole;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 统一 JWT 认证与 RBAC 角色权限拦截器
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtTokenService jwtTokenService;
    private final boolean authEnabled;

    public AuthInterceptor(
            JwtTokenService jwtTokenService,
            @Value("${simcloud.auth.enabled:true}") boolean authEnabled) {
        this.jwtTokenService = jwtTokenService;
        this.authEnabled = authEnabled;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = extractToken(request);
        if (!authEnabled) {
            if (token != null) {
                AuthContext.set(jwtTokenService.parseAndVerify(token));
            }
            return true;
        }

        AuthenticatedUser user = jwtTokenService.parseAndVerify(token);
        AuthContext.set(user);

        if (handler instanceof HandlerMethod hm) {
            RequireRole requireRole = hm.getMethodAnnotation(RequireRole.class);
            if (requireRole == null) {
                requireRole = hm.getBeanType().getAnnotation(RequireRole.class);
            }
            if (requireRole != null && requireRole.value().length > 0) {
                boolean allowed = Arrays.stream(requireRole.value()).anyMatch(r -> r == user.role());
                if (!allowed) {
                    String needed = Arrays.stream(requireRole.value())
                            .map(UserRole::name)
                            .collect(Collectors.joining("/"));
                    throw new BusinessException(403, "权限不足：当前角色无权执行此操作（需要 " + needed + " 权限）");
                }
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String candidate = authHeader.substring(7).trim();
            if (!candidate.isEmpty()) {
                return candidate;
            }
        }
        // Fallback query token for EventSource SSE streams where custom headers are unsupported
        String queryToken = request.getParameter("token");
        if (queryToken != null && !queryToken.isBlank()) {
            return queryToken.trim();
        }
        return null;
    }
}
