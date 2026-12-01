package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.audit.AuditContext;
import br.com.nexuscorp.server.audit.Auditable;
import br.com.nexuscorp.server.domain.entity.*;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.exception.ConflictException;
import br.com.nexuscorp.server.exception.ResourceNotFoundException;
import br.com.nexuscorp.server.repository.*;
import br.com.nexuscorp.server.security.NexusUserDetails;
import br.com.nexuscorp.server.security.SecurityUtils;
import br.com.nexuscorp.shared.dto.CmdbContracts.*;
import br.com.nexuscorp.shared.enums.OrigemChamado;
import br.com.nexuscorp.shared.enums.PrioridadeChamado;
import br.com.nexuscorp.shared.enums.TipoChamado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AlmoxarifadoService {

    private final InsumoAlmoxarifadoRepository insumoRepository;
    private final ChamadoMovimentacaoInsumoRepository movimentacaoRepository;
    private final ChamadoRepository chamadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final SetorRepository setorRepository;
    private final ChamadoService chamadoService;

    public AlmoxarifadoService(
            InsumoAlmoxarifadoRepository insumoRepository,
            ChamadoMovimentacaoInsumoRepository movimentacaoRepository,
            ChamadoRepository chamadoRepository,
            UsuarioRepository usuarioRepository,
            SetorRepository setorRepository,
            ChamadoService chamadoService
    ) {
        this.insumoRepository = insumoRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.chamadoRepository = chamadoRepository;
        this.usuarioRepository = usuarioRepository;
        this.setorRepository = setorRepository;
        this.chamadoService = chamadoService;
    }

    @Transactional(readOnly = true)
    public List<InsumoResponse> listarAtivos() {
        return insumoRepository.findAllByAtivoTrueOrderByNomeAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<InsumoResponse> listarAbaixoDoMinimo() {
        return insumoRepository.findAbaixoDoMinimo().stream().map(this::toResponse).toList();
    }

    @Transactional
    @Auditable(acao = "CRIAR", entidade = "InsumoAlmoxarifado")
    public InsumoResponse criar(InsumoRequest req) {
        String sku = req.codigoSku().trim().toUpperCase();
        if (insumoRepository.existsByCodigoSkuIgnoreCase(sku)) {
            throw new ConflictException("SKU_DUPLICADO", "Já existe um insumo com o SKU " + sku);
        }
        InsumoAlmoxarifado insumo = new InsumoAlmoxarifado();
        insumo.setCodigoSku(sku);
        insumo.setNome(req.nome().trim());
        insumo.setCategoria(req.categoria().trim());
        insumo.setUnidadeMedida(req.unidadeMedida().trim().toUpperCase());
        insumo.setQuantidadeAtual(req.quantidadeAtual());
        insumo.setEstoqueMinimo(req.estoqueMinimo());
        insumo.setAtivo(true);
        return toResponse(insumoRepository.save(insumo));
    }

    @Transactional
    @Auditable(acao = "ATUALIZAR", entidade = "InsumoAlmoxarifado")
    public InsumoResponse atualizar(Long id, InsumoRequest req) {
        InsumoAlmoxarifado insumo = buscarEntidade(id);
        AuditContext.capturarEstadoAnterior(id, toResponse(insumo));

        String sku = req.codigoSku().trim().toUpperCase();
        if (insumoRepository.existsByCodigoSkuIgnoreCaseAndIdNot(sku, id)) {
            throw new ConflictException("SKU_DUPLICADO", "Já existe outro insumo com o SKU " + sku);
        }

        insumo.setCodigoSku(sku);
        insumo.setNome(req.nome().trim());
        insumo.setCategoria(req.categoria().trim());
        insumo.setUnidadeMedida(req.unidadeMedida().trim().toUpperCase());
        insumo.setQuantidadeAtual(req.quantidadeAtual());
        insumo.setEstoqueMinimo(req.estoqueMinimo());
        if (insumo.getQuantidadeAtual() > insumo.getEstoqueMinimo()) {
            insumo.setRequisicaoComprasAberta(false);
        }
        return toResponse(insumoRepository.save(insumo));
    }

    @Transactional
    @Auditable(acao = "REPOR_ESTOQUE", entidade = "InsumoAlmoxarifado")
    public InsumoResponse reporEstoque(Long id, InsumoReposicaoRequest req) {
        InsumoAlmoxarifado insumo = buscarEntidade(id);
        AuditContext.capturarEstadoAnterior(id, toResponse(insumo));

        insumo.setQuantidadeAtual(insumo.getQuantidadeAtual() + req.quantidade());
        if (insumo.getQuantidadeAtual() > insumo.getEstoqueMinimo()) {
            insumo.setRequisicaoComprasAberta(false);
        }
        return toResponse(insumoRepository.save(insumo));
    }

    @Transactional
    @Auditable(acao = "BAIXAR_INSUMO_CHAMADO", entidade = "ChamadoMovimentacaoInsumo")
    public InsumoResponse darBaixaEmChamado(Long chamadoId, BaixaInsumoRequest req) {
        NexusUserDetails current = SecurityUtils.requireCurrentUser();
        Chamado chamado = chamadoRepository.findDetailedById(chamadoId)
                .orElseThrow(() -> new ResourceNotFoundException("Chamado não encontrado: ID " + chamadoId));
        chamadoService.validarTravaSetorialPublica(chamado, current);

        InsumoAlmoxarifado insumo = buscarEntidade(req.insumoId());
        if (insumo.getQuantidadeAtual() < req.quantidade()) {
            throw new BusinessException(
                    "ESTOQUE_INSUFICIENTE",
                    "Saldo insuficiente para " + insumo.getNome() + ". Disponível: " + insumo.getQuantidadeAtual()
            );
        }

        Usuario tecnico = usuarioRepository.findById(current.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Técnico não encontrado."));

        insumo.setQuantidadeAtual(insumo.getQuantidadeAtual() - req.quantidade());

        ChamadoMovimentacaoInsumo mov = new ChamadoMovimentacaoInsumo();
        mov.setChamado(chamado);
        mov.setInsumo(insumo);
        mov.setQuantidade(req.quantidade());
        mov.setTecnico(tecnico);
        movimentacaoRepository.save(mov);

        chamadoService.registrarInteracaoSistemaPublica(
                chamado, tecnico,
                "Baixa de almoxarifado: " + req.quantidade() + " " + insumo.getUnidadeMedida() + " de " + insumo.getNome() + " (" + insumo.getCodigoSku() + ")."
        );

        // Atingiu estoque mínimo -> dispara requisição automática para Compras
        if (insumo.getQuantidadeAtual() <= insumo.getEstoqueMinimo() && !insumo.isRequisicaoComprasAberta()) {
            setorRepository.findBySiglaIgnoreCase("COMPRAS").ifPresent(setorCompras -> {
                chamadoService.abrirAutomatico(
                        TipoChamado.REQUISICAO,
                        "Reposição de Estoque Mínimo: " + insumo.getNome() + " (" + insumo.getCodigoSku() + ")",
                        "O insumo atingiu o estoque mínimo após baixa no chamado " + chamado.getCodigo()
                                + ". Saldo atual: " + insumo.getQuantidadeAtual() + " " + insumo.getUnidadeMedida()
                                + " | Estoque mínimo configurado: " + insumo.getEstoqueMinimo() + ".",
                        PrioridadeChamado.ALTA,
                        setorCompras.getId(),
                        null,
                        null,
                        false,
                        OrigemChamado.ALMOXARIFADO,
                        tecnico.getId()
                );
                insumo.setRequisicaoComprasAberta(true);
            });
        }

        return toResponse(insumoRepository.save(insumo));
    }

    private InsumoAlmoxarifado buscarEntidade(Long id) {
        return insumoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Insumo não encontrado: ID " + id));
    }

    private InsumoResponse toResponse(InsumoAlmoxarifado i) {
        return new InsumoResponse(
                i.getId(),
                i.getCodigoSku(),
                i.getNome(),
                i.getCategoria(),
                i.getUnidadeMedida(),
                i.getQuantidadeAtual(),
                i.getEstoqueMinimo(),
                i.getQuantidadeAtual() <= i.getEstoqueMinimo(),
                i.isRequisicaoComprasAberta(),
                i.isAtivo(),
                i.getAtualizadoEm()
        );
    }
}