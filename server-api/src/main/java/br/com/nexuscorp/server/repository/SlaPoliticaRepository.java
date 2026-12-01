package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.SlaPolitica;
import br.com.nexuscorp.shared.enums.PrioridadeChamado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlaPoliticaRepository extends JpaRepository<SlaPolitica, Long> {
    Optional<SlaPolitica> findByPrioridade(PrioridadeChamado prioridade);
}