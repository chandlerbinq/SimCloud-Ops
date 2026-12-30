package com.simcloud.core.remote;

import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.simcloud.core.dto.CommandExecResult;
import com.simcloud.core.entity.ClusterNode;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * 基于 JSch 的真实 SSH 远程执行器：
 * 1. 支持密码 / 私钥路径认证（凭据仅按次透传，不落数据库）
 * 2. 强制连接与读取超时熔断，防止僵尸 SSH 挂死线程
 * 3. 单次命令输出上限 64KB 自动截断，防止求解器或巡检大输出导致 JVM OOM
 */
@Component
public class JschRemoteCommandExecutor implements RemoteCommandExecutor {

    private static final int MAX_OUTPUT_BYTES = 64 * 1024;

    @Override
    public boolean supports(String authMode) {
        return "PASSWORD".equalsIgnoreCase(authMode);
    }

    @Override
    public CommandExecResult execute(ClusterNode node, String credential, String command, int timeoutSeconds) {
        long start = System.currentTimeMillis();
        Session session = null;
        ChannelExec channel = null;
        try {
            JSch jsch = new JSch();
            if ("PRIVATE_KEY".equalsIgnoreCase(node.getAuthMode()) && credential != null && !credential.isBlank()) {
                jsch.addIdentity(credential);
            }

            int port = node.getSshPort() == null ? 22 : node.getSshPort();
            session = jsch.getSession(node.getSshUser(), node.getHost(), port);
            if ("PASSWORD".equalsIgnoreCase(node.getAuthMode())) {
                if (credential == null || credential.isBlank()) {
                    return CommandExecResult.fail("SSH 密码未提供（安全策略要求凭据不落库，请在请求中传入）", elapsed(start));
                }
                session.setPassword(credential);
            }

            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "no");
            session.setConfig(config);
            int timeoutMs = Math.max(timeoutSeconds, 3) * 1000;
            session.connect(Math.min(timeoutMs, 8000));

            channel = (ChannelExec) session.openChannel("exec");
            channel.setCommand(command);
            channel.setInputStream(null);

            InputStream stdoutIn = channel.getInputStream();
            InputStream stderrIn = channel.getErrStream();
            channel.connect(Math.min(timeoutMs, 5000));

            ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
            ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            boolean truncated = false;
            long deadline = System.currentTimeMillis() + timeoutMs;

            while (true) {
                while (stdoutIn.available() > 0) {
                    int n = stdoutIn.read(buffer);
                    if (n < 0) break;
                    truncated |= appendBounded(outBuf, buffer, n);
                }
                while (stderrIn.available() > 0) {
                    int n = stderrIn.read(buffer);
                    if (n < 0) break;
                    truncated |= appendBounded(errBuf, buffer, n);
                }
                if (channel.isClosed()) {
                    if (stdoutIn.available() > 0 || stderrIn.available() > 0) {
                        continue;
                    }
                    break;
                }
                if (System.currentTimeMillis() > deadline) {
                    channel.disconnect();
                    return CommandExecResult.fail("SSH 命令执行超时 (" + timeoutSeconds + "s)", elapsed(start));
                }
                Thread.sleep(50);
            }

            int exitCode = channel.getExitStatus();
            String stdout = outBuf.toString(StandardCharsets.UTF_8);
            String stderr = errBuf.toString(StandardCharsets.UTF_8);
            return new CommandExecResult(exitCode == 0, exitCode, stdout, stderr, elapsed(start), truncated);
        } catch (Exception ex) {
            return CommandExecResult.fail("SSH 执行失败: " + ex.getMessage(), elapsed(start));
        } finally {
            if (channel != null && channel.isConnected()) {
                channel.disconnect();
            }
            if (session != null && session.isConnected()) {
                session.disconnect();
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

    private boolean appendBounded(ByteArrayOutputStream target, byte[] data, int length) {
        int remaining = MAX_OUTPUT_BYTES - target.size();
        if (remaining <= 0) {
            return true;
        }
        int toWrite = Math.min(remaining, length);
        target.write(data, 0, toWrite);
        return toWrite < length;
    }

    private long elapsed(long start) {
        return System.currentTimeMillis() - start;
    }
}
