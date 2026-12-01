package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.Permissao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PermissaoRepository extends JpaRepository<Permissao, Long> {
    List<Permissao> findAllByOrderByModuloAscCodigoAsc();
    Optional<Permissao> findByCodigo(String codigo);
}