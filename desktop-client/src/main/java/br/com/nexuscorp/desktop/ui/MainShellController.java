package br.com.nexuscorp.desktop.ui;

import br.com.nexuscorp.desktop.NexusCorpDesktopApp;
import br.com.nexuscorp.desktop.nativeos.SystemTrayService;
import br.com.nexuscorp.desktop.net.ApiClient;
import br.com.nexuscorp.desktop.net.StompRealtimeClient;
import br.com.nexuscorp.desktop.offline.OfflineDraftRecord;
import br.com.nexuscorp.desktop.offline.OfflineQueueService;
import br.com.nexuscorp.desktop.service.FxAsync;
import br.com.nexuscorp.desktop.session.SessionManager;
import br.com.nexuscorp.desktop.ui.views.BaseConhecimentoView;
import br.com.nexuscorp.desktop.ui.views.CmdbAlmoxarifadoView;
import br.com.nexuscorp.desktop.ui.views.ServiceDeskView;
import br.com.nexuscorp.shared.dto.AuthContracts.UserSessionInfo;
import br.com.nexuscorp.shared.dto.CommonContracts.WsEventPayload;
import br.com.nexuscorp.shared.dto.GovernanceContracts.TemaUpdateRequest;
import br.com.nexuscorp.shared.dto.ItsmContracts.IncidenteMassivoResponse;
import br.com.nexuscorp.shared.enums.TemaUi;
import br.com.nexuscorp.shared.enums.TipoEventoWs;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.awt.TrayIcon;
import java.util.ArrayList;
import java.util.List;

public class MainShellController {

    @FXML private VBox sidebarMenu;
    @FXML private Label usuarioNomeLabel;
    @FXML private Label usuarioMetaLabel;
    @FXML private Label wsStatusLabel;
    @FXML private Button offlineQueueButton;
    @FXML private Button temaButton;
    @FXML private HBox bannerMassivoBox;
    @FXML private Label bannerMassivoTitulo;
    @FXML private Label bannerMassivoMensagem;
    @FXML private Button bannerAfetadoButton;
    @FXML private StackPane contentArea;
    @FXML private Label statusBarLabel;

    private NexusCorpDesktopApp app;
    private SessionManager sessionManager;
    private ApiClient apiClient;
    private StompRealtimeClient wsClient;
    private OfflineQueueService offlineQueueService;
    private SystemTrayService trayService;
    private ThemeManager themeManager;

    private Long incidenteMassivoAtivoId;
    private ServiceDeskView activeServiceDeskView;
    private final List<CommandPaletteDialog.PaletteAction> paletteActions = new ArrayList<>();

    public void init(
            NexusCorpDesktopApp app,
            SessionManager sessionManager,
            ApiClient apiClient,
            StompRealtimeClient wsClient,
            OfflineQueueService offlineQueueService,
            SystemTrayService trayService,
            ThemeManager themeManager
    ) {
        this.app = app;
        this.sessionManager = sessionManager;
        this.apiClient = apiClient;
        this.wsClient = wsClient;
        this.offlineQueueService = offlineQueueService;
        this.trayService = trayService;
        this.themeManager = themeManager;

        configurarCabecalhoUsuario();
        montarMenuDinamicoRbac();
        ocultarBannerMassivo();
        atualizarBotaoTema();
        atualizarContadorOffline();

        wsClient.addConnectionListener(this::onWsConnectionChanged);
        wsClient.addEventListener(this::onWsEventReceived);
        wsClient.conectar();

        carregarIncidentesMassivosAtivos();
        abrirTelaInicial();
    }

    public void abrirPaletaComandos() {
        CommandPaletteDialog.abrir(contentArea.getScene().getWindow(), paletteActions);
    }

    public void definirConteudo(Node view, String statusInfo) {
        if (!(view instanceof ServiceDeskView)) {
            this.activeServiceDeskView = null;
        }
        contentArea.getChildren().setAll(view);
        if (statusInfo != null) {
            statusBarLabel.setText(statusInfo);
        }
    }

