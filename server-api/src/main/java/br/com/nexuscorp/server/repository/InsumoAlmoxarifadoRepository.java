package br.com.nexuscorp.server.repository;

import br.com.nexuscorp.server.domain.entity.InsumoAlmoxarifado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface InsumoAlmoxarifadoRepository extends JpaRepository<InsumoAlmoxarifado, Long> {
    List<InsumoAlmoxarifado> findAllByAtivoTrueOrderByNomeAsc();
    boolean existsByCodigoSkuIgnoreCase(String codigoSku);
    boolean existsByCodigoSkuIgnoreCaseAndIdNot(String codigoSku, Long id);

    @Query("SELECT i FROM InsumoAlmoxarifado i WHERE i.ativo = true AND i.quantidadeAtual <= i.estoqueMinimo ORDER BY i.nome ASC")
    List<InsumoAlmoxarifado> findAbaixoDoMinimo();
}