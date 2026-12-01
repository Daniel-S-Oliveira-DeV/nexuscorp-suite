package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.Setor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SetorRepository extends JpaRepository<Setor, Long> {
    List<Setor> findAllByAtivoTrueOrderByNomeAsc();
    Optional<Setor> findBySiglaIgnoreCase(String sigla);
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
    boolean existsBySiglaIgnoreCaseAndIdNot(String sigla, Long id);
}