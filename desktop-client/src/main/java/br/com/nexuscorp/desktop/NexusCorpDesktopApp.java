package br.com.nexuscorp.desktop;

import br.com.nexuscorp.desktop.config.ClientConfig;
import br.com.nexuscorp.desktop.nativeos.SystemTrayService;
import br.com.nexuscorp.desktop.net.ApiClient;
import br.com.nexuscorp.desktop.net.StompRealtimeClient;
import br.com.nexuscorp.desktop.offline.OfflineQueueService;
import br.com.nexuscorp.desktop.service.FxAsync;
import br.com.nexuscorp.desktop.session.SessionManager;
import br.com.nexuscorp.desktop.ui.LoginViewController;
import br.com.nexuscorp.desktop.ui.MainShellController;
import br.com.nexuscorp.desktop.ui.ThemeManager;
import br.com.nexuscorp.shared.dto.AuthContracts.AuthResponse;
import br.com.nexuscorp.shared.enums.TemaUi;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;

import java.awt.TrayIcon;
import java.io.IOException;
import java.net.URL;

public class NexusCorpDesktopApp extends Application {

    private Stage primaryStage;
    private ClientConfig config;
    private SessionManager sessionManager;
    private ApiClient apiClient;
    private StompRealtimeClient wsClient;
    private OfflineQueueService offlineQueueService;
    private SystemTrayService trayService;
    private ThemeManager themeManager;

    private MainShellController mainShellController;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        boolean kiosk = getParameters().getRaw().contains("--kiosk");

        this.config = new ClientConfig(kiosk);
        this.sessionManager = new SessionManager();
        this.apiClient = new ApiClient(config, sessionManager);
        this.wsClient = new StompRealtimeClient(config, sessionManager);
        this.offlineQueueService = new OfflineQueueService(config);
        this.trayService = new SystemTrayService();
        this.themeManager = new ThemeManager();

        this.themeManager.aplicar(TemaUi.PRIMER_DARK);

        this.apiClient.setOnSessionExpiredCallback(() -> Platform.runLater(this::voltarParaLogin));

        boolean trayOk = trayService.instalar(this::restaurarJanela, this::encerrarCompletamente);
        if (trayOk) {
            Platform.setImplicitExit(false);
            primaryStage.setOnCloseRequest(evt -> {
                evt.consume();
                primaryStage.hide();
                trayService.notificar(
                        "NexusCorp Suite em segundo plano",
                        "O aplicativo continua monitorando alertas na bandeja do sistema.",
                        TrayIcon.MessageType.INFO
                );
            });
        } else {
            primaryStage.setOnCloseRequest(evt -> encerrarCompletamente());
        }

        primaryStage.setTitle("NexusCorp Suite — ITSM & IWMS");
        abrirTelaLogin();
        primaryStage.show();
    }

    public void onAutenticado(AuthResponse auth) {
        if (auth.usuario() != null && auth.usuario().temaPreferido() != null) {
            themeManager.aplicar(auth.usuario().temaPreferido());
        }
        abrirShellPrincipal();
    }

    public void voltarParaLogin() {
        wsClient.desconectar();
        sessionManager.limpar();
        mainShellController = null;
        abrirTelaLogin();
    }

    private void abrirTelaLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = loader.load();
            LoginViewController controller = loader.getController();
            controller.init(this, config, apiClient);

            Scene scene = new Scene(root, 460, 560);
            aplicarCss(scene);
            primaryStage.setMaximized(false);
            primaryStage.setFullScreen(false);
            primaryStage.setResizable(false);
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
        } catch (IOException ex) {
            throw new IllegalStateException("Erro ao carregar login.fxml", ex);
        }
    }

    private void abrirShellPrincipal() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main_shell.fxml"));
            Parent root = loader.load();
            MainShellController controller = loader.getController();
            controller.init(this, sessionManager, apiClient, wsClient, offlineQueueService, trayService, themeManager);
            this.mainShellController = controller;

            Scene scene = new Scene(root, 1280, 800);
            aplicarCss(scene);

            // Atalho global Ctrl+K -> Paleta de Comandos
            scene.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.K, KeyCombination.CONTROL_DOWN),
                    () -> {
                        if (mainShellController != null) {
                            mainShellController.abrirPaletaComandos();
                        }
                    }
            );

            primaryStage.setResizable(true);
            primaryStage.setScene(scene);
            if (config.isKioskMode()) {
                primaryStage.setFullScreen(true);
            } else {
                primaryStage.setMaximized(true);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Erro ao carregar main_shell.fxml", ex);
        }
    }

    private void aplicarCss(Scene scene) {
        URL cssUrl = getClass().getResource("/css/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
    }

    private void restaurarJanela() {
        primaryStage.show();
        primaryStage.setIconified(false);
        primaryStage.toFront();
    }

    private void encerrarCompletamente() {
        wsClient.shutdown();
        trayService.remover();
        FxAsync.shutdown();
        Platform.exit();
        System.exit(0);
    }

    @Override
    public void stop() {
        wsClient.shutdown();
        trayService.remover();
        FxAsync.shutdown();
    }
}