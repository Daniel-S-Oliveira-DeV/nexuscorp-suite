package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.ReservaVistoria;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservaVistoriaRepository extends JpaRepository<ReservaVistoria, Long> {

    @EntityGraph(attributePaths = {"realizadoPor", "chamadoGerado"})
    List<ReservaVistoria> findByReservaIdOrderByCriadoEmAsc(Long reservaId);
}