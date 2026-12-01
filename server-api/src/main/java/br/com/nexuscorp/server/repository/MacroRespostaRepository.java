package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.MacroResposta;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MacroRespostaRepository extends JpaRepository<MacroResposta, Long> {

    @EntityGraph(attributePaths = "setor")
    @Query("SELECT m FROM MacroResposta m WHERE m.ativo = true AND (:setorId IS NULL OR m.setor IS NULL OR m.setor.id = :setorId) ORDER BY m.titulo ASC")
    List<MacroResposta> findDisponiveisParaSetor(@Param("setorId") Long setorId);
}