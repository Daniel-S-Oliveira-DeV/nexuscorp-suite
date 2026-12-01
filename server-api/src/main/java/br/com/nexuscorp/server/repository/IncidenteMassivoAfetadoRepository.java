package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.IncidenteMassivoAfetado;
import br.com.nexuscorp.server.domain.entity.IncidenteMassivoAfetadoId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IncidenteMassivoAfetadoRepository extends JpaRepository<IncidenteMassivoAfetado, IncidenteMassivoAfetadoId> {

    long countByIdIncidenteId(Long incidenteId);

    boolean existsByIdIncidenteIdAndIdUsuarioId(Long incidenteId, Long usuarioId);

    @Query("SELECT a.usuario.login FROM IncidenteMassivoAfetado a WHERE a.id.incidenteId = :incidenteId")
    List<String> findLoginsAfetados(@Param("incidenteId") Long incidenteId);
}