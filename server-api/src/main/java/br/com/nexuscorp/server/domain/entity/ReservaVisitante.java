package br.com.nexuscorp.server.domain.entity;

import br.com.nexuscorp.shared.enums.StatusVisitante;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "reserva_visitantes")
public class ReservaVisitante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false)
    private Reserva reserva;

    @Column(name = "nome_completo", nullable = false, length = 150)
    private String nomeCompleto;

    @Column(nullable = false, length = 40)
    private String documento;

    @Column(length = 120)
    private String empresa;

    @Column(length = 150)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatusVisitante status = StatusVisitante.PRE_CADASTRADO;

    @Column(name = "chegada_em")
    private Instant chegadaEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recepcionista_id")
    private Usuario recepcionista;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public Reserva getReserva() { return reserva; }
    public void setReserva(Reserva reserva) { this.reserva = reserva; }
    public String getNomeCompleto() { return nomeCompleto; }
    public void setNomeCompleto(String nomeCompleto) { this.nomeCompleto = nomeCompleto; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getEmpresa() { return empresa; }
    public void setEmpresa(String empresa) { this.empresa = empresa; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public StatusVisitante getStatus() { return status; }
    public void setStatus(StatusVisitante status) { this.status = status; }
    public Instant getChegadaEm() { return chegadaEm; }
    public void setChegadaEm(Instant chegadaEm) { this.chegadaEm = chegadaEm; }
    public Usuario getRecepcionista() { return recepcionista; }
    public void setRecepcionista(Usuario recepcionista) { this.recepcionista = recepcionista; }
    public Instant getCriadoEm() { return criadoEm; }
}