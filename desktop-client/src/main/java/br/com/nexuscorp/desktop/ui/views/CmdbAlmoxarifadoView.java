package br.com.nexuscorp.desktop.ui.views;

import br.com.nexuscorp.desktop.net.ApiClient;
import br.com.nexuscorp.desktop.service.FxAsync;
import br.com.nexuscorp.desktop.session.SessionManager;
import br.com.nexuscorp.shared.dto.CmdbContracts.*;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.SetorResponse;
import br.com.nexuscorp.shared.dto.GovernanceContracts.UsuarioResponse;
import br.com.nexuscorp.shared.enums.EstadoAtivo;
import br.com.nexuscorp.shared.enums.StatusEmprestimo;
import br.com.nexuscorp.shared.enums.TipoMobilidade;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Consumer;

public class CmdbAlmoxarifadoView extends BorderPane {

    private final ApiClient apiClient;
    private final SessionManager sessionManager;
    private final Consumer<String> onStatusMessage;

    private final ObservableList<AtivoResponse> ativos = FXCollections.observableArrayList();
    private final ObservableList<EmprestimoResponse> emprestimos = FXCollections.observableArrayList();
    private final ObservableList<InsumoResponse> insumos = FXCollections.observableArrayList();

    public CmdbAlmoxarifadoView(
            ApiClient apiClient,
            SessionManager sessionManager,
            Consumer<String> onStatusMessage
    ) {
        this.apiClient = apiClient;
        this.sessionManager = sessionManager;
        this.onStatusMessage = onStatusMessage;

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        tabs.getTabs().add(new Tab("Ativos & Patrimônio", montarAbaAtivos()));
        tabs.getTabs().add(new Tab("Empréstimos & Cautela", montarAbaEmprestimos()));
        if (sessionManager.hasAnyPermission("ALMOXARIFADO_GERENCIAR", "ATIVO_VISUALIZAR", "ATIVO_GERENCIAR")) {
            tabs.getTabs().add(new Tab("Mini-Almoxarifado", montarAbaAlmoxarifado()));
        }

        setCenter(tabs);
        recarregarAtivos("");
        recarregarEmprestimos();
        recarregarInsumos();
    }

    // =========================================================================
    // ABA 1: ATIVOS & SCANNER USB
    // =========================================================================