    @FXML
    private void onAbrirPaleta() {
        abrirPaletaComandos();
    }

    @FXML
    private void onAlternarTema() {
        TemaUi novoTema = themeManager.alternar();
        atualizarBotaoTema();
        FxAsync.runVoid(
                () -> apiClient.patchVoid("/api/usuarios/me/tema", new TemaUpdateRequest(novoTema)),
                () -> statusBarLabel.setText("Tema atualizado para " + novoTema.name()),
                err -> statusBarLabel.setText("Tema aplicado localmente (servidor indisponível).")
        );
    }

    @FXML
    private void onAbrirFilaOffline() {
        List<OfflineDraftRecord> pendentes = offlineQueueService.listarPendentes();
        VBox box = new VBox(12);
        box.setPadding(new Insets(24));

        Label titulo = new Label("Fila Resiliente Offline (SQLite Local)");
        titulo.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Label sub = new Label("Rascunhos de chamados aguardando sincronização: " + pendentes.size());

        Button syncBtn = new Button("Sincronizar Agora com o Servidor", new FontIcon(Feather.REFRESH_CW));
        syncBtn.getStyleClass().add("accent");
        syncBtn.setDisable(pendentes.isEmpty());
        syncBtn.setOnAction(e -> {
            syncBtn.setDisable(true);
            FxAsync.run(
                    () -> offlineQueueService.sincronizarPendentes(apiClient),
                    qtd -> {
                        atualizarContadorOffline();
                        statusBarLabel.setText("Sincronização concluída: " + qtd + " chamado(s) enviado(s).");
                        onAbrirFilaOffline();
                    },
                    err -> {
                        syncBtn.setDisable(false);
                        statusBarLabel.setText("Falha na sincronização offline: " + err.getMessage());
                    }
            );
        });

        ListView<String> lista = new ListView<>();
        for (OfflineDraftRecord d : pendentes) {
            lista.getItems().add("#" + d.id() + " [" + d.prioridade() + "] " + d.titulo() + " — criado em " + d.criadoEm());
        }
        if (pendentes.isEmpty()) {
            lista.setPlaceholder(new Label("Nenhum rascunho pendente. Sua fila offline está limpa."));
        }
        VBox.setVgrow(lista, Priority.ALWAYS);

        box.getChildren().addAll(titulo, sub, syncBtn, lista);
        definirConteudo(box, "Fila Offline SQLite");
    }

    @FXML
    private void onMarcarTambemAfetado() {
        if (incidenteMassivoAtivoId == null) {
            return;
        }
        Long alvoId = incidenteMassivoAtivoId;
        bannerAfetadoButton.setDisable(true);
        FxAsync.run(
                () -> apiClient.post("/api/incidentes-massivos/" + alvoId + "/afetado", null, IncidenteMassivoResponse.class),
                resp -> {
                    bannerAfetadoButton.setText("Afetado registrado (" + resp.totalAfetados() + ")");
                    statusBarLabel.setText("Você foi incluído nos alertas de resolução do incidente massivo.");
                },
                err -> {
                    bannerAfetadoButton.setDisable(false);
                    statusBarLabel.setText("Erro ao registrar impacto: " + err.getMessage());
                }
        );
    }

    @FXML
    private void onSair() {
        wsClient.desconectar();
        FxAsync.runVoid(
                () -> apiClient.logout(),
                () -> app.voltarParaLogin(),
                err -> app.voltarParaLogin()
        );
    }

    private void configurarCabecalhoUsuario() {
        UserSessionInfo u = sessionManager.getCurrentUser();
        if (u != null) {
            usuarioNomeLabel.setText(u.nome());
            usuarioMetaLabel.setText(u.cargoNome() + " • " + u.setorSigla());
        }
    }

