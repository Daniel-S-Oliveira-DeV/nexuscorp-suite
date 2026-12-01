package br.com.nexuscorp.server.scheduler;

import br.com.nexuscorp.server.config.AppProperties;
import br.com.nexuscorp.server.domain.entity.Ativo;
import br.com.nexuscorp.server.repository.AtivoRepository;
import br.com.nexuscorp.server.repository.ChamadoRepository;
import br.com.nexuscorp.server.repository.SetorRepository;
import br.com.nexuscorp.server.service.ChamadoService;
import br.com.nexuscorp.server.service.WsNotificationService;
import br.com.nexuscorp.shared.enums.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class PingWatchdogJob {

    private static final Logger log = LoggerFactory.getLogger(PingWatchdogJob.class);
    private static final List<StatusChamado> STATUS_FINALIZADOS =
            List.of(StatusChamado.RESOLVIDO, StatusChamado.ENCERRADO, StatusChamado.CANCELADO);

    private final AtivoRepository ativoRepository;
    private final ChamadoRepository chamadoRepository;
    private final SetorRepository setorRepository;
    private final ChamadoService chamadoService;
    private final WsNotificationService wsNotificationService;
    private final AppProperties appProperties;

    public PingWatchdogJob(
            AtivoRepository ativoRepository,
            ChamadoRepository chamadoRepository,
            SetorRepository setorRepository,
            ChamadoService chamadoService,
            WsNotificationService wsNotificationService,
            AppProperties appProperties
    ) {
        this.ativoRepository = ativoRepository;
        this.chamadoRepository = chamadoRepository;
        this.setorRepository = setorRepository;
        this.chamadoService = chamadoService;
        this.wsNotificationService = wsNotificationService;
        this.appProperties = appProperties;
    }

    @Scheduled(fixedDelayString = "${nexuscorp.jobs.ping-watchdog-interval-ms:120000}", initialDelay = 30_000L)
    @Transactional
    public void verificarAtivosMonitorados() {
        int threshold = appProperties.getJobs().getPingWatchdogFailureThreshold();
        List<Ativo> ativos = ativoRepository.findAllParaWatchdog();

        for (Ativo ativo : ativos) {
            boolean acessivel = testarConectividade(ativo.getIpFixo(), ativo.getPortaMonitoramento());
            ativo.setUltimoPingEm(Instant.now());

            if (acessivel) {
                boolean estavaOffline = !ativo.isOnlineStatus();
                ativo.setOnlineStatus(true);
                ativo.setFalhasPingConsecutivas(0);
                ativoRepository.save(ativo);
                if (estavaOffline) {
                    wsNotificationService.broadcastGlobal(
                            TipoEventoWs.ATIVO_OFFLINE,
                            "Ativo Restaurado",
                            ativo.getNome() + " (" + ativo.getIpFixo() + ") voltou a responder na rede.",
                            ativo.getId(),
                            Map.of("online", true, "ip", ativo.getIpFixo())
                    );
                }
            } else {
                int falhas = ativo.getFalhasPingConsecutivas() + 1;
                ativo.setFalhasPingConsecutivas(falhas);

                if (falhas >= threshold && ativo.isOnlineStatus()) {
                    ativo.setOnlineStatus(false);
                    ativoRepository.save(ativo);

                    wsNotificationService.broadcastGlobal(
                            TipoEventoWs.ATIVO_OFFLINE,
                            "Ativo Offline Detectado",
                            ativo.getNome() + " (" + ativo.getIpFixo() + ") falhou " + falhas + " verificações consecutivas.",
                            ativo.getId(),
                            Map.of("online", false, "ip", ativo.getIpFixo(),
                                    "espacoId", ativo.getEspaco() != null ? ativo.getEspaco().getId() : 0L)
                    );

                    boolean jaExisteIncidente = chamadoRepository.existsByAtivoIdAndOrigemAndStatusNotIn(
                            ativo.getId(), OrigemChamado.WATCHDOG, STATUS_FINALIZADOS
                    );
                    if (!jaExisteIncidente) {
                        setorRepository.findBySiglaIgnoreCase("TI").ifPresent(setorTi -> {
                            chamadoService.abrirAutomatico(
                                    TipoChamado.INCIDENTE,
                                    "[WATCHDOG] Ativo offline: " + ativo.getNome() + " (" + ativo.getCodigoPatrimonio() + ")",
                                    "O monitoramento automático detectou " + falhas + " falhas consecutivas de resposta no IP "
                                            + ativo.getIpFixo()
                                            + (ativo.getPortaMonitoramento() != null ? ":" + ativo.getPortaMonitoramento() : "")
                                            + ".",
                                    PrioridadeChamado.ALTA,
                                    setorTi.getId(),
                                    ativo.getEspaco() != null ? ativo.getEspaco().getId() : null,
                                    ativo.getId(),
                                    false,
                                    OrigemChamado.WATCHDOG,
                                    null
                            );
                        });
                    }
                    log.warn("Ping Watchdog: ativo {} ({}) marcado OFFLINE após {} falhas.", ativo.getCodigoPatrimonio(), ativo.getIpFixo(), falhas);
                } else {
                    ativoRepository.save(ativo);
                }
            }
        }
    }

    private boolean testarConectividade(String ip, Integer porta) {
        try {
            if (porta != null) {
                try (Socket socket = new Socket()) {
                    socket.connect(new InetSocketAddress(ip, porta), 2000);
                    return true;
                }
            }
            return InetAddress.getByName(ip).isReachable(2000);
        } catch (Exception ex) {
            return false;
        }
    }
}