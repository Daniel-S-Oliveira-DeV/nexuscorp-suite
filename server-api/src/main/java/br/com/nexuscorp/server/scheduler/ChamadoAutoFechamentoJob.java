package br.com.nexuscorp.server.scheduler;

import br.com.nexuscorp.server.config.AppProperties;
import br.com.nexuscorp.server.domain.entity.Chamado;
import br.com.nexuscorp.server.repository.ChamadoRepository;
import br.com.nexuscorp.server.service.ChamadoService;
import br.com.nexuscorp.shared.enums.StatusChamado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class ChamadoAutoFechamentoJob {

    private static final Logger log = LoggerFactory.getLogger(ChamadoAutoFechamentoJob.class);

    private final ChamadoRepository chamadoRepository;
    private final ChamadoService chamadoService;
    private final AppProperties appProperties;

    public ChamadoAutoFechamentoJob(
            ChamadoRepository chamadoRepository,
            ChamadoService chamadoService,
            AppProperties appProperties
    ) {
        this.chamadoRepository = chamadoRepository;
        this.chamadoService = chamadoService;
        this.appProperties = appProperties;
    }

    @Scheduled(fixedDelay = 900_000L, initialDelay = 60_000L)
    @Transactional
    public void encerrarChamadosExpirados() {
        int horas = appProperties.getJobs().getTicketAutoCloseHours();
        Instant limite = Instant.now().minus(Duration.ofHours(horas));

        List<Chamado> pendentes = chamadoRepository.findByStatusAndResolvidoEmBefore(StatusChamado.RESOLVIDO, limite);
        for (Chamado c : pendentes) {
            c.setStatus(StatusChamado.ENCERRADO);
            c.setEncerradoEm(Instant.now());
            chamadoRepository.save(c);
            chamadoService.registrarInteracaoSistemaPublica(
                    c, null,
                    "Encerrado automaticamente após " + horas + "h sem contestação do solicitante."
            );
            log.info("Chamado {} encerrado automaticamente por decurso de prazo ({}h).", c.getCodigo(), horas);
        }
    }
}