package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.*;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "chamados")
public class Chamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoChamado tipo;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PrioridadeChamado prioridade = PrioridadeChamado.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusChamado status = StatusChamado.ABERTO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false)
    private Usuario solicitante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsavel_id")
    private Usuario responsavel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "setor_destino_id", nullable = false)
    private Setor setorDestino;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "espaco_id")
    private Espaco espaco;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ativo_id")
    private Ativo ativo;

    @Column(name = "interditar_espaco", nullable = false)
    private boolean interditarEspaco = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrigemChamado origem = OrigemChamado.MANUAL;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "diagnostico_pc_json", columnDefinition = "jsonb")
    private JsonNode diagnosticoPcJson;

    @Column(name = "sla_inicio_limite", nullable = false)
    private Instant slaInicioLimite;

    @Column(name = "sla_resolucao_limite", nullable = false)
    private Instant slaResolucaoLimite;

    @Column(name = "sla_pausado_em")
    private Instant slaPausadoEm;

    @Column(name = "sla_total_pausado_segundos", nullable = false)
    private long slaTotalPausadoSegundos = 0L;

    @Column(name = "primeiro_atendimento_em")
    private Instant primeiroAtendimentoEm;

    @Column(name = "resolvido_em")
    private Instant resolvidoEm;

    @Column(name = "encerrado_em")
    private Instant encerradoEm;

    @Column(name = "csat_nota")
    private Short csatNota;

    @Column(name = "csat_comentario", columnDefinition = "text")
    private String csatComentario;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.criadoEm = now;
        this.atualizadoEm = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public TipoChamado getTipo() { return tipo; }
    public void setTipo(TipoChamado tipo) { this.tipo = tipo; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public PrioridadeChamado getPrioridade() { return prioridade; }
    public void setPrioridade(PrioridadeChamado prioridade) { this.prioridade = prioridade; }
    public StatusChamado getStatus() { return status; }
    public void setStatus(StatusChamado status) { this.status = status; }
    public Usuario getSolicitante() { return solicitante; }
    public void setSolicitante(Usuario solicitante) { this.solicitante = solicitante; }
    public Usuario getResponsavel() { return responsavel; }
    public void setResponsavel(Usuario responsavel) { this.responsavel = responsavel; }
    public Setor getSetorDestino() { return setorDestino; }
    public void setSetorDestino(Setor setorDestino) { this.setorDestino = setorDestino; }
    public Espaco getEspaco() { return espaco; }
    public void setEspaco(Espaco espaco) { this.espaco = espaco; }
    public Ativo getAtivo() { return ativo; }
    public void setAtivo(Ativo ativo) { this.ativo = ativo; }
    public boolean isInterditarEspaco() { return interditarEspaco; }
    public void setInterditarEspaco(boolean interditarEspaco) { this.interditarEspaco = interditarEspaco; }
    public OrigemChamado getOrigem() { return origem; }
    public void setOrigem(OrigemChamado origem) { this.origem = origem; }
    public JsonNode getDiagnosticoPcJson() { return diagnosticoPcJson; }
    public void setDiagnosticoPcJson(JsonNode diagnosticoPcJson) { this.diagnosticoPcJson = diagnosticoPcJson; }
    public Instant getSlaInicioLimite() { return slaInicioLimite; }
    public void setSlaInicioLimite(Instant slaInicioLimite) { this.slaInicioLimite = slaInicioLimite; }
    public Instant getSlaResolucaoLimite() { return slaResolucaoLimite; }
    public void setSlaResolucaoLimite(Instant slaResolucaoLimite) { this.slaResolucaoLimite = slaResolucaoLimite; }
    public Instant getSlaPausadoEm() { return slaPausadoEm; }
    public void setSlaPausadoEm(Instant slaPausadoEm) { this.slaPausadoEm = slaPausadoEm; }
    public long getSlaTotalPausadoSegundos() { return slaTotalPausadoSegundos; }
    public void setSlaTotalPausadoSegundos(long slaTotalPausadoSegundos) { this.slaTotalPausadoSegundos = slaTotalPausadoSegundos; }
    public Instant getPrimeiroAtendimentoEm() { return primeiroAtendimentoEm; }
    public void setPrimeiroAtendimentoEm(Instant primeiroAtendimentoEm) { this.primeiroAtendimentoEm = primeiroAtendimentoEm; }
    public Instant getResolvidoEm() { return resolvidoEm; }
    public void setResolvidoEm(Instant resolvidoEm) { this.resolvidoEm = resolvidoEm; }
    public Instant getEncerradoEm() { return encerradoEm; }
    public void setEncerradoEm(Instant encerradoEm) { this.encerradoEm = encerradoEm; }
    public Short getCsatNota() { return csatNota; }
    public void setCsatNota(Short csatNota) { this.csatNota = csatNota; }
    public String getCsatComentario() { return csatComentario; }
    public void setCsatComentario(String csatComentario) { this.csatComentario = csatComentario; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}