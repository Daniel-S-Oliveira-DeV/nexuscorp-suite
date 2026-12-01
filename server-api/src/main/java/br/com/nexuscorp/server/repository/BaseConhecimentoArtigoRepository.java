package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.BaseConhecimentoArtigo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BaseConhecimentoArtigoRepository extends JpaRepository<BaseConhecimentoArtigo, Long> {

    @EntityGraph(attributePaths = {"setor", "autor"})
    List<BaseConhecimentoArtigo> findAllByAtivoTrueOrderByVotosUteisDescVisualizacoesDesc();

    @Query(value = """
            SELECT * FROM base_conhecimento_artigos
            WHERE ativo = TRUE
              AND (
                  to_tsvector('portuguese', translate(LOWER(
                      titulo || ' ' || COALESCE(resumo, '') || ' ' || conteudo || ' ' || array_to_string(palavras_chave, ' ')
                  ), 'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc'))
                  @@ plainto_tsquery('portuguese', translate(LOWER(:termo), 'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc'))
                  OR translate(LOWER(titulo), 'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc')
                     LIKE CONCAT('%', translate(LOWER(:termo), 'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc'), '%')
              )
            ORDER BY ts_rank(
                  to_tsvector('portuguese', translate(LOWER(
                      titulo || ' ' || COALESCE(resumo, '') || ' ' || conteudo || ' ' || array_to_string(palavras_chave, ' ')
                  ), 'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc')),
                  plainto_tsquery('portuguese', translate(LOWER(:termo), 'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc'))
            ) DESC, votos_uteis DESC
            LIMIT :limite
            """, nativeQuery = true)
    List<BaseConhecimentoArtigo> sugerirPorTexto(@Param("termo") String termo, @Param("limite") int limite);
}