package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.Espaco;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EspacoRepository extends JpaRepository<Espaco, Long> {

    List<Espaco> findAllByAtivoTrueOrderByNomeAsc();

    List<Espaco> findAllByPlantaIdAndAtivoTrueOrderByNomeAsc(Long plantaId);

    Optional<Espaco> findByCodigoQr(UUID codigoQr);

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    @Query(value = """
            SELECT DISTINCT u.login
            FROM reservas r
            JOIN usuarios u ON u.id = r.solicitante_id
            WHERE r.espaco_id = :espacoId
              AND r.status IN ('PENDENTE_APROVACAO', 'CONFIRMADO', 'EM_USO')
              AND r.fim > NOW()
            """, nativeQuery = true)
    List<String> findLoginsComReservasAfetadas(@Param("espacoId") Long espacoId);
}