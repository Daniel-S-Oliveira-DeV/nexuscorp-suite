package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.OverrideTipo;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "usuario_permissoes_override")
public class UsuarioPermissaoOverride {

    @EmbeddedId
    private UsuarioPermissaoOverrideId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("usuarioId")
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("permissaoId")
    @JoinColumn(name = "permissao_id", nullable = false)
    private Permissao permissao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OverrideTipo tipo;

    @Column(name = "concedido_por_id")
    private Long concedidoPorId;

    @Column(length = 255)
    private String motivo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = Instant.now();
    }

    public UsuarioPermissaoOverrideId getId() { return id; }
    public void setId(UsuarioPermissaoOverrideId id) { this.id = id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Permissao getPermissao() { return permissao; }
    public void setPermissao(Permissao permissao) { this.permissao = permissao; }
    public OverrideTipo getTipo() { return tipo; }
    public void setTipo(OverrideTipo tipo) { this.tipo = tipo; }
    public Long getConcedidoPorId() { return concedidoPorId; }
    public void setConcedidoPorId(Long concedidoPorId) { this.concedidoPorId = concedidoPorId; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public Instant getCriadoEm() { return criadoEm; }
}