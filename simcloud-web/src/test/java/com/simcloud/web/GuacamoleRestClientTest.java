package com.simcloud.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.DesktopProtocol;
import com.simcloud.core.desktop.GuacamoleRestClient;
import com.simcloud.core.entity.ClusterNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class GuacamoleRestClientTest {

    private static HttpServer server;
    private static String baseUrl;
    private static final AtomicReference<String> lastLoginForm = new AtomicReference<>("");
    private static final AtomicReference<String> lastCreateBody = new AtomicReference<>("");
    private static final AtomicInteger tokenRequests = new AtomicInteger();
    private static final AtomicInteger createRequests = new AtomicInteger();
    private static final AtomicBoolean deleteCalled = new AtomicBoolean(false);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @BeforeAll
    static void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/guacamole/api/tokens", exchange -> {
            lastLoginForm.set(readBody(exchange));
            tokenRequests.incrementAndGet();
            respondJson(exchange, 200, "{\"authToken\":\"tok-1\",\"dataSource\":\"postgresql\",\"availableDataSources\":[\"postgresql\"]}");
        });
        server.createContext("/guacamole/api/session/data/postgresql/connections", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.endsWith("/42") && "DELETE".equals(exchange.getRequestMethod())) {
                deleteCalled.set(true);
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            String query = exchange.getRequestURI().getQuery();
            if (query == null || !query.contains("token=tok-1")) {
                respondJson(exchange, 401, "{\"message\":\"Unauthorized\"}");
                return;
            }
            lastCreateBody.set(readBody(exchange));
            createRequests.incrementAndGet();
            respondJson(exchange, 200, "{\"identifier\":\"42\",\"name\":\"simcloud-desk-1\"}");
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/guacamole";
    }

    @AfterAll
    static void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @BeforeEach
    void reset() {
        lastLoginForm.set("");
        lastCreateBody.set("");
        tokenRequests.set(0);
        createRequests.set(0);
        deleteCalled.set(false);
    }

    @Test
    void shouldLoginWithServiceAccountCreateAndDeleteConnection() throws Exception {
        GuacamoleRestClient client = new GuacamoleRestClient(
                MAPPER, baseUrl, "", "svc-guac", "svc-pass", "", "", "");

        ClusterNode node = new ClusterNode();
        node.setName("rdp-node");
        node.setHost("192.0.2.50");
        node.setDesktopPort(3389);
        node.setSshUser("ubuntu");

        String identifier = client.createConnection("desk-1", node, DesktopProtocol.RDP, "admin");

        assertThat(identifier).isEqualTo("42");
        assertThat(tokenRequests.get()).isEqualTo(1);
        assertThat(lastLoginForm.get()).contains("username=svc-guac").contains("password=svc-pass");

        JsonNode body = MAPPER.readTree(lastCreateBody.get());
        assertThat(body.path("parentIdentifier").asText()).isEqualTo("ROOT");
        assertThat(body.path("name").asText()).isEqualTo("simcloud-desk-1");
        assertThat(body.path("protocol").asText()).isEqualTo("rdp");
        assertThat(body.path("parameters").path("hostname").asText()).isEqualTo("192.0.2.50");
        assertThat(body.path("parameters").path("port").asText()).isEqualTo("3389");
        assertThat(body.path("parameters").path("ignore-cert").asText()).isEqualTo("true");
        assertThat(body.has("attributes")).isTrue();
        assertThat(body.path("attributes").isObject()).isTrue();

        String launchUrl = client.buildLaunchUrl(identifier);
        assertThat(launchUrl).isEqualTo(baseUrl + "/#/client/NDI=");

        client.deleteConnection(identifier);
        assertThat(deleteCalled.get()).isTrue();
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void respondJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
