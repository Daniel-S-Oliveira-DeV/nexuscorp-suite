package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.Ativo;
import br.com.nexuscorp.shared.enums.EstadoAtivo;
import br.com.nexuscorp.shared.enums.TipoMobilidade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AtivoRepository extends JpaRepository<Ativo, Long> {

    @EntityGraph(attributePaths = {"espaco", "setorResponsavel"})
    Optional<Ativo> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"espaco", "setorResponsavel"})
    Optional<Ativo> findByCodigoQr(UUID codigoQr);

    @EntityGraph(attributePaths = {"espaco", "setorResponsavel"})
    Optional<Ativo> findByCodigoPatrimonioIgnoreCase(String codigoPatrimonio);

    boolean existsByCodigoPatrimonioIgnoreCase(String codigoPatrimonio);

    boolean existsByCodigoPatrimonioIgnoreCaseAndIdNot(String codigoPatrimonio, Long id);

    @EntityGraph(attributePaths = {"espaco", "setorResponsavel"})
    @Query("""
            SELECT a FROM Ativo a
            WHERE a.ativo = true
              AND (:tipo IS NULL OR a.tipoMobilidade = :tipo)
              AND (:estado IS NULL OR a.estado = :estado)
              AND (:espacoId IS NULL OR a.espaco.id = :espacoId)
              AND (CAST(:busca AS string) IS NULL
                   OR LOWER(a.nome) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%'))
                   OR LOWER(a.codigoPatrimonio) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%'))
                   OR LOWER(COALESCE(a.modelo, '')) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%')))
            """)
    Page<Ativo> pesquisar(
            @Param("busca") String busca,
            @Param("tipo") TipoMobilidade tipo,
            @Param("estado") EstadoAtivo estado,
            @Param("espacoId") Long espacoId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"espaco", "setorResponsavel"})
    @Query("""
            SELECT a FROM Ativo a
            WHERE a.ativo = true
              AND a.ipFixo IS NOT NULL
              AND a.ipFixo <> ''
              AND a.estado <> br.com.nexuscorp.shared.enums.EstadoAtivo.BAIXADO
            """)
    List<Ativo> findAllParaWatchdog();
}