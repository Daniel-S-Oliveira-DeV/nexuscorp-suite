package br.com.nexuscorp.server.domain.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "insumos_almoxarifado")
public class InsumoAlmoxarifado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_sku", nullable = false, unique = true, length = 50)
    private String codigoSku;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 60)
    private String categoria;

    @Column(name = "unidade_medida", nullable = false, length = 20)
    private String unidadeMedida = "UN";

    @Column(name = "quantidade_atual", nullable = false)
    private int quantidadeAtual = 0;

    @Column(name = "estoque_minimo", nullable = false)
    private int estoqueMinimo = 5;

    @Column(name = "requisicao_compras_aberta", nullable = false)
    private boolean requisicaoComprasAberta = false;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @PrePersist
    @PreUpdate
    protected void onTouch() {
        this.atualizadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public String getCodigoSku() { return codigoSku; }
    public void setCodigoSku(String codigoSku) { this.codigoSku = codigoSku; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getUnidadeMedida() { return unidadeMedida; }
    public void setUnidadeMedida(String unidadeMedida) { this.unidadeMedida = unidadeMedida; }
    public int getQuantidadeAtual() { return quantidadeAtual; }
    public void setQuantidadeAtual(int quantidadeAtual) { this.quantidadeAtual = quantidadeAtual; }
    public int getEstoqueMinimo() { return estoqueMinimo; }
    public void setEstoqueMinimo(int estoqueMinimo) { this.estoqueMinimo = estoqueMinimo; }
    public boolean isRequisicaoComprasAberta() { return requisicaoComprasAberta; }
    public void setRequisicaoComprasAberta(boolean requisicaoComprasAberta) { this.requisicaoComprasAberta = requisicaoComprasAberta; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}