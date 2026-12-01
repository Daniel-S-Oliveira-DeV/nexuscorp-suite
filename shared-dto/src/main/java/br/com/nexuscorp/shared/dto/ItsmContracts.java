package br.com.nexuscorp.shared.dto;

import br.com.nexuscorp.shared.enums.*;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class ItsmContracts {

    private ItsmContracts() {
    }

    // --- CHAMADOS ---

    public record ChamadoCreateRequest(
            @NotNull(message = "Tipo do chamado é obrigatório")
            TipoChamado tipo,
            @NotBlank(message = "Título é obrigatório")
            @Size(max = 200)
            String titulo,
            @NotBlank(message = "Descrição é obrigatória")
            String descricao,
            @NotNull(message = "Prioridade é obrigatória")
            PrioridadeChamado prioridade,
            @NotNull(message = "Setor de destino é obrigatório")
            Long setorDestinoId,
            Long espacoId,
            Long ativoId,
            boolean interditarEspaco,
            Map<String, Object> diagnosticoPc
    ) {
    }

    public record ChamadoStatusRequest(
            @NotNull(message = "Novo status é obrigatório")
            StatusChamado status,
            String observacao
    ) {
    }

    public record ChamadoTransferirRequest(
            @NotNull(message = "Setor de destino é obrigatório")
            Long novoSetorId,
            @NotBlank(message = "Motivo da transferência é obrigatório")
            String motivo
    ) {
    }

    public record ChamadoInteracaoRequest(
            @NotNull(message = "Tipo de interação é obrigatório")
            TipoInteracaoChamado tipo,
            @NotBlank(message = "Conteúdo é obrigatório")
            String conteudo
    ) {
    }

    public record ChamadoCsatRequest(
            @NotNull(message = "Nota CSAT é obrigatória")
            @Min(value = 1, message = "Nota mínima é 1")
            @Max(value = 5, message = "Nota máxima é 5")
            Integer nota,
            String comentario
    ) {
    }

    public record ChamadoReabrirRequest(
            @NotBlank(message = "Informe o motivo da reabertura")
            String motivo
    ) {
    }

    public record ChamadoResumoResponse(
            Long id,
            String codigo,
            TipoChamado tipo,
            String titulo,
            PrioridadeChamado prioridade,
            StatusChamado status,
            OrigemChamado origem,
            Long solicitanteId,
            String solicitanteNome,
            Long responsavelId,
            String responsavelNome,
            Long setorDestinoId,
            String setorDestinoSigla,
            Long espacoId,
            String espacoNome,
            Long ativoId,
            String ativoNome,
            boolean interditarEspaco,
            Instant slaInicioLimite,
            Instant slaResolucaoLimite,
            StatusSlaVisual slaVisual,
            Instant criadoEm,
            Instant atualizadoEm
    ) {
    }

    public record ChamadoInteracaoResponse(
            Long id,
            Long autorId,
            String autorNome,
            TipoInteracaoChamado tipo,
            String conteudo,
            Instant criadoEm
    ) {
    }

    public record ChamadoAnexoResponse(
            Long id,
            String nomeOriginal,
            String contentType,
            long tamanhoBytes,
            Long enviadoPorId,
            String enviadoPorNome,
            Instant criadoEm
    ) {
    }

    public record ChamadoDetalheResponse(
            ChamadoResumoResponse resumo,
            String descricao,
            Map<String, Object> diagnosticoPc,
            Instant slaPausadoEm,
            long slaTotalPausadoSegundos,
            Instant primeiroAtendimentoEm,
            Instant resolvidoEm,
            Instant encerradoEm,
            Integer csatNota,
            String csatComentario,
            List<ChamadoInteracaoResponse> interacoes,
            List<ChamadoAnexoResponse> anexos
    ) {
    }

    // --- MACROS ---

    public record MacroRequest(
            @NotBlank(message = "Título da macro é obrigatório")
            @Size(max = 120)
            String titulo,
            @Size(max = 40)
            String atalho,
            @NotBlank(message = "Conteúdo da macro é obrigatório")
            String conteudo,
            Long setorId
    ) {
    }

    public record MacroResponse(
            Long id,
            String titulo,
            String atalho,
            String conteudo,
            Long setorId,
            String setorSigla,
            boolean ativo
    ) {
    }

    // --- BASE DE CONHECIMENTO ---

    public record ArtigoKbRequest(
            @NotBlank(message = "Título é obrigatório")
            @Size(max = 200)
            String titulo,
            @Size(max = 400)
            String resumo,
            @NotBlank(message = "Conteúdo é obrigatório")
            String conteudo,
            List<String> palavrasChave,
            Long setorId
    ) {
    }

    public record ArtigoKbResponse(
            Long id,
            String titulo,
            String resumo,
            String conteudo,
            List<String> palavrasChave,
            Long setorId,
            String setorSigla,
            Long autorId,
            String autorNome,
            int visualizacoes,
            int votosUteis,
            boolean ativo,
            Instant atualizadoEm
    ) {
    }

    // --- INCIDENTE MASSIVO ---

    public record IncidenteMassivoCreateRequest(
            @NotBlank(message = "Título é obrigatório")
            @Size(max = 180)
            String titulo,
            @NotBlank(message = "Mensagem é obrigatória")
            String mensagem,
            @NotNull(message = "Severidade é obrigatória")
            SeveridadeMassivo severidade
    ) {
    }

    public record IncidenteMassivoResponse(
            Long id,
            String titulo,
            String mensagem,
            SeveridadeMassivo severidade,
            boolean ativo,
            Long criadoPorId,
            String criadoPorNome,
            long totalAfetados,
            boolean usuarioAtualAfetado,
            Instant criadoEm,
            Instant resolvidoEm
    ) {
    }
}