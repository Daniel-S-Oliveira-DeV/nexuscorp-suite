package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.Cargo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CargoRepository extends JpaRepository<Cargo, Long> {

    @EntityGraph(attributePaths = "permissoes")
    List<Cargo> findAllByAtivoTrueOrderByNomeAsc();

    @EntityGraph(attributePaths = "permissoes")
    Optional<Cargo> findWithPermissoesById(Long id);

    boolean existsByNomeIgnoreCase(String nome);
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}