package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.*;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.*;
import br.com.nexuscorp.server.security.NexusUserDetails;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.IwmsContracts.*;
import br.com.nexuscorp.shared.enums.StatusVisitante;
import br.com.nexuscorp.shared.enums.StatusWaitlist;
import br.com.nexuscorp.shared.enums.TipoEventoWs;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Service
public class WaitlistVisitanteService {

    private final FilaEsperaEspacoRepository waitlistRepository;
    private final ReservaVisitanteRepository visitanteRepository;
    private final ReservaRepository reservaRepository;
    private final EspacoRepository espacoRepository;
    private final UsuarioRepository usuarioRepository;
    private final WsNotificationService wsNotificationService;

    public WaitlistVisitanteService(
            FilaEsperaEspacoRepository waitlistRepository,
            ReservaVisitanteRepository visitanteRepository,
            ReservaRepository reservaRepository,
            EspacoRepository espacoRepository,
            UsuarioRepository usuarioRepository,
            WsNotificationService wsNotificationService
    ) {
        this.waitlistRepository = waitlistRepository;
        this.visitanteRepository = visitanteRepository;
        this.reservaRepository = reservaRepository;
        this.espacoRepository = espacoRepository;
        this.usuarioRepository = usuarioRepository;
        this.wsNotificationService = wsNotificationService;
    }

    // =========================================================================
    // FILA DE ESPERA (WAITLIST)
    // =========================================================================

    @Transactional
    @Auditable(acao = "ENTRAR_WAITLIST", entidade = "FilaEsperaEspaco")
    public WaitlistResponse entrarNaFila(WaitlistCreateRequest req) {
        if (!req.fimDesejado().isAfter(req.inicioDesejado())) {
            throw new BusinessException("PERIODO_INVALIDO", "O horário final desejado deve ser posterior ao inicial.");
        }
        Espaco espaco = espacoRepository.findById(req.espacoId())
                .orElseThrow(() -> new ResourceNotFoundException("Espaço não encontrado: ID " + req.espacoId()));
        Usuario usuario = usuarioRepository.findById(SecurityUtils.requireCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));

