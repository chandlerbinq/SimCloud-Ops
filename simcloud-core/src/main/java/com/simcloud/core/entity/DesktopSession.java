package com.simcloud.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.simcloud.common.enums.DesktopProtocol;

import java.time.LocalDateTime;

@TableName("desktop_session")
public class DesktopSession {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String sessionKey;
    private Long nodeId;
    private DesktopProtocol protocol;
    private String ownerUser;
    private String status;
    private String tokenHash;
    private String guacamoleConnectionId;
    private LocalDateTime expiresAt;
    private LocalDateTime lastHeartbeatAt;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSessionKey() { return sessionKey; }
    public void setSessionKey(String sessionKey) { this.sessionKey = sessionKey; }
    public Long getNodeId() { return nodeId; }
    public void setNodeId(Long nodeId) { this.nodeId = nodeId; }
    public DesktopProtocol getProtocol() { return protocol; }
    public void setProtocol(DesktopProtocol protocol) { this.protocol = protocol; }
    public String getOwnerUser() { return ownerUser; }
    public void setOwnerUser(String ownerUser) { this.ownerUser = ownerUser; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public String getGuacamoleConnectionId() { return guacamoleConnectionId; }
    public void setGuacamoleConnectionId(String guacamoleConnectionId) { this.guacamoleConnectionId = guacamoleConnectionId; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public LocalDateTime getLastHeartbeatAt() { return lastHeartbeatAt; }
    public void setLastHeartbeatAt(LocalDateTime lastHeartbeatAt) { this.lastHeartbeatAt = lastHeartbeatAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
