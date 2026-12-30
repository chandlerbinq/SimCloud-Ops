package com.simcloud.core.ops;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.NodeStatus;
import com.simcloud.core.dto.BatchInspectResponse;
import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.dto.NodeInspectReport;
import com.simcloud.core.entity.ClusterNode;
import com.simcloud.core.mapper.ClusterNodeMapper;
import com.simcloud.core.remote.RemoteCommandExecutor;
import com.simcloud.core.remote.RemoteExecutorRouter;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 多节点并发巡检引擎：
 * - 利用 Java 21 虚拟线程并发执行 SSH 采集与 TCP 端口探测，避免 I/O 阻塞拖慢整批巡检
 * - 单节点异常隔离，不拖垮其他节点
 * - 自动识别 10G 小盘写满（>=85% 易引发 xrdp/Xauthority 黑屏）与桌面服务异常
 */
@Service
public class NodeInspectionService {

    /**
     * 标准化 Linux 一键采集脚本（无外部依赖，兼容 Ubuntu / CentOS / Rocky）
     */
    private static final String INSPECT_SHELL = """
            # __SIMCLOUD_INSPECT__
            OS_NAME=$(grep '^PRETTY_NAME=' /etc/os-release 2>/dev/null | cut -d= -f2 | tr -d '"' || uname -sr)
            CPU_PCT=$(awk '/^cpu /{u=$2+$4; t=$2+$4+$5; if(t>0) printf "%.1f", u*100/t; else print "0.0"}' /proc/stat 2>/dev/null || echo "0.0")
            MEM_PCT=$(free -m 2>/dev/null | awk '/Mem:/{if($2>0) printf "%.1f", $3*100/$2; else print "0.0"}' || echo "0.0")
            DISK_PCT=$(df -P / 2>/dev/null | awk 'NR==2{gsub("%","",$5); print $5}' || echo "0.0")
            if command -v nvidia-smi >/dev/null 2>&1; then
              GPU_INFO=$(nvidia-smi --query-gpu=name,utilization.gpu,memory.used,memory.total --format=csv,noheader 2>/dev/null | head -n 1)
            else
              GPU_INFO="No NVIDIA GPU detected"
            fi
            DESKTOP_SVC=$(systemctl is-active xrdp 2>/dev/null || systemctl is-active vncserver@1 2>/dev/null || echo "inactive")
            echo "OS=$OS_NAME"
            echo "CPU=$CPU_PCT"
            echo "MEM=$MEM_PCT"
            echo "DISK=$DISK_PCT"
            echo "GPU=$GPU_INFO"
            echo "DESKTOP_SVC=$DESKTOP_SVC"
            """;

    private final NodeManagementService nodeService;
    private final ClusterNodeMapper nodeMapper;
    private final RemoteExecutorRouter executorRouter;
    private final ObjectMapper objectMapper;

    public NodeInspectionService(
            NodeManagementService nodeService,
            ClusterNodeMapper nodeMapper,
            RemoteExecutorRouter executorRouter,
            ObjectMapper objectMapper) {
        this.nodeService = nodeService;
        this.nodeMapper = nodeMapper;
        this.executorRouter = executorRouter;
        this.objectMapper = objectMapper;
    }

    public NodeInspectReport inspectSingle(Long nodeId, String sshCredential) {
        ClusterNode node = nodeService.getRequired(nodeId);
        return doInspect(node, sshCredential);
    }

    public BatchInspectResponse inspectAll(Map<Long, String> nodeCredentials) {
        long batchStart = System.currentTimeMillis();
        List<ClusterNode> nodes = nodeService.listAll();
        Map<Long, String> creds = nodeCredentials == null ? Map.of() : nodeCredentials;

        List<NodeInspectReport> reports;
        try (ExecutorService vtExecutor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<NodeInspectReport>> futures = nodes.stream()
                    .map(node -> CompletableFuture
                            .supplyAsync(() -> doInspect(node, creds.get(node.getId())), vtExecutor)
                            .orTimeout(15, TimeUnit.SECONDS)
                            .exceptionally(ex -> buildOfflineReport(node, "巡检超时或异常: " + ex.getMessage(), 15000)))
                    .toList();

            reports = futures.stream().map(CompletableFuture::join).toList();
        }

        int online = (int) reports.stream().filter(r -> r.status() == NodeStatus.ONLINE).count();
        int degraded = (int) reports.stream().filter(r -> r.status() == NodeStatus.DEGRADED).count();
        int offline = (int) reports.stream().filter(r -> r.status() == NodeStatus.OFFLINE).count();
        return new BatchInspectResponse(
                reports.size(),
                online,
                degraded,
                offline,
                System.currentTimeMillis() - batchStart,
                reports
        );
    }

