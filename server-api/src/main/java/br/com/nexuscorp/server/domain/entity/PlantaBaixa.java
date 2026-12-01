package br.com.nexuscorp.server.domain.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "plantas_baixas")
public class PlantaBaixa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 60)
    private String bloco;

    @Column(nullable = false, length = 40)
    private String andar;

    @Column(name = "imagem_path", length = 500)
    private String imagemPath;

    @Column(name = "largura_px", nullable = false)
    private Integer larguraPx = 1200;

    @Column(name = "altura_px", nullable = false)
    private Integer alturaPx = 800;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getBloco() { return bloco; }
    public void setBloco(String bloco) { this.bloco = bloco; }
    public String getAndar() { return andar; }
    public void setAndar(String andar) { this.andar = andar; }
    public String getImagemPath() { return imagemPath; }
    public void setImagemPath(String imagemPath) { this.imagemPath = imagemPath; }
    public Integer getLarguraPx() { return larguraPx; }
    public void setLarguraPx(Integer larguraPx) { this.larguraPx = larguraPx; }
    public Integer getAlturaPx() { return alturaPx; }
    public void setAlturaPx(Integer alturaPx) { this.alturaPx = alturaPx; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Instant getCriadoEm() { return criadoEm; }
}