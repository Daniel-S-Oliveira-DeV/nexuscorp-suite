package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.StatusReserva;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reservas")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 25)
    private String codigo;

    @Column(name = "serie_recorrencia_id")
    private UUID serieRecorrenciaId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "espaco_id", nullable = false)
    private Espaco espaco;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false)
    private Usuario solicitante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aprovador_designado_id")
    private Usuario aprovadorDesignado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aprovado_por_id")
    private Usuario aprovadoPor;

    @Column(nullable = false, length = 180)
    private String titulo;

    @Column(columnDefinition = "text")
    private String descricao;

    @Column(name = "qtd_participantes", nullable = false)
    private Integer qtdParticipantes = 1;

    @Column(nullable = false)
    private Instant inicio;

    @Column(nullable = false)
    private Instant fim;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusReserva status = StatusReserva.CONFIRMADO;

    @Column(name = "justificativa_decisao", columnDefinition = "text")
    private String justificativaDecisao;

    @Column(name = "checkin_em")
    private Instant checkinEm;

    @Column(name = "checkout_em")
    private Instant checkoutEm;

    @Column(name = "decidido_em")
    private Instant decididoEm;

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
    public UUID getSerieRecorrenciaId() { return serieRecorrenciaId; }
    public void setSerieRecorrenciaId(UUID serieRecorrenciaId) { this.serieRecorrenciaId = serieRecorrenciaId; }
    public Espaco getEspaco() { return espaco; }
    public void setEspaco(Espaco espaco) { this.espaco = espaco; }
    public Usuario getSolicitante() { return solicitante; }
    public void setSolicitante(Usuario solicitante) { this.solicitante = solicitante; }
    public Usuario getAprovadorDesignado() { return aprovadorDesignado; }
    public void setAprovadorDesignado(Usuario aprovadorDesignado) { this.aprovadorDesignado = aprovadorDesignado; }
    public Usuario getAprovadoPor() { return aprovadoPor; }
    public void setAprovadoPor(Usuario aprovadoPor) { this.aprovadoPor = aprovadoPor; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public Integer getQtdParticipantes() { return qtdParticipantes; }
    public void setQtdParticipantes(Integer qtdParticipantes) { this.qtdParticipantes = qtdParticipantes; }
    public Instant getInicio() { return inicio; }
    public void setInicio(Instant inicio) { this.inicio = inicio; }
    public Instant getFim() { return fim; }
    public void setFim(Instant fim) { this.fim = fim; }
    public StatusReserva getStatus() { return status; }
    public void setStatus(StatusReserva status) { this.status = status; }
    public String getJustificativaDecisao() { return justificativaDecisao; }
    public void setJustificativaDecisao(String justificativaDecisao) { this.justificativaDecisao = justificativaDecisao; }
    public Instant getCheckinEm() { return checkinEm; }
    public void setCheckinEm(Instant checkinEm) { this.checkinEm = checkinEm; }
    public Instant getCheckoutEm() { return checkoutEm; }
    public void setCheckoutEm(Instant checkoutEm) { this.checkoutEm = checkoutEm; }
    public Instant getDecididoEm() { return decididoEm; }
    public void setDecididoEm(Instant decididoEm) { this.decididoEm = decididoEm; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}