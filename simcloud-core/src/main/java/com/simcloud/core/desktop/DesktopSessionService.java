package com.simcloud.core.desktop;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.DesktopProtocol;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.dto.DesktopSessionCreateRequest;
import com.simcloud.core.dto.DesktopSessionTicket;
import com.simcloud.core.entity.ClusterNode;
import com.simcloud.core.entity.DesktopSession;
import com.simcloud.core.mapper.DesktopSessionMapper;
import com.simcloud.core.ops.NodeManagementService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 无插件 Web 远程桌面（Apache Guacamole RDP/VNC/SSH）会话与短期鉴权服务：
 * 1. 不向浏览器暴露目标主机的真实内网密码与直连凭据
 * 2. 后端按 HMAC-SHA256 签发短期加密会话票据，数据库仅持久化 SHA-256 摘要 (tokenHash)
 * 3. 支持客户端心跳续期、管理员手动踢出与过期会话批量回收（释放 GPU / 桌面槽位）
 */
@Service
public class DesktopSessionService {

    private final DesktopSessionMapper sessionMapper;
    private final NodeManagementService nodeService;
    private final ObjectMapper objectMapper;
    private final String guacamoleBaseUrl;
    private final String secretKey;

    public DesktopSessionService(
            DesktopSessionMapper sessionMapper,
            NodeManagementService nodeService,
            ObjectMapper objectMapper,
            @Value("${simcloud.desktop.guacamole-url:http://localhost:8085/guacamole}") String guacamoleBaseUrl,
            @Value("${simcloud.desktop.secret-key:simcloud-dev-guac-secret-key-2026}") String secretKey) {
        this.sessionMapper = sessionMapper;
        this.nodeService = nodeService;
        this.objectMapper = objectMapper;
        this.guacamoleBaseUrl = guacamoleBaseUrl.endsWith("/")
                ? guacamoleBaseUrl.substring(0, guacamoleBaseUrl.length() - 1)
                : guacamoleBaseUrl;
        this.secretKey = secretKey;
    }

    public List<DesktopSession> listAll() {
        return sessionMapper.selectList(new LambdaQueryWrapper<DesktopSession>().orderByDesc(DesktopSession::getId));
    }

    public DesktopSessionTicket issueSession(DesktopSessionCreateRequest req) {
        ClusterNode node = nodeService.getRequired(req.nodeId());
        DesktopProtocol protocol = resolveProtocol(req.protocol(), node);
        if (protocol != DesktopProtocol.SSH && (node.getDesktopPort() == null || node.getDesktopPort() <= 0)) {
            throw new BusinessException("目标节点未配置远程桌面端口（RDP/VNC）: " + node.getName());
        }

        int ttl = req.ttlMinutes() == null ? 60 : req.ttlMinutes();
        String owner = (req.ownerUser() == null || req.ownerUser().isBlank()) ? "admin" : req.ownerUser().trim();
        String sessionKey = "desk-" + UUID.randomUUID().toString().substring(0, 10);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusMinutes(ttl);

        String signedToken = buildSignedGuacamoleToken(sessionKey, node, protocol, owner, expiresAt);
        String tokenHash = sha256Hex(signedToken);

        DesktopSession session = new DesktopSession();
        session.setSessionKey(sessionKey);
        session.setNodeId(node.getId());
        session.setProtocol(protocol);
        session.setOwnerUser(owner);
        session.setStatus("ACTIVE");
        session.setTokenHash(tokenHash);
        session.setExpiresAt(expiresAt);
        session.setLastHeartbeatAt(now);
        session.setCreatedAt(now);
        sessionMapper.insert(session);

        String launchUrl = guacamoleBaseUrl + "/#/?token=" + signedToken;
        return new DesktopSessionTicket(
                session.getId(),
                sessionKey,
                node.getId(),
                node.getName(),
                protocol,
                owner,
                session.getStatus(),
                signedToken,
                launchUrl,
                expiresAt,
                now
        );
    }

    public DesktopSession heartbeat(String sessionKey) {
        DesktopSession session = getBySessionKey(sessionKey);
        if (!"ACTIVE".equals(session.getStatus())) {
            throw new BusinessException("会话已失效 (" + session.getStatus() + ")，请重新签发远程桌面连接");
        }
        LocalDateTime now = LocalDateTime.now();
        if (session.getExpiresAt().isBefore(now)) {
            session.setStatus("EXPIRED");
            sessionMapper.updateById(session);
            throw new BusinessException("远程桌面会话已超时回收，请重新申请连接");
        }
        session.setLastHeartbeatAt(now);
        sessionMapper.updateById(session);
        return session;
    }

    public DesktopSession revoke(String sessionKey) {
        DesktopSession session = getBySessionKey(sessionKey);
        session.setStatus("REVOKED");
        sessionMapper.updateById(session);
        return session;
    }

    public int reapExpiredSessions() {
        LocalDateTime now = LocalDateTime.now();
        List<DesktopSession> activeList = sessionMapper.selectList(
                new LambdaQueryWrapper<DesktopSession>().eq(DesktopSession::getStatus, "ACTIVE"));
        int reaped = 0;
        for (DesktopSession s : activeList) {
            boolean expired = s.getExpiresAt() != null && s.getExpiresAt().isBefore(now);
            boolean idleTooLong = s.getLastHeartbeatAt() != null && s.getLastHeartbeatAt().plusMinutes(30).isBefore(now);
            if (expired || idleTooLong) {
                s.setStatus("EXPIRED");
                sessionMapper.updateById(s);
                reaped++;
            }
        }
        return reaped;
    }

    public DesktopSession getRequiredBySessionKey(String sessionKey) {
        return getBySessionKey(sessionKey);
    }

    private DesktopSession getBySessionKey(String sessionKey) {
        DesktopSession s = sessionMapper.selectOne(new LambdaQueryWrapper<DesktopSession>()
                .eq(DesktopSession::getSessionKey, sessionKey));
        if (s == null) {
            throw new BusinessException(404, "远程桌面会话不存在: " + sessionKey);
        }
        return s;
    }

    private DesktopProtocol resolveProtocol(DesktopProtocol requested, ClusterNode node) {
        if (requested != null) {
            return requested;
        }
        if (node.getDesktopProtocol() != null && !node.getDesktopProtocol().isBlank()) {
            return DesktopProtocol.valueOf(node.getDesktopProtocol().trim().toUpperCase());
        }
        return DesktopProtocol.RDP;
    }

    private String buildSignedGuacamoleToken(
            String sessionKey,
            ClusterNode node,
            DesktopProtocol protocol,
            String owner,
            LocalDateTime expiresAt) {
        try {
            int port = protocol == DesktopProtocol.SSH
                    ? (node.getSshPort() == null ? 22 : node.getSshPort())
                    : node.getDesktopPort();

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sessionKey", sessionKey);
            payload.put("username", owner);
            payload.put("expires", expiresAt.toInstant(ZoneOffset.UTC).toEpochMilli());
            payload.put("connection", Map.of(
                    "protocol", protocol.name().toLowerCase(),
                    "hostname", node.getHost(),
                    "port", port
            ));

            String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(payload));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String sigB64 = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(payloadB64.getBytes(StandardCharsets.UTF_8)));
            return payloadB64 + "." + sigB64;
        } catch (Exception ex) {
            throw new BusinessException(500, "签发 Guacamole 短期令牌失败: " + ex.getMessage());
        }
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new BusinessException(500, "令牌摘要计算失败: " + ex.getMessage());
        }
    }
}