    private void montarMenuDinamicoRbac() {
        sidebarMenu.getChildren().clear();
        paletteActions.clear();

        adicionarItemMenu("Visão Geral", "Navegação", Feather.HOME, this::abrirTelaInicial);

        if (sessionManager.hasAnyPermission("CHAMADO_CRIAR", "CHAMADO_TRATAR", "CHAMADO_TRATAR_GLOBAL")) {
            adicionarItemMenu("Service Desk (ITSM)", "Módulo C", Feather.INBOX, this::abrirServiceDesk);
        }

        if (sessionManager.hasAnyPermission("ATIVO_VISUALIZAR", "ATIVO_GERENCIAR", "ALMOXARIFADO_GERENCIAR")) {
            adicionarItemMenu("Patrimônio & CMDB", "Módulo B", Feather.CPU, this::abrirCmdb);
        }

        adicionarItemMenu("Base de Conhecimento", "Módulo C", Feather.BOOK_OPEN, this::abrirBaseConhecimento);

        if (sessionManager.hasAnyPermission("SALA_RESERVAR", "MAPA_EDITAR")) {
            adicionarItemMenu("Mapa de Espaços", "Módulo D", Feather.MAP,
                    () -> abrirPlaceholderModulo("Planta Baixa Interativa (4 Cores)", "Zoom/Pan em tempo real e edição de salas entram na Etapa 7."));
            adicionarItemMenu("Agenda & Grade", "Módulo D", Feather.CALENDAR,
                    () -> abrirPlaceholderModulo("Grade Matricial & Reservas", "Clique-e-arraste, Recorrência e Visão Agora entram na Etapa 7."));
        }

        if (sessionManager.hasPermission("SALA_APROVAR")) {
            adicionarItemMenu("Aprovações", "Módulo D", Feather.CHECK_CIRCLE,
                    () -> abrirPlaceholderModulo("Central de Aprovações do Gestor", "Aprovação hierárquica e delegação de férias entram na Etapa 7."));
        }

        if (sessionManager.hasPermission("RELATORIO_VER")) {
            adicionarItemMenu("Analytics & Relatórios", "Módulo E", Feather.BAR_CHART_2,
                    () -> abrirPlaceholderModulo("Analytics & Exportação PDF/Excel", "KPIs de SLA, CSAT e Ocupação entram na Etapa 7."));
        }

        if (sessionManager.hasPermission("USUARIO_GERENCIAR")) {
            adicionarItemMenu("Governança & RBAC", "Módulo A", Feather.USERS,
                    () -> abrirPlaceholderModulo("Usuários, Cargos, Setores e Delegação", "Gestão completa de identidades e permissões entra na Etapa 7."));
        }

        if (sessionManager.hasPermission("AUDITORIA_VER")) {
            adicionarItemMenu("Auditoria (Audit Log)", "Módulo A", Feather.SHIELD,
                    () -> abrirPlaceholderModulo("Trilha de Auditoria Imutável", "Consulta de eventos JSONB auditados via AOP entra na Etapa 7."));
        }

        paletteActions.add(new CommandPaletteDialog.PaletteAction(
                "Alternar Tema Claro / Escuro", "Aparência", "Tema", this::onAlternarTema));
        paletteActions.add(new CommandPaletteDialog.PaletteAction(
                "Abrir Fila Offline (SQLite)", "Resiliência", "Offline", this::onAbrirFilaOffline));
        paletteActions.add(new CommandPaletteDialog.PaletteAction(
                "Encerrar Sessão (Logout)", "Conta", "Sair", this::onSair));
    }

    private void abrirServiceDesk() {
        ServiceDeskView view = new ServiceDeskView(
                apiClient, sessionManager, offlineQueueService,
                this::atualizarContadorOffline,
                msg -> statusBarLabel.setText(msg)
        );
        this.activeServiceDeskView = view;
        definirConteudo(view, "Service Desk (ITSM)");
    }

