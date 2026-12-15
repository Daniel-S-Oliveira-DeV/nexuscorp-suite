package br.com.nexuscorp.desktop.net;

import br.com.nexuscorp.desktop.config.ClientConfig;
import br.com.nexuscorp.desktop.session.SessionManager;
import br.com.nexuscorp.shared.dto.AuthContracts.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

public class ApiClient {

    private final ClientConfig config;
    private final SessionManager sessionManager;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private volatile Runnable onSessionExpiredCallback;

    public ApiClient(ClientConfig config, SessionManager sessionManager) {
        this.config = config;
        this.sessionManager = sessionManager;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = criarObjectMapper();
    }

    public static ObjectMapper criarObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return mapper;
    }

    public void setOnSessionExpiredCallback(Runnable callback) {
        this.onSessionExpiredCallback = callback;
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    public AuthResponse login(String login, String senha) {
        AuthResponse resp = sendJson("POST", "/api/auth/login", new LoginRequest(login, senha),
                new TypeReference<>() {}, false);
        sessionManager.atualizarSessao(resp);
        return resp;
    }

    public void logout() {
        String rt = sessionManager.getRefreshToken();
        try {
            if (rt != null && !rt.isBlank()) {
                sendJson("POST", "/api/auth/logout", new LogoutRequest(rt), (Class<Void>) null, false);
            }
        } catch (Exception ignored) {
        } finally {
            sessionManager.limpar();
        }
    }

    public <T> T get(String path, Class<T> responseType) {
        return sendJson("GET", path, null, responseType, true);
    }

    public <T> T get(String path, TypeReference<T> typeRef) {
        return sendJson("GET", path, null, typeRef, true);
    }

    public <T> T post(String path, Object body, Class<T> responseType) {
        return sendJson("POST", path, body, responseType, true);
    }

    public <T> T post(String path, Object body, TypeReference<T> typeRef) {
        return sendJson("POST", path, body, typeRef, true);
    }

    public <T> T put(String path, Object body, Class<T> responseType) {
        return sendJson("PUT", path, body, responseType, true);
    }

    public <T> T patch(String path, Object body, Class<T> responseType) {
        return sendJson("PATCH", path, body, responseType, true);
    }

    public void patchVoid(String path, Object body) {
        sendJson("PATCH", path, body, (Class<Void>) null, true);
    }

    public void delete(String path) {
        sendJson("DELETE", path, null, (Class<Void>) null, true);
    }

    public byte[] getBytes(String path) {
        HttpResponse<byte[]> response = executeWithAutoRefresh(() -> buildRequest("GET", path, null, true),
                HttpResponse.BodyHandlers.ofByteArray(), true);
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            return response.body();
        }
        throw parseProblem(response.statusCode(), new String(response.body(), StandardCharsets.UTF_8));
    }

    public <T> T uploadMultipart(String path, String fieldName, Path filePath, String contentType, Class<T> responseType) {
        try {
            String boundary = "----NexusBoundary" + UUID.randomUUID().toString().replace("-", "");
            byte[] fileBytes = Files.readAllBytes(filePath);
            String filename = filePath.getFileName().toString();
            String mime = contentType != null ? contentType : "application/octet-stream";

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            baos.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            baos.write(("Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + filename + "\"\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            baos.write(("Content-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            baos.write(fileBytes);
            baos.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            byte[] payload = baos.toByteArray();

            HttpResponse<String> response = executeWithAutoRefresh(() -> {
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(URI.create(config.getServerBaseUrl() + path))
                        .timeout(Duration.ofSeconds(30))
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(payload));
                String token = sessionManager.getAccessToken();
                if (token != null) {
                    builder.header("Authorization", "Bearer " + token);
                }
                return builder.build();
            }, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8), true);

            return processarRespostaString(response, responseType, null);
        } catch (IOException ex) {
            throw ApiException.networkFailure(ex);
        }
    }

    private <T> T sendJson(String method, String path, Object body, Class<T> clazz, boolean authenticated) {
        HttpResponse<String> response = executeWithAutoRefresh(
                () -> buildRequest(method, path, body, authenticated),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8),
                authenticated
        );
        return processarRespostaString(response, clazz, null);
    }

    private <T> T sendJson(String method, String path, Object body, TypeReference<T> typeRef, boolean authenticated) {
        HttpResponse<String> response = executeWithAutoRefresh(
                () -> buildRequest(method, path, body, authenticated),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8),
                authenticated
        );
        return processarRespostaString(response, null, typeRef);
    }

    private HttpRequest buildRequest(String method, String path, Object body, boolean authenticated) throws IOException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(config.getServerBaseUrl() + path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json");

        if (authenticated && sessionManager.getAccessToken() != null) {
            builder.header("Authorization", "Bearer " + sessionManager.getAccessToken());
        }

        if (body != null) {
            String json = objectMapper.writeValueAsString(body);
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
        } else if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        return builder.build();
    }

    private <R> HttpResponse<R> executeWithAutoRefresh(
            RequestSupplier supplier,
            HttpResponse.BodyHandler<R> handler,
            boolean authenticated
    ) {
        try {
            if (authenticated && sessionManager.isAutenticado() && sessionManager.accessTokenProximoDeExpirar()) {
                tentarRefreshSincronizado(sessionManager.getAccessToken());
            }

            String tokenUsado = sessionManager.getAccessToken();
            HttpResponse<R> response = httpClient.send(supplier.get(), handler);

            if (authenticated && response.statusCode() == 401 && sessionManager.getRefreshToken() != null) {
                if (tentarRefreshSincronizado(tokenUsado)) {
                    response = httpClient.send(supplier.get(), handler);
                } else {
                    sessionManager.limpar();
                    if (onSessionExpiredCallback != null) {
                        onSessionExpiredCallback.run();
                    }
                }
            }
            return response;
        } catch (IOException ex) {
            throw ApiException.networkFailure(ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw ApiException.networkFailure(ex);
        }
    }

    private synchronized boolean tentarRefreshSincronizado(String tokenQueFalhou) {
        String tokenAtual = sessionManager.getAccessToken();
        if (tokenAtual != null && !tokenAtual.equals(tokenQueFalhou)) {
            // Outra thread já concluiu a rotação do token
            return true;
        }
        String rt = sessionManager.getRefreshToken();
        if (rt == null || rt.isBlank()) {
            return false;
        }
        try {
            String json = objectMapper.writeValueAsString(new RefreshRequest(rt));
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(config.getServerBaseUrl() + "/api/auth/refresh"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                AuthResponse novo = objectMapper.readValue(resp.body(), AuthResponse.class);
                sessionManager.atualizarSessao(novo);
                return true;
            }
            return false;
        } catch (Exception ex) {
            return false;
        }
    }

    private <T> T processarRespostaString(HttpResponse<String> response, Class<T> clazz, TypeReference<T> typeRef) {
        int code = response.statusCode();
        if (code >= 200 && code < 300) {
            if (code == 204 || (clazz == null && typeRef == null) || response.body() == null || response.body().isBlank()) {
                return null;
            }
            try {
                if (clazz != null) {
                    return objectMapper.readValue(response.body(), clazz);
                }
                return objectMapper.readValue(response.body(), typeRef);
            } catch (IOException ex) {
                throw new ApiException(code, "Erro de leitura JSON", "Resposta inesperada do servidor: " + ex.getMessage(), "JSON_PARSE_ERROR", false);
            }
        }
        throw parseProblem(code, response.body());
    }

    private ApiException parseProblem(int status, String body) {
        try {
            if (body != null && !body.isBlank()) {
                JsonNode root = objectMapper.readTree(body);
                String title = root.path("title").asText("Erro HTTP " + status);
                String detail = root.path("detail").asText(title);
                String errorCode = root.path("errorCode").asText("HTTP_" + status);
                return new ApiException(status, title, detail, errorCode, false);
            }
        } catch (Exception ignored) {
        }
        return new ApiException(status, "Erro HTTP " + status, "Falha na comunicação com o servidor (HTTP " + status + ").", "HTTP_" + status, false);
    }

    @FunctionalInterface
    private interface RequestSupplier {
        HttpRequest get() throws IOException;
    }
}