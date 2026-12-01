package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.*;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.*;
import br.com.nexuscorp.server.security.NexusUserDetails;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.CommonContracts.PageResponse;
import br.com.nexuscorp.shared.dto.ItsmContracts.*;
import br.com.nexuscorp.shared.enums.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ChamadoService {

    private static final List<StatusChamado> STATUS_FINALIZADOS =
            List.of(StatusChamado.RESOLVIDO, StatusChamado.ENCERRADO, StatusChamado.CANCELADO);

    private final ChamadoRepository chamadoRepository;
    private final ChamadoInteracaoRepository interacaoRepository;
    private final ChamadoAnexoRepository anexoRepository;
    private final SlaPoliticaRepository slaPoliticaRepository;
    private final UsuarioRepository usuarioRepository;
    private final SetorRepository setorRepository;
    private final EspacoRepository espacoRepository;
    private final AtivoRepository ativoRepository;
    private final StorageService storageService;
    private final WsNotificationService wsNotificationService;
    private final ObjectMapper objectMapper;

    public ChamadoService(
            ChamadoRepository chamadoRepository,
            ChamadoInteracaoRepository interacaoRepository,
            ChamadoAnexoRepository anexoRepository,
            SlaPoliticaRepository slaPoliticaRepository,
            UsuarioRepository usuarioRepository,
            SetorRepository setorRepository,
            EspacoRepository espacoRepository,
            AtivoRepository ativoRepository,
            StorageService storageService,
            WsNotificationService wsNotificationService,
            ObjectMapper objectMapper
    ) {
        this.chamadoRepository = chamadoRepository;
        this.interacaoRepository = interacaoRepository;
        this.anexoRepository = anexoRepository;
        this.slaPoliticaRepository = slaPoliticaRepository;
        this.usuarioRepository = usuarioRepository;
        this.setorRepository = setorRepository;
        this.espacoRepository = espacoRepository;
        this.ativoRepository = ativoRepository;
        this.storageService = storageService;
        this.wsNotificationService = wsNotificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<ChamadoResumoResponse> pesquisarFila(
            String fila, String busca, Long setorId, StatusChamado status, boolean somenteAbertos, Pageable pageable
    ) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        String filtroTexto = (busca != null && !busca.isBlank()) ? busca.trim() : null;
        String filaNorm = fila != null ? fila.trim().toUpperCase() : "TODOS";

        Long filtroSetor = setorId;
        Long filtroResponsavel = null;
        Long filtroSolicitante = null;
        boolean semResponsavel = false;
        boolean somenteUrgentes = false;

        switch (filaNorm) {
            case "SEM_RESPONSAVEL" -> {
                semResponsavel = true;
                if (!current.hasPermission("CHAMADO_TRATAR_GLOBAL") && filtroSetor == null) {
                    filtroSetor = current.getSetorId();
                }
            }
            case "MEUS_ATENDIMENTOS" -> filtroResponsavel = current.getId();
            case "MEU_SETOR" -> filtroSetor = current.getSetorId();
            case "URGENTES" -> {
                somenteUrgentes = true;
                if (!current.hasPermission("CHAMADO_TRATAR_GLOBAL") && filtroSetor == null) {
                    filtroSetor = current.getSetorId();
                }
            }
            case "MEUS_CHAMADOS" -> filtroSolicitante = current.getId();
            default -> {
                // Se usuário comum sem permissão de tratamento, vê apenas os próprios chamados
                if (!current.hasPermission("CHAMADO_TRATAR") && !current.hasPermission("CHAMADO_TRATAR_GLOBAL")) {
                    filtroSolicitante = current.getId();
                }
            }
        }

        Page<Chamado> page = chamadoRepository.pesquisarFila(
                filtroTexto, filtroSetor, filtroResponsavel, filtroSolicitante,
                semResponsavel, somenteUrgentes, status, somenteAbertos, pageable
        );

        List<ChamadoResumoResponse> content = page.getContent().stream()
                .map(this::toResumo)
                .toList();
        return new PageResponse<>(
                content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast()
        );
    }

    @Transactional(readOnly = true)
    public ChamadoDetalheResponse buscarDetalhe(Long id) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado c = buscarEntidade(id);

        boolean podeVerInternas = current.hasPermission("CHAMADO_NOTA_INTERNA");
        List<ChamadoInteracaoResponse> interacoes = interacaoRepository.findByChamadoIdOrderByCriadoEmAsc(id).stream()
                .filter(i -> podeVerInternas || i.getTipo() != TipoInteracaoChamado.NOTA_INTERNA)
                .map(this::toInteracaoResponse)
                .toList();

        List<ChamadoAnexoResponse> anexos = anexoRepository.findByChamadoIdOrderByCriadoEmAsc(id).stream()
                .map(this::toAnexoResponse)
                .toList();

        return toDetalhe(c, interacoes, anexos);
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "Chamado")
    public ChamadoDetalheResponse criar(ChamadoCreateRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Usuario solicitante = usuarioRepository.findById(current.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Solicitante não encontrado."));

        Chamado salvo = criarInterno(
                req.tipo(), req.titulo(), req.descricao(), req.prioridade(),
                req.setorDestinoId(), req.espacoId(), req.ativoId(),
                req.interditarEspaco(), OrigemChamado.MANUAL, solicitante, req.diagnosticoPc()
        );

        return buscarDetalhe(salvo.getId());
    }

    @Transactional
    public Chamado abrirAutomatico(
            TipoChamado tipo,
            String titulo,
            String descricao,
            PrioridadeChamado prioridade,
            Long setorDestinoId,
            Long espacoId,
            Long ativoId,
            boolean interditarEspaco,
            OrigemChamado origem,
            Long solicitanteIdOpcional
    ) {
        Usuario solicitante = solicitanteIdOpcional != null
                ? usuarioRepository.findById(solicitanteIdOpcional).orElseGet(this::obterUsuarioSistema)
                : obterUsuarioSistema();

        return criarInterno(
                tipo, titulo, descricao, prioridade,
                setorDestinoId, espacoId, ativoId,
                interditarEspaco, origem, solicitante, null
        );
    }

    @Transactional
    @Auditable(acao = "ASSUMIR", entidade = "Chamado")
    public ChamadoDetalheResponse assumir(Long id) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado c = buscarEntidade(id);
        validarTravaSetorial(c, current);
        if (c.getStatus() == StatusChamado.ENCERRADO || c.getStatus() == StatusChamado.CANCELADO) {
            throw new BusinessException("CHAMADO_FINALIZADO", "Não é possível assumir um chamado encerrado ou cancelado.");
        }

        AuditContext.capturarEstadoAnterior(id, toResumo(c));
        Usuario tecnico = usuarioRepository.findById(current.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Técnico não encontrado."));

        c.setResponsavel(tecnico);
        if (c.getStatus() == StatusChamado.ABERTO) {
            c.setStatus(StatusChamado.EM_ATENDIMENTO);
        }
        if (c.getPrimeiroAtendimentoEm() == null) {
            c.setPrimeiroAtendimentoEm(Instant.now());
        }
        chamadoRepository.save(c);

        registrarSistema(c, tecnico, "Chamado assumido por " + tecnico.getNome() + ".");
        notificarAtualizacaoChamado(c, "Chamado " + c.getCodigo() + " em atendimento por " + tecnico.getNome());
        return buscarDetalhe(id);
    }

    @Transactional
    @Auditable(acao = "ALTERAR_STATUS", entidade = "Chamado")
    public ChamadoDetalheResponse alterarStatus(Long id, ChamadoStatusRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado c = buscarEntidade(id);
        validarTravaSetorial(c, current);

        StatusChamado anterior = c.getStatus();
        StatusChamado novo = req.status();
        if (anterior == novo) {
            return buscarDetalhe(id);
        }
        if (anterior == StatusChamado.ENCERRADO || anterior == StatusChamado.CANCELADO) {
            throw new BusinessException("STATUS_IMUTAVEL", "Chamado já finalizado não pode mudar de status.");
        }

        AuditContext.capturarEstadoAnterior(id, toResumo(c));
        Instant agora = Instant.now();

        // Pausa ou retomada do relógio de SLA
        if (novo == StatusChamado.AGUARDANDO_SOLICITANTE && c.getSlaPausadoEm() == null) {
            c.setSlaPausadoEm(agora);
        } else if (anterior == StatusChamado.AGUARDANDO_SOLICITANTE && c.getSlaPausadoEm() != null) {
            retomarSla(c, agora);
        }

        if (novo == StatusChamado.EM_ATENDIMENTO && c.getPrimeiroAtendimentoEm() == null) {
            c.setPrimeiroAtendimentoEm(agora);
        }

        if (novo == StatusChamado.RESOLVIDO) {
            c.setResolvidoEm(agora);
        } else if (novo == StatusChamado.ENCERRADO) {
            if (c.getResolvidoEm() == null) {
                c.setResolvidoEm(agora);
            }
            c.setEncerradoEm(agora);
        }

        c.setStatus(novo);
        chamadoRepository.save(c);

        if (STATUS_FINALIZADOS.contains(novo)) {
            liberarInterdicaoSeNecessario(c);
        }

        Usuario autor = usuarioRepository.findById(current.getId()).orElse(null);
        String msg = "Status alterado de " + anterior + " para " + novo
                + (req.observacao() != null && !req.observacao().isBlank() ? ". Obs.: " + req.observacao().trim() : ".");
        registrarSistema(c, autor, msg);
        notificarAtualizacaoChamado(c, "Chamado " + c.getCodigo() + ": " + msg);
        return buscarDetalhe(id);
    }

    @Transactional
    @Auditable(acao = "TRANSFERIR_SETOR", entidade = "Chamado")
    public ChamadoDetalheResponse transferirSetor(Long id, ChamadoTransferirRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado c = buscarEntidade(id);
        validarTravaSetorial(c, current);

        Setor novoSetor = setorRepository.findById(req.novoSetorId())
                .orElseThrow(() -> new ResourceNotFoundException("Setor de destino não encontrado: ID " + req.novoSetorId()));
        if (c.getSetorDestino().getId().equals(novoSetor.getId())) {
            throw new BusinessException("MESMO_SETOR", "O chamado já pertence ao setor selecionado.");
        }

        AuditContext.capturarEstadoAnterior(id, toResumo(c));
        String setorAnteriorSigla = c.getSetorDestino().getSigla();
        c.setSetorDestino(novoSetor);
        c.setResponsavel(null);
        if (c.getStatus() == StatusChamado.EM_ATENDIMENTO) {
            c.setStatus(StatusChamado.ABERTO);
        }
        chamadoRepository.save(c);

        Usuario autor = usuarioRepository.findById(current.getId()).orElse(null);
        ChamadoInteracao interacao = new ChamadoInteracao();
        interacao.setChamado(c);
        interacao.setAutor(autor);
        interacao.setTipo(TipoInteracaoChamado.TRANSFERENCIA_SETOR);
        interacao.setConteudo("Transferido de [" + setorAnteriorSigla + "] para [" + novoSetor.getSigla() + "]. Motivo: " + req.motivo().trim());
        interacaoRepository.save(interacao);

        notificarAtualizacaoChamado(c, "Chamado " + c.getCodigo() + " transferido para " + novoSetor.getNome());
        return buscarDetalhe(id);
    }

    @Transactional
    public ChamadoInteracaoResponse adicionarInteracao(Long id, ChamadoInteracaoRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado c = buscarEntidade(id);

        if (req.tipo() == TipoInteracaoChamado.NOTA_INTERNA && !current.hasPermission("CHAMADO_NOTA_INTERNA")) {
            throw new AccessDeniedException("Sem permissão para registrar notas internas.");
        }
        if (req.tipo() == TipoInteracaoChamado.SISTEMA || req.tipo() == TipoInteracaoChamado.TRANSFERENCIA_SETOR) {
            throw new BusinessException("TIPO_INTERACAO_RESERVADO", "Este tipo de interação é exclusivo do sistema.");
        }

        Usuario autor = usuarioRepository.findById(current.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        // Se o solicitante responder enquanto o SLA estiver pausado, retoma automaticamente
        if (req.tipo() == TipoInteracaoChamado.COMENTARIO_PUBLICO
                && c.getStatus() == StatusChamado.AGUARDANDO_SOLICITANTE
                && c.getSolicitante().getId().equals(current.getId())) {
            retomarSla(c, Instant.now());
            c.setStatus(StatusChamado.EM_ATENDIMENTO);
            chamadoRepository.save(c);
            registrarSistema(c, null, "Solicitante respondeu: relógio de SLA retomado automaticamente.");
        }

        ChamadoInteracao interacao = new ChamadoInteracao();
        interacao.setChamado(c);
        interacao.setAutor(autor);
        interacao.setTipo(req.tipo());
        interacao.setConteudo(req.conteudo().trim());
        ChamadoInteracao salva = interacaoRepository.save(interacao);

        if (req.tipo() == TipoInteracaoChamado.COMENTARIO_PUBLICO) {
            notificarAtualizacaoChamado(c, "Nova mensagem no chamado " + c.getCodigo() + " por " + autor.getNome());
        }
        return toInteracaoResponse(salva);
    }

    @Transactional
    public ChamadoAnexoResponse adicionarAnexo(Long chamadoId, MultipartFile file) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado c = buscarEntidade(chamadoId);
        Usuario autor = usuarioRepository.findById(current.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        String caminhoRelativo = storageService.salvarAnexoChamado(chamadoId, file);
        ChamadoAnexo anexo = new ChamadoAnexo();
        anexo.setChamado(c);
        anexo.setNomeOriginal(file.getOriginalFilename() != null ? file.getOriginalFilename() : "anexo");
        anexo.setCaminhoStorage(caminhoRelativo);
        anexo.setContentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
        anexo.setTamanhoBytes(file.getSize());
        anexo.setEnviadoPor(autor);

        ChamadoAnexo salvo = anexoRepository.save(anexo);
        registrarSistema(c, autor, "Anexo enviado: " + salvo.getNomeOriginal());
        return toAnexoResponse(salvo);
    }

    @Transactional(readOnly = true)
    public AnexoDownload baixarAnexo(Long chamadoId, Long anexoId) {
        ChamadoAnexo anexo = anexoRepository.findById(anexoId)
                .orElseThrow(() -> new ResourceNotFoundException("Anexo não encontrado: ID " + anexoId));
        if (!anexo.getChamado().getId().equals(chamadoId)) {
            throw new ResourceNotFoundException("Anexo não pertence ao chamado informado.");
        }
        Resource resource = storageService.carregarAnexo(anexo.getCaminhoStorage());
        return new AnexoDownload(anexo.getNomeOriginal(), anexo.getContentType(), resource);
    }

    @Transactional
    @Auditable(acao = "AVALIAR_ENCERRAR", entidade = "Chamado")
    public ChamadoDetalheResponse avaliarEEncerrar(Long id, ChamadoCsatRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado c = buscarEntidade(id);
        if (!c.getSolicitante().getId().equals(current.getId()) && !current.hasPermission("CHAMADO_TRATAR_GLOBAL")) {
            throw new AccessDeniedException("Apenas o solicitante pode confirmar e avaliar o encerramento.");
        }
        if (c.getStatus() != StatusChamado.RESOLVIDO) {
            throw new BusinessException("CHAMADO_NAO_RESOLVIDO", "O chamado precisa estar com status RESOLVIDO para receber avaliação CSAT.");
        }

        AuditContext.capturarEstadoAnterior(id, toResumo(c));
        c.setCsatNota(req.nota().shortValue());
        c.setCsatComentario(req.comentario());
        c.setStatus(StatusChamado.ENCERRADO);
        c.setEncerradoEm(Instant.now());
        chamadoRepository.save(c);

        registrarSistema(c, c.getSolicitante(), "Encerramento confirmado pelo solicitante com avaliação CSAT: " + req.nota() + "/5.");
        return buscarDetalhe(id);
    }

    @Transactional
    @Auditable(acao = "REABRIR", entidade = "Chamado")
    public ChamadoDetalheResponse reabrir(Long id, ChamadoReabrirRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado c = buscarEntidade(id);
        if (!c.getSolicitante().getId().equals(current.getId()) && !current.hasPermission("CHAMADO_TRATAR_GLOBAL")) {
            throw new AccessDeniedException("Apenas o solicitante ou administrador pode reabrir o chamado.");
        }
        if (c.getStatus() != StatusChamado.RESOLVIDO) {
            throw new BusinessException("REABERTURA_NAO_PERMITIDA", "Apenas chamados em status RESOLVIDO (dentro da janela de 48h) podem ser reabertos.");
        }

        AuditContext.capturarEstadoAnterior(id, toResumo(c));
        c.setStatus(StatusChamado.EM_ATENDIMENTO);
        c.setResolvidoEm(null);
        chamadoRepository.save(c);

        if (c.isInterditarEspaco() && c.getEspaco() != null) {
            aplicarInterdicaoEspaco(c);
        }

        Usuario autor = usuarioRepository.findById(current.getId()).orElse(null);
        registrarSistema(c, autor, "Chamado reaberto. Motivo: " + req.motivo().trim());
        notificarAtualizacaoChamado(c, "Chamado " + c.getCodigo() + " foi reaberto pelo solicitante.");
        return buscarDetalhe(id);
    }

    public void validarTravaSetorialPublica(Chamado c, NexusUserDetails user) {
        validarTravaSetorial(c, user);
    }

    public void registrarInteracaoSistemaPublica(Chamado c, Usuario autor, String mensagem) {
        registrarSistema(c, autor, mensagem);
    }

    private Chamado criarInterno(
            TipoChamado tipo, String titulo, String descricao, PrioridadeChamado prioridade,
            Long setorDestinoId, Long espacoId, Long ativoId, boolean interditarEspaco,
            OrigemChamado origem, Usuario solicitante, Map<String, Object> diagnosticoPc
    ) {
        Setor setorDestino = setorRepository.findById(setorDestinoId)
                .orElseThrow(() -> new ResourceNotFoundException("Setor de destino não encontrado: ID " + setorDestinoId));

        Espaco espaco = espacoId != null
                ? espacoRepository.findById(espacoId)
                        .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + espacoId))
                : null;

        Ativo ativo = ativoId != null
                ? ativoRepository.findById(ativoId)
                        .orElseThrow(() -> new ResourceNotFoundException("Ativo não encontrado: ID " + ativoId))
                : null;

        if (interditarEspaco && espaco == null) {
            throw new BusinessException("ESPACO_OBRIGATORIO_INTERDICAO", "Para interditar um espaço é obrigatório selecionar a sala vinculada.");
        }

        SlaPolitica sla = slaPoliticaRepository.findByPrioridade(prioridade).orElse(null);
        int minInicio = sla != null ? sla.getTempoInicioMinutos() : 120;
        int minResolucao = sla != null ? sla.getTempoResolucaoMinutos() : 1440;

        Instant agora = Instant.now();
        Long seq = chamadoRepository.nextCodigoSequence();
        String codigo = String.format("PROC-%04d", seq);

        Chamado c = new Chamado();
        c.setCodigo(codigo);
        c.setTipo(tipo);
        c.setTitulo(titulo.trim());
        c.setDescricao(descricao.trim());
        c.setPrioridade(prioridade);
        c.setStatus(StatusChamado.ABERTO);
        c.setSolicitante(solicitante);
        c.setSetorDestino(setorDestino);
        c.setEspaco(espaco);
        c.setAtivo(ativo);
        c.setInterditarEspaco(interditarEspaco);
        c.setOrigem(origem);
        if (diagnosticoPc != null && !diagnosticoPc.isEmpty()) {
            c.setDiagnosticoPcJson(objectMapper.valueToTree(diagnosticoPc));
        }
        c.setSlaInicioLimite(agora.plus(Duration.ofMinutes(minInicio)));
        c.setSlaResolucaoLimite(agora.plus(Duration.ofMinutes(minResolucao)));

        Chamado salvo = chamadoRepository.save(c);

        if (ativo != null && tipo == TipoChamado.INCIDENTE) {
            ativo.setTotalIncidentes(ativo.getTotalIncidentes() + 1);
            ativoRepository.save(ativo);
        }

        registrarSistema(salvo, solicitante, "Chamado " + codigo + " aberto [" + origem.name() + "] para o setor " + setorDestino.getSigla() + ".");

        if (interditarEspaco && espaco != null) {
            aplicarInterdicaoEspaco(salvo);
        }

        wsNotificationService.broadcastGlobal(
                TipoEventoWs.CHAMADO_ATUALIZADO,
                "Novo Chamado " + codigo,
                titulo + " (" + setorDestino.getSigla() + ")",
                salvo.getId(),
                Map.of("codigo", codigo, "setorId", setorDestino.getId(), "prioridade", prioridade.name())
        );

        return salvo;
    }

    private void aplicarInterdicaoEspaco(Chamado c) {
        Espaco espaco = c.getEspaco();
        espaco.setInterditado(true);
        espaco.setMotivoInterdicao("Interditado pelo chamado " + c.getCodigo() + ": " + c.getTitulo());
        espacoRepository.save(espaco);

        wsNotificationService.broadcastGlobal(
                TipoEventoWs.SALA_STATUS_ALTERADO,
                "Espaço Interditado",
                espaco.getNome() + " foi interditado (" + c.getCodigo() + ").",
                espaco.getId(),
                Map.of("cor", "AMARELO", "interditado", true, "chamadoCodigo", c.getCodigo())
        );

        List<String> loginsAfetados = espacoRepository.findLoginsComReservasAfetadas(espaco.getId());
        for (String login : loginsAfetados) {
            wsNotificationService.notificarUsuario(
                    login,
                    TipoEventoWs.SALA_STATUS_ALTERADO,
                    "Reserva afetada por interdição",
                    "A sala " + espaco.getNome() + " foi interditada pelo chamado " + c.getCodigo() + ". Verifique sua agenda.",
                    espaco.getId(),
                    Map.of("espacoId", espaco.getId(), "chamadoCodigo", c.getCodigo())
            );
        }
    }

    private void liberarInterdicaoSeNecessario(Chamado c) {
        if (!c.isInterditarEspaco() || c.getEspaco() == null) {
            return;
        }
        long outrasInterdicoes = chamadoRepository.countByEspacoIdAndInterditarEspacoTrueAndStatusNotIn(
                c.getEspaco().getId(), STATUS_FINALIZADOS
        );
        if (outrasInterdicoes == 0) {
            Espaco espaco = c.getEspaco();
            espaco.setInterditado(false);
            espaco.setMotivoInterdicao(null);
            espacoRepository.save(espaco);

            wsNotificationService.broadcastGlobal(
                    TipoEventoWs.SALA_STATUS_ALTERADO,
                    "Espaço Liberado",
                    espaco.getNome() + " voltou à operação normal após resolução de " + c.getCodigo() + ".",
                    espaco.getId(),
                    Map.of("cor", "VERDE", "interditado", false)
            );
        }
    }

    private void retomarSla(Chamado c, Instant agora) {
        if (c.getSlaPausadoEm() == null) {
            return;
        }
        long segundosPausados = Math.max(0L, Duration.between(c.getSlaPausadoEm(), agora).getSeconds());
        c.setSlaTotalPausadoSegundos(c.getSlaTotalPausadoSegundos() + segundosPausados);
        c.setSlaResolucaoLimite(c.getSlaResolucaoLimite().plusSeconds(segundosPausados));
        c.setSlaPausadoEm(null);
    }

    private void validarTravaSetorial(Chamado c, NexusUserDetails user) {
        if (user.hasPermission("CHAMADO_TRATAR_GLOBAL")) {
            return;
        }
        if (!user.hasPermission("CHAMADO_TRATAR")) {
            throw new AccessDeniedException("Você não possui permissão para tratar chamados.");
        }
        if (!user.getSetorId().equals(c.getSetorDestino().getId())) {
            throw new AccessDeniedException(
                    "Trava setorial ativa: este chamado pertence ao setor " + c.getSetorDestino().getNome() + "."
            );
        }
    }

    private StatusSlaVisual calcularSlaVisual(Chamado c) {
        if (STATUS_FINALIZADOS.contains(c.getStatus())) {
            return StatusSlaVisual.CONCLUIDO;
        }
        if (c.getStatus() == StatusChamado.AGUARDANDO_SOLICITANTE) {
            return StatusSlaVisual.PAUSADO;
        }
        Instant agora = Instant.now();
        if (agora.isAfter(c.getSlaResolucaoLimite())) {
            return StatusSlaVisual.VERMELHO;
        }
        long totalSegundos = Math.max(1L, Duration.between(c.getCriadoEm(), c.getSlaResolucaoLimite()).getSeconds());
        long restanteSegundos = Duration.between(agora, c.getSlaResolucaoLimite()).getSeconds();
        if (restanteSegundos <= totalSegundos * 0.25) {
            return StatusSlaVisual.LARANJA;
        }
        return StatusSlaVisual.VERDE;
    }

    private void registrarSistema(Chamado c, Usuario autor, String conteudo) {
        ChamadoInteracao i = new ChamadoInteracao();
        i.setChamado(c);
        i.setAutor(autor);
        i.setTipo(TipoInteracaoChamado.SISTEMA);
        i.setConteudo(conteudo);
        interacaoRepository.save(i);
    }

    private void notificarAtualizacaoChamado(Chamado c, String mensagem) {
        wsNotificationService.notificarUsuario(
                c.getSolicitante().getLogin(),
                TipoEventoWs.CHAMADO_ATUALIZADO,
                "Atualização no Chamado " + c.getCodigo(),
                mensagem,
                c.getId(),
                Map.of("codigo", c.getCodigo(), "status", c.getStatus().name())
        );
    }

    private Usuario obterUsuarioSistema() {
        return usuarioRepository.findDetailedByLoginIgnoreCase("admin")
                .orElseGet(() -> usuarioRepository.findAll(PageRequest.of(0, 1)).stream().findFirst()
                        .orElseThrow(() -> new IllegalStateException("Nenhum usuário cadastrado para abrir chamado automático.")));
    }

    private Chamado buscarEntidade(Long id) {
        return chamadoRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chamado não encontrado: ID " + id));
    }

    private ChamadoResumoResponse toResumo(Chamado c) {
        return new ChamadoResumoResponse(
                c.getId(),
                c.getCodigo(),
                c.getTipo(),
                c.getTitulo(),
                c.getPrioridade(),
                c.getStatus(),
                c.getOrigem(),
                c.getSolicitante().getId(),
                c.getSolicitante().getNome(),
                c.getResponsavel() != null ? c.getResponsavel().getId() : null,
                c.getResponsavel() != null ? c.getResponsavel().getNome() : null,
                c.getSetorDestino().getId(),
                c.getSetorDestino().getSigla(),
                c.getEspaco() != null ? c.getEspaco().getId() : null,
                c.getEspaco() != null ? c.getEspaco().getNome() : null,
                c.getAtivo() != null ? c.getAtivo().getId() : null,
                c.getAtivo() != null ? c.getAtivo().getNome() : null,
                c.isInterditarEspaco(),
                c.getSlaInicioLimite(),
                c.getSlaResolucaoLimite(),
                calcularSlaVisual(c),
                c.getCriadoEm(),
                c.getAtualizadoEm()
        );
    }

    private ChamadoDetalheResponse toDetalhe(
            Chamado c, List<ChamadoInteracaoResponse> interacoes, List<ChamadoAnexoResponse> anexos
    ) {
        Map<String, Object> diag = null;
        JsonNode node = c.getDiagnosticoPcJson();
        if (node != null && !node.isNull()) {
            diag = objectMapper.convertValue(node, new TypeReference<>() {});
        }
        return new ChamadoDetalheResponse(
                toResumo(c),
                c.getDescricao(),
                diag,
                c.getSlaPausadoEm(),
                c.getSlaTotalPausadoSegundos(),
                c.getPrimeiroAtendimentoEm(),
                c.getResolvidoEm(),
                c.getEncerradoEm(),
                c.getCsatNota() != null ? c.getCsatNota().intValue() : null,
                c.getCsatComentario(),
                interacoes,
                anexos
        );
    }

    private ChamadoInteracaoResponse toInteracaoResponse(ChamadoInteracao i) {
        return new ChamadoInteracaoResponse(
                i.getId(),
                i.getAutor() != null ? i.getAutor().getId() : null,
                i.getAutor() != null ? i.getAutor().getNome() : "Sistema",
                i.getTipo(),
                i.getConteudo(),
                i.getCriadoEm()
        );
    }

    private ChamadoAnexoResponse toAnexoResponse(ChamadoAnexo a) {
        return new ChamadoAnexoResponse(
                a.getId(),
                a.getNomeOriginal(),
                a.getContentType(),
                a.getTamanhoBytes(),
                a.getEnviadoPor().getId(),
                a.getEnviadoPor().getNome(),
                a.getCriadoEm()
        );
    }

    public record AnexoDownload(String nomeOriginal, String contentType, Resource resource) {
    }
}