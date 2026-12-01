package br.com.nexuscorp.server.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class IncidenteMassivoAfetadoId implements Serializable {

    @Column(name = "incidente_id")
    private Long incidenteId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    public IncidenteMassivoAfetadoId() {
    }

    public IncidenteMassivoAfetadoId(Long incidenteId, Long usuarioId) {
        this.incidenteId = incidenteId;
        this.usuarioId = usuarioId;
    }

    public Long getIncidenteId() { return incidenteId; }
    public void setIncidenteId(Long incidenteId) { this.incidenteId = incidenteId; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IncidenteMassivoAfetadoId that)) return false;
        return Objects.equals(incidenteId, that.incidenteId) && Objects.equals(usuarioId, that.usuarioId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(incidenteId, usuarioId);
    }
}