    private NodeInspectReport doInspect(ClusterNode node, String credential) {
        long start = System.currentTimeMillis();
        RemoteCommandExecutor executor = executorRouter.resolve(node.getAuthMode());
        CommandExecResult execResult = executor.execute(node, credential, INSPECT_SHELL, 10);
        if (!execResult.success()) {
            NodeInspectReport offline = buildOfflineReport(node, execResult.stderr(), System.currentTimeMillis() - start);
            persistReport(node, offline);
            return offline;
        }

        Map<String, String> kv = parseKeyValues(execResult.stdout());
        String osInfo = kv.getOrDefault("OS", node.getOsInfo() == null ? "Unknown Linux" : node.getOsInfo());
        double cpu = parseDouble(kv.get("CPU"));
        double mem = parseDouble(kv.get("MEM"));
        double disk = parseDouble(kv.get("DISK"));
        String gpu = kv.getOrDefault("GPU", "No NVIDIA GPU detected");
        boolean desktopSvcActive = "active".equalsIgnoreCase(kv.getOrDefault("DESKTOP_SVC", "inactive"));

        boolean desktopPortOk = true;
        if (node.getDesktopPort() != null && node.getDesktopPort() > 0) {
            desktopPortOk = executor.testTcpPort(node, node.getDesktopPort(), 2000);
        }

        List<String> alerts = new ArrayList<>();
        if (disk >= 85.0) {
            alerts.add("根分区磁盘占用 " + disk + "% >= 85%，存在 Xauthority 无法写入导致云桌面黑屏或求解中断风险");
        }
        if (mem >= 90.0) {
            alerts.add("内存占用 " + mem + "% >= 90%，存在 OOM Killer 强杀求解器风险");
        }
        if (node.getDesktopPort() != null && (!desktopPortOk || !desktopSvcActive)) {
            alerts.add("远程桌面通道异常（端口可达=" + desktopPortOk + ", 服务状态=" + (desktopSvcActive ? "active" : "inactive") + "）");
        }

        NodeStatus status = alerts.isEmpty() ? NodeStatus.ONLINE : NodeStatus.DEGRADED;
        String threadLabel = (Thread.currentThread().isVirtual() ? "virtual:" : "platform:") + Thread.currentThread().getName();
        NodeInspectReport report = new NodeInspectReport(
                node.getId(),
                node.getName(),
                node.getHost(),
                status,
                osInfo,
                cpu,
                mem,
                disk,
                gpu,
                desktopPortOk,
                desktopSvcActive,
                alerts,
                System.currentTimeMillis() - start,
                threadLabel,
                LocalDateTime.now()
        );
        persistReport(node, report);
        return report;
    }

    private NodeInspectReport buildOfflineReport(ClusterNode node, String errorMsg, long durationMs) {
        String threadLabel = (Thread.currentThread().isVirtual() ? "virtual:" : "platform:") + Thread.currentThread().getName();
        return new NodeInspectReport(
                node.getId(),
                node.getName(),
                node.getHost(),
                NodeStatus.OFFLINE,
                node.getOsInfo(),
                0.0,
                0.0,
                0.0,
                "Unavailable",
                false,
                false,
                List.of(errorMsg == null || errorMsg.isBlank() ? "节点不可达" : errorMsg),
                durationMs,
                threadLabel,
                LocalDateTime.now()
        );
    }

    private void persistReport(ClusterNode node, NodeInspectReport report) {
        node.setStatus(report.status());
        node.setOsInfo(report.osInfo());
        node.setCpuUsage(report.cpuUsage());
        node.setMemUsage(report.memUsage());
        node.setDiskUsage(report.diskUsage());
        node.setGpuSummary(report.gpuSummary());
        node.setLastInspectAt(report.inspectedAt());
        node.setUpdatedAt(LocalDateTime.now());
        try {
            node.setLastInspectJson(objectMapper.writeValueAsString(report));
        } catch (Exception ignored) {
            node.setLastInspectJson("{}");
        }
        nodeMapper.updateById(node);
    }

    private Map<String, String> parseKeyValues(String stdout) {
        Map<String, String> map = new HashMap<>();
        if (stdout == null) {
            return map;
        }
        for (String line : stdout.split("\\R")) {
            int idx = line.indexOf('=');
            if (idx > 0) {
                map.put(line.substring(0, idx).trim(), line.substring(idx + 1).trim());
            }
        }
        return map;
    }

    private double parseDouble(String val) {
        if (val == null || val.isBlank()) {
            return 0.0;
        }
        try {
            return Double.parseDouble(val.trim());
        } catch (NumberFormatException ex) {
            return 0.0;
        }
    }
}
