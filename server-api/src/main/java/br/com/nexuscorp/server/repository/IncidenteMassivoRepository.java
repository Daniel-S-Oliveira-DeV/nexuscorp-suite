package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.IncidenteMassivo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidenteMassivoRepository extends JpaRepository<IncidenteMassivo, Long> {

    @EntityGraph(attributePaths = "criadoPor")
    List<IncidenteMassivo> findAllByAtivoTrueOrderByCriadoEmDesc();

    @EntityGraph(attributePaths = "criadoPor")
    List<IncidenteMassivo> findAllByOrderByCriadoEmDesc();
}