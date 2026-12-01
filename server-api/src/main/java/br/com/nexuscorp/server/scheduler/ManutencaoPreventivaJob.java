package br.com.nexuscorp.server.scheduler;

import br.com.nexuscorp.server.domain.entity.PlanoManutencaoPreventiva;
import br.com.nexuscorp.server.repository.PlanoManutencaoPreventivaRepository;
import br.com.nexuscorp.server.service.ChamadoService;
import br.com.nexuscorp.shared.enums.OrigemChamado;
import br.com.nexuscorp.shared.enums.PrioridadeChamado;
import br.com.nexuscorp.shared.enums.TipoChamado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class ManutencaoPreventivaJob {

    private static final Logger log = LoggerFactory.getLogger(ManutencaoPreventivaJob.class);

    private final PlanoManutencaoPreventivaRepository planoRepository;
    private final ChamadoService chamadoService;

    public ManutencaoPreventivaJob(
            PlanoManutencaoPreventivaRepository planoRepository,
            ChamadoService chamadoService
    ) {
        this.planoRepository = planoRepository;
        this.chamadoService = chamadoService;
    }

    @Scheduled(fixedDelay = 3_600_000L, initialDelay = 45_000L)
    @Transactional
    public void gerarChamadosPreventivos() {
        List<PlanoManutencaoPreventiva> planos = planoRepository.findPlanosVencendo();
        for (PlanoManutencaoPreventiva plano : planos) {
            chamadoService.abrirAutomatico(
                    TipoChamado.REQUISICAO,
                    "[PREVENTIVA] " + plano.getTitulo(),
                    plano.getDescricao() + "\nData programada de execução: " + plano.getProximaExecucao(),
                    PrioridadeChamado.MEDIA,
                    plano.getSetorDestino().getId(),
                    plano.getEspaco() != null ? plano.getEspaco().getId() : null,
                    plano.getAtivoAlvo() != null ? plano.getAtivoAlvo().getId() : null,
                    false,
                    OrigemChamado.PREVENTIVA,
                    null
            );

            plano.setUltimaGeracaoEm(Instant.now());
            plano.setProximaExecucao(plano.getProximaExecucao().plusDays(plano.getPeriodicidadeDias()));
            planoRepository.save(plano);
            log.info("Chamado preventivo gerado para plano ID {} — próxima execução: {}", plano.getId(), plano.getProximaExecucao());
        }
    }
}