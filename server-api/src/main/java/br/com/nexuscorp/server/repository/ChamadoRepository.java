package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.Chamado;
import br.com.nexuscorp.shared.enums.OrigemChamado;
import br.com.nexuscorp.shared.enums.StatusChamado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {

    @Query(value = "SELECT nextval('chamados_codigo_seq')", nativeQuery = true)
    Long nextCodigoSequence();

    @EntityGraph(attributePaths = {"solicitante", "responsavel", "setorDestino", "espaco", "ativo"})
    Optional<Chamado> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"solicitante", "responsavel", "setorDestino", "espaco", "ativo"})
    @Query("""
            SELECT c FROM Chamado c
            WHERE (:somenteAbertos = false OR c.status NOT IN (
                    br.com.nexuscorp.shared.enums.StatusChamado.ENCERRADO,
                    br.com.nexuscorp.shared.enums.StatusChamado.CANCELADO))
              AND (:setorId IS NULL OR c.setorDestino.id = :setorId)
              AND (:responsavelId IS NULL OR c.responsavel.id = :responsavelId)
              AND (:solicitanteId IS NULL OR c.solicitante.id = :solicitanteId)
              AND (:semResponsavel = false OR c.responsavel IS NULL)
              AND (:somenteUrgentes = false OR c.prioridade IN (
                    br.com.nexuscorp.shared.enums.PrioridadeChamado.ALTA,
                    br.com.nexuscorp.shared.enums.PrioridadeChamado.CRITICA))
              AND (:status IS NULL OR c.status = :status)
              AND (CAST(:busca AS string) IS NULL
                   OR LOWER(c.codigo) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%'))
                   OR LOWER(c.titulo) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%')))
            """)
    Page<Chamado> pesquisarFila(
            @Param("busca") String busca,
            @Param("setorId") Long setorId,
            @Param("responsavelId") Long responsavelId,
            @Param("solicitanteId") Long solicitanteId,
            @Param("semResponsavel") boolean semResponsavel,
            @Param("somenteUrgentes") boolean somenteUrgentes,
            @Param("status") StatusChamado status,
            @Param("somenteAbertos") boolean somenteAbertos,
            Pageable pageable
    );

    long countByEspacoIdAndInterditarEspacoTrueAndStatusNotIn(Long espacoId, Collection<StatusChamado> statusesFinalizados);

    boolean existsByAtivoIdAndOrigemAndStatusNotIn(Long ativoId, OrigemChamado origem, Collection<StatusChamado> statusesFinalizados);

    @EntityGraph(attributePaths = {"solicitante", "espaco"})
    List<Chamado> findByStatusAndResolvidoEmBefore(StatusChamado status, Instant limite);
}