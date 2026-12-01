package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.TipoAprovacaoEspaco;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "espacos")
public class Espaco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planta_id")
    private PlantaBaixa planta;

    @Column(nullable = false, unique = true, length = 40)
    private String codigo;

    @Column(name = "codigo_qr", nullable = false, unique = true)
    private UUID codigoQr;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 40)
    private String tipo;

    @Column(nullable = false)
    private Integer capacidade = 1;

    @Column(name = "pos_x", nullable = false)
    private Double posX = 0.0;

    @Column(name = "pos_y", nullable = false)
    private Double posY = 0.0;

    @Column(nullable = false)
    private Double largura = 120.0;

    @Column(nullable = false)
    private Double altura = 80.0;

    @Column(name = "exige_aprovacao", nullable = false)
    private boolean exigeAprovacao = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_aprovacao", nullable = false, length = 30)
    private TipoAprovacaoEspaco tipoAprovacao = TipoAprovacaoEspaco.LIVRE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "setor_aprovador_id")
    private Setor setorAprovador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cargo_aprovador_id")
    private Cargo cargoAprovador;

    @Column(name = "antecedencia_max_dias", nullable = false)
    private Integer antecedenciaMaxDias = 30;

    @Column(nullable = false)
    private boolean interditado = false;

    @Column(name = "motivo_interdicao", columnDefinition = "text")
    private String motivoInterdicao;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "recursos_fixos_tags", nullable = false, columnDefinition = "text[]")
    private List<String> recursosFixosTags = new ArrayList<>();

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
    public PlantaBaixa getPlanta() { return planta; }
    public void setPlanta(PlantaBaixa planta) { this.planta = planta; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public UUID getCodigoQr() { return codigoQr; }
    public void setCodigoQr(UUID codigoQr) { this.codigoQr = codigoQr; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Integer getCapacidade() { return capacidade; }
    public void setCapacidade(Integer capacidade) { this.capacidade = capacidade; }
    public Double getPosX() { return posX; }
    public void setPosX(Double posX) { this.posX = posX; }
    public Double getPosY() { return posY; }
    public void setPosY(Double posY) { this.posY = posY; }
    public Double getLargura() { return largura; }
    public void setLargura(Double largura) { this.largura = largura; }
    public Double getAltura() { return altura; }
    public void setAltura(Double altura) { this.altura = altura; }
    public boolean isExigeAprovacao() { return exigeAprovacao; }
    public void setExigeAprovacao(boolean exigeAprovacao) { this.exigeAprovacao = exigeAprovacao; }
    public TipoAprovacaoEspaco getTipoAprovacao() { return tipoAprovacao; }
    public void setTipoAprovacao(TipoAprovacaoEspaco tipoAprovacao) { this.tipoAprovacao = tipoAprovacao; }
    public Setor getSetorAprovador() { return setorAprovador; }
    public void setSetorAprovador(Setor setorAprovador) { this.setorAprovador = setorAprovador; }
    public Cargo getCargoAprovador() { return cargoAprovador; }
    public void setCargoAprovador(Cargo cargoAprovador) { this.cargoAprovador = cargoAprovador; }
    public Integer getAntecedenciaMaxDias() { return antecedenciaMaxDias; }
    public void setAntecedenciaMaxDias(Integer antecedenciaMaxDias) { this.antecedenciaMaxDias = antecedenciaMaxDias; }
    public boolean isInterditado() { return interditado; }
    public void setInterditado(boolean interditado) { this.interditado = interditado; }
    public String getMotivoInterdicao() { return motivoInterdicao; }
    public void setMotivoInterdicao(String motivoInterdicao) { this.motivoInterdicao = motivoInterdicao; }
    public List<String> getRecursosFixosTags() { return recursosFixosTags; }
    public void setRecursosFixosTags(List<String> recursosFixosTags) { this.recursosFixosTags = recursosFixosTags; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}