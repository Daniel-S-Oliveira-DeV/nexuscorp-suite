package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.EstadoAtivo;
import br.com.nexuscorp.shared.enums.TipoMobilidade;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "ativos")
public class Ativo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_patrimonio", nullable = false, unique = true, length = 60)
    private String codigoPatrimonio;

    @Column(name = "codigo_qr", nullable = false, unique = true)
    private UUID codigoQr;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 60)
    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_mobilidade", nullable = false, length = 20)
    private TipoMobilidade tipoMobilidade;

    @Column(length = 80)
    private String marca;

    @Column(length = 100)
    private String modelo;

    @Column(name = "numero_serie", length = 100)
    private String numeroSerie;

    @Column(name = "ip_fixo", length = 45)
    private String ipFixo;

    @Column(name = "porta_monitoramento")
    private Integer portaMonitoramento;

    @Column(name = "online_status", nullable = false)
    private boolean onlineStatus = true;

    @Column(name = "falhas_ping_consecutivas", nullable = false)
    private int falhasPingConsecutivas = 0;

    @Column(name = "ultimo_ping_em")
    private Instant ultimoPingEm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoAtivo estado = EstadoAtivo.OPERACIONAL;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "espaco_id")
    private Espaco espaco;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "setor_responsavel_id")
    private Setor setorResponsavel;

    @Column(name = "total_incidentes", nullable = false)
    private int totalIncidentes = 0;

    @Column(name = "data_aquisicao")
    private LocalDate dataAquisicao;

    @Column(columnDefinition = "text")
    private String observacoes;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @PrePersist
    protected void onCreate() {
        if (this.codigoQr == null) {
            this.codigoQr = UUID.randomUUID();
        }
        Instant now = Instant.now();
        this.criadoEm = now;
        this.atualizadoEm = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public String getCodigoPatrimonio() { return codigoPatrimonio; }
    public void setCodigoPatrimonio(String codigoPatrimonio) { this.codigoPatrimonio = codigoPatrimonio; }
    public UUID getCodigoQr() { return codigoQr; }
    public void setCodigoQr(UUID codigoQr) { this.codigoQr = codigoQr; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public TipoMobilidade getTipoMobilidade() { return tipoMobilidade; }
    public void setTipoMobilidade(TipoMobilidade tipoMobilidade) { this.tipoMobilidade = tipoMobilidade; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }
    public String getIpFixo() { return ipFixo; }
    public void setIpFixo(String ipFixo) { this.ipFixo = ipFixo; }
    public Integer getPortaMonitoramento() { return portaMonitoramento; }
    public void setPortaMonitoramento(Integer portaMonitoramento) { this.portaMonitoramento = portaMonitoramento; }
    public boolean isOnlineStatus() { return onlineStatus; }
    public void setOnlineStatus(boolean onlineStatus) { this.onlineStatus = onlineStatus; }
    public int getFalhasPingConsecutivas() { return falhasPingConsecutivas; }
    public void setFalhasPingConsecutivas(int falhasPingConsecutivas) { this.falhasPingConsecutivas = falhasPingConsecutivas; }
    public Instant getUltimoPingEm() { return ultimoPingEm; }
    public void setUltimoPingEm(Instant ultimoPingEm) { this.ultimoPingEm = ultimoPingEm; }
    public EstadoAtivo getEstado() { return estado; }
    public void setEstado(EstadoAtivo estado) { this.estado = estado; }
    public Espaco getEspaco() { return espaco; }
    public void setEspaco(Espaco espaco) { this.espaco = espaco; }
    public Setor getSetorResponsavel() { return setorResponsavel; }
    public void setSetorResponsavel(Setor setorResponsavel) { this.setorResponsavel = setorResponsavel; }
    public int getTotalIncidentes() { return totalIncidentes; }
    public void setTotalIncidentes(int totalIncidentes) { this.totalIncidentes = totalIncidentes; }
    public LocalDate getDataAquisicao() { return dataAquisicao; }
    public void setDataAquisicao(LocalDate dataAquisicao) { this.dataAquisicao = dataAquisicao; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}