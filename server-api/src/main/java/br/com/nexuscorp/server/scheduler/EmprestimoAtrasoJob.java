package br.com.nexuscorp.server.scheduler;

import br.com.nexuscorp.server.domain.entity.EmprestimoAtivo;
import br.com.nexuscorp.server.repository.EmprestimoAtivoRepository;
import br.com.nexuscorp.server.service.WsNotificationService;
import br.com.nexuscorp.shared.enums.StatusEmprestimo;
import br.com.nexuscorp.shared.enums.TipoEventoWs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class EmprestimoAtrasoJob {

    private static final Logger log = LoggerFactory.getLogger(EmprestimoAtrasoJob.class);

    private final EmprestimoAtivoRepository emprestimoRepository;
    private final WsNotificationService wsNotificationService;

    public EmprestimoAtrasoJob(
            EmprestimoAtivoRepository emprestimoRepository,
            WsNotificationService wsNotificationService
    ) {
        this.emprestimoRepository = emprestimoRepository;
        this.wsNotificationService = wsNotificationService;
    }

    @Scheduled(fixedDelay = 1_800_000L, initialDelay = 90_000L)
    @Transactional
    public void verificarEmprestimosAtrasados() {
        List<EmprestimoAtivo> vencidos = emprestimoRepository.findByStatusInAndPrevistoDevolucaoEmBefore(
                List.of(StatusEmprestimo.EM_POSSE), Instant.now()
        );

        for (EmprestimoAtivo emp : vencidos) {
            emp.setStatus(StatusEmprestimo.ATRASADO);
            if (!emp.isAlertaAtrasoEnviado()) {
                emp.setAlertaAtrasoEnviado(true);
                String msg = "Devolução atrasada do equipamento " + emp.getAtivo().getNome()
                        + " (" + emp.getAtivo().getCodigoPatrimonio() + ") — Termo " + emp.getCodigoTermo() + ".";

                wsNotificationService.notificarUsuario(
                        emp.getUsuarioSolicitante().getLogin(),
                        TipoEventoWs.NOTIFICACAO_GERAL,
                        "Empréstimo em Atraso",
                        msg,
                        emp.getId(),
                        Map.of("codigoTermo", emp.getCodigoTermo())
                );
                wsNotificationService.notificarUsuario(
                        emp.getUsuarioEntrega().getLogin(),
                        TipoEventoWs.NOTIFICACAO_GERAL,
                        "Equipamento Não Devolvido",
                        emp.getUsuarioSolicitante().getNome() + " está em atraso na devolução de " + emp.getAtivo().getNome() + ".",
                        emp.getId(),
                        Map.of("codigoTermo", emp.getCodigoTermo())
                );
            }
            emprestimoRepository.save(emp);
            log.info("Empréstimo {} marcado como ATRASADO.", emp.getCodigoTermo());
        }
    }
}