    private void abrirCmdb() {
        CmdbAlmoxarifadoView view = new CmdbAlmoxarifadoView(
                apiClient, sessionManager,
                msg -> statusBarLabel.setText(msg)
        );
        definirConteudo(view, "Patrimônio, CMDB & Almoxarifado");
    }

    private void abrirBaseConhecimento() {
        BaseConhecimentoView view = new BaseConhecimentoView(
                apiClient, sessionManager,
                msg -> statusBarLabel.setText(msg)
        );
        definirConteudo(view, "Base de Conhecimento (KB)");
    }

    private void adicionarItemMenu(String titulo, String categoria, Feather icone, Runnable acao) {
        FontIcon icon = new FontIcon(icone);
        icon.setIconSize(16);

        Button btn = new Button(titulo, icon);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setGraphicTextGap(10);
        btn.getStyleClass().add("nav-button");
        btn.setOnAction(e -> acao.run());

        sidebarMenu.getChildren().add(btn);
        paletteActions.add(new CommandPaletteDialog.PaletteAction(titulo, categoria, null, acao));
    }

    private void abrirTelaInicial() {
        UserSessionInfo u = sessionManager.getCurrentUser();
        VBox box = new VBox(16);
        box.setPadding(new Insets(28));

        Label boasVindas = new Label("Bem-vindo(a), " + (u != null ? u.nome() : "Usuário"));
        boasVindas.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        Label resumo = new Label(
                "Setor: " + (u != null ? u.setorNome() : "-")
                        + "  |  Cargo: " + (u != null ? u.cargoNome() : "-")
                        + "  |  Permissões ativas: " + (u != null ? u.permissoes().size() : 0)
        );
        resumo.setStyle("-fx-opacity: 0.8;");

        HBox cards = new HBox(16,
                criarCardStatus("Service Desk (ITSM)", "Filas, SLA, OSHI, Print anotado e Timeline", Feather.INBOX),
                criarCardStatus("Patrimônio & CMDB", "Ativos, Scanner USB, Cautela PDF e Estoque", Feather.CPU),
                criarCardStatus("Resiliência Offline", offlineQueueService.contarPendentes() + " rascunho(s) no SQLite", Feather.DATABASE),
                criarCardStatus("Atalho Global", "Pressione Ctrl+K para buscar módulos", Feather.COMMAND)
        );

        box.getChildren().addAll(boasVindas, resumo, cards);
        definirConteudo(box, "Pronto • Módulos ITSM, CMDB e KB ativos");
    }

    private VBox criarCardStatus(String titulo, String descricao, Feather icone) {
        FontIcon fi = new FontIcon(icone);
        fi.setIconSize(20);
        Label t = new Label(titulo, fi);
        t.setGraphicTextGap(8);
        t.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        Label d = new Label(descricao);
        d.setWrapText(true);
        d.setStyle("-fx-opacity: 0.78;");

        VBox card = new VBox(8, t, d);
        card.setPadding(new Insets(16));
        card.setPrefWidth(220);
        card.getStyleClass().add("kpi-card");
        return card;
    }

