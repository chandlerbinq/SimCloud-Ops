package com.simcloud.core.remote;

import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.entity.ClusterNode;
import org.springframework.stereotype.Component;

/**
 * 本地离线演示 / 自动化测试用模拟执行器：
 * 模拟真实 Linux 节点巡检输出与部署脚本回显，并模拟 120ms 网络 I/O 延迟以验证 Java 21 虚拟线程并发加速效果。
 */
@Component
public class MockRemoteCommandExecutor implements RemoteCommandExecutor {

    @Override
    public boolean supports(String authMode) {
        return authMode == null || authMode.isBlank() || "MOCK".equalsIgnoreCase(authMode);
    }

    @Override
    public CommandExecResult execute(ClusterNode node, String credential, String command, int timeoutSeconds) {
        long start = System.currentTimeMillis();
        try {
            Thread.sleep(120);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (command.contains("__SIMCLOUD_INSPECT__")) {
            String host = node.getHost() == null ? "" : node.getHost();
            // 约定：名称包含 warn 或 diskfull 的测试节点返回高磁盘占用，便于测试告警逻辑
            double disk = node.getName() != null && node.getName().contains("diskfull") ? 91.5 : 42.3;
            double cpu = node.getName() != null && node.getName().contains("viz") ? 28.4 : 16.8;
            double mem = node.getName() != null && node.getName().contains("viz") ? 51.2 : 33.6;
            String gpu = node.getName() != null && node.getName().contains("viz")
                    ? "NVIDIA T4-4Q (Util 24%, Mem 1420/4096 MiB)"
                    : "No NVIDIA GPU detected";
            String desktopState = node.getDesktopPort() != null ? "active" : "inactive";
            String os = node.getOsInfo() != null ? node.getOsInfo() : "Ubuntu 26.04 LTS";

            String mockOut = String.join("\n",
                    "OS=" + os,
                    "CPU=" + cpu,
                    "MEM=" + mem,
                    "DISK=" + disk,
                    "GPU=" + gpu,
                    "DESKTOP_SVC=" + desktopState,
                    "HOST=" + host
            );
            return new CommandExecResult(true, 0, mockOut, "", System.currentTimeMillis() - start, false);
        }

        String out = "[MOCK SSH -> " + node.getName() + "(" + node.getHost() + ")]\n"
                + "Executed script successfully (exit=0).\n"
                + "Command preview lines: " + command.split("\\R").length;
        return new CommandExecResult(true, 0, out, "", System.currentTimeMillis() - start, false);
    }

    @Override
    public boolean testTcpPort(ClusterNode node, int port, int timeoutMillis) {
        return node.getName() == null || !node.getName().contains("offline");
    }
}
