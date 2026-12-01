package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.UsuarioPermissaoOverride;
import br.com.nexuscorp.server.domain.entity.UsuarioPermissaoOverrideId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UsuarioPermissaoOverrideRepository extends JpaRepository<UsuarioPermissaoOverride, UsuarioPermissaoOverrideId> {

    @EntityGraph(attributePaths = "permissao")
    List<UsuarioPermissaoOverride> findByUsuarioId(Long usuarioId);
}