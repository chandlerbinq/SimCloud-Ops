package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.common.enums.UserRole;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.auth.AuthContext;
import com.simcloud.core.auth.AuthService;
import com.simcloud.core.auth.AuthenticatedUser;
import com.simcloud.core.auth.RequireRole;
import com.simcloud.core.dto.LoginRequest;
import com.simcloud.core.dto.LoginResponse;
import com.simcloud.core.dto.UserInfoView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "认证与角色权限", description = "用户登录签发 HS256 JWT、查看当前身份与账号清单")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "账号密码登录，返回 HS256 JWT 令牌与角色信息")
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("登录成功", authService.login(request));
    }

    @Operation(summary = "查询当前已登录用户信息")
    @GetMapping("/me")
    public ApiResponse<AuthenticatedUser> me() {
        AuthenticatedUser user = AuthContext.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return ApiResponse.ok(user);
    }

    @Operation(summary = "查看系统内置账号列表（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @GetMapping("/users")
    public ApiResponse<List<UserInfoView>> listUsers() {
        return ApiResponse.ok(authService.listUsers());
    }
}
