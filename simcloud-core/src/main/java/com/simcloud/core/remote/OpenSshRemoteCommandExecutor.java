package com.simcloud.core.remote;

import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.entity.ClusterNode;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 基于本机 OpenSSH 客户端的密钥认证远程执行器：
 * 1. 兼容现代 Ubuntu 22.04/24.04/26.04 的 ed25519 / ecdsa / rsa-sha2-512 及 OpenSSH 新格式私钥
 * 2. 私钥路径按次透传或通过环境变量 SIMCLOUD_SSH_KEY_PATH 读取，绝不落库
 * 3. 全程使用 ProcessBuilder 参数数组 + stdin 喂脚本，杜绝本地命令注入；强制超时熔断与 64KB 输出截断
 */
@Component
public class OpenSshRemoteCommandExecutor implements RemoteCommandExecutor {

    private static final int MAX_OUTPUT_BYTES = 64 * 1024;

    @Override
    public boolean supports(String authMode) {
        return "PRIVATE_KEY".equalsIgnoreCase(authMode);
    }

    @Override
    public CommandExecResult execute(ClusterNode node, String credential, String command, int timeoutSeconds) {
        long start = System.currentTimeMillis();
        String resolvedKeyPath = resolveKeyPath(credential);
        if (resolvedKeyPath != null && !Files.isRegularFile(Path.of(resolvedKeyPath))) {
            return CommandExecResult.fail("SSH 私钥文件不存在: " + resolvedKeyPath, elapsed(start));
        }

        int port = node.getSshPort() == null ? 22 : node.getSshPort();
        int safeTimeout = Math.max(timeoutSeconds, 3);

        List<String> cmd = new ArrayList<>();
        cmd.add("ssh");
        cmd.add("-o");
        cmd.add("BatchMode=yes");
        cmd.add("-o");
        cmd.add("ConnectTimeout=" + Math.min(safeTimeout, 10));
        cmd.add("-o");
        cmd.add("StrictHostKeyChecking=accept-new");
        cmd.add("-p");
        cmd.add(String.valueOf(port));
        if (resolvedKeyPath != null) {
            cmd.add("-i");
            cmd.add(resolvedKeyPath);
            cmd.add("-o");
            cmd.add("IdentitiesOnly=yes");
        }
        cmd.add(node.getSshUser() + "@" + node.getHost());
        cmd.add("bash -s");

        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            process = pb.start();

            ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
            ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
            AtomicBoolean truncated = new AtomicBoolean(false);

            Process running = process;
            Thread outReader = Thread.startVirtualThread(() -> drainBounded(running.getInputStream(), outBuf, truncated));
            Thread errReader = Thread.startVirtualThread(() -> drainBounded(running.getErrorStream(), errBuf, truncated));

            // Normalize CRLF -> LF so Linux bash executes multi-line scripts cleanly from Windows host
            String normalizedScript = (command == null ? "" : command.replace("\r\n", "\n")) + "\n";
            try (OutputStream stdin = process.getOutputStream()) {
                stdin.write(normalizedScript.getBytes(StandardCharsets.UTF_8));
                stdin.flush();
            } catch (IOException ignored) {
                // Process may exit early on auth failure before consuming stdin
            }

            boolean finished = process.waitFor(safeTimeout, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                outReader.join(500);
                errReader.join(500);
                return CommandExecResult.fail("OpenSSH 命令执行超时 (" + safeTimeout + "s)", elapsed(start));
            }

            outReader.join(1000);
            errReader.join(1000);

            int exitCode = process.exitValue();
            String stdout = outBuf.toString(StandardCharsets.UTF_8);
            String stderr = errBuf.toString(StandardCharsets.UTF_8).trim();
            return new CommandExecResult(exitCode == 0, exitCode, stdout, stderr, elapsed(start), truncated.get());
        } catch (Exception ex) {
            return CommandExecResult.fail("OpenSSH 执行失败: " + ex.getMessage(), elapsed(start));
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    @Override
    public boolean testTcpPort(ClusterNode node, int port, int timeoutMillis) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(node.getHost(), port), timeoutMillis);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String resolveKeyPath(String credential) {
        if (credential != null && !credential.isBlank()) {
            return credential.trim();
        }
        String prop = System.getProperty("simcloud.ssh.key-path");
        if (prop != null && !prop.isBlank()) {
            return prop.trim();
        }
        String env = System.getenv("SIMCLOUD_SSH_KEY_PATH");
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return null;
    }

    private void drainBounded(InputStream in, ByteArrayOutputStream target, AtomicBoolean truncated) {
        byte[] buffer = new byte[4096];
        try (in) {
            int n;
            while ((n = in.read(buffer)) >= 0) {
                int remaining = MAX_OUTPUT_BYTES - target.size();
                if (remaining <= 0) {
                    truncated.set(true);
                    continue;
                }
                int toWrite = Math.min(remaining, n);
                target.write(buffer, 0, toWrite);
                if (toWrite < n) {
                    truncated.set(true);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private long elapsed(long start) {
        return System.currentTimeMillis() - start;
    }
}
