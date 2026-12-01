package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (CAST(:entidade AS string) IS NULL OR UPPER(a.entidade) = UPPER(CAST(:entidade AS string)))
              AND (CAST(:entidadeId AS string) IS NULL OR a.entidadeId = CAST(:entidadeId AS string))
              AND (:usuarioId IS NULL OR a.usuarioId = :usuarioId)
            ORDER BY a.criadoEm DESC
            """)
    Page<AuditLog> pesquisar(
            @Param("entidade") String entidade,
            @Param("entidadeId") String entidadeId,
            @Param("usuarioId") Long usuarioId,
            Pageable pageable
    );
}