    private void abrirPlaceholderModulo(String titulo, String subtitulo) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(28));
        Label l1 = new Label(titulo);
        l1.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        Label l2 = new Label(subtitulo);
        l2.setStyle("-fx-opacity: 0.8;");
        box.getChildren().addAll(l1, l2);
        definirConteudo(box, titulo);
    }

    private void onWsConnectionChanged(boolean online) {
        Platform.runLater(() -> {
            if (online) {
                wsStatusLabel.setText("Tempo Real: ONLINE");
                wsStatusLabel.setGraphic(new FontIcon(Feather.WIFI));
                wsStatusLabel.getStyleClass().removeAll("ws-offline");
                if (!wsStatusLabel.getStyleClass().contains("ws-online")) {
                    wsStatusLabel.getStyleClass().add("ws-online");
                }
                if (offlineQueueService.contarPendentes() > 0) {
                    FxAsync.run(
                            () -> offlineQueueService.sincronizarPendentes(apiClient),
                            qtd -> {
                                atualizarContadorOffline();
                                if (qtd > 0) {
                                    statusBarLabel.setText(qtd + " rascunho(s) offline sincronizado(s) automaticamente.");
                                    if (activeServiceDeskView != null) {
                                        activeServiceDeskView.recarregarFila();
                                    }
                                }
                            },
                            err -> {}
                    );
                }
            } else {
                wsStatusLabel.setText("Tempo Real: RECONECTANDO...");
                wsStatusLabel.setGraphic(new FontIcon(Feather.WIFI_OFF));
                wsStatusLabel.getStyleClass().removeAll("ws-online");
                if (!wsStatusLabel.getStyleClass().contains("ws-offline")) {
                    wsStatusLabel.getStyleClass().add("ws-offline");
                }
            }
        });
    }

    private void onWsEventReceived(WsEventPayload event) {
        Platform.runLater(() -> {
            statusBarLabel.setText("[" + event.tipo() + "] " + event.titulo() + " — " + event.mensagem());

            if (event.tipo() == TipoEventoWs.INCIDENTE_MASSIVO_ATIVADO) {
                exibirBannerMassivo(event.entidadeId(), event.titulo(), event.mensagem(), false, 0);
                trayService.notificar("ALERTA MASSIVO: " + event.titulo(), event.mensagem(), TrayIcon.MessageType.WARNING);
            } else if (event.tipo() == TipoEventoWs.INCIDENTE_MASSIVO_RESOLVIDO) {
                ocultarBannerMassivo();
                trayService.notificar(event.titulo(), event.mensagem(), TrayIcon.MessageType.INFO);
            } else {
                trayService.notificar(event.titulo(), event.mensagem(), TrayIcon.MessageType.INFO);
                if (activeServiceDeskView != null && event.tipo().name().startsWith("CHAMADO_")) {
                    activeServiceDeskView.recarregarFila();
                }
            }
        });
    }

    private void carregarIncidentesMassivosAtivos() {
        FxAsync.run(
                () -> apiClient.get("/api/incidentes-massivos/ativos", new TypeReference<List<IncidenteMassivoResponse>>() {}),
                lista -> {
                    if (lista != null && !lista.isEmpty()) {
                        IncidenteMassivoResponse top = lista.get(0);
                        exibirBannerMassivo(top.id(), top.titulo(), top.mensagem(), top.usuarioAtualAfetado(), top.totalAfetados());
                    }
                },
                err -> {}
        );
    }

    private void exibirBannerMassivo(Long id, String titulo, String msg, boolean jaAfetado, long totalAfetados) {
        this.incidenteMassivoAtivoId = id;
        bannerMassivoTitulo.setText("INCIDENTE MASSIVO: " + titulo);
        bannerMassivoMensagem.setText(msg);
        bannerAfetadoButton.setDisable(jaAfetado);
        bannerAfetadoButton.setText(jaAfetado
                ? "Afetado registrado (" + totalAfetados + ")"
                : "Também estou afetado");
        bannerMassivoBox.setVisible(true);
        bannerMassivoBox.setManaged(true);
    }

    private void ocultarBannerMassivo() {
        this.incidenteMassivoAtivoId = null;
        bannerMassivoBox.setVisible(false);
        bannerMassivoBox.setManaged(false);
    }

    private void atualizarContadorOffline() {
        int qtd = offlineQueueService.contarPendentes();
        offlineQueueButton.setText("Offline (" + qtd + ")");
        offlineQueueButton.setGraphic(new FontIcon(Feather.CLOUD_OFF));
    }

    private void atualizarBotaoTema() {
        boolean escuro = themeManager.getTemaAtual() == TemaUi.PRIMER_DARK;
        temaButton.setText(escuro ? "Tema Claro" : "Tema Escuro");
        temaButton.setGraphic(new FontIcon(escuro ? Feather.SUN : Feather.MOON));
    }
}