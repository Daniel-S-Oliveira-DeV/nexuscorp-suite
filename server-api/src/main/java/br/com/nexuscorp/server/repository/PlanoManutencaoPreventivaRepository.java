package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.PlanoManutencaoPreventiva;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PlanoManutencaoPreventivaRepository extends JpaRepository<PlanoManutencaoPreventiva, Long> {

    @EntityGraph(attributePaths = {"ativoAlvo", "espaco", "setorDestino"})
    List<PlanoManutencaoPreventiva> findAllByAtivoTrueOrderByProximaExecucaoAsc();

    @Query(value = """
            SELECT * FROM planos_manutencao_preventiva
            WHERE ativo = TRUE
              AND proxima_execucao <= (CURRENT_DATE + antecedencia_alerta_dias)
            """, nativeQuery = true)
    List<PlanoManutencaoPreventiva> findPlanosVencendo();
}