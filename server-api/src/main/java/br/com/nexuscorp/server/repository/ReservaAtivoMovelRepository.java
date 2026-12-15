package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.ReservaAtivoMovel;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ReservaAtivoMovelRepository extends JpaRepository<ReservaAtivoMovel, Long> {

    @EntityGraph(attributePaths = "ativo")
    List<ReservaAtivoMovel> findByReservaIdAndAtivoReservaTrue(Long reservaId);

    @Query("""
            SELECT COUNT(ram) > 0 FROM ReservaAtivoMovel ram
            WHERE ram.ativo.id = :ativoId
              AND ram.ativoReserva = true
              AND ram.inicio < :fim
              AND ram.fim > :inicio
            """)
    boolean existeConflitoAtivoMovel(
            @Param("ativoId") Long ativoId,
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim
    );

    @EntityGraph(attributePaths = {"ativo", "reserva", "reserva.solicitante", "reserva.espaco"})
    @Query("""
            SELECT ram FROM ReservaAtivoMovel ram
            WHERE ram.ativoReserva = true
              AND ram.inicio <= :agora
              AND ram.fim > :agora
              AND ram.reserva.status IN (
                    br.com.nexuscorp.shared.enums.StatusReserva.CONFIRMADO,
                    br.com.nexuscorp.shared.enums.StatusReserva.EM_USO)
            """)
    List<ReservaAtivoMovel> findEmUsoAgora(@Param("agora") Instant agora);

    @Modifying
    @Query("UPDATE ReservaAtivoMovel ram SET ram.ativoReserva = false WHERE ram.reserva.id = :reservaId AND ram.ativoReserva = true")
    int desativarPorReserva(@Param("reservaId") Long reservaId);
}