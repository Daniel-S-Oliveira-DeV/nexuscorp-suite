package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.Reserva;
import br.com.nexuscorp.shared.enums.StatusReserva;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    @Query(value = "SELECT nextval('reservas_codigo_seq')", nativeQuery = true)
    Long nextCodigoSequence();

    @EntityGraph(attributePaths = {"espaco", "solicitante", "aprovadorDesignado", "aprovadoPor"})
    Optional<Reserva> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"espaco", "solicitante", "aprovadorDesignado", "aprovadoPor"})
    List<Reserva> findBySerieRecorrenciaIdOrderByInicioAsc(UUID serieRecorrenciaId);

    @EntityGraph(attributePaths = {"espaco", "solicitante"})
    @Query("""
            SELECT r FROM Reserva r
            WHERE r.status IN :statusesAtivos
              AND r.inicio < :fim
              AND r.fim > :inicio
            ORDER BY r.inicio ASC
            """)
    List<Reserva> findAtivasNoPeriodo(
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim,
            @Param("statusesAtivos") Collection<StatusReserva> statusesAtivos
    );

    @Query("""
            SELECT COUNT(r) > 0 FROM Reserva r
            WHERE r.espaco.id = :espacoId
              AND r.status IN :statusesAtivos
              AND r.inicio < :fim
              AND r.fim > :inicio
            """)
    boolean existeConflitoNoIntervalo(
            @Param("espacoId") Long espacoId,
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim,
            @Param("statusesAtivos") Collection<StatusReserva> statusesAtivos
    );

    @EntityGraph(attributePaths = {"espaco", "solicitante", "aprovadorDesignado", "aprovadoPor"})
    @Query("""
            SELECT r FROM Reserva r
            WHERE (:espacoId IS NULL OR r.espaco.id = :espacoId)
              AND (:solicitanteId IS NULL OR r.solicitante.id = :solicitanteId)
              AND (:status IS NULL OR r.status = :status)
              AND (:inicioDe IS NULL OR r.fim > :inicioDe)
              AND (:fimAte IS NULL OR r.inicio < :fimAte)
            ORDER BY r.inicio DESC
            """)
    Page<Reserva> pesquisar(
            @Param("espacoId") Long espacoId,
            @Param("solicitanteId") Long solicitanteId,
            @Param("status") StatusReserva status,
            @Param("inicioDe") Instant inicioDe,
            @Param("fimAte") Instant fimAte,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"espaco", "solicitante", "aprovadorDesignado"})
    @Query("""
            SELECT r FROM Reserva r
            WHERE r.status = br.com.nexuscorp.shared.enums.StatusReserva.PENDENTE_APROVACAO
              AND (:aprovadorId IS NULL OR r.aprovadorDesignado.id = :aprovadorId)
            ORDER BY r.inicio ASC
            """)
    List<Reserva> findPendentesAprovacao(@Param("aprovadorId") Long aprovadorId);

    @EntityGraph(attributePaths = {"espaco", "solicitante"})
    @Query("""
            SELECT r FROM Reserva r
            WHERE r.status = br.com.nexuscorp.shared.enums.StatusReserva.CONFIRMADO
              AND r.checkinEm IS NULL
              AND r.inicio <= :limiteNoShow
            """)
    List<Reserva> findConfirmadasParaNoShow(@Param("limiteNoShow") Instant limiteNoShow);

    @Query(value = """
            SELECT u.id FROM usuarios u
            JOIN cargos c ON c.id = u.cargo_id
            LEFT JOIN cargo_permissoes cp ON cp.cargo_id = c.id
            LEFT JOIN permissoes p ON p.id = cp.permissao_id AND p.codigo = 'SALA_APROVAR'
            WHERE u.ativo = TRUE
              AND u.setor_id = :setorId
              AND p.id IS NOT NULL
            ORDER BY u.id ASC
            LIMIT 1
            """, nativeQuery = true)
    Optional<Long> findPrimeiroAprovadorDoSetor(@Param("setorId") Long setorId);

    @Query(value = """
            SELECT u.id FROM usuarios u
            WHERE u.ativo = TRUE
              AND u.cargo_id = :cargoId
            ORDER BY u.id ASC
            LIMIT 1
            """, nativeQuery = true)
    Optional<Long> findPrimeiroUsuarioDoCargo(@Param("cargoId") Long cargoId);
}