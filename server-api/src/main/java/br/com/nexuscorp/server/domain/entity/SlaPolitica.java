package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.PrioridadeChamado;
import jakarta.persistence.*;

@Entity
@Table(name = "sla_politicas")
public class SlaPolitica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 20)
    private PrioridadeChamado prioridade;

    @Column(name = "tempo_inicio_minutos", nullable = false)
    private int tempoInicioMinutos;

    @Column(name = "tempo_resolucao_minutos", nullable = false)
    private int tempoResolucaoMinutos;

    @Column(length = 255)
    private String descricao;

    public Long getId() { return id; }
    public PrioridadeChamado getPrioridade() { return prioridade; }
    public void setPrioridade(PrioridadeChamado prioridade) { this.prioridade = prioridade; }
    public int getTempoInicioMinutos() { return tempoInicioMinutos; }
    public void setTempoInicioMinutos(int tempoInicioMinutos) { this.tempoInicioMinutos = tempoInicioMinutos; }
    public int getTempoResolucaoMinutos() { return tempoResolucaoMinutos; }
    public void setTempoResolucaoMinutos(int tempoResolucaoMinutos) { this.tempoResolucaoMinutos = tempoResolucaoMinutos; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
}