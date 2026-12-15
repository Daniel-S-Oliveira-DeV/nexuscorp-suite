package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.ReservaVisitante;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ReservaVisitanteRepository extends JpaRepository<ReservaVisitante, Long> {

    @EntityGraph(attributePaths = {"reserva", "reserva.espaco", "reserva.solicitante", "recepcionista"})
    Optional<ReservaVisitante> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"reserva", "reserva.espaco", "reserva.solicitante", "recepcionista"})
    List<ReservaVisitante> findByReservaIdOrderByNomeCompletoAsc(Long reservaId);

    @EntityGraph(attributePaths = {"reserva", "reserva.espaco", "reserva.solicitante", "recepcionista"})
    @Query("""
            SELECT v FROM ReservaVisitante v
            WHERE v.reserva.inicio >= :inicioDia
              AND v.reserva.inicio < :fimDia
              AND v.reserva.status IN (
                    br.com.nexuscorp.shared.enums.StatusReserva.PENDENTE_APROVACAO,
                    br.com.nexuscorp.shared.enums.StatusReserva.CONFIRMADO,
                    br.com.nexuscorp.shared.enums.StatusReserva.EM_USO)
              AND (CAST(:busca AS string) IS NULL
                   OR LOWER(v.nomeCompleto) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%'))
                   OR LOWER(v.documento) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%'))
                   OR LOWER(COALESCE(v.empresa, '')) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%')))
            ORDER BY v.reserva.inicio ASC, v.nomeCompleto ASC
            """)
    List<ReservaVisitante> findAgendaRecepcao(
            @Param("inicioDia") Instant inicioDia,
            @Param("fimDia") Instant fimDia,
            @Param("busca") String busca
    );
}