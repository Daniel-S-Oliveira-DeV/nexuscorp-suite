package br.com.nexuscorp.server.domain.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "usuario_login", length = 80)
    private String usuarioLogin;

    @Column(name = "ip_origem", length = 64)
    private String ipOrigem;

    @Column(nullable = false, length = 60)
    private String acao;

    @Column(nullable = false, length = 80)
    private String entidade;

    @Column(name = "entidade_id", nullable = false, length = 80)
    private String entidadeId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "estado_anterior_json", columnDefinition = "jsonb")
    private JsonNode estadoAnteriorJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "estado_novo_json", columnDefinition = "jsonb")
    private JsonNode estadoNovoJson;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getUsuarioLogin() { return usuarioLogin; }
    public void setUsuarioLogin(String usuarioLogin) { this.usuarioLogin = usuarioLogin; }
    public String getIpOrigem() { return ipOrigem; }
    public void setIpOrigem(String ipOrigem) { this.ipOrigem = ipOrigem; }
    public String getAcao() { return acao; }
    public void setAcao(String acao) { this.acao = acao; }
    public String getEntidade() { return entidade; }
    public void setEntidade(String entidade) { this.entidade = entidade; }
    public String getEntidadeId() { return entidadeId; }
    public void setEntidadeId(String entidadeId) { this.entidadeId = entidadeId; }
    public JsonNode getEstadoAnteriorJson() { return estadoAnteriorJson; }
    public void setEstadoAnteriorJson(JsonNode estadoAnteriorJson) { this.estadoAnteriorJson = estadoAnteriorJson; }
    public JsonNode getEstadoNovoJson() { return estadoNovoJson; }
    public void setEstadoNovoJson(JsonNode estadoNovoJson) { this.estadoNovoJson = estadoNovoJson; }
    public Instant getCriadoEm() { return criadoEm; }
}