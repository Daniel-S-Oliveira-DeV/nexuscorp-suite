package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.EmprestimoAtivo;
import br.com.nexuscorp.shared.enums.StatusEmprestimo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmprestimoAtivoRepository extends JpaRepository<EmprestimoAtivo, Long> {

    @EntityGraph(attributePaths = {"ativo", "usuarioSolicitante", "usuarioEntrega", "usuarioRecebimento"})
    Optional<EmprestimoAtivo> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"ativo", "usuarioSolicitante", "usuarioEntrega", "usuarioRecebimento"})
    Page<EmprestimoAtivo> findAllByOrderByRetiradoEmDesc(Pageable pageable);

    boolean existsByAtivoIdAndStatusIn(Long ativoId, Collection<StatusEmprestimo> statuses);

    @EntityGraph(attributePaths = {"ativo", "usuarioSolicitante", "usuarioEntrega"})
    List<EmprestimoAtivo> findByStatusInAndPrevistoDevolucaoEmBefore(
            Collection<StatusEmprestimo> statuses,
            Instant agora
    );
}