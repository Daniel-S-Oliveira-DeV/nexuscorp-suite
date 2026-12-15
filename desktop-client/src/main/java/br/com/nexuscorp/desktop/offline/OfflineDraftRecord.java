package br.com.nexuscorp.desktop.offline;

import br.com.nexuscorp.shared.enums.PrioridadeChamado;
import br.com.nexuscorp.shared.enums.TipoChamado;

import java.time.Instant;

public record OfflineDraftRecord(
        long id,
        TipoChamado tipo,
        String titulo,
        String descricao,
        PrioridadeChamado prioridade,
        Long setorDestinoId,
        Long espacoId,
        Long ativoId,
        boolean interditarEspaco,
        String diagnosticoJson,
        Instant criadoEm
) {
}