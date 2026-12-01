package br.com.nexuscorp.shared.dto;

import br.com.nexuscorp.shared.enums.EstadoAtivo;
import br.com.nexuscorp.shared.enums.StatusEmprestimo;
import br.com.nexuscorp.shared.enums.TipoMobilidade;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class CmdbContracts {

    private CmdbContracts() {
    }

    // --- ATIVOS / PATRIMÔNIO ---

    public record AtivoRequest(
            @NotBlank(message = "Código de patrimônio é obrigatório")
            @Size(max = 60)
            String codigoPatrimonio,
            @NotBlank(message = "Nome do ativo é obrigatório")
            @Size(max = 150)
            String nome,
            @NotBlank(message = "Categoria é obrigatória")
            @Size(max = 60)
            String categoria,
            @NotNull(message = "Tipo de mobilidade é obrigatório")
            TipoMobilidade tipoMobilidade,
            @Size(max = 80)
            String marca,
            @Size(max = 100)
            String modelo,
            @Size(max = 100)
            String numeroSerie,
            @Size(max = 45)
            String ipFixo,
            @Min(1) @Max(65535)
            Integer portaMonitoramento,
            EstadoAtivo estado,
            Long espacoId,
            Long setorResponsavelId,
            LocalDate dataAquisicao,
            String observacoes
    ) {
    }

    public record AtivoResponse(
            Long id,
            String codigoPatrimonio,
            UUID codigoQr,
            String nome,
            String categoria,
            TipoMobilidade tipoMobilidade,
            String marca,
            String modelo,
            String numeroSerie,
            String ipFixo,
            Integer portaMonitoramento,
            boolean onlineStatus,
            int falhasPingConsecutivas,
            Instant ultimoPingEm,
            EstadoAtivo estado,
            Long espacoId,
            String espacoNome,
            Long setorResponsavelId,
            String setorResponsavelSigla,
            int totalIncidentes,
            LocalDate dataAquisicao,
            String observacoes,
            boolean ativo,
            Instant criadoEm
    ) {
    }

    // --- EMPRÉSTIMOS & TERMO DE CAUTELA ---

    public record ChecklistItem(
            @NotBlank String item,
            boolean ok,
            String observacao
    ) {
    }

    public record EmprestimoCreateRequest(
            @NotNull(message = "Ativo é obrigatório")
            Long ativoId,
            @NotNull(message = "Usuário solicitante é obrigatório")
            Long usuarioSolicitanteId,
            Long reservaId,
            @NotNull(message = "Previsão de devolução é obrigatória")
            Instant previstoDevolucaoEm,
            @NotEmpty(message = "Checklist de retirada deve conter ao menos 1 item")
            List<ChecklistItem> checklistRetirada,
            String observacoes
    ) {
    }

    public record EmprestimoDevolucaoRequest(
            @NotEmpty(message = "Checklist de devolução é obrigatório")
            List<ChecklistItem> checklistDevolucao,
            boolean extraviado,
            String observacoes
    ) {
    }

    public record EmprestimoResponse(
            Long id,
            String codigoTermo,
            Long ativoId,
            String ativoCodigoPatrimonio,
            String ativoNome,
            Long usuarioSolicitanteId,
            String usuarioSolicitanteNome,
            Long usuarioEntregaId,
            String usuarioEntregaNome,
            Long usuarioRecebimentoId,
            String usuarioRecebimentoNome,
            Long reservaId,
            Instant retiradoEm,
            Instant previstoDevolucaoEm,
            Instant devolvidoEm,
            StatusEmprestimo status,
            List<ChecklistItem> checklistRetirada,
            List<ChecklistItem> checklistDevolucao,
            String observacoes
    ) {
    }

    // --- MINI-ALMOXARIFADO ---

    public record InsumoRequest(
            @NotBlank(message = "SKU é obrigatório")
            @Size(max = 50)
            String codigoSku,
            @NotBlank(message = "Nome do insumo é obrigatório")
            @Size(max = 150)
            String nome,
            @NotBlank(message = "Categoria é obrigatória")
            @Size(max = 60)
            String categoria,
            @NotBlank(message = "Unidade de medida é obrigatória")
            @Size(max = 20)
            String unidadeMedida,
            @Min(0)
            int quantidadeAtual,
            @Min(0)
            int estoqueMinimo
    ) {
    }

    public record InsumoReposicaoRequest(
            @Min(value = 1, message = "Quantidade de reposição deve ser positiva")
            int quantidade
    ) {
    }

    public record BaixaInsumoRequest(
            @NotNull(message = "Insumo é obrigatório")
            Long insumoId,
            @Min(value = 1, message = "Quantidade deve ser no mínimo 1")
            int quantidade
    ) {
    }

    public record InsumoResponse(
            Long id,
            String codigoSku,
            String nome,
            String categoria,
            String unidadeMedida,
            int quantidadeAtual,
            int estoqueMinimo,
            boolean abaixoDoMinimo,
            boolean requisicaoComprasAberta,
            boolean ativo,
            Instant atualizadoEm
    ) {
    }

    // --- PLANOS DE MANUTENÇÃO PREVENTIVA ---

    public record PlanoPreventivaRequest(
            @NotBlank(message = "Título é obrigatório")
            @Size(max = 150)
            String titulo,
            @NotBlank(message = "Descrição é obrigatória")
            String descricao,
            Long ativoId,
            Long espacoId,
            @NotNull(message = "Setor de destino é obrigatório")
            Long setorDestinoId,
            @Min(1)
            int periodicidadeDias,
            @Min(0)
            int antecedenciaAlertaDias,
            @NotNull(message = "Próxima execução é obrigatória")
            LocalDate proximaExecucao
    ) {
    }

    public record PlanoPreventivaResponse(
            Long id,
            String titulo,
            String descricao,
            Long ativoId,
            String ativoNome,
            Long espacoId,
            String espacoNome,
            Long setorDestinoId,
            String setorDestinoSigla,
            int periodicidadeDias,
            int antecedenciaAlertaDias,
            LocalDate proximaExecucao,
            Instant ultimaGeracaoEm,
            boolean ativo
    ) {
    }
}