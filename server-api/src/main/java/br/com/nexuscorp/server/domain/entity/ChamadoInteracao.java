package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.TipoInteracaoChamado;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "chamado_interacoes")
public class ChamadoInteracao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chamado_id", nullable = false)
    private Chamado chamado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private TipoInteracaoChamado tipo;

    @Column(nullable = false, columnDefinition = "text")
    private String conteudo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public Chamado getChamado() { return chamado; }
    public void setChamado(Chamado chamado) { this.chamado = chamado; }
    public Usuario getAutor() { return autor; }
    public void setAutor(Usuario autor) { this.autor = autor; }
    public TipoInteracaoChamado getTipo() { return tipo; }
    public void setTipo(TipoInteracaoChamado tipo) { this.tipo = tipo; }
    public String getConteudo() { return conteudo; }
    public void setConteudo(String conteudo) { this.conteudo = conteudo; }
    public Instant getCriadoEm() { return criadoEm; }
}