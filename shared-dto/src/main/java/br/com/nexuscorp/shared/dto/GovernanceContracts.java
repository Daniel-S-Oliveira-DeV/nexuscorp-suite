package br.com.nexuscorp.shared.dto;

import br.com.nexuscorp.shared.enums.OverrideTipo;
import br.com.nexuscorp.shared.enums.TemaUi;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;

public final class GovernanceContracts {

    private GovernanceContracts() {
    }

    public record SetorRequest(
            @NotBlank(message = "Nome do setor é obrigatório")
            @Size(max = 100)
            String nome,
            @NotBlank(message = "Sigla do setor é obrigatória")
            @Size(max = 20)
            String sigla,
            String descricao
    ) {
    }

    public record SetorResponse(
            Long id,
            String nome,
            String sigla,
            String descricao,
            boolean ativo,
            Instant criadoEm,
            Instant atualizadoEm
    ) {
    }

    public record PermissaoResponse(
            Long id,
            String codigo,
            String descricao,
            String modulo
    ) {
    }

    public record CargoRequest(
            @NotBlank(message = "Nome do cargo é obrigatório")
            @Size(max = 80)
            String nome,
            @Size(max = 255)
            String descricao,
            @NotNull(message = "Lista de permissões é obrigatória")
            Set<Long> permissaoIds
    ) {
    }

    public record CargoResponse(
            Long id,
            String nome,
            String descricao,
            boolean ativo,
            Set<String> permissoes,
            Instant criadoEm
    ) {
    }

    public record UsuarioCreateRequest(
            @NotBlank(message = "Nome é obrigatório")
            @Size(max = 150)
            String nome,
            @NotBlank(message = "E-mail é obrigatório")
            @Email(message = "E-mail inválido")
            @Size(max = 150)
            String email,
            @NotBlank(message = "Login é obrigatório")
            @Size(min = 3, max = 80)
            String login,
            @NotBlank(message = "Senha é obrigatória")
            @Size(min = 8, max = 100)
            String senha,
            @Size(max = 40)
            String matricula,
            @Size(max = 30)
            String telefone,
            @NotNull(message = "Setor é obrigatório")
            Long setorId,
            @NotNull(message = "Cargo é obrigatório")
            Long cargoId,
            Long gestorId
    ) {
    }

    public record UsuarioUpdateRequest(
            @NotBlank(message = "Nome é obrigatório")
            @Size(max = 150)
            String nome,
            @NotBlank(message = "E-mail é obrigatório")
            @Email(message = "E-mail inválido")
            @Size(max = 150)
            String email,
            @Size(max = 40)
            String matricula,
            @Size(max = 30)
            String telefone,
            @NotNull(message = "Setor é obrigatório")
            Long setorId,
            @NotNull(message = "Cargo é obrigatório")
            Long cargoId,
            Long gestorId,
            TemaUi temaPreferido
    ) {
    }

    public record DelegacaoRequest(
            Long substitutoId,
            Instant delegacaoInicio,
            Instant delegacaoFim
    ) {
    }

    public record PermissaoOverrideRequest(
            @NotNull(message = "ID da permissão é obrigatório")
            Long permissaoId,
            @NotNull(message = "Tipo de sobrescrita (GRANT/REVOKE) é obrigatório")
            OverrideTipo tipo,
            @Size(max = 255)
            String motivo
    ) {
    }

    public record PermissaoOverrideResponse(
            Long permissaoId,
            String permissaoCodigo,
            OverrideTipo tipo,
            String motivo,
            Long concedidoPorId,
            Instant criadoEm
    ) {
    }

    public record TemaUpdateRequest(
            @NotNull(message = "Tema é obrigatório")
            TemaUi tema
    ) {
    }

    public record UsuarioResponse(
            Long id,
            String nome,
            String email,
            String login,
            String matricula,
            String telefone,
            Long setorId,
            String setorNome,
            String setorSigla,
            Long cargoId,
            String cargoNome,
            Long gestorId,
            String gestorNome,
            Long substitutoId,
            String substitutoNome,
            Instant delegacaoInicio,
            Instant delegacaoFim,
            TemaUi temaPreferido,
            boolean ativo,
            Instant ultimoLoginEm,
            Set<String> permissoesEfetivas,
            Instant criadoEm
    ) {
    }

    public record AuditLogResponse(
            Long id,
            Long usuarioId,
            String usuarioLogin,
            String ipOrigem,
            String acao,
            String entidade,
            String entidadeId,
            String estadoAnteriorJson,
            String estadoNovoJson,
            Instant criadoEm
    ) {
    }
}