package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.StatusEmprestimo;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "emprestimos_ativos")
public class EmprestimoAtivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_termo", nullable = false, unique = true, length = 40)
    private String codigoTermo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ativo_id", nullable = false)
    private Ativo ativo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_solicitante_id", nullable = false)
    private Usuario usuarioSolicitante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_entrega_id", nullable = false)
    private Usuario usuarioEntrega;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_recebimento_id")
    private Usuario usuarioRecebimento;

    @Column(name = "reserva_id")
    private Long reservaId;

    @Column(name = "retirado_em", nullable = false)
    private Instant retiradoEm;

    @Column(name = "previsto_devolucao_em", nullable = false)
    private Instant previstoDevolucaoEm;

    @Column(name = "devolvido_em")
    private Instant devolvidoEm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatusEmprestimo status = StatusEmprestimo.EM_POSSE;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "checklist_retirada_json", nullable = false, columnDefinition = "jsonb")
    private JsonNode checklistRetiradaJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "checklist_devolucao_json", columnDefinition = "jsonb")
    private JsonNode checklistDevolucaoJson;

    @Column(name = "alerta_atraso_enviado", nullable = false)
    private boolean alertaAtrasoEnviado = false;

    @Column(columnDefinition = "text")
    private String observacoes;

    @PrePersist
    protected void onCreate() {
        if (this.retiradoEm == null) {
            this.retiradoEm = Instant.now();
        }
    }

    public Long getId() { return id; }
    public String getCodigoTermo() { return codigoTermo; }
    public void setCodigoTermo(String codigoTermo) { this.codigoTermo = codigoTermo; }
    public Ativo getAtivo() { return ativo; }
    public void setAtivo(Ativo ativo) { this.ativo = ativo; }
    public Usuario getUsuarioSolicitante() { return usuarioSolicitante; }
    public void setUsuarioSolicitante(Usuario usuarioSolicitante) { this.usuarioSolicitante = usuarioSolicitante; }
    public Usuario getUsuarioEntrega() { return usuarioEntrega; }
    public void setUsuarioEntrega(Usuario usuarioEntrega) { this.usuarioEntrega = usuarioEntrega; }
    public Usuario getUsuarioRecebimento() { return usuarioRecebimento; }
    public void setUsuarioRecebimento(Usuario usuarioRecebimento) { this.usuarioRecebimento = usuarioRecebimento; }
    public Long getReservaId() { return reservaId; }
    public void setReservaId(Long reservaId) { this.reservaId = reservaId; }
    public Instant getRetiradoEm() { return retiradoEm; }
    public void setRetiradoEm(Instant retiradoEm) { this.retiradoEm = retiradoEm; }
    public Instant getPrevistoDevolucaoEm() { return previstoDevolucaoEm; }
    public void setPrevistoDevolucaoEm(Instant previstoDevolucaoEm) { this.previstoDevolucaoEm = previstoDevolucaoEm; }
    public Instant getDevolvidoEm() { return devolvidoEm; }
    public void setDevolvidoEm(Instant devolvidoEm) { this.devolvidoEm = devolvidoEm; }
    public StatusEmprestimo getStatus() { return status; }
    public void setStatus(StatusEmprestimo status) { this.status = status; }
    public JsonNode getChecklistRetiradaJson() { return checklistRetiradaJson; }
    public void setChecklistRetiradaJson(JsonNode checklistRetiradaJson) { this.checklistRetiradaJson = checklistRetiradaJson; }
    public JsonNode getChecklistDevolucaoJson() { return checklistDevolucaoJson; }
    public void setChecklistDevolucaoJson(JsonNode checklistDevolucaoJson) { this.checklistDevolucaoJson = checklistDevolucaoJson; }
    public boolean isAlertaAtrasoEnviado() { return alertaAtrasoEnviado; }
    public void setAlertaAtrasoEnviado(boolean alertaAtrasoEnviado) { this.alertaAtrasoEnviado = alertaAtrasoEnviado; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
}