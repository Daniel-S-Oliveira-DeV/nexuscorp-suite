package br.com.nexuscorp.desktop.ui.views;

import br.com.nexuscorp.desktop.nativeos.ScreenCaptureAnnotatorDialog;
import br.com.nexuscorp.desktop.nativeos.SystemDiagnosticService;
import br.com.nexuscorp.desktop.net.ApiClient;
import br.com.nexuscorp.desktop.net.ApiException;
import br.com.nexuscorp.desktop.offline.OfflineQueueService;
import br.com.nexuscorp.desktop.service.FxAsync;
import br.com.nexuscorp.shared.dto.CmdbContracts.AtivoResponse;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.SetorResponse;
import br.com.nexuscorp.shared.dto.ItsmContracts.*;
import br.com.nexuscorp.shared.dto.IwmsContracts.EspacoResponse;
import br.com.nexuscorp.shared.enums.PrioridadeChamado;
import br.com.nexuscorp.shared.enums.TipoChamado;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class NovoChamadoDialog {

    private NovoChamadoDialog() {
    }

    public static void abrir(
            Window owner,
            ApiClient apiClient,
            OfflineQueueService offlineQueueService,
            Runnable onCriadoComSucesso,
            Runnable onSalvoOffline
    ) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Abrir Novo Chamado — Service Desk");

        ComboBox<TipoChamado> cbTipo = new ComboBox<>(FXCollections.observableArrayList(TipoChamado.values()));
        cbTipo.setValue(TipoChamado.INCIDENTE);

        ComboBox<PrioridadeChamado> cbPrioridade = new ComboBox<>(FXCollections.observableArrayList(PrioridadeChamado.values()));
        cbPrioridade.setValue(PrioridadeChamado.MEDIA);

        ComboBox<SetorResponse> cbSetor = new ComboBox<>();
        DesktopUiUtils.configurarCombo(cbSetor, s -> s.sigla() + " — " + s.nome(), "Selecione o setor...");

        ComboBox<EspacoResponse> cbEspaco = new ComboBox<>();
        DesktopUiUtils.configurarCombo(cbEspaco, e -> e.codigo() + " — " + e.nome(), "(Nenhum espaço)");

        ComboBox<AtivoResponse> cbAtivo = new ComboBox<>();
        DesktopUiUtils.configurarCombo(cbAtivo, a -> a.codigoPatrimonio() + " — " + a.nome(), "(Nenhum ativo)");

        CheckBox chkInterditar = new CheckBox("Interditar espaço imediatamente no mapa (emergência)");
        chkInterditar.setDisable(true);
        cbEspaco.valueProperty().addListener((obs, o, n) -> {
            chkInterditar.setDisable(n == null);
            if (n == null) chkInterditar.setSelected(false);
        });

        TextField txtTitulo = new TextField();
        txtTitulo.setPromptText("Ex.: Notebook não conecta na VPN corporativa");

        // Sugestões em tempo real da Base de Conhecimento
        VBox boxKbSugestoes = new VBox(4);
        boxKbSugestoes.setVisible(false);
        boxKbSugestoes.setManaged(false);
        boxKbSugestoes.setPadding(new Insets(8));
        boxKbSugestoes.setStyle("-fx-background-color: -color-accent-subtle; -fx-background-radius: 6;");

        txtTitulo.textProperty().addListener((obs, oldVal, newVal) -> {
            String termo = newVal == null ? "" : newVal.trim();
            if (termo.length() < 4) {
                boxKbSugestoes.setVisible(false);
                boxKbSugestoes.setManaged(false);
                return;
            }
            FxAsync.run(
                    () -> apiClient.get("/api/kb/sugerir?termo=" + DesktopUiUtils.urlEncode(termo) + "&limite=3",
                            new TypeReference<List<ArtigoKbResponse>>() {}),
                    artigos -> {
                        if (!termo.equals(txtTitulo.getText().trim())) return;
                        boxKbSugestoes.getChildren().clear();
                        if (artigos == null || artigos.isEmpty()) {
                            boxKbSugestoes.setVisible(false);
                            boxKbSugestoes.setManaged(false);
                            return;
                        }
                        Label h = new Label("Possíveis soluções na Base de Conhecimento (clique para ler):");
                        h.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
                        boxKbSugestoes.getChildren().add(h);
                        for (ArtigoKbResponse art : artigos) {
                            Hyperlink link = new Hyperlink("• " + art.titulo());
                            link.setOnAction(ev -> DesktopUiUtils.mostrarInfo(
                                    art.titulo(),
                                    (art.resumo() != null ? art.resumo() + "\n\n" : "") + art.conteudo()
                            ));
                            boxKbSugestoes.getChildren().add(link);
                        }
                        boxKbSugestoes.setVisible(true);
                        boxKbSugestoes.setManaged(true);
                    },
                    ignored -> {}
            );
        });

        TextArea txtDescricao = new TextArea();
        txtDescricao.setPromptText("Descreva o ocorrido, mensagens de erro e passos para reproduzir...");
        txtDescricao.setPrefRowCount(4);

        // Diagnóstico OSHI
        CheckBox chkOshi = new CheckBox("Anexar diagnóstico automático deste computador (OSHI)");
        chkOshi.setSelected(true);
        DiagnosticoRef diagnosticoColetado = new DiagnosticoRef();
        Label lblOshiStatus = new Label("Coletando telemetria local (OSHI)...");
        lblOshiStatus.getStyleClass().add("muted-hint");

        FxAsync.run(
                SystemDiagnosticService::coletarDiagnosticoLocal,
                diag -> {
                    diagnosticoColetado.dados = diag;
                    lblOshiStatus.setText("OSHI pronto: " + diag.getOrDefault("hostname", "-")
                            + " | RAM livre: " + diag.getOrDefault("ramLivreGb", "-") + " GB"
                            + " | IP: " + diag.getOrDefault("ipLocal", "-"));
                },
                err -> lblOshiStatus.setText("Diagnóstico OSHI indisponível.")
        );

        // Anexos & Print com Anotação
        List<Path> anexosPendentes = new ArrayList<>();
        ListView<String> listaAnexos = new ListView<>();
        listaAnexos.setPrefHeight(78);
        listaAnexos.setPlaceholder(new Label("Nenhum anexo ou captura de tela adicionada."));

        Button btnCapturar = new Button("Capturar Tela e Anotar", new FontIcon(Feather.CAMERA));
        btnCapturar.setOnAction(e -> {
            dialog.hide();
            try {
                Thread.sleep(220);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            ScreenCaptureAnnotatorDialog.capturarEAnotar(owner).ifPresent(path -> {
                anexosPendentes.add(path);
                listaAnexos.getItems().add("[Print] " + path.getFileName());
            });
            dialog.show();
        });

        Button btnAnexarArquivo = new Button("Anexar Arquivo", new FontIcon(Feather.PAPERCLIP));
        btnAnexarArquivo.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Selecionar anexo para o chamado");
            File f = fc.showOpenDialog(dialog);
            if (f != null) {
                anexosPendentes.add(f.toPath());
                listaAnexos.getItems().add(f.getName());
            }
        });

        // Carregar combos de Setores, Espaços e Ativos
        FxAsync.run(
                () -> apiClient.get("/api/setores", new TypeReference<List<SetorResponse>>() {}),
                setores -> {
                    if (setores != null) {
                        cbSetor.getItems().setAll(setores);
                        setores.stream().filter(s -> "TI".equalsIgnoreCase(s.sigla())).findFirst()
                                .or(() -> setores.stream().findFirst())
                                .ifPresent(cbSetor::setValue);
                    }
                },
                ignored -> {}
        );

        FxAsync.run(
                () -> apiClient.get("/api/espacos", new TypeReference<List<EspacoResponse>>() {}),
                espacos -> {
                    cbEspaco.getItems().clear();
                    cbEspaco.getItems().add(null);
                    if (espacos != null) cbEspaco.getItems().addAll(espacos);
                },
                ignored -> {}
        );

        FxAsync.run(
                () -> apiClient.get("/api/ativos?size=100", new TypeReference<PageResponse<AtivoResponse>>() {}),
                page -> {
                    cbAtivo.getItems().clear();
                    cbAtivo.getItems().add(null);
                    if (page != null && page.content() != null) cbAtivo.getItems().addAll(page.content());
                },
                ignored -> {}
        );

        Label lblFeedback = new Label();
        lblFeedback.getStyleClass().add("muted-hint");

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.setOnAction(e -> dialog.close());

        Button btnEnviar = new Button("Abrir Chamado", new FontIcon(Feather.SEND));
        btnEnviar.getStyleClass().add("accent");
        btnEnviar.setOnAction(e -> {
            String titulo = txtTitulo.getText() == null ? "" : txtTitulo.getText().trim();
            String descricao = txtDescricao.getText() == null ? "" : txtDescricao.getText().trim();
            SetorResponse setor = cbSetor.getValue();

            if (titulo.isBlank() || descricao.isBlank()) {
                DesktopUiUtils.mostrarAviso("Campos obrigatórios", "Informe título e descrição do chamado.");
                return;
            }
            Long setorId = setor != null ? setor.id() : 1L;
            Long espacoId = cbEspaco.getValue() != null ? cbEspaco.getValue().id() : null;
            Long ativoId = cbAtivo.getValue() != null ? cbAtivo.getValue().id() : null;
            Map<String, Object> diag = chkOshi.isSelected() ? diagnosticoColetado.dados : null;

            ChamadoCreateRequest req = new ChamadoCreateRequest(
                    cbTipo.getValue(),
                    titulo,
                    descricao,
                    cbPrioridade.getValue(),
                    setorId,
                    espacoId,
                    ativoId,
                    chkInterditar.isSelected(),
                    diag
            );

            btnEnviar.setDisable(true);
            lblFeedback.setText("Enviando chamado ao servidor...");

            FxAsync.run(() -> {
                ChamadoDetalheResponse criado = apiClient.post("/api/chamados", req, ChamadoDetalheResponse.class);
                Long chamadoId = criado.resumo().id();
                for (Path anexo : anexosPendentes) {
                    String mime = Files.probeContentType(anexo);
                    apiClient.uploadMultipart("/api/chamados/" + chamadoId + "/anexos", "file", anexo, mime, ChamadoAnexoResponse.class);
                }
                return criado;
            }, criado -> {
                dialog.close();
                DesktopUiUtils.mostrarInfo("Chamado Aberto",
                        "Chamado " + criado.resumo().codigo() + " registrado com sucesso!");
                if (onCriadoComSucesso != null) onCriadoComSucesso.run();
            }, err -> {
                btnEnviar.setDisable(false);
                if (err instanceof ApiException apiEx && apiEx.isNetworkError()) {
                    try {
                        String diagJson = diag != null ? apiClient.getObjectMapper().writeValueAsString(diag) : null;
                        long rascunhoId = offlineQueueService.salvarRascunho(
                                req.tipo(), req.titulo(), req.descricao(), req.prioridade(),
                                req.setorDestinoId(), req.espacoId(), req.ativoId(), req.interditarEspaco(), diagJson
                        );
                        dialog.close();
                        DesktopUiUtils.mostrarAviso(
                                "Salvo na Fila Offline (SQLite)",
                                "O servidor está inacessível no momento.\nSeu chamado foi salvo localmente (#" + rascunhoId
                                        + ") e será sincronizado automaticamente quando a rede voltar."
                        );
                        if (onSalvoOffline != null) onSalvoOffline.run();
                    } catch (Exception sqEx) {
                        DesktopUiUtils.mostrarErro("Erro ao salvar offline", sqEx);
                    }
                } else {
                    lblFeedback.setText("Erro: " + err.getMessage());
                    DesktopUiUtils.mostrarErro("Não foi possível abrir o chamado", err);
                }
            });
        });

        HBox linhaCombos1 = new HBox(10,
                campo("Tipo", cbTipo),
                campo("Prioridade", cbPrioridade),
                campo("Setor Destino", cbSetor)
        );
        HBox linhaCombos2 = new HBox(10,
                campo("Espaço / Sala (opcional)", cbEspaco),
                campo("Ativo / Equipamento (opcional)", cbAtivo)
        );
        HBox botoesAnexo = new HBox(8, btnCapturar, btnAnexarArquivo);
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox rodape = new HBox(10, lblFeedback, spacer, btnCancelar, btnEnviar);
        rodape.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10,
                linhaCombos1,
                linhaCombos2,
                chkInterditar,
                campo("Título do Chamado", txtTitulo),
                boxKbSugestoes,
                campo("Descrição Detalhada", txtDescricao),
                chkOshi,
                lblOshiStatus,
                botoesAnexo,
                listaAnexos,
                new Separator(),
                rodape
        );
        content.setPadding(new Insets(18));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);

        Scene scene = new Scene(scroll, 760, 680);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private static VBox campo(String rotulo, Control ctrl) {
        Label l = new Label(rotulo);
        l.getStyleClass().add("field-label");
        ctrl.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(4, l, ctrl);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static final class DiagnosticoRef {
        Map<String, Object> dados;
    }
}