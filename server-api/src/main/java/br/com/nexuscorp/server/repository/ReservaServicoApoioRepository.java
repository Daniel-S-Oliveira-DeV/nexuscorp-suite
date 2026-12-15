package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.ReservaServicoApoio;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservaServicoApoioRepository extends JpaRepository<ReservaServicoApoio, Long> {

    @EntityGraph(attributePaths = {"setorResponsavel", "chamadoGerado"})
    List<ReservaServicoApoio> findByReservaIdOrderByIdAsc(Long reservaId);
}