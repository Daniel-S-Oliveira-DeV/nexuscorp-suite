package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.ChamadoAnexo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChamadoAnexoRepository extends JpaRepository<ChamadoAnexo, Long> {

    @EntityGraph(attributePaths = "enviadoPor")
    List<ChamadoAnexo> findByChamadoIdOrderByCriadoEmAsc(Long chamadoId);
}