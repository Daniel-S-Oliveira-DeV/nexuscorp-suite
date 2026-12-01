package br.com.nexuscorp.server.domain.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "macros_resposta")
public class MacroResposta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(unique = true, length = 40)
    private String atalho;

    @Column(nullable = false, columnDefinition = "text")
    private String conteudo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "setor_id")
    private Setor setor;

    @Column(nullable = false)
    private boolean ativo = true;

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getAtalho() { return atalho; }
    public void setAtalho(String atalho) { this.atalho = atalho; }
    public String getConteudo() { return conteudo; }
    public void setConteudo(String conteudo) { this.conteudo = conteudo; }
    public Setor getSetor() { return setor; }
    public void setSetor(Setor setor) { this.setor = setor; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}