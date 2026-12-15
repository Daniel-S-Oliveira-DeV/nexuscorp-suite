package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.StatusWaitlist;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "fila_espera_espacos")
public class FilaEsperaEspaco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "espaco_id", nullable = false)
    private Espaco espaco;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "inicio_desejado", nullable = false)
    private Instant inicioDesejado;

    @Column(name = "fim_desejado", nullable = false)
    private Instant fimDesejado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatusWaitlist status = StatusWaitlist.AGUARDANDO;

    @Column(name = "notificado_em")
    private Instant notificadoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public Espaco getEspaco() { return espaco; }
    public void setEspaco(Espaco espaco) { this.espaco = espaco; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Instant getInicioDesejado() { return inicioDesejado; }
    public void setInicioDesejado(Instant inicioDesejado) { this.inicioDesejado = inicioDesejado; }
    public Instant getFimDesejado() { return fimDesejado; }
    public void setFimDesejado(Instant fimDesejado) { this.fimDesejado = fimDesejado; }
    public StatusWaitlist getStatus() { return status; }
    public void setStatus(StatusWaitlist status) { this.status = status; }
    public Instant getNotificadoEm() { return notificadoEm; }
    public void setNotificadoEm(Instant notificadoEm) { this.notificadoEm = notificadoEm; }
    public Instant getCriadoEm() { return criadoEm; }
}