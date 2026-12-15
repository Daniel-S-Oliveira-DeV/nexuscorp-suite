package br.com.nexuscorp.server.scheduler;

import br.com.nexuscorp.server.config.AppProperties;
import br.com.nexuscorp.server.domain.entity.Reserva;
import br.com.nexuscorp.server.repository.ReservaAtivoMovelRepository;
import br.com.nexuscorp.server.repository.ReservaRepository;
import br.com.nexuscorp.server.service.WaitlistVisitanteService;
import br.com.nexuscorp.server.service.WsNotificationService;
import br.com.nexuscorp.shared.enums.StatusReserva;
import br.com.nexuscorp.shared.enums.TipoEventoWs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class ReservaNoShowJob {

    private static final Logger log = LoggerFactory.getLogger(ReservaNoShowJob.class);

    private final ReservaRepository reservaRepository;
    private final ReservaAtivoMovelRepository reservaAtivoMovelRepository;
    private final WaitlistVisitanteService waitlistVisitanteService;
    private final WsNotificationService wsNotificationService;
    private final AppProperties appProperties;

    public ReservaNoShowJob(
            ReservaRepository reservaRepository,
            ReservaAtivoMovelRepository reservaAtivoMovelRepository,
            WaitlistVisitanteService waitlistVisitanteService,
            WsNotificationService wsNotificationService,
            AppProperties appProperties
    ) {
        this.reservaRepository = reservaRepository;
        this.reservaAtivoMovelRepository = reservaAtivoMovelRepository;
        this.waitlistVisitanteService = waitlistVisitanteService;
        this.wsNotificationService = wsNotificationService;
        this.appProperties = appProperties;
    }

    @Scheduled(fixedDelay = 60_000L, initialDelay = 30_000L)
    @Transactional
    public void cancelarReservasFantasma() {
        int toleranciaMin = appProperties.getJobs().getNoShowTimeoutMinutes();
        Instant limite = Instant.now().minus(Duration.ofMinutes(toleranciaMin));

        List<Reserva> vencidas = reservaRepository.findConfirmadasParaNoShow(limite);
        for (Reserva r : vencidas) {
            r.setStatus(StatusReserva.NO_SHOW);
            r.setJustificativaDecisao("Cancelada automaticamente por ausência de check-in após " + toleranciaMin + " minutos.");
            reservaRepository.save(r);

            reservaAtivoMovelRepository.desativarPorReserva(r.getId());

            wsNotificationService.notificarUsuario(
                    r.getSolicitante().getLogin(),
                    TipoEventoWs.RESERVA_DECIDIDA,
                    "Reserva Liberada (No-Show)",
                    "Sua reserva " + r.getCodigo() + " em " + r.getEspaco().getNome()
                            + " foi cancelada por falta de check-in em " + toleranciaMin + " min.",
                    r.getId(),
                    Map.of("codigo", r.getCodigo(), "status", "NO_SHOW")
            );

            wsNotificationService.broadcastGlobal(
                    TipoEventoWs.SALA_STATUS_ALTERADO,
                    "Sala Liberada por No-Show",
                    r.getEspaco().getNome() + " ficou livre.",
                    r.getEspaco().getId(),
                    Map.of("espacoId", r.getEspaco().getId(), "cor", "VERDE")
            );

            waitlistVisitanteService.notificarProximoDaFila(r.getEspaco().getId(), r.getInicio(), r.getFim());
            log.info("Reserva {} cancelada por NO_SHOW e sala {} liberada.", r.getCodigo(), r.getEspaco().getCodigo());
        }
    }
}