        FilaEsperaEspaco f = new FilaEsperaEspaco();
        f.setEspaco(espaco);
        f.setUsuario(usuario);
        f.setInicioDesejado(req.inicioDesejado());
        f.setFimDesejado(req.fimDesejado());
        f.setStatus(StatusWaitlist.AGUARDANDO);
        return toWaitlistResponse(waitlistRepository.save(f));
    }

    @Transactional(readOnly = true)
    public List<WaitlistResponse> minhasInscricoes() {
        Long userId = SecurityUtils.requireCurrentUser().getId();
        return waitlistRepository.findByUsuarioIdOrderByCriadoEmDesc(userId).stream()
                .map(this::toWaitlistResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WaitlistResponse> listarPorEspaco(Long espacoId) {
        return waitlistRepository.findByEspacoIdOrderByCriadoEmAsc(espacoId).stream()
                .map(this::toWaitlistResponse)
                .toList();
    }

    @Transactional
    public void cancelarInscricao(Long id) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        FilaEsperaEspaco f = waitlistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inscrição na fila de espera não encontrada: ID " + id));
        if (!f.getUsuario().getId().equals(current.getId()) && !current.hasPermission("SALA_APROVAR")) {
            throw new AccessDeniedException("Você não pode cancelar a inscrição de outro usuário.");
        }
        f.setStatus(StatusWaitlist.CANCELADO);
        waitlistRepository.save(f);
    }

    @Transactional
    public void notificarProximoDaFila(Long espacoId, Instant inicioLiberado, Instant fimLiberado) {
        List<FilaEsperaEspaco> elegiveis = waitlistRepository.findProximosElegiveis(espacoId, inicioLiberado, fimLiberado);
        if (elegiveis.isEmpty()) {
            return;
        }
        FilaEsperaEspaco proximo = elegiveis.get(0);
        proximo.setStatus(StatusWaitlist.NOTIFICADO);
        proximo.setNotificadoEm(Instant.now());
        waitlistRepository.save(proximo);

        wsNotificationService.notificarUsuario(
                proximo.getUsuario().getLogin(),
                TipoEventoWs.WAITLIST_DISPONIVEL,
                "Sala Liberada na Fila de Espera!",
                "O espaço " + proximo.getEspaco().getNome() + " ficou disponível no horário desejado. Garanta sua reserva agora.",
                proximo.getEspaco().getId(),
                Map.of(
                        "waitlistId", proximo.getId(),
                        "espacoId", proximo.getEspaco().getId(),
                        "inicioDesejado", proximo.getInicioDesejado().toString(),
                        "fimDesejado", proximo.getFimDesejado().toString()
                )
        );
    }

    // =========================================================================
    // PRÉ-CADASTRO DE VISITANTES & RECEPÇÃO
    // =========================================================================

    @Transactional
    public VisitanteResponse adicionarVisitante(Long reservaId, VisitanteCreateRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Reserva reserva = reservaRepository.findDetailedById(reservaId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva não encontrada: ID " + reservaId));
        if (!reserva.getSolicitante().getId().equals(current.getId()) && !current.hasPermission("VISITANTE_RECEPCAO")) {
            throw new AccessDeniedException("Apenas o organizador da reserva ou a recepção pode cadastrar visitantes.");
        }

        ReservaVisitante v = new ReservaVisitante();
        v.setReserva(reserva);
        v.setNomeCompleto(req.nomeCompleto().trim());
        v.setDocumento(req.documento().trim());
        v.setEmpresa(req.empresa());
        v.setEmail(req.email());
        v.setStatus(StatusVisitante.PRE_CADASTRADO);
        return toVisitanteResponse(visitanteRepository.save(v));
    }

    @Transactional(readOnly = true)
    public List<VisitanteResponse> listarPorReserva(Long reservaId) {
        return visitanteRepository.findByReservaIdOrderByNomeCompletoAsc(reservaId).stream()
                .map(this::toVisitanteResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VisitanteResponse> agendaRecepcao(LocalDate data, String busca) {
        LocalDate dia = data != null ? data : LocalDate.now();
        ZoneId zone = ZoneId.systemDefault();
        Instant inicioDia = dia.atStartOfDay(zone).toInstant();
        Instant fimDia = dia.plusDays(1).atStartOfDay(zone).toInstant();
        String filtro = (busca != null && !busca.isBlank()) ? busca.trim() : null;

        return visitanteRepository.findAgendaRecepcao(inicioDia, fimDia, filtro).stream()
                .map(this::toVisitanteResponse)
                .toList();
    }

    @Transactional
    @Auditable(acao = "CONFIRMAR_CHEGADA_VISITANTE", entidade = "ReservaVisitante")
    public VisitanteResponse confirmarChegada(Long visitanteId) {
        ReservaVisitante v = visitanteRepository.findDetailedById(visitanteId)
                .orElseThrow(() -> new ResourceNotFoundException("Visitante não encontrado: ID " + visitanteId));
        Usuario recepcionista = usuarioRepository.findById(SecurityUtils.requireCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Recepcionista não encontrado."));

        v.setStatus(StatusVisitante.CHEGOU);
        v.setChegadaEm(Instant.now());
        v.setRecepcionista(recepcionista);
        ReservaVisitante salvo = visitanteRepository.save(v);

        // Notifica o organizador na bandeja do PC via WebSocket
        wsNotificationService.notificarUsuario(
                salvo.getReserva().getSolicitante().getLogin(),
                TipoEventoWs.VISITANTE_CHEGOU,
                "Visitante na Recepção",
                salvo.getNomeCompleto()
                        + (salvo.getEmpresa() != null && !salvo.getEmpresa().isBlank() ? " (" + salvo.getEmpresa() + ")" : "")
                        + " chegou para a reunião '" + salvo.getReserva().getTitulo() + "'.",
                salvo.getId(),
                Map.of("reservaId", salvo.getReserva().getId(), "espacoNome", salvo.getReserva().getEspaco().getNome())
        );

        return toVisitanteResponse(salvo);
    }

    @Transactional
    public VisitanteResponse registrarSaida(Long visitanteId) {
        ReservaVisitante v = visitanteRepository.findDetailedById(visitanteId)
                .orElseThrow(() -> new ResourceNotFoundException("Visitante não encontrado: ID " + visitanteId));
        v.setStatus(StatusVisitante.SAIDA_REGISTRADA);
        return toVisitanteResponse(visitanteRepository.save(v));
    }

    public VisitanteResponse toVisitanteResponse(ReservaVisitante v) {
        return new VisitanteResponse(
                v.getId(),
                v.getReserva().getId(),
                v.getReserva().getCodigo(),
                v.getReserva().getTitulo(),
                v.getReserva().getEspaco().getNome(),
                v.getReserva().getInicio(),
                v.getReserva().getSolicitante().getNome(),
                v.getNomeCompleto(),
                v.getDocumento(),
                v.getEmpresa(),
                v.getEmail(),
                v.getStatus(),
                v.getChegadaEm(),
                v.getRecepcionista() != null ? v.getRecepcionista().getNome() : null
        );
    }

    private WaitlistResponse toWaitlistResponse(FilaEsperaEspaco f) {
        return new WaitlistResponse(
                f.getId(),
                f.getEspaco().getId(),
                f.getEspaco().getNome(),
                f.getUsuario().getId(),
                f.getUsuario().getNome(),
                f.getInicioDesejado(),
                f.getFimDesejado(),
                f.getStatus(),
                f.getNotificadoEm(),
                f.getCriadoEm()
        );
    }
}