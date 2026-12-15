package br.com.nexuscorp.desktop.session;

import br.com.nexuscorp.shared.dto.AuthContracts.AuthResponse;
import br.com.nexuscorp.shared.dto.AuthContracts.UserSessionInfo;

import java.time.Instant;
import java.util.Set;

public class SessionManager {

    private volatile String accessToken;
    private volatile Instant accessTokenExpiresAt;
    private volatile String refreshToken;
    private volatile Instant refreshTokenExpiresAt;
    private volatile UserSessionInfo currentUser;

    public synchronized void atualizarSessao(AuthResponse auth) {
        this.accessToken = auth.accessToken();
        this.accessTokenExpiresAt = auth.accessTokenExpiresAt();
        this.refreshToken = auth.refreshToken();
        this.refreshTokenExpiresAt = auth.refreshTokenExpiresAt();
        this.currentUser = auth.usuario();
    }

    public synchronized void limpar() {
        this.accessToken = null;
        this.accessTokenExpiresAt = null;
        this.refreshToken = null;
        this.refreshTokenExpiresAt = null;
        this.currentUser = null;
    }

    public boolean isAutenticado() {
        return accessToken != null && currentUser != null;
    }

    public boolean accessTokenProximoDeExpirar() {
        if (accessTokenExpiresAt == null) {
            return false;
        }
        return Instant.now().plusSeconds(45).isAfter(accessTokenExpiresAt);
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public Instant getRefreshTokenExpiresAt() {
        return refreshTokenExpiresAt;
    }

    public UserSessionInfo getCurrentUser() {
        return currentUser;
    }

    public boolean hasPermission(String codigo) {
        UserSessionInfo u = currentUser;
        if (u == null || u.permissoes() == null) {
            return false;
        }
        return u.permissoes().contains(codigo);
    }

    public boolean hasAnyPermission(String... codigos) {
        UserSessionInfo u = currentUser;
        if (u == null || u.permissoes() == null) {
            return false;
        }
        Set<String> perms = u.permissoes();
        for (String c : codigos) {
            if (perms.contains(c)) {
                return true;
            }
        }
        return false;
    }
}