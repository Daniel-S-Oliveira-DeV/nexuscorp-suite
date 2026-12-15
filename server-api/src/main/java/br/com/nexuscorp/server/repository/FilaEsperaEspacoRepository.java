package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.FilaEsperaEspaco;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface FilaEsperaEspacoRepository extends JpaRepository<FilaEsperaEspaco, Long> {

    @EntityGraph(attributePaths = {"espaco", "usuario"})
    @Query("""
            SELECT f FROM FilaEsperaEspaco f
            WHERE f.espaco.id = :espacoId
              AND f.status = br.com.nexuscorp.shared.enums.StatusWaitlist.AGUARDANDO
              AND f.inicioDesejado < :fimLiberado
              AND f.fimDesejado > :inicioLiberado
            ORDER BY f.criadoEm ASC
            """)
    List<FilaEsperaEspaco> findProximosElegiveis(
            @Param("espacoId") Long espacoId,
            @Param("inicioLiberado") Instant inicioLiberado,
            @Param("fimLiberado") Instant fimLiberado
    );

    @EntityGraph(attributePaths = {"espaco", "usuario"})
    List<FilaEsperaEspaco> findByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);

    @EntityGraph(attributePaths = {"espaco", "usuario"})
    List<FilaEsperaEspaco> findByEspacoIdOrderByCriadoEmAsc(Long espacoId);
}