package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = {"setor", "cargo", "cargo.permissoes", "gestor", "substituto"})
    Optional<Usuario> findDetailedByLoginIgnoreCase(String login);

    @EntityGraph(attributePaths = {"setor", "cargo", "cargo.permissoes", "gestor", "substituto"})
    Optional<Usuario> findDetailedById(Long id);

    boolean existsByLoginIgnoreCase(String login);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @EntityGraph(attributePaths = {"setor", "cargo", "gestor", "substituto"})
    @Query("""
            SELECT u FROM Usuario u
            WHERE (:somenteAtivos = false OR u.ativo = true)
              AND (:setorId IS NULL OR u.setor.id = :setorId)
              AND (CAST(:busca AS string) IS NULL
                   OR LOWER(u.nome) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%'))
                   OR LOWER(u.login) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', CAST(:busca AS string), '%')))
            """)
    Page<Usuario> pesquisar(
            @Param("busca") String busca,
            @Param("setorId") Long setorId,
            @Param("somenteAtivos") boolean somenteAtivos,
            Pageable pageable
    );
}