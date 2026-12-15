package br.com.nexuscorp.desktop.ui.views;

import br.com.nexuscorp.desktop.nativeos.SystemDiagnosticService;
import br.com.nexuscorp.desktop.net.ApiClient;
import br.com.nexuscorp.desktop.offline.OfflineQueueService;
import br.com.nexuscorp.desktop.service.FxAsync;
import br.com.nexuscorp.desktop.session.SessionManager;
import br.com.nexuscorp.shared.dto.CmdbContracts.BaixaInsumoRequest;
import br.com.nexuscorp.shared.dto.CmdbContracts.InsumoResponse;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.SetorResponse;
import br.com.nexuscorp.shared.dto.ItsmContracts.*;
import br.com.nexuscorp.shared.enums.StatusChamado;
import br.com.nexuscorp.shared.enums.StatusSlaVisual;
import br.com.nexuscorp.shared.enums.TipoInteracaoChamado;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class ServiceDeskView extends BorderPane {

    private final ApiClient apiClient;
    private final SessionManager sessionManager;
    private final OfflineQueueService offlineQueueService;
    private final Runnable onOfflineQueueUpdated;
    private final Consumer<String> onStatusMessage;

    private final ComboBox<String> cbFila = new ComboBox<>();
    private final TextField txtBusca = new TextField();
    private final CheckBox chkSomenteAbertos = new CheckBox("Somente Abertos");
    private final TableView<ChamadoResumoResponse> tabela = new TableView<>();
    private final ObservableList<ChamadoResumoResponse> itensTabela = FXCollections.observableArrayList();

    private final VBox painelDetalhe = new VBox(12);
    private Long chamadoSelecionadoId;
    private List<MacroResponse> macrosCache = List.of();

    public ServiceDeskView(
            ApiClient apiClient,
            SessionManager sessionManager,
            OfflineQueueService offlineQueueService,
            Runnable onOfflineQueueUpdated,
            Consumer<String> onStatusMessage
    ) {
        this.apiClient = apiClient;
        this.sessionManager = sessionManager;
        this.offlineQueueService = offlineQueueService;
        this.onOfflineQueueUpdated = onOfflineQueueUpdated;
        this.onStatusMessage = onStatusMessage;

        montarTopo();
        montarCorpoSplit();
        carregarMacros();
        recarregarFila();
    }

    public void recarregarFila() {
        String filaSelecionada = cbFila.getValue() != null ? cbFila.getValue() : "TODOS";
        String busca = txtBusca.getText() != null ? txtBusca.getText().trim() : "";
        boolean abertos = chkSomenteAbertos.isSelected();

        StringBuilder path = new StringBuilder("/api/chamados?size=60&somenteAbertos=").append(abertos);
        if ("MEU_SETOR".equals(filaSelecionada) && sessionManager.getCurrentUser() != null) {
            path.append("&setorId=").append(sessionManager.getCurrentUser().setorId());
        } else {
            path.append("&fila=").append(DesktopUiUtils.urlEncode(filaSelecionada));
        }
        if (!busca.isBlank()) {
            path.append("&busca=").append(DesktopUiUtils.urlEncode(busca));
        }

        FxAsync.run(
                () -> apiClient.get(path.toString(), new TypeReference<PageResponse<ChamadoResumoResponse>>() {}),
                page -> {
                    itensTabela.setAll(page != null && page.content() != null ? page.content() : List.of());
                    onStatusMessage.accept("Service Desk: " + itensTabela.size() + " chamado(s) carregado(s).");
                    if (chamadoSelecionadoId != null) {
                        carregarDetalhe(chamadoSelecionadoId);
                    }
                },
                err -> onStatusMessage.accept("Erro ao carregar fila ITSM: " + err.getMessage())
        );
    }

    private void montarTopo() {
        Label titulo = new Label("Service Desk (ITSM)");
        titulo.getStyleClass().add("page-title");

        cbFila.getItems().addAll("TODOS", "MEU_SETOR", "MEUS", "SEM_RESPONSAVEL", "URGENTES");
        cbFila.setValue("TODOS");
        cbFila.setOnAction(e -> recarregarFila());

        txtBusca.setPromptText("Buscar por PROC-xxxx ou título...");
        txtBusca.setPrefWidth(240);
        txtBusca.setOnAction(e -> recarregarFila());

        chkSomenteAbertos.setSelected(true);
        chkSomenteAbertos.setOnAction(e -> recarregarFila());

        Button btnFiltrar = new Button("Filtrar", new FontIcon(Feather.SEARCH));
        btnFiltrar.setOnAction(e -> recarregarFila());

        Button btnAtualizar = new Button("Atualizar", new FontIcon(Feather.REFRESH_CW));
        btnAtualizar.setOnAction(e -> recarregarFila());

        Button btnNovo = new Button("Novo Chamado", new FontIcon(Feather.PLUS));
        btnNovo.getStyleClass().add("accent");
        btnNovo.setVisible(sessionManager.hasPermission("CHAMADO_CRIAR"));
        btnNovo.setManaged(btnNovo.isVisible());
        btnNovo.setOnAction(e -> NovoChamadoDialog.abrir(
                getScene().getWindow(), apiClient, offlineQueueService,
                this::recarregarFila,
                onOfflineQueueUpdated
        ));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox barra = new HBox(10, titulo, spacer, cbFila, txtBusca, chkSomenteAbertos, btnFiltrar, btnAtualizar, btnNovo);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.setPadding(new Insets(14, 18, 12, 18));
        barra.getStyleClass().add("topbar");
        setTop(barra);
    }

    private void montarCorpoSplit() {
        tabela.setItems(itensTabela);
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabela.setPlaceholder(new Label("Nenhum chamado encontrado para os filtros aplicados."));

        TableColumn<ChamadoResumoResponse, String> colCod = new TableColumn<>("Código");
        colCod.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().codigo()));
        colCod.setMaxWidth(105);

        TableColumn<ChamadoResumoResponse, String> colTitulo = new TableColumn<>("Título");
        colTitulo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().titulo()));

        TableColumn<ChamadoResumoResponse, String> colPrio = new TableColumn<>("Prioridade");
        colPrio.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().prioridade())));
        colPrio.setMaxWidth(100);

        TableColumn<ChamadoResumoResponse, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().status())));
        colStatus.setMaxWidth(155);

        TableColumn<ChamadoResumoResponse, String> colSetor = new TableColumn<>("Setor");
        colSetor.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().setorDestinoSigla()));
        colSetor.setMaxWidth(85);

        TableColumn<ChamadoResumoResponse, String> colSla = new TableColumn<>("SLA");
        colSla.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().slaVisual() != null ? c.getValue().slaVisual().name() : "-"));
        colSla.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    String cor = switch (item) {
                        case "VERDE" -> "-fx-text-fill: #22c55e; -fx-font-weight: bold;";
                        case "PAUSADO" -> "-fx-text-fill: #38bdf8; -fx-font-weight: bold;";
                        case "AMARELO", "ALERTA" -> "-fx-text-fill: #eab308; -fx-font-weight: bold;";
                        default -> "-fx-text-fill: #ef4444; -fx-font-weight: bold;";
                    };
                    setStyle(cor);
                }
            }
        });
        colSla.setMaxWidth(95);

        tabela.getColumns().addAll(colCod, colTitulo, colPrio, colStatus, colSetor, colSla);
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                chamadoSelecionadoId = newSel.id();
                carregarDetalhe(newSel.id());
            }
        });

        painelDetalhe.setPadding(new Insets(16));
        mostrarDetalheVazio();

        ScrollPane scrollDetalhe = new ScrollPane(painelDetalhe);
        scrollDetalhe.setFitToWidth(true);

        SplitPane split = new SplitPane(tabela, scrollDetalhe);
        split.setDividerPositions(0.47);
        setCenter(split);
    }

    private void mostrarDetalheVazio() {
        painelDetalhe.getChildren().setAll(new Label("Selecione um chamado na lista à esquerda para visualizar detalhes, SLA, timeline e ações."));
    }

    private void carregarDetalhe(Long id) {
        FxAsync.run(
                () -> apiClient.get("/api/chamados/" + id, ChamadoDetalheResponse.class),
                this::renderizarDetalhe,
                err -> onStatusMessage.accept("Erro ao abrir chamado #" + id + ": " + err.getMessage())
        );
    }

    private void renderizarDetalhe(ChamadoDetalheResponse d) {
        painelDetalhe.getChildren().clear();
        ChamadoResumoResponse r = d.resumo();

        boolean podeTratar = sessionManager.hasAnyPermission("CHAMADO_TRATAR", "CHAMADO_TRATAR_GLOBAL");
        boolean podeNotaInterna = sessionManager.hasPermission("CHAMADO_NOTA_INTERNA");
        boolean podeTransferir = sessionManager.hasPermission("CHAMADO_TRANSFERIR");
        boolean ehSolicitante = sessionManager.getCurrentUser() != null
                && sessionManager.getCurrentUser().id().equals(r.solicitanteId());

        Label lblCodigo = new Label(r.codigo() + " • " + r.titulo());
        lblCodigo.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        lblCodigo.setWrapText(true);

        Label lblMeta = new Label(
                "Status: " + r.status()
                        + "  |  Prioridade: " + r.prioridade()
                        + "  |  Setor: " + r.setorDestinoSigla()
                        + "  |  SLA: " + (r.slaVisual() != null ? r.slaVisual() : "-")
                        + "\nSolicitante: " + r.solicitanteNome()
                        + "  |  Responsável: " + (r.responsavelNome() != null ? r.responsavelNome() : "Sem responsável")
                        + "  |  Limite SLA: " + DesktopUiUtils.fmtInstant(r.slaResolucaoLimite())
                        + (d.slaTotalPausadoSegundos() > 0 ? " (Pausado: " + d.slaTotalPausadoSegundos() + "s)" : "")
        );
        lblMeta.getStyleClass().add("muted-hint");

        // Barra de ações contextuais
        FlowPane acoes = new FlowPane(8, 8);
        if (podeTratar && r.status() != StatusChamado.ENCERRADO && r.status() != StatusChamado.CANCELADO) {
            Button btnAssumir = new Button("Assumir", new FontIcon(Feather.USER_CHECK));
            btnAssumir.setOnAction(e -> executarAcaoChamado(
                    () -> apiClient.post("/api/chamados/" + r.id() + "/assumir", null, ChamadoDetalheResponse.class),
                    "Chamado assumido!"
            ));
            acoes.getChildren().add(btnAssumir);

            Button btnStatus = new Button("Alterar Status", new FontIcon(Feather.SLIDERS));
            btnStatus.setOnAction(e -> abrirDialogAlterarStatus(r));
            acoes.getChildren().add(btnStatus);
        }

        if (podeTransferir && r.status() != StatusChamado.ENCERRADO && r.status() != StatusChamado.CANCELADO) {
            Button btnTransferir = new Button("Transferir Setor", new FontIcon(Feather.REPEAT));
            btnTransferir.setOnAction(e -> abrirDialogTransferir(r));
            acoes.getChildren().add(btnTransferir);
        }

        if (podeTratar && r.status() != StatusChamado.ENCERRADO) {
            Button btnInsumo = new Button("Baixar Insumo", new FontIcon(Feather.PACKAGE));
            btnInsumo.setOnAction(e -> abrirDialogBaixarInsumo(r));
            acoes.getChildren().add(btnInsumo);
        }

        Button btnAnexar = new Button("Anexar Arquivo", new FontIcon(Feather.PAPERCLIP));
        btnAnexar.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            File f = fc.showOpenDialog(getScene().getWindow());
            if (f != null) {
                FxAsync.run(() -> {
                    String mime = Files.probeContentType(f.toPath());
                    return apiClient.uploadMultipart("/api/chamados/" + r.id() + "/anexos", "file", f.toPath(), mime, ChamadoAnexoResponse.class);
                }, resp -> {
                    onStatusMessage.accept("Anexo '" + resp.nomeOriginal() + "' enviado.");
                    carregarDetalhe(r.id());
                }, err -> DesktopUiUtils.mostrarErro("Erro ao anexar arquivo", err));
            }
        });
        acoes.getChildren().add(btnAnexar);

        if (r.status() == StatusChamado.RESOLVIDO && ehSolicitante) {
            Button btnAvaliar = new Button("Confirmar e Avaliar (CSAT)", new FontIcon(Feather.STAR));
            btnAvaliar.getStyleClass().add("accent");
            btnAvaliar.setOnAction(e -> abrirDialogCsat(r));

            Button btnReabrir = new Button("Reabrir Chamado", new FontIcon(Feather.ROTATE_CCW));
            btnReabrir.setOnAction(e -> abrirDialogReabrir(r));
            acoes.getChildren().addAll(btnAvaliar, btnReabrir);
        }

        // Descrição
        TextArea txtDesc = new TextArea(d.descricao());
        txtDesc.setEditable(false);
        txtDesc.setWrapText(true);
        txtDesc.setPrefRowCount(3);

        painelDetalhe.getChildren().addAll(lblCodigo, lblMeta, acoes, new Label("Descrição:"), txtDesc);

        if (d.csatNota() != null) {
            Label lblCsat = new Label("Avaliação CSAT: " + "★".repeat(d.csatNota()) + " (" + d.csatNota() + "/5) — "
                    + (d.csatComentario() != null ? d.csatComentario() : ""));
            lblCsat.setStyle("-fx-font-weight: bold; -fx-text-fill: #eab308;");
            painelDetalhe.getChildren().add(lblCsat);
        }

        // Diagnóstico OSHI (se houver)
        if (d.diagnosticoPc() != null && !d.diagnosticoPc().isEmpty()) {
            TextArea txtOshi = new TextArea(SystemDiagnosticService.formatarResumoLegivel(d.diagnosticoPc()));
            txtOshi.setEditable(false);
            txtOshi.setPrefRowCount(5);
            TitledPane tpOshi = new TitledPane("Diagnóstico Automático do Computador (OSHI)", txtOshi);
            tpOshi.setExpanded(false);
            painelDetalhe.getChildren().add(tpOshi);
        }

        // Anexos existentes
        if (d.anexos() != null && !d.anexos().isEmpty()) {
            FlowPane anexosPane = new FlowPane(8, 6);
            for (ChamadoAnexoResponse a : d.anexos()) {
                Button btnDownload = new Button(a.nomeOriginal(), new FontIcon(Feather.DOWNLOAD));
                btnDownload.setOnAction(ev -> FxAsync.run(
                        () -> apiClient.getBytes("/api/chamados/" + r.id() + "/anexos/" + a.id()),
                        bytes -> {
                            String ext = a.nomeOriginal().contains(".")
                                    ? a.nomeOriginal().substring(a.nomeOriginal().lastIndexOf('.'))
                                    : ".bin";
                            DesktopUiUtils.abrirArquivoTemporario("anexo-" + a.id() + "-", ext, bytes);
                        },
                        err -> DesktopUiUtils.mostrarErro("Falha ao baixar anexo", err)
                ));
                anexosPane.getChildren().add(btnDownload);
            }
            painelDetalhe.getChildren().addAll(new Label("Anexos (" + d.anexos().size() + "):"), anexosPane);
        }

        // Timeline de interações
        VBox timelineBox = new VBox(8);
        if (d.interacoes() != null) {
            for (ChamadoInteracaoResponse inter : d.interacoes()) {
                VBox card = new VBox(4);
                card.setPadding(new Insets(10));
                String estilo = switch (inter.tipo()) {
                    case NOTA_INTERNA -> "-fx-background-color: rgba(234,179,8,0.16); -fx-border-color: #eab308; -fx-background-radius: 6; -fx-border-radius: 6;";
                    case SISTEMA -> "-fx-background-color: -color-bg-subtle; -fx-opacity: 0.85; -fx-background-radius: 6;";
                    default -> "-fx-background-color: -color-bg-subtle; -fx-border-color: -color-border-default; -fx-background-radius: 6; -fx-border-radius: 6;";
                };
                card.setStyle(estilo);
                Label cab = new Label("[" + inter.tipo() + "] " + inter.autorNome() + " • " + DesktopUiUtils.fmtInstant(inter.criadoEm()));
                cab.setStyle("-fx-font-size: 11px; -fx-font-weight: bold;");
                Label corpo = new Label(inter.conteudo());
                corpo.setWrapText(true);
                card.getChildren().addAll(cab, corpo);
                timelineBox.getChildren().add(card);
            }
        }

        painelDetalhe.getChildren().addAll(new Separator(), new Label("Timeline de Atendimento:"), timelineBox);

        // Caixa de nova interação (se chamado ainda não encerrado)
        if (r.status() != StatusChamado.ENCERRADO && r.status() != StatusChamado.CANCELADO) {
            TextArea txtInteracao = new TextArea();
            txtInteracao.setPromptText("Escreva uma atualização ou resposta...");
            txtInteracao.setPrefRowCount(3);

            ComboBox<TipoInteracaoChamado> cbTipoInter = new ComboBox<>();
            cbTipoInter.getItems().add(TipoInteracaoChamado.COMENTARIO_PUBLICO);
            if (podeNotaInterna) {
                cbTipoInter.getItems().add(TipoInteracaoChamado.NOTA_INTERNA);
            }
            cbTipoInter.setValue(TipoInteracaoChamado.COMENTARIO_PUBLICO);

            ComboBox<MacroResponse> cbMacro = new ComboBox<>(FXCollections.observableArrayList(macrosCache));
            DesktopUiUtils.configurarCombo(cbMacro, m -> (m.atalho() != null ? m.atalho() + " — " : "") + m.titulo(), "Inserir Macro...");
            cbMacro.setPromptText("Inserir Macro...");
            cbMacro.setOnAction(e -> {
                MacroResponse m = cbMacro.getValue();
                if (m != null) {
                    txtInteracao.appendText((txtInteracao.getText().isBlank() ? "" : "\n") + m.conteudo());
                    cbMacro.getSelectionModel().clearSelection();
                }
            });

            Button btnEnviarInter = new Button("Enviar Interação", new FontIcon(Feather.SEND));
            btnEnviarInter.getStyleClass().add("accent");
            btnEnviarInter.setOnAction(e -> {
                String msg = txtInteracao.getText() == null ? "" : txtInteracao.getText().trim();
                if (msg.isBlank()) return;
                btnEnviarInter.setDisable(true);
                FxAsync.run(
                        () -> apiClient.post("/api/chamados/" + r.id() + "/interacoes",
                                new ChamadoInteracaoRequest(cbTipoInter.getValue(), msg),
                                ChamadoInteracaoResponse.class),
                        resp -> {
                            onStatusMessage.accept("Interação registrada no chamado " + r.codigo());
                            recarregarFila();
                        },
                        err -> {
                            btnEnviarInter.setDisable(false);
                            DesktopUiUtils.mostrarErro("Erro ao enviar interação", err);
                        }
                );
            });

            HBox controlsInter = new HBox(8, cbTipoInter);
            if (podeTratar && !macrosCache.isEmpty()) {
                controlsInter.getChildren().add(cbMacro);
            }
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            controlsInter.getChildren().addAll(sp, btnEnviarInter);

            painelDetalhe.getChildren().addAll(new Separator(), txtInteracao, controlsInter);
        }
    }

    private void abrirDialogAlterarStatus(ChamadoResumoResponse r) {
        Dialog<ChamadoStatusRequest> dlg = new Dialog<>();
        dlg.setTitle("Alterar Status — " + r.codigo());
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<StatusChamado> cb = new ComboBox<>(FXCollections.observableArrayList(
                StatusChamado.EM_ATENDIMENTO,
                StatusChamado.AGUARDANDO_SOLICITANTE,
                StatusChamado.RESOLVIDO,
                StatusChamado.CANCELADO
        ));
        cb.setValue(StatusChamado.RESOLVIDO);
        TextArea txtObs = new TextArea();
        txtObs.setPromptText("Observação técnica / solução aplicada...");
        txtObs.setPrefRowCount(3);

        dlg.getDialogPane().setContent(new VBox(8, new Label("Novo status:"), cb, new Label("Observação:"), txtObs));
        dlg.setResultConverter(btn -> btn == ButtonType.OK ? new ChamadoStatusRequest(cb.getValue(), txtObs.getText()) : null);

        dlg.showAndWait().ifPresent(req -> executarAcaoChamado(
                () -> apiClient.patch("/api/chamados/" + r.id() + "/status", req, ChamadoDetalheResponse.class),
                "Status atualizado para " + req.status()
        ));
    }

    private void abrirDialogTransferir(ChamadoResumoResponse r) {
        FxAsync.run(
                () -> apiClient.get("/api/setores", new TypeReference<List<SetorResponse>>() {}),
                setores -> {
                    Dialog<ChamadoTransferirRequest> dlg = new Dialog<>();
                    dlg.setTitle("Transferir Chamado — " + r.codigo());
                    dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

                    ComboBox<SetorResponse> cbSetor = new ComboBox<>(FXCollections.observableArrayList(setores));
                    DesktopUiUtils.configurarCombo(cbSetor, s -> s.sigla() + " — " + s.nome(), "Selecione...");
                    TextField txtMotivo = new TextField();
                    txtMotivo.setPromptText("Motivo da transferência");

                    dlg.getDialogPane().setContent(new VBox(8, new Label("Novo Setor:"), cbSetor, new Label("Motivo:"), txtMotivo));
                    dlg.setResultConverter(btn -> (btn == ButtonType.OK && cbSetor.getValue() != null && !txtMotivo.getText().isBlank())
                            ? new ChamadoTransferirRequest(cbSetor.getValue().id(), txtMotivo.getText().trim()) : null);

                    dlg.showAndWait().ifPresent(req -> executarAcaoChamado(
                            () -> apiClient.post("/api/chamados/" + r.id() + "/transferir", req, ChamadoDetalheResponse.class),
                            "Chamado transferido com sucesso."
                    ));
                },
                err -> DesktopUiUtils.mostrarErro("Erro ao listar setores", err)
        );
    }

    private void abrirDialogBaixarInsumo(ChamadoResumoResponse r) {
        FxAsync.run(
                () -> apiClient.get("/api/almoxarifado", new TypeReference<List<InsumoResponse>>() {}),
                insumos -> {
                    Dialog<BaixaInsumoRequest> dlg = new Dialog<>();
                    dlg.setTitle("Baixar Insumo do Almoxarifado — " + r.codigo());
                    dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

                    ComboBox<InsumoResponse> cbInsumo = new ComboBox<>(FXCollections.observableArrayList(insumos));
                    DesktopUiUtils.configurarCombo(cbInsumo,
                            i -> i.codigoSku() + " — " + i.nome() + " (Saldo: " + i.quantidadeAtual() + ")", "Selecione...");
                    Spinner<Integer> spQtd = new Spinner<>(1, 999, 1);

                    dlg.getDialogPane().setContent(new VBox(8, new Label("Insumo:"), cbInsumo, new Label("Quantidade:"), spQtd));
                    dlg.setResultConverter(btn -> (btn == ButtonType.OK && cbInsumo.getValue() != null)
                            ? new BaixaInsumoRequest(cbInsumo.getValue().id(), spQtd.getValue()) : null);

                    dlg.showAndWait().ifPresent(req -> FxAsync.run(
                            () -> apiClient.post("/api/chamados/" + r.id() + "/insumos", req, InsumoResponse.class),
                            ins -> {
                                String extra = ins.abaixoDoMinimo()
                                        ? "\nAtenção: Estoque abaixo do mínimo! Requisição automática para COMPRAS acionada."
                                        : "";
                                DesktopUiUtils.mostrarInfo("Baixa Registrada",
                                        ins.nome() + " — Novo saldo: " + ins.quantidadeAtual() + " " + ins.unidadeMedida() + extra);
                                carregarDetalhe(r.id());
                            },
                            err -> DesktopUiUtils.mostrarErro("Erro na baixa de insumo", err)
                    ));
                },
                err -> DesktopUiUtils.mostrarErro("Erro ao carregar almoxarifado", err)
        );
    }

    private void abrirDialogCsat(ChamadoResumoResponse r) {
        Dialog<ChamadoCsatRequest> dlg = new Dialog<>();
        dlg.setTitle("Avaliar Atendimento (CSAT) — " + r.codigo());
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Integer> cbNota = new ComboBox<>(FXCollections.observableArrayList(5, 4, 3, 2, 1));
        cbNota.setValue(5);
        TextArea txtCom = new TextArea();
        txtCom.setPromptText("Comentário sobre o atendimento (opcional)");
        txtCom.setPrefRowCount(3);

        dlg.getDialogPane().setContent(new VBox(8, new Label("Nota (1 a 5 estrelas):"), cbNota, new Label("Comentário:"), txtCom));
        dlg.setResultConverter(btn -> btn == ButtonType.OK ? new ChamadoCsatRequest(cbNota.getValue(), txtCom.getText()) : null);

        dlg.showAndWait().ifPresent(req -> executarAcaoChamado(
                () -> apiClient.post("/api/chamados/" + r.id() + "/avaliar", req, ChamadoDetalheResponse.class),
                "Avaliação registrada e chamado encerrado!"
        ));
    }

    private void abrirDialogReabrir(ChamadoResumoResponse r) {
        TextInputDialog dlg = new TextInputDialog();
        dlg.setTitle("Reabrir Chamado — " + r.codigo());
        dlg.setHeaderText("Informe o motivo para reabrir o chamado:");
        Optional<String> motivo = dlg.showAndWait();
        motivo.filter(m -> !m.isBlank()).ifPresent(m -> executarAcaoChamado(
                () -> apiClient.post("/api/chamados/" + r.id() + "/reabrir", new ChamadoReabrirRequest(m.trim()), ChamadoDetalheResponse.class),
                "Chamado reaberto com sucesso."
        ));
    }

    private void executarAcaoChamado(java.util.concurrent.Callable<ChamadoDetalheResponse> acao, String msgSucesso) {
        FxAsync.run(acao, det -> {
            onStatusMessage.accept(msgSucesso);
            renderizarDetalhe(det);
            recarregarFila();
        }, err -> DesktopUiUtils.mostrarErro("Operação não permitida", err));
    }

    private void carregarMacros() {
        FxAsync.run(
                () -> apiClient.get("/api/macros", new TypeReference<List<MacroResponse>>() {}),
                macros -> {
                    if (macros != null) macrosCache = macros;
                },
                ignored -> {}
        );
    }
}