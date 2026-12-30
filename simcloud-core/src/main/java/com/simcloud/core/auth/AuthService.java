package com.simcloud.core.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.simcloud.common.enums.UserRole;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.LoginRequest;
import com.simcloud.core.dto.LoginResponse;
import com.simcloud.core.dto.UserInfoView;
import com.simcloud.core.entity.SysUser;
import com.simcloud.core.mapper.SysUserMapper;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuthService implements ApplicationRunner {

    private final SysUserMapper userMapper;
    private final JwtTokenService jwtTokenService;

    public AuthService(SysUserMapper userMapper, JwtTokenService jwtTokenService) {
        this.userMapper = userMapper;
        this.jwtTokenService = jwtTokenService;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureDefaultUsers();
    }

    public void ensureDefaultUsers() {
        createIfAbsent("admin", "系统管理员", "admin123", UserRole.ADMIN);
        createIfAbsent("engineer", "仿真工程师（演示）", "eng123", UserRole.ENGINEER);
    }

    private void createIfAbsent(String username, String displayName, String rawPassword, UserRole role) {
        SysUser existing = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (existing != null) {
            return;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setDisplayName(displayName);
        user.setPasswordHash(PasswordHashUtil.hash(rawPassword));
        user.setRole(role);
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());
        userMapper.insert(user);
    }

    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim();
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null || !PasswordHashUtil.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(403, "账号已被停用，请联系管理员");
        }
        AuthenticatedUser principal = new AuthenticatedUser(
                user.getId(), user.getUsername(), user.getDisplayName(), user.getRole());
        String token = jwtTokenService.issueToken(principal);
        return new LoginResponse(
                token,
                jwtTokenService.getExpireSeconds(),
                principal.userId(),
                principal.username(),
                principal.displayName(),
                principal.role()
        );
    }

    public List<UserInfoView> listUsers() {
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>().orderByAsc(SysUser::getId))
                .stream()
                .map(u -> new UserInfoView(
                        u.getId(), u.getUsername(), u.getDisplayName(), u.getRole(), u.getEnabled(), u.getCreatedAt()))
                .toList();
    }
}
