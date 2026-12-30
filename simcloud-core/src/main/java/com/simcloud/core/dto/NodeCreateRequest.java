package com.simcloud.core.dto;

import com.simcloud.common.enums.NodeType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NodeCreateRequest(
        @NotBlank(message = "节点名称不能为空") String name,
        @NotBlank(message = "主机 IP/域名不能为空") String host,
        @Min(1) @Max(65535) Integer sshPort,
        @NotBlank(message = "SSH 用户名不能为空") String sshUser,
        String authMode,
        @NotNull(message = "节点类型不能为空") NodeType nodeType,
        String osInfo,
        Integer desktopPort,
        String desktopProtocol
) {
}
