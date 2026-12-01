package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.ChamadoMovimentacaoInsumo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChamadoMovimentacaoInsumoRepository extends JpaRepository<ChamadoMovimentacaoInsumo, Long> {

    @EntityGraph(attributePaths = {"insumo", "tecnico"})
    List<ChamadoMovimentacaoInsumo> findByChamadoIdOrderByCriadoEmAsc(Long chamadoId);
}