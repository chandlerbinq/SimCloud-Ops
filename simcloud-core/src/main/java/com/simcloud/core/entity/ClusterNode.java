package com.simcloud.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.simcloud.common.enums.NodeStatus;
import com.simcloud.common.enums.NodeType;

import java.time.LocalDateTime;

@TableName("cluster_node")
public class ClusterNode {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String host;
    private Integer sshPort;
    private String sshUser;
    private String authMode;
    private NodeType nodeType;
    private String osInfo;
    private Integer desktopPort;
    private String desktopProtocol;
    private NodeStatus status;
    private Double cpuUsage;
    private Double memUsage;
    private Double diskUsage;
    private String gpuSummary;
    private String lastInspectJson;
    private LocalDateTime lastInspectAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }
    public Integer getSshPort() { return sshPort; }
    public void setSshPort(Integer sshPort) { this.sshPort = sshPort; }
    public String getSshUser() { return sshUser; }
    public void setSshUser(String sshUser) { this.sshUser = sshUser; }
    public String getAuthMode() { return authMode; }
    public void setAuthMode(String authMode) { this.authMode = authMode; }
    public NodeType getNodeType() { return nodeType; }
    public void setNodeType(NodeType nodeType) { this.nodeType = nodeType; }
    public String getOsInfo() { return osInfo; }
    public void setOsInfo(String osInfo) { this.osInfo = osInfo; }
    public Integer getDesktopPort() { return desktopPort; }
    public void setDesktopPort(Integer desktopPort) { this.desktopPort = desktopPort; }
    public String getDesktopProtocol() { return desktopProtocol; }
    public void setDesktopProtocol(String desktopProtocol) { this.desktopProtocol = desktopProtocol; }
    public NodeStatus getStatus() { return status; }
    public void setStatus(NodeStatus status) { this.status = status; }
    public Double getCpuUsage() { return cpuUsage; }
    public void setCpuUsage(Double cpuUsage) { this.cpuUsage = cpuUsage; }
    public Double getMemUsage() { return memUsage; }
    public void setMemUsage(Double memUsage) { this.memUsage = memUsage; }
    public Double getDiskUsage() { return diskUsage; }
    public void setDiskUsage(Double diskUsage) { this.diskUsage = diskUsage; }
    public String getGpuSummary() { return gpuSummary; }
    public void setGpuSummary(String gpuSummary) { this.gpuSummary = gpuSummary; }
    public String getLastInspectJson() { return lastInspectJson; }
    public void setLastInspectJson(String lastInspectJson) { this.lastInspectJson = lastInspectJson; }
    public LocalDateTime getLastInspectAt() { return lastInspectAt; }
    public void setLastInspectAt(LocalDateTime lastInspectAt) { this.lastInspectAt = lastInspectAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