    private VBox montarAbaAtivos() {
        TextField txtScanner = new TextField();
        txtScanner.setPromptText("Leitor USB / QR (ex.: PAT-NB-100 ou ATIVO:uuid) + Enter");
        txtScanner.setPrefWidth(320);

        TextField txtBusca = new TextField();
        txtBusca.setPromptText("Filtrar patrimônio, nome ou modelo...");
        txtBusca.setPrefWidth(220);

        TableView<AtivoResponse> tbl = new TableView<>(ativos);
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<AtivoResponse, String> cPat = new TableColumn<>("Patrimônio");
        cPat.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().codigoPatrimonio()));

        TableColumn<AtivoResponse, String> cNome = new TableColumn<>("Nome");
        cNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nome()));

        TableColumn<AtivoResponse, String> cTipo = new TableColumn<>("Tipo");
        cTipo.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().tipoMobilidade())));

        TableColumn<AtivoResponse, String> cEstado = new TableColumn<>("Estado");
        cEstado.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().estado())));

        TableColumn<AtivoResponse, String> cRede = new TableColumn<>("Watchdog / IP");
        cRede.setCellValueFactory(c -> {
            AtivoResponse a = c.getValue();
            if (a.ipFixo() == null || a.ipFixo().isBlank()) return new SimpleStringProperty("-");
            return new SimpleStringProperty((a.onlineStatus() ? "ONLINE" : "OFFLINE") + " (" + a.ipFixo() + ")");
        });

        TableColumn<AtivoResponse, String> cInc = new TableColumn<>("Incidentes");
        cInc.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().totalIncidentes())));

        tbl.getColumns().addAll(cPat, cNome, cTipo, cEstado, cRede, cInc);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        txtScanner.setOnAction(e -> {
            String cod = txtScanner.getText() == null ? "" : txtScanner.getText().trim();
            if (cod.isBlank()) return;
            FxAsync.run(
                    () -> apiClient.get("/api/ativos/scanner/" + DesktopUiUtils.urlEncode(cod), AtivoResponse.class),
                    a -> {
                        txtScanner.clear();
                        DesktopUiUtils.mostrarInfo("Ativo Localizado via Scanner",
                                "Patrimônio: " + a.codigoPatrimonio() + "\n"
                                        + "Nome: " + a.nome() + "\n"
                                        + "Categoria: " + a.categoria() + " (" + a.tipoMobilidade() + ")\n"
                                        + "Estado: " + a.estado() + "\n"
                                        + "Local: " + (a.espacoNome() != null ? a.espacoNome() : "Sem local fixo") + "\n"
                                        + "Incidentes acumulados: " + a.totalIncidentes());
                    },
                    err -> DesktopUiUtils.mostrarErro("Leitura Scanner", err)
            );
        });

        txtBusca.setOnAction(e -> recarregarAtivos(txtBusca.getText()));

        Button btnBuscar = new Button("Buscar", new FontIcon(Feather.SEARCH));
        btnBuscar.setOnAction(e -> recarregarAtivos(txtBusca.getText()));

        Button btnEtiqueta = new Button("Etiqueta QR (PDF)", new FontIcon(Feather.PRINTER));
        btnEtiqueta.setOnAction(e -> {
            AtivoResponse sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null) {
                DesktopUiUtils.mostrarAviso("Seleção", "Selecione um ativo na tabela para gerar a etiqueta QR.");
                return;
            }
            FxAsync.run(
                    () -> apiClient.getBytes("/api/ativos/" + sel.id() + "/etiqueta-pdf"),
                    pdf -> {
                        DesktopUiUtils.abrirArquivoTemporario("etiqueta-" + sel.codigoPatrimonio() + "-", ".pdf", pdf);
                        onStatusMessage.accept("Etiqueta PDF de " + sel.codigoPatrimonio() + " aberta.");
                    },
                    err -> DesktopUiUtils.mostrarErro("Erro ao gerar etiqueta PDF", err)
            );
        });

        Button btnNovo = new Button("Novo Ativo", new FontIcon(Feather.PLUS));
        btnNovo.getStyleClass().add("accent");
        btnNovo.setVisible(sessionManager.hasPermission("ATIVO_GERENCIAR"));
        btnNovo.setManaged(btnNovo.isVisible());
        btnNovo.setOnAction(e -> abrirDialogNovoAtivo());

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox barra = new HBox(8, txtScanner, txtBusca, btnBuscar, sp, btnEtiqueta, btnNovo);
        barra.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(12, barra, tbl);
        box.setPadding(new Insets(14));
        return box;
    }

    private void abrirDialogNovoAtivo() {
        FxAsync.run(
                () -> apiClient.get("/api/setores", new TypeReference<List<SetorResponse>>() {}),
                setores -> {
                    Dialog<AtivoRequest> dlg = new Dialog<>();
                    dlg.setTitle("Cadastrar Novo Ativo");
                    dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

                    TextField txtPat = new TextField();
                    txtPat.setPromptText("Ex.: PAT-NB-205");
                    TextField txtNome = new TextField();
                    txtNome.setPromptText("Ex.: Projetor Epson PowerLite");
                    TextField txtCat = new TextField("Informática");
                    ComboBox<TipoMobilidade> cbMob = new ComboBox<>(FXCollections.observableArrayList(TipoMobilidade.values()));
                    cbMob.setValue(TipoMobilidade.MOVEL);
                    TextField txtMarca = new TextField();
                    TextField txtModelo = new TextField();
                    TextField txtIp = new TextField();
                    txtIp.setPromptText("Opcional (para Ping Watchdog)");
                    TextField txtPorta = new TextField();
                    txtPorta.setPromptText("Opcional (ex.: 443)");
                    ComboBox<SetorResponse> cbSetor = new ComboBox<>(FXCollections.observableArrayList(setores));
                    DesktopUiUtils.configurarCombo(cbSetor, s -> s.sigla() + " — " + s.nome(), "Selecione...");
                    if (!setores.isEmpty()) cbSetor.setValue(setores.get(0));

                    GridPane g = new GridPane();
                    g.setHgap(10);
                    g.setVgap(8);
                    g.addRow(0, new Label("Patrimônio*:"), txtPat, new Label("Nome*:"), txtNome);
                    g.addRow(1, new Label("Categoria*:"), txtCat, new Label("Mobilidade*:"), cbMob);
                    g.addRow(2, new Label("Marca:"), txtMarca, new Label("Modelo:"), txtModelo);
                    g.addRow(3, new Label("IP Fixo:"), txtIp, new Label("Porta Ping:"), txtPorta);
                    g.addRow(4, new Label("Setor Resp.:"), cbSetor);

                    dlg.getDialogPane().setContent(g);
                    dlg.setResultConverter(btn -> {
                        if (btn != ButtonType.OK) return null;
                        Integer porta = null;
                        if (!txtPorta.getText().isBlank()) {
                            try { porta = Integer.parseInt(txtPorta.getText().trim()); } catch (NumberFormatException ignored) {}
                        }
                        return new AtivoRequest(
                                txtPat.getText().trim(),
                                txtNome.getText().trim(),
                                txtCat.getText().trim(),
                                cbMob.getValue(),
                                txtMarca.getText().trim(),
                                txtModelo.getText().trim(),
                                null,
                                txtIp.getText().trim(),
                                porta,
                                EstadoAtivo.OPERACIONAL,
                                null,
                                cbSetor.getValue() != null ? cbSetor.getValue().id() : null,
                                null,
                                null
                        );
                    });

                    dlg.showAndWait().ifPresent(req -> FxAsync.run(
                            () -> apiClient.post("/api/ativos", req, AtivoResponse.class),
                            criado -> {
                                onStatusMessage.accept("Ativo " + criado.codigoPatrimonio() + " cadastrado.");
                                recarregarAtivos("");
                            },
                            err -> DesktopUiUtils.mostrarErro("Erro ao cadastrar ativo", err)
                    ));
                },
                err -> DesktopUiUtils.mostrarErro("Erro ao carregar setores", err)
        );
    }

    // =========================================================================
    // ABA 2: EMPRÉSTIMOS & TERMO DE CAUTELA PDF
    // =========================================================================

    private VBox montarAbaEmprestimos() {
        TableView<EmprestimoResponse> tbl = new TableView<>(emprestimos);
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<EmprestimoResponse, String> cTermo = new TableColumn<>("Termo");
        cTermo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().codigoTermo()));

        TableColumn<EmprestimoResponse, String> cAtivo = new TableColumn<>("Ativo");
        cAtivo.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().ativoCodigoPatrimonio() + " — " + c.getValue().ativoNome()));

        TableColumn<EmprestimoResponse, String> cUser = new TableColumn<>("Solicitante");
        cUser.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().usuarioSolicitanteNome()));

        TableColumn<EmprestimoResponse, String> cStatus = new TableColumn<>("Status");
        cStatus.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().status())));

        TableColumn<EmprestimoResponse, String> cPrev = new TableColumn<>("Prev. Devolução");
        cPrev.setCellValueFactory(c -> new SimpleStringProperty(DesktopUiUtils.fmtInstant(c.getValue().previstoDevolucaoEm())));

        tbl.getColumns().addAll(cTermo, cAtivo, cUser, cStatus, cPrev);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        Button btnAtualizar = new Button("Atualizar", new FontIcon(Feather.REFRESH_CW));
        btnAtualizar.setOnAction(e -> recarregarEmprestimos());

        Button btnPdf = new Button("Termo de Cautela (PDF)", new FontIcon(Feather.FILE_TEXT));
        btnPdf.setOnAction(e -> {
            EmprestimoResponse sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null) {
                DesktopUiUtils.mostrarAviso("Seleção", "Selecione um empréstimo para abrir o Termo de Cautela.");
                return;
            }
            FxAsync.run(
                    () -> apiClient.getBytes("/api/emprestimos/" + sel.id() + "/termo-pdf"),
                    pdf -> DesktopUiUtils.abrirArquivoTemporario("termo-" + sel.codigoTermo() + "-", ".pdf", pdf),
                    err -> DesktopUiUtils.mostrarErro("Erro ao baixar termo PDF", err)
            );
        });

        Button btnDevolver = new Button("Registrar Devolução", new FontIcon(Feather.CORNER_DOWN_LEFT));
        btnDevolver.setVisible(sessionManager.hasPermission("ATIVO_GERENCIAR"));
        btnDevolver.setManaged(btnDevolver.isVisible());
        btnDevolver.setOnAction(e -> {
            EmprestimoResponse sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null || (sel.status() != StatusEmprestimo.EM_POSSE && sel.status() != StatusEmprestimo.ATRASADO)) {
                DesktopUiUtils.mostrarAviso("Devolução", "Selecione um empréstimo com status EM_POSSE ou ATRASADO.");
                return;
            }
            abrirDialogDevolucao(sel);
        });

        Button btnNovo = new Button("Novo Empréstimo", new FontIcon(Feather.PLUS));
        btnNovo.getStyleClass().add("accent");
        btnNovo.setVisible(sessionManager.hasPermission("ATIVO_GERENCIAR"));
        btnNovo.setManaged(btnNovo.isVisible());
        btnNovo.setOnAction(e -> abrirDialogNovoEmprestimo());

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox barra = new HBox(8, btnAtualizar, sp, btnPdf, btnDevolver, btnNovo);
        barra.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(12, barra, tbl);
        box.setPadding(new Insets(14));
        return box;
    }

    private void abrirDialogNovoEmprestimo() {
        FxAsync.run(
                () -> apiClient.get("/api/usuarios?size=100", new TypeReference<PageResponse<UsuarioResponse>>() {}),
                pageUsers -> {
                    Dialog<EmprestimoCreateRequest> dlg = new Dialog<>();
                    dlg.setTitle("Registrar Empréstimo de Equipamento");
                    dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

                    List<AtivoResponse> moveis = ativos.stream()
                            .filter(a -> a.tipoMobilidade() == TipoMobilidade.MOVEL && a.estado() == EstadoAtivo.OPERACIONAL)
                            .toList();
                    ComboBox<AtivoResponse> cbAtivo = new ComboBox<>(FXCollections.observableArrayList(moveis));
                    DesktopUiUtils.configurarCombo(cbAtivo, a -> a.codigoPatrimonio() + " — " + a.nome(), "Selecione...");

                    ComboBox<UsuarioResponse> cbUser = new ComboBox<>(FXCollections.observableArrayList(
                            pageUsers != null && pageUsers.content() != null ? pageUsers.content() : List.of()));
                    DesktopUiUtils.configurarCombo(cbUser, u -> u.nome() + " (" + u.setorSigla() + ")", "Selecione...");

                    Spinner<Integer> spDias = new Spinner<>(1, 90, 3);
                    CheckBox chkIntegro = new CheckBox("Equipamento íntegro (sem avarias físicas)");
                    chkIntegro.setSelected(true);
                    CheckBox chkAcessorios = new CheckBox("Carregador / acessórios conferidos");
                    chkAcessorios.setSelected(true);
                    TextField txtObs = new TextField();
                    txtObs.setPromptText("Observações do termo (opcional)");

                    dlg.getDialogPane().setContent(new VBox(8,
                            new Label("Ativo Móvel Operacional:"), cbAtivo,
                            new Label("Solicitante:"), cbUser,
                            new Label("Prazo de devolução (dias):"), spDias,
                            chkIntegro, chkAcessorios,
                            new Label("Observações:"), txtObs
                    ));

                    dlg.setResultConverter(btn -> {
                        if (btn != ButtonType.OK || cbAtivo.getValue() == null || cbUser.getValue() == null) return null;
                        List<ChecklistItem> check = List.of(
                                new ChecklistItem("Integridade física", chkIntegro.isSelected(), ""),
                                new ChecklistItem("Carregador / acessórios", chkAcessorios.isSelected(), "")
                        );
                        return new EmprestimoCreateRequest(
                                cbAtivo.getValue().id(),
                                cbUser.getValue().id(),
                                null,
                                Instant.now().plus(spDias.getValue(), ChronoUnit.DAYS),
                                check,
                                txtObs.getText().trim()
                        );
                    });

                    dlg.showAndWait().ifPresent(req -> FxAsync.run(
                            () -> apiClient.post("/api/emprestimos", req, EmprestimoResponse.class),
                            emp -> {
                                onStatusMessage.accept("Termo " + emp.codigoTermo() + " registrado.");
                                recarregarEmprestimos();
                            },
                            err -> DesktopUiUtils.mostrarErro("Erro ao registrar empréstimo", err)
                    ));
                },
                err -> DesktopUiUtils.mostrarErro("Erro ao carregar usuários", err)
        );
    }

    private void abrirDialogDevolucao(EmprestimoResponse emp) {
        Dialog<EmprestimoDevolucaoRequest> dlg = new Dialog<>();
        dlg.setTitle("Devolução — " + emp.codigoTermo());
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        CheckBox chkOk = new CheckBox("Equipamento devolvido sem avarias");
        chkOk.setSelected(true);
        CheckBox chkAcessorios = new CheckBox("Acessórios completos");
        chkAcessorios.setSelected(true);
        CheckBox chkExtraviado = new CheckBox("Marcar como EXTRAVIADO");
        TextField txtObs = new TextField();
        txtObs.setPromptText("Detalhes da devolução ou avaria encontrada...");

        dlg.getDialogPane().setContent(new VBox(8,
                new Label("Ativo: " + emp.ativoCodigoPatrimonio() + " — " + emp.ativoNome()),
                chkOk, chkAcessorios, chkExtraviado,
                new Label("Observações:"), txtObs
        ));

        dlg.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            List<ChecklistItem> check = List.of(
                    new ChecklistItem("Integridade na devolução", chkOk.isSelected(), txtObs.getText().trim()),
                    new ChecklistItem("Acessórios devolvidos", chkAcessorios.isSelected(), "")
            );
            return new EmprestimoDevolucaoRequest(check, chkExtraviado.isSelected(), txtObs.getText().trim());
        });

        dlg.showAndWait().ifPresent(req -> FxAsync.run(
                () -> apiClient.post("/api/emprestimos/" + emp.id() + "/devolver", req, EmprestimoResponse.class),
                resp -> {
                    onStatusMessage.accept("Devolução de " + emp.codigoTermo() + " concluída (" + resp.status() + ").");
                    recarregarEmprestimos();
                    recarregarAtivos("");
                },
                err -> DesktopUiUtils.mostrarErro("Erro ao registrar devolução", err)
        ));
    }

    // =========================================================================
    // ABA 3: MINI-ALMOXARIFADO
    // =========================================================================

    private VBox montarAbaAlmoxarifado() {
        TableView<InsumoResponse> tbl = new TableView<>(insumos);
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<InsumoResponse, String> cSku = new TableColumn<>("SKU");
        cSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().codigoSku()));

        TableColumn<InsumoResponse, String> cNome = new TableColumn<>("Insumo");
        cNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nome()));

        TableColumn<InsumoResponse, String> cSaldo = new TableColumn<>("Saldo Atual");
        cSaldo.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().quantidadeAtual() + " " + c.getValue().unidadeMedida()));

        TableColumn<InsumoResponse, String> cMin = new TableColumn<>("Mínimo");
        cMin.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().estoqueMinimo())));

        TableColumn<InsumoResponse, String> cAlerta = new TableColumn<>("Situação");
        cAlerta.setCellValueFactory(c -> {
            InsumoResponse i = c.getValue();
            if (i.requisicaoComprasAberta()) return new SimpleStringProperty("COMPRAS ACIONADA");
            if (i.abaixoDoMinimo()) return new SimpleStringProperty("ABAIXO DO MÍNIMO");
            return new SimpleStringProperty("OK");
        });

        tbl.getColumns().addAll(cSku, cNome, cSaldo, cMin, cAlerta);
        VBox.setVgrow(tbl, Priority.ALWAYS);

        Button btnAtualizar = new Button("Atualizar", new FontIcon(Feather.REFRESH_CW));
        btnAtualizar.setOnAction(e -> recarregarInsumos());

        Button btnRepor = new Button("Repor Estoque", new FontIcon(Feather.PLUS_CIRCLE));
        btnRepor.setVisible(sessionManager.hasPermission("ALMOXARIFADO_GERENCIAR"));
        btnRepor.setManaged(btnRepor.isVisible());
        btnRepor.setOnAction(e -> {
            InsumoResponse sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null) {
                DesktopUiUtils.mostrarAviso("Reposição", "Selecione um insumo para repor o estoque.");
                return;
            }
            TextInputDialog dlg = new TextInputDialog("10");
            dlg.setTitle("Repor Estoque — " + sel.codigoSku());
            dlg.setHeaderText("Quantidade a adicionar em " + sel.nome() + ":");
            dlg.showAndWait().ifPresent(v -> {
                try {
                    int qtd = Integer.parseInt(v.trim());
                    FxAsync.run(
                            () -> apiClient.post("/api/almoxarifado/" + sel.id() + "/repor", new InsumoReposicaoRequest(qtd), InsumoResponse.class),
                            resp -> {
                                onStatusMessage.accept("Estoque de " + resp.nome() + " atualizado para " + resp.quantidadeAtual());
                                recarregarInsumos();
                            },
                            err -> DesktopUiUtils.mostrarErro("Erro na reposição", err)
                    );
                } catch (NumberFormatException ex) {
                    DesktopUiUtils.mostrarAviso("Valor inválido", "Informe um número inteiro positivo.");
                }
            });
        });

        Button btnNovo = new Button("Novo Insumo", new FontIcon(Feather.PLUS));
        btnNovo.getStyleClass().add("accent");
        btnNovo.setVisible(sessionManager.hasPermission("ALMOXARIFADO_GERENCIAR"));
        btnNovo.setManaged(btnNovo.isVisible());
        btnNovo.setOnAction(e -> abrirDialogNovoInsumo());

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox barra = new HBox(8, btnAtualizar, sp, btnRepor, btnNovo);
        barra.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(12, barra, tbl);
        box.setPadding(new Insets(14));
        return box;
    }

    private void abrirDialogNovoInsumo() {
        Dialog<InsumoRequest> dlg = new Dialog<>();
        dlg.setTitle("Novo Insumo — Almoxarifado");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField txtSku = new TextField();
        TextField txtNome = new TextField();
        TextField txtCat = new TextField("Cabos e Acessórios");
        TextField txtUn = new TextField("UN");
        Spinner<Integer> spQtd = new Spinner<>(0, 10000, 10);
        Spinner<Integer> spMin = new Spinner<>(0, 10000, 3);

        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        g.addRow(0, new Label("SKU*:"), txtSku, new Label("Nome*:"), txtNome);
        g.addRow(1, new Label("Categoria*:"), txtCat, new Label("Unidade*:"), txtUn);
        g.addRow(2, new Label("Qtd Atual:"), spQtd, new Label("Estoque Mínimo:"), spMin);

        dlg.getDialogPane().setContent(g);
        dlg.setResultConverter(btn -> btn == ButtonType.OK
                ? new InsumoRequest(txtSku.getText().trim(), txtNome.getText().trim(), txtCat.getText().trim(),
                        txtUn.getText().trim(), spQtd.getValue(), spMin.getValue())
                : null);

        dlg.showAndWait().ifPresent(req -> FxAsync.run(
                () -> apiClient.post("/api/almoxarifado", req, InsumoResponse.class),
                resp -> {
                    onStatusMessage.accept("Insumo " + resp.codigoSku() + " cadastrado.");
                    recarregarInsumos();
                },
                err -> DesktopUiUtils.mostrarErro("Erro ao cadastrar insumo", err)
        ));
    }

    private void recarregarAtivos(String busca) {
        String b = busca != null ? busca.trim() : "";
        String path = "/api/ativos?size=100" + (!b.isBlank() ? "&busca=" + DesktopUiUtils.urlEncode(b) : "");
        FxAsync.run(
                () -> apiClient.get(path, new TypeReference<PageResponse<AtivoResponse>>() {}),
                page -> ativos.setAll(page != null && page.content() != null ? page.content() : List.of()),
                err -> onStatusMessage.accept("Erro ao carregar ativos: " + err.getMessage())
        );
    }

    private void recarregarEmprestimos() {
        FxAsync.run(
                () -> apiClient.get("/api/emprestimos?size=100", new TypeReference<PageResponse<EmprestimoResponse>>() {}),
                page -> emprestimos.setAll(page != null && page.content() != null ? page.content() : List.of()),
                ignored -> {}
        );
    }

    private void recarregarInsumos() {
        FxAsync.run(
                () -> apiClient.get("/api/almoxarifado", new TypeReference<List<InsumoResponse>>() {}),
                lista -> insumos.setAll(lista != null ? lista : List.of()),
                ignored -> {}
        );
    }
}