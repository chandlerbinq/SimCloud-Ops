package com.simcloud.core.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.DesktopProtocol;
import com.simcloud.common.exception.BusinessException;
import com.simcloud.core.entity.ClusterNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Apache Guacamole REST API 客户端（服务账号模式）：
 * 1. 服务账号 POST {base}/api/tokens 登录换取 authToken 与 dataSource
 * 2. 在 dataSource 下创建/删除 RDP/VNC/SSH 连接
 * 3. 生成浏览器直连地址 {guacamole-url}/#/client/{base64(connectionIdentifier)}
 */
@Component
public class GuacamoleRestClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);

    private final ObjectMapper objectMapper;
    private final String guacamoleBaseUrl;
    private final String apiBaseUrl;
    private final String serviceUsername;
    private final String servicePassword;
    private final String configuredDataSource;
    private final String targetUsername;
    private final String targetPassword;
    private final HttpClient httpClient;

    private volatile AuthSession authSession;

    private record AuthSession(String authToken, String dataSource) {
    }

    public GuacamoleRestClient(
            ObjectMapper objectMapper,
            @Value("${simcloud.desktop.guacamole-url:http://localhost:8085/guacamole}") String guacamoleBaseUrl,
            @Value("${simcloud.desktop.guacamole-api-url:}") String guacamoleApiUrl,
            @Value("${simcloud.desktop.guacamole-service-username:}") String serviceUsername,
            @Value("${simcloud.desktop.guacamole-service-password:}") String servicePassword,
            @Value("${simcloud.desktop.guacamole-data-source:}") String dataSource,
            @Value("${simcloud.desktop.target-username:}") String targetUsername,
            @Value("${simcloud.desktop.target-password:}") String targetPassword) {
        this.objectMapper = objectMapper;
        this.guacamoleBaseUrl = trimTrailingSlash(guacamoleBaseUrl);
        this.apiBaseUrl = (guacamoleApiUrl == null || guacamoleApiUrl.isBlank())
                ? this.guacamoleBaseUrl + "/api"
                : trimTrailingSlash(guacamoleApiUrl.trim());
        this.serviceUsername = serviceUsername == null ? "" : serviceUsername.trim();
        this.servicePassword = servicePassword == null ? "" : servicePassword;
        this.configuredDataSource = dataSource == null ? "" : dataSource.trim();
        this.targetUsername = targetUsername == null ? "" : targetUsername.trim();
        this.targetPassword = targetPassword == null ? "" : targetPassword;
        this.httpClient = HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT).build();
    }

    /**
     * 使用服务账号登录 Guacamole，返回连接标识。
     */
    public String createConnection(String sessionKey, ClusterNode node, DesktopProtocol protocol, String owner) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("hostname", node.getHost());
        int port = protocol == DesktopProtocol.SSH
                ? (node.getSshPort() == null ? 22 : node.getSshPort())
                : (node.getDesktopPort() == null ? 3389 : node.getDesktopPort());
        parameters.put("port", String.valueOf(port));

        if (protocol == DesktopProtocol.RDP || protocol == DesktopProtocol.VNC) {
            parameters.put("ignore-cert", "true");
        }
        if (protocol == DesktopProtocol.SSH) {
            if (node.getSshUser() != null && !node.getSshUser().isBlank()) {
                parameters.put("username", node.getSshUser());
            }
        } else {
            if (!targetUsername.isBlank()) {
                parameters.put("username", targetUsername);
            }
            if (!targetPassword.isBlank()) {
                parameters.put("password", targetPassword);
            }
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parentIdentifier", "ROOT");
        body.put("name", "simcloud-" + sessionKey);
        body.put("protocol", protocol.name().toLowerCase());
        body.put("parameters", parameters);
        body.put("attributes", Map.of());

        String path = "/session/data/" + encodePathSegment(currentDataSource()) + "/connections";
        HttpResponse<String> resp = sendAuthorized("POST", path, body);
        if (resp.statusCode() != 200 && resp.statusCode() != 201) {
            throw new BusinessException("Guacamole 创建连接失败: HTTP " + resp.statusCode() + " " + safePreview(resp.body()));
        }
        try {
            JsonNode json = objectMapper.readTree(resp.body());
            String identifier = json.path("identifier").asText("");
            if (identifier.isBlank()) {
                throw new BusinessException("Guacamole 创建连接成功但未返回 connection identifier");
            }
            return identifier;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Guacamole 创建连接响应解析失败: " + ex.getMessage());
        }
    }

    /**
     * 删除 Guacamole 中的连接（用于会话撤销/过期回收）。
     */
    public void deleteConnection(String connectionIdentifier) {
        if (connectionIdentifier == null || connectionIdentifier.isBlank()) {
            return;
        }
        String path = "/session/data/" + encodePathSegment(currentDataSource())
                + "/connections/" + encodePathSegment(connectionIdentifier.trim());
        HttpResponse<String> resp;
        try {
            resp = sendAuthorized("DELETE", path, null);
        } catch (BusinessException ex) {
            throw ex;
        }
        if (resp.statusCode() == 404) {
            return;
        }
        if (resp.statusCode() != 200 && resp.statusCode() != 204) {
            throw new BusinessException("Guacamole 删除连接失败: HTTP " + resp.statusCode() + " " + safePreview(resp.body()));
        }
    }

    public String buildLaunchUrl(String connectionIdentifier) {
        String encodedId = Base64.getEncoder()
                .encodeToString(connectionIdentifier.getBytes(StandardCharsets.UTF_8));
        return guacamoleBaseUrl + "/#/client/" + encodedId;
    }

    private String currentDataSource() {
        if (!configuredDataSource.isBlank()) {
            return configuredDataSource;
        }
        AuthSession session = authSession;
        if (session != null && session.dataSource() != null && !session.dataSource().isBlank()) {
            return session.dataSource();
        }
        // Ensure dataSource is known before building the request path
        return ensureSession().dataSource();
    }

    private synchronized AuthSession ensureSession() {
        return ensureSession(false);
    }

    private synchronized AuthSession ensureSession(boolean forceRefresh) {
        if (!forceRefresh && authSession != null) {
            return authSession;
        }
        if (serviceUsername.isBlank() || servicePassword.isBlank()) {
            throw new BusinessException("Guacamole 服务账号未配置（GUACAMOLE_SERVICE_USERNAME / GUACAMOLE_SERVICE_PASSWORD）");
        }
        try {
            String form = "username=" + URLEncoder.encode(serviceUsername, StandardCharsets.UTF_8)
                    + "&password=" + URLEncoder.encode(servicePassword, StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder(URI.create(apiBaseUrl + "/tokens"))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                throw new BusinessException("Guacamole 服务账号登录失败: HTTP " + resp.statusCode() + " " + safePreview(resp.body()));
            }
            JsonNode json = objectMapper.readTree(resp.body());
            String token = json.path("authToken").asText("");
            if (token.isBlank()) {
                throw new BusinessException("Guacamole 登录响应缺少 authToken");
            }
            String dataSource = configuredDataSource;
            if (dataSource.isBlank()) {
                dataSource = json.path("dataSource").asText("");
            }
            if (dataSource.isBlank() && json.path("availableDataSources").isArray()
                    && json.path("availableDataSources").size() > 0) {
                dataSource = json.path("availableDataSources").get(0).asText("");
            }
            if (dataSource.isBlank()) {
                dataSource = "default";
            }
            authSession = new AuthSession(token, dataSource);
            return authSession;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Guacamole 服务账号登录异常: " + ex.getMessage());
        }
    }

    private HttpResponse<String> sendAuthorized(String method, String path, Object body) {
        for (int attempt = 0; attempt < 2; attempt++) {
            AuthSession session = ensureSession(attempt > 0);
            try {
                HttpRequest.Builder builder = HttpRequest.newBuilder(
                                URI.create(apiBaseUrl + path + (path.contains("?") ? "&" : "?")
                                        + "token=" + URLEncoder.encode(session.authToken(), StandardCharsets.UTF_8)))
                        .timeout(REQUEST_TIMEOUT);
                if (body != null) {
                    builder.header("Content-Type", "application/json")
                            .method(method, HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
                } else {
                    builder.method(method, HttpRequest.BodyPublishers.noBody());
                }
                HttpResponse<String> resp = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
                if ((resp.statusCode() == 401 || resp.statusCode() == 403) && attempt == 0) {
                    synchronized (this) {
                        authSession = null;
                    }
                    continue;
                }
                return resp;
            } catch (BusinessException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new BusinessException("调用 Guacamole REST API 异常: " + ex.getMessage());
            }
        }
        throw new BusinessException("Guacamole 认证失败，重试后仍无法访问");
    }

    private String encodePathSegment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String safePreview(String body) {
        if (body == null) {
            return "";
        }
        String trimmed = body.trim();
        return trimmed.length() > 300 ? trimmed.substring(0, 300) : trimmed;
    }

    private String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
