package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.MomentoVistoria;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "reserva_vistorias")
public class ReservaVistoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false)
    private Reserva reserva;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private MomentoVistoria momento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "realizado_por_id", nullable = false)
    private Usuario realizadoPor;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "itens_json", nullable = false, columnDefinition = "jsonb")
    private JsonNode itensJson;

    @Column(name = "possui_avaria", nullable = false)
    private boolean possuiAvaria = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chamado_gerado_id")
    private Chamado chamadoGerado;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public Reserva getReserva() { return reserva; }
    public void setReserva(Reserva reserva) { this.reserva = reserva; }
    public MomentoVistoria getMomento() { return momento; }
    public void setMomento(MomentoVistoria momento) { this.momento = momento; }
    public Usuario getRealizadoPor() { return realizadoPor; }
    public void setRealizadoPor(Usuario realizadoPor) { this.realizadoPor = realizadoPor; }
    public JsonNode getItensJson() { return itensJson; }
    public void setItensJson(JsonNode itensJson) { this.itensJson = itensJson; }
    public boolean isPossuiAvaria() { return possuiAvaria; }
    public void setPossuiAvaria(boolean possuiAvaria) { this.possuiAvaria = possuiAvaria; }
    public Chamado getChamadoGerado() { return chamadoGerado; }
    public void setChamadoGerado(Chamado chamadoGerado) { this.chamadoGerado = chamadoGerado; }
    public Instant getCriadoEm() { return criadoEm; }
}