package com.simcloud.web.controller;

import com.simcloud.common.api.ApiResponse;
import com.simcloud.common.enums.UserRole;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.auth.AuthContext;
import com.simcloud.core.auth.AuthenticatedUser;
import com.simcloud.core.auth.RequireRole;
import com.simcloud.core.desktop.DesktopSessionService;
import com.simcloud.core.dto.DesktopSessionCreateRequest;
import com.simcloud.core.dto.DesktopSessionTicket;
import com.simcloud.core.entity.DesktopSession;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "远程桌面鉴权会话 (Guacamole)", description = "RDP/VNC/SSH 短期加密令牌签发、心跳保活与空闲超时回收")
@RestController
@RequestMapping("/api/v1/desktops")
public class DesktopSessionController {

    private final DesktopSessionService sessionService;

    public DesktopSessionController(DesktopSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Operation(summary = "查看所有远程桌面会话记录")
    @GetMapping("/sessions")
    public ApiResponse<List<DesktopSession>> listSessions() {
        return ApiResponse.ok(sessionService.listAll());
    }

    @Operation(summary = "签发一次性 Guacamole 短期鉴权连接票据（支持 RDP / VNC / SSH）")
    @PostMapping("/sessions")
    public ApiResponse<DesktopSessionTicket> issueSession(@Valid @RequestBody DesktopSessionCreateRequest request) {
        String owner = AuthContext.currentUsernameOrDefault(request.ownerUser());
        DesktopSessionCreateRequest effective = new DesktopSessionCreateRequest(
                request.nodeId(), request.protocol(), owner, request.ttlMinutes());
        return ApiResponse.ok("远程桌面短期连接令牌签发成功", sessionService.issueSession(effective));
    }

    @Operation(summary = "远程桌面会话心跳续期（管理员或本人会话）")
    @PostMapping("/sessions/{sessionKey}/heartbeat")
    public ApiResponse<DesktopSession> heartbeat(@PathVariable String sessionKey) {
        assertOwnerOrAdmin(sessionKey);
        return ApiResponse.ok(sessionService.heartbeat(sessionKey));
    }

    @Operation(summary = "手动回收/结束远程桌面会话（管理员或本人会话）")
    @PostMapping("/sessions/{sessionKey}/revoke")
    public ApiResponse<DesktopSession> revoke(@PathVariable String sessionKey) {
        assertOwnerOrAdmin(sessionKey);
        return ApiResponse.ok("远程桌面会话已回收", sessionService.revoke(sessionKey));
    }

    @Operation(summary = "触发空闲超时与过期会话批量回收（仅管理员）")
    @RequireRole(UserRole.ADMIN)
    @PostMapping("/sessions/reap")
    public ApiResponse<Map<String, Integer>> reapExpired() {
        return ApiResponse.ok(Map.of("reapedCount", sessionService.reapExpiredSessions()));
    }

    private void assertOwnerOrAdmin(String sessionKey) {
        AuthenticatedUser user = AuthContext.get();
        if (user != null && !user.isAdmin()) {
            DesktopSession session = sessionService.getRequiredBySessionKey(sessionKey);
            if (!user.username().equals(session.getOwnerUser())) {
                throw new BusinessException(403, "权限不足：只能操作本人的远程桌面会话");
            }
        }
    }
}
