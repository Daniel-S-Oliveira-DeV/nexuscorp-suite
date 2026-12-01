package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.TemaUi;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, unique = true, length = 80)
    private String login;

    @Column(name = "senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @Column(unique = true, length = 40)
    private String matricula;

    @Column(length = 30)
    private String telefone;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "setor_id", nullable = false)
    private Setor setor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cargo_id", nullable = false)
    private Cargo cargo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gestor_id")
    private Usuario gestor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "substituto_id")
    private Usuario substituto;

    @Column(name = "delegacao_inicio")
    private Instant delegacaoInicio;

    @Column(name = "delegacao_fim")
    private Instant delegacaoFim;

    @Enumerated(EnumType.STRING)
    @Column(name = "tema_preferido", nullable = false, length = 20)
    private TemaUi temaPreferido = TemaUi.PRIMER_LIGHT;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "ultimo_login_em")
    private Instant ultimoLoginEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.criadoEm = now;
        this.atualizadoEm = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = Instant.now();
    }

    public boolean possuiDelegacaoAtivaEm(Instant momento) {
        return substituto != null
                && delegacaoInicio != null
                && delegacaoFim != null
                && !momento.isBefore(delegacaoInicio)
                && !momento.isAfter(delegacaoFim)
                && substituto.isAtivo();
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getSenhaHash() { return senhaHash; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }
    public String getMatricula() { return matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public Setor getSetor() { return setor; }
    public void setSetor(Setor setor) { this.setor = setor; }
    public Cargo getCargo() { return cargo; }
    public void setCargo(Cargo cargo) { this.cargo = cargo; }
    public Usuario getGestor() { return gestor; }
    public void setGestor(Usuario gestor) { this.gestor = gestor; }
    public Usuario getSubstituto() { return substituto; }
    public void setSubstituto(Usuario substituto) { this.substituto = substituto; }
    public Instant getDelegacaoInicio() { return delegacaoInicio; }
    public void setDelegacaoInicio(Instant delegacaoInicio) { this.delegacaoInicio = delegacaoInicio; }
    public Instant getDelegacaoFim() { return delegacaoFim; }
    public void setDelegacaoFim(Instant delegacaoFim) { this.delegacaoFim = delegacaoFim; }
    public TemaUi getTemaPreferido() { return temaPreferido; }
    public void setTemaPreferido(TemaUi temaPreferido) { this.temaPreferido = temaPreferido; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Instant getUltimoLoginEm() { return ultimoLoginEm; }
    public void setUltimoLoginEm(Instant ultimoLoginEm) { this.ultimoLoginEm = ultimoLoginEm; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}