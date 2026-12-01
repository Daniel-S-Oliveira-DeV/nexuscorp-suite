package br.com.nexuscorp.server.domain.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "incidente_massivo_afetados")
public class IncidenteMassivoAfetado {

    @EmbeddedId
    private IncidenteMassivoAfetadoId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("incidenteId")
    @JoinColumn(name = "incidente_id", nullable = false)
    private IncidenteMassivo incidente;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("usuarioId")
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "reportado_em", nullable = false, updatable = false)
    private Instant reportadoEm;

    @PrePersist
    protected void onCreate() {
        this.reportadoEm = Instant.now();
    }

    public IncidenteMassivoAfetadoId getId() { return id; }
    public void setId(IncidenteMassivoAfetadoId id) { this.id = id; }
    public IncidenteMassivo getIncidente() { return incidente; }
    public void setIncidente(IncidenteMassivo incidente) { this.incidente = incidente; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Instant getReportadoEm() { return reportadoEm; }
}