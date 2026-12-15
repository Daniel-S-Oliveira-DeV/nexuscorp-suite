package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.*;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ConflictException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.*;
import br.com.nexuscorp.shared.dto.IwmsContracts.*;
import br.com.nexuscorp.shared.enums.*;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EspacoPlantaService {

    private static final List<StatusReserva> STATUS_RESERVA_ATIVOS =
            List.of(StatusReserva.PENDENTE_APROVACAO, StatusReserva.CONFIRMADO, StatusReserva.EM_USO);

    private final PlantaBaixaRepository plantaRepository;
    private final EspacoRepository espacoRepository;
    private final SetorRepository setorRepository;
    private final CargoRepository cargoRepository;
    private final ReservaRepository reservaRepository;
    private final AtivoRepository ativoRepository;
    private final ReservaAtivoMovelRepository reservaAtivoMovelRepository;
    private final EmprestimoAtivoRepository emprestimoRepository;
    private final StorageService storageService;
    private final QrCodePdfService qrCodePdfService;
    private final WsNotificationService wsNotificationService;

    public EspacoPlantaService(
            PlantaBaixaRepository plantaRepository,
            EspacoRepository espacoRepository,
            SetorRepository setorRepository,
            CargoRepository cargoRepository,
            ReservaRepository reservaRepository,
            AtivoRepository ativoRepository,
            ReservaAtivoMovelRepository reservaAtivoMovelRepository,
            EmprestimoAtivoRepository emprestimoRepository,
            StorageService storageService,
            QrCodePdfService qrCodePdfService,
            WsNotificationService wsNotificationService
    ) {
        this.plantaRepository = plantaRepository;
        this.espacoRepository = espacoRepository;
        this.setorRepository = setorRepository;
        this.cargoRepository = cargoRepository;
        this.reservaRepository = reservaRepository;
        this.ativoRepository = ativoRepository;
        this.reservaAtivoMovelRepository = reservaAtivoMovelRepository;
        this.emprestimoRepository = emprestimoRepository;
        this.storageService = storageService;
        this.qrCodePdfService = qrCodePdfService;
        this.wsNotificationService = wsNotificationService;
    }

    // =========================================================================
    // PLANTAS BAIXAS
    // =========================================================================

    @Transactional(readOnly = true)
    public List<PlantaBaixaResponse> listarPlantas() {
        return plantaRepository.findAllByAtivoTrueOrderByBlocoAscAndarAscNomeAsc().stream()
                .map(this::toPlantaResponse)
                .toList();
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "PlantaBaixa")
    public PlantaBaixaResponse criarPlanta(PlantaBaixaRequest req) {
        PlantaBaixa p = new PlantaBaixa();
        p.setNome(req.nome().trim());
        p.setBloco(req.bloco().trim());
        p.setAndar(req.andar().trim());
        p.setLarguraPx(req.larguraPx() != null ? req.larguraPx() : 1200);
        p.setAlturaPx(req.alturaPx() != null ? req.alturaPx() : 800);
        p.setAtivo(true);
        return toPlantaResponse(plantaRepository.save(p));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "PlantaBaixa")
    public PlantaBaixaResponse atualizarPlanta(Long id, PlantaBaixaRequest req) {
        PlantaBaixa p = plantaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Planta baixa não encontrada: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toPlantaResponse(p));
        p.setNome(req.nome().trim());
        p.setBloco(req.bloco().trim());
        p.setAndar(req.andar().trim());
        if (req.larguraPx() != null) p.setLarguraPx(req.larguraPx());
        if (req.alturaPx() != null) p.setAlturaPx(req.alturaPx());
        return toPlantaResponse(plantaRepository.save(p));
    }

    @Transactional
    @Auditable(acao = "UPLOAD_IMAGEM_PLANTA", entidade = "PlantaBaixa")
    public PlantaBaixaResponse uploadImagemPlanta(Long plantaId, MultipartFile file) {
        PlantaBaixa p = plantaRepository.findById(plantaId)
                .orElseThrow(() -> new ResourceNotFoundException("Planta baixa não encontrada: ID " + plantaId));
        AuditContext.capturarEstadoAnterior(plantaId, toPlantaResponse(p));
        String caminho = storageService.salvarImagemPlanta(plantaId, file);
        p.setImagemPath(caminho);
        return toPlantaResponse(plantaRepository.save(p));
    }

    @Transactional(readOnly = true)
    public Resource carregarImagemPlanta(Long plantaId) {
        PlantaBaixa p = plantaRepository.findById(plantaId)
                .orElseThrow(() -> new ResourceNotFoundException("Planta baixa não encontrada: ID " + plantaId));
        if (p.getImagemPath() == null || p.getImagemPath().isBlank()) {
            throw new ResourceNotFoundException("Esta planta baixa ainda não possui imagem cadastrada.");
        }
        return storageService.carregarPlanta(p.getImagemPath());
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "PlantaBaixa")
    public void desativarPlanta(Long id) {
        PlantaBaixa p = plantaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Planta baixa não encontrada: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toPlantaResponse(p));
        p.setAtivo(false);
        plantaRepository.save(p);
    }

    // =========================================================================
    // ESPAÇOS & ETIQUETA QR CODE
    // =========================================================================

    @Transactional(readOnly = true)
    public List<EspacoResponse> listarEspacos(Long plantaId) {
        List<Espaco> lista = plantaId != null
                ? espacoRepository.findAllByPlantaIdAndAtivoTrueOrderByNomeAsc(plantaId)
                : espacoRepository.findAllByAtivoTrueOrderByNomeAsc();
        return lista.stream().map(this::toEspacoResponse).toList();
    }

    @Transactional(readOnly = true)
    public EspacoResponse buscarEspaco(Long id) {
        Espaco e = espacoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + id));
        return toEspacoResponse(e);
    }

    @Transactional(readOnly = true)
    public EspacoResponse buscarEspacoPorQr(String codigoLido) {
        String bruto = codigoLido.trim();
        final String limpo = bruto.startsWith("SALA:")
                ? bruto.substring("SALA:".length()).trim()
                : bruto;
        try {
            UUID uuid = UUID.fromString(limpo);
            Espaco e = espacoRepository.findByCodigoQr(uuid)
                    .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado para o QR Code informado."));
            return toEspacoResponse(e);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("QR_INVALIDO", "Código QR inválido para espaço: " + limpo);
        }
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "Espaco")
    public EspacoResponse criarEspaco(EspacoRequest req) {
        String codigo = req.codigo().trim().toUpperCase();
        if (espacoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictException("ESPACO_CODIGO_DUPLICADO", "Já existe um espaço com o código " + codigo);
        }
        Espaco e = new Espaco();
        aplicarDadosEspaco(e, req, codigo);
        e.setAtivo(true);
        return toEspacoResponse(espacoRepository.save(e));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "Espaco")
    public EspacoResponse atualizarEspaco(Long id, EspacoRequest req) {
        Espaco e = espacoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toEspacoResponse(e));

        String codigo = req.codigo().trim().toUpperCase();
        if (espacoRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ConflictException("ESPACO_CODIGO_DUPLICADO", "Já existe outro espaço com o código " + codigo);
        }
        aplicarDadosEspaco(e, req, codigo);
        return toEspacoResponse(espacoRepository.save(e));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR_POSICAO_MAPA", entidade = "Espaco")
    public EspacoResponse atualizarPosicaoNoMapa(Long id, EspacoPosicaoRequest req) {
        Espaco e = espacoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toEspacoResponse(e));
        e.setPosX(req.posX());
        e.setPosY(req.posY());
        e.setLargura(req.largura());
        e.setAltura(req.altura());
        Espaco salvo = espacoRepository.save(e);

        wsNotificationService.broadcastGlobal(
                TipoEventoWs.SALA_STATUS_ALTERADO,
                "Mapa Atualizado",
                "Layout da sala " + salvo.getNome() + " atualizado.",
                salvo.getId(),
                Map.of("layoutAtualizado", true)
        );
        return toEspacoResponse(salvo);
    }

    @Transactional
    @Auditable(acao = "DESATIVAR", entidade = "Espaco")
    public EspacoResponse desativarEspaco(Long id) {
        Espaco e = espacoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + id));
        AuditContext.capturarEstadoAnterior(id, toEspacoResponse(e));
        e.setAtivo(false);
        return toEspacoResponse(espacoRepository.save(e));
    }

    @Transactional(readOnly = true)
    public byte[] gerarEtiquetaSalaPdf(Long id) {
        Espaco e = espacoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + id));
        String subtitulo = "Capacidade: " + e.getCapacidade() + " pessoas"
                + (e.getPlanta() != null ? " | " + e.getPlanta().getBloco() + " - " + e.getPlanta().getAndar() : "");
        return qrCodePdfService.gerarEtiquetaQrPdf(
                e.getNome(),
                e.getCodigo(),
                subtitulo,
                "SALA:" + e.getCodigoQr()
        );
    }

    // =========================================================================
    // MAPA EM 4 CORES, GRADE MATRICIAL, VISÃO "AGORA" E BUSCA POR REQUISITOS
    // =========================================================================

    @Transactional(readOnly = true)
    public List<EspacoStatusMapaResponse> obterMapaStatusAgora(Long plantaId) {
        Instant agora = Instant.now();
        Instant em30Min = agora.plus(Duration.ofMinutes(30));

        List<Espaco> espacos = plantaId != null
                ? espacoRepository.findAllByPlantaIdAndAtivoTrueOrderByNomeAsc(plantaId)
                : espacoRepository.findAllByAtivoTrueOrderByNomeAsc();

        List<Reserva> reservasJanela = reservaRepository.findAtivasNoPeriodo(agora, em30Min, STATUS_RESERVA_ATIVOS);
        Map<Long, List<Reserva>> porEspaco = reservasJanela.stream()
                .collect(Collectors.groupingBy(r -> r.getEspaco().getId()));

        List<EspacoStatusMapaResponse> resultado = new ArrayList<>();
        for (Espaco espaco : espacos) {
            EspacoResponse dto = toEspacoResponse(espaco);
            if (espaco.isInterditado()) {
                resultado.add(new EspacoStatusMapaResponse(
                        dto,
                        CorMapaEspaco.AMARELO,
                        espaco.getMotivoInterdicao() != null ? espaco.getMotivoInterdicao() : "Espaço interditado",
                        null, null, null, null
                ));
                continue;
            }

            List<Reserva> doEspaco = porEspaco.getOrDefault(espaco.getId(), List.of());
            Reserva ativaAgora = doEspaco.stream()
                    .filter(r -> (r.getStatus() == StatusReserva.EM_USO && r.getFim().isAfter(agora))
                            || (!r.getInicio().isAfter(agora) && r.getFim().isAfter(agora)))
                    .min(Comparator.comparingInt(r -> r.getStatus() == StatusReserva.EM_USO ? 0 : 1))
                    .orElse(null);

            if (ativaAgora != null) {
                CorMapaEspaco cor = ativaAgora.getStatus() == StatusReserva.EM_USO
                        ? CorMapaEspaco.VERMELHO
                        : CorMapaEspaco.AZUL;
                String resumo = switch (ativaAgora.getStatus()) {
                    case EM_USO -> "Ocupada por " + ativaAgora.getSolicitante().getNome();
                    case CONFIRMADO -> "Reservada (aguardando check-in de " + ativaAgora.getSolicitante().getNome() + ")";
                    default -> "Aguardando aprovação (" + ativaAgora.getSolicitante().getNome() + ")";
                };
                resultado.add(new EspacoStatusMapaResponse(
                        dto, cor, resumo,
                        ativaAgora.getId(), ativaAgora.getTitulo(),
                        ativaAgora.getSolicitante().getNome(), ativaAgora.getFim()
                ));
                continue;
            }

            Reserva proxima = doEspaco.stream()
                    .filter(r -> r.getInicio().isAfter(agora))
                    .min(Comparator.comparing(Reserva::getInicio))
                    .orElse(null);

            if (proxima != null) {
                resultado.add(new EspacoStatusMapaResponse(
                        dto,
                        CorMapaEspaco.AZUL,
                        "Reservada nos próximos 30 min (" + proxima.getSolicitante().getNome() + ")",
                        proxima.getId(), proxima.getTitulo(),
                        proxima.getSolicitante().getNome(), proxima.getFim()
                ));
            } else {
                resultado.add(new EspacoStatusMapaResponse(
                        dto, CorMapaEspaco.VERDE, "Livre",
                        null, null, null, null
                ));
            }
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public GradeMatricialResponse obterGradeMatricial(Long plantaId, Instant inicio, Instant fim) {
        if (!fim.isAfter(inicio)) {
            throw new BusinessException("PERIODO_INVALIDO", "A data/hora final deve ser posterior à inicial.");
        }
        List<Espaco> espacos = plantaId != null
                ? espacoRepository.findAllByPlantaIdAndAtivoTrueOrderByNomeAsc(plantaId)
                : espacoRepository.findAllByAtivoTrueOrderByNomeAsc();

        List<Reserva> reservas = reservaRepository.findAtivasNoPeriodo(inicio, fim, STATUS_RESERVA_ATIVOS);
        Map<Long, List<GradeReservaSlot>> slotsPorEspaco = reservas.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getEspaco().getId(),
                        Collectors.mapping(r -> new GradeReservaSlot(
                                r.getId(), r.getCodigo(), r.getTitulo(),
                                r.getSolicitante().getNome(), r.getStatus(),
                                r.getInicio(), r.getFim()
                        ), Collectors.toList())
                ));

        List<GradeEspacoLinha> linhas = espacos.stream()
                .map(e -> new GradeEspacoLinha(
                        e.getId(), e.getCodigo(), e.getNome(), e.getCapacidade(), e.isInterditado(),
                        slotsPorEspaco.getOrDefault(e.getId(), List.of())
                ))
                .toList();

        return new GradeMatricialResponse(inicio, fim, linhas);
    }

    @Transactional(readOnly = true)
    public VisaoAgoraResponse obterVisaoAgora(Long plantaId) {
        Instant agora = Instant.now();
        List<EspacoStatusMapaResponse> salas = obterMapaStatusAgora(plantaId);

        List<UsoAtivoMovelAgora> equipamentos = new ArrayList<>();

        // 1) Equipamentos móveis acoplados a reservas em andamento
        for (ReservaAtivoMovel ram : reservaAtivoMovelRepository.findEmUsoAgora(agora)) {
            equipamentos.add(new UsoAtivoMovelAgora(
                    ram.getAtivo().getId(),
                    ram.getAtivo().getCodigoPatrimonio(),
                    ram.getAtivo().getNome(),
                    "RESERVA " + ram.getReserva().getCodigo(),
                    ram.getReserva().getSolicitante().getNome(),
                    ram.getReserva().getEspaco().getNome(),
                    ram.getFim()
            ));
        }

        // 2) Equipamentos móveis retirados via Termo de Cautela (EM_POSSE / ATRASADO)
        List<EmprestimoAtivo> emprestimos = emprestimoRepository.findAllByOrderByRetiradoEmDesc(PageRequest.of(0, 200)).getContent();
        for (EmprestimoAtivo emp : emprestimos) {
            if (emp.getStatus() == StatusEmprestimo.EM_POSSE || emp.getStatus() == StatusEmprestimo.ATRASADO) {
                equipamentos.add(new UsoAtivoMovelAgora(
                        emp.getAtivo().getId(),
                        emp.getAtivo().getCodigoPatrimonio(),
                        emp.getAtivo().getNome(),
                        "CAUTELA " + emp.getCodigoTermo() + (emp.getStatus() == StatusEmprestimo.ATRASADO ? " (ATRASADO)" : ""),
                        emp.getUsuarioSolicitante().getNome(),
                        "Uso Externo / Portátil",
                        emp.getPrevistoDevolucaoEm()
                ));
            }
        }

        return new VisaoAgoraResponse(agora, salas, equipamentos);
    }

    @Transactional(readOnly = true)
    public List<EspacoDisponivelResponse> buscarPorRequisitos(BuscaRequisitosRequest req) {
        if (!req.fim().isAfter(req.inicio())) {
            throw new BusinessException("PERIODO_INVALIDO", "O horário final deve ser posterior ao inicial.");
        }

        int capMin = req.capacidadeMinima() != null ? req.capacidadeMinima() : 1;
        Set<String> tagsExigidas = req.recursosFixosTags() == null ? Set.of() : req.recursosFixosTags().stream()
                .filter(t -> t != null && !t.isBlank())
                .map(t -> t.trim().toLowerCase())
                .collect(Collectors.toSet());

        List<Long> ativosMoveisLivres = new ArrayList<>();
        if (req.ativosMoveisIds() != null && !req.ativosMoveisIds().isEmpty()) {
            for (Long ativoId : req.ativosMoveisIds()) {
                Optional<Ativo> opt = ativoRepository.findById(ativoId);
                if (opt.isPresent()) {
                    Ativo a = opt.get();
                    boolean elegivel = a.isAtivo()
                            && a.getTipoMobilidade() == TipoMobilidade.MOVEL
                            && a.getEstado() == EstadoAtivo.OPERACIONAL
                            && !reservaAtivoMovelRepository.existeConflitoAtivoMovel(ativoId, req.inicio(), req.fim());
                    if (elegivel) {
                        ativosMoveisLivres.add(ativoId);
                    }
                }
            }
        }

        List<Espaco> espacos = espacoRepository.findAllByAtivoTrueOrderByNomeAsc();
        List<EspacoDisponivelResponse> disponiveis = new ArrayList<>();

        for (Espaco e : espacos) {
            if (e.isInterditado() || e.getCapacidade() < capMin) {
                continue;
            }
            if (!possuiTodasTags(e.getRecursosFixosTags(), tagsExigidas)) {
                continue;
            }
            boolean ocupado = reservaRepository.existeConflitoNoIntervalo(
                    e.getId(), req.inicio(), req.fim(), STATUS_RESERVA_ATIVOS
            );
            if (!ocupado) {
                disponiveis.add(new EspacoDisponivelResponse(
                        toEspacoResponse(e),
                        e.isExigeAprovacao(),
                        ativosMoveisLivres
                ));
            }
        }
        return disponiveis;
    }

    public boolean possuiTodasTags(List<String> tagsEspaco, Set<String> tagsExigidas) {
        if (tagsExigidas == null || tagsExigidas.isEmpty()) {
            return true;
        }
        if (tagsEspaco == null || tagsEspaco.isEmpty()) {
            return false;
        }
        Set<String> normalizadas = tagsEspaco.stream()
                .map(t -> t.trim().toLowerCase())
                .collect(Collectors.toSet());
        return normalizadas.containsAll(tagsExigidas);
    }

    public EspacoResponse toEspacoResponse(Espaco e) {
        return new EspacoResponse(
                e.getId(),
                e.getPlanta() != null ? e.getPlanta().getId() : null,
                e.getPlanta() != null ? e.getPlanta().getNome() : null,
                e.getCodigo(),
                e.getCodigoQr(),
                e.getNome(),
                e.getTipo(),
                e.getCapacidade(),
                e.getPosX(),
                e.getPosY(),
                e.getLargura(),
                e.getAltura(),
                e.isExigeAprovacao(),
                e.getTipoAprovacao(),
                e.getSetorAprovador() != null ? e.getSetorAprovador().getId() : null,
                e.getSetorAprovador() != null ? e.getSetorAprovador().getSigla() : null,
                e.getCargoAprovador() != null ? e.getCargoAprovador().getId() : null,
                e.getCargoAprovador() != null ? e.getCargoAprovador().getNome() : null,
                e.getAntecedenciaMaxDias(),
                e.isInterditado(),
                e.getMotivoInterdicao(),
                e.getRecursosFixosTags(),
                e.isAtivo()
        );
    }

    private void aplicarDadosEspaco(Espaco e, EspacoRequest req, String codigoNorm) {
        e.setCodigo(codigoNorm);
        e.setNome(req.nome().trim());
        e.setTipo(req.tipo().trim().toUpperCase());
        e.setCapacidade(req.capacidade());
        if (req.posX() != null) e.setPosX(req.posX());
        if (req.posY() != null) e.setPosY(req.posY());
        if (req.largura() != null) e.setLargura(req.largura());
        if (req.altura() != null) e.setAltura(req.altura());

        e.setExigeAprovacao(req.exigeAprovacao());
        TipoAprovacaoEspaco tipoAprov = req.tipoAprovacao() != null
                ? req.tipoAprovacao()
                : (req.exigeAprovacao() ? TipoAprovacaoEspaco.GESTOR_SOLICITANTE : TipoAprovacaoEspaco.LIVRE);
        e.setTipoAprovacao(tipoAprov);
        e.setAntecedenciaMaxDias(req.antecedenciaMaxDias() != null ? req.antecedenciaMaxDias() : 30);

        List<String> tags = req.recursosFixosTags() != null
                ? req.recursosFixosTags().stream().filter(t -> t != null && !t.isBlank()).map(String::trim).toList()
                : new ArrayList<>();
        e.setRecursosFixosTags(new ArrayList<>(tags));

        if (req.plantaId() != null) {
            PlantaBaixa planta = plantaRepository.findById(req.plantaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Planta baixa não encontrada: ID " + req.plantaId()));
            e.setPlanta(planta);
        } else {
            e.setPlanta(null);
        }

        if (req.setorAprovadorId() != null) {
            Setor setor = setorRepository.findById(req.setorAprovadorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Setor aprovador não encontrado: ID " + req.setorAprovadorId()));
            e.setSetorAprovador(setor);
        } else {
            e.setSetorAprovador(null);
        }

        if (req.cargoAprovadorId() != null) {
            Cargo cargo = cargoRepository.findById(req.cargoAprovadorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cargo aprovador não encontrado: ID " + req.cargoAprovadorId()));
            e.setCargoAprovador(cargo);
        } else {
            e.setCargoAprovador(null);
        }
    }

    private PlantaBaixaResponse toPlantaResponse(PlantaBaixa p) {
        return new PlantaBaixaResponse(
                p.getId(), p.getNome(), p.getBloco(), p.getAndar(),
                p.getImagemPath(), p.getLarguraPx(), p.getAlturaPx(),
                p.isAtivo(), p.getCriadoEm()
        );
    }
}