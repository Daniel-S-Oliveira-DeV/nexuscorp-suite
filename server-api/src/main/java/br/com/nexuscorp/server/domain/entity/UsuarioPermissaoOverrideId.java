package br.com.nexuscorp.server.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class UsuarioPermissaoOverrideId implements Serializable {

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "permissao_id")
    private Long permissaoId;

    public UsuarioPermissaoOverrideId() {
    }

    public UsuarioPermissaoOverrideId(Long usuarioId, Long permissaoId) {
        this.usuarioId = usuarioId;
        this.permissaoId = permissaoId;
    }

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Long getPermissaoId() { return permissaoId; }
    public void setPermissaoId(Long permissaoId) { this.permissaoId = permissaoId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UsuarioPermissaoOverrideId that)) return false;
        return Objects.equals(usuarioId, that.usuarioId) && Objects.equals(permissaoId, that.permissaoId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(usuarioId, permissaoId);
    }
}