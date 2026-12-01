package br.com.nexuscorp.server.domain.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "planos_manutencao_preventiva")
public class PlanoManutencaoPreventiva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ativo_id")
    private Ativo ativoAlvo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "espaco_id")
    private Espaco espaco;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "setor_destino_id", nullable = false)
    private Setor setorDestino;

    @Column(name = "periodicidade_dias", nullable = false)
    private int periodicidadeDias;

    @Column(name = "antecedencia_alerta_dias", nullable = false)
    private int antecedenciaAlertaDias = 7;

    @Column(name = "proxima_execucao", nullable = false)
    private LocalDate proximaExecucao;

    @Column(name = "ultima_geracao_em")
    private Instant ultimaGeracaoEm;

    @Column(nullable = false)
    private boolean ativo = true;

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public Ativo getAtivoAlvo() { return ativoAlvo; }
    public void setAtivoAlvo(Ativo ativoAlvo) { this.ativoAlvo = ativoAlvo; }
    public Espaco getEspaco() { return espaco; }
    public void setEspaco(Espaco espaco) { this.espaco = espaco; }
    public Setor getSetorDestino() { return setorDestino; }
    public void setSetorDestino(Setor setorDestino) { this.setorDestino = setorDestino; }
    public int getPeriodicidadeDias() { return periodicidadeDias; }
    public void setPeriodicidadeDias(int periodicidadeDias) { this.periodicidadeDias = periodicidadeDias; }
    public int getAntecedenciaAlertaDias() { return antecedenciaAlertaDias; }
    public void setAntecedenciaAlertaDias(int antecedenciaAlertaDias) { this.antecedenciaAlertaDias = antecedenciaAlertaDias; }
    public LocalDate getProximaExecucao() { return proximaExecucao; }
    public void setProximaExecucao(LocalDate proximaExecucao) { this.proximaExecucao = proximaExecucao; }
    public Instant getUltimaGeracaoEm() { return ultimaGeracaoEm; }
    public void setUltimaGeracaoEm(Instant ultimaGeracaoEm) { this.ultimaGeracaoEm = ultimaGeracaoEm; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}