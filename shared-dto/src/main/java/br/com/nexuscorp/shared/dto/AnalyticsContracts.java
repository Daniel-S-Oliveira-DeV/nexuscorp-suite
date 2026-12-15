package br.com.nexuscorp.shared.dto;

import java.time.Instant;
import java.util.List;

public final class AnalyticsContracts {

    private AnalyticsContracts() {
    }

    public record OcupacaoEspacoMetric(
            Long espacoId,
            String espacoCodigo,
            String espacoNome,
            long totalReservas,
            double horasOcupadas,
            double taxaOcupacaoPercent
    ) {
    }

    public record UsoAtivoMovelMetric(
            Long ativoId,
            String codigoPatrimonio,
            String nome,
            long totalReservas,
            long totalEmprestimos
    ) {
    }

    public record SaudeAtivoMetric(
            Long ativoId,
            String codigoPatrimonio,
            String nome,
            String estado,
            boolean onlineStatus,
            int totalIncidentes
    ) {
    }

    public record DashboardAnalyticsResponse(
            Instant periodoInicio,
            Instant periodoFim,
            long totalChamados,
            long chamadosResolvidosOuEncerrados,
            long chamadosDentroSla,
            double taxaSlaCumpridoPercent,
            double mediaCsat,
            long totalAvaliacoesCsat,
            long totalReservasPeriodo,
            long totalNoShows,
            double taxaOcupacaoMediaSalasPercent,
            List<OcupacaoEspacoMetric> ocupacaoPorEspaco,
            List<UsoAtivoMovelMetric> usoAtivosMoveis,
            List<SaudeAtivoMetric> saudeAtivosCriticos
    ) {
    }
}