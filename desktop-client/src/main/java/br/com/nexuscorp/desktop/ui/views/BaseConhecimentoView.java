package br.com.nexuscorp.desktop.ui.views;

import br.com.nexuscorp.desktop.net.ApiClient;
import br.com.nexuscorp.desktop.service.FxAsync;
import br.com.nexuscorp.desktop.session.SessionManager;
import br.com.nexuscorp.shared.dto.ItsmContracts.ArtigoKbRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.ArtigoKbResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public class BaseConhecimentoView extends BorderPane {

    private final ApiClient apiClient;
    private final SessionManager sessionManager;
    private final Consumer<String> onStatusMessage;

    private final TextField txtBusca = new TextField();
    private final ObservableList<ArtigoKbResponse> artigos = FXCollections.observableArrayList();
    private final ListView<ArtigoKbResponse> lista = new ListView<>(artigos);
    private final VBox leitor = new VBox(12);

    public BaseConhecimentoView(
            ApiClient apiClient,
            SessionManager sessionManager,
            Consumer<String> onStatusMessage
    ) {
        this.apiClient = apiClient;
        this.sessionManager = sessionManager;
        this.onStatusMessage = onStatusMessage;

        montarTopo();
        montarCorpo();
        carregarArtigos("");
    }

    private void montarTopo() {
        Label titulo = new Label("Base de Conhecimento (KB)");
        titulo.getStyleClass().add("page-title");

        txtBusca.setPromptText("Pesquisar solução (ex.: vpn, impressora, senha)...");
        txtBusca.setPrefWidth(300);
        txtBusca.setOnAction(e -> carregarArtigos(txtBusca.getText()));

        Button btnBuscar = new Button("Pesquisar", new FontIcon(Feather.SEARCH));
        btnBuscar.setOnAction(e -> carregarArtigos(txtBusca.getText()));

        Button btnTodos = new Button("Ver Todos");
        btnTodos.setOnAction(e -> {
            txtBusca.clear();
            carregarArtigos("");
        });

        Button btnNovo = new Button("Novo Artigo", new FontIcon(Feather.PLUS));
        btnNovo.getStyleClass().add("accent");
        btnNovo.setVisible(sessionManager.hasPermission("BASE_CONHECIMENTO_GERENCIAR"));
        btnNovo.setManaged(btnNovo.isVisible());
        btnNovo.setOnAction(e -> abrirDialogNovoArtigo());

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox barra = new HBox(10, titulo, sp, txtBusca, btnBuscar, btnTodos, btnNovo);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.setPadding(new Insets(14, 18, 12, 18));
        barra.getStyleClass().add("topbar");
        setTop(barra);
    }

    private void montarCorpo() {
        lista.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ArtigoKbResponse item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.titulo() + "\n" + item.votosUteis() + " voto(s) útil(is) • " + item.visualizacoes() + " leitura(s)");
                }
            }
        });
        lista.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                FxAsync.run(
                        () -> apiClient.get("/api/kb/" + n.id(), ArtigoKbResponse.class),
                        this::renderizarArtigo,
                        err -> DesktopUiUtils.mostrarErro("Erro ao abrir artigo", err)
                );
            }
        });

        leitor.setPadding(new Insets(20));
        leitor.getChildren().setAll(new Label("Selecione um artigo à esquerda para visualizar o passo a passo."));

        SplitPane split = new SplitPane(lista, new ScrollPane(leitor));
        split.setDividerPositions(0.38);
        setCenter(split);
    }

    private void renderizarArtigo(ArtigoKbResponse art) {
        leitor.getChildren().clear();

        Label lblTitulo = new Label(art.titulo());
        lblTitulo.setStyle("-fx-font-size: 19px; -fx-font-weight: bold;");
        lblTitulo.setWrapText(true);

        String tags = art.palavrasChave() != null && !art.palavrasChave().isEmpty()
                ? "Tags: " + String.join(", ", art.palavrasChave())
                : "";
        Label lblMeta = new Label("Autor: " + art.autorNome()
                + " • Visualizações: " + art.visualizacoes()
                + " • Votos úteis: " + art.votosUteis()
                + (tags.isEmpty() ? "" : "\n" + tags));
        lblMeta.getStyleClass().add("muted-hint");

        TextArea txtCorpo = new TextArea((art.resumo() != null && !art.resumo().isBlank() ? art.resumo() + "\n\n" : "") + art.conteudo());
        txtCorpo.setEditable(false);
        txtCorpo.setWrapText(true);
        txtCorpo.setPrefRowCount(14);
        VBox.setVgrow(txtCorpo, Priority.ALWAYS);

        Button btnUtil = new Button("Este artigo resolveu meu problema (" + art.votosUteis() + ")", new FontIcon(Feather.THUMBS_UP));
        btnUtil.setOnAction(e -> FxAsync.run(
                () -> apiClient.post("/api/kb/" + art.id() + "/votar-util", null, ArtigoKbResponse.class),
                atualizado -> {
                    renderizarArtigo(atualizado);
                    onStatusMessage.accept("Voto registrado no artigo #" + atualizado.id());
                },
                err -> DesktopUiUtils.mostrarErro("Erro ao votar", err)
        ));

        leitor.getChildren().addAll(lblTitulo, lblMeta, new Separator(), txtCorpo, btnUtil);
    }

    private void abrirDialogNovoArtigo() {
        Dialog<ArtigoKbRequest> dlg = new Dialog<>();
        dlg.setTitle("Novo Artigo — Base de Conhecimento");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField txtTitulo = new TextField();
        TextField txtResumo = new TextField();
        TextField txtTags = new TextField();
        txtTags.setPromptText("Ex.: vpn, rede, wifi (separadas por vírgula)");
        TextArea txtConteudo = new TextArea();
        txtConteudo.setPrefRowCount(8);

        dlg.getDialogPane().setContent(new VBox(8,
                new Label("Título*:"), txtTitulo,
                new Label("Resumo:"), txtResumo,
                new Label("Palavras-chave:"), txtTags,
                new Label("Conteúdo*:"), txtConteudo
        ));

        dlg.setResultConverter(btn -> {
            if (btn != ButtonType.OK || txtTitulo.getText().isBlank() || txtConteudo.getText().isBlank()) return null;
            List<String> tags = Arrays.stream(txtTags.getText().split(","))
                    .map(String::trim).filter(s -> !s.isBlank()).toList();
            Long setorId = sessionManager.getCurrentUser() != null ? sessionManager.getCurrentUser().setorId() : 1L;
            return new ArtigoKbRequest(txtTitulo.getText().trim(), txtResumo.getText().trim(),
                    txtConteudo.getText().trim(), tags, setorId);
        });

        dlg.showAndWait().ifPresent(req -> FxAsync.run(
                () -> apiClient.post("/api/kb", req, ArtigoKbResponse.class),
                resp -> {
                    onStatusMessage.accept("Artigo '" + resp.titulo() + "' publicado na KB.");
                    carregarArtigos("");
                },
                err -> DesktopUiUtils.mostrarErro("Erro ao publicar artigo", err)
        ));
    }

    private void carregarArtigos(String termo) {
        String t = termo == null ? "" : termo.trim();
        String path = t.isBlank() ? "/api/kb" : "/api/kb/sugerir?termo=" + DesktopUiUtils.urlEncode(t) + "&limite=20";
        FxAsync.run(
                () -> apiClient.get(path, new TypeReference<List<ArtigoKbResponse>>() {}),
                listaResp -> {
                    artigos.setAll(listaResp != null ? listaResp : List.of());
                    onStatusMessage.accept("Base de Conhecimento: " + artigos.size() + " artigo(s).");
                },
                err -> onStatusMessage.accept("Erro ao consultar KB: " + err.getMessage())
        );
    }
}