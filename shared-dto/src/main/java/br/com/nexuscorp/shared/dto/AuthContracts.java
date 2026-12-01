package br.com.nexuscorp.shared.dto;

import br.com.nexuscorp.shared.enums.TemaUi;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;

public final class AuthContracts {

    private AuthContracts() {
    }

    public record LoginRequest(
            @NotBlank(message = "Login é obrigatório")
            String login,
            @NotBlank(message = "Senha é obrigatória")
            String senha
    ) {
    }

    public record RefreshRequest(
            @NotBlank(message = "Refresh token é obrigatório")
            String refreshToken
    ) {
    }

    public record LogoutRequest(
            @NotBlank(message = "Refresh token é obrigatório")
            String refreshToken
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Senha atual é obrigatória")
            String senhaAtual,
            @NotBlank(message = "Nova senha é obrigatória")
            @Size(min = 8, max = 100, message = "Nova senha deve ter entre 8 e 100 caracteres")
            String novaSenha
    ) {
    }

    public record UserSessionInfo(
            Long id,
            String nome,
            String email,
            String login,
            Long setorId,
            String setorNome,
            String setorSigla,
            Long cargoId,
            String cargoNome,
            TemaUi temaPreferido,
            Set<String> permissoes
    ) {
    }

    public record AuthResponse(
            String tokenType,
            String accessToken,
            Instant accessTokenExpiresAt,
            String refreshToken,
            Instant refreshTokenExpiresAt,
            UserSessionInfo usuario
    ) {
    }
}