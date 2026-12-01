package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.ChamadoInteracao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChamadoInteracaoRepository extends JpaRepository<ChamadoInteracao, Long> {

    @EntityGraph(attributePaths = "autor")
    List<ChamadoInteracao> findByChamadoIdOrderByCriadoEmAsc(Long chamadoId);
}