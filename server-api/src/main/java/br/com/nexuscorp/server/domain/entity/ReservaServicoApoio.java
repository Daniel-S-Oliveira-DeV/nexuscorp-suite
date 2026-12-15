package br.com.nexuscorp.server.domain.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "reserva_servicos_apoio")
public class ReservaServicoApoio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false)
    private Reserva reserva;

    @Column(name = "tipo_servico", nullable = false, length = 50)
    private String tipoServico;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "setor_responsavel_id", nullable = false)
    private Setor setorResponsavel;

    @Column(columnDefinition = "text")
    private String observacoes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chamado_gerado_id")
    private Chamado chamadoGerado;

    public Long getId() { return id; }
    public Reserva getReserva() { return reserva; }
    public void setReserva(Reserva reserva) { this.reserva = reserva; }
    public String getTipoServico() { return tipoServico; }
    public void setTipoServico(String tipoServico) { this.tipoServico = tipoServico; }
    public Setor getSetorResponsavel() { return setorResponsavel; }
    public void setSetorResponsavel(Setor setorResponsavel) { this.setorResponsavel = setorResponsavel; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public Chamado getChamadoGerado() { return chamadoGerado; }
    public void setChamadoGerado(Chamado chamadoGerado) { this.chamadoGerado = chamadoGerado; }
}