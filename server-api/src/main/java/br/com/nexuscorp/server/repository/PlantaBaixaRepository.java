package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.PlantaBaixa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlantaBaixaRepository extends JpaRepository<PlantaBaixa, Long> {
    List<PlantaBaixa> findAllByAtivoTrueOrderByBlocoAscAndarAscNomeAsc();
}