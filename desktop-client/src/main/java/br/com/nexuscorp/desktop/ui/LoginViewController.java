package br.com.nexuscorp.desktop.ui;

import br.com.nexuscorp.desktop.NexusCorpDesktopApp;
import br.com.nexuscorp.desktop.config.ClientConfig;
import br.com.nexuscorp.desktop.net.ApiClient;
import br.com.nexuscorp.desktop.service.FxAsync;
import br.com.nexuscorp.shared.dto.AuthContracts.AuthResponse;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class LoginViewController {

    @FXML private TextField serverUrlField;
    @FXML private TextField loginField;
    @FXML private PasswordField senhaField;
    @FXML private Button entrarButton;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Label erroLabel;
    @FXML private Label versaoLabel;

    private NexusCorpDesktopApp app;
    private ClientConfig config;
    private ApiClient apiClient;

    public void init(NexusCorpDesktopApp app, ClientConfig config, ApiClient apiClient) {
        this.app = app;
        this.config = config;
        this.apiClient = apiClient;

        serverUrlField.setText(config.getServerBaseUrl());
        versaoLabel.setText("v" + ClientConfig.APP_VERSION + " • Intranet & HTTPS/WSS");
        erroLabel.setVisible(false);
        erroLabel.setManaged(false);
        loadingIndicator.setVisible(false);
    }

    @FXML
    private void onEntrar() {
        String serverUrl = serverUrlField.getText() != null ? serverUrlField.getText().trim() : "";
        String login = loginField.getText() != null ? loginField.getText().trim() : "";
        String senha = senhaField.getText() != null ? senhaField.getText() : "";

        if (serverUrl.isBlank() || login.isBlank() || senha.isBlank()) {
            mostrarErro("Preencha o endereço do servidor, login e senha.");
            return;
        }

        config.setServerBaseUrl(serverUrl);
        ocultarErro();
        definirCarregando(true);

        FxAsync.run(
                () -> apiClient.login(login, senha),
                this::onLoginSucesso,
                this::onLoginErro
        );
    }

    private void onLoginSucesso(AuthResponse auth) {
        definirCarregando(false);
        app.onAutenticado(auth);
    }

    private void onLoginErro(Throwable ex) {
        definirCarregando(false);
        String msg = ex != null && ex.getMessage() != null ? ex.getMessage() : "Falha inesperada ao autenticar.";
        mostrarErro(msg);
    }

    private void definirCarregando(boolean carregando) {
        entrarButton.setDisable(carregando);
        loadingIndicator.setVisible(carregando);
    }

    private void mostrarErro(String mensagem) {
        erroLabel.setText(mensagem);
        erroLabel.setVisible(true);
        erroLabel.setManaged(true);
    }

    private void ocultarErro() {
        erroLabel.setVisible(false);
        erroLabel.setManaged(false);
    }
}