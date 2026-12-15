package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.*;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ConflictException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.*;
import br.com.nexuscorp.server.security.NexusUserDetails;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.IwmsContracts.*;
import br.com.nexuscorp.shared.enums.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservaService {

    private static final List<StatusReserva> STATUS_ATIVOS =
            List.of(StatusReserva.PENDENTE_APROVACAO, StatusReserva.CONFIRMADO, StatusReserva.EM_USO);
    private static final Instant MIN_INSTANT = Instant.parse("2000-01-01T00:00:00Z");
    private static final Instant MAX_INSTANT = Instant.parse("2100-01-01T00:00:00Z");

    private final ReservaRepository reservaRepository;
    private final ReservaAtivoMovelRepository reservaAtivoMovelRepository;
    private final ReservaServicoApoioRepository servicoApoioRepository;
    private final ReservaVistoriaRepository vistoriaRepository;
    private final ReservaVisitanteRepository visitanteRepository;
    private final EspacoRepository espacoRepository;
    private final AtivoRepository ativoRepository;
    private final SetorRepository setorRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final ChamadoService chamadoService;
    private final EspacoPlantaService espacoPlantaService;
    private final WaitlistVisitanteService waitlistVisitanteService;
    private final WsNotificationService wsNotificationService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate requiresNewTx;

    public ReservaService(
            ReservaRepository reservaRepository,
            ReservaAtivoMovelRepository reservaAtivoMovelRepository,
            ReservaServicoApoioRepository servicoApoioRepository,
            ReservaVistoriaRepository vistoriaRepository,
            ReservaVisitanteRepository visitanteRepository,
            EspacoRepository espacoRepository,
            AtivoRepository ativoRepository,
            SetorRepository setorRepository,
            UsuarioRepository usuarioRepository,
            UsuarioService usuarioService,
            ChamadoService chamadoService,
            EspacoPlantaService espacoPlantaService,
            WaitlistVisitanteService waitlistVisitanteService,
            WsNotificationService wsNotificationService,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager
    ) {
        this.reservaRepository = reservaRepository;
        this.reservaAtivoMovelRepository = reservaAtivoMovelRepository;
        this.servicoApoioRepository = servicoApoioRepository;
        this.vistoriaRepository = vistoriaRepository;
        this.visitanteRepository = visitanteRepository;
        this.espacoRepository = espacoRepository;
        this.ativoRepository = ativoRepository;
        this.setorRepository = setorRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.chamadoService = chamadoService;
        this.espacoPlantaService = espacoPlantaService;
        this.waitlistVisitanteService = waitlistVisitanteService;
        this.wsNotificationService = wsNotificationService;
        this.objectMapper = objectMapper;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservaResponse> pesquisar(
            Long espacoId, Long solicitanteId, StatusReserva status, Instant inicioDe, Instant fimAte, Pageable pageable
    ) {
        Instant de = inicioDe != null ? inicioDe : MIN_INSTANT;
        Instant ate = fimAte != null ? fimAte : MAX_INSTANT;
        Page<Reserva> page = reservaRepository.pesquisar(espacoId, solicitanteId, status, de, ate, pageable);
        List<ReservaResponse> content = page.getContent().stream().map(this::toResponse).toList();
        return new PageResponse<>(
                content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast()
        );
    }

    @Transactional(readOnly = true)
    public ReservaResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> listarPendentesAprovacao(boolean todas) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Long filtroAprovador = (todas && current.hasPermission("USUARIO_GERENCIAR")) ? null : current.getId();
        return reservaRepository.findPendentesAprovacao(filtroAprovador).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "Reserva")
    public ReservaResponse criar(ReservaCreateRequest req) {
        return criarInterno(req, null);
    }

    @Transactional
    @Auditable(acao = "DECIDIR_APROVACAO", entidade = "Reserva")
    public ReservaResponse decidirAprovacao(Long id, DecisaoAprovacaoRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Reserva r = buscarEntidade(id);
        if (r.getStatus() != StatusReserva.PENDENTE_APROVACAO) {
            throw new BusinessException("RESERVA_NAO_PENDENTE", "Esta reserva não está aguardando aprovação.");
        }

        boolean ehDesignado = r.getAprovadorDesignado() != null && r.getAprovadorDesignado().getId().equals(current.getId());
        if (!ehDesignado && !current.hasPermission("SALA_APROVAR")) {
            throw new AccessDeniedException("Você não tem autorização para decidir esta aprovação.");
        }
        if (!req.aprovar() && (req.justificativa() == null || req.justificativa().isBlank())) {
            throw new BusinessException("JUSTIFICATIVA_OBRIGATORIA", "Informe a justificativa ao recusar uma reserva.");
        }

        AuditContext.capturarEstadoAnterior(id, toResponse(r));
        Usuario decisor = usuarioRepository.findById(current.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário aprovador não encontrado."));

        r.setAprovadoPor(decisor);
        r.setDecididoEm(Instant.now());
        r.setJustificativaDecisao(req.justificativa());

        if (req.aprovar()) {
            r.setStatus(StatusReserva.CONFIRMADO);
            reservaRepository.save(r);
            gerarSubChamadosApoio(r);
            wsNotificationService.notificarUsuario(
                    r.getSolicitante().getLogin(),
                    TipoEventoWs.RESERVA_DECIDIDA,
                    "Reserva Aprovada: " + r.getCodigo(),
                    "Sua reserva em " + r.getEspaco().getNome() + " foi aprovada por " + decisor.getNome() + ".",
                    r.getId(),
                    Map.of("aprovada", true, "codigo", r.getCodigo())
            );
        } else {
            r.setStatus(StatusReserva.RECUSADO);
            reservaRepository.save(r);
            reservaAtivoMovelRepository.desativarPorReserva(r.getId());
            waitlistVisitanteService.notificarProximoDaFila(r.getEspaco().getId(), r.getInicio(), r.getFim());
            wsNotificationService.notificarUsuario(
                    r.getSolicitante().getLogin(),
                    TipoEventoWs.RESERVA_DECIDIDA,
                    "Reserva Recusada: " + r.getCodigo(),
                    "Recusada por " + decisor.getNome() + ". Motivo: " + req.justificativa(),
                    r.getId(),
                    Map.of("aprovada", false, "codigo", r.getCodigo())
            );
        }

        broadcastMapa(r.getEspaco(), r.getStatus().name());
        return toResponse(r);
    }

    @Transactional
    @Auditable(acao = "CANCELAR", entidade = "Reserva")
    public ReservaResponse cancelar(Long id) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Reserva r = buscarEntidade(id);
        boolean podeCancelar = r.getSolicitante().getId().equals(current.getId())
                || current.hasPermission("SALA_APROVAR")
                || current.hasPermission("MAPA_EDITAR");
        if (!podeCancelar) {
            throw new AccessDeniedException("Você não possui permissão para cancelar esta reserva.");
        }
        if (r.getStatus() == StatusReserva.CONCLUIDO || r.getStatus() == StatusReserva.CANCELADO || r.getStatus() == StatusReserva.NO_SHOW) {
            throw new BusinessException("CANCELAMENTO_INVALIDO", "Esta reserva já foi finalizada ou cancelada.");
        }

        AuditContext.capturarEstadoAnterior(id, toResponse(r));
        r.setStatus(StatusReserva.CANCELADO);
        reservaRepository.save(r);
        reservaAtivoMovelRepository.desativarPorReserva(r.getId());

        waitlistVisitanteService.notificarProximoDaFila(r.getEspaco().getId(), r.getInicio(), r.getFim());
        broadcastMapa(r.getEspaco(), "CANCELADO");
        return toResponse(r);
    }

    @Transactional
    @Auditable(acao = "CHECKIN", entidade = "Reserva")
    public ReservaResponse checkin(Long id) {
        Reserva r = buscarEntidade(id);
        if (r.getStatus() != StatusReserva.CONFIRMADO) {
            throw new BusinessException("CHECKIN_NAO_PERMITIDO", "Apenas reservas com status CONFIRMADO permitem check-in.");
        }
        Instant agora = Instant.now();
        if (agora.isBefore(r.getInicio().minus(Duration.ofMinutes(30)))) {
            throw new BusinessException("CHECKIN_MUITO_CEDO", "O check-in só abre 30 minutos antes do início da reserva.");
        }
        if (agora.isAfter(r.getFim())) {
            throw new BusinessException("RESERVA_EXPIRADA", "O horário desta reserva já encerrou.");
        }

        AuditContext.capturarEstadoAnterior(id, toResponse(r));
        r.setStatus(StatusReserva.EM_USO);
        r.setCheckinEm(agora);
        reservaRepository.save(r);

        broadcastMapa(r.getEspaco(), "EM_USO");
        return toResponse(r);
    }

    @Transactional
    public ReservaResponse checkinPorQrSala(String codigoQrLido) {
        EspacoResponse espaco = espacoPlantaService.buscarEspacoPorQr(codigoQrLido);
        Instant agora = Instant.now();
        Instant janelaInicio = agora.minus(Duration.ofMinutes(15));
        Instant janelaFim = agora.plus(Duration.ofMinutes(30));

        Long currentUserId = SecurityUtils.requireCurrentUser().getId();
        List<Reserva> candidatas = reservaRepository.findAtivasNoPeriodo(janelaInicio, janelaFim, List.of(StatusReserva.CONFIRMADO));
        Reserva alvo = candidatas.stream()
                .filter(r -> r.getEspaco().getId().equals(espaco.id()))
                .filter(r -> r.getSolicitante().getId().equals(currentUserId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Nenhuma reserva CONFIRMADA em seu nome encontrada agora para o espaço " + espaco.nome() + "."
                ));
        return checkin(alvo.getId());
    }

    @Transactional
    @Auditable(acao = "CHECKOUT", entidade = "Reserva")
    public ReservaResponse checkout(Long id) {
        Reserva r = buscarEntidade(id);
        if (r.getStatus() != StatusReserva.EM_USO) {
            throw new BusinessException("CHECKOUT_NAO_PERMITIDO", "Apenas reservas EM_USO permitem check-out.");
        }
        AuditContext.capturarEstadoAnterior(id, toResponse(r));
        r.setStatus(StatusReserva.CONCLUIDO);
        r.setCheckoutEm(Instant.now());
        reservaRepository.save(r);
        reservaAtivoMovelRepository.desativarPorReserva(r.getId());

        broadcastMapa(r.getEspaco(), "CONCLUIDO");
        return toResponse(r);
    }

    // =========================================================================
    // VISTORIA RELÂMPAGO (CHECK-IN / CHECK-OUT -> CHAMADO AUTOMÁTICO SE AVARIA)
    // =========================================================================

    @Transactional
    @Auditable(acao = "VISTORIA_SALA", entidade = "ReservaVistoria")
    public VistoriaResponse registrarVistoria(Long reservaId, VistoriaRequest req) {
        Reserva r = buscarEntidade(reservaId);
        Usuario realizador = usuarioRepository.findById(SecurityUtils.requireCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        List<VistoriaItemInput> avarias = req.itens().stream().filter(i -> !i.ok()).toList();
        boolean possuiAvaria = !avarias.isEmpty();

        Chamado chamadoGerado = null;
        if (possuiAvaria) {
            Long setorDestinoId = req.setorDestinoAvariaId() != null
                    ? req.setorDestinoAvariaId()
                    : setorRepository.findBySiglaIgnoreCase("MANUT")
                            .or(() -> setorRepository.findBySiglaIgnoreCase("TI"))
                            .map(Setor::getId)
                            .orElseThrow(() -> new BusinessException("SETOR_NAO_ENCONTRADO", "Setor padrão de manutenção não encontrado."));

            String resumoAvarias = avarias.stream()
                    .map(a -> "- " + a.item() + (a.observacao() != null && !a.observacao().isBlank() ? ": " + a.observacao() : ""))
                    .collect(Collectors.joining("\n"));

            chamadoGerado = chamadoService.abrirAutomatico(
                    TipoChamado.INCIDENTE,
                    "[VISTORIA " + req.momento().name() + "] Avaria em " + r.getEspaco().getNome(),
                    "Problemas detectados na vistoria relâmpago da reserva " + r.getCodigo() + ":\n" + resumoAvarias,
                    PrioridadeChamado.ALTA,
                    setorDestinoId,
                    r.getEspaco().getId(),
                    null,
                    false,
                    OrigemChamado.VISTORIA,
                    realizador.getId()
            );
        }

        ReservaVistoria v = new ReservaVistoria();
        v.setReserva(r);
        v.setMomento(req.momento());
        v.setRealizadoPor(realizador);
        v.setItensJson(objectMapper.valueToTree(req.itens()));
        v.setPossuiAvaria(possuiAvaria);
        v.setChamadoGerado(chamadoGerado);
        ReservaVistoria salva = vistoriaRepository.save(v);

        return toVistoriaResponse(salva);
    }

    @Transactional(readOnly = true)
    public List<VistoriaResponse> listarVistorias(Long reservaId) {
        return vistoriaRepository.findByReservaIdOrderByCriadoEmAsc(reservaId).stream()
                .map(this::toVistoriaResponse)
                .toList();
    }

    // =========================================================================
    // RECORRÊNCIA COM RESOLUÇÃO PARCIAL DE CONFLITOS
    // =========================================================================

    @Transactional(readOnly = true)
    public RecorrenciaPreviewResponse simularRecorrencia(RecorrenciaPreviewRequest req) {
        if (req.dataFim().isBefore(req.dataInicio())) {
            throw new BusinessException("PERIODO_INVALIDO", "A data final deve ser igual ou posterior à inicial.");
        }
        if (!req.horaFim().isAfter(req.horaInicio())) {
            throw new BusinessException("HORARIO_INVALIDO", "A hora final deve ser posterior à inicial.");
        }
        Espaco original = espacoRepository.findById(req.espacoId())
                .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + req.espacoId()));

        ZoneId zone = (req.zonaId() != null && !req.zonaId().isBlank()) ? ZoneId.of(req.zonaId()) : ZoneId.systemDefault();
        List<Espaco> todosEspacos = espacoRepository.findAllByAtivoTrueOrderByNomeAsc();
        Set<String> tagsExigidas = req.recursosFixosTags() != null
                ? req.recursosFixosTags().stream().filter(t -> t != null && !t.isBlank()).map(t -> t.trim().toLowerCase()).collect(Collectors.toSet())
                : Set.of();

        List<OcorrenciaLivre> livres = new ArrayList<>();
        List<ConflitoRecorrenciaItem> conflitos = new ArrayList<>();

        LocalDate cursor = req.dataInicio();
        while (!cursor.isAfter(req.dataFim())) {
            if (req.diasSemana().contains(cursor.getDayOfWeek())) {
                Instant inicio = cursor.atTime(req.horaInicio()).atZone(zone).toInstant();
                Instant fim = cursor.atTime(req.horaFim()).atZone(zone).toInstant();

                String motivoConflito = verificarMotivoConflito(original, inicio, fim, req.ativosMoveisIds());
                if (motivoConflito == null) {
                    livres.add(new OcorrenciaLivre(cursor, inicio, fim));
                } else {
                    List<EspacoResponse> alternativas = todosEspacos.stream()
                            .filter(e -> !e.getId().equals(original.getId()))
                            .filter(e -> !e.isInterditado() && e.getCapacidade() >= req.qtdParticipantes())
                            .filter(e -> espacoPlantaService.possuiTodasTags(e.getRecursosFixosTags(), tagsExigidas))
                            .filter(e -> !reservaRepository.existeConflitoNoIntervalo(e.getId(), inicio, fim, STATUS_ATIVOS))
                            .limit(3)
                            .map(espacoPlantaService::toEspacoResponse)
                            .toList();
                    conflitos.add(new ConflitoRecorrenciaItem(cursor, inicio, fim, motivoConflito, alternativas));
                }
            }
            cursor = cursor.plusDays(1);
        }

        return new RecorrenciaPreviewResponse(original.getId(), original.getNome(), livres, conflitos);
    }

    public RecorrenciaConfirmResponse confirmarRecorrencia(RecorrenciaConfirmRequest req) {
        UUID serieId = UUID.randomUUID();
        List<ReservaResponse> criadas = new ArrayList<>();
        List<String> falhas = new ArrayList<>();

        for (OcorrenciaConfirmacaoItem item : req.ocorrencias()) {
            try {
                ReservaCreateRequest singleReq = new ReservaCreateRequest(
                        item.espacoId(),
                        req.titulo(),
                        req.descricao(),
                        req.qtdParticipantes(),
                        item.inicio(),
                        item.fim(),
                        req.ativosMoveisIds(),
                        req.servicosApoio(),
                        List.of()
                );
                ReservaResponse criada = requiresNewTx.execute(status -> criarInterno(singleReq, serieId));
                if (criada != null) {
                    criadas.add(criada);
                }
            } catch (ConflictException | BusinessException | DataIntegrityViolationException ex) {
                falhas.add("Espaço " + item.espacoId() + " (" + item.inicio() + "): " + ex.getMessage());
            }
        }

        return new RecorrenciaConfirmResponse(serieId, criadas.size(), criadas, falhas);
    }

    // =========================================================================
    // MÉTODOS INTERNOS
    // =========================================================================

    private ReservaResponse criarInterno(ReservaCreateRequest req, UUID serieRecorrenciaId) {
        if (!req.fim().isAfter(req.inicio())) {
            throw new BusinessException("PERIODO_INVALIDO", "O horário final deve ser posterior ao inicial.");
        }

        Espaco espaco = espacoRepository.findById(req.espacoId())
                .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + req.espacoId()));
        if (!espaco.isAtivo()) {
            throw new BusinessException("ESPACO_INATIVO", "O espaço selecionado está desativado.");
        }
        if (espaco.isInterditado()) {
            throw new ConflictException("ESPACO_INTERDITADO", "O espaço está interditado: " + espaco.getMotivoInterdicao());
        }
        if (req.qtdParticipantes() > espaco.getCapacidade()) {
            throw new BusinessException(
                    "CAPACIDADE_EXCEDIDA",
                    "Capacidade máxima do espaço " + espaco.getNome() + " é de " + espaco.getCapacidade() + " pessoas."
            );
        }

        Instant limiteAntecedencia = Instant.now().plus(Duration.ofDays(espaco.getAntecedenciaMaxDias()));
        if (req.inicio().isAfter(limiteAntecedencia)) {
            throw new BusinessException(
                    "ANTECEDENCIA_EXCEDIDA",
                    "Este espaço aceita reservas com no máximo " + espaco.getAntecedenciaMaxDias() + " dias de antecedência."
            );
        }

        if (reservaRepository.existeConflitoNoIntervalo(espaco.getId(), req.inicio(), req.fim(), STATUS_ATIVOS)) {
            throw new ConflictException("RESERVA_CONFLITO_HORARIO", "O espaço já possui reserva ativa ou pendente no intervalo solicitado.");
        }

        Usuario solicitante = usuarioRepository.findDetailedById(SecurityUtils.requireCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Solicitante não encontrado."));

        // Valida ativos móveis solicitados antes de persistir
        List<Ativo> ativosMoveis = new ArrayList<>();
        if (req.ativosMoveisIds() != null && !req.ativosMoveisIds().isEmpty()) {
            for (Long ativoId : new LinkedHashSet<>(req.ativosMoveisIds())) {
                Ativo a = ativoRepository.findById(ativoId)
                        .orElseThrow(() -> new ResourceNotFoundException("Ativo móvel não encontrado: ID " + ativoId));
                if (!a.isAtivo() || a.getTipoMobilidade() != TipoMobilidade.MOVEL || a.getEstado() != EstadoAtivo.OPERACIONAL) {
                    throw new BusinessException("ATIVO_MOVEL_INDISPONIVEL", "O ativo " + a.getNome() + " não está disponível para reserva.");
                }
                if (reservaAtivoMovelRepository.existeConflitoAtivoMovel(ativoId, req.inicio(), req.fim())) {
                    throw new ConflictException("ATIVO_MOVEL_CONFLITO", "O equipamento " + a.getNome() + " já está reservado nesse horário.");
                }
                ativosMoveis.add(a);
            }
        }

        // Resolução de aprovação hierárquica respeitando Modo Férias
        StatusReserva statusInicial = StatusReserva.CONFIRMADO;
        Usuario aprovadorEfetivo = null;
        if (espaco.isExigeAprovacao() && espaco.getTipoAprovacao() != TipoAprovacaoEspaco.LIVRE) {
            statusInicial = StatusReserva.PENDENTE_APROVACAO;
            aprovadorEfetivo = resolverAprovadorParaEspaco(espaco, solicitante);
        }

        Long seq = reservaRepository.nextCodigoSequence();
        Reserva r = new Reserva();
        r.setCodigo(String.format("RES-%04d", seq));
        r.setSerieRecorrenciaId(serieRecorrenciaId);
        r.setEspaco(espaco);
        r.setSolicitante(solicitante);
        r.setAprovadorDesignado(aprovadorEfetivo);
        r.setTitulo(req.titulo().trim());
        r.setDescricao(req.descricao());
        r.setQtdParticipantes(req.qtdParticipantes());
        r.setInicio(req.inicio());
        r.setFim(req.fim());
        r.setStatus(statusInicial);

        Reserva salva = reservaRepository.saveAndFlush(r);

        // Acopla equipamentos móveis
        for (Ativo ativoMovel : ativosMoveis) {
            ReservaAtivoMovel ram = new ReservaAtivoMovel();
            ram.setReserva(salva);
            ram.setAtivo(ativoMovel);
            ram.setInicio(req.inicio());
            ram.setFim(req.fim());
            ram.setAtivoReserva(true);
            reservaAtivoMovelRepository.saveAndFlush(ram);
        }

        // Acopla serviços de apoio (e já gera sub-chamados se nasceu CONFIRMADO)
        if (req.servicosApoio() != null) {
            for (ServicoApoioInput s : req.servicosApoio()) {
                Setor setorResp = setorRepository.findById(s.setorResponsavelId())
                        .orElseThrow(() -> new ResourceNotFoundException("Setor responsável não encontrado: ID " + s.setorResponsavelId()));
                ReservaServicoApoio rsa = new ReservaServicoApoio();
                rsa.setReserva(salva);
                rsa.setTipoServico(s.tipoServico().trim().toUpperCase());
                rsa.setSetorResponsavel(setorResp);
                rsa.setObservacoes(s.observacoes());
                servicoApoioRepository.save(rsa);
            }
            if (statusInicial == StatusReserva.CONFIRMADO) {
                gerarSubChamadosApoio(salva);
            }
        }

        // Pré-cadastra visitantes informados na reserva
        if (req.visitantes() != null) {
            for (VisitanteCreateRequest vReq : req.visitantes()) {
                ReservaVisitante v = new ReservaVisitante();
                v.setReserva(salva);
                v.setNomeCompleto(vReq.nomeCompleto().trim());
                v.setDocumento(vReq.documento().trim());
                v.setEmpresa(vReq.empresa());
                v.setEmail(vReq.email());
                v.setStatus(StatusVisitante.PRE_CADASTRADO);
                visitanteRepository.save(v);
            }
        }

        if (statusInicial == StatusReserva.PENDENTE_APROVACAO && aprovadorEfetivo != null) {
            wsNotificationService.notificarUsuario(
                    aprovadorEfetivo.getLogin(),
                    TipoEventoWs.RESERVA_PENDENTE,
                    "Aprovação Pendente: " + salva.getCodigo(),
                    solicitante.getNome() + " solicitou " + espaco.getNome() + " — '" + salva.getTitulo() + "'.",
                    salva.getId(),
                    Map.of("reservaId", salva.getId(), "codigo", salva.getCodigo())
            );
        }

        broadcastMapa(espaco, statusInicial.name());
        return toResponse(salva);
    }

    private Usuario resolverAprovadorParaEspaco(Espaco espaco, Usuario solicitante) {
        Long originalId = switch (espaco.getTipoAprovacao()) {
            case GESTOR_SOLICITANTE -> solicitante.getGestor() != null ? solicitante.getGestor().getId() : null;
            case SETOR_RESPONSAVEL -> espaco.getSetorAprovador() != null
                    ? reservaRepository.findPrimeiroAprovadorDoSetor(espaco.getSetorAprovador().getId()).orElse(null)
                    : null;
            case CARGO_ESPECIFICO -> espaco.getCargoAprovador() != null
                    ? reservaRepository.findPrimeiroUsuarioDoCargo(espaco.getCargoAprovador().getId()).orElse(null)
                    : null;
            case LIVRE -> null;
        };

        if (originalId == null) {
            originalId = usuarioRepository.findDetailedByLoginIgnoreCase("admin")
                    .map(Usuario::getId)
                    .orElse(null);
        }
        return originalId != null ? usuarioService.resolverAprovadorEfetivo(originalId) : null;
    }

    private void gerarSubChamadosApoio(Reserva r) {
        List<ReservaServicoApoio> servicos = servicoApoioRepository.findByReservaIdOrderByIdAsc(r.getId());
        for (ReservaServicoApoio s : servicos) {
            if (s.getChamadoGerado() != null) {
                continue;
            }
            Chamado sub = chamadoService.abrirAutomatico(
                    TipoChamado.REQUISICAO,
                    "[APOIO RESERVA " + r.getCodigo() + "] " + s.getTipoServico() + " — " + r.getEspaco().getNome(),
                    "Serviço de apoio solicitado para a reserva '" + r.getTitulo() + "' (" + r.getInicio() + " até " + r.getFim() + ").\n"
                            + "Observações: " + (s.getObservacoes() != null ? s.getObservacoes() : "Nenhuma"),
                    PrioridadeChamado.MEDIA,
                    s.getSetorResponsavel().getId(),
                    r.getEspaco().getId(),
                    null,
                    false,
                    OrigemChamado.APOIO_RESERVA,
                    r.getSolicitante().getId()
            );
            s.setChamadoGerado(sub);
            servicoApoioRepository.save(s);
        }
    }

    private String verificarMotivoConflito(Espaco espaco, Instant inicio, Instant fim, List<Long> ativosMoveisIds) {
        if (espaco.isInterditado()) {
            return "Espaço interditado: " + espaco.getMotivoInterdicao();
        }
        if (reservaRepository.existeConflitoNoIntervalo(espaco.getId(), inicio, fim, STATUS_ATIVOS)) {
            return "Espaço já ocupado ou pendente de aprovação neste horário.";
        }
        if (ativosMoveisIds != null) {
            for (Long ativoId : ativosMoveisIds) {
                if (reservaAtivoMovelRepository.existeConflitoAtivoMovel(ativoId, inicio, fim)) {
                    return "Equipamento móvel ID " + ativoId + " indisponível neste horário.";
                }
            }
        }
        return null;
    }

    private void broadcastMapa(Espaco espaco, String status) {
        wsNotificationService.broadcastGlobal(
                TipoEventoWs.SALA_STATUS_ALTERADO,
                "Agenda Atualizada",
                "Status do espaço " + espaco.getNome() + " atualizado (" + status + ").",
                espaco.getId(),
                Map.of("espacoId", espaco.getId(), "status", status)
        );
    }

    private Reserva buscarEntidade(Long id) {
        return reservaRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva não encontrada: ID " + id));
    }

    private ReservaResponse toResponse(Reserva r) {
        List<Long> moveisIds = reservaAtivoMovelRepository.findByReservaIdAndAtivoReservaTrue(r.getId()).stream()
                .map(ram -> ram.getAtivo().getId())
                .toList();

        List<ServicoApoioResponse> apoios = servicoApoioRepository.findByReservaIdOrderByIdAsc(r.getId()).stream()
                .map(s -> new ServicoApoioResponse(
                        s.getId(),
                        s.getTipoServico(),
                        s.getSetorResponsavel().getId(),
                        s.getSetorResponsavel().getSigla(),
                        s.getObservacoes(),
                        s.getChamadoGerado() != null ? s.getChamadoGerado().getId() : null,
                        s.getChamadoGerado() != null ? s.getChamadoGerado().getCodigo() : null
                ))
                .toList();

        List<VisitanteResponse> visitantes = visitanteRepository.findByReservaIdOrderByNomeCompletoAsc(r.getId()).stream()
                .map(waitlistVisitanteService::toVisitanteResponse)
                .toList();

        return new ReservaResponse(
                r.getId(),
                r.getCodigo(),
                r.getSerieRecorrenciaId(),
                r.getEspaco().getId(),
                r.getEspaco().getCodigo(),
                r.getEspaco().getNome(),
                r.getSolicitante().getId(),
                r.getSolicitante().getNome(),
                r.getAprovadorDesignado() != null ? r.getAprovadorDesignado().getId() : null,
                r.getAprovadorDesignado() != null ? r.getAprovadorDesignado().getNome() : null,
                r.getAprovadoPor() != null ? r.getAprovadoPor().getId() : null,
                r.getAprovadoPor() != null ? r.getAprovadoPor().getNome() : null,
                r.getTitulo(),
                r.getDescricao(),
                r.getQtdParticipantes(),
                r.getInicio(),
                r.getFim(),
                r.getStatus(),
                r.getJustificativaDecisao(),
                r.getCheckinEm(),
                r.getCheckoutEm(),
                r.getDecididoEm(),
                moveisIds,
                apoios,
                visitantes,
                r.getCriadoEm()
        );
    }

    private VistoriaResponse toVistoriaResponse(ReservaVistoria v) {
        JsonNode node = v.getItensJson();
        List<VistoriaItemInput> itens = (node != null && !node.isNull())
                ? objectMapper.convertValue(node, new TypeReference<>() {})
                : List.of();
        return new VistoriaResponse(
                v.getId(),
                v.getReserva().getId(),
                v.getMomento(),
                v.getRealizadoPor().getId(),
                v.getRealizadoPor().getNome(),
                itens,
                v.isPossuiAvaria(),
                v.getChamadoGerado() != null ? v.getChamadoGerado().getId() : null,
                v.getChamadoGerado() != null ? v.getChamadoGerado().getCodigo() : null,
                v.getCriadoEm()
        );
    }
}