package br.com.nexuscorp.shared.dto;

import br.com.nexuscorp.shared.enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class IwmsContracts {

    private IwmsContracts() {
    }

    // --- PLANTAS BAIXAS ---

    public record PlantaBaixaRequest(
            @NotBlank(message = "Nome da planta é obrigatório")
            @Size(max = 120)
            String nome,
            @NotBlank(message = "Bloco é obrigatório")
            @Size(max = 60)
            String bloco,
            @NotBlank(message = "Andar é obrigatório")
            @Size(max = 40)
            String andar,
            @Min(100)
            Integer larguraPx,
            @Min(100)
            Integer alturaPx
    ) {
    }

    public record PlantaBaixaResponse(
            Long id,
            String nome,
            String bloco,
            String andar,
            String imagemPath,
            Integer larguraPx,
            Integer alturaPx,
            boolean ativo,
            Instant criadoEm
    ) {
    }

    // --- ESPAÇOS & MAPA EM 4 CORES ---

    public record EspacoRequest(
            Long plantaId,
            @NotBlank(message = "Código do espaço é obrigatório")
            @Size(max = 40)
            String codigo,
            @NotBlank(message = "Nome do espaço é obrigatório")
            @Size(max = 120)
            String nome,
            @NotBlank(message = "Tipo do espaço é obrigatório")
            @Size(max = 40)
            String tipo,
            @NotNull @Min(1)
            Integer capacidade,
            Double posX,
            Double posY,
            Double largura,
            Double altura,
            boolean exigeAprovacao,
            TipoAprovacaoEspaco tipoAprovacao,
            Long setorAprovadorId,
            Long cargoAprovadorId,
            @Min(1)
            Integer antecedenciaMaxDias,
            List<String> recursosFixosTags
    ) {
    }

    public record EspacoPosicaoRequest(
            @NotNull Double posX,
            @NotNull Double posY,
            @NotNull @DecimalMin("20.0") Double largura,
            @NotNull @DecimalMin("20.0") Double altura
    ) {
    }

    public record EspacoResponse(
            Long id,
            Long plantaId,
            String plantaNome,
            String codigo,
            UUID codigoQr,
            String nome,
            String tipo,
            Integer capacidade,
            Double posX,
            Double posY,
            Double largura,
            Double altura,
            boolean exigeAprovacao,
            TipoAprovacaoEspaco tipoAprovacao,
            Long setorAprovadorId,
            String setorAprovadorSigla,
            Long cargoAprovadorId,
            String cargoAprovadorNome,
            Integer antecedenciaMaxDias,
            boolean interditado,
            String motivoInterdicao,
            List<String> recursosFixosTags,
            boolean ativo
    ) {
    }

    public record EspacoStatusMapaResponse(
            EspacoResponse espaco,
            CorMapaEspaco cor,
            String statusResumo,
            Long reservaAtualId,
            String reservaAtualTitulo,
            String ocupanteNome,
            Instant ocupadoAte
    ) {
    }

    // --- BUSCA POR REQUISITOS ---

    public record BuscaRequisitosRequest(
            @NotNull(message = "Início é obrigatório")
            Instant inicio,
            @NotNull(message = "Fim é obrigatório")
            Instant fim,
            @Min(1)
            Integer capacidadeMinima,
            List<String> recursosFixosTags,
            List<Long> ativosMoveisIds
    ) {
    }

    public record EspacoDisponivelResponse(
            EspacoResponse espaco,
            boolean exigeAprovacao,
            List<Long> ativosMoveisDisponiveisIds
    ) {
    }

    // --- GRADE MATRICIAL & VISÃO "AGORA" ---

    public record GradeReservaSlot(
            Long reservaId,
            String codigo,
            String titulo,
            String solicitanteNome,
            StatusReserva status,
            Instant inicio,
            Instant fim
    ) {
    }

    public record GradeEspacoLinha(
            Long espacoId,
            String espacoCodigo,
            String espacoNome,
            int capacidade,
            boolean interditado,
            List<GradeReservaSlot> reservas
    ) {
    }

    public record GradeMatricialResponse(
            Instant inicioPeriodo,
            Instant fimPeriodo,
            List<GradeEspacoLinha> linhas
    ) {
    }

    public record UsoAtivoMovelAgora(
            Long ativoId,
            String codigoPatrimonio,
            String ativoNome,
            String origemUso,
            String usuarioNome,
            String espacoNome,
            Instant previstoFim
    ) {
    }

    public record VisaoAgoraResponse(
            Instant referenciaEm,
            List<EspacoStatusMapaResponse> salas,
            List<UsoAtivoMovelAgora> equipamentosMoveisEmUso
    ) {
    }

    // --- RESERVAS, SERVIÇOS DE APOIO, VISTORIA E VISITANTES ---

    public record ServicoApoioInput(
            @NotBlank(message = "Tipo de serviço é obrigatório")
            @Size(max = 50)
            String tipoServico,
            @NotNull(message = "Setor responsável pelo serviço é obrigatório")
            Long setorResponsavelId,
            String observacoes
    ) {
    }

    public record ServicoApoioResponse(
            Long id,
            String tipoServico,
            Long setorResponsavelId,
            String setorResponsavelSigla,
            String observacoes,
            Long chamadoGeradoId,
            String chamadoGeradoCodigo
    ) {
    }

    public record VisitanteCreateRequest(
            @NotBlank(message = "Nome completo do visitante é obrigatório")
            @Size(max = 150)
            String nomeCompleto,
            @NotBlank(message = "Documento do visitante é obrigatório")
            @Size(max = 40)
            String documento,
            @Size(max = 120)
            String empresa,
            @Email @Size(max = 150)
            String email
    ) {
    }

    public record VisitanteResponse(
            Long id,
            Long reservaId,
            String reservaCodigo,
            String reservaTitulo,
            String espacoNome,
            Instant reservaInicio,
            String organizadorNome,
            String nomeCompleto,
            String documento,
            String empresa,
            String email,
            StatusVisitante status,
            Instant chegadaEm,
            String recepcionistaNome
    ) {
    }

    public record ReservaCreateRequest(
            @NotNull(message = "Espaço é obrigatório")
            Long espacoId,
            @NotBlank(message = "Título da reserva é obrigatório")
            @Size(max = 180)
            String titulo,
            String descricao,
            @NotNull @Min(1)
            Integer qtdParticipantes,
            @NotNull(message = "Data/hora de início é obrigatória")
            Instant inicio,
            @NotNull(message = "Data/hora de fim é obrigatória")
            Instant fim,
            List<Long> ativosMoveisIds,
            @Valid List<ServicoApoioInput> servicosApoio,
            @Valid List<VisitanteCreateRequest> visitantes
    ) {
    }

    public record DecisaoAprovacaoRequest(
            boolean aprovar,
            String justificativa
    ) {
    }

    public record VistoriaItemInput(
            @NotBlank String item,
            boolean ok,
            String observacao
    ) {
    }

    public record VistoriaRequest(
            @NotNull(message = "Momento da vistoria (CHECKIN/CHECKOUT) é obrigatório")
            MomentoVistoria momento,
            @NotEmpty(message = "Informe ao menos 1 item na vistoria")
            @Valid List<VistoriaItemInput> itens,
            Long setorDestinoAvariaId
    ) {
    }

    public record VistoriaResponse(
            Long id,
            Long reservaId,
            MomentoVistoria momento,
            Long realizadoPorId,
            String realizadoPorNome,
            List<VistoriaItemInput> itens,
            boolean possuiAvaria,
            Long chamadoGeradoId,
            String chamadoGeradoCodigo,
            Instant criadoEm
    ) {
    }

    public record ReservaResponse(
            Long id,
            String codigo,
            UUID serieRecorrenciaId,
            Long espacoId,
            String espacoCodigo,
            String espacoNome,
            Long solicitanteId,
            String solicitanteNome,
            Long aprovadorDesignadoId,
            String aprovadorDesignadoNome,
            Long aprovadoPorId,
            String aprovadoPorNome,
            String titulo,
            String descricao,
            Integer qtdParticipantes,
            Instant inicio,
            Instant fim,
            StatusReserva status,
            String justificativaDecisao,
            Instant checkinEm,
            Instant checkoutEm,
            Instant decididoEm,
            List<Long> ativosMoveisIds,
            List<ServicoApoioResponse> servicosApoio,
            List<VisitanteResponse> visitantes,
            Instant criadoEm
    ) {
    }

    // --- RECORRÊNCIA COM RESOLUÇÃO PARCIAL DE CONFLITOS ---

    public record RecorrenciaPreviewRequest(
            @NotNull Long espacoId,
            @NotNull @Min(1) Integer qtdParticipantes,
            @NotNull LocalDate dataInicio,
            @NotNull LocalDate dataFim,
            @NotNull LocalTime horaInicio,
            @NotNull LocalTime horaFim,
            @NotEmpty Set<DayOfWeek> diasSemana,
            String zonaId,
            List<String> recursosFixosTags,
            List<Long> ativosMoveisIds
    ) {
    }

    public record OcorrenciaLivre(
            LocalDate data,
            Instant inicio,
            Instant fim
    ) {
    }

    public record ConflitoRecorrenciaItem(
            LocalDate data,
            Instant inicio,
            Instant fim,
            String motivo,
            List<EspacoResponse> salasAlternativas
    ) {
    }

    public record RecorrenciaPreviewResponse(
            Long espacoOriginalId,
            String espacoOriginalNome,
            List<OcorrenciaLivre> datasLivres,
            List<ConflitoRecorrenciaItem> conflitos
    ) {
    }

    public record OcorrenciaConfirmacaoItem(
            @NotNull Long espacoId,
            @NotNull Instant inicio,
            @NotNull Instant fim
    ) {
    }

    public record RecorrenciaConfirmRequest(
            @NotBlank @Size(max = 180) String titulo,
            String descricao,
            @NotNull @Min(1) Integer qtdParticipantes,
            @NotEmpty @Valid List<OcorrenciaConfirmacaoItem> ocorrencias,
            List<Long> ativosMoveisIds,
            @Valid List<ServicoApoioInput> servicosApoio
    ) {
    }

    public record RecorrenciaConfirmResponse(
            UUID serieRecorrenciaId,
            int totalCriadas,
            List<ReservaResponse> reservasCriadas,
            List<String> falhasIgnoradas
    ) {
    }

    // --- FILA DE ESPERA (WAITLIST) ---

    public record WaitlistCreateRequest(
            @NotNull Long espacoId,
            @NotNull Instant inicioDesejado,
            @NotNull Instant fimDesejado
    ) {
    }

    public record WaitlistResponse(
            Long id,
            Long espacoId,
            String espacoNome,
            Long usuarioId,
            String usuarioNome,
            Instant inicioDesejado,
            Instant fimDesejado,
            StatusWaitlist status,
            Instant notificadoEm,
            Instant criadoEm
    ) {
    }
}