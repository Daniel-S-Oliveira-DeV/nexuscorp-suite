package br.com.nexuscorp.desktop.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class ClientConfig {

    public static final String APP_VERSION = "1.0.0";

    private final Path dataDir;
    private final Path prefsFile;
    private final Path sqliteDbPath;

    private String serverBaseUrl;
    private boolean kioskMode;

    public ClientConfig(boolean kioskMode) {
        this.kioskMode = kioskMode;
        this.dataDir = Paths.get(System.getProperty("user.home"), ".nexuscorp");
        this.prefsFile = dataDir.resolve("client.properties");
        this.sqliteDbPath = dataDir.resolve("offline_queue.db");
        garantirDiretorio();
        this.serverBaseUrl = carregarServerUrlPadrao();
    }

    public String getServerBaseUrl() {
        return serverBaseUrl;
    }

    public void setServerBaseUrl(String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        String limpa = url.trim();
        while (limpa.endsWith("/")) {
            limpa = limpa.substring(0, limpa.length() - 1);
        }
        this.serverBaseUrl = limpa;
        salvarPreferencias();
    }

    public String getWebSocketUrl() {
        if (serverBaseUrl.startsWith("https://")) {
            return "wss://" + serverBaseUrl.substring("https://".length()) + "/ws";
        }
        if (serverBaseUrl.startsWith("http://")) {
            return "ws://" + serverBaseUrl.substring("http://".length()) + "/ws";
        }
        return "ws://" + serverBaseUrl + "/ws";
    }

    public Path getSqliteDbPath() {
        return sqliteDbPath;
    }

    public boolean isKioskMode() {
        return kioskMode;
    }

    public void setKioskMode(boolean kioskMode) {
        this.kioskMode = kioskMode;
    }

    private void garantirDiretorio() {
        try {
            Files.createDirectories(dataDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Não foi possível criar diretório local ~/.nexuscorp", ex);
        }
    }

    private String carregarServerUrlPadrao() {
        String envUrl = System.getProperty("nexuscorp.server.url");
        if (envUrl != null && !envUrl.isBlank()) {
            return envUrl.trim();
        }
        if (Files.exists(prefsFile)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(prefsFile)) {
                props.load(in);
                String saved = props.getProperty("server.url");
                if (saved != null && !saved.isBlank()) {
                    return saved.trim();
                }
            } catch (IOException ignored) {
            }
        }
        return "http://localhost:8080";
    }

    private void salvarPreferencias() {
        Properties props = new Properties();
        props.setProperty("server.url", serverBaseUrl);
        try (OutputStream out = Files.newOutputStream(prefsFile)) {
            props.store(out, "NexusCorp Suite Desktop Client Preferences");
        } catch (IOException ignored) {
        }
